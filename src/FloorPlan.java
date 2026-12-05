import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Top-down live floor plan: customers walk between the queue benches, machines, kiosks and the exit. */
final class FloorPlan extends JComponent {
    private final Supplier<Facility> src;
    private Facility last;
    private final double[] px = new double[Config.CUSTOMERS + 1];
    private final double[] py = new double[Config.CUSTOMERS + 1];
    private final long[] doneSeen = new long[Config.CUSTOMERS + 1];
    private double ox = Double.NaN, oy = Double.NaN;

    FloorPlan(Supplier<Facility> src) {
        this.src = src;
        setPreferredSize(new Dimension(900, 520));
        setMinimumSize(new Dimension(520, 320));
        reset();
    }

    private void reset() {
        Arrays.fill(px, Double.NaN);
        Arrays.fill(py, Double.NaN);
        Arrays.fill(doneSeen, 0);
        ox = Double.NaN;
        oy = Double.NaN;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.aa(g);
        Facility f = src.get();
        if (f != last) { reset(); last = f; }
        int W = getWidth(), H = getHeight();
        int rx = 4, ry = 4, rw = W - 8, rh = H - 8;
        double u = Math.max(0.55, Math.min(rw / 1000.0, rh / 560.0));
        long nowNs = System.nanoTime();
        double now = nowNs / 1e9;

        // ---- room, floor tiles, walls
        RoundRectangle2D room = new RoundRectangle2D.Double(rx, ry, rw, rh, 24, 24);
        g.setPaint(new GradientPaint(0, ry, new Color(0x0E1622), 0, ry + rh, new Color(0x0A101A)));
        g.fill(room);
        Shape oldClip = g.getClip();
        g.setClip(room);
        g.setColor(Theme.alpha(Theme.BORDER, 55));
        g.setStroke(new BasicStroke(1f));
        int tile = (int) Math.max(30, 46 * u);
        for (int x = rx; x < rx + rw; x += tile) g.drawLine(x, ry, x, ry + rh);
        for (int y = ry; y < ry + rh; y += tile) g.drawLine(rx, y, rx + rw, y);
        g.setClip(oldClip);
        g.setColor(Theme.alpha(Theme.CYAN, 110));
        g.setStroke(new BasicStroke(3f));
        g.draw(room);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 11f), 0.2f));
        g.setColor(Theme.alpha(Theme.MUTED, 150));
        String title = "SMART LAUNDRY  -  GROUND FLOOR";
        g.drawString(title, rx + rw / 2 - g.getFontMetrics().stringWidth(title) / 2, ry + 22);

        // ---- doors
        double ey = ry + rh * 0.50, xy = ry + rh * 0.86;
        door(g, rx, ey, "ENTRANCE", Theme.GREEN, u, true);
        door(g, rx + rw, xy, "EXIT", Theme.BLUE, u, false);

        // ---- geometry
        double ms = Math.max(40, Math.min(70, 64 * u));
        double r = Math.max(6, Math.min(12, 11 * u));
        double[] wx = new double[Config.WASHERS], wy = new double[Config.WASHERS];
        double[] dx = new double[Config.DRYERS], dy = new double[Config.DRYERS];
        double[] kx = new double[Config.KIOSKS], ky = new double[Config.KIOSKS];
        for (int i = 0; i < Config.WASHERS; i++) { wx[i] = rx + rw * (0.21 + i * 0.113); wy[i] = ry + rh * 0.19; }
        for (int i = 0; i < Config.DRYERS; i++) { dx[i] = rx + rw * (0.31 + i * 0.125); dy[i] = ry + rh * 0.80; }
        for (int i = 0; i < Config.KIOSKS; i++) { kx[i] = rx + rw * 0.925; ky[i] = ry + rh * (0.34 + i * 0.22); }
        double[] washQ = {rx + rw * 0.03, ry + rh * 0.07, rw * 0.14, rh * 0.30};
        double[] dryQ = {rx + rw * 0.03, ry + rh * 0.62, rw * 0.19, rh * 0.30};
        double[] payQ = {rx + rw * 0.62, ry + rh * 0.36, rw * 0.20, rh * 0.30};

        // ---- waiting zones
        int[] counts = new int[8];
        if (f != null) for (int id = 1; id <= Config.CUSTOMERS; id++) counts[f.stage.get(id)]++;
        zone(g, washQ, "WASH BENCH", counts[1], Theme.CYAN);
        zone(g, dryQ, "DRY BENCH", counts[3], Theme.AMBER);
        zone(g, payQ, "PAYMENT QUEUE", counts[5], Theme.VIOLET);

        // ---- machines
        for (int i = 0; i < Config.WASHERS; i++) machine(g, wx[i], wy[i], ms, f.washers.machines[i], now, f);
        for (int i = 0; i < Config.DRYERS; i++) machine(g, dx[i], dy[i], ms, f.dryers.machines[i], now, f);
        for (int i = 0; i < Config.KIOSKS; i++) machine(g, kx[i], ky[i], ms, f.kiosks.machines[i], now, f);

        // ---- customers
        int[] rank = new int[8];
        for (int id = 1; id <= Config.CUSTOMERS; id++) {
            int st = f.stage.get(id);
            if (st == 0) continue;
            double tx, ty;
            switch (st) {
                case 1: { double[] p = slot(washQ, rank[1]++, r); tx = p[0]; ty = p[1]; break; }
                case 3: { double[] p = slot(dryQ, rank[3]++, r); tx = p[0]; ty = p[1]; break; }
                case 5: { double[] p = slot(payQ, rank[5]++, r); tx = p[0]; ty = p[1]; break; }
                case 2: { int i = indexOf(f.washers, id); if (i < 0) continue; tx = wx[i]; ty = wy[i] + ms * 0.82; break; }
                case 4: { int i = indexOf(f.dryers, id); if (i < 0) continue; tx = dx[i]; ty = dy[i] - ms * 0.82; break; }
                case 6: { int i = indexOf(f.kiosks, id); if (i < 0) continue; tx = kx[i] - ms * 0.85; ty = ky[i]; break; }
                default: tx = rx + rw - 14 * u; ty = xy; break;
            }
            if (Double.isNaN(px[id])) { px[id] = rx + 10; py[id] = ey; }
            px[id] += (tx - px[id]) * 0.2;
            py[id] += (ty - py[id]) * 0.2;
            double fade = 1;
            if (st == 7) {
                if (doneSeen[id] == 0) doneSeen[id] = nowNs;
                double age = (nowNs - doneSeen[id]) / 1e9;
                if (age > 2.4) continue;
                fade = 1 - age / 2.4;
            }
            Color c = st <= 2 ? Theme.CYAN : st <= 4 ? Theme.AMBER : st <= 6 ? Theme.VIOLET : Theme.GREEN;
            boolean active = st == 2 || st == 4 || st == 6 || st == 7;
            g.setColor(Theme.alpha(c, (int) ((active ? 235 : 60) * fade)));
            g.fill(new Ellipse2D.Double(px[id] - r, py[id] - r, 2 * r, 2 * r));
            g.setColor(Theme.alpha(c, (int) (230 * fade)));
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new Ellipse2D.Double(px[id] - r, py[id] - r, 2 * r, 2 * r));
            if (r >= 8) {
                g.setFont(Theme.mono(Font.BOLD, (float) (r * 0.95)));
                g.setColor(Theme.alpha(active ? Theme.BG : Theme.TEXT, (int) (255 * fade)));
                String n = String.valueOf(id);
                g.drawString(n, (float) (px[id] - g.getFontMetrics().stringWidth(n) / 2.0), (float) (py[id] + r * 0.36));
            }
        }

        // ---- the owner (congested scenario)
        String os = f.ownerStatus;
        boolean ownerShown = f.scenario == Scenario.CONGESTED && !"STANDBY".equals(os)
                && !("RESOLVED".equals(os) && f.outageResolvedAt >= 0 && f.clock.nowSec() - f.outageResolvedAt > 6);
        if (ownerShown) {
            double tx, ty;
            if ("CALLED".equals(os)) { tx = rx + 36 * u; ty = ey; }
            else if ("RESOLVED".equals(os)) { tx = rx + rw - 14 * u; ty = xy; }
            else { tx = kx[0] - ms * 1.55; ty = (ky[0] + ky[1]) / 2; }
            if (Double.isNaN(ox)) { ox = rx + 6; oy = ey; }
            ox += (tx - ox) * 0.05;
            oy += (ty - oy) * 0.05;
            double orad = r * 1.55;
            g.setColor(Theme.alpha(Theme.AMBER, 60));
            g.fill(new Ellipse2D.Double(ox - orad - 5, oy - orad - 5, 2 * orad + 10, 2 * orad + 10));
            g.setColor(Theme.AMBER);
            g.fill(new Ellipse2D.Double(ox - orad, oy - orad, 2 * orad, 2 * orad));
            g.setFont(Theme.mono(Font.BOLD, (float) Math.max(8, orad * 0.8)));
            g.setColor(Theme.BG);
            g.drawString("O", (float) (ox - g.getFontMetrics().stringWidth("O") / 2.0), (float) (oy + orad * 0.28));
            g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9.5f), 0.1f));
            g.setColor(Theme.AMBER);
            g.drawString("OWNER", (float) (ox - g.getFontMetrics().stringWidth("OWNER") / 2.0), (float) (oy + orad + 13));
        }

        // ---- legend
        int ly = ry + rh - 18;
        int lx = rx + (int) (rw * 0.31);
        legend(g, lx, ly, "WAITING", false, Theme.MUTED);
        legend(g, lx + 100, ly, "IN SERVICE", true, Theme.CYAN);
        legend(g, lx + 215, ly, "LEAVING", true, Theme.GREEN);
        g.dispose();
    }

    private void legend(Graphics2D g, int x, int y, String text, boolean solid, Color c) {
        g.setColor(Theme.alpha(c, solid ? 235 : 60));
        g.fillOval(x, y - 9, 11, 11);
        g.setColor(c);
        g.setStroke(new BasicStroke(1.4f));
        g.drawOval(x, y - 9, 11, 11);
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9.5f), 0.1f));
        g.setColor(Theme.MUTED);
        g.drawString(text, x + 17, y);
    }

    private void door(Graphics2D g, double x, double y, String label, Color c, double u, boolean left) {
        double len = 58 * u;
        g.setColor(Theme.BG);
        g.fill(new Rectangle2D.Double(x - 4, y - len / 2, 8, len));
        g.setColor(c);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{5f, 4f}, 0f));
        g.draw(new Line2D.Double(x, y - len / 2, x, y + len / 2));
        g.setStroke(new BasicStroke(1f));
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9.5f), 0.14f));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(label);
        g.drawString(label, (float) (left ? x + 10 : x - 10 - tw), (float) (y - len / 2 - 6));
    }

    private void zone(Graphics2D g, double[] z, String label, int count, Color c) {
        RoundRectangle2D rr = new RoundRectangle2D.Double(z[0], z[1], z[2], z[3], 16, 16);
        g.setColor(Theme.alpha(c, 14));
        g.fill(rr);
        g.setColor(Theme.alpha(c, 110));
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
        g.draw(rr);
        g.setStroke(new BasicStroke(1f));
        g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 9.5f), 0.1f));
        g.setColor(c);
        g.drawString(label, (float) (z[0] + 10), (float) (z[1] + 17));
        String n = String.valueOf(count);
        g.setFont(Theme.mono(Font.BOLD, 12f));
        g.drawString(n, (float) (z[0] + z[2] - 10 - g.getFontMetrics().stringWidth(n)), (float) (z[1] + 17));
    }

    private double[] slot(double[] z, int index, double r) {
        double sp = r * 2.35;
        int cols = Math.max(1, (int) ((z[2] - r) / sp));
        return new double[]{z[0] + r * 1.5 + (index % cols) * sp, z[1] + 30 + r + (index / cols) * sp};
    }

    private int indexOf(Pool p, int id) {
        for (int i = 0; i < p.machines.length; i++) if (p.machines[i].customerId == id) return i;
        return -1;
    }

    private void machine(Graphics2D g, double cx, double cy, double ms, Machine m, double now, Facility f) {
        MState st = m.state;
        Color accent = m.kind == Kind.WASHER ? Theme.CYAN : m.kind == Kind.DRYER ? Theme.AMBER : Theme.VIOLET;
        Color sc = st == MState.RUNNING ? accent : (st == MState.FAULT || st == MState.OFFLINE) ? Theme.RED : Theme.MUTED;
        double x = cx - ms / 2, y = cy - ms / 2;
        RoundRectangle2D body = new RoundRectangle2D.Double(x, y, ms, ms, 12, 12);
        int pulse = (st == MState.FAULT || st == MState.OFFLINE) ? (int) (20 + 20 * Math.sin(now * 7)) : 0;
        g.setColor(Theme.alpha(sc, (st == MState.IDLE ? 18 : 40) + pulse));
        g.fill(body);
        g.setColor(Theme.alpha(sc, st == MState.IDLE ? 110 : 235));
        g.setStroke(new BasicStroke(st == MState.IDLE ? 1.4f : 2.2f));
        g.draw(body);
        if (m.kind == Kind.KIOSK) {
            g.setColor(new Color(0x0A111C));
            g.fill(new RoundRectangle2D.Double(x + ms * 0.16, y + ms * 0.14, ms * 0.68, ms * 0.42, 6, 6));
            g.setFont(Theme.mono(Font.BOLD, (float) (ms * 0.19)));
            String s = st == MState.RUNNING ? "PAY" : st == MState.FAULT ? "ERR" : st == MState.OFFLINE ? "X" : "OK";
            g.setColor(st == MState.RUNNING ? Theme.VIOLET : st == MState.IDLE ? Theme.MUTED : Theme.RED);
            g.drawString(s, (float) (cx - g.getFontMetrics().stringWidth(s) / 2.0), (float) (y + ms * 0.42));
        } else {
            double rr = ms * 0.27, ccx = cx, ccy = cy - ms * 0.07;
            g.setColor(new Color(0x0A111C));
            g.fill(new Ellipse2D.Double(ccx - rr, ccy - rr, 2 * rr, 2 * rr));
            g.setColor(Theme.alpha(sc, st == MState.IDLE ? 120 : 235));
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(ccx - rr, ccy - rr, 2 * rr, 2 * rr));
            if (st == MState.RUNNING || st == MState.FAULT) {
                double ang = st == MState.FAULT ? Math.sin(now * 30) * 0.2 : now * (m.kind == Kind.DRYER ? 7 : 4.5);
                int sp = m.kind == Kind.DRYER ? 4 : 3;
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < sp; i++) {
                    double a = ang + i * 2 * Math.PI / sp;
                    g.draw(new Line2D.Double(ccx, ccy, ccx + Math.cos(a) * rr * 0.85, ccy + Math.sin(a) * rr * 0.85));
                }
            }
        }
        g.setFont(Theme.mono(Font.BOLD, (float) Math.max(9, ms * 0.17)));
        g.setColor(Theme.TEXT);
        g.drawString(m.name, (float) (cx - g.getFontMetrics().stringWidth(m.name) / 2.0), (float) (y + ms - 6));
        if (st == MState.RUNNING) {
            g.setColor(Theme.alpha(Theme.DIM, 140));
            g.fill(new RoundRectangle2D.Double(x + 6, y + ms - 3.5, ms - 12, 3, 3, 3));
            g.setColor(accent);
            g.fill(new RoundRectangle2D.Double(x + 6, y + ms - 3.5, (ms - 12) * m.progress(f.clock), 3, 3, 3));
        }
    }
}
