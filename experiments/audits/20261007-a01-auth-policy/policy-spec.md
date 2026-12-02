# A01 — authorization policy and entry obligations

**Captured:** 2026-10-06T23:40:31Z  
**Observation tree:** entitir `41c8f47` after Q02/Q03.  
**ISSUE-001 remains OPEN** until A02 consumes this matrix at every I/O/mutation. This file is the contract, not evidence of enforcement.

## 1. Obligation units (measured separately)

| Unit | Meaning | Not a substitute |
|---|---|---|
| `ontology` | entity type / collection root (e.g. Point, Equipment) | module wildcards do not imply field rights |
| `field` | scalar attribute read or write named in the expression | entity READ |
| `edge` | navigation / join that reveals or reaches another type | source ontology READ alone |
| `operator` | VirtualSet / Stream op that changes observation class (filter, map, group_by, to_list, …) | type-check success |
| `sink` | result export shape (ids, scalars, full rows, projected bags, audit/log text) | intermediate SQL |
| `scope` | row / entity / module / world / release / session bound of the grant | principal label alone |
| `effect` | `Read` / `Mutate` / `Unknown` (non-executing analysis) | permission grant |

An **authorization plan** is the set of obligations extracted from one request before any repository I/O or side-effecting action. Paths that lower differently (SQL vs Stream) must consume **the same plan**.

## 2. Permission surface today (observation, not target)

Implemented enum: `READ | WRITE | DECIDE | ADMIN` on world / `module:…` / ontology scopes via `PermissionRegistry`. Agents cannot hold `WRITE`.

Implemented checks (entity/module/world only):

| API | Required today |
|---|---|
| `OntologyWorld.queryIds(expr, by, ontology)` | `READ` on named ontology |
| `OntologyWorld.executeAction(by, ontology, id, action, arg)` | `WRITE` + optional `actionExecutionChecker` |
| `runDecision` / `confirm` / `reject` | `DECIDE` + optional `decisionExecutionChecker` |
| recovery approve / Host recovery ADMIN | `ADMIN` on `*` (Host controller) |

**Not implemented as obligations:** `grantField` / `grantEdge` / `grantOperator` / sink-class grants / row predicates in the registry.

## 3. Effect vs authorization

`ExpressionEffectAnalyzer` classifies expressions as `Read | Mutate | Unknown`. It is used for read-only gates (e.g. `RuntimeEvaluate.assertReadOnly`) and confirm routing. **Effect ≠ authorization:** a proven `Read` does not prove field/edge/operator grants. `Unknown` must not be treated as `Read`.

Optional checkers (`actionExecutionChecker`, `decisionExecutionChecker`) default to allow when null. That is a documented bypass for A02 attack cases, not a pass.

## 4. Sinks (export classes)

| Sink id | Deliverable | Obligation note |
|---|---|---|
| `ids` | entity id list | weaker than full row |
| `scalar` | count/agg/bool | may still require field/edge rights used in predicates |
| `projected` | map/to_list of selected fields | each projected field + traversed edges |
| `entity_row` | full MemoEntity / to_list without projection | all readable fields of the type (conservative) |
| `error_diag` | exception / tool error text | must not echo unauthorized field values |
| `audit` | recovery / decision audit records | ADMIN or dedicated audit grant; no secret params |

## 5. Combination rules

1. Extract plan before first `findAll` / `count` / `selectProjectedScalars` / action body / decision executor body.
2. SQL pushdown and forced-Stream evaluate the **same** plan; path choice cannot drop obligations.
3. Nested navigation adds destination `ontology` + `edge` obligations; destination deny ⇒ reject before load.
4. Aggregate-only sinks still require obligations for fields/edges mentioned in filters and keys.
5. `take`/`LIMIT` is an output bound, not an authorization grant.
6. Deny messages name the **obligation unit** (ontology/field/edge/operator/sink/scope), never dump unauthorized cell values.
7. Concurrent grant revoke: check at plan consume time; cached “allowed” from an earlier request is not evidence (ties to ISSUE-003/005).

## 6. Pairing scenarios A02 must cover (same policy, different entry)

| Pair id | Policy intent | Must agree |
|---|---|---|
| P1 | READ ontology, deny field F | filter/project on F reject on queryIds **and** Host runtime **and** ontology_eval |
| P2 | allow filter, deny `to_list` / projected sink | count may pass; export sink rejects |
| P3 | allow aggregate, deny export bag | count/sum pass; map.to_list reject |
| P4 | source READ, destination edge deny | forward/reverse nav reject before destination I/O |
| P5 | scope shrink (entity vs world) | module/entity isolate as in BrickAuth pilot |
| P6 | dynamic expression / incomplete infer | Unknown effect ⇒ refuse or confirm; never silent allow as Read |
| P7 | global action / indirect decision action | WRITE/DECIDE + action ref; null checker must fail closed in attack set |
| P8 | empty/missing principal | deny |
| P9 | retry after revoke | second call denies |
| P10 | error text | no unauthorized literals |

## 7. Out of A01 / A02 claim

- Statistical inference privacy, differential privacy.
- Database RLS correctness (A05 baseline).
- Cross-Host cryptographic binding (A04).
- Full recovery principal rebind (ISSUE-003 / A03).
- Live Ones world mutation for auth experiments (use disposable worlds / JUnit).

## 8. Closing ISSUE-001 (owned by A02+)

Every entry in `entry-obligation-matrix.json` must reach `consumes_plan_before_io=true` with shared SQL/Stream plan, frozen attack/legal pairs, and deny localization. A01 alone does **not** close the issue.
