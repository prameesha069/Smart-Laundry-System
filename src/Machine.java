import java.util.concurrent.atomic.AtomicInteger;

/**
 * One physical device. Fields that the dashboard reads are volatile so the GUI thread always sees
 * fresh values; they are only WRITTEN by the single customer thread that currently owns the device
 * (ownership is guaranteed by the Pool's Semaphore + lock), so there is no write-write race.
 */
final class Machine {
    final Kind kind;
    final int number;
    final String name;

    volatile MState state = MState.IDLE;
    volatile int customerId = -1;
    volatile double startSec;
    volatile double durationSec;
    final AtomicInteger cycles = new AtomicInteger();

    /** true while a customer owns this machine; guarded by Pool.claimLock. */
    boolean claimed;

    Machine(Kind kind, int number) {
        this.kind = kind;
        this.number = number;
        this.name = (kind == Kind.WASHER ? "W" : kind == Kind.DRYER ? "D" : "K") + number;
    }

    /** Start (or restart) a cycle that lasts ms simulation-milliseconds. */
    void begin(SimClock clock, double ms) {
        durationSec = ms / 1000.0;
        startSec = clock.nowSec();
        state = MState.RUNNING;
    }

    double progress(SimClock clock) {
        double d = durationSec;
        if (d <= 0) return 0;
        return Math.max(0, Math.min(1, (clock.nowSec() - startSec) / d));
    }

    double remainingSec(SimClock clock) {
        return Math.max(0, durationSec - (clock.nowSec() - startSec));
    }
}
