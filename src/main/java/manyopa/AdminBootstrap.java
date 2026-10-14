
package manyopa;

import jakarta.annotation.PostConstruct;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@Component
public class AdminBootstrap {

    private final PasswordEncoder passwordEncoder;

    public AdminBootstrap(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    public void createInitialAdminIfNeeded() {

        String username = System.getenv("ADMIN_BOOTSTRAP_USERNAME");
        String password = System.getenv("ADMIN_BOOTSTRAP_PASSWORD");

        // Do nothing unless both secrets are configured.
        if (username == null || username.trim().isEmpty()
                || password == null || password.length() < 12) {
            System.out.println(
                "Admin bootstrap skipped: credentials not configured."
            );
            return;
        }

        username = username.trim();

        try (Connection connection = Database.connect()) {

            // Never overwrite or replace an existing admin.
            try (PreparedStatement check = connection.prepareStatement(
                    "SELECT COUNT(*) FROM admins");
                 ResultSet result = check.executeQuery()) {

                if (result.next() && result.getInt(1) > 0) {
                    System.out.println(
                        "Admin bootstrap skipped: an admin already exists."
                    );
                    return;
                }
            }

            String sql =
                "INSERT INTO admins (username, password) VALUES (?, ?)";

            try (PreparedStatement insert =
                    connection.prepareStatement(sql)) {

                insert.setString(1, username);
                insert.setString(2, passwordEncoder.encode(password));
                insert.executeUpdate();

                System.out.println(
                    "Initial admin created successfully."
                );
            }

        } catch (Exception e) {
            // Do not print passwords or environment-variable values.
            System.err.println(
                "Admin bootstrap failed: " + e.getMessage()
            );
        }
    }
}
