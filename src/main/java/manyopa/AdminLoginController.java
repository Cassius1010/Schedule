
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
public class AdminLoginController {

    private final PasswordEncoder passwordEncoder;

    public AdminLoginController(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/api/admin/login")
    public String login(
            @RequestParam String username,
            @RequestParam String password,
            HttpSession session) {

        String sql =
                "SELECT password FROM admins WHERE username = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, username.trim());

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return "Invalid admin username or password";
                }

                String storedPassword =
                        result.getString("password");

                boolean validPassword;

                if (storedPassword.startsWith("$2a$")
                        || storedPassword.startsWith("$2b$")
                        || storedPassword.startsWith("$2y$")) {

                    validPassword = passwordEncoder.matches(
                            password, storedPassword);

                } else {
                    validPassword =
                            storedPassword.equals(password);

                    if (validPassword) {
                        String updateSql =
                                "UPDATE admins SET password = ? "
                                + "WHERE username = ?";

                        try (PreparedStatement update =
                                     connection.prepareStatement(updateSql)) {

                            update.setString(
                                    1, passwordEncoder.encode(password));
                            update.setString(2, username.trim());
                            update.executeUpdate();
                        }
                    }
                }

                if (!validPassword) {
                    return "Invalid admin username or password";
                }

                session.setAttribute(
                        "adminUsername", username.trim());

                return "Admin login successful";
            }

        } catch (Exception e) {
            System.err.println(
                    "ADMIN LOGIN ERROR: " + e.getMessage());

            return "Admin login failed";
        }
    }
}

