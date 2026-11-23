package hospital;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {
    private DBConnection() {}

    public static Connection getConnection() throws SQLException {
        String url = setting("HOSPITAL_DB_URL");
        String user = setting("HOSPITAL_DB_USER");
        String password = System.getenv("HOSPITAL_DB_PASSWORD");
        if (password == null) {
            throw new SQLException("Set HOSPITAL_DB_PASSWORD (empty is allowed for a local account).");
        }
        return DriverManager.getConnection(url, user, password);
    }

    private static String setting(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new SQLException("Set " + name + " before starting the application.");
        }
        return value;
    }
}
