
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

@RestController
public class AdminUsersController {

    @GetMapping("/api/admin/users")
    public ResponseEntity<?> getUsers(HttpSession session) {

        if (session.getAttribute("adminUsername") == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Admin login required");
        }

        List<User> users = new ArrayList<>();

        String sql = "SELECT id FROM users ORDER BY id";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                users.add(new User(result.getString("id")));
            }

            return ResponseEntity.ok(users);

        } catch (Exception e) {
            System.err.println(
                    "ADMIN USERS ERROR: " + e.getMessage());

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not load registered students");
        }
    }

    public record User(String studentId) {
    }
}

