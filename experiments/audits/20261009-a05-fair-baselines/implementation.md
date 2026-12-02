# A05 implementation record (prep)

**Captured:** 2026-10-09  
**Status:** pack ready; **human independent oracle pending**  
**Live worlds:** not written.

## Delivered

| Artifact | Role |
|---|---|
| `shared-policy-intent.json` | Same policy intents/roles/data as A01 Brick fragment |
| `task-catalog.json` / `oracle-sheet.csv` | Paired tasks; blank independent + baseline columns |
| `baseline-rls/postgres-policies.sql` | Postgres RLS + view approximations |
| `baseline-sql-ast/checker.py` | Offline SQL AST deny/allow stub |
| `baseline-combined/run_combined.py` | Deny-if-either |
| `asymmetry.md` | Public support asymmetry / config cost |

## Not delivered (blocks A05 completion)

- Independent oracle labels on `oracle-sheet.csv`
- Live Postgres execution of RLS policies against lowered SQL
- Adjudication of baseline vs Entitir disagreements

## Non-claims

- Does not close ISSUE-001 or finish A06.
- Checker heuristics are baseline engineering, not thesis gold labels.
