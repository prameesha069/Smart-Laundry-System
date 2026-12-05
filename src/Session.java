/** A signed-in session. */
final class Session {
    final User user;
    final long start = System.currentTimeMillis();
    Session(User user) { this.user = user; }
}
