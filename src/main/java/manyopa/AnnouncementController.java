
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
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

    @GetMapping("/api/announcements")
    public List<Map<String, Object>> getAnnouncements(
            HttpSession session) {

        if (session.getAttribute("studentId") == null
                && session.getAttribute("adminUsername") == null) {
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

    @PostMapping("/api/admin/announcements")
    public String createAnnouncement(
            @RequestParam String title,
            @RequestParam String message,
            HttpSession session) {

        Object admin = session.getAttribute("adminUsername");

        if (admin == null) {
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
            statement.setString(3, admin.toString());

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
}
