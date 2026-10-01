
package manyopa;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    private static final String URL = "jdbc:sqlite:voting.db";

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void createTables() {

        String usersTable = """
                CREATE TABLE IF NOT EXISTS users (
                    id TEXT PRIMARY KEY,
                    password TEXT NOT NULL
                )
                """;

        String votesTable = """
                CREATE TABLE IF NOT EXISTS votes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id TEXT NOT NULL,
                    vote_date TEXT,
                    weekday TEXT,
                    period TEXT NOT NULL,
                    time TEXT NOT NULL,
                    pickup_location TEXT
                )
                """;

        String adminsTable = """
                CREATE TABLE IF NOT EXISTS admins (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password TEXT NOT NULL
                )
                """;

        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {

            statement.execute(usersTable);
            statement.execute(votesTable);
            statement.execute(adminsTable);

            try {
                statement.execute(
                    "ALTER TABLE votes ADD COLUMN vote_date TEXT"
                );
            } catch (SQLException e) {
            }

            try {
                statement.execute(
                    "ALTER TABLE votes ADD COLUMN weekday TEXT"
                );
            } catch (SQLException e) {
            }

            try {
                statement.execute(
                    "ALTER TABLE votes ADD COLUMN pickup_location TEXT"
                );
            } catch (SQLException e) {
            }

            try {
                statement.execute("""
                    CREATE UNIQUE INDEX IF NOT EXISTS
                    unique_vote_slot
                    ON votes(student_id, vote_date, period, time)
                    """);
            } catch (SQLException e) {
                System.out.println(
                    "Unique vote index not created: "
                    + e.getMessage()
                );
            }

            System.out.println(
                "Database tables created successfully."
            );

        } catch (SQLException e) {

            System.out.println(
                "Database error: "
                + e.getMessage()
            );
        }
    }
}

