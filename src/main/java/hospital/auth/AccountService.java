package hospital.auth;

import hospital.DBConnection;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static hospital.auth.Permission.MANAGE_USERS;

public final class AccountService {
    private final Session session;

    public record DoctorChoice(int id, String name) {
        @Override
        public String toString() {
            return id + " · " + name;
        }
    }

    public AccountService(Session session) {
        this.session = session;
    }

    public UserAccount login(String username, String password) throws SQLException {
        session.logout();
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Enter your username and password.");
        }
        var credentials = UserRepository.findCredentials(username.strip());
        if (credentials == null || !Passwords.matches(password, credentials.hash())) {
            throw new SecurityException("Incorrect username or password.");
        }
        UserAccount account = credentials.user();
        if (!account.active()) {
            throw new SecurityException("This account is inactive. Contact an administrator.");
        }
        if (account.role() == Role.DOCTOR && account.doctorId() == null) {
            throw new SecurityException("This account must be linked to a doctor record.");
        }
        session.signIn(account);
        return account;
    }

    public List<UserAccount> listUsers() throws SQLException {
        session.require(MANAGE_USERS);
        return UserRepository.list();
    }

    public List<DoctorChoice> listDoctorChoices() throws SQLException {
        session.require(MANAGE_USERS);
        String sql = "SELECT DoctorID, FirstName, LastName FROM Doctor ORDER BY FirstName, LastName, DoctorID";
        try (var connection = DBConnection.getConnection();
             var statement = connection.prepareStatement(sql);
             var result = statement.executeQuery()) {
            List<DoctorChoice> doctors = new ArrayList<>();
            while (result.next()) {
                doctors.add(new DoctorChoice(result.getInt(1), result.getString(2) + " " + result.getString(3)));
            }
            return doctors;
        }
    }

    public void create(String username, String fullName, String password, Role role, Integer doctorId)
            throws SQLException {
        session.require(MANAGE_USERS);
        String name = fullName == null ? "" : fullName.strip();
        String login = username == null ? "" : username.strip();
        if (!login.matches("[A-Za-z0-9._-]{1,50}")) {
            throw new IllegalArgumentException("Username must be 1–50 letters, numbers, dots, underscores or hyphens.");
        }
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 120) {
            throw new IllegalArgumentException("Enter a full name of 1–120 characters.");
        }
        validateRole(role, doctorId);
        UserRepository.update("""
                INSERT INTO Users (Username, FullName, PasswordHash, Role, DoctorID)
                VALUES (?, ?, ?, ?, ?)
                """, login, name, Passwords.hash(password), role.toString(), doctorId);
    }

    public void setRole(int userId, Role role, Integer doctorId) throws SQLException {
        UserAccount actor = session.require(MANAGE_USERS);
        validateRole(role, doctorId);
        if (actor.id() == userId && role != Role.ADMINISTRATOR) {
            throw new IllegalArgumentException("You cannot remove your own administrator role.");
        }
        requireTarget(userId);
        UserRepository.update("UPDATE Users SET Role = ?, DoctorID = ? WHERE UserID = ?",
                role.toString(), doctorId, userId);
    }

    public void setActive(int userId, boolean active) throws SQLException {
        UserAccount actor = session.require(MANAGE_USERS);
        if (actor.id() == userId && !active) {
            throw new IllegalArgumentException("You cannot deactivate your own account.");
        }
        requireTarget(userId);
        UserRepository.update("UPDATE Users SET IsActive = ? WHERE UserID = ?", active, userId);
    }

    public void resetPassword(int userId, String password) throws SQLException {
        session.require(MANAGE_USERS);
        requireTarget(userId);
        UserRepository.update("UPDATE Users SET PasswordHash = ? WHERE UserID = ?",
                Passwords.hash(password), userId);
    }

    private static void validateRole(Role role, Integer doctorId) {
        if (role == null) {
            throw new IllegalArgumentException("Select a role.");
        }
        if (role == Role.DOCTOR && (doctorId == null || doctorId < 1)) {
            throw new IllegalArgumentException("Select the doctor record for this account.");
        }
        if (role != Role.DOCTOR && doctorId != null) {
            throw new IllegalArgumentException("Only Doctor accounts can be linked to a doctor record.");
        }
    }

    private static void requireTarget(int userId) throws SQLException {
        if (UserRepository.findById(userId) == null) {
            throw new IllegalArgumentException("The selected account no longer exists. Refresh the list.");
        }
    }
}
