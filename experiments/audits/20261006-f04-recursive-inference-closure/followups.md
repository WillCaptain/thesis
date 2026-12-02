# Follow-ups after F04 (not blocking F04 close)

Still open from F03 triage / Host contract pass on 2026-10-06:

| Item | Status after this session |
|---|---|
| world inventory / signed-editor reflection / Anna enum-edge / CSS tokens / publish-outline `WorldEditorInfer` | **fixed in entitir** (local tests green) |
| `DecisionExecutorValidationTest` (2) — wrong Badge→Employee payload & missing `activate(reason)` | **still open** — `validateDecisionExecutor` returns null; inferred `Decision<Employee>` without mismatch. Belongs under F06 assertion/oracle triage, not F04 recursion. |
| Spider/Bird corpus errors & skips | F06 external profile |
| PG / LLM skips | F07 |
| Live Brick world | untouched |
