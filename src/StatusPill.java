import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import javax.swing.JComponent;

/** Status pill with a (pulsing) LED. */
class StatusPill extends JComponent {
    private volatile String text = "STANDBY";
    private volatile Color color = Theme.MUTED;
    private volatile boolean pulse;

    StatusPill() { setPreferredSize(new Dimension(128, 36)); }

    void set(String text, Color color, boolean pulse) {
        this.text = text;
        this.color = color;
        this.pulse = pulse;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        Color c = color;
        g.setColor(Theme.alpha(c, 30));
        g.fillRoundRect(0, 0, w - 1, h - 1, h, h);
        g.setColor(Theme.alpha(c, 150));
        g.drawRoundRect(0, 0, w - 1, h - 1, h, h);
        double t = System.nanoTime() / 1e9;
        int a = pulse ? (int) (140 + 115 * Math.sin(t * 5)) : 255;
        g.setColor(Theme.alpha(c, 70));
        g.fillOval(13, h / 2 - 8, 16, 16);
        g.setColor(Theme.alpha(c, a));
        g.fillOval(17, h / 2 - 4, 8, 8);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 11.5f), 0.12f));
        g.setColor(c);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, 36, h / 2 + fm.getAscent() / 2 - 1);
        g.dispose();
    }
}
