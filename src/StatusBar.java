import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Bottom status bar (gateway / link indicators are simulated visuals; thread count and event rate are real). */
final class StatusBar extends JComponent {
    private final Supplier<Facility> src;
    private long lastCount, lastNs = System.nanoTime();
    private double rate;

    StatusBar(Supplier<Facility> src) {
        this.src = src;
        setPreferredSize(new Dimension(100, 30));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Facility f = src.get();
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.PANEL);
        g.fillRect(0, 0, w, h);
        g.setColor(Theme.BORDER);
        g.drawLine(0, 0, w, 0);
        long n = System.nanoTime();
        if (n - lastNs >= 1_000_000_000L) {
            long c = f.log.count.get();
            rate = (c - lastCount) / ((n - lastNs) / 1e9);
            lastCount = c;
            lastNs = n;
        }
        int x = 18, y = h / 2 + 4;
        x = item(g, x, y, "EDGE GATEWAY", "ONLINE", Theme.GREEN);
        x = item(g, x, y, "MQTT BROKER", "CONNECTED", Theme.GREEN);
        x = item(g, x, y, "PLC LINK", "OK", Theme.GREEN);
        x = item(g, x, y, "EVENTS/s", String.format("%.1f", rate), Theme.CYAN);
        x = item(g, x, y, "THREADS", String.valueOf(Thread.activeCount()), Theme.AMBER);
        String right = new SimpleDateFormat("EEE dd MMM yyyy  HH:mm:ss").format(new Date());
        g.setFont(Theme.mono(Font.PLAIN, 11.5f));
        g.setColor(Theme.MUTED);
        g.drawString(right, w - 18 - g.getFontMetrics().stringWidth(right), y);
        g.dispose();
    }

    private int item(Graphics2D g, int x, int y, String label, String value, Color c) {
        g.setColor(Theme.alpha(c, 70));
        g.fillOval(x, y - 9, 11, 11);
        g.setColor(c);
        g.fillOval(x + 2, y - 7, 7, 7);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10f), 0.1f));
        g.setColor(Theme.MUTED);
        g.drawString(label, x + 18, y);
        int lw = g.getFontMetrics().stringWidth(label);
        g.setFont(Theme.mono(Font.BOLD, 11.5f));
        g.setColor(c);
        g.drawString(value, x + 18 + lw + 8, y);
        return x + 18 + lw + 8 + g.getFontMetrics().stringWidth(value) + 28;
    }
}
