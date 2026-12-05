import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Semicircular power gauge + energy counter. The arc, number and labels are sized from the available height. */
final class PowerGauge extends JComponent {
    private final Supplier<Facility> src;
    private static final double MAX_KW = 20;

    PowerGauge(Supplier<Facility> src) {
        this.src = src;
        setPreferredSize(new Dimension(200, 120));
        setMinimumSize(new Dimension(150, 90));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Facility f = src.get();
        double kw = f == null ? 0 : f.currentKw();
        double kwh = f == null ? 0 : f.energyKwh();
        int w = getWidth(), h = getHeight();
        int bottomPad = 22;                                   // room for the energy counter
        int arcH = h - bottomPad - 8;                         // the 240-degree arc is 1.5 radii tall
        int rad = Math.max(22, Math.min(w / 2 - 16, (int) ((arcH - 10) / 1.5)));
        int cx = w / 2, cy = 10 + rad;
        double ratio = Math.min(1, kw / MAX_KW);
        float stroke = Math.max(7f, Math.min(12f, rad / 5f));
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.alpha(Theme.DIM, 110));
        g.draw(new Arc2D.Double(cx - rad, cy - rad, 2 * rad, 2 * rad, 210, -240, Arc2D.OPEN));
        Color c = ratio < 0.5 ? Theme.GREEN : ratio < 0.8 ? Theme.AMBER : Theme.RED;
        if (ratio > 0.005) {
            g.setColor(c);
            g.draw(new Arc2D.Double(cx - rad, cy - rad, 2 * rad, 2 * rad, 210, -240 * ratio, Arc2D.OPEN));
        }

        // value (and unit) in the middle of the arc
        boolean roomy = rad >= 52;
        int size = (int) Math.max(14, Math.min(30, rad * 0.5));
        String v = String.format("%.1f", kw);
        g.setFont(Theme.mono(Font.BOLD, size));
        FontMetrics fm = g.getFontMetrics();
        if (roomy) {
            g.setColor(Theme.TEXT);
            g.drawString(v, cx - fm.stringWidth(v) / 2, cy + (int) (size * 0.30));
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10f), 0.12f));
            g.setColor(Theme.MUTED);
            String u = "kW LIVE";
            g.drawString(u, cx - g.getFontMetrics().stringWidth(u) / 2, cy + (int) (size * 0.30) + 16);
        } else {
            String vu = v + " kW";
            g.setColor(Theme.TEXT);
            g.drawString(vu, cx - fm.stringWidth(vu) / 2, cy + (int) (size * 0.35));
        }

        // scale ends, level with the arc ends
        g.setFont(Theme.mono(Font.PLAIN, 9.5f));
        g.setColor(Theme.MUTED);
        int endY = cy + rad / 2 + 14;
        g.drawString("0", cx - rad - 2, endY);
        String mx = String.valueOf((int) MAX_KW);
        g.drawString(mx, cx + rad - g.getFontMetrics().stringWidth(mx) + 4, endY);

        // energy counter at the very bottom
        g.setFont(Theme.mono(Font.BOLD, 12f));
        g.setColor(Theme.CYAN);
        String e = String.format("%.3f kWh", kwh);
        g.drawString(e, cx - g.getFontMetrics().stringWidth(e) / 2, h - 5);
        g.dispose();
    }
}
