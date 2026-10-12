package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class ProfileController {

    @GetMapping("/api/profile")
    public Map<String, String> getProfile(HttpSession session) {

        Object loggedInStudent = session.getAttribute("studentId");

        if (loggedInStudent == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in first"
            );
        }

        String studentId = loggedInStudent.toString();

        String sql = "SELECT id FROM users WHERE id = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, studentId);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    throw new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Student account was not found"
                    );
                }

                Map<String, String> profile = new LinkedHashMap<>();
                profile.put("studentId", result.getString("id"));
                profile.put("role", "Student / Tenant");
                profile.put("accountStatus", "Registered");

                return profile;
            }

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("Profile error: " + e.getMessage());

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not load your profile"
            );
        }
    }
}