
package manyopa;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@RestController
public class AdminLoginController {

    @GetMapping("/api/admin/test")
    public String test() {

        return "AdminLoginController is working";
    }


    @PostMapping("/api/admin/login")
    public String login(
            @RequestParam String username,
            @RequestParam String password) {

        String sql =
                "SELECT * FROM admins WHERE username = ? AND password = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setString(2, password);

            ResultSet result =
                    statement.executeQuery();

            if (result.next()) {

                return "Admin login successful";
            }

            return "Invalid admin username or password";

        } catch (Exception e) {

            System.out.println(
                    "ADMIN LOGIN ERROR: "
                    + e.getMessage()
            );

            return "Admin login failed";
        }
    }
}

