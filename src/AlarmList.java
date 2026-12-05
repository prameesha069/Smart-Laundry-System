import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Active-alarm list derived from the live facility state (like an annunciator panel). */
final class AlarmList extends JComponent {
    private final Supplier<Facility> src;

    AlarmList(Supplier<Facility> src) {
        this.src = src;
        setPreferredSize(new Dimension(200, 60));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Facility f = src.get();
        int w = getWidth(), h = getHeight();
        List<String> text = new ArrayList<>();
        List<Color> col = new ArrayList<>();
        if (f != null) {
            if (f.isOutage()) { text.add("CRIT  Payment kiosks K1,K2 offline"); col.add(Theme.RED); }
            if (f.payQueue.get() >= Config.OWNER_QUEUE_THRESHOLD) { text.add("CRIT  Queue " + f.payQueue.get() + " - owner escalation"); col.add(Theme.RED); }
            else if (f.payQueue.get() >= 15) { text.add("WARN  Payment queue " + f.payQueue.get()); col.add(Theme.AMBER); }
            for (Pool p : new Pool[]{f.washers, f.dryers, f.kiosks}) {
                for (Machine m : p.machines) {
                    if (m.state == MState.FAULT) { text.add("WARN  " + m.name + " fault - customer #" + String.format("%02d", m.customerId)); col.add(Theme.AMBER); }
                }
            }
            if (f.running && !"STANDBY".equals(f.ownerStatus) && !"RESOLVED".equals(f.ownerStatus)) { text.add("INFO  Owner " + f.ownerStatus.toLowerCase()); col.add(Theme.BLUE); }
        }
        int y = 2;
        if (text.isEmpty()) {
            g.setColor(Theme.alpha(Theme.GREEN, 28));
            g.fillRoundRect(0, y, w - 1, 28, 10, 10);
            g.setColor(Theme.GREEN);
            g.fillOval(10, y + 10, 8, 8);
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10.5f), 0.08f));
            g.drawString("ALL SYSTEMS NOMINAL", 26, y + 18);
        }
        int maxRows = Math.max(1, (h - 4) / 27);
        for (int i = 0; i < Math.min(text.size(), maxRows); i++) {
            Color c = col.get(i);
            g.setColor(Theme.alpha(c, 28));
            g.fillRoundRect(0, y, w - 1, 25, 10, 10);
            g.setColor(Theme.alpha(c, 150));
            g.drawRoundRect(0, y, w - 1, 25, 10, 10);
            g.setColor(Theme.alpha(c, (int) (170 + 85 * Math.sin(System.nanoTime() / 1e9 * 6))));
            g.fillOval(9, y + 9, 8, 8);
            g.setFont(Theme.mono(Font.PLAIN, 10.5f));
            g.setColor(c);
            g.drawString(text.get(i), 24, y + 17);
            y += 27;
        }
        if (text.size() > maxRows) {
            g.setColor(Theme.MUTED);
            g.setFont(Theme.mono(Font.PLAIN, 10f));
            g.drawString("+" + (text.size() - maxRows) + " more", 4, h - 2);
        }
        g.dispose();
    }
}
