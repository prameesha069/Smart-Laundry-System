import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Thread-safe audit trail. Every record is also appended to audit_log.csv. */
final class AuditLog {
    private final List<AuditEntry> entries = new ArrayList<>();
    private final List<Consumer<AuditEntry>> listeners = new CopyOnWriteArrayList<>();
    private PrintWriter file;
    private boolean fileFailed;

    synchronized void add(String user, String role, String action, String detail) {
        AuditEntry e = new AuditEntry(System.currentTimeMillis(), user, role, action, detail);
        entries.add(e);
        writeCsv(e);
        for (Consumer<AuditEntry> l : listeners) l.accept(e);
    }

    synchronized List<AuditEntry> snapshot() { return new ArrayList<>(entries); }

    void addListener(Consumer<AuditEntry> l) { listeners.add(l); }

    private void writeCsv(AuditEntry e) {
        if (fileFailed) return;
        try {
            if (file == null) {
                File f = new File("audit_log.csv");
                boolean fresh = !f.exists();
                file = new PrintWriter(new FileWriter(f, true));
                if (fresh) file.println("time,user,role,action,detail");
            }
            file.println(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(e.time)) + "," + e.user + "," + e.role + "," + e.action
                    + ",\"" + e.detail.replace("\"", "'") + "\"");
            file.flush();
        } catch (IOException ex) {
            fileFailed = true;
        }
    }
}
