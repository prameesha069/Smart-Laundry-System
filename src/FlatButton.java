import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

/** Flat rounded button. */
class FlatButton extends JComponent {
    private String text;
    private final Color color;
    private final Runnable action;
    private boolean hover;
    private Runnable denied;

    FlatButton(String text, Color color, int width, Runnable action) {
        this.text = text;
        this.color = color;
        this.action = action;
        setPreferredSize(new Dimension(width, 36));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) {
                if (isEnabled()) FlatButton.this.action.run();
                else if (denied != null) denied.run();
            }
        });
    }

    void setText(String t) { text = t; repaint(); }

    /** Called when the user clicks the button while it is disabled (used to report 'access denied'). */
    void onDenied(Runnable r) { denied = r; }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        Color fill = isEnabled() ? (hover ? color.brighter() : color) : Theme.alpha(Theme.DIM, 120);
        g.setColor(fill);
        g.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 11.5f), 0.1f));
        g.setColor(isEnabled() ? Theme.BG : Theme.MUTED);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (w - fm.stringWidth(text)) / 2, h / 2 + fm.getAscent() / 2 - 1);
        g.dispose();
    }
}
