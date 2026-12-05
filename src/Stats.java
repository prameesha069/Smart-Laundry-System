import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Thread-safe statistics. Many customer threads update it at the same time, so every field is an
 * atomic / LongAdder (no synchronized block needed, no lost updates).
 */
final class Stats {
    final AtomicInteger arrived = new AtomicInteger();
    final AtomicInteger served = new AtomicInteger();
    final AtomicInteger washerFaults = new AtomicInteger();
    final AtomicInteger kioskFaults = new AtomicInteger();

    private final LongAdder totalNs = new LongAdder();
    private final LongAdder washWaitNs = new LongAdder();
    private final LongAdder dryWaitNs = new LongAdder();
    private final LongAdder payWaitNs = new LongAdder();
    private final AtomicLong maxNs = new AtomicLong();
    private final SimClock clock;

    Stats(SimClock clock) { this.clock = clock; }

    /** Called once by each customer thread when it has paid and left. */
    void recordServed(long totalTimeNs, long washWait, long dryWait, long payWait) {
        totalNs.add(totalTimeNs);
        washWaitNs.add(washWait);
        dryWaitNs.add(dryWait);
        payWaitNs.add(payWait);
        maxNs.accumulateAndGet(totalTimeNs, Math::max);
        served.incrementAndGet();
    }

    private double avg(LongAdder a) {
        int n = served.get();
        return n == 0 ? 0 : clock.toSimSec(a.sum()) / n;
    }

    double avgTotalSec() { return avg(totalNs); }
    double avgWashWaitSec() { return avg(washWaitNs); }
    double avgDryWaitSec() { return avg(dryWaitNs); }
    double avgPayWaitSec() { return avg(payWaitNs); }
    double maxTotalSec() { return clock.toSimSec(maxNs.get()); }
}
