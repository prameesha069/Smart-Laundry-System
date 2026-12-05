import java.util.ArrayList;
import java.util.List;

/** One requirement of the handout with live evidence from the running system. */
final class Req {
    final String title, evidence;
    final int status;          // -1 = group header, 0 = pending, 1 = met, 2 = needs another scenario
    Req(String title, String evidence, int status) { this.title = title; this.evidence = evidence; this.status = status; }

    static List<Req> evaluate(Facility f) {
        Stats s = f.stats;
        boolean cong = f.scenario == Scenario.CONGESTED;
        int tx = 0;
        for (Machine k : f.kiosks.machines) tx += k.cycles.get();
        List<Req> r = new ArrayList<>();
        r.add(new Req("BASIC REQUIREMENTS", "", -1));
        r.add(new Req("Each customer is a thread (50 customers)", s.arrived.get() + " of " + Config.CUSTOMERS + " customer threads created", s.arrived.get() >= Config.CUSTOMERS ? 1 : 0));
        r.add(new Req("Random arrivals every 0-3 seconds", "Arrival-Generator thread sleeps a random 0-3 s", s.arrived.get() >= 2 ? 1 : 0));
        r.add(new Req("Washing: wait if all 6 busy, 4-6 s", String.format("peak %d/%d in use, avg wait %.1f s", f.washers.peak(), Config.WASHERS, s.avgWashWaitSec()), s.served.get() > 0 ? 1 : 0));
        r.add(new Req("Drying: wait for a dryer, 3-5 s", String.format("peak %d/%d in use, avg wait %.1f s", f.dryers.peak(), Config.DRYERS, s.avgDryWaitSec()), s.served.get() > 0 ? 1 : 0));
        r.add(new Req("Payment: 2 kiosks, 1-2 s", String.format("%d payments, avg wait %.1f s", tx, s.avgPayWaitSec()), s.served.get() > 0 ? 1 : 0));
        r.add(new Req("ADDITIONAL REQUIREMENTS", "", -1));
        boolean safe = f.washers.peak() <= Config.WASHERS && f.dryers.peak() <= Config.DRYERS && f.kiosks.peak() <= Config.KIOSKS;
        r.add(new Req("Mutual exclusion (Semaphore + ReentrantLock)", "never more than 6 / 4 / 2 machines in use", safe && s.served.get() > 0 ? 1 : 0));
        r.add(new Req("Washer failure 5%: wait and retry", s.washerFaults.get() == 0 ? "none occurred in this run (5% chance)" : s.washerFaults.get() + " failures handled", f.finished ? 1 : 0));
        r.add(new Req("Kiosk failure 5%: retry after 2 s", s.kioskFaults.get() == 0 ? "none occurred in this run (5% chance)" : s.kioskFaults.get() + " failures handled", f.finished ? 1 : 0));
        r.add(new Req("Statistics collected", String.format("served %d, avg %.1f s, max washers %d, max dryers %d", s.served.get(), s.avgTotalSec(), f.washers.peak(), f.dryers.peak()), f.finished ? 1 : 0));
        r.add(new Req("Concurrency visible in the output", "every log line names its thread (Event Log page)", s.arrived.get() > 0 ? 1 : 0));
        r.add(new Req("Simulation duration about 1-2 minutes", f.finished ? String.format("this run: %.1f s", f.finishedAt) : "running...", f.finished && f.finishedAt >= 55 && f.finishedAt <= 130 ? 1 : 0));
        r.add(new Req("BONUS REQUIREMENTS", "", -1));
        String ev = !cong ? "select CONGESTED and run again" : f.ownerCalledAt < 0 ? "waiting for 30 customers in the queue..." : String.format("owner called at %.1f s, kiosks restored at %.1f s", f.ownerCalledAt, Math.max(0, f.outageResolvedAt));
        r.add(new Req("Congested scenario: owner called at 30 queued", ev, !cong ? 2 : "RESOLVED".equals(f.ownerStatus) ? 1 : 0));
        r.add(new Req("GUI visualising the laundromat", "this dashboard", 1));
        return r;
    }
}
