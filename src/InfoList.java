import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Label / value list used for the statistics panels. Row = {label, value} or {label, value, colour}. */
final class InfoList extends JComponent {
    private final Supplier<List<String[]>> rows;

    InfoList(Supplier<List<String[]>> rows) {
        this.rows = rows;
        setPreferredSize(new Dimension(260, 200));
        setMinimumSize(new Dimension(200, 100));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        List<String[]> r = rows.get();
        int w = getWidth(), h = getHeight();
        int rh = Math.max(24, Math.min(36, h / Math.max(1, r.size())));
        for (int i = 0; i < r.size(); i++) {
            int y = i * rh;
            g.setColor(Theme.alpha(Theme.BORDER, 150));
            g.drawLine(0, y + rh - 1, w, y + rh - 1);
            g.setFont(Theme.sans(Font.PLAIN, 12.5f));
            g.setColor(Theme.MUTED);
            g.drawString(r.get(i)[0], 2, y + rh / 2 + 5);
            Color c = Theme.TEXT;
            if (r.get(i).length > 2) c = "g".equals(r.get(i)[2]) ? Theme.GREEN : "r".equals(r.get(i)[2]) ? Theme.RED : "a".equals(r.get(i)[2]) ? Theme.AMBER : "c".equals(r.get(i)[2]) ? Theme.CYAN : Theme.TEXT;
            g.setFont(Theme.mono(Font.BOLD, 13f));
            g.setColor(c);
            g.drawString(r.get(i)[1], w - 2 - g.getFontMetrics().stringWidth(r.get(i)[1]), y + rh / 2 + 5);
        }
        g.dispose();
    }
}
