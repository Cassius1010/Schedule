
package manyopa;

import java.sql.Connection;
import java.sql.PreparedStatement;

public class AdminSetup {

    public static void main(String[] args) {

        Database.createTables();

        String sql =
                "INSERT OR IGNORE INTO admins (username, password) VALUES (?, ?)";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, "driver");
            statement.setString(2, "driver123");

            statement.executeUpdate();

            System.out.println(
                    "Admin account created successfully."
            );

        } catch (Exception e) {

            System.out.println(
                    "Admin setup error: " + e.getMessage()
            );
        }
    }
}

