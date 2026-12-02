# A02 analysis

**Captured:** 2026-10-06T23:47:07Z  
**Entitir:** `2c977aaf41a3377389e38a738508cbd97723d4dd`  
**ISSUE-001 remains OPEN.**

Shared `AuthorizationPlan` extract + consume is live on `queryIds` / `evalAuthorized` (+ Stream twin) and on AIP/Host when `EntitirAuthContext` binds a principal. Fine-grain field/edge/operator/sink denials localize units. Unscoped `world.eval` and unbound tool calls remain bypasses unless `ENTITIR_AUTH_REQUIRE_PRINCIPAL=true`. Optional action/decision checkers still default-allow unless `withFailClosedExecutionHooks()`.

Not formal RQ3. See `implementation.md` and updated entry matrix.
