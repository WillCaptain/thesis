# PhD session handoff — 2026-11-10

Paste the prompt in section 0 into a new session. The rest is the audit that prompt must obey.

## 0. Prompt

```
You are continuing an SJTU PhD thesis. Do not start a new topic.

Title: 基于 Outline 语言的本体世界统一建模、查询与受控执行方法研究
Thesis repo: /Users/imac/Documents/code/github/thesis
Entitir repo: /Users/imac/Documents/code/github/entitir
Audit date: 2026-11-10. Workboard updated_on is 2026-10-09 (55 tasks). Thesis HEAD when this handoff was written: 393487f. Entitir main was ahead of origin by harness commit 0ab33c3 plus later unrelated commits; do not assume a clean tree.

Read first, in order:
1. thesis/internal/management/PHD-SESSION-HANDOFF-20261110.md (this file)
2. thesis/internal/management/THESIS-WORKBOARD.md
3. thesis/internal/management/CLAIMS-EVIDENCE-LEDGER.md
4. thesis/experiments/FRAMEWORK_ISSUES.md
5. thesis/chapters/09-experiments.md (the tail is stale; trust the workboard)
6. thesis/internal/management/THESIS-COMPLETION-PLAN.md sections 5 and 9

Goal: finish the dissertation evidence so C0–C5 text matches evidence, then compile. One battery case is an application chapter, not the degree.

Hard rules:
- Do not edit, move, or delete thesis/papers/ or any paper/ materials.
- Do not invent independent labels, oracles, participants, fleet metrics, or formal RQ numbers.
- Do not push, deploy, or write live Brick/Ones world metadata. Local JUnit and thesis files only unless the user explicitly asks.
- Unknown-event tasks U01–U04 stay last. Do not start them before G05, H04, and P04 are done.
- GCP (https://arxiv.org/html/2607.19693) and VirtualSet (https://arxiv.org/html/2607.18821) are published foundations. Do not re-claim them as the new PhD contribution.
- Test pass ≠ claim proved. Q03 24/24, R03 injection, and A02/A03/A04 packs are pilots. Chapter 9 still says “next is A03 or R02”; that sentence is wrong.
- Battery evidence lives on entitir branch origin/battery-poc at a0820e21, directory battery-failure-poc/. It is not on the thesis main narrative. Rounds 1–4 localize planted factors. Round 5 and 5-revised find all large rises and miss pack 4. Status is THEORY_PENDING_REVIEW. Do not write that Entitir beat customer machine learning on millions of real cars.
- R02 label sheet and A05 oracle sheet stay blank until the author fills them. Scripts: thesis/experiments/scripts/validate_r02_labels.py, freeze_r02_denominator.py, validate_a05_pack.py.
- Dirty entitir files that are not the harness (OntologyChangeRuntime, OntologyWorld, ServerWorldService, ToolsController, diagnose service, skills) belong to other work. Do not revert or commit them unless the user asks.
- Do not commit or push unless the user asks.

Author must do, in this order:
1. Fill thesis/experiments/audits/20261007-r02-compat-labels/label-sheet.csv (132 rows; vocab compatible|breaking|unsupported|needs_discussion). Then run the validate and freeze scripts.
2. Fill thesis/experiments/audits/20261009-a05-fair-baselines/oracle-sheet.csv (10 rows). Read asymmetry.md first.
3. Tell the agent when either sheet is frozen.
4. Later, not blocking 1–2: SJTU template for T04, real publication/contribution/acknowledgement text for W03, and whether a second person exists for H02.

Agent order after this prompt:
- If R02 labels are frozen: score R04 from system outcomes against those labels. Keep counterexamples. Do not close ISSUE-005 unless the R04 acceptance criteria are actually met.
- If A05 oracles are filled: finish the A06 paired comparison. Keep query, action, and recovery as separate denominators. Do not close ISSUE-001/003 on a pilot.
- If neither sheet is filled: do not idle-rewrite the dissertation. Sync only the stale “next step” sentences in chapter 9 to the workboard, without inserting fake RQ numbers. Leave battery as a clearly bounded case note only if the user asks to add it.
- After A06 and R04 are real pilot reports, draft the G01 freeze manifest from pinned commits. Do not run G02–G04 formal until that freeze exists.
- Formal order is G02, then G03, then G04, then G05. Performance P01–P04 waits on G01/G05. RQ1 human study H02–H04 stays blocked on a real reviewer. U-stage last. Writing close is W01 tables from accepted runs, W02 chapters 1/9/10, W03 author text, W04 template compile, W05 advisor review.

Done already (do not redo): BASE01–02, F01–F09, T01–T03, T05, D01–D04, Q01–Q03, A01–A04, R01, R03, H01. Prep exists but tasks are not done: R02 pack 759eabb, A05/A06/R04/G01/P01 prep 9ce2787, entitir harness 0ab33c3.

Graduation bar (THESIS-COMPLETION-PLAN.md §9): every kept claim has a pass or an evidenced negative; no TODO numbers; chapters 1, 9, 10 and the abstracts match; version is rebuildable; unknown-event chapter is last; PDF checked; author materials real.

First reply: state workboard counts, whether the two human sheets are still blank, and the single next action. Then wait if that action is a human label sheet.
```

