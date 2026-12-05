import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** One machine (washer / dryer / kiosk) as an animated equipment tile with live sensor readings. */
final class MachineTile extends JComponent {
    private final Supplier<Facility> src;
    private final Kind kind;
    private final int idx;

    MachineTile(Supplier<Facility> src, Kind kind, int idx) {
        this.src = src;
        this.kind = kind;
        this.idx = idx;
        setPreferredSize(new Dimension(190, 215));
        setMinimumSize(new Dimension(150, 170));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Facility f = src.get();
        Pool p = kind == Kind.WASHER ? f.washers : kind == Kind.DRYER ? f.dryers : f.kiosks;
        Machine m = p.machines[idx];
        MState st = m.state;
        int w = getWidth(), h = getHeight(), pad = 14;
        double now = System.nanoTime() / 1e9;
        Color accent = kind == Kind.WASHER ? Theme.CYAN : kind == Kind.DRYER ? Theme.AMBER : Theme.VIOLET;
        Color sc = st == MState.RUNNING ? accent : (st == MState.FAULT || st == MState.OFFLINE) ? Theme.RED : Theme.MUTED;

        RoundRectangle2D r = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 18, 18);
        g.setPaint(new GradientPaint(0, 0, Theme.CARD_HI, 0, h, Theme.PANEL));
        g.fill(r);
        if (st == MState.FAULT) {
            g.setColor(Theme.alpha(Theme.RED, (int) (25 + 25 * Math.sin(now * 7))));
            g.fill(r);
        }
        g.setColor(Theme.alpha(sc, st == MState.IDLE ? 70 : 190));
        g.setStroke(new BasicStroke(st == MState.IDLE ? 1f : 1.8f));
        g.draw(r);

