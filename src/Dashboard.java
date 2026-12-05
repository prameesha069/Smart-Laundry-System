import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * The dashboard window (signed-in session).
 *
 * THREADING: the simulation threads never touch Swing. They only write to thread-safe model state
 * (volatile / atomic fields) and to the EventLog. This class
 *   (a) polls that state 25 times per second from the Swing thread (javax.swing.Timer), and
 *   (b) receives log lines through SwingUtilities.invokeLater (hand-off to the Event Dispatch Thread).
 */
final class Dashboard extends JFrame {
    private volatile Simulation sim;
    private Scenario scenario;
    private double speed;
    private final Session session;
    private final AuditLog audit;
    private final AuthService auth;
    private final Role role;
    private final Runnable onLogout;

    private final List<JComponent> animated = new ArrayList<>();
    private final KpiTile kServed = new KpiTile("CUSTOMERS SERVED", Theme.GREEN);
    private final KpiTile kAvg = new KpiTile("AVG TIME / CUSTOMER", Theme.CYAN);
    private final KpiTile kWash = new KpiTile("MAX WASHERS IN USE", Theme.CYAN);
    private final KpiTile kDry = new KpiTile("MAX DRYERS IN USE", Theme.AMBER);
    private final KpiTile kActive = new KpiTile("CUSTOMERS IN SHOP", Theme.BLUE);
    private final KpiTile kQueue = new KpiTile("PAYMENT QUEUE", Theme.VIOLET);
    private final KpiTile kFaults = new KpiTile("FAULT EVENTS", Theme.RED);
    private final KpiTile kRate = new KpiTile("THROUGHPUT", Theme.GREEN);
    private Card washCard, dryCard, payCard;
    private final StatusPill pill = new StatusPill();
    private final JLabel clock = new JLabel("00:00.0");
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSub = new JLabel();
    private FlatButton startBtn, stopBtn;
    private Segmented scenarioSel, speedSel;
    private LogPane logPane;
    private final ToastLayer toasts = new ToastLayer();
    private StatusBar statusBar;
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private final NavButton[] nav = new NavButton[8];
    private static final String[] NAMES = {"Overview", "Floor Plan", "Wash & Dry", "Payment", "Analytics", "Event Log", "Report", "Users & Audit"};
    private static final String[] SUBS = {"Key figures, pipeline and utilisation", "Live top-down view of the shop floor",
            "Machine state, progress and sensors", "Kiosks, queue and owner escalation", "Utilisation, queue, power and waits",
            "Every event with its thread name", "Requirements check and final statistics", "Accounts, access control and audit trail"};

