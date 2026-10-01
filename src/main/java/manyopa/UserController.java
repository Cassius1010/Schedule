package manyopa;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@RestController
public class UserController {


@PostMapping("/api/register")
public String register(
        @RequestParam String studentId,
        @RequestParam String password,
        @RequestParam String confirmPassword) {

    if (studentId == null || studentId.trim().isEmpty()) {
        return "Student ID is required";
    }

    if (password == null || password.isEmpty()) {
        return "Password is required";
    }

    if (!password.equals(confirmPassword)) {
        return "Passwords do not match";
    }

    String sql = "INSERT INTO users (id, password) VALUES (?, ?)";

    try (Connection connection = Database.connect();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setString(1, studentId.trim());
        statement.setString(2, password);

        statement.executeUpdate();

        return "Registration successful";

    } catch (SQLException e) {

        if (e.getMessage() != null &&
            e.getMessage().contains("UNIQUE")) {

            return "Student ID already registered";
        }

        return "Registration failed";
    }
}


}
