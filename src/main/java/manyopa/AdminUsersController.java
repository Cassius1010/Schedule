
package manyopa;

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
    public List<User> getUsers() {

        List<User> users = new ArrayList<>();

        String sql =
                "SELECT id FROM users ORDER BY id";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                users.add(
                        new User(
                                result.getString("id")
                        )
                );
            }

        } catch (Exception e) {

            System.out.println(
                    "ADMIN USERS ERROR: "
                    + e.getMessage()
            );
        }

        return users;
    }


    public record User(
            String studentId
    ) {
    }
}

