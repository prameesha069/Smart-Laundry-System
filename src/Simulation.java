import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Runs one complete simulation: creates the facility, the arrival generator, the customer threads
 * and (in the congested scenario) the owner thread; waits for everybody with join(); prints the report.
 */
final class Simulation {
    final Facility facility;
    private final Scenario scenario;
    private final Runnable onFinish;
    private final List<Thread> customers = Collections.synchronizedList(new ArrayList<Thread>());
    private final Thread controller = new Thread(this::control, "Simulation-Control");
    private volatile Thread generator;
    private volatile Thread ownerThread;
    private boolean started;

    Simulation(Scenario scenario, double speed, boolean console, Consumer<LogEvent> listener, Runnable onFinish) {
        SimClock clock = new SimClock(speed);
        EventLog log = new EventLog(clock, console);
        if (listener != null) log.addListener(listener);
        this.facility = new Facility(scenario, clock, log);
        this.scenario = scenario;
        this.onFinish = onFinish;
    }

    synchronized void start() {
        if (started) return;
        started = true;
        facility.start();
        controller.start();
    }

    boolean isStarted() { return started; }

    /**
     * EMERGENCY STOP: interrupts the arrival generator, every customer thread and the owner. Every blocking call
     * (Semaphore.acquire, Condition.await, sleep, CountDownLatch.await) throws InterruptedException, the customers
     * release their machines in finally blocks, and the controller's join() calls then return normally.
     */
    void abort(String by) {
        if (!facility.running || facility.aborted) return;
        facility.aborted = true;
        facility.log.log(Level.ALARM, "SYSTEM", "EMERGENCY STOP by " + by + " - interrupting all threads");
        synchronized (customers) {
            for (Thread t : customers) t.interrupt();
        }
        Thread g = generator;
        if (g != null) g.interrupt();
        Thread o = ownerThread;
        if (o != null) o.interrupt();
    }

    void await() throws InterruptedException { controller.join(); }

    // ------------------------------------------------------------------ controller thread
    private void control() {
        Facility f = facility;
        f.log.log(Level.INFO, "SYSTEM", String.format("Simulation started | scenario=%s | %d washers, %d dryers, %d kiosks | %d customers | speed x%.0f",
                scenario, Config.WASHERS, Config.DRYERS, Config.KIOSKS, Config.CUSTOMERS, f.clock.speed));
        f.beginScenario();
        if (scenario == Scenario.CONGESTED) {
            Thread owner = new Thread(new Owner(f), "Owner");
            owner.setDaemon(true);
            ownerThread = owner;
            owner.start();
        }
        Thread gen = new Thread(this::generateArrivals, "Arrival-Generator");
        generator = gen;
        gen.start();
        try {
            gen.join();                                   // all customers have been created...
            for (Thread t : new ArrayList<>(customers)) t.join();// ...now wait until every one has left
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        f.finish();
        printReport();
        if (onFinish != null) onFinish.run();
    }

    /** Creates 50 customer threads; a new customer arrives every 0-3 seconds (random). */
    private void generateArrivals() {
        try {
            for (int i = 1; i <= Config.CUSTOMERS; i++) {
                Thread t = new Thread(new Customer(i, facility), String.format("Customer-%02d", i));
                synchronized (customers) {                        // same lock as abort(): no customer can slip in after the stop
                    if (facility.aborted) break;
                    customers.add(t);
                    t.start();
                }
                if (i < Config.CUSTOMERS) facility.clock.sleep(Config.rnd(Config.ARRIVAL_MIN_MS, Config.ARRIVAL_MAX_MS));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void printReport() {
        Facility f = facility;
        Stats s = f.stats;
        double dur = f.finishedAt;
        f.log.log(f.aborted ? Level.WARN : Level.OK, "REPORT", f.aborted ? "========== STATISTICS (RUN ABORTED BY E-STOP) ==========" : "================ FINAL STATISTICS ================");
        f.log.log(Level.OK, "REPORT", String.format("Total customers served        : %d / %d", s.served.get(), Config.CUSTOMERS));
        f.log.log(Level.OK, "REPORT", String.format("Average total time / customer : %.2f s (max %.2f s)", s.avgTotalSec(), s.maxTotalSec()));
        f.log.log(Level.OK, "REPORT", String.format("Max concurrent washers in use : %d / %d", f.washers.peak(), Config.WASHERS));
        f.log.log(Level.OK, "REPORT", String.format("Max concurrent dryers in use  : %d / %d", f.dryers.peak(), Config.DRYERS));
        f.log.log(Level.OK, "REPORT", String.format("Average wait (wash/dry/pay)   : %.2f / %.2f / %.2f s", s.avgWashWaitSec(), s.avgDryWaitSec(), s.avgPayWaitSec()));
        f.log.log(Level.OK, "REPORT", String.format("Washer failures / kiosk faults: %d / %d", s.washerFaults.get(), s.kioskFaults.get()));
        f.log.log(Level.OK, "REPORT", String.format("Peak payment queue            : %d", f.payQueuePeak.get()));
        f.log.log(Level.OK, "REPORT", String.format("Energy used                   : %.3f kWh", f.energyKwh()));
        f.log.log(Level.OK, "REPORT", String.format("Simulation duration           : %.1f s", dur));
    }
}
