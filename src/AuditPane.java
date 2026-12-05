import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/** Live audit trail view (admin page). */
final class AuditPane extends JPanel {
    private final JTextPane pane = new JTextPane() {
        @Override public boolean getScrollableTracksViewportWidth() { return false; }
    };
    private final StyledDocument doc = pane.getStyledDocument();
    private final AttributeSet time = style(Theme.DIM, false), user = style(Theme.CYAN, false), detail = style(new Color(0xC3CEDD), false);

    AuditPane(AuditLog log) {
        super(new BorderLayout());
        setOpaque(false);
        pane.setEditable(false);
        pane.setBackground(Theme.PANEL);
        pane.setBorder(new EmptyBorder(8, 10, 8, 10));
        ((DefaultCaret) pane.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
        JScrollPane sp = new JScrollPane(pane);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.getViewport().setBackground(Theme.PANEL);
        sp.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        sp.getHorizontalScrollBar().setUI(new SlimScrollBarUI());
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 10));
        add(sp, BorderLayout.CENTER);
        setPreferredSize(new Dimension(560, 300));
        for (AuditEntry e : log.snapshot()) write(e);
        log.addListener(e -> SwingUtilities.invokeLater(() -> write(e)));
    }

    private static AttributeSet style(Color c, boolean bold) {
        SimpleAttributeSet s = new SimpleAttributeSet();
        StyleConstants.setForeground(s, c);
        StyleConstants.setBold(s, bold);
        StyleConstants.setFontFamily(s, Theme.MONO);
        StyleConstants.setFontSize(s, 12);
        return s;
    }

    private void write(AuditEntry e) {
        Color c = e.action.startsWith("LOGIN_F") || e.action.equals("LOCKED") || e.action.equals("ESTOP") || e.action.equals("LOGIN_BLOCKED") ? Theme.RED
                : e.action.equals("DENIED") ? Theme.AMBER : e.action.equals("LOGIN") ? Theme.GREEN : e.action.equals("START") ? Theme.CYAN
                : e.action.equals("LOGOUT") ? Theme.MUTED : Theme.BLUE;
        try {
            doc.insertString(doc.getLength(), new SimpleDateFormat("HH:mm:ss").format(new Date(e.time)) + "  ", time);
            doc.insertString(doc.getLength(), String.format("%-8s ", e.user), user);
            doc.insertString(doc.getLength(), String.format("%-11s ", e.action), style(c, true));
            doc.insertString(doc.getLength(), e.detail + "\n", detail);
        } catch (BadLocationException ignored) { }
        pane.setCaretPosition(doc.getLength());
    }
}
