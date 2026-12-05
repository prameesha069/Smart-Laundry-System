import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/** Big KPI tile (label, large value, small sub-line). Layout adapts to the tile height, so text never overlaps. */
class KpiTile extends JComponent {
    private final String label;
    private final Color accent;
    private volatile String value = "--";
    private volatile String sub = "";

    KpiTile(String label, Color accent) {
        this.label = label;
        this.accent = accent;
        setPreferredSize(new Dimension(200, 80));
        setMinimumSize(new Dimension(120, 60));
    }

    void set(String value, String sub) { this.value = value; this.sub = sub; }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        RoundRectangle2D r = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 16, 16);
        g.setPaint(new GradientPaint(0, 0, Theme.CARD_HI, 0, h, Theme.CARD));
        g.fill(r);
        g.setColor(Theme.BORDER);
        g.draw(r);
        g.setColor(accent);
        g.fillRoundRect(0, 14, 4, Math.max(8, h - 28), 4, 4);

        // label: shrink the font if the text is wider than the tile
        float lf = 11f;
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, lf), 0.1f));
        while (g.getFontMetrics().stringWidth(label) > w - 30 && lf > 8f) {
            lf -= 0.5f;
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, lf), 0.1f));
        }
        g.setColor(Theme.MUTED);
        g.drawString(label, 18, 18);

        boolean showSub = h >= 62;
        int subBase = h - 9;
        int[] fit = Theme.fitValue(18 + 6, showSub ? subBase - 12 : h - 7, 36);
        int size = fit[0];
        g.setFont(Theme.mono(Font.BOLD, size));
        FontMetrics fm = g.getFontMetrics();
        while (fm.stringWidth(value) > w - 34 && size > 12) {      // also shrink if the number is too wide
            size--;
            g.setFont(Theme.mono(Font.BOLD, size));
            fm = g.getFontMetrics();
        }
        g.setColor(accent);
        g.drawString(value, 18, fit[1]);
        if (showSub) {
            float sf = 11.5f;
            g.setFont(Theme.sans(Font.PLAIN, sf));
            while (g.getFontMetrics().stringWidth(sub) > w - 30 && sf > 8f) {
                sf -= 0.5f;
                g.setFont(Theme.sans(Font.PLAIN, sf));
            }
            g.setColor(Theme.MUTED);
            g.drawString(sub, 18, subBase);
        }
        g.dispose();
    }
}
