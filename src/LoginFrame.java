import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;

/** Sign-in window: branded animated panel on the left, form on the right. */
final class LoginFrame extends JFrame {
    private final AuthService auth;
    private final Consumer<Session> onSuccess;
    private final JTextField userField = new JTextField();
    private final JPasswordField passField = new JPasswordField();
    private final JLabel error = new JLabel(" ");
    private javax.swing.Timer lockTimer;
    private long lockedUntil;

    LoginFrame(AuthService auth, Consumer<Session> onSuccess) {
        super("Smart Laundry Control Center - Sign in");
        this.auth = auth;
        this.onSuccess = onSuccess;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());

        JPanel brand = new JPanel() {
            @Override protected void paintComponent(Graphics g0) { paintBrand((Graphics2D) g0.create(), getWidth(), getHeight()); }
        };
        brand.setPreferredSize(new Dimension(470, 640));
        add(brand, BorderLayout.WEST);
        new javax.swing.Timer(40, e -> brand.repaint()).start();

        JPanel form = new JPanel();
        form.setBackground(Theme.BG);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(54, 56, 30, 56));
        form.add(label("Welcome back", Theme.sans(Font.BOLD, 28f), Theme.TEXT));
        form.add(label("Sign in to the Smart Laundry control center", Theme.sans(Font.PLAIN, 13.5f), Theme.MUTED));
        form.add(space(30));
        form.add(label("USERNAME", Theme.tracked(Theme.sans(Font.BOLD, 10.5f), 0.14f), Theme.MUTED));
        form.add(space(6));
        styleField(userField);
        form.add(userField);
        form.add(space(16));
        form.add(label("PASSWORD", Theme.tracked(Theme.sans(Font.BOLD, 10.5f), 0.14f), Theme.MUTED));
        form.add(space(6));
        styleField(passField);
        form.add(passField);
        form.add(space(8));
        error.setFont(Theme.sans(Font.PLAIN, 12.5f));
        error.setForeground(Theme.RED);
        error.setAlignmentX(0f);
        form.add(error);
        form.add(space(8));
        FlatButton signIn = new FlatButton("SIGN IN", Theme.CYAN, 380, this::attempt);
        signIn.setPreferredSize(new Dimension(380, 46));
        signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        signIn.setAlignmentX(0f);
        form.add(signIn);
        form.add(space(26));
        form.add(label("DEMO ACCOUNTS  (CLICK TO FILL)", Theme.tracked(Theme.sans(Font.BOLD, 10.5f), 0.14f), Theme.MUTED));
        form.add(space(8));
        for (User u : auth.users()) {
            form.add(new DemoChip(u.role.label + "  -  " + u.fullName, u.username + "  /  " + AuthService.demoPassword(u.username), u.role.color(), () -> {
                userField.setText(u.username);
                passField.setText(AuthService.demoPassword(u.username));
                error.setText(" ");
                passField.requestFocusInWindow();
            }));
            form.add(space(8));
        }
        form.add(Box.createVerticalGlue());
        form.add(label("Authorized personnel only  |  all activity is recorded in the audit trail", Theme.sans(Font.PLAIN, 11f), Theme.DIM));
        add(form, BorderLayout.CENTER);

        userField.addActionListener(e -> passField.requestFocusInWindow());
        passField.addActionListener(e -> attempt());
        setSize(1020, 660);
        setLocationRelativeTo(null);
    }

    private static JLabel label(String text, Font f, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(0f);
        return l;
    }

    private static JComponent space(int h) {
        JComponent c = (JComponent) Box.createRigidArea(new Dimension(0, h));
        c.setAlignmentX(0f);
        return c;
    }

    private static void styleField(JTextField f) {
        f.setOpaque(true);
        f.setBackground(Theme.PANEL);
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.CYAN);
        f.setSelectionColor(Theme.alpha(Theme.CYAN, 90));
        f.setFont(Theme.sans(Font.PLAIN, 15f));
        f.setPreferredSize(new Dimension(380, 46));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        f.setAlignmentX(0f);
        final Border normal = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER, 1), new EmptyBorder(0, 14, 0, 14));
        final Border focus = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.CYAN, 1), new EmptyBorder(0, 14, 0, 14));
        f.setBorder(normal);
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { f.setBorder(focus); }
            @Override public void focusLost(FocusEvent e) { f.setBorder(normal); }
        });
    }

    private void attempt() {
        if (lockedUntil > System.currentTimeMillis()) return;
        LoginResult r = auth.login(userField.getText(), new String(passField.getPassword()));
        if (r.session != null) {
            if (lockTimer != null) lockTimer.stop();
            dispose();
            onSuccess.accept(r.session);
            return;
        }
        error.setText(r.error);
        passField.setText("");
        if (r.lockedMs > 0) {
            lockedUntil = System.currentTimeMillis() + r.lockedMs;
            if (lockTimer != null) lockTimer.stop();
            lockTimer = new javax.swing.Timer(250, e -> {
                long left = lockedUntil - System.currentTimeMillis();
                if (left <= 0) { error.setText(" "); ((javax.swing.Timer) e.getSource()).stop(); }
                else error.setText("Account locked - try again in " + (left + 999) / 1000 + " s");
            });
            lockTimer.start();
        }
    }

    /** Left-hand brand panel with an animated washing-machine drum. */
    private void paintBrand(Graphics2D g, int w, int h) {
        Theme.aa(g);
        g.setPaint(new GradientPaint(0, 0, new Color(0x0B2030), w, h, new Color(0x070B12)));
        g.fillRect(0, 0, w, h);
        double now = System.nanoTime() / 1e9;
        // soft glow
        g.setPaint(new RadialGradientPaint(w * 0.5f, h * 0.42f, 260f, new float[]{0f, 1f}, new Color[]{Theme.alpha(Theme.CYAN, 55), Theme.alpha(Theme.CYAN, 0)}));
        g.fillRect(0, 0, w, h);
        int cx = w / 2, cy = (int) (h * 0.40), rad = 118;
        g.setColor(Theme.alpha(Theme.CYAN, 30));
        g.setStroke(new BasicStroke(1.5f));
        for (int i = 1; i <= 3; i++) g.drawOval(cx - rad - i * 26, cy - rad - i * 26, 2 * (rad + i * 26), 2 * (rad + i * 26));
        g.setColor(new Color(0x0A111C));
        g.fillOval(cx - rad - 10, cy - rad - 10, 2 * rad + 20, 2 * rad + 20);
        g.setStroke(new BasicStroke(8f));
        g.setColor(Theme.CYAN);
        g.drawOval(cx - rad - 10, cy - rad - 10, 2 * rad + 20, 2 * rad + 20);
        Shape old = g.getClip();
        g.setClip(new Ellipse2D.Double(cx - rad, cy - rad, 2 * rad, 2 * rad));
        Path2D wave = new Path2D.Double();
        wave.moveTo(cx - rad, cy + rad);
        for (int x = cx - rad; x <= cx + rad; x += 3) wave.lineTo(x, cy + 24 + Math.sin(x * 0.045 + now * 2.2) * 9);
        wave.lineTo(cx + rad, cy + rad);
        wave.closePath();
        g.setColor(Theme.alpha(Theme.CYAN, 95));
        g.fill(wave);
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.alpha(Theme.CYAN, 210));
        for (int i = 0; i < 3; i++) {
            double a = now * 1.6 + i * 2 * Math.PI / 3;
            g.drawLine(cx, cy, (int) (cx + Math.cos(a) * rad * 0.86), (int) (cy + Math.sin(a) * rad * 0.86));
        }
        g.fillOval(cx - 9, cy - 9, 18, 18);
        g.setClip(old);

        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 28f), 0.1f));
        g.setColor(Theme.TEXT);
        String t = "SMART LAUNDRY";
        g.drawString(t, cx - g.getFontMetrics().stringWidth(t) / 2, (int) (h * 0.73));
        g.setFont(Theme.tracked(Theme.sans(Font.PLAIN, 12.5f), 0.22f));
        g.setColor(Theme.CYAN);
        t = "INDUSTRIAL IoT CONTROL CENTER";
        g.drawString(t, cx - g.getFontMetrics().stringWidth(t) / 2, (int) (h * 0.73) + 26);
        String[] pts = {"Real-time equipment monitoring", "Concurrent operations, live floor plan", "Role-based access and full audit trail"};
        g.setFont(Theme.sans(Font.PLAIN, 13.5f));
        for (int i = 0; i < pts.length; i++) {
            int y = (int) (h * 0.73) + 66 + i * 26;
            g.setColor(Theme.alpha(Theme.GREEN, 220));
            g.fillOval(cx - 130, y - 8, 8, 8);
            g.setColor(Theme.MUTED);
            g.drawString(pts[i], cx - 114, y);
        }
        g.dispose();
    }
}
