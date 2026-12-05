import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/** A user account. The password is never stored: only a random salt and the SHA-256 hash of salt + password. */
final class User {
    final String username, fullName, department;
    final Role role;
    private final String salt, hash;
    volatile long lastLogin;      // epoch millis, 0 = never

    User(String username, String password, String fullName, String department, Role role) {
        this.username = username;
        this.fullName = fullName;
        this.department = department;
        this.role = role;
        byte[] s = new byte[8];
        new SecureRandom().nextBytes(s);
        this.salt = toHex(s);
        this.hash = digest(salt, password);
    }

    boolean checkPassword(String password) {
        // constant-time comparison: does not leak how many characters matched
        return MessageDigest.isEqual(hash.getBytes(StandardCharsets.UTF_8), digest(salt, password).getBytes(StandardCharsets.UTF_8));
    }

    String initials() {
        StringBuilder sb = new StringBuilder();
        for (String p : fullName.split(" ")) if (!p.isEmpty() && sb.length() < 2) sb.append(Character.toUpperCase(p.charAt(0)));
        return sb.toString();
    }

    private static String digest(String salt, String pw) {
        try {
            return toHex(MessageDigest.getInstance("SHA-256").digest((salt + pw).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toHex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
