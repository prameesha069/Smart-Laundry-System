/** One audit record. */
final class AuditEntry {
    final long time;
    final String user, role, action, detail;
    AuditEntry(long time, String user, String role, String action, String detail) {
        this.time = time; this.user = user; this.role = role; this.action = action; this.detail = detail;
    }
}
