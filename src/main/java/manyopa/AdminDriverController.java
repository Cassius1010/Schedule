
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Locale;

@RestController
public class AdminDriverController {

    private final PasswordEncoder passwordEncoder;

    public AdminDriverController(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/api/admin/drivers")
    public ResponseEntity<String> createDriver(
            @RequestParam String driverId,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            HttpSession session) {

        // Only a logged-in administrator can create drivers.
        if (session.getAttribute("adminUsername") == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Admin login required");
        }

        if (driverId == null || driverId.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("Driver ID is required");
        }

        String cleanDriverId = driverId.trim();

        if (password == null || password.length() < 12) {
            return ResponseEntity.badRequest()
                    .body("Password must be at least 12 characters");
        }

        if (confirmPassword == null
                || !password.equals(confirmPassword)) {
            return ResponseEntity.badRequest()
                    .body("Passwords do not match");
        }

        String sql =
                "INSERT INTO drivers (id, password) VALUES (?, ?)";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, cleanDriverId);
            statement.setString(
                    2, passwordEncoder.encode(password));

            statement.executeUpdate();

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("Driver account created successfully");

        } catch (SQLException e) {

            if (e.getMessage() != null
                    && e.getMessage().toUpperCase(Locale.ROOT)
                            .contains("UNIQUE")) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body("This Driver ID is already registered");
            }

            System.err.println(
                    "Driver creation error: " + e.getMessage());

            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not create driver account");
        }
    }
}