
package manyopa;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Scanner;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class AdminSetup {

    public static void main(String[] args) {

        Database.createTables();

        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter the new admin username: ");
        String username = scanner.nextLine().trim();

        System.out.print("Enter a strong admin password (minimum 12 characters): ");
        String password = scanner.nextLine();

        if (username.isEmpty()) {
            System.out.println("Username cannot be empty.");
            scanner.close();
            return;
        }

        if (password.length() < 12) {
            System.out.println("Password must be at least 12 characters.");
            scanner.close();
            return;
        }

        PasswordEncoder encoder = new BCryptPasswordEncoder();

        String sql =
                "INSERT INTO admins (username, password) VALUES (?, ?)";

        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setString(2, encoder.encode(password));

            statement.executeUpdate();

            System.out.println("Admin account created successfully.");

        } catch (Exception e) {
            System.err.println(
                    "Admin setup error: " + e.getMessage());
        } finally {
            scanner.close();
        }
    }
}

