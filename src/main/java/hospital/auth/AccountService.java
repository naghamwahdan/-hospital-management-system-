package hospital.auth;

import hospital.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static hospital.auth.Permission.MANAGE_DOCTORS;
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
        String login = validateUsername(username);
        if (name.isEmpty() || name.codePointCount(0, name.length()) > 120) {
            throw new IllegalArgumentException("Enter a full name of 1–120 characters.");
        }
        validateRole(role, doctorId);
        try (var connection = DBConnection.getConnection()) {
            insertAccount(connection, login, name, Passwords.hash(password), role, doctorId);
        }
    }

    public record DepartmentChoice(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    public List<DepartmentChoice> listDepartmentChoices() throws SQLException {
        session.require(MANAGE_DOCTORS);
        try (var connection = DBConnection.getConnection();
             var statement = connection.prepareStatement(
                     "SELECT DepartmentID, DepartmentName FROM Department ORDER BY DepartmentName");
             var result = statement.executeQuery()) {
            List<DepartmentChoice> departments = new ArrayList<>();
            while (result.next()) {
                departments.add(new DepartmentChoice(result.getInt(1), result.getString(2)));
            }
            return departments;
        }
    }

    public void createDoctor(String firstName, String lastName, String specialization,
                             String phone, String email, int departmentId,
                             String username, String password) throws SQLException {
        session.require(MANAGE_DOCTORS);
        session.require(MANAGE_USERS);
        String first = validateDoctorField(firstName, "First name", 50, true);
        String last = validateDoctorField(lastName, "Last name", 50, true);
        String specialty = validateDoctorField(specialization, "Specialization", 100, true);
        String contact = validateDoctorField(phone, "Phone", 25, false);
        String address = validateDoctorEmail(email);
        if (departmentId < 1) {
            throw new IllegalArgumentException("Select a department.");
        }
        String login = validateUsername(username);
        String hash = Passwords.hash(password);

        try (var connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (var statement = connection.prepareStatement("""
                    INSERT INTO Doctor (FirstName, LastName, Specialization, Phone, Email, DepartmentID)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, first);
                statement.setString(2, last);
                statement.setString(3, specialty);
                statement.setString(4, contact);
                statement.setString(5, address);
                statement.setInt(6, departmentId);
                statement.executeUpdate();
                try (var keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Doctor ID was not generated.");
                    }
                    insertAccount(connection, login, first + " " + last, hash, Role.DOCTOR, keys.getInt(1));
                }
                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    public record DoctorProfile(String firstName, String lastName, String specialization,
                                String phone, String email, int departmentId) {}

    public DoctorProfile getDoctor(int doctorId) throws SQLException {
        session.require(MANAGE_DOCTORS);
        try (var connection = DBConnection.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT FirstName, LastName, Specialization, Phone, Email, DepartmentID
                     FROM Doctor WHERE DoctorID = ?
                     """)) {
            statement.setInt(1, doctorId);
            try (var row = statement.executeQuery()) {
                if (!row.next()) {
                    throw new IllegalArgumentException("This doctor no longer exists.");
                }
                return new DoctorProfile(row.getString(1), row.getString(2), row.getString(3),
                        row.getString(4), row.getString(5), row.getInt(6));
            }
        }
    }

    public void updateDoctor(int doctorId, DoctorProfile profile) throws SQLException {
        session.require(MANAGE_DOCTORS);
        String first = validateDoctorField(profile.firstName(), "First name", 50, true);
        String last = validateDoctorField(profile.lastName(), "Last name", 50, true);
        String specialty = validateDoctorField(profile.specialization(), "Specialization", 100, true);
        String phone = validateDoctorField(profile.phone(), "Phone", 25, false);
        String email = validateDoctorEmail(profile.email());
        if (profile.departmentId() < 1) {
            throw new IllegalArgumentException("Select a department.");
        }
        UserRepository.update("""
                UPDATE Doctor d LEFT JOIN Users u ON u.DoctorID = d.DoctorID
                SET d.FirstName = ?, d.LastName = ?, d.Specialization = ?, d.Phone = ?,
                    d.Email = ?, d.DepartmentID = ?, u.FullName = ?
                WHERE d.DoctorID = ?
                """, first, last, specialty, phone, email, profile.departmentId(),
                first + " " + last, doctorId);
    }

    public void deleteDoctor(int doctorId) throws SQLException {
        session.require(MANAGE_DOCTORS);
        session.require(MANAGE_USERS);
        try (var connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (var account = connection.prepareStatement("DELETE FROM Users WHERE DoctorID = ? AND Role = ?");
                 var doctor = connection.prepareStatement("DELETE FROM Doctor WHERE DoctorID = ?")) {
                account.setInt(1, doctorId);
                account.setString(2, Role.DOCTOR.toString());
                account.executeUpdate();
                doctor.setInt(1, doctorId);
                if (doctor.executeUpdate() == 0) {
                    throw new IllegalArgumentException("This doctor no longer exists.");
                }
                connection.commit();
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    private static String validateDoctorEmail(String email) {
        String address = validateDoctorField(email, "Email", 120, false);
        if (address != null && !address.matches(
                "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        return address;
    }

    private static void insertAccount(Connection connection, String login, String name,
                                      String hash, Role role, Integer doctorId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO Users (Username, FullName, PasswordHash, Role, DoctorID)
                VALUES (?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, login);
            statement.setString(2, name);
            statement.setString(3, hash);
            statement.setString(4, role.toString());
            statement.setObject(5, doctorId, java.sql.Types.INTEGER);
            statement.executeUpdate();
        }
    }

    private static String validateUsername(String username) {
        String login = username == null ? "" : username.strip();
        if (!login.matches("[A-Za-z0-9._-]{1,50}")) {
            throw new IllegalArgumentException("Username must be 1–50 letters, numbers, dots, underscores or hyphens.");
        }
        return login;
    }

    private static String validateDoctorField(String value, String label, int limit, boolean required) {
        String text = value == null ? "" : value.strip();
        if ((required && text.isEmpty()) || text.codePointCount(0, text.length()) > limit) {
            throw new IllegalArgumentException(label + (required ? " is required and must be at most "
                    : " must be at most ") + limit + " characters.");
        }
        return text.isEmpty() ? null : text;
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