## 1. Audit verdict

The manuscript is a complete ten-chapter draft with an evidence ledger that correctly refuses to treat pilots as formal results. It is not a finished dissertation. 29 of 55 workboard tasks are done. 18 are still todo, 4 are in progress only as prep, and 4 unknown-event tasks are deferred on purpose. Chapter 9’s result table is still “待测” for RQ1–RQ5. That is the right honesty, and it is also why the thesis cannot be submitted.

Claims versus evidence:

| Claim | Ledger status | What exists | What graduation still needs |
|---|---|---|---|
| C0 unified world | partial | Chapters 3–5, Outline/GCP/VirtualSet foundations | The integrated experiment, not another mechanism chapter |
| C1 less semantic drift | proposed | H01 task pack only | H02 reviewer and H03 executions, or drop the numeric claim |
| C2 query constraints | partial | Q03 Brick pilot 24/24 | G02 formal on a frozen build |
| C3 authorization and controlled action | partial | A01–A04; ISSUE-001 and ISSUE-003 open | A05 human oracle, A06 pilot, then G03 |
| C4 release and compatibility | partial | R01, R03; ISSUE-005 open | R02 human labels, R04 pilot, then G04 |
| C5 unknown-event loop | implemented, not evaluated | Code and tests exist | U01–U04 after the other audits |

The battery proof of concept is not in this ledger. It is good enough as one simulated application study. It is not enough as the PhD. It does not show a real fleet, a failed customer model, or a confirmed physical cause. Round 5 remains a miss on the full interaction.

Chapter 9’s closing “next step is A03 or R02” is stale. A03 and A04 are done. R02, A05, A06, and R04 are open. Chapters 6–8 banners match the ledger better than chapter 9’s tail does. Chapter 10 already says RQ1 numbers must wait. Keep that restraint.

## 2. Path to a submittable thesis

1. Author fills R02 labels and A05 oracles. Nothing downstream is real until then.
2. Agent closes the R04 and A06 pilots against those sheets, including the negative rows.
3. Freeze one Entitir commit (G01). Run RQ2, then RQ3, then RQ4 formal. Audit them (G05).
4. Measure cost only after that freeze (P01–P04). Run the RQ1 study only if a second person exists; otherwise narrow C1 to “protocol ready, study not run.”
5. Run the unknown-event study last (U01–U04), or narrow C5 to “mechanism implemented, end-to-end benchmark not run.”
6. Add the battery rounds as a bounded case: generator, seeds, per-round hits, pack-4 miss, citation checks, no fleet claim.
7. Regenerate tables from accepted runs, rewrite chapters 1, 9, and 10 and both abstracts to those runs, compile on the SJTU template, and stop for advisor review.

Skipping steps 1–3 and submitting the current PDF would submit a design plus pilots. That does not meet the bar this thesis set for itself.
