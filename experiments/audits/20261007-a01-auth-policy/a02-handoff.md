# A02 handoff from A01

Implement or prove refuse for every `entry_id` with `consumes_plan_before_io=false`.

Minimum engineering target (not claimed done):

1. Single `AuthorizationPlan` extractor from inferred AST (fields, edges, operators, sink class, ontologies).
2. `queryIds`, Host `world_runtime`, and AIP `ontology_eval` call the same consumer **before** repository reads.
3. `world.eval` / `evalFilter` either gain the consumer when a Principal is in scope, or stay internal-only with tests that Host/AIP never call them for untrusted principals.
4. Optional checkers fail closed in the attack suite (or be removed from the trusted path).
5. SQL vs Stream: one plan, two executors; P1–P10 as regressions.

Do not mark ISSUE-001 closed from A01 alone.