        // header: machine name + state chip
        g.setFont(Theme.mono(Font.BOLD, 17f));
        g.setColor(Theme.TEXT);
        g.drawString(m.name, pad, 29);
        String stText = st == MState.RUNNING ? (kind == Kind.KIOSK ? "PROCESSING" : "RUNNING")
                : st == MState.FAULT ? "FAULT" : st == MState.OFFLINE ? "OFFLINE" : "IDLE";
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10.5f), 0.1f));
        int tw = g.getFontMetrics().stringWidth(stText);
        boolean blink = st == MState.FAULT || st == MState.OFFLINE;
        int la = blink ? (int) (150 + 105 * Math.sin(now * 6)) : (st == MState.IDLE ? 120 : 255);
        g.setColor(Theme.alpha(sc, 55));
        g.fillOval(w - pad - tw - 20, 17, 14, 14);
        g.setColor(Theme.alpha(sc, la));
        g.fillOval(w - pad - tw - 17, 20, 8, 8);
        g.setColor(sc);
        g.drawString(stText, w - pad - tw, 29);

        // equipment graphic
        int top = 44, bot = h - 84, cx = w / 2, cy = (top + bot) / 2;
        if (kind == Kind.KIOSK) {
            int kw = Math.min(w - 2 * pad - 30, 190);
            drawKiosk(g, cx, cy, kw, Math.min((int) (kw * 0.68), bot - top - 14), st, now);
        } else {
            drawDrum(g, cx, cy, Math.max(14, Math.min((bot - top) / 2 - 8, (int) (w * 0.27))), st, accent, now, kind == Kind.DRYER);
        }

        // customer + progress
        String who, right = "";
        if (st == MState.RUNNING || st == MState.FAULT) {
            who = "CUSTOMER #" + String.format("%02d", m.customerId);
            right = st == MState.FAULT ? "REPAIR" : String.format("%.1fs", m.remainingSec(f.clock));
        } else {
            who = st == MState.OFFLINE ? "OUT OF SERVICE" : "AVAILABLE";
        }
        int ty = h - 60;
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 11f), 0.08f));
        g.setColor(st == MState.IDLE ? Theme.MUTED : Theme.TEXT);
        g.drawString(who, pad, ty);
        if (!right.isEmpty()) {
            g.setFont(Theme.mono(Font.BOLD, 12.5f));
            g.setColor(sc);
            g.drawString(right, w - pad - g.getFontMetrics().stringWidth(right), ty);
        }
        int bw = w - 2 * pad, by = ty + 8;
        g.setColor(Theme.alpha(Theme.DIM, 120));
        g.fillRoundRect(pad, by, bw, 7, 7, 7);
        if (st == MState.RUNNING) {
            g.setColor(accent);
            g.fillRoundRect(pad, by, (int) (bw * m.progress(f.clock)), 7, 7, 7);
        } else if (st == MState.FAULT) {
            g.setColor(Theme.alpha(Theme.RED, (int) (150 + 100 * Math.sin(now * 7))));
            g.fillRoundRect(pad, by, bw, 7, 7, 7);
        }

        // live sensor readouts (simulated IoT telemetry)
        double noise = Math.sin(now * 2.3 + idx * 1.7 + kind.ordinal() * 0.9);
        String[] lab = {"TEMP", "POWER", kind == Kind.KIOSK ? "TXNS" : "VIB"};
        String[] val = {String.format("%.1f\u00B0C", Telemetry.tempC(kind, st, noise)),
                String.format("%.2fkW", Telemetry.powerKw(kind, st)),
                kind == Kind.KIOSK ? String.valueOf(m.cycles.get()) : String.format("%.1fmm/s", Telemetry.vibration(kind, st, noise))};
        int[] wv = new int[3];
        float fs = 11.5f;
        while (true) {                                         // shrink the font until the three readouts fit side by side
            g.setFont(Theme.mono(Font.BOLD, fs));
            FontMetrics vf = g.getFontMetrics();
            int total = 0;
            for (int i = 0; i < 3; i++) { wv[i] = vf.stringWidth(val[i]); total += wv[i]; }
            if (total + 20 <= bw || fs <= 7f) break;
            fs -= 0.5f;
        }
        int[] xs = new int[3];
        xs[0] = pad;
        // a column is as wide as its LABEL or its VALUE, whichever is wider (the "TXNS" label is wider than a one-digit value)
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 8.5f), 0.08f));
        FontMetrics lm = g.getFontMetrics();
        int[] cw = new int[3];
        for (int i = 0; i < 3; i++) cw[i] = Math.max(wv[i], lm.stringWidth(lab[i]));
        xs[2] = pad + bw - cw[2];
        xs[1] = Math.max(xs[0] + cw[0] + 10, Math.min(xs[2] - cw[1] - 10, pad + (bw - cw[1]) / 2));
        for (int i = 0; i < 3; i++) {
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 8.5f), 0.08f));
            g.setColor(Theme.DIM);
            g.drawString(lab[i], xs[i], h - 30);
            g.setFont(Theme.mono(Font.BOLD, fs));
            g.setColor(st == MState.FAULT && i == 2 ? Theme.RED : Theme.TEXT);
            g.drawString(val[i], xs[i], h - 14);
        }
        g.dispose();
    }

    /** Washer / dryer drum: glass window, spinning blades, water level (washer) or heat glow (dryer). */
    private void drawDrum(Graphics2D g, int cx, int cy, int rad, MState st, Color accent, double now, boolean dryer) {
        Color sc = st == MState.FAULT ? Theme.RED : st == MState.RUNNING ? accent : Theme.DIM;
        g.setColor(Theme.BG);
        g.fillOval(cx - rad - 5, cy - rad - 5, 2 * rad + 10, 2 * rad + 10);
        g.setStroke(new BasicStroke(3.4f));
        g.setColor(Theme.alpha(sc, st == MState.IDLE ? 110 : 235));
        g.drawOval(cx - rad - 5, cy - rad - 5, 2 * rad + 10, 2 * rad + 10);
        Shape old = g.getClip();
        g.setClip(new Ellipse2D.Double(cx - rad, cy - rad, 2 * rad, 2 * rad));
        g.setColor(new Color(0x0A111C));
        g.fillRect(cx - rad, cy - rad, 2 * rad, 2 * rad);
        if (st == MState.RUNNING || st == MState.FAULT) {
            if (dryer) {
                g.setPaint(new RadialGradientPaint(cx, cy, rad, new float[]{0f, 1f},
                        new Color[]{Theme.alpha(st == MState.FAULT ? Theme.RED : Theme.AMBER, 95), Theme.alpha(Theme.AMBER, 0)}));
                g.fillRect(cx - rad, cy - rad, 2 * rad, 2 * rad);
            } else {
                Path2D wave = new Path2D.Double();
                wave.moveTo(cx - rad, cy + rad);
                for (int x = cx - rad; x <= cx + rad; x += 2) {
                    wave.lineTo(x, cy + rad * 0.15 + Math.sin(x * 0.2 + now * (st == MState.FAULT ? 14 : 5)) * (2 + rad * 0.06));
                }
                wave.lineTo(cx + rad, cy + rad);
                wave.closePath();
                g.setColor(Theme.alpha(st == MState.FAULT ? Theme.RED : Theme.CYAN, 105));
                g.fill(wave);
            }
            double ang = st == MState.FAULT ? Math.sin(now * 32) * 0.18 : now * (dryer ? 7.5 : 4.5);
            int spokes = dryer ? 4 : 3;
            g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.alpha(sc, 225));
            for (int i = 0; i < spokes; i++) {
                double a = ang + i * 2 * Math.PI / spokes;
                g.drawLine(cx, cy, (int) (cx + Math.cos(a) * rad * 0.88), (int) (cy + Math.sin(a) * rad * 0.88));
            }
            g.setColor(sc);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }
        g.setClip(old);
        if (st == MState.FAULT) {
            g.setColor(Theme.RED);
            g.setFont(Theme.sans(Font.BOLD, 22f));
            FontMetrics fm = g.getFontMetrics();
            g.drawString("!", cx - fm.stringWidth("!") / 2, cy + 8);
        }
    }

    /** Payment kiosk: monitor + card slot. */
    private void drawKiosk(Graphics2D g, int cx, int cy, int bw, int bh, MState st, double now) {
        bh = Math.max(30, bh);
        int x = cx - bw / 2, y = cy - bh / 2 - 2;
        Color sc = st == MState.RUNNING ? Theme.VIOLET : (st == MState.FAULT || st == MState.OFFLINE) ? Theme.RED : Theme.DIM;
        g.setColor(Theme.BG);
        g.fillRoundRect(x - 4, y - 4, bw + 8, bh + 8, 12, 12);
        g.setStroke(new BasicStroke(2.6f));
        g.setColor(Theme.alpha(sc, st == MState.IDLE ? 120 : 235));
        g.drawRoundRect(x - 4, y - 4, bw + 8, bh + 8, 12, 12);
        g.setColor(new Color(0x0A111C));
        g.fillRoundRect(x, y, bw, bh, 8, 8);
        g.setFont(Theme.mono(Font.BOLD, 14f));
        FontMetrics fm = g.getFontMetrics();
        String s;
        if (st == MState.RUNNING) {
            s = "PAY";
            double p = (now * 1.6) % 1.0;
            g.setColor(Theme.alpha(Theme.VIOLET, 110));
            g.fillRect(x + 4, y + 4 + (int) ((bh - 10) * p), bw - 8, 2);
            g.setColor(Theme.VIOLET);
        } else if (st == MState.FAULT) {
            s = "ERR";
            g.setColor(Theme.RED);
        } else if (st == MState.OFFLINE) {
            s = "";
            g.setColor(Theme.RED);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x + bw / 4, y + bh / 5, x + bw * 3 / 4, y + bh * 4 / 5);
            g.drawLine(x + bw * 3 / 4, y + bh / 5, x + bw / 4, y + bh * 4 / 5);
        } else {
            s = "READY";
            g.setColor(Theme.MUTED);
        }
        g.drawString(s, cx - fm.stringWidth(s) / 2, y + bh / 2 + 5);
        g.setColor(Theme.alpha(sc, 160));
        g.fillRoundRect(cx - 12, y + bh + 6, 24, 3, 3, 3);
    }
}
