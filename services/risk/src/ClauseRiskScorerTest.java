import java.util.List;

public final class ClauseRiskScorerTest {
    private static void assertTrue(boolean ok, String msg) {
        if (!ok) throw new AssertionError("FAIL: " + msg);
    }

    public static void main(String[] args) {
        var findings = List.of(
            new ClauseRiskScorer.Finding("Uncapped Liability", ClauseRiskScorer.Severity.HIGH),
            new ClauseRiskScorer.Finding("Auto-Renewal Notice", ClauseRiskScorer.Severity.MEDIUM),
            new ClauseRiskScorer.Finding("Data Deletion SLA", ClauseRiskScorer.Severity.MISSING)
        );
        int score = ClauseRiskScorer.computeScore(findings);
        assertTrue(score == 75, "Expected 75 (40+20+15), got " + score);
        assertTrue("critical".equals(ClauseRiskScorer.band(score)), "Expected critical band");

        int capped = ClauseRiskScorer.computeScore(List.of(
            new ClauseRiskScorer.Finding("A", ClauseRiskScorer.Severity.HIGH),
            new ClauseRiskScorer.Finding("B", ClauseRiskScorer.Severity.HIGH),
            new ClauseRiskScorer.Finding("C", ClauseRiskScorer.Severity.HIGH)
        ));
        assertTrue(capped == 100, "Expected capped score 100, got " + capped);
        System.out.println("ClauseRiskScorerTest: ALL PASSED");
    }
}
