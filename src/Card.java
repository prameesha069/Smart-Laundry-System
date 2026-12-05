import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Rounded panel with a title bar, used for every dashboard section. */
class Card extends JPanel {
    private final String title;
    private final Color accent;
    volatile String badge = "";

    Card(String title, Color accent) {
        this.title = title;
        this.accent = accent;
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(42, 14, 14, 14));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        RoundRectangle2D r = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 16, 16);
        g.setColor(Theme.CARD);
        g.fill(r);
        g.setColor(Theme.BORDER);
        g.setStroke(new BasicStroke(1f));
        g.draw(r);
        g.setColor(accent);
        g.fillRoundRect(13, 14, 4, 15, 3, 3);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 11.5f), 0.14f));
        g.setColor(Theme.TEXT);
        String t = title;
        FontMetrics tf = g.getFontMetrics();
        int maxTitle = w - 25 - 14;
        while (tf.stringWidth(t) > maxTitle && t.length() > 4) t = t.substring(0, t.length() - 2);   // never run past the card
        if (!t.equals(title)) t = t.trim() + "...";
        g.drawString(t, 25, 26);
        String b = badge;
        if (b != null && !b.isEmpty()) {
            g.setFont(Theme.mono(Font.PLAIN, 11f));
            FontMetrics fm = g.getFontMetrics();
            int room = w - 25 - tf.stringWidth(t) - 14 - 18;       // space left of the title
            while (fm.stringWidth(b) > room && b.contains("|")) b = b.substring(0, b.lastIndexOf('|')).trim();   // drop details first
            if (fm.stringWidth(b) <= room) {
                g.setColor(Theme.MUTED);
                g.drawString(b, w - 14 - fm.stringWidth(b), 26);
            }
        }
        g.dispose();
    }
}
