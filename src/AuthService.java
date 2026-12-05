import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Sign-in service: salted-hash passwords, account lock-out after repeated failures, audit of every attempt. */
final class AuthService {
    static final int MAX_ATTEMPTS = 3;
    static final long LOCK_MS = 15_000;

    private final Map<String, User> users = new LinkedHashMap<>();
    private final Map<String, Integer> failures = new HashMap<>();
    private final Map<String, Long> lockedUntil = new HashMap<>();
    private final AuditLog audit;

    AuthService(AuditLog audit) {
        this.audit = audit;
        add(new User("admin", "admin123", "Laundry Owner", "Management", Role.ADMIN));
        add(new User("operator", "oper123", "Floor Operator", "Operations", Role.OPERATOR));
        add(new User("auditor", "audit123", "Quality Auditor", "Compliance", Role.VIEWER));
    }

    private void add(User u) { users.put(u.username, u); }

    /** Demo passwords, shown on the sign-in screen so the marker can log in. */
    static String demoPassword(String username) {
        return "admin".equals(username) ? "admin123" : "operator".equals(username) ? "oper123" : "audit123";
    }

    synchronized List<User> users() { return new ArrayList<>(users.values()); }

    /** synchronized: two threads can never race on the failure counters. */
    synchronized LoginResult login(String username, String password) {
        String name = username == null ? "" : username.trim().toLowerCase();
        long now = System.currentTimeMillis();
        Long until = lockedUntil.get(name);
        if (until != null && until > now) {
            audit.add(name, "-", "LOGIN_BLOCKED", "account locked");
            return new LoginResult(null, "Account locked - try again in " + ((until - now + 999) / 1000) + " s", until - now);
        }
        User u = users.get(name);
        if (u == null || !u.checkPassword(password)) {
            int n = failures.merge(name, 1, Integer::sum);
            audit.add(name.isEmpty() ? "(blank)" : name, "-", "LOGIN_FAILED", "attempt " + n + " of " + MAX_ATTEMPTS);
            if (n >= MAX_ATTEMPTS) {
                failures.put(name, 0);
                lockedUntil.put(name, now + LOCK_MS);
                audit.add(name, "-", "LOCKED", "too many failed attempts - locked for " + LOCK_MS / 1000 + " s");
                return new LoginResult(null, "Too many attempts - account locked for " + LOCK_MS / 1000 + " s", LOCK_MS);
            }
            return new LoginResult(null, "Invalid username or password (" + (MAX_ATTEMPTS - n) + " attempts left)", 0);
        }
        failures.put(name, 0);
        u.lastLogin = now;
        audit.add(u.username, u.role.label, "LOGIN", "signed in");
        return new LoginResult(new Session(u), null, 0);
    }
}
