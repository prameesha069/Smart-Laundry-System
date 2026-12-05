/** One telemetry sample (taken periodically by the Telemetry-Sampler thread). */
final class Sample {
    final double t;
    final int washers, dryers, payQueue;
    final double kw;

    Sample(double t, int washers, int dryers, int payQueue, double kw) {
        this.t = t; this.washers = washers; this.dryers = dryers; this.payQueue = payQueue; this.kw = kw;
    }
}
