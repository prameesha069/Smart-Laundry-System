import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComponent;
import javax.swing.JViewport;
import javax.swing.Scrollable;

/** Requirement checklist (report page). Lives inside a scroll pane, so it is readable in any window size. */
final class ReqPanel extends JComponent implements Scrollable {
    private static final int ROW = 40;
    private final Supplier<Facility> src;

    ReqPanel(Supplier<Facility> src) {
        this.src = src;
        setPreferredSize(new Dimension(420, 17 * ROW));
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 24; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return 160; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() {
        Container p = getParent();
        return p instanceof JViewport && p.getHeight() >= getPreferredSize().height;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        if (src.get().aborted) {
            g.setFont(Theme.sans(Font.BOLD, 15f));
            g.setColor(Theme.RED);
            g.drawString("RUN ABORTED BY EMERGENCY STOP", 4, 28);
            g.setFont(Theme.sans(Font.PLAIN, 12.5f));
            g.setColor(Theme.MUTED);
            g.drawString("Run the simulation again to verify the requirements.", 4, 52);
            g.dispose();
            return;
        }
        List<Req> list = Req.evaluate(src.get());
        int w = getWidth(), h = getHeight();
        int rh = Math.max(ROW, Math.min(48, h / list.size()));
        int y = 0;
        for (Req q : list) {
            if (q.status == -1) {
                g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10.5f), 0.14f));
                g.setColor(Theme.CYAN);
                g.drawString(q.title, 2, y + rh - 8);
                g.setColor(Theme.alpha(Theme.CYAN, 60));
                g.drawLine(0, y + rh - 2, w, y + rh - 2);
            } else {
                Color c = q.status == 1 ? Theme.GREEN : q.status == 2 ? Theme.AMBER : Theme.DIM;
                g.setColor(Theme.alpha(c, 40));
                g.fillOval(4, y + rh / 2 - 9, 18, 18);
                g.setColor(c);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (q.status == 1) {
                    g.drawLine(9, y + rh / 2, 12, y + rh / 2 + 3);
                    g.drawLine(12, y + rh / 2 + 3, 18, y + rh / 2 - 4);
                } else {
                    g.fillOval(9, y + rh / 2 - 3, 6, 6);
                }
                g.setFont(Theme.sans(Font.BOLD, 13f));
                g.setColor(q.status == 0 ? Theme.MUTED : Theme.TEXT);
                g.drawString(q.title, 32, y + rh / 2 - 1);
                float ef = 11.5f;
                g.setFont(Theme.sans(Font.PLAIN, ef));
                while (g.getFontMetrics().stringWidth(q.evidence) > w - 40 && ef > 8f) {
                    ef -= 0.5f;
                    g.setFont(Theme.sans(Font.PLAIN, ef));
                }
                g.setColor(Theme.MUTED);
                g.drawString(q.evidence, 32, y + rh / 2 + 14);
            }
            y += rh;
        }
        g.dispose();
    }
}
