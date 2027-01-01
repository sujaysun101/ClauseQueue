# ClauseQueue

Contract intake, renewal-window tracking, and weighted 0–100 clause risk scoring (Low 10 / Medium 20 / High 40 / Missing 15).

## Architecture (V2)

| Layer | Technology | Location |
|---|---|---|
| **Risk Scorer Engine** | Java 17 (weighted 0–100 cap & severity bands) | `services/risk/` |
| **Contract Utilities** | Python 3.13 (`clause_risk`, `deadline_digest`, `intake`, `renewal_window`, `risk_score`) | `tools/` |
| **Database** | Standalone PostgreSQL 17 | `db/schema.sql` |
| **Backend & Web UI** | Backend service + Next.js frontend | `backend/`, `src/` |
| **Infra & Monitoring** | Terraform, Prometheus config, k6 smoke test | `infra/`, `monitoring/`, `loadtest/` |

## Verification

```bash
javac services/risk/src/ClauseRiskScorer.java services/risk/src/ClauseRiskScorerTest.java && java -cp services/risk/src ClauseRiskScorerTest
```
