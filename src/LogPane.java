import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.border.EmptyBorder;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/** Scrolling, colour-coded event console with a level filter. Every line shows the thread that produced it. */
class LogPane extends JPanel {
    private final JTextPane pane = new JTextPane() {
        @Override public boolean getScrollableTracksViewportWidth() { return false; }   // one event = one line
    };
    private final StyledDocument doc = pane.getStyledDocument();
    private final List<LogEvent> all = new ArrayList<>();
    private int minLevel = 0;
    private final AttributeSet time = style(Theme.DIM, false), thread = style(Theme.CYAN, false), zone = style(Theme.MUTED, true),
            info = style(new Color(0xC3CEDD), false), ok = style(Theme.GREEN, false), warn = style(Theme.AMBER, false), alarm = style(Theme.RED, true);

    LogPane() {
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
    }

    private static AttributeSet style(Color c, boolean bold) {
        SimpleAttributeSet s = new SimpleAttributeSet();
        StyleConstants.setForeground(s, c);
        StyleConstants.setBold(s, bold);
        StyleConstants.setFontFamily(s, Theme.MONO);
        StyleConstants.setFontSize(s, 13);
        return s;
    }

    void append(LogEvent e) {
        all.add(e);
        if (all.size() > 6000) all.remove(0);
        if (e.level.ordinal() >= minLevel) write(e);
        pane.setCaretPosition(doc.getLength());
    }

    /** 0 = everything, 2 = warnings and alarms, 3 = alarms only. */
    void setFilter(int level) {
        minLevel = level;
        clearDoc();
        for (LogEvent e : all) if (e.level.ordinal() >= minLevel) write(e);
        pane.setCaretPosition(doc.getLength());
    }

    private void write(LogEvent e) {
        AttributeSet body = e.level == Level.ALARM ? alarm : e.level == Level.WARN ? warn : e.level == Level.OK ? ok : info;
        try {
            doc.insertString(doc.getLength(), String.format("%7.1fs  ", e.t), time);
            doc.insertString(doc.getLength(), String.format("%-18s ", e.thread), thread);
            doc.insertString(doc.getLength(), String.format("%-8s ", e.zone), zone);
            doc.insertString(doc.getLength(), e.msg + "\n", body);
        } catch (BadLocationException ignored) { }
    }

    private void clearDoc() {
        try { doc.remove(0, doc.getLength()); } catch (BadLocationException ignored) { }
    }

    void clear() { all.clear(); clearDoc(); }
}
