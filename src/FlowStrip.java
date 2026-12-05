import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.Path2D;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Process-flow strip: Arrived -> Wash queue -> Washing -> Dry queue -> Drying -> Pay queue -> Paying -> Served. */
final class FlowStrip extends JComponent {
    private final Supplier<Facility> src;
    private static final String[] LABELS = {"ARRIVED", "WASH QUEUE", "WASHING", "DRY QUEUE", "DRYING", "PAY QUEUE", "PAYING", "SERVED"};

    FlowStrip(Supplier<Facility> src) {
        this.src = src;
        setPreferredSize(new Dimension(800, 80));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Facility f = src.get();
        int w = getWidth(), h = getHeight();
        int[] v = new int[8];
        String[] sub = new String[8];
        if (f != null) {
            v[0] = f.stats.arrived.get();            sub[0] = "of " + Config.CUSTOMERS;
            v[1] = f.washers.waiting();              sub[1] = "waiting";
            v[2] = f.washers.inUse();                sub[2] = "of " + Config.WASHERS + " machines";
            v[3] = f.dryers.waiting();               sub[3] = "waiting";
            v[4] = f.dryers.inUse();                 sub[4] = "of " + Config.DRYERS + " machines";
            v[5] = f.payQueue.get();                 sub[5] = "waiting";
            v[6] = f.kiosks.inUse();                 sub[6] = "of " + Config.KIOSKS + " kiosks";
            v[7] = f.stats.served.get();             sub[7] = "of " + Config.CUSTOMERS;
        } else {
            for (int i = 0; i < 8; i++) sub[i] = "";
        }
        int n = 8, gap = 26;
        int nw = (w - gap * (n - 1)) / n;
        double now = System.nanoTime() / 1e9;
        for (int i = 0; i < n; i++) {
            int x = i * (nw + gap);
            boolean queue = i == 1 || i == 3 || i == 5;
            Color c;
            if (i == 7) c = Theme.GREEN;
            else if (i == 0) c = Theme.BLUE;
            else if (queue) c = v[i] >= 20 ? Theme.RED : v[i] >= 5 ? Theme.AMBER : Theme.MUTED;
            else c = i == 2 ? Theme.CYAN : i == 4 ? Theme.AMBER : Theme.VIOLET;
            boolean active = v[i] > 0;
            g.setColor(Theme.alpha(c, active ? 30 : 12));
            g.fillRoundRect(x, 2, nw, h - 4, 14, 14);
            g.setColor(Theme.alpha(c, active ? 170 : 70));
            g.setStroke(new BasicStroke(active ? 1.5f : 1f));
            g.drawRoundRect(x, 2, nw, h - 4, 14, 14);
            float lf = 9.5f;
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, lf), 0.1f));
            while (g.getFontMetrics().stringWidth(LABELS[i]) > nw - 16 && lf > 7f) {
                lf -= 0.5f;
                g.setFont(Theme.tracked(Theme.sans(Font.BOLD, lf), 0.1f));
            }
            g.setColor(Theme.MUTED);
            g.drawString(LABELS[i], x + 10, 18);
            boolean showSub = h >= 66;
            int[] fit = Theme.fitValue(18 + 5, showSub ? h - 9 - 11 : h - 8, 28);
            g.setFont(Theme.mono(Font.BOLD, fit[0]));
            g.setColor(active ? c : Theme.DIM);
            g.drawString(String.valueOf(v[i]), x + 10, fit[1]);
            if (showSub) {
                float sf = 10f;
                g.setFont(Theme.sans(Font.PLAIN, sf));
                while (g.getFontMetrics().stringWidth(sub[i]) > nw - 16 && sf > 7f) {
                    sf -= 0.5f;
                    g.setFont(Theme.sans(Font.PLAIN, sf));
                }
                g.setColor(Theme.DIM);
                g.drawString(sub[i], x + 10, h - 9);
            }
            if (i < n - 1) {
                int ax = x + nw + 3, ay = h / 2;
                boolean flow = v[i] > 0 && f != null && f.running;
                g.setColor(Theme.alpha(Theme.DIM, 140));
                g.setStroke(new BasicStroke(1.5f));
                g.drawLine(ax, ay, ax + gap - 8, ay);
                Path2D head = new Path2D.Double();
                head.moveTo(ax + gap - 11, ay - 4);
                head.lineTo(ax + gap - 5, ay);
                head.lineTo(ax + gap - 11, ay + 4);
                g.draw(head);
                if (flow) {
                    double p = (now * 1.2 + i * 0.37) % 1.0;
                    g.setColor(c);
                    g.fillOval((int) (ax + p * (gap - 10)) - 2, ay - 2, 5, 5);
                }
            }
        }
        g.dispose();
    }
}
