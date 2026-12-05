import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Central, thread-safe event log. EVERY line records the NAME OF THE THREAD that produced it
 * (handout: "add information about which process/thread is doing the output").
 * The same line goes to the console, to simulation_output.log and to the dashboard listeners.
 */
final class EventLog {
    private final SimClock clock;
    private final boolean console;
    private final List<Consumer<LogEvent>> listeners = new CopyOnWriteArrayList<>();
    private PrintWriter file;
    private boolean fileFailed;
    final AtomicLong count = new AtomicLong();     // total events (used for the events-per-second indicator)

    EventLog(SimClock clock, boolean console) {
        this.clock = clock;
        this.console = console;
    }

    void addListener(Consumer<LogEvent> l) { listeners.add(l); }

    /**
     * synchronized: the timestamp, the console line, the file line and the GUI hand-off happen as ONE
     * atomic step, so lines never interleave and always appear in timestamp order.
     */
    synchronized void log(Level level, String zone, String msg) {
        count.incrementAndGet();
        LogEvent e = new LogEvent(clock.nowSec(), Thread.currentThread().getName(), level, zone, msg);
        String line = format(e);
        if (console) System.out.println(line);
        writeFile(line);
        for (Consumer<LogEvent> l : listeners) l.accept(e);
    }

    static String format(LogEvent e) {
        String tag = e.level == Level.ALARM ? "ALARM " : e.level == Level.WARN ? "WARN  " : e.level == Level.OK ? "OK    " : "INFO  ";
        return String.format("[%7.2fs] [%-17s] [%-7s] %s%s", e.t, e.thread, e.zone, tag, e.msg);
    }

    private void writeFile(String line) {
        if (fileFailed) return;
        try {
            if (file == null) file = new PrintWriter(new FileWriter("simulation_output.log", false));
            file.println(line);
            file.flush();
        } catch (IOException ex) {
            fileFailed = true;
        }
    }
}
