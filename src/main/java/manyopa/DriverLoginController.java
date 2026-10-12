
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
public class DriverLoginController {

    private final PasswordEncoder passwordEncoder;

    public DriverLoginController(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/api/driver/login")
    public String login(
            @RequestParam String driverId,
            @RequestParam String password,
            HttpSession session) {

        String sql = "SELECT password FROM drivers WHERE id = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, driverId.trim());

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return "Invalid Driver ID or password";
                }

                String storedPassword = result.getString("password");

                if (!passwordEncoder.matches(password, storedPassword)) {
                    return "Invalid Driver ID or password";
                }

                session.setAttribute("driverId", driverId.trim());
                session.removeAttribute("adminUsername");
                session.removeAttribute("studentId");

                return "Driver login successful";
            }

        } catch (Exception e) {
            System.err.println("Driver login error: " + e.getMessage());
            return "Driver login failed";
        }
    }
}