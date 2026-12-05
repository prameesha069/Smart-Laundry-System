import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Colours, fonts and drawing helpers for the dark industrial (SCADA-style) look. */
final class Theme {
    private Theme() { }

    static final Color BG      = new Color(0x090D13);
    static final Color PANEL   = new Color(0x0E141E);
    static final Color CARD    = new Color(0x121A27);
    static final Color CARD_HI = new Color(0x18243A);
    static final Color BORDER  = new Color(0x253247);
    static final Color TEXT    = new Color(0xE6EDF5);
    static final Color MUTED   = new Color(0x8696AD);
    static final Color DIM     = new Color(0x46556B);

    static final Color CYAN   = new Color(0x22D3EE);
    static final Color AMBER  = new Color(0xFBBF24);
    static final Color GREEN  = new Color(0x34D399);
    static final Color RED    = new Color(0xF87171);
    static final Color VIOLET = new Color(0xA78BFA);
    static final Color BLUE   = new Color(0x60A5FA);

    private static final Set<String> FAMILIES = new HashSet<>(Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
    static final String SANS = pick("Segoe UI", "Inter", "Helvetica Neue", "SF Pro Text", "Arial", "SansSerif");
    static final String MONO = pick("Consolas", "JetBrains Mono", "Menlo", "DejaVu Sans Mono", "Monospaced");

    private static String pick(String... names) {
        for (String n : names) if (FAMILIES.contains(n)) return n;
        return names[names.length - 1];
    }

    static Font sans(int style, float size) { return new Font(SANS, style, 12).deriveFont(style, size); }
    static Font mono(int style, float size) { return new Font(MONO, style, 12).deriveFont(style, size); }

    /** Adds letter-spacing (tracking) to a font: gives the small caps headings an "instrument panel" look. */
    static Font tracked(Font f, float tracking) {
        Map<TextAttribute, Object> a = new HashMap<>();
        a.put(TextAttribute.TRACKING, tracking);
        return f.deriveFont(a);
    }

    /** Cross-platform look and feel with dark dialogs, so pop-ups match the dashboard. */
    static void installLookAndFeel() {
        try {
            javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        javax.swing.UIManager.put("OptionPane.background", CARD);
        javax.swing.UIManager.put("Panel.background", CARD);
        javax.swing.UIManager.put("OptionPane.messageForeground", TEXT);
        javax.swing.UIManager.put("OptionPane.messageFont", sans(Font.PLAIN, 13f));
        javax.swing.UIManager.put("OptionPane.buttonFont", sans(Font.BOLD, 12f));
        javax.swing.UIManager.put("Button.background", CARD_HI);
        javax.swing.UIManager.put("Button.foreground", TEXT);
        javax.swing.UIManager.put("Button.select", BORDER);
    }

    /**
     * Responsive layout helper: the largest font size (up to max) whose digits fit between two baselines.
     * Returns {fontSize, baselineY}. Used so numbers never overlap their labels when a window is small.
     */
    static int[] fitValue(int top, int bottom, int max) {
        int avail = Math.max(12, bottom - top);
        int size = (int) Math.max(13, Math.min(max, avail / 0.74));
        int cap = (int) (size * 0.74);
        return new int[]{size, top + (avail + cap) / 2};
    }

    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a))); }

    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }
}
