/** Application controller: sign-in screen <-> dashboard. */
final class App {
    final AuditLog audit = new AuditLog();
    final AuthService auth = new AuthService(audit);
    Scenario scenario = Scenario.NORMAL;
    double speed = 1;
    int page = 0;
    boolean autostart;
    String shotFile;
    double shotAt;

    LoginFrame showLogin() {
        LoginFrame lf = new LoginFrame(auth, this::openDashboard);
        lf.setVisible(true);
        return lf;
    }

    void openDashboard(Session session) {
        Dashboard d = new Dashboard(session, audit, auth, scenario, speed, Math.max(0, Math.min(7, page)), this::showLogin);
        d.setVisible(true);
        if (autostart || shotFile != null) d.startSimulation();
        if (shotFile != null) d.scheduleShot(shotAt, shotFile);
    }
}
