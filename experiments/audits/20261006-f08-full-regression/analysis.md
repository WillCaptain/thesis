# F08 — full default-offline regression

**Workspace:** `/tmp/thesis-f08-workspace-20261006` (fresh prepare from current sources + ExperiencePlan infer-lock fix)  
**Profile:** `default-offline` (no Spider/BIRD/PG/LLM env inheritance)  
**Manifest:** `regression-manifest.json` — **gate_verdict = PASS**

## Module outcomes

| Module | Exit | Counts |
|---|---:|---|
| upstream build-only (gcp…shared) | 0 | n/a |
| `entitir/ontology` | 0 | 1289 passed |
| `entitir/aip` | 1 | 305 passed / 13 Spider corpus errors / 28 Bird-Spider skips |
| entitir application/persistence/client | 0 | build-only |
| `entitir/world-entitir` | 0 (rerun) | 683 passed / 28 PG/LLM skips / 0 fail |

Initial world-entitir pass had 1 error: concurrent plan approve raced `analyzeTemplate` on a shared `OntologyWorld`. Fixed by serializing plan validation on `interpreterLock()`; clean-env rerun log `entitir-world-entitir-rerun.log`.

## Disposition

Every non-pass is classified in `regression-manifest.json` (`external_*`). **unresolved_count = 0**. Anchors (soundness/parity/permissions/hosting/DecisionExecutorValidation/inventory) passed.

External profiles (not counted as default pass): F07 `postgres-local` 27/27; published-corpus / live-llm not-run.

## Live worlds

Untouched.
