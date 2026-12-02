# Human next steps (priority order)

Agent prep for A05/A06/R04/G01/P01 and R02 tooling is ready. Board tasks below still need **you**. Do not ask the agent to invent independent labels.

## P0 — Unblocks the main experiment chain

### 1. Finish R02 independent labels (highest priority)

1. Open `experiments/audits/20261007-r02-compat-labels/labeling-protocol.md`
2. Fill `label-sheet.csv` columns: `independent_label`, `independent_rater_id`, `confidence`
3. Vocab only: `compatible` | `breaking` | `unsupported` | `needs_discussion`
4. Optional: second rater on ≥20% stratified REAL/SYN sample; mark `dispute=true` and adjudicate
5. Run: `python3 experiments/scripts/validate_r02_labels.py` (expect exit 0)
6. Run: `python3 experiments/scripts/freeze_r02_denominator.py`
7. Tell the agent R02 labels are frozen → agent can complete R04 scoring

**Do not** copy SYN `author_hypothesis` or trust compile/promote as the label.

### 2. Finish A05 independent oracles

1. Read `experiments/audits/20261009-a05-fair-baselines/asymmetry.md`
2. Fill `oracle-sheet.csv`: `independent_oracle` + baseline expected columns (`allow`/`deny`)
3. Note genuine asymmetries in `asymmetry_note` (RLS cannot express sinks, etc.)
4. Run: `python3 experiments/scripts/validate_a05_pack.py` (exit 0 when filled)
5. Tell the agent → agent completes A06 baseline comparison + closes A06 pilot pack

## P1 — Parallel while waiting on formal chain

### 3. H02 participant / independent review design

- `H02` on the workboard: arrange independent rater/reviewer for RQ1 drift tasks (H01 pack already exists)
- If no second person: document author-only limitation (do not invent participants)

### 4. T04 SJTU template

- Provide college/degree LaTeX (or Word) template requirements
- Agent can trial-compile once you point at the template files

### 5. W03 author materials

- Publications list, contribution statement, acknowledgements, declarations (real only)

## P2 — After P0 pilots complete (agent-driven; you review)

6. Confirm A06 + R04 pilot reports (agent runs after your P0)
7. Approve G01 freeze checklist (shared commits, N, oracles) before formal G02–G04
8. H03: execute RQ1 drift tasks when G05 + H02 ready
9. W05: final independent reproduction + advisor review

## Explicitly deferred (do not start)

- U01–U04 unknown-event track (after G05/H04/P04)
- Formal RQ2/RQ3/RQ4/RQ5 runs before G01 freeze
- Pushing remotes unless you ask
- Live Brick world metadata / promote / entitir-server data-dir redeploy
