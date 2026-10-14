
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class AnnouncementController {

    private boolean isAdmin(HttpSession session) {
        return session.getAttribute("adminUsername") != null;
    }

    // Load announcements for logged-in students and admins
    @GetMapping("/api/announcements")
    public List<Map<String, Object>> getAnnouncements(
            HttpSession session) {

        if (session.getAttribute("studentId") == null
                && !isAdmin(session)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in first");
        }

        String sql = """
                SELECT id, title, message, created_at, created_by
                FROM announcements
                ORDER BY id DESC
                """;

        List<Map<String, Object>> announcements =
                new ArrayList<>();

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                Map<String, Object> item =
                        new LinkedHashMap<>();

                item.put("id", result.getInt("id"));
                item.put("title", result.getString("title"));
                item.put("message", result.getString("message"));
                item.put("createdAt",
                        result.getString("created_at"));
                item.put("createdBy",
                        result.getString("created_by"));

                announcements.add(item);
            }

            return announcements;

        } catch (Exception e) {
            System.err.println(
                    "Announcements error: " + e.getMessage());

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not load announcements");
        }
    }

    // Publish an announcement - admins only
    @PostMapping("/api/admin/announcements")
    public String createAnnouncement(
            @RequestParam String title,
            @RequestParam String message,
            HttpSession session) {

        if (!isAdmin(session)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Admin access required");
        }

        title = title.trim();
        message = message.trim();

        if (title.isEmpty() || message.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Title and message are required");
        }

        if (title.length() > 150 || message.length() > 5000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Title or message is too long");
        }

        String sql = """
                INSERT INTO announcements
                    (title, message, created_by)
                VALUES (?, ?, ?)
                """;

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, title);
            statement.setString(2, message);
            statement.setString(
                    3,
                    session.getAttribute("adminUsername").toString());

            statement.executeUpdate();

            return "Announcement published successfully";

        } catch (Exception e) {
            System.err.println(
                    "Publish announcement error: "
                            + e.getMessage());

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not publish announcement");
        }
    }

    // Delete one announcement - admins only
    @DeleteMapping("/api/admin/announcements/{id}")
    public String deleteAnnouncement(
            @PathVariable int id,
            HttpSession session) {

        if (!isAdmin(session)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Admin access required");
        }

        if (id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid announcement ID");
        }

        String sql = "DELETE FROM announcements WHERE id = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            int deleted = statement.executeUpdate();

            if (deleted == 0) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Announcement not found");
            }

            return "Announcement deleted successfully";

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            System.err.println(
                    "Delete announcement error: "
                            + e.getMessage());

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not delete announcement");
        }
    }

    // Clear all announcements - admins only, with confirmation
    @DeleteMapping(
            value = "/api/admin/announcements",
            params = "confirm")
    public String clearAnnouncements(
            @RequestParam String confirm,
            HttpSession session) {

        if (!isAdmin(session)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Admin access required");
        }

        if (!"CLEAR_ALL_ANNOUNCEMENTS".equals(confirm)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Confirmation required to clear announcements");
        }

        String sql = "DELETE FROM announcements";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            int deleted = statement.executeUpdate();

            return "Announcements cleared successfully. "
                    + "Deleted: " + deleted;

        } catch (Exception e) {
            System.err.println(
                    "Clear announcements error: "
                            + e.getMessage());

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not clear announcements");
        }
    }
}
