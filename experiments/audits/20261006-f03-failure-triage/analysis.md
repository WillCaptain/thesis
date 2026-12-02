# F03 failure triage — 2026-10-06

**Task:** Re-run historical failure-cluster modules on the frozen F01/F02 build; attribute every non-pass; prove cleared old failures.  
**Workspace:** `/tmp/thesis-f01-workspace-20261006` (no live Ones / Brick world access)  
**Runner:** `experiments/scripts/run_readiness_baseline.py` (updated to install `aipp-invocation-java` + `application` / persistence / client before `world-entitir` tests)  
**Artifacts:** `baseline.json`, per-module logs + surefire copies, `failure-triage.json`, `*-nonpass.tsv`

## Headline counts

| Module | 20260914 (report) | 20261006 frozen re-run |
|---|---|---|
| `entitir/ontology` | exit 1 — 1106 pass / 38 fail / 25 error | **exit 0 — 1289 pass / 0 non-pass** |
| `entitir/aip` | exit 1 — 277 pass / 13 error / 28 skip | exit 1 — 303 pass / **2 fail** / 13 error / 28 skip |
| `entitir/world-entitir` | attempt-03 exit 0 — 457 pass / 17 skip | exit 1 — 676 pass / **3 fail / 4 error** / 28 skip |

Upstream gcp/msll/outline/shared (+ application siblings) were build-only, all exit 0.

## Cleared old failures (proof)

**Ontology:** all **63** non-pass keys from `baseline-attempt-01` are absent from this run; suite is fully green at larger total (1169 → 1289). List of cleared keys: `failure-triage.json` → `cleared_old_failures["entitir/ontology"]`. This is new-run proof that the Sep 14 ontology failure cluster does not reproduce on the 20261006 freeze.

## Remaining non-passes (root-cause map)

Machine-readable cases: `failure-triage.json` → `cases` (78 entries). Summary by `root_cause_id`:

### `entitir/aip`

| root_cause_id | n | Owner | Meaning |
|---|---:|---|---|
| `external_corpus_absent` | 13 | environment | `SPIDER_DIR` pointed at disposable `absent-spider`; same class as Sep 14 — **not** engine defects |
| `external_opt_in_skip` | 28 | environment | Bird/Spider eval skips without corpus/API |
| `assertion_drift_or_regression` | 2 | `entitir/aip` | **Novel** vs Sep 14: `DecisionExecutorValidationTest` — AssertJ expected non-null validation outcome |

Minimal repro (aip failures): offline workspace + `mvn -o … test -Dtest=DecisionExecutorValidationTest` in `entitir/aip`.

### `entitir/world-entitir`

| root_cause_id | n | Owner | Meaning |
|---|---:|---|---|
| `external_postgres_or_llm_skip` | 28 | environment / F07 | Missing `ENTITIR_*_TEST_URL` / `AIPP_REPLAY_TEST_URL` / `LLM_API_KEY` — expected in isolated baseline |
| `contract_count_drift` | 1 | world-entitir | `AippCapabilityInventoryContractTest`: expected 109 tools, got 138 |
| `test_impl_field_drift` | 2 | world-entitir | Reflection looking for `signedEditorApiEnabled` on `ToolsController` |
| `typecheck_regression` | 1 | entitir | `ExperiencePlanMutationTest` — `plan_write` step failed type-check |
| `fixture_empty_world` | 1 | world-entitir | `TriggerEditorValidateTest` — “world has no definitions” |
| `frontend_contract` | 2 | world-entitir | Anna ontology consumer + widget local CSS token rules |

Compared with Sep 14 attempt-03 (green + 17 PG/LLM skips): suite grew (474 → 711); the **17** old skip keys persist in spirit as a larger PG/LLM skip set; the **fail/error** rows are new or renamed relative to that green attempt and need F04+ disposition (fix vs update contract).

## Explicit non-actions this gate

- No product fixes (F04+).
- No Spider/BIRD mount, no disposable PG cluster (F07), no live world promote/ingest.
- `papers/` untouched.

## Next

F04 / contract updates only for attributed engine or Host regressions (`DecisionExecutorValidationTest`, experience plan type-check, signed-editor field, inventory/CSS contracts). Keep external corpus/PG skips classified as environment until F07.
