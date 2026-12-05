import java.io.File;
import javax.swing.SwingUtilities;

/**
 * SMART LAUNDRY FACILITY SIMULATION  -  CCP Individual Assignment
 *
 * HOW TO RUN (one file, JDK 11 or newer):
 *     open this folder in VS Code and click "Run" above main() in Main.java
 *   or:  javac -d out src/*.java   then   java -cp out Main
 * OPTIONS:  --autostart  --congested  --headless  --chaos  --speed 4  --page 3
 *
 * FILE LAYOUT
 *   PART 1  simulation core  (threads, Semaphore, ReentrantLock, Condition, atomics, statistics)
 *   PART 2  dashboard building blocks (theme, cards, buttons, charts)
 *   PART 3  dashboard pages and window
 */
public class Main {
    public static void main(String[] args) throws Exception {
        boolean headless = false;
        App app = new App();
        String loginAs = null, loginShot = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--headless": headless = true; break;
                case "--autostart": app.autostart = true; break;
                case "--congested": app.scenario = Scenario.CONGESTED; break;
                case "--chaos": Config.washerFailP = 0.25; Config.kioskFailP = 0.25; break;   // demo: 25% failures
                case "--speed": app.speed = Double.parseDouble(args[++i]); break;
                case "--page": app.page = Integer.parseInt(args[++i]) - 1; break;
                case "--login": loginAs = args[++i]; break;                                     // skip the sign-in screen (testing)
                case "--loginshot": loginShot = args[++i]; break;                               // dev helper
                case "--shot": app.shotAt = Double.parseDouble(args[++i]); app.shotFile = args[++i]; break;   // dev helper
                default: System.out.println("unknown option " + args[i]);
            }
        }
        if (headless) {
            Simulation sim = new Simulation(app.scenario, app.speed, true, null, null);
            sim.start();
            sim.await();
            return;
        }
        final String la = loginAs, ls = loginShot;
        SwingUtilities.invokeLater(() -> {
            Theme.installLookAndFeel();
            if (la != null) {
                LoginResult r = app.auth.login(la, AuthService.demoPassword(la));
                if (r.session != null) app.openDashboard(r.session);
            } else {
                LoginFrame lf = app.showLogin();
                if (ls != null) {
                    javax.swing.Timer t = new javax.swing.Timer(1500, e -> { Shots.save(lf.getContentPane(), new File(ls)); System.exit(0); });
                    t.setRepeats(false);
                    t.start();
                }
            }
        });
    }
}
