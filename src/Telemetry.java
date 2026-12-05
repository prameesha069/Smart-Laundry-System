/**
 * Simulated sensor model (power, temperature, vibration) for each device state.
 * This is what makes the dashboard behave like an industrial IoT / SCADA screen.
 */
final class Telemetry {
    private Telemetry() { }

    /** Facility base load (lighting, HVAC, router, CCTV) in kW. */
    static final double BASE_KW = 0.8;

    static double powerKw(Kind k, MState s) {
        switch (k) {
            case WASHER: return s == MState.RUNNING ? 1.10 : s == MState.FAULT ? 0.25 : 0.04;
            case DRYER:  return s == MState.RUNNING ? 2.40 : s == MState.FAULT ? 0.30 : 0.05;
            default:     return s == MState.RUNNING ? 0.18 : s == MState.OFFLINE ? 0.00 : 0.08;
        }
    }

    /** noise is in [-1, 1]. */
    static double tempC(Kind k, MState s, double noise) {
        switch (k) {
            case WASHER: return s == MState.RUNNING ? 40 + 4 * noise : s == MState.FAULT ? 52 + 2 * noise : 22 + 0.3 * noise;
            case DRYER:  return s == MState.RUNNING ? 68 + 5 * noise : s == MState.FAULT ? 86 + 2 * noise : 24 + 0.3 * noise;
            default:     return s == MState.OFFLINE ? 24 + 0.2 * noise : 31 + noise;
        }
    }

    static double vibration(Kind k, MState s, double noise) {
        switch (k) {
            case WASHER: return s == MState.RUNNING ? 2.4 + 0.6 * noise : s == MState.FAULT ? 7.5 + noise : 0.05;
            case DRYER:  return s == MState.RUNNING ? 1.6 + 0.3 * noise : s == MState.FAULT ? 6.0 + noise : 0.05;
            default:     return 0.0;
        }
    }
}
