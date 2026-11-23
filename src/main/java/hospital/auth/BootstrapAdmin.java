package hospital.auth;

import hospital.DBConnection;

import java.sql.SQLException;
import java.util.Arrays;

/** Local setup command for the owner of the development database. */
public final class BootstrapAdmin {
    private static final String PLACEHOLDER = "$2a$10$REPLACE.THIS.PLACEHOLDER.WITH.A.REAL.BCRYPT.HASH";

    private BootstrapAdmin() {}

    public static void main(String[] args) throws SQLException {
        var console = System.console();
        if (console == null) {
            throw new IllegalStateException("Run this command in a real terminal.");
        }
        char[] password = console.readPassword("Choose a password for admin: ");
        if (password == null) {
            throw new IllegalArgumentException("No password entered.");
        }
        try {
            initialize(Passwords.hash(new String(password)));
        } finally {
            Arrays.fill(password, '\0');
        }
        console.printf("Administrator initialized. Sign in with username admin.%n");
    }

    private static void initialize(String hash) throws SQLException {
        try (var connection = DBConnection.getConnection();
             var insert = connection.prepareStatement("""
                     INSERT INTO Users (Username, PasswordHash, FullName, Role)
                     SELECT 'admin', ?, 'System Administrator', 'Administrator'
                     FROM DUAL WHERE NOT EXISTS (
                         SELECT 1 FROM Users WHERE Role = 'Administrator'
                     )
                     """);
             var upgrade = connection.prepareStatement("""
                     UPDATE Users SET PasswordHash = ?
                     WHERE Username = 'admin' AND Role = 'Administrator'
                     AND IsActive = TRUE AND PasswordHash = ?
                     """)) {
            insert.setString(1, hash);
            if (insert.executeUpdate() == 1) {
                return;
            }
            upgrade.setString(1, hash);
            upgrade.setString(2, PLACEHOLDER);
            if (upgrade.executeUpdate() == 0) {
                throw new IllegalStateException("An administrator already exists. Sign in with that account.");
            }
        }
    }
}
