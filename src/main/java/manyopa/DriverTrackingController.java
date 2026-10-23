
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class DriverTrackingController {

    private ResponseEntity<Map<String, Object>> response(
            HttpStatus status, String message) {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }

    private boolean isAdmin(HttpSession session) {
        return session.getAttribute("adminUsername") != null;
    }

    private String driverId(HttpSession session) {
        Object value = session.getAttribute("driverId");
        return value == null ? null : value.toString();
    }

    private String studentId(HttpSession session) {
        Object value = session.getAttribute("studentId");
        return value == null ? null : value.toString();
    }

    @PostMapping("/api/driver/tracking/start")
    public ResponseEntity<Map<String, Object>> startSharing(
            HttpSession session) {

        String driverId = driverId(session);

        if (driverId == null) {
            return response(HttpStatus.UNAUTHORIZED,
                    "Please log in as a driver.");
        }

        String sql = """
                INSERT INTO driver_locations
                    (driver_id, latitude, longitude,
                     sharing_enabled, last_updated)
                VALUES (?, NULL, NULL, 1, ?)
                ON CONFLICT(driver_id) DO UPDATE SET
                    sharing_enabled = 1,
                    last_updated = excluded.last_updated
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, driverId);
            statement.setString(2, Instant.now().toString());
            statement.executeUpdate();

            return response(HttpStatus.OK,
                    "Location sharing enabled. Allow location access.");

        } catch (Exception e) {
            System.err.println("GPS start error: " + e.getMessage());
            return response(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not start location sharing.");
        }
    }

    @PostMapping("/api/driver/tracking/location")
    public ResponseEntity<Map<String, Object>> updateLocation(
            @RequestBody LocationRequest request,
            HttpSession session) {

        String driverId = driverId(session);

        if (driverId == null) {
            return response(HttpStatus.UNAUTHORIZED,
                    "Please log in as a driver.");
        }

        if (request == null
                || request.latitude() == null
                || request.longitude() == null
                || !Double.isFinite(request.latitude())
                || !Double.isFinite(request.longitude())
                || request.latitude() < -90
                || request.latitude() > 90
                || request.longitude() < -180
                || request.longitude() > 180) {

            return response(HttpStatus.BAD_REQUEST,
                    "Invalid GPS coordinates.");
        }

        String sql = """
                UPDATE driver_locations
                SET latitude = ?,
                    longitude = ?,
                    last_updated = ?
                WHERE driver_id = ?
                  AND sharing_enabled = 1
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setDouble(1, request.latitude());
            statement.setDouble(2, request.longitude());
            statement.setString(3, Instant.now().toString());
            statement.setString(4, driverId);

            int updated = statement.executeUpdate();

            if (updated == 0) {
                return response(HttpStatus.CONFLICT,
                        "Enable location sharing first.");
            }

            return response(HttpStatus.OK, "Location updated.");

        } catch (Exception e) {
            System.err.println("GPS update error: " + e.getMessage());
            return response(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not update location.");
        }
    }

    @PostMapping("/api/driver/tracking/stop")
    public ResponseEntity<Map<String, Object>> stopSharing(
            HttpSession session) {

        String driverId = driverId(session);

        if (driverId == null) {
            return response(HttpStatus.UNAUTHORIZED,
                    "Please log in as a driver.");
        }

        String sql = """
                UPDATE driver_locations
                SET sharing_enabled = 0,
                    latitude = NULL,
                    longitude = NULL,
                    last_updated = ?
                WHERE driver_id = ?
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, Instant.now().toString());
            statement.setString(2, driverId);
            statement.executeUpdate();

            return response(HttpStatus.OK,
                    "Location sharing stopped.");

        } catch (Exception e) {
            System.err.println("GPS stop error: " + e.getMessage());
            return response(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not stop location sharing.");
        }
    }

    /*
     * Students can see all drivers with recent GPS updates.
     * No student-driver assignment is required.
     */
    @GetMapping("/api/student/tracking/drivers")
    public ResponseEntity<?> getOnlineDrivers(HttpSession session) {

        if (studentId(session) == null) {
            return response(HttpStatus.UNAUTHORIZED,
                    "Please log in as a student.");
        }

        String sql = """
                SELECT driver_id, latitude, longitude, last_updated
                FROM driver_locations
                WHERE sharing_enabled = 1
                  AND latitude IS NOT NULL
                  AND longitude IS NOT NULL
                  AND last_updated IS NOT NULL
                ORDER BY driver_id
                """;

        ArrayList<Map<String, Object>> locations = new ArrayList<>();
        Instant now = Instant.now();

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                String lastUpdated = result.getString("last_updated");

                if (lastUpdated == null) {
                    continue;
                }

                try {
                    Instant updatedAt = Instant.parse(lastUpdated);
                    long ageSeconds =
                            Duration.between(updatedAt, now).getSeconds();

                    // Only display locations updated in the last 120 seconds.
                    if (ageSeconds < 0 || ageSeconds > 120) {
                        continue;
                    }
                } catch (Exception ex) {
                    continue;
                }

                Map<String, Object> location = new LinkedHashMap<>();
                location.put("driverId", result.getString("driver_id"));
                location.put("latitude", result.getDouble("latitude"));
                location.put("longitude", result.getDouble("longitude"));
                location.put("lastUpdated", lastUpdated);

                locations.add(location);
            }

            return ResponseEntity.ok(locations);

        } catch (Exception e) {
            System.err.println("Student driver locations error: "
                    + e.getMessage());

            return response(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not load online driver locations.");
        }
    }

    /*
     * Administrators can see all drivers with GPS sharing enabled
     * and valid coordinates.
     */
    @GetMapping("/api/admin/tracking/locations")
    public ResponseEntity<?> getSharedDriverLocations(
            HttpSession session) {

        if (!isAdmin(session)) {
            return response(HttpStatus.FORBIDDEN,
                    "Administrator access required.");
        }

        String sql = """
                SELECT driver_id, latitude, longitude, last_updated
                FROM driver_locations
                WHERE sharing_enabled = 1
                  AND latitude IS NOT NULL
                  AND longitude IS NOT NULL
                  AND last_updated IS NOT NULL
                ORDER BY driver_id
                """;

        ArrayList<Map<String, Object>> locations = new ArrayList<>();
        Instant now = Instant.now();

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                String lastUpdated = result.getString("last_updated");

                if (lastUpdated == null) {
                    continue;
                }

                try {
                    Instant updatedAt = Instant.parse(lastUpdated);
                    long ageSeconds =
                            Duration.between(updatedAt, now).getSeconds();

                    if (ageSeconds < 0 || ageSeconds > 120) {
                        continue;
                    }
                } catch (Exception ex) {
                    continue;
                }

                Map<String, Object> location = new LinkedHashMap<>();
                location.put("driverId", result.getString("driver_id"));
                location.put("latitude", result.getDouble("latitude"));
                location.put("longitude", result.getDouble("longitude"));
                location.put("lastUpdated", lastUpdated);

                locations.add(location);
            }

            return ResponseEntity.ok(locations);

        } catch (Exception e) {
            System.err.println("Admin driver locations error: "
                    + e.getMessage());

            return response(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not load shared driver locations.");
        }
    }

    public record LocationRequest(
            Double latitude,
            Double longitude) {
    }
}