    Dashboard(Session session, AuditLog audit, AuthService auth, Scenario scenario, double speed, int page, Runnable onLogout) {
        super("Smart Laundry Facility - Industrial IoT Control Dashboard");
        this.session = session;
        this.audit = audit;
        this.auth = auth;
        this.role = session.user.role;
        this.onLogout = onLogout;
        this.scenario = scenario;
        this.speed = speed;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exitApp(); }
        });
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());
        newSimulation();
        add(buildSidebar(), BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.BG);
        right.add(buildTopBar(), BorderLayout.NORTH);
        pages.setOpaque(false);
        pages.setBorder(new EmptyBorder(4, 18, 14, 18));
        pages.add(overviewPage(), "0");
        pages.add(floorPage(), "1");
        pages.add(washDryPage(), "2");
        pages.add(paymentPage(), "3");
        pages.add(analyticsPage(), "4");
        pages.add(logPage(), "5");
        pages.add(reportPage(), "6");
        if (role.canAdmin) pages.add(adminPage(), "7");
        right.add(pages, BorderLayout.CENTER);
        statusBar = live(new StatusBar(() -> sim.facility));
        right.add(statusBar, BorderLayout.SOUTH);
        add(right, BorderLayout.CENTER);
        setGlassPane(toasts);
        toasts.setVisible(true);
        logPane.append(new LogEvent(0, "Dashboard", Level.INFO, "SYSTEM", "Signed in as " + session.user.username + " (" + role.label + ") - choose a scenario and press START SIMULATION"));
        showPage(page);
        for (int i = 0; i < 8; i++) {
            if (i == 7 && !role.canAdmin) continue;
            final int p = i;
            getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), "page" + i);
            getRootPane().getActionMap().put("page" + i, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { showPage(p); }
            });
        }
        new javax.swing.Timer(40, e -> refresh()).start();
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1440, usable.width), Math.min(880, usable.height));
        setMinimumSize(new Dimension(Math.min(1260, usable.width), Math.min(700, usable.height)));
        setLocationRelativeTo(null);
        toast("Welcome, " + session.user.fullName, role.label + " session started", role.color());
    }

    // ------------------------------------------------------------------ frame parts
    private JPanel buildSidebar() {
        JPanel side = new JPanel() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                g.setColor(Theme.PANEL);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.BORDER);
                g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                g.setColor(Theme.alpha(Theme.CYAN, 35));
                g.fillRoundRect(18, 18, 44, 44, 14, 14);
                g.setColor(Theme.CYAN);
                g.setStroke(new BasicStroke(2.4f));
                g.drawRoundRect(18, 18, 44, 44, 14, 14);
                g.drawOval(29, 29, 22, 22);
                g.drawArc(34, 34, 12, 12, 20, 200);
                g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 13f), 0.05f));
                g.setColor(Theme.TEXT);
                g.drawString("SMART LAUNDRY", 72, 36);
                g.setFont(Theme.tracked(Theme.sans(Font.PLAIN, 10f), 0.14f));
                g.setColor(Theme.MUTED);
                g.drawString("CONTROL CENTER", 72, 52);
                g.dispose();
            }
        };
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(226, 100));
        JComponent top = (JComponent) Box.createRigidArea(new Dimension(226, 76));
        top.setAlignmentX(0f);
        side.add(top);
        for (int i = 0; i < 8; i++) {
            final int p = i;
            nav[i] = new NavButton(NAMES[i], String.valueOf(i + 1), () -> showPage(p));
            nav[i].setAlignmentX(0f);
            if (i == 7 && !role.canAdmin) continue;
            side.add(nav[i]);
        }
        JComponent glue = (JComponent) Box.createVerticalGlue();
        glue.setAlignmentX(0f);
        side.add(glue);

        JPanel st = new JPanel();
        st.setOpaque(false);
        st.setLayout(new BoxLayout(st, BoxLayout.Y_AXIS));
        st.setBorder(new EmptyBorder(0, 18, 14, 18));
        st.setAlignmentX(0f);
        st.setPreferredSize(new Dimension(226, 226));
        st.setMaximumSize(new Dimension(226, 226));
        JComponent prog = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                Facility f = sim.facility;
                int w = getWidth();
                g.setFont(Theme.tracked(Theme.sans(Font.BOLD, 10f), 0.12f));
                g.setColor(Theme.MUTED);
                g.drawString("SERVED", 0, 12);
                String t = f.stats.served.get() + " / " + Config.CUSTOMERS;
                g.setFont(Theme.mono(Font.BOLD, 12f));
                g.setColor(Theme.GREEN);
                g.drawString(t, w - g.getFontMetrics().stringWidth(t), 12);
                g.setColor(Theme.alpha(Theme.DIM, 110));
                g.fillRoundRect(0, 20, w, 8, 8, 8);
                g.setColor(Theme.GREEN);
                g.fillRoundRect(0, 20, (int) (w * f.stats.served.get() / (double) Config.CUSTOMERS), 8, 8, 8);
                g.dispose();
            }
        };
        prog.setPreferredSize(new Dimension(190, 32));
        prog.setMaximumSize(new Dimension(190, 32));
        prog.setAlignmentX(0f);
        animated.add(prog);
        clock.setFont(Theme.mono(Font.BOLD, 24f));
        clock.setForeground(Theme.TEXT);
        clock.setAlignmentX(0f);
        clock.setPreferredSize(new Dimension(190, 30));
        clock.setMaximumSize(new Dimension(190, 30));
        pill.setAlignmentX(0f);
        pill.setPreferredSize(new Dimension(190, 34));
        pill.setMaximumSize(new Dimension(190, 34));
        UserCard card = live(new UserCard(session));
        FlatButton out = new FlatButton("SIGN OUT", new Color(0xF87171), 190, this::signOut);
        out.setPreferredSize(new Dimension(190, 30));
        out.setMaximumSize(new Dimension(190, 30));
        out.setAlignmentX(0f);
        st.add(prog);
        st.add(gap(6));
        st.add(clock);
        st.add(gap(4));
        st.add(pill);
        st.add(gap(12));
        st.add(card);
        st.add(gap(6));
        st.add(out);
        side.add(st);
        return side;
    }

    private static JComponent gap(int h) {
        JComponent c = (JComponent) Box.createRigidArea(new Dimension(0, h));
        c.setAlignmentX(0f);
        return c;
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(16, 22, 12, 18));
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        pageTitle.setFont(Theme.sans(Font.BOLD, 24f));
        pageTitle.setForeground(Theme.TEXT);
        pageSub.setFont(Theme.sans(Font.PLAIN, 12.5f));
        pageSub.setForeground(Theme.MUTED);
        left.add(pageTitle);
        left.add(pageSub);
        bar.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        right.setOpaque(false);
        scenarioSel = new Segmented(new String[]{"NORMAL", "CONGESTED"}, scenario == Scenario.NORMAL ? 0 : 1, Theme.AMBER,
                i -> scenario = i == 0 ? Scenario.NORMAL : Scenario.CONGESTED);
        speedSel = new Segmented(new String[]{"1x", "2x", "4x"}, speed >= 4 ? 2 : speed >= 2 ? 1 : 0, Theme.CYAN,
                i -> speed = i == 0 ? 1 : i == 1 ? 2 : 4);
        startBtn = new FlatButton("START SIMULATION", Theme.GREEN, 160, this::startSimulation);
        stopBtn = new FlatButton("E-STOP", Theme.RED, 90, this::emergencyStop);
        FlatButton shot = new FlatButton("SNAPSHOT", Theme.BLUE, 100, this::snapshot);
        startBtn.onDenied(() -> { if (!role.canControl) denied("start a simulation"); });
        stopBtn.onDenied(() -> { if (!role.canControl) denied("use the emergency stop"); });
        scenarioSel.onDenied(() -> { if (!role.canControl) denied("change the scenario"); });
        speedSel.onDenied(() -> { if (!role.canControl) denied("change the speed"); });
        right.add(scenarioSel);
        right.add(speedSel);
        right.add(startBtn);
        right.add(stopBtn);
        right.add(shot);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void showPage(int p) {
        if (p == 7 && !role.canAdmin) p = 0;
        cards.show(pages, String.valueOf(p));
        for (int i = 0; i < nav.length; i++) nav[i].setSelected(i == p);
        pageTitle.setText(NAMES[p]);
        pageSub.setText(SUBS[p]);
    }

    // ------------------------------------------------------------------ pages
    private static GridBagConstraints gc(int x, int y, int w, double wx, double wy, int right, int bottom) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x; c.gridy = y; c.gridwidth = w; c.weightx = wx; c.weighty = wy;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, 0, bottom, right);
        return c;
    }

    private JPanel shell() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        return p;
    }

    private <T extends JComponent> T live(T c) { animated.add(c); return c; }

    private JPanel overviewPage() {
        JPanel p = shell();
        JPanel kpis = new JPanel(new GridLayout(2, 4, 12, 12));
        kpis.setOpaque(false);
        for (KpiTile k : new KpiTile[]{kServed, kAvg, kWash, kDry, kActive, kQueue, kFaults, kRate}) kpis.add(live(k));
        kpis.setPreferredSize(new Dimension(100, 176));
        kpis.setMinimumSize(new Dimension(100, 150));
        p.add(kpis, gc(0, 0, 2, 1, 0, 0, 14));

        Card flow = new Card("PROCESS FLOW  -  CUSTOMER PIPELINE", Theme.BLUE);
        flow.add(live(new FlowStrip(() -> sim.facility)));
        flow.setPreferredSize(new Dimension(100, 130));
        flow.setMinimumSize(new Dimension(100, 120));
        p.add(flow, gc(0, 1, 2, 1, 0, 0, 14));

        Card trend = new Card("LIVE TRENDS  -  MACHINES & QUEUE", Theme.GREEN);
        trend.add(live(new TrendChart(() -> sim.facility, 4, false,
                new TrendChart.Series("WASHERS", Theme.CYAN, false, true, "%.0f", s -> s.washers),
                new TrendChart.Series("DRYERS", Theme.AMBER, false, true, "%.0f", s -> s.dryers),
                new TrendChart.Series("PAY QUEUE", Theme.RED, true, true, "%.0f", s -> s.payQueue))));
        p.add(trend, gc(0, 2, 1, 0.62, 1, 14, 0));

        JPanel col = new JPanel(new GridBagLayout());
        col.setOpaque(false);
        Card power = new Card("POWER & ENERGY", Theme.GREEN);
        power.add(live(new PowerGauge(() -> sim.facility)));
        Card alarms = new Card("ACTIVE ALARMS", Theme.RED);
        alarms.add(live(new AlarmList(() -> sim.facility)));
        col.add(power, gc(0, 0, 1, 1, 0.58, 0, 14));
        col.add(alarms, gc(0, 1, 1, 1, 0.42, 0, 0));
        p.add(col, gc(1, 2, 1, 0.38, 1, 0, 0));
        return p;
    }

    private JPanel floorPage() {
        JPanel p = shell();
        Card c = new Card("LIVE FLOOR PLAN", Theme.GREEN);
        c.add(live(new FloorPlan(() -> sim.facility)));
        p.add(c, gc(0, 0, 1, 1, 1, 0, 0));
        return p;
    }

    private JPanel washDryPage() {
        JPanel p = shell();
        washCard = new Card("WASH ZONE  -  6 WASHING MACHINES", Theme.CYAN);
        JPanel wg = new JPanel(new GridLayout(2, 3, 12, 12));
        wg.setOpaque(false);
        for (int i = 0; i < Config.WASHERS; i++) wg.add(live(new MachineTile(() -> sim.facility, Kind.WASHER, i)));
        washCard.add(wg);
        dryCard = new Card("DRY ZONE  -  4 DRYERS", Theme.AMBER);
        JPanel dg = new JPanel(new GridLayout(2, 2, 12, 12));
        dg.setOpaque(false);
        for (int i = 0; i < Config.DRYERS; i++) dg.add(live(new MachineTile(() -> sim.facility, Kind.DRYER, i)));
        dryCard.add(dg);
        p.add(washCard, gc(0, 0, 1, 0.6, 1, 14, 0));
        p.add(dryCard, gc(1, 0, 1, 0.4, 1, 0, 0));
        return p;
    }

    private JPanel paymentPage() {
        JPanel p = shell();
        payCard = new Card("PAYMENT ZONE  -  2 SELF-SERVICE KIOSKS", Theme.VIOLET);
        JPanel kg = new JPanel(new GridLayout(1, 2, 14, 14));
        kg.setOpaque(false);
        for (int i = 0; i < Config.KIOSKS; i++) kg.add(live(new MachineTile(() -> sim.facility, Kind.KIOSK, i)));
        kg.setPreferredSize(new Dimension(100, 300));
        payCard.add(kg, BorderLayout.NORTH);
        JPanel qwrap = new JPanel(new BorderLayout());
        qwrap.setOpaque(false);
        qwrap.setBorder(new EmptyBorder(18, 0, 0, 0));
        qwrap.add(live(new QueueStrip(() -> sim.facility)), BorderLayout.NORTH);
        payCard.add(qwrap, BorderLayout.CENTER);
        p.add(payCard, gc(0, 0, 1, 0.58, 1, 14, 0));

        JPanel col = new JPanel(new GridBagLayout());
        col.setOpaque(false);
        Card stats = new Card("PAYMENT STATISTICS", Theme.VIOLET);
        stats.add(live(new InfoList(() -> {
            Facility f = sim.facility;
            List<String[]> r = new ArrayList<>();
            r.add(new String[]{"Kiosk K1 payments", String.valueOf(f.kiosks.machines[0].cycles.get()), "c"});
            r.add(new String[]{"Kiosk K2 payments", String.valueOf(f.kiosks.machines[1].cycles.get()), "c"});
            r.add(new String[]{"Kiosk faults (5% chance)", String.valueOf(f.stats.kioskFaults.get()), f.stats.kioskFaults.get() > 0 ? "a" : null});
            r.add(new String[]{"Customers in queue now", String.valueOf(f.payQueue.get())});
            r.add(new String[]{"Peak queue length", String.valueOf(f.payQueuePeak.get()), f.payQueuePeak.get() >= Config.OWNER_QUEUE_THRESHOLD ? "r" : null});
            r.add(new String[]{"Average payment wait", String.format("%.2f s", f.stats.avgPayWaitSec())});
            r.add(new String[]{"Owner status", f.ownerStatus, "STANDBY".equals(f.ownerStatus) ? null : "a"});
            return r;
        })));
        Card alarms = new Card("ACTIVE ALARMS", Theme.RED);
        alarms.add(live(new AlarmList(() -> sim.facility)));
        col.add(stats, gc(0, 0, 1, 1, 0.6, 0, 14));
        col.add(alarms, gc(0, 1, 1, 1, 0.4, 0, 0));
        p.add(col, gc(1, 0, 1, 0.42, 1, 0, 0));
        return p;
    }

    private JPanel analyticsPage() {
        JPanel p = shell();
        Card util = new Card("MACHINE UTILISATION", Theme.CYAN);
        util.add(live(new TrendChart(() -> sim.facility, 4, false,
                new TrendChart.Series("WASHERS IN USE", Theme.CYAN, true, true, "%.0f", s -> s.washers),
                new TrendChart.Series("DRYERS IN USE", Theme.AMBER, true, true, "%.0f", s -> s.dryers))));
        Card queue = new Card("PAYMENT QUEUE LENGTH", Theme.VIOLET);
        queue.add(live(new TrendChart(() -> sim.facility, 4, true,
                new TrendChart.Series("CUSTOMERS WAITING TO PAY", Theme.RED, true, true, "%.0f", s -> s.payQueue))));
        Card power = new Card("POWER DRAW (kW)", Theme.GREEN);
        power.add(live(new TrendChart(() -> sim.facility, 5, false,
                new TrendChart.Series("FACILITY LOAD kW", Theme.GREEN, true, false, "%.1f", s -> s.kw))));
        Card waits = new Card("AVERAGE WAITING TIMES", Theme.AMBER);
        waits.add(live(new WaitBars(() -> sim.facility)));
        p.add(util, gc(0, 0, 1, 1, 0.5, 14, 14));
        p.add(queue, gc(1, 0, 1, 1, 0.5, 0, 14));
        p.add(power, gc(0, 1, 1, 1, 0.5, 14, 0));
        p.add(waits, gc(1, 1, 1, 1, 0.5, 0, 0));
        return p;
    }

    private JPanel logPage() {
        JPanel p = shell();
        Card c = new Card("EVENT LOG  -  TIME  |  THREAD  |  ZONE  |  EVENT", Theme.CYAN);
        logPane = new LogPane();
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(0, 0, 10, 0));
        top.add(new Segmented(new String[]{"ALL EVENTS", "WARNINGS+", "ALARMS"}, 0, Theme.CYAN,
                i -> logPane.setFilter(i == 0 ? 0 : i == 1 ? 2 : 3)));
        c.add(top, BorderLayout.NORTH);
        c.add(logPane, BorderLayout.CENTER);
        p.add(c, gc(0, 0, 1, 1, 1, 0, 0));
        return p;
    }

    private JPanel reportPage() {
        JPanel p = shell();
        Card req = new Card("REQUIREMENTS CHECKLIST", Theme.GREEN);
        ReqPanel reqPanel = live(new ReqPanel(() -> sim.facility));
        req.add(slimScroll(reqPanel));
        p.add(req, gc(0, 0, 1, 0.58, 1, 14, 0));

        JPanel col = new JPanel(new GridBagLayout());
        col.setOpaque(false);
        Card fin = new Card("FINAL STATISTICS", Theme.CYAN);
        fin.add(live(new InfoList(() -> statRows(sim.facility))));
        FlatButton save = new FlatButton("SAVE REPORT (.TXT)", Theme.CYAN, 180, this::saveReportAction);
        FlatButton csv = new FlatButton("EXPORT DATA (.CSV)", Theme.BLUE, 170, this::saveCsvAction);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(10, 0, 0, 0));
        south.add(save);
        south.add(csv);
        fin.add(south, BorderLayout.SOUTH);
        col.add(fin, gc(0, 0, 1, 1, 1, 0, 0));
        p.add(col, gc(1, 0, 1, 0.42, 1, 0, 0));
        return p;
    }

    /** Scroll pane with the dashboard's slim dark scrollbar. */
    private static JScrollPane slimScroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        sp.getVerticalScrollBar().setUnitIncrement(24);
        return sp;
    }

    private JPanel adminPage() {
        JPanel p = shell();
        JPanel left = new JPanel(new GridBagLayout());
        left.setOpaque(false);
        Card users = new Card("USER ACCOUNTS", Theme.AMBER);
        users.add(live(new UserTable(auth::users, () -> session.user)));
        Card matrix = new Card("ACCESS CONTROL MATRIX", Theme.CYAN);
        matrix.add(new RoleMatrix());
        left.add(users, gc(0, 0, 1, 1, 0.52, 0, 14));
        left.add(matrix, gc(0, 1, 1, 1, 0.48, 0, 0));
        Card trail = new Card("AUDIT TRAIL", Theme.RED);
        trail.add(new AuditPane(audit));
        // equal starting sizes, so the weights alone decide the split (otherwise the wider-by-nature side wins)
        left.setPreferredSize(new Dimension(100, 100));
        left.setMinimumSize(new Dimension(100, 100));
        trail.setPreferredSize(new Dimension(100, 100));
        trail.setMinimumSize(new Dimension(100, 100));
        p.add(left, gc(0, 0, 1, 0.46, 1, 14, 0));
        p.add(trail, gc(1, 0, 1, 0.54, 1, 0, 0));
        return p;
    }

    private List<String[]> statRows(Facility f) {
        Stats s = f.stats;
        List<String[]> r = new ArrayList<>();
        r.add(new String[]{"Total customers served", s.served.get() + " / " + Config.CUSTOMERS, "g"});
        r.add(new String[]{"Average total time / customer", String.format("%.2f s", s.avgTotalSec()), "c"});
        r.add(new String[]{"Longest customer journey", String.format("%.2f s", s.maxTotalSec())});
        r.add(new String[]{"Max concurrent washers in use", f.washers.peak() + " / " + Config.WASHERS, "c"});
        r.add(new String[]{"Max concurrent dryers in use", f.dryers.peak() + " / " + Config.DRYERS, "a"});
        r.add(new String[]{"Avg wait: wash / dry / pay", String.format("%.2f / %.2f / %.2f s", s.avgWashWaitSec(), s.avgDryWaitSec(), s.avgPayWaitSec())});
        r.add(new String[]{"Washer failures handled", String.valueOf(s.washerFaults.get())});
        r.add(new String[]{"Kiosk faults handled", String.valueOf(s.kioskFaults.get())});
        r.add(new String[]{"Peak payment queue", String.valueOf(f.payQueuePeak.get())});
        r.add(new String[]{"Energy used", String.format("%.3f kWh", f.energyKwh())});
        r.add(new String[]{"Simulation duration", f.aborted ? "ABORTED" : f.finished ? String.format("%.1f s", f.finishedAt) : "running..."});
        return r;
    }

    // ------------------------------------------------------------------ simulation control (role-checked and audited)
    private void newSimulation() {
        sim = new Simulation(scenario, speed, true,
                e -> SwingUtilities.invokeLater(() -> { if (logPane != null) logPane.append(e); notifyEvent(e); }),   // thread hand-off to the EDT
                () -> SwingUtilities.invokeLater(this::onFinished));
    }

    private void notifyEvent(LogEvent e) {
        if (e.level == Level.ALARM) toast(e.zone + " alarm", e.thread + ": " + e.msg, Theme.RED);
        else if (e.zone.equals("OWNER") && e.level == Level.WARN) toast("Owner dispatched", e.msg, Theme.AMBER);
        else if (e.zone.equals("OWNER") && e.level == Level.OK) toast("Kiosks restored", e.msg, Theme.GREEN);
    }

    private void onFinished() {
        Facility f = sim.facility;
        if (f.aborted) toast("Run aborted", "Stopped by emergency stop", Theme.RED);
        else toast("Simulation complete", f.stats.served.get() + " customers served in " + String.format("%.1f s", f.finishedAt), Theme.CYAN);
        refresh();
    }

    private void toast(String title, String msg, Color c) { toasts.push(title, msg, c); }

    private void denied(String what) {
        audit.add(session.user.username, role.label, "DENIED", "tried to " + what);
        toast("Access denied", role.label + " cannot " + what, Theme.AMBER);
    }

    /** Called by the START button (Swing thread). */
    void startSimulation() {
        if (!role.canControl) { denied("start a simulation"); return; }
        if (sim.isStarted() && sim.facility.running) return;
        newSimulation();
        logPane.clear();
        sim.start();
        audit.add(session.user.username, role.label, "START", "scenario=" + scenario + ", speed=" + (int) speed + "x");
        toast("Simulation started", scenario + " scenario at " + (int) speed + "x by " + session.user.fullName, Theme.GREEN);
    }

    /** E-STOP: interrupts every simulation thread (see Simulation.abort). */
    private void emergencyStop() {
        if (!role.canControl) { denied("use the emergency stop"); return; }
        if (!sim.facility.running) return;
        audit.add(session.user.username, role.label, "ESTOP", "emergency stop pressed");
        sim.abort(session.user.username);
    }

    private void snapshot() {
        File out = Shots.save(getContentPane(), null);
        if (out != null) {
            audit.add(session.user.username, role.label, "SNAPSHOT", out.getName());
            toast("Screenshot saved", out.getPath(), Theme.BLUE);
            logPane.append(new LogEvent(sim.facility.clock.nowSec(), "Dashboard", Level.OK, "SYSTEM", "screenshot saved: " + out.getPath()));
        }
    }

    private void saveReportAction() {
        File out = saveReport();
        if (out != null) audit.add(session.user.username, role.label, "EXPORT", out.getName());
        toast(out != null ? "Report saved" : "Save failed", out != null ? out.getAbsolutePath() : "could not write the report", out != null ? Theme.CYAN : Theme.RED);
    }

    private void saveCsvAction() {
        File out = new File("telemetry.csv");
        try (PrintWriter w = new PrintWriter(new FileWriter(out))) {
            w.println("time_s,washers_in_use,dryers_in_use,payment_queue,power_kw");
            for (Sample s : sim.facility.samplesCopy()) w.println(String.format(java.util.Locale.ROOT, "%.2f,%d,%d,%d,%.2f", s.t, s.washers, s.dryers, s.payQueue, s.kw));
            audit.add(session.user.username, role.label, "EXPORT", out.getName());
            toast("Telemetry exported", out.getAbsolutePath(), Theme.BLUE);
        } catch (IOException e) {
            toast("Export failed", e.getMessage(), Theme.RED);
        }
    }

    private void signOut() {
        if (sim.facility.running) {
            int c = JOptionPane.showConfirmDialog(this, "A simulation is running. Signing out will stop it.\nContinue?", "Sign out",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (c != JOptionPane.YES_OPTION) return;
            sim.abort(session.user.username);
        }
        audit.add(session.user.username, role.label, "LOGOUT", "signed out");
        dispose();
        onLogout.run();
    }

    private void exitApp() {
        if (sim.facility.running) sim.abort(session.user.username);
        audit.add(session.user.username, role.label, "LOGOUT", "window closed");
        System.exit(0);
    }

    // ------------------------------------------------------------------ periodic refresh (Swing thread)
    private void refresh() {
        Facility f = sim.facility;
        Stats s = f.stats;
        double elapsed = f.finished ? f.finishedAt : f.clock.nowSec();
        int mins = (int) (elapsed / 60);
        clock.setText(String.format("%02d:%04.1f", mins, elapsed - mins * 60));
        boolean running = f.running;
        if (running) pill.set(f.isOutage() ? "DEGRADED" : "RUNNING", f.isOutage() ? Theme.RED : Theme.GREEN, true);
        else if (f.aborted) pill.set("E-STOPPED", Theme.RED, false);
        else if (f.finished) pill.set("COMPLETE", Theme.CYAN, false);
        else pill.set("STANDBY", Theme.MUTED, false);
        startBtn.setEnabled(role.canControl && !running);
        startBtn.setText(f.finished ? "RUN AGAIN" : "START SIMULATION");
        stopBtn.setEnabled(role.canControl && running);
        scenarioSel.setEnabled(role.canControl && !running);
        speedSel.setEnabled(role.canControl && !running);

        int served = s.served.get();
        kServed.set(served + " / " + Config.CUSTOMERS, Math.round(100.0 * served / Config.CUSTOMERS) + "% complete");
        kAvg.set(String.format("%.1fs", s.avgTotalSec()), String.format("longest %.1fs", s.maxTotalSec()));
        kWash.set(f.washers.peak() + " / " + Config.WASHERS, "now " + f.washers.inUse() + " running");
        kDry.set(f.dryers.peak() + " / " + Config.DRYERS, "now " + f.dryers.inUse() + " running");
        kActive.set(String.valueOf(f.activeCustomers()), s.arrived.get() + " arrived so far");
        kQueue.set(String.valueOf(f.payQueue.get()), "peak " + f.payQueuePeak.get());
        kFaults.set(String.valueOf(s.washerFaults.get() + s.kioskFaults.get()), "washer " + s.washerFaults.get() + "  |  kiosk " + s.kioskFaults.get());
        kRate.set(String.format("%.1f", elapsed > 1 ? served / (elapsed / 60.0) : 0), "customers per minute");

        washCard.badge = String.format("%d/%d ACTIVE  |  PEAK %d  |  QUEUE %d", f.washers.inUse(), Config.WASHERS, f.washers.peak(), f.washers.waiting());
        dryCard.badge = String.format("%d/%d ACTIVE  |  PEAK %d  |  QUEUE %d", f.dryers.inUse(), Config.DRYERS, f.dryers.peak(), f.dryers.waiting());
        payCard.badge = String.format("%d/%d ACTIVE  |  QUEUE %d", f.kiosks.inUse(), Config.KIOSKS, f.payQueue.get());
        for (Card cd : new Card[]{washCard, dryCard, payCard}) cd.repaint();
        for (JComponent comp : animated) if (comp.isShowing()) comp.repaint();
        pill.repaint();
        if (toasts.tick() || toasts.active()) toasts.repaint();      // one extra repaint after the last toast expires
    }

    // ------------------------------------------------------------------ report export
    /** Writes the final statistics and the requirement checklist to simulation_report.txt. */
    File saveReport() {
        Facility f = sim.facility;
        File out = new File("simulation_report.txt");
        try (PrintWriter w = new PrintWriter(new FileWriter(out))) {
            w.println("SMART LAUNDRY FACILITY SIMULATION - RUN REPORT");
            w.println("Generated by: " + session.user.fullName + " (" + role.label + ")   at " + new Date());
            w.println("Scenario: " + f.scenario + "   Speed: x" + (int) f.clock.speed + "   Finished: " + f.finished + "   Aborted: " + f.aborted);
            w.println();
            w.println("FINAL STATISTICS");
            for (String[] r : statRows(f)) w.println(String.format("  %-34s %s", r[0], r[1]));
            w.println();
            w.println("REQUIREMENTS");
            for (Req q : Req.evaluate(f)) {
                if (q.status == -1) w.println("\n" + q.title);
                else w.println(String.format("  [%s] %s - %s", q.status == 1 ? "MET" : q.status == 2 ? "N/A" : "...", q.title, q.evidence));
            }
            return out;
        } catch (IOException e) {
            return null;
        }
    }

    /** Development helper: take a screenshot after the given number of seconds, then exit. */
    void scheduleShot(double seconds, String file) {
        javax.swing.Timer t = new javax.swing.Timer((int) (seconds * 1000), e -> {
            Shots.save(getContentPane(), new File(file));
            System.exit(0);
        });
        t.setRepeats(false);
        t.start();
    }
}
