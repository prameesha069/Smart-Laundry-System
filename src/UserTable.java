import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** User account list (admin page). Three columns (user, role, status) so it stays readable in a narrow card. */
final class UserTable extends JComponent {
    private final Supplier<List<User>> users;
    private final Supplier<User> me;

    UserTable(Supplier<List<User>> users, Supplier<User> me) {
        this.users = users;
        this.me = me;
        setPreferredSize(new Dimension(400, 230));
        setMinimumSize(new Dimension(340, 180));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth();
        int statusX = w - 96;
        int roleX = Math.max(190, statusX - 14 - 134);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9.5f), 0.12f));
        g.setColor(Theme.DIM);
        g.drawString("USER", 0, 14);
        g.drawString("ROLE", roleX, 14);
        g.drawString("STATUS", statusX, 14);
        g.setColor(Theme.BORDER);
        g.drawLine(0, 22, w, 22);
        int y = 26, rh = 60;
        for (User u : users.get()) {
            Color c = u.role.color();
            g.setColor(Theme.alpha(c, 50));
            g.fillOval(0, y + 10, 38, 38);
            g.setColor(c);
            g.setStroke(new BasicStroke(1.8f));
            g.drawOval(0, y + 10, 38, 38);
            g.setFont(Theme.sans(Font.BOLD, 13f));
            g.drawString(u.initials(), 19 - g.getFontMetrics().stringWidth(u.initials()) / 2, y + 34);

            int textMax = roleX - 50 - 8;
            g.setFont(Theme.sans(Font.BOLD, 13f));
            g.setColor(Theme.TEXT);
            g.drawString(fit(g, u.fullName, textMax), 50, y + 26);
            g.setFont(Theme.mono(Font.PLAIN, 11f));
            g.setColor(Theme.MUTED);
            g.drawString(fit(g, u.username + " \u00B7 " + u.department, textMax), 50, y + 43);

            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9.5f), 0.06f));
            String rl = u.role.label.toUpperCase();
            int pw = g.getFontMetrics().stringWidth(rl) + 18;
            g.setColor(Theme.alpha(c, 30));
            g.fillRoundRect(roleX, y + 20, pw, 24, 12, 12);
            g.setColor(c);
            g.drawString(rl, roleX + 9, y + 36);

            boolean online = me.get() == u;
            g.setColor(online ? Theme.GREEN : Theme.DIM);
            g.fillOval(statusX, y + 21, 9, 9);
            g.setFont(Theme.mono(Font.BOLD, 11.5f));
            g.drawString(online ? "ONLINE" : "OFFLINE", statusX + 15, y + 30);
            g.setFont(Theme.sans(Font.PLAIN, 10.5f));
            g.setColor(Theme.MUTED);
            String last = u.lastLogin == 0 ? "never signed in" : new SimpleDateFormat("dd MMM HH:mm").format(new Date(u.lastLogin));
            g.drawString(last, statusX, y + 46);
            g.setColor(Theme.alpha(Theme.BORDER, 150));
            g.drawLine(0, y + rh - 1, w, y + rh - 1);
            y += rh;
        }
        g.dispose();
    }

    /** Cuts the text with an ellipsis so it fits the given width. */
    private static String fit(Graphics2D g, String s, int max) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(s) <= max) return s;
        while (s.length() > 3 && fm.stringWidth(s + "...") > max) s = s.substring(0, s.length() - 1);
        return s + "...";
    }
}
