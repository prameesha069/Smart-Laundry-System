/**
 * The shop owner (bonus scenario). Sleeps until a customer thread signals that 30 customers are
 * queueing at the dead kiosks, then travels to the shop, repairs both kiosks and wakes everybody up.
 */
final class Owner implements Runnable {
    private final Facility f;

    Owner(Facility f) { this.f = f; }

    @Override
    public void run() {
        try {
            f.awaitOwnerCall();                                   // blocks on a CountDownLatch
            f.log.log(Level.WARN, "OWNER", "emergency call received - travelling to the shop (ETA "
                    + Config.OWNER_TRAVEL_MS / 1000 + "s)");
            f.clock.sleep(Config.OWNER_TRAVEL_MS);
            f.ownerStatus = "ON-SITE";
            f.log.log(Level.INFO, "OWNER", "arrived - inspecting payment kiosks K1 and K2");
            f.ownerStatus = "REPAIRING";
            f.clock.sleep(Config.OWNER_REPAIR_MS);
            f.repairKiosks();
            f.ownerStatus = "RESOLVED";
            f.log.log(Level.OK, "OWNER", "kiosks K1 and K2 repaired - payment service restored, queue released");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
