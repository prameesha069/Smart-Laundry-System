/**
 * One customer = one thread. Journey: wash -> dry -> pay.
 *
 * SAFETY NOTES
 *  - Resources are always acquired in the same order (washer -> dryer -> kiosk) and each one is
 *    RELEASED before the next is requested (the laundry is moved in a trolley). A customer therefore
 *    never holds one resource while waiting for another: no hold-and-wait, so no deadlock.
 *  - Every acquire is paired with a release in a finally block, so a failure/interrupt can never leak a machine.
 *  - Each customer only ever logs its own actions (the log line carries the thread name).
 */
final class Customer implements Runnable {
    private final int id;
    private final Facility f;

    Customer(int id, Facility f) {
        this.id = id;
        this.f = f;
    }

    @Override
    public void run() {
        final long arrival = System.nanoTime();
        f.stats.arrived.incrementAndGet();
        f.stage.set(id, 1);
        f.log.log(Level.INFO, "ARRIVAL", "arrived at the laundry with a basket of clothes");
        try {
            long washWait = wash();
            long dryWait = dry();
            long payWait = pay();
            long total = System.nanoTime() - arrival;
            f.stats.recordServed(total, washWait, dryWait, payWait);
            f.stage.set(id, 7);
            f.log.log(Level.OK, "EXIT", String.format("leaves - total time %.1fs (served %d/%d)",
                    f.clock.toSimSec(total), f.stats.served.get(), Config.CUSTOMERS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            f.log.log(Level.WARN, "SYSTEM", "interrupted - leaving without finishing");
        }
    }

    // ------------------------------------------------------------------ stage 1: washing
    private long wash() throws InterruptedException {
        f.log.log(Level.INFO, "WASH", "requesting a washing machine (busy " + f.washers.inUse() + "/" + Config.WASHERS
                + ", waiting " + f.washers.waiting() + ")");
        long q0 = System.nanoTime();
        Machine w = f.washers.acquire(id, f.clock);             // blocks while all 6 are busy
        long waited = System.nanoTime() - q0;
        f.stage.set(id, 2);
        try {
            f.log.log(Level.INFO, "WASH", String.format("got %s after waiting %.1fs (washers busy %d/%d)",
                    w.name, f.clock.toSimSec(waited), f.washers.inUse(), Config.WASHERS));
            for (int attempt = 1; ; attempt++) {
                int ms = Config.rnd(Config.WASH_MIN_MS, Config.WASH_MAX_MS);
                w.begin(f.clock, ms);
                f.log.log(Level.INFO, "WASH", String.format("%s cycle started (%.1fs, attempt %d)", w.name, ms / 1000.0, attempt));
                if (Config.chance(Config.washerFailP)) {       // 5% mid-cycle failure
                    f.clock.sleep(ms * (0.3 + 0.4 * Config.rnd01()));
                    w.state = MState.FAULT;
                    f.stats.washerFaults.incrementAndGet();
                    f.log.log(Level.ALARM, "WASH", w.name + " FAILED mid-cycle - repair, then retry");
                    f.clock.sleep(Config.WASHER_REPAIR_MS);
                    f.log.log(Level.WARN, "WASH", w.name + " repaired - restarting the cycle");
                } else {
                    f.clock.sleep(ms);
                    break;
                }
            }
            f.log.log(Level.OK, "WASH", w.name + " cycle complete - clothes taken out");
        } finally {
            f.washers.release(w);                                // always give the washer back
        }
        return waited;
    }

    // ------------------------------------------------------------------ stage 2: drying
    private long dry() throws InterruptedException {
        f.log.log(Level.INFO, "DRY", "requesting a dryer (busy " + f.dryers.inUse() + "/" + Config.DRYERS
                + ", waiting " + f.dryers.waiting() + ")");
        long q0 = System.nanoTime();
        f.stage.set(id, 3);
        Machine d = f.dryers.acquire(id, f.clock);
        long waited = System.nanoTime() - q0;
        f.stage.set(id, 4);
        try {
            int ms = Config.rnd(Config.DRY_MIN_MS, Config.DRY_MAX_MS);
            d.begin(f.clock, ms);
            f.log.log(Level.INFO, "DRY", String.format("got %s after waiting %.1fs - drying for %.1fs (dryers busy %d/%d)",
                    d.name, f.clock.toSimSec(waited), ms / 1000.0, f.dryers.inUse(), Config.DRYERS));
            f.clock.sleep(ms);
            f.log.log(Level.OK, "DRY", d.name + " cycle complete");
        } finally {
            f.dryers.release(d);
        }
        return waited;
    }

    // ------------------------------------------------------------------ stage 3: payment
    private long pay() throws InterruptedException {
        long q0 = System.nanoTime();
        f.stage.set(id, 5);
        int q = f.payQueue.incrementAndGet();
        f.payQueuePeak.accumulateAndGet(q, Math::max);
        f.log.log(Level.INFO, "PAY", "joined the payment queue (queue length " + q + ")");
        Machine k;
        try {
            f.checkOwnerCall(q);                                 // escalation rule (bonus)
            f.awaitKiosksOnline();                               // blocks while the kiosks are broken
            k = f.kiosks.acquire(id, f.clock);                   // blocks while both kiosks are busy
        } finally {
            f.payQueue.decrementAndGet();
        }
        long waited = System.nanoTime() - q0;
        f.stage.set(id, 6);
        try {
            f.log.log(Level.INFO, "PAY", String.format("got kiosk %s after %.1fs in the queue", k.name, f.clock.toSimSec(waited)));
            for (int attempt = 1; ; attempt++) {
                int ms = Config.rnd(Config.PAY_MIN_MS, Config.PAY_MAX_MS);
                k.begin(f.clock, ms);
                if (Config.chance(Config.kioskFailP)) {        // 5% kiosk failure
                    f.clock.sleep(ms * (0.2 + 0.4 * Config.rnd01()));
                    k.state = MState.FAULT;
                    f.stats.kioskFaults.incrementAndGet();
                    f.log.log(Level.ALARM, "PAY", k.name + " FAILED - retrying the payment in "
                            + Config.KIOSK_RETRY_MS / 1000 + "s");
                    f.clock.sleep(Config.KIOSK_RETRY_MS);
                    f.log.log(Level.WARN, "PAY", k.name + " back online - retry #" + attempt);
                } else {
                    f.clock.sleep(ms);
                    break;
                }
            }
            f.log.log(Level.OK, "PAY", "payment accepted on " + k.name);
        } finally {
            f.kiosks.release(k);
        }
        return waited;
    }
}
