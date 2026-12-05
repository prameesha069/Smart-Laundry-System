/** Outcome of a sign-in attempt. */
final class LoginResult {
    final Session session;      // null when the attempt failed
    final String error;
    final long lockedMs;        // > 0 when the account is temporarily locked
    LoginResult(Session session, String error, long lockedMs) { this.session = session; this.error = error; this.lockedMs = lockedMs; }
}
