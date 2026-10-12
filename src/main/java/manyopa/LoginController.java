
package manyopa;

import jakarta.servlet.http.HttpSession;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@RestController
public class LoginController {

    private final PasswordEncoder passwordEncoder;

    public LoginController(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/api/login")
    public String login(
            @RequestParam String studentId,
            @RequestParam String password,
            HttpSession session) {

        String sql = "SELECT password FROM users WHERE id = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, studentId.trim());

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return "Invalid Student ID or password";
                }

                String storedPassword = result.getString("password");
                boolean validPassword;

                if (storedPassword.startsWith("$2a$")
                        || storedPassword.startsWith("$2b$")
                        || storedPassword.startsWith("$2y$")) {

                    validPassword = passwordEncoder.matches(
                            password, storedPassword);

                } else {
                    validPassword = storedPassword.equals(password);

                    if (validPassword) {
                        String updateSql =
                                "UPDATE users SET password = ? WHERE id = ?";

                        try (PreparedStatement update =
                                     connection.prepareStatement(updateSql)) {

                            update.setString(
                                    1, passwordEncoder.encode(password));
                            update.setString(2, studentId.trim());
                            update.executeUpdate();
                        }
                    }
                }

                if (!validPassword) {
                    return "Invalid Student ID or password";
                }

                session.setAttribute("studentId", studentId.trim());

                return "Login successful";
            }

        } catch (Exception e) {
            System.err.println("Student login error: " + e.getMessage());
            return "Login failed";
        }
    }
}

