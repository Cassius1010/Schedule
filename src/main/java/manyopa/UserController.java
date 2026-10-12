
package manyopa;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Locale;

@RestController
public class UserController {

    private final PasswordEncoder passwordEncoder;

    public UserController(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/api/register")
    public String register(
            @RequestParam String studentId,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            @RequestParam(defaultValue = "student") String role) {

        // Public registration is for students only.
        if (role == null ||
                !"student".equals(role.trim().toLowerCase(Locale.ROOT))) {
            return "Only student registration is allowed. Contact an administrator for other roles.";
        }

        // Validate student ID.
        if (studentId == null || studentId.trim().isEmpty()) {
            return "Student ID is required";
        }

        String cleanStudentId = studentId.trim();

        // Validate password.
        if (password == null || password.isEmpty()) {
            return "Password is required";
        }

        if (password.length() < 12) {
            return "Password must be at least 12 characters";
        }

        if (confirmPassword == null ||
                !password.equals(confirmPassword)) {
            return "Passwords do not match";
        }

        String sql =
                "INSERT INTO users (id, password) VALUES (?, ?)";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, cleanStudentId);
            statement.setString(2, passwordEncoder.encode(password));

            statement.executeUpdate();

            return "Registration successful";

        } catch (SQLException e) {

            if (e.getMessage() != null &&
                    e.getMessage().toUpperCase(Locale.ROOT)
                            .contains("UNIQUE")) {
                return "Student ID already registered";
            }

            System.err.println(
                    "Registration error: " + e.getMessage());

            return "Registration failed";
        }
    }
}