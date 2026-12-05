import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import javax.swing.JComponent;

/** Signed-in user card at the bottom of the sidebar. */
final class UserCard extends JComponent {
    private final Session session;

    UserCard(Session session) {
        this.session = session;
        setPreferredSize(new Dimension(190, 62));
        setMaximumSize(new Dimension(190, 62));
        setAlignmentX(0f);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth(), h = getHeight();
        Color c = session.user.role.color();
        g.setColor(Theme.alpha(c, 18));
        g.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g.setColor(Theme.alpha(c, 90));
        g.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
        g.setColor(Theme.alpha(c, 50));
        g.fillOval(9, h / 2 - 20, 40, 40);
        g.setColor(c);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(9, h / 2 - 20, 40, 40);
        g.setFont(Theme.sans(Font.BOLD, 14f));
        String ini = session.user.initials();
        g.drawString(ini, 29 - g.getFontMetrics().stringWidth(ini) / 2, h / 2 + 5);
        g.setFont(Theme.sans(Font.BOLD, 12.5f));
        g.setColor(Theme.TEXT);
        g.drawString(session.user.fullName, 58, 24);
        g.setFont(Theme.sans(Font.BOLD, 10.5f));
        g.setColor(c);
        g.drawString(session.user.role.label, 58, 38);
        long s = (System.currentTimeMillis() - session.start) / 1000;
        g.setFont(Theme.mono(Font.PLAIN, 10.5f));
        g.setColor(Theme.MUTED);
        g.drawString(String.format("session %02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60), 58, 53);
        g.dispose();
    }
}
