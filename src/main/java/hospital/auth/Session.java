package hospital.auth;

import java.sql.SQLException;

/** One instance shared by the login screen and all services in the desktop application. */
public final class Session {
    private Integer userId;

    void signIn(UserAccount account) {
        userId = account.id();
    }

    public void logout() {
        userId = null;
    }

    public UserAccount requireSignedIn() throws SQLException {
        if (userId == null) {
            throw new SecurityException("Please sign in first.");
        }
        UserAccount user = UserRepository.findById(userId);
        if (user == null || !user.active() || (user.role() == Role.DOCTOR && user.doctorId() == null)) {
            logout();
            throw new SecurityException("Your account is unavailable. Please contact an administrator.");
        }
        return user;
    }

    public UserAccount require(Permission permission) throws SQLException {
        UserAccount user = requireSignedIn();
        if (!permission.allows(user.role())) {
            throw new SecurityException("Your role does not allow this operation.");
        }
        return user;
    }

    public int requireOwnDoctor(Permission permission, int doctorId) throws SQLException {
        UserAccount user = require(permission);
        if (user.role() == Role.DOCTOR && user.doctorId() != doctorId) {
            throw new SecurityException("This item is assigned to another doctor.");
        }
        return doctorId;
    }
}
