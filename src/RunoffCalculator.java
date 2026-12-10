public class RunoffCalculator {

    public static double calculateRunoffVolume(double runoffCoeff,
        double intensityMmPerHr, double areaSqKm) {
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