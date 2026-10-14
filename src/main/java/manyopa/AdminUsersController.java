
package manyopa;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

@RestController
public class AdminUsersController {

    private boolean isAdmin(HttpSession session) {
        return session.getAttribute("adminUsername") != null;
    }

    @GetMapping("/api/admin/users")
    public ResponseEntity<?> getUsers(HttpSession session) {

        if (!isAdmin(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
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
            System.err.println("ADMIN USERS ERROR: " + e.getMessage());

            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not load registered students");
        }
    }

    @DeleteMapping("/api/admin/users/{studentId}")
    public ResponseEntity<?> deleteUser(
            @PathVariable String studentId,
            HttpSession session) {

        if (!isAdmin(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Admin login required");
        }

        if (studentId == null || studentId.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Student ID is required");
        }

        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);

            try {
                int deletedUsers;

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     "DELETE FROM users WHERE id = ?")) {

                    statement.setString(1, studentId);
                    deletedUsers = statement.executeUpdate();
                }

                if (deletedUsers == 0) {
                    connection.rollback();

                    return ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body("Student not found");
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     "DELETE FROM votes WHERE student_id = ?")) {

                    statement.setString(1, studentId);
                    statement.executeUpdate();
                }

                connection.commit();

                return ResponseEntity.ok(
                        "Student and associated votes deleted");

            } catch (Exception e) {
                connection.rollback();
                throw e;
            }

        } catch (Exception e) {
            System.err.println("DELETE STUDENT ERROR: "
                    + e.getMessage());

            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not delete student");
        }
    }

    @DeleteMapping("/api/admin/users")
    public ResponseEntity<?> clearUsers(
            @RequestParam String confirm,
            HttpSession session) {

        if (!isAdmin(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Admin login required");
        }

        if (!"CLEAR_ALL_STUDENTS".equals(confirm)) {
            return ResponseEntity.badRequest()
                    .body("Confirmation is required");
        }

        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     "DELETE FROM votes")) {
                    statement.executeUpdate();
                }

                int deleted;

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     "DELETE FROM users")) {
                    deleted = statement.executeUpdate();
                }

                connection.commit();

                return ResponseEntity.ok(
                        "All registered students and voting records "
                                + "cleared. Students removed: " + deleted);

            } catch (Exception e) {
                connection.rollback();
                throw e;
            }

        } catch (Exception e) {
            System.err.println("CLEAR STUDENTS ERROR: "
                    + e.getMessage());

            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not clear registered students");
        }
    }

    public record User(String studentId) {
    }
}
