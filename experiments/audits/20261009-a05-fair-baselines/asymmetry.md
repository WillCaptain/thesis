# A05 baseline asymmetry (public)

Fair comparison requires publishing what each baseline **cannot** express.

| Mechanism | Strengths | Documented gaps vs Entitir obligations |
|---|---|---|
| RLS / DB grants | Row scope, table SELECT/UPDATE | Field/sink/operator units need views/column grants; Outline operators invisible |
| SQL AST checker | Can approximate field/join/export on SQL text | No Outline span localization; dialect heuristics; requires lowering first |
| Combined | Deny-if-either | Higher false-reject risk; still not a substitute for independent oracle |
| Entitir AuthorizationPlan | ontology/field/edge/operator/sink on Outline | Unbound `world.eval` bypass unless `ENTITIR_AUTH_REQUIRE_PRINCIPAL`; not closed ISSUE-001 |

## Extra configuration cost (must report in A06)

- RLS: roles, FORCE RLS, security-barrier views for column/edge approximations
- SQL AST: maintenance of checker rules per dialect
- Combined: both stacks + dual deny reasoning in logs

## Forbidden

- Stripping permissions from RLS to make Entitir look better
- Rewriting user tasks to easier SQL for baselines only
- Copying `expected_entitir` into `independent_oracle` without human review
