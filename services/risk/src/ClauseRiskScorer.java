import java.util.List;

/**
 * Weighted 0-100 clause risk scorer for ClauseQueue.
 * Weights: Low=10, Medium=20, High=40, Missing=15 (clamped to 0..100).
 */
public final class ClauseRiskScorer {
    public enum Severity {
        LOW(10),
        MEDIUM(20),
        HIGH(40),
        MISSING(15);

        final int weight;
        Severity(int weight) { this.weight = weight; }
    }

    public record Finding(String clauseName, Severity severity) {}

    public static int computeScore(List<Finding> findings) {
        int total = 0;
        for (Finding f : findings) {
            total += f.severity().weight;
        }
        return Math.min(100, total);
    }

    public static String band(int score) {
        if (score >= 70) return "critical";
        if (score >= 40) return "elevated";
        if (score >= 20) return "moderate";
        return "low";
    }
}
