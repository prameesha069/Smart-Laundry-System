import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Horizontal bars: average waiting / total time per customer. */
final class WaitBars extends JComponent {
    private final Supplier<Facility> src;

    WaitBars(Supplier<Facility> src) {
        this.src = src;
        setPreferredSize(new Dimension(300, 160));
        setMinimumSize(new Dimension(200, 110));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Stats s = src.get().stats;
        String[] names = {"WASH QUEUE WAIT", "DRY QUEUE WAIT", "PAYMENT WAIT", "TOTAL / CUSTOMER"};
        double[] v = {s.avgWashWaitSec(), s.avgDryWaitSec(), s.avgPayWaitSec(), s.avgTotalSec()};
        Color[] c = {Theme.CYAN, Theme.AMBER, Theme.VIOLET, Theme.GREEN};
        double max = 5;
        for (double d : v) max = Math.max(max, d);
        int w = getWidth(), h = getHeight();
        int rowH = Math.max(34, h / 4);
        for (int i = 0; i < 4; i++) {
            int y = i * rowH + 4;
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10.5f), 0.1f));
            g.setColor(Theme.MUTED);
            g.drawString(names[i], 2, y + 12);
            String val = String.format("%.2f s", v[i]);
            g.setFont(Theme.mono(Font.BOLD, 13f));
            g.setColor(c[i]);
            g.drawString(val, w - 2 - g.getFontMetrics().stringWidth(val), y + 13);
            g.setColor(Theme.alpha(Theme.DIM, 110));
            g.fillRoundRect(2, y + 20, w - 6, 8, 8, 8);
            g.setColor(c[i]);
            g.fillRoundRect(2, y + 20, Math.max(2, (int) ((w - 6) * v[i] / max)), 8, 8, 8);
        }
        g.dispose();
    }
}
