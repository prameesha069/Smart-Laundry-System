import java.util.concurrent.ThreadLocalRandom;

/**
 * Every number from the handout lives here, together with the assumptions we had to make.
 * Times are in SIMULATION milliseconds.
 */
final class Config {
    private Config() { }

    // ---- facility size (handout) ----
    static final int WASHERS = 6;
    static final int DRYERS = 4;
    static final int KIOSKS = 2;
    static final int CUSTOMERS = 50;

    // ---- timings (handout) ----
    static final int ARRIVAL_MIN_MS = 0,    ARRIVAL_MAX_MS = 3000;
    static final int WASH_MIN_MS = 4000,    WASH_MAX_MS = 6000;
    static final int DRY_MIN_MS = 3000,     DRY_MAX_MS = 5000;
    static final int PAY_MIN_MS = 1000,     PAY_MAX_MS = 2000;

    // ---- failures (handout) ----
    static volatile double washerFailP = 0.05;  // 5% chance a washer fails mid-cycle (handout value)
    static volatile double kioskFailP = 0.05;   // 5% chance a kiosk fails (handout value)
    static final int KIOSK_RETRY_MS = 2000;     // retry payment after 2 seconds

    // ---- assumptions we added (stated in the report) ----
    static final int WASHER_REPAIR_MS = 2000;   // A1: a failed washer is reset in 2 s, then the cycle restarts
    static final int OWNER_QUEUE_THRESHOLD = 30;// handout: owner called at 30 customers in the payment queue
    static final int OWNER_TRAVEL_MS = 3000;    // A2: owner needs 3 s to reach the shop
    static final int OWNER_REPAIR_MS = 4000;    // A3: owner needs 4 s to repair both kiosks

    static int rnd(int lo, int hi) { return ThreadLocalRandom.current().nextInt(lo, hi + 1); }
    static double rnd01() { return ThreadLocalRandom.current().nextDouble(); }
    static boolean chance(double p) { return rnd01() < p; }
}
