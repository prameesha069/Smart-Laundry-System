import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Payment queue gauge (30 slots = owner-call threshold) + owner status. */
final class QueueStrip extends JComponent {
    private final Supplier<Facility> src;

    QueueStrip(Supplier<Facility> src) {
        this.src = src;
        setPreferredSize(new Dimension(300, 96));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Facility f = src.get();
        int w = getWidth();
        int q = f == null ? 0 : f.payQueue.get();
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10f), 0.12f));
        g.setColor(Theme.MUTED);
        g.drawString("PAYMENT QUEUE", 2, 13);
        g.setFont(Theme.mono(Font.BOLD, 13f));
        Color qc = q >= Config.OWNER_QUEUE_THRESHOLD ? Theme.RED : q >= 15 ? Theme.AMBER : Theme.GREEN;
        String qs = q + " / " + Config.OWNER_QUEUE_THRESHOLD;
        g.setColor(qc);
        g.drawString(qs, w - 2 - g.getFontMetrics().stringWidth(qs), 14);

        int n = Config.OWNER_QUEUE_THRESHOLD, gap = 2;
        int sw = Math.max(3, (w - 4 - (n - 1) * gap) / n);
        for (int i = 0; i < n; i++) {
            int x = 2 + i * (sw + gap);
            boolean on = i < q;
            Color c = i >= 24 ? Theme.RED : i >= 14 ? Theme.AMBER : Theme.GREEN;
            g.setColor(on ? c : Theme.alpha(Theme.DIM, 90));
            g.fillRoundRect(x, 22, sw, 22, 3, 3);
        }
        g.setFont(Theme.sans(Font.PLAIN, 9.5f));
        g.setColor(Theme.DIM);
        g.drawString("owner called at " + Config.OWNER_QUEUE_THRESHOLD, w - 2 - g.getFontMetrics().stringWidth("owner called at " + Config.OWNER_QUEUE_THRESHOLD), 56);

        String os = f == null ? "STANDBY" : f.ownerStatus;
        Color oc = "STANDBY".equals(os) ? Theme.MUTED : "RESOLVED".equals(os) ? Theme.GREEN : Theme.AMBER;
        g.setColor(Theme.alpha(oc, 28));
        g.fillRoundRect(0, 62, w - 1, 30, 12, 12);
        g.setColor(Theme.alpha(oc, 130));
        g.drawRoundRect(0, 62, w - 1, 30, 12, 12);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10f), 0.1f));
        g.setColor(Theme.MUTED);
        g.drawString("OWNER", 12, 81);
        g.setFont(Theme.mono(Font.BOLD, 12f));
        g.setColor(oc);
        g.drawString(os, 62, 81);
        String rs = f != null && f.isOutage() ? "KIOSKS DOWN" : (f != null && f.outageResolvedAt >= 0 ? "KIOSKS RESTORED" : "KIOSKS OK");
        Color rc = f != null && f.isOutage() ? Theme.RED : Theme.GREEN;
        g.setColor(rc);
        g.drawString(rs, w - 12 - g.getFontMetrics().stringWidth(rs), 81);
        g.dispose();
    }
}
