# A02 implementation record

**Captured:** 2026-10-06T23:47:07Z  
**Entitir:** `2c977aaf41a3377389e38a738508cbd97723d4dd`  
**Live worlds:** not written.

## Added

| Type | Path |
|---|---|
| Plan | `AuthorizationPlan`, `AuthorizationPlanExtractor` |
| Consumer | `AuthorizationMonitor.requireRead` / `requireReadExpression` |
| Fine-grain denials | `FineGrainPolicy` on `OntologyWorld.fineGrainPolicy()` |
| Deny exception | `AuthorizationDeniedException` (`unit` + `obligation`) |
| Request principal | `EntitirAuthContext` ThreadLocal |
| Entries | `queryIds`, `evalAuthorized`, `evalAuthorizedStream` |
| AIP | `EvalExpressionTool` authorize when principal bound |
| Host app | `RuntimeEvaluate.assertAuthorized` when principal bound |
| Hooks | `withFailClosedExecutionHooks()` — unset checkers deny |

## Tests

`AuthMonitorContractTest` — 9 run, 0 fail:

- plan extracts ontology/field/edge/operator/sink
- legal queryIds + evalAuthorized
- entity isolate (P5)
- field deny on queryIds / evalAuthorized / Stream (P1)
- edge deny SQL=Stream (P4)
- sink/operator deny on to_list; count still allowed (P2/P3)
- unscoped eval bypass documented; AuthContext gates monitor
- fail-closed action hook vs default-allow

Also: `BrickAuthEntityLevelPilotTest` still passes; `EvalExpressionToolSimulateTest` after ontology install.

## Remaining gaps (ISSUE-001)

1. Unscoped `world.eval` / `evalFilter` without principal.
2. AIP/Host without bound `EntitirAuthContext` (compat default).
3. No production `grantField`/`grantEdge` API — only deny overlay for obligations.
4. Resume / recovered approval / cross-Host binding → A03/A04.
5. RLS/SQL AST baseline → A05.
6. Formal attack suite scale → A06.
