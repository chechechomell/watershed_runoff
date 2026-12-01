public class RunoffCalculator {

    /**
     * Computes peak/estimated runoff using the Rational Method: Q = C * I * A
     * Where:
     * - C = runoff coefficient / permeability-derived runoff factor (0.0 to 1.0)
     * - I = rainfall intensity in mm/hr
     * - A = catchment area in sq km (1 sq km = 1,000,000 sq m)
     *
     * Formula: Q (m^3/s) = C * (I / 1000.0 / 3600.0) * (A * 1_000_000.0)
     * Simplified: Q (m^3/s) = 0.2778 * C * I * A
     */
    public static double calculateRunoffVolume(double runoffCoeff, double intensityMmPerHr, double areaSqKm) {
        return 0.2778 * runoffCoeff * intensityMmPerHr * areaSqKm;
    }

    public static String classifyRiskLevel(double runoffVolume) {
        if (runoffVolume < 15.0) {
            return "LOW";
        } else if (runoffVolume < 50.0) {
            return "MODERATE";
        } else if (runoffVolume < 120.0) {
            return "HIGH";
        } else {
            return "CRITICAL";
        }
    }
}