# F07 — disposable PostgreSQL local profile

**Task:** 验证专用 PostgreSQL 与持久化  
**Live Brick / Ones worlds:** untouched. Only disposable DBs created and dropped on local Homebrew PostgreSQL 16.

## Environment identity

See `server-identity.txt`:

- Server: `::1:5432`, user `imac`, PostgreSQL 16.13 (Homebrew)
- Run marker table `f07_run_marker` inserted into every created DB before tests; verified before Maven
- Databases listed in `created-databases.txt` / JDBC URLs in `env.txt`

## Result

`mvn_exit=0` — **27/27 passed**, 0 failure/error/skip among opt-in suites:

- `ExperiencePostgresTest` (9)
- `EventGoalPostgresTest` (5)
- `PostgresSuspensionStoreTest` (6)
- `RuntimeExecutionJournalPostgresTest` (2)
- `OntologyEventResolutionStorePostgresTest` (1)
- `WorldDomainPostgresTest` (1)
- `DomainOwnershipPostgresTest` (1)
- `InvocationIdentityPostgresConfigTest` (2)

Summary: `surefire-summary.json`. Full Maven log: `mvn.log`.

## Cleanup

All six databases dropped after the run (`cleanup.txt` remaining empty). No business databases were targeted.

## Scope vs full ephemeral cluster

F07 verification-plan text also asks for a random-port throwaway cluster and data directory. This gate used the existing local server on `localhost:5432` with **one-time named databases**, marker identity checks, and strict drop-only-created cleanup — matching the current `@EnabledIfEnvironmentVariable` URL regexes (which hardcode host/port). A future hardening can wrap the same suites in an ephemeral `pg_ctl` cluster without changing the product tests.

## Link to F06

This run is the `postgres-local` profile from `experiments/audits/20261006-f06-external-profiles/external-profiles.json`.
