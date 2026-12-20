# ClauseQueue backend

First slice of the ClauseQueue rewrite (Dec 18 stack audit, section 4.20):
Java 21, Spring Boot 3, Thymeleaf, Postgres. The Next.js app stays as it is;
this backend goes in beside it under `backend/`. The Thymeleaf queue board is
the primary interface; the REST surface under `/api` is for integrations.

ClauseQueue is workflow tooling for matter intake, review, and approval. It
tracks and routes legal-operations work. It does not give legal advice.

## What is in this slice

- A durable matter queue. Matters move QUEUED -> CLAIMED -> IN_REVIEW ->
  APPROVED or REJECTED, and a claimed matter can be returned to QUEUED.
- Claiming uses `SELECT ... FOR UPDATE SKIP LOCKED`, so two reviewers racing
  for one matter can never both get it. The loser takes the next matter or
  finds the queue empty.
- Every transition writes an audit row in the same transaction as the state
  change. The audit log is append-only.
- Roles enforced on every transition with Spring Security: INTAKE submits,
  REVIEWER claims and reviews, APPROVER approves or rejects. Only the
  claiming reviewer can begin review or return a matter.
- Errors are RFC 9457 problem+json with a stable `code`, same format as the
  other backends in this program.

## Run it

Needs Java 21 and Postgres.

```sh
export CLAUSEQUEUE_DB_PASSWORD=<password for the clausequeue db user>
mvn spring-boot:run
```

Database settings come from `CLAUSEQUEUE_DB_URL` and
`CLAUSEQUEUE_DB_USERNAME` (defaults in `application.yml`). Flyway creates the
schema on first start.

Dev users (passwords from the environment, defaults shown in
`SecurityConfig`): `intake` (INTAKE), `reviewer` (REVIEWER), `approver`
(APPROVER). They are in-memory so the slice runs standalone; production
replaces them with the firm's identity provider, and the roles and method
checks stay the same.

## Tests

```sh
export CLAUSEQUEUE_DB_PASSWORD=<password for the clausequeue db user>
mvn test
```

9 tests against a real Postgres test database (`clausequeue_test`): the full
submit-claim-review-approve flow with its audit trail, invalid transitions
refused, role denials, only-the-claimer checks, return-to-queue clearing the
claim, and the audit's named concurrency test: two workers racing to claim a
queue holding exactly one matter, exactly one claim, exactly one CLAIM audit
row.

Deviation from the audit: the audit names Testcontainers for tests. This
build environment has no Docker, so the tests run against a local Postgres
16 instead, the same substitution as the other slices in this program.
Postgres is the production target either way.
