
package database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

    private static final String DB_URL = System.getProperty(
            "portal.database.url", "jdbc:sqlite:database/innovation_portal.db");

    public static Connection connect() throws SQLException {

        Connection connection = DriverManager.getConnection(DB_URL);

        Statement statement = connection.createStatement();
        statement.execute("PRAGMA foreign_keys = ON");
        statement.close();

        return connection;
    }

    public static void initialize() throws Exception {

        String schema = Files.readString(
                Path.of("database", "schema.sql")
        );

        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            for (String sql : schema.split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
            ensureUserColumn(connection, "bio", "TEXT NOT NULL DEFAULT ''");
            ensureUserColumn(connection, "department", "VARCHAR(100) NOT NULL DEFAULT 'Other'");
        }
    }

    private static void ensureUserColumn(Connection connection, String column, String definition)
            throws SQLException {
        try (Statement statement = connection.createStatement();
             var columns = statement.executeQuery("PRAGMA table_info(users)")) {
            while (columns.next()) {
                if (column.equalsIgnoreCase(columns.getString("name"))) {
                    return;
                }
            }
        }

        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE users ADD COLUMN " + column + " " + definition);
        }
    }
}
