import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * A pool of identical machines (6 washers, 4 dryers or 2 kiosks).
 *
 * CONCURRENCY DESIGN
 *  - A fair Semaphore counts free machines: threads block (FIFO) when every machine is busy.
 *    This implements "customers must wait if all machines are occupied" and prevents starvation.
 *  - Holding a permit is NOT enough to know WHICH machine is free, so a ReentrantLock (claimLock)
 *    protects the short critical section that picks a free machine. Two customers can never get the
 *    same machine (mutual exclusion).
 *  - Counters used by the statistics are atomics; the "peak" is updated with a lock-free
 *    compare-and-set loop (accumulateAndGet) so the maximum is never lost to a race.
 */
final class Pool {
    final Kind kind;
    final Machine[] machines;
    private final Semaphore permits;
    private final ReentrantLock claimLock = new ReentrantLock();
    private final AtomicInteger inUse = new AtomicInteger();
    private final AtomicInteger waiting = new AtomicInteger();
    private final AtomicInteger peak = new AtomicInteger();

    Pool(Kind kind, int size) {
        this.kind = kind;
        this.machines = new Machine[size];
        for (int i = 0; i < size; i++) machines[i] = new Machine(kind, i + 1);
        this.permits = new Semaphore(size, true);          // fair = FIFO queue
    }

    /** Blocks until a machine is free, then returns the machine that now belongs to this customer. */
    Machine acquire(int customerId, SimClock clock) throws InterruptedException {
        waiting.incrementAndGet();
        try {
            permits.acquire();                              // (1) wait for a free machine
            claimLock.lock();                               // (2) pick WHICH one, atomically
            try {
                for (Machine m : machines) {
                    if (!m.claimed) {
                        m.claimed = true;
                        m.customerId = customerId;
                        m.durationSec = 0;
                        m.startSec = clock.nowSec();
                        m.state = MState.RUNNING;
                        peak.accumulateAndGet(inUse.incrementAndGet(), Math::max);   // atomic max
                        return m;
                    }
                }
            } finally {
                claimLock.unlock();
            }
            permits.release();                              // cannot happen; keeps the invariant if it does
            throw new IllegalStateException("permit without a free machine in pool " + kind);
        } finally {
            waiting.decrementAndGet();
        }
    }

    /** Gives the machine back and wakes up the next waiting customer. */
    void release(Machine m) {
        claimLock.lock();
        try {
            m.cycles.incrementAndGet();
            m.customerId = -1;
            m.state = MState.IDLE;
            m.claimed = false;
            inUse.decrementAndGet();
        } finally {
            claimLock.unlock();
        }
        permits.release();                                  // after the slot is really free
    }

    int inUse() { return inUse.get(); }
    int waiting() { return waiting.get(); }
    int peak() { return peak.get(); }
    int size() { return machines.length; }
}
