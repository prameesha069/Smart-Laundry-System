import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JComponent;

/** Segmented selector (e.g. NORMAL | CONGESTED). */
class Segmented extends JComponent {
    private final String[] labels;
    private final Color accent;
    private final Consumer<Integer> onChange;
    private int sel;
    private Runnable denied;

    Segmented(String[] labels, int sel, Color accent, Consumer<Integer> onChange) {
        this.labels = labels;
        this.sel = sel;
        this.accent = accent;
        this.onChange = onChange;
        int w = 0;
        for (String s : labels) w += Math.max(56, s.length() * 8 + 24);
        setPreferredSize(new Dimension(w + 8, 36));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) {
                    if (denied != null) denied.run();
                    return;
                }
                int x = 4;
                for (int i = 0; i < Segmented.this.labels.length; i++) {
                    int sw = Math.max(56, Segmented.this.labels[i].length() * 8 + 24);
                    if (e.getX() >= x && e.getX() < x + sw) {
                        Segmented.this.sel = i;
                        Segmented.this.onChange.accept(i);
                        repaint();
                        return;
                    }
                    x += sw;
                }
            }
        });
    }

    void onDenied(Runnable r) { denied = r; }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.PANEL);
        g.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g.setColor(Theme.BORDER);
        g.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 11.5f), 0.08f));
        FontMetrics fm = g.getFontMetrics();
        int x = 4;
        for (int i = 0; i < labels.length; i++) {
            int sw = Math.max(56, labels[i].length() * 8 + 24);
            boolean on = i == sel;
            if (on) {
                g.setColor(Theme.alpha(accent, isEnabled() ? 48 : 24));
                g.fillRoundRect(x, 4, sw, h - 9, 10, 10);
                g.setColor(Theme.alpha(accent, isEnabled() ? 200 : 90));
                g.drawRoundRect(x, 4, sw, h - 9, 10, 10);
            }
            g.setColor(on ? (isEnabled() ? accent : Theme.DIM) : (isEnabled() ? Theme.MUTED : Theme.DIM));
            g.drawString(labels[i], x + (sw - fm.stringWidth(labels[i])) / 2, h / 2 + fm.getAscent() / 2 - 1);
            x += sw;
        }
        g.dispose();
    }
}
