import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

/** Clickable demo-account chip on the sign-in screen. */
final class DemoChip extends JComponent {
    private final String title, sub;
    private final Color color;
    private boolean hover;

    DemoChip(String title, String sub, Color color, Runnable onClick) {
        this.title = title;
        this.sub = sub;
        this.color = color;
        setPreferredSize(new Dimension(380, 50));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        setAlignmentX(0f);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) { onClick.run(); }
        });
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.alpha(color, hover ? 34 : 18));
        g.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g.setColor(Theme.alpha(color, hover ? 190 : 90));
        g.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g.setColor(color);
        g.fillOval(14, h / 2 - 5, 10, 10);
        g.setFont(Theme.sans(Font.BOLD, 13f));
        g.setColor(Theme.TEXT);
        g.drawString(title, 36, h / 2 - 3);
        g.setFont(Theme.mono(Font.PLAIN, 11.5f));
        g.setColor(Theme.MUTED);
        g.drawString(sub, 36, h / 2 + 13);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9.5f), 0.1f));
        g.setColor(color);
        String t = "CLICK TO FILL";
        g.drawString(t, w - 14 - g.getFontMetrics().stringWidth(t), h / 2 + 4);
        g.dispose();
    }
}
