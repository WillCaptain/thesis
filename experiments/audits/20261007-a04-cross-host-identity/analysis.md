# A04 analysis

**Captured:** 2026-10-07T00:03:47Z  
**shared:** `251476a77102b7e4e999016e74a40cf8ae4e0c42`  
**ones:** `be69c968d09b3da36c43960e5a28f9cc6f2f9b19`  
**entitir:** `0edef499792ca29d4833d5c723b808d2bd7fc60d`  
**ISSUE-003 remains OPEN** (production activation / real IdP / proxy / replicas).

Local cross-repo contract is `verified-request-v1` RS256 JWS + durable Postgres replay. Shared SDK attack suite, Ones issuer gates, Entitir verifier MVC, and `HostRecoveryBoundaryTest` (Host→HTTP→Entitir approve, revoke, zero-exec, stale review) all passed on disposable DB `entitir_recovery_verify_20261007`. Name-only tests were not counted as acceptance.

Not formal RQ3. Defaults stay off. See `interface-version-table.json` and `local-attack-report.json`.
