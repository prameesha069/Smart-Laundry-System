import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Generic live line chart over simulation time. */
final class TrendChart extends JComponent {
    interface Val { double of(Sample s); }

    static final class Series {
        final String name, fmt;
        final Color color;
        final boolean fill, stepLine;
        final Val val;
        Series(String name, Color color, boolean fill, boolean stepLine, String fmt, Val val) {
            this.name = name; this.color = color; this.fill = fill; this.stepLine = stepLine; this.fmt = fmt; this.val = val;
        }
    }

    private final Supplier<Facility> src;
    private final Series[] series;
    private final int step;
    private final boolean markers;

    TrendChart(Supplier<Facility> src, int step, boolean markers, Series... series) {
        this.src = src;
        this.step = step;
        this.markers = markers;
        this.series = series;
        setPreferredSize(new Dimension(380, 200));
        setMinimumSize(new Dimension(200, 120));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Facility f = src.get();
        List<Sample> s = f.samplesCopy();
        int w = getWidth(), h = getHeight();
        int L = 40, R = 14, T = 34, B = 26;
        int pw = w - L - R, ph = h - T - B;
        double tmax = 60, vmax = 0;
        for (Sample x : s) {
            tmax = Math.max(tmax, x.t);
            for (Series se : series) vmax = Math.max(vmax, se.val.of(x));
        }
        tmax = Math.ceil(tmax / 20.0) * 20.0;
        int ymax = (int) Math.ceil(Math.ceil(vmax / step) * step / 4.0) * 4;
        ymax = Math.max(ymax, step * 2 >= 8 ? step * 2 : 8);

        g.setFont(Theme.mono(Font.PLAIN, 10.5f));
        for (int i = 0; i <= 4; i++) {
            int y = T + ph - i * ph / 4;
            g.setColor(Theme.alpha(Theme.BORDER, i == 0 ? 255 : 140));
            g.drawLine(L, y, L + pw, y);
            g.setColor(Theme.MUTED);
            String lab = String.valueOf(ymax * i / 4);
            g.drawString(lab, L - 8 - g.getFontMetrics().stringWidth(lab), y + 4);
        }
        for (double t = 0; t <= tmax + 0.1; t += 20) {
            int x = L + (int) (t / tmax * pw);
            g.setColor(Theme.alpha(Theme.BORDER, 90));
            g.drawLine(x, T, x, T + ph);
            g.setColor(Theme.MUTED);
            String lab = (int) t + "s";
            g.drawString(lab, x - g.getFontMetrics().stringWidth(lab) / 2, h - 7);
        }
        if (s.size() > 1) for (Series se : series) drawSeries(g, s, se, tmax, ymax, L, T, pw, ph);
        if (markers) {
            marker(g, f.ownerCalledAt, "OWNER CALLED", Theme.AMBER, tmax, L, T, pw, ph, 13);
            marker(g, f.outageResolvedAt, "KIOSKS RESTORED", Theme.GREEN, tmax, L, T, pw, ph, 27);
        }
        Sample last = s.isEmpty() ? null : s.get(s.size() - 1);
        int x = L;
        for (Series se : series) {
            g.setColor(se.color);
            g.fillRoundRect(x, 12, 12, 5, 4, 4);
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10.5f), 0.08f));
            g.setColor(Theme.MUTED);
            g.drawString(se.name, x + 17, 18);
            int tw = g.getFontMetrics().stringWidth(se.name);
            String v = String.format(se.fmt, last == null ? 0.0 : se.val.of(last));
            g.setFont(Theme.mono(Font.BOLD, 12f));
            g.setColor(se.color);
            g.drawString(v, x + 17 + tw + 7, 18);
            x += 17 + tw + 7 + g.getFontMetrics().stringWidth(v) + 20;
        }
        g.dispose();
    }

    private void marker(Graphics2D g, double t, String label, Color c, double tmax, int L, int T, int pw, int ph, int dy) {
        if (t < 0) return;
        int x = L + (int) (t / tmax * pw);
        g.setColor(Theme.alpha(c, 200));
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
        g.drawLine(x, T, x, T + ph);
        g.setStroke(new BasicStroke(1f));
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9.5f), 0.06f));
        int tw = g.getFontMetrics().stringWidth(label);
        g.drawString(label, Math.min(x + 5, L + pw - tw), T + dy);
    }

    private void drawSeries(Graphics2D g, List<Sample> s, Series se, double tmax, int ymax, int L, int T, int pw, int ph) {
        Path2D p = new Path2D.Double();
        double px = 0, py = 0;
        for (int i = 0; i < s.size(); i++) {
            Sample a = s.get(i);
            double x = L + a.t / tmax * pw;
            double y = T + ph - se.val.of(a) / ymax * ph;
            if (i == 0) p.moveTo(x, y);
            else if (se.stepLine) { p.lineTo(x, py); p.lineTo(x, y); }
            else p.lineTo(x, y);
            px = x;
            py = y;
        }
        if (se.fill) {
            Path2D area = new Path2D.Double(p);
            area.lineTo(px, T + ph);
            area.lineTo(L + s.get(0).t / tmax * pw, T + ph);
            area.closePath();
            g.setPaint(new GradientPaint(0, T, Theme.alpha(se.color, 90), 0, T + ph, Theme.alpha(se.color, 5)));
            g.fill(area);
        }
        g.setColor(se.color);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(p);
    }
}
