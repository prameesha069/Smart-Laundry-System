import java.util.concurrent.TimeUnit;

/**
 * Simulation clock. All durations in the handout are "simulation time".
 * speed = 1 means real time (what you use for the video); speed > 1 only compresses real time for quick testing.
 */
final class SimClock {
    final double speed;
    private volatile long t0 = -1;   // set when the simulation starts

    SimClock(double speed) { this.speed = speed; }

    void start() { t0 = System.nanoTime(); }

    /** Sleep for the given number of simulation milliseconds. */
    void sleep(double simMs) throws InterruptedException {
        TimeUnit.NANOSECONDS.sleep((long) (simMs * 1_000_000.0 / speed));
    }

    /** Simulation seconds since start (0 before start). */
    double nowSec() {
        long s = t0;
        return s < 0 ? 0 : (System.nanoTime() - s) / 1e9 * speed;
    }

    double toSimSec(long realNanos) { return realNanos / 1e9 * speed; }
}
