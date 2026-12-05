import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * The shared facility: washer pool, dryer pool, kiosk pool, the payment "gate" used by the congested
 * scenario, the owner escalation and the telemetry sampler. Everything here is shared between the
 * 50 customer threads, the owner thread, the sampler thread and the GUI thread.
 */
final class Facility {
    final Scenario scenario;
    final SimClock clock;
    final EventLog log;
    final Stats stats;

    final Pool washers = new Pool(Kind.WASHER, Config.WASHERS);
    final Pool dryers = new Pool(Kind.DRYER, Config.DRYERS);
    final Pool kiosks = new Pool(Kind.KIOSK, Config.KIOSKS);

    /** Customers currently in the payment queue (waiting for the gate or for a kiosk). */
    final AtomicInteger payQueue = new AtomicInteger();
    final AtomicInteger payQueuePeak = new AtomicInteger();

    // ---- payment gate: ReentrantLock + Condition (used by the congested scenario) ----
    private final ReentrantLock gateLock = new ReentrantLock(true);
    private final Condition kiosksOnline = gateLock.newCondition();
    private volatile boolean outage;

    // ---- owner escalation ----
    private final AtomicBoolean ownerCalled = new AtomicBoolean();
    private final CountDownLatch ownerSignal = new CountDownLatch(1);
    volatile String ownerStatus = "STANDBY";
    volatile double ownerCalledAt = -1;
    volatile double outageResolvedAt = -1;

    volatile boolean running;
    volatile boolean finished;
    volatile boolean aborted;      // true when the run was stopped with the emergency stop
    volatile double finishedAt;

    /** Where each customer is right now (0 = not arrived, 1 wash queue, 2 washing, 3 dry queue, 4 drying, 5 pay queue, 6 paying, 7 done). Read by the floor plan. */
    final AtomicIntegerArray stage = new AtomicIntegerArray(Config.CUSTOMERS + 1);

    // ---- telemetry history (written by the sampler thread, read by the GUI) ----
    private final ReentrantLock sampleLock = new ReentrantLock();
    private final ArrayDeque<Sample> samples = new ArrayDeque<>();
    private double energyKwh;
    private double lastSampleT;
    private double lastKw;
    private ScheduledExecutorService sampler;

    Facility(Scenario scenario, SimClock clock, EventLog log) {
        this.scenario = scenario;
        this.clock = clock;
        this.log = log;
        this.stats = new Stats(clock);
    }

    // ------------------------------------------------------------------ lifecycle
    void start() {
        clock.start();
        running = true;
        sampler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Telemetry-Sampler");
            t.setDaemon(true);
            return t;
        });
        sampler.scheduleAtFixedRate(this::takeSample, 0, 250, TimeUnit.MILLISECONDS);
    }

    void finish() {
        takeSample();
        finishedAt = clock.nowSec();
        finished = true;
        running = false;
        if (sampler != null) sampler.shutdownNow();
    }

    /** Bonus scenario: both payment kiosks are broken from the start of the day. */
    void beginScenario() {
        if (scenario != Scenario.CONGESTED) return;
        gateLock.lock();
        try {
            outage = true;
            for (Machine k : kiosks.machines) k.state = MState.OFFLINE;
        } finally {
            gateLock.unlock();
        }
        log.log(Level.ALARM, "PAY", "BOTH payment kiosks are OUT OF ORDER for the day - a queue will build up");
    }

    // ------------------------------------------------------------------ payment gate
    /** Customers block here while the kiosks are down (Condition.await releases the lock while waiting). */
    void awaitKiosksOnline() throws InterruptedException {
        gateLock.lockInterruptibly();
        try {
            while (outage) kiosksOnline.await();           // loop guards against spurious wake-ups
        } finally {
            gateLock.unlock();
        }
    }

    /** Called by the owner thread: kiosks back online, wake every waiting customer at once. */
    void repairKiosks() {
        gateLock.lock();
        try {
            // state is reset BEFORE waking the customers; they cannot pass the gate until we unlock.
            for (Machine k : kiosks.machines) k.state = MState.IDLE;
            outage = false;
            outageResolvedAt = clock.nowSec();
            kiosksOnline.signalAll();
        } finally {
            gateLock.unlock();
        }
    }

    boolean isOutage() { return outage; }

    /**
     * Escalation rule from the handout: when 30 customers are in the payment queue and the kiosks are
     * still down, call the owner. compareAndSet guarantees the owner is called exactly once even if
     * several customers reach the threshold at the same moment.
     */
    void checkOwnerCall(int queueLength) {
        if (outage && queueLength >= Config.OWNER_QUEUE_THRESHOLD && ownerCalled.compareAndSet(false, true)) {
            ownerCalledAt = clock.nowSec();
            ownerStatus = "CALLED";
            log.log(Level.ALARM, "OWNER", "payment queue reached " + queueLength + " customers - CALLING THE OWNER");
            ownerSignal.countDown();                        // wakes the Owner thread
        }
    }

    void awaitOwnerCall() throws InterruptedException { ownerSignal.await(); }

    // ------------------------------------------------------------------ telemetry
    private void takeSample() {
        try {
            double t = clock.nowSec();
            double kw = Telemetry.BASE_KW;
            for (Machine m : washers.machines) kw += Telemetry.powerKw(m.kind, m.state);
            for (Machine m : dryers.machines) kw += Telemetry.powerKw(m.kind, m.state);
            for (Machine m : kiosks.machines) kw += Telemetry.powerKw(m.kind, m.state);
            sampleLock.lock();
            try {
                energyKwh += lastKw * (t - lastSampleT) / 3600.0;
                lastSampleT = t;
                lastKw = kw;
                samples.addLast(new Sample(t, washers.inUse(), dryers.inUse(), payQueue.get(), kw));
                if (samples.size() > 2400) samples.removeFirst();
            } finally {
                sampleLock.unlock();
            }
        } catch (RuntimeException ignored) {
            // a failing sample must never kill the scheduled task
        }
    }

    List<Sample> samplesCopy() {
        sampleLock.lock();
        try { return new ArrayList<>(samples); } finally { sampleLock.unlock(); }
    }

    double energyKwh() {
        sampleLock.lock();
        try { return energyKwh; } finally { sampleLock.unlock(); }
    }

    double currentKw() {
        sampleLock.lock();
        try { return lastKw; } finally { sampleLock.unlock(); }
    }

    int activeCustomers() { return stats.arrived.get() - stats.served.get(); }
}
