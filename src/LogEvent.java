/** One line of the event log: WHO (thread name) did WHAT, and WHEN (simulation seconds). */
final class LogEvent {
    final double t;
    final String thread;
    final Level level;
    final String zone;
    final String msg;

    LogEvent(double t, String thread, Level level, String zone, String msg) {
        this.t = t; this.thread = thread; this.level = level; this.zone = zone; this.msg = msg;
    }
}
