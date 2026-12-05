import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import javax.swing.JComponent;

/** Which role may do what. */
final class RoleMatrix extends JComponent {
    private static final String[] PERMS = {"View all monitoring pages", "Screenshots and report export", "Start simulation, set scenario",
            "Emergency stop (E-STOP)", "User accounts and audit trail"};

    RoleMatrix() {
        setPreferredSize(new Dimension(400, 230));
        setMinimumSize(new Dimension(360, 190));
    }

    private static boolean allowed(int perm, Role r) {
        return perm <= 1 || (perm <= 3 ? r.canControl : r.canAdmin);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        int w = getWidth();
        Role[] roles = Role.values();
        int colW = 72, labW = w - colW * 3;
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9f), 0.06f));
        for (int i = 0; i < 3; i++) {
            g.setColor(roles[i].color());
            String s = roles[i] == Role.VIEWER ? "AUDITOR" : roles[i] == Role.OPERATOR ? "OPERATOR" : "ADMIN";
            g.drawString(s, labW + i * colW + (colW - g.getFontMetrics().stringWidth(s)) / 2, 14);
        }
        g.setColor(Theme.BORDER);
        g.drawLine(0, 22, w, 22);
        int rh = 38;
        for (int p = 0; p < PERMS.length; p++) {
            int y = 24 + p * rh;
            g.setFont(Theme.sans(Font.PLAIN, 12.5f));
            g.setColor(Theme.TEXT);
            g.drawString(PERMS[p], 0, y + rh / 2 + 4);
            for (int i = 0; i < 3; i++) {
                int cx = labW + i * colW + colW / 2, cy = y + rh / 2;
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (allowed(p, roles[i])) {
                    g.setColor(Theme.GREEN);
                    g.drawLine(cx - 6, cy, cx - 2, cy + 4);
                    g.drawLine(cx - 2, cy + 4, cx + 6, cy - 5);
                } else {
                    g.setColor(Theme.DIM);
                    g.drawLine(cx - 5, cy, cx + 5, cy);
                }
            }
            g.setColor(Theme.alpha(Theme.BORDER, 130));
            g.drawLine(0, y + rh - 1, w, y + rh - 1);
        }
        g.dispose();
    }
}
