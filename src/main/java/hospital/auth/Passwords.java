package hospital.auth;

import java.nio.charset.StandardCharsets;
import org.mindrot.jbcrypt.BCrypt;

final class Passwords {
    private Passwords() {}

    static String hash(String password) {
        if (!fitsBcrypt(password) || password.isBlank()
                || password.codePointCount(0, password.length()) < 12) {
            throw new IllegalArgumentException(
                    "Use at least 12 characters and at most 72 UTF-8 bytes.");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    static boolean matches(String password, String hash) {
        if (!fitsBcrypt(password) || hash == null || !hash.matches("\\$2a\\$\\d{2}\\$[./A-Za-z0-9]{53}")) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException invalidHash) {
            return false;
        }
    }

    private static boolean fitsBcrypt(String password) {
        return password != null && password.indexOf(0) == -1
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
