package splitmate.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens connections to the SplitMate MySQL database.
 * Settings come from src/main/resources/db.properties.
 * Always use it inside try-with-resources so the connection closes:
 *   try (Connection con = DBConnection.getConnection()) { ... }
 */
public final class DBConnection {

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    static {
        Properties props = new Properties();
        try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (Exception e) {
            System.err.println("Could not read db.properties, using defaults: " + e.getMessage());
        }
        URL = props.getProperty("db.url", "jdbc:mysql://localhost:3306/splitmate");
        USER = props.getProperty("db.user", "root");
        PASSWORD = System.getenv().getOrDefault("SPLITMATE_DB_PASSWORD",
                props.getProperty("db.password", ""));
    }

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
