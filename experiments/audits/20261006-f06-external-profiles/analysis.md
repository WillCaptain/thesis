# F06 — assertion triage + external environment profiles

**Task:** 处理 SQL/事件/诊断断言并分离外部环境  
**Live worlds:** untouched.

## 1. Assertion / diagnostic disposition

| Cluster (Sep 14 P1/F06) | Freeze status | Disposition |
|---|---|---|
| `StructMapSQLTest` (15) | 34/34 green on F03 | Closed with F04 evidence — alias quoting now matches oracle |
| `RetirementLaptopTraceTest` (5) | 6/6 green | Closed with F05 hosting/E2E evidence |
| `OntologySessionConfidenceTest` (1) | green in ontology suite | Closed |
| `OutlineHttpActionTest` (1) | green | Closed (loopback allowed in current env) |
| `DecisionExecutorValidationTest` (2 novel on F03) | **fixed** | Root cause: `decisionLiteralRecovered` suppressed body `type mismatch` / `Unit mismatch`. Narrowed recovery to projection-only diagnostics in `WorldSession.validateDecisionExecutorImpl`. Entitir commit records the fix; suite 31/31 green. |

Independent semantic oracle for StructMap was already satisfied by the green freeze suite (SQL text + interpreter parity tests in-module). No historical papers rewritten.

## 2. External profiles (V3 grouping)

See `external-profiles.json`. Summary:

| Profile | Purpose | Default freeze baseline |
|---|---|---|
| `default-offline` | Disposable m2, no Spider/BIRD/PG/LLM | F02/F03 runner (`SPIDER_DIR=absent-spider`) |
| `published-corpus` | Mount local Spider/BIRD under `SPIDER_DIR` / `BIRD_DIR` | **Not run as pass** unless explicitly opted in |
| `postgres-local` | Disposable DBs matching `entitir_*_verify_[0-9]+` URL regexes | F07 |
| `live-llm` | `LLM_API_KEY` required | Never counted as default pass |
| `online-component` | Real Host/Ones | Out of S0 freeze; separate deployment evidence |

On this host, Spider/BIRD trees exist at the historical default paths, but the F03 freeze run intentionally pointed `SPIDER_DIR` at `absent-spider`, so the 13 Spider errors are **environment-not-mounted**, not accuracy scores. Bird suites remain skipped without opt-in.

## 3. Deliverables

- `external-profiles.json` — machine-readable profile contract
- Entitir fix for decision-executor validation recovery scope
- This analysis (assertion map + profile separation)

## Next

F07 runs `postgres-local` with disposable databases and cleans them up.
