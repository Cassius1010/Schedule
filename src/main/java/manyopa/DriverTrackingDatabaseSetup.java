
package manyopa;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.Statement;

@Component
public class DriverTrackingDatabaseSetup {

    @PostConstruct
    public void createTrackingTables() {
        String locationsTable = """
                CREATE TABLE IF NOT EXISTS driver_locations (
                    driver_id TEXT PRIMARY KEY,
                    latitude REAL,
                    longitude REAL,
                    sharing_enabled INTEGER NOT NULL DEFAULT 0,
                    last_updated TEXT
                )
                """;

        String assignmentsTable = """
                CREATE TABLE IF NOT EXISTS student_driver_assignments (
                    student_id TEXT PRIMARY KEY,
                    driver_id TEXT NOT NULL
                )
                """;

        try (Connection connection = Database.connect();
             Statement statement = connection.createStatement()) {

            statement.execute(locationsTable);
            statement.execute(assignmentsTable);

            System.out.println("Driver tracking tables are ready.");

        } catch (Exception e) {
            System.err.println(
                    "Driver tracking database setup failed: "
                    + e.getMessage()
            );
        }
    }
}
