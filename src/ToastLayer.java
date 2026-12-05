import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/** Slide-in notification toasts (drawn on the frame's glass pane; mouse events pass through). */
final class ToastLayer extends JComponent {
    private static final class Toast {
        final String title, msg;
        final Color color;
        final long born = System.nanoTime();
        Toast(String title, String msg, Color color) { this.title = title; this.msg = msg; this.color = color; }
    }

    private final List<Toast> toasts = new ArrayList<>();

    void push(String title, String msg, Color color) {
        toasts.add(new Toast(title, msg, color));
        if (toasts.size() > 4) toasts.remove(0);
        repaint();
    }

    boolean active() { return !toasts.isEmpty(); }

    /** Removes expired toasts; returns true if anything changed (the caller then repaints once more to clear the area). */
    boolean tick() {
        long now = System.nanoTime();
        return toasts.removeIf(t -> (now - t.born) / 1e6 > 4800);
    }

    @Override public boolean contains(int x, int y) { return false; }     // never steal mouse events

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        long now = System.nanoTime();
        int cw = 340, ch = 62, x0 = getWidth() - cw - 22, y = 92;
        for (Toast t : toasts) {
            double age = (now - t.born) / 1e6;
            double in = Math.min(1, age / 280.0), out = Math.min(1, (4800 - age) / 500.0);
            double a = Math.max(0, Math.min(in, out));
            int x = x0 + (int) ((1 - in) * 60);
            g.setColor(Theme.alpha(new Color(0x0B121C), (int) (240 * a)));
            g.fillRoundRect(x, y, cw, ch, 14, 14);
            g.setColor(Theme.alpha(t.color, (int) (200 * a)));
            g.setStroke(new BasicStroke(1.4f));
            g.drawRoundRect(x, y, cw, ch, 14, 14);
            g.fillRoundRect(x, y + 10, 4, ch - 20, 4, 4);
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 11f), 0.1f));
            g.setColor(Theme.alpha(t.color, (int) (255 * a)));
            g.drawString(t.title.toUpperCase(), x + 18, y + 24);
            g.setFont(Theme.sans(Font.PLAIN, 12.5f));
            g.setColor(Theme.alpha(Theme.TEXT, (int) (230 * a)));
            String m = t.msg;
            while (g.getFontMetrics().stringWidth(m) > cw - 34 && m.length() > 4) m = m.substring(0, m.length() - 4) + "...";
            g.drawString(m, x + 18, y + 46);
            y += ch + 10;
        }
        g.dispose();
    }
}
