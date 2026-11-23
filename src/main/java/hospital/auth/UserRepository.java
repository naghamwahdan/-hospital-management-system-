package hospital.auth;

import hospital.DBConnection;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

final class UserRepository {
    private static final String COLUMNS = "UserID, Username, FullName, Role, IsActive, CreatedAt, DoctorID";

    record Credentials(UserAccount user, String hash) {}

    private UserRepository() {}

    static Credentials findCredentials(String username) throws SQLException {
        String sql = "SELECT " + COLUMNS + ", PasswordHash FROM Users WHERE Username = ?";
        try (var connection = DBConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (var result = statement.executeQuery()) {
                return result.next() ? new Credentials(read(result), result.getString("PasswordHash")) : null;
            }
        }
    }

    static UserAccount findById(int id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Users WHERE UserID = ?";
        try (var connection = DBConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (var result = statement.executeQuery()) {
                return result.next() ? read(result) : null;
            }
        }
    }

    static List<UserAccount> list() throws SQLException {
        try (var connection = DBConnection.getConnection();
             var statement = connection.prepareStatement("SELECT " + COLUMNS + " FROM Users ORDER BY Username");
             var result = statement.executeQuery()) {
            List<UserAccount> users = new ArrayList<>();
            while (result.next()) {
                users.add(read(result));
            }
            return users;
        }
    }

    static void update(String sql, Object... values) throws SQLException {
        try (var connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }

    private static UserAccount read(ResultSet result) throws SQLException {
        return new UserAccount(result.getInt("UserID"), result.getString("Username"),
                result.getString("FullName"), Role.fromDatabase(result.getString("Role")),
                result.getBoolean("IsActive"), result.getTimestamp("CreatedAt").toLocalDateTime(),
                result.getObject("DoctorID", Integer.class));
    }
}
