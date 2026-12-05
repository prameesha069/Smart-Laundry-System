import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

/** Sidebar navigation item. */
final class NavButton extends JComponent {
    private final String text, key;
    private boolean selected, hover;

    NavButton(String text, String key, Runnable action) {
        this.text = text;
        this.key = key;
        setPreferredSize(new Dimension(226, 40));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) { action.run(); }
        });
    }

    void setSelected(boolean b) { selected = b; repaint(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        if (selected) {
            g.setColor(Theme.alpha(Theme.CYAN, 28));
            g.fillRoundRect(10, 3, w - 20, h - 6, 12, 12);
            g.setColor(Theme.CYAN);
            g.fillRoundRect(10, 10, 4, h - 20, 4, 4);
        } else if (hover) {
            g.setColor(Theme.alpha(Color.WHITE, 10));
            g.fillRoundRect(10, 3, w - 20, h - 6, 12, 12);
        }
        g.setFont(Theme.sans(Font.BOLD, 14f));
        g.setColor(selected ? Theme.CYAN : Theme.MUTED);
        g.drawString(text, 28, h / 2 + 5);
        g.setFont(Theme.mono(Font.PLAIN, 11f));
        g.setColor(Theme.DIM);
        g.drawString(key, w - 30, h / 2 + 4);
        g.dispose();
    }
}
