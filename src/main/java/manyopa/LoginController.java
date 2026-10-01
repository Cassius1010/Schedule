
package manyopa;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@RestController
public class LoginController {

    @PostMapping("/api/login")
    public String login(
            @RequestParam String studentId,
            @RequestParam String password) {

        String sql = "SELECT * FROM users WHERE id = ? AND password = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, studentId);
            statement.setString(2, password);

            ResultSet result = statement.executeQuery();

            if (result.next()) {
                return "Login successful";
            }

            return "Invalid Student ID or password";

        } catch (SQLException e) {
            return "Login failed";
        }
    }
}

