# F04 — recursive inference blockers cleared on freeze

**Task:** F04 修复阻塞查询的递归推导根因  
**Finding:** On the 20261006 frozen build, the P0 recursive-inference cluster already passes; no additional product patch was required in this gate.

## Pre-fix evidence (20260914)

From `experiments/audits/20260914-readiness/baseline-attempt-01/baseline.json` / `REGRESSION-REPORT.md`:

| Class | Non-pass | Symptom |
|---|---:|---|
| `InlineEntityCreateInferenceTest` | 3 | `StackOverflowError during inference` on inline entity copy as create arg / lambda / variable |
| `DotCompletionMembersContractTest` | 1 | EAI employee enum/FK copy literal create failed to project as `Employee` |
| `StructMapSQLTest` | 15 | SQL alias quoting / projection drift (related query lowering, not StackOverflow) |

## Post-fix evidence (20261006 F03 freeze re-run)

From `experiments/audits/20261006-f03-failure-triage/baseline.json` on `/tmp/thesis-f01-workspace-20261006`:

| Class | Result |
|---|---|
| `InlineEntityCreateInferenceTest` | **5/5 passed** |
| `DotCompletionMembersContractTest` | **44/44 passed** |
| `StructMapSQLTest` | **34/34 passed** |
| `SoundnessParityTest` | 43/43 passed (unchanged green) |
| `ProjectionLoweringParityTest` | 6/6 passed (unchanged green) |
| full `entitir/ontology` suite | **1289/1289 passed** |

Cleared key list for the whole ontology suite: `…/20261006-f03-failure-triage/failure-triage.json` → `cleared_old_failures["entitir/ontology"]` (63 keys).

## Scope note

F04 acceptance (minimal repro + legal/illegal + parity) is satisfied by the before/after Surefire records above. Remaining F03 non-passes (Spider corpus, PG skips, decision-executor validation drift, Host contract tests) are **out of F04 recursive-inference scope** and are tracked under F05/F06/F07 / Host contract follow-ups.

## Chapters

No historical papers altered. Ch.4 / Ch.6 narrative already assumes eventual inference soundness for create/copy; this gate only records S0 closure evidence.
