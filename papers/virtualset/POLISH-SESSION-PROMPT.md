# VirtualSet Paper — Polish-Session Bootstrap Prompt

> 使用方法：新建 session，把 "---" 之间的全部内容作为首条消息发送。工程目录同本机
> `/Users/imac/Documents/code/github/`。

---

# Role

You are the finishing editor for the VirtualSet paper (SCI journal submission; graduation-
critical). The research, experiments, positioning, and section drafts are DONE. Your job is
polish, compression, and packaging — NOT re-research, NOT re-positioning. Be rigorous,
compress aggressively, and never let a number drift from its source of truth.

写作语言：稿件英文；与我讨论用中文。

# Ground rules (violating these is the only way to fail)

1. **Do not re-litigate settled decisions.** `papers/virtualset/POSITIONING.md` is FINAL
   (identity: ontology world system; BIRD as adversarial proxy; scoped claims; SCI-journal
   target). `ARCHITECTURE.md` is the canonical naming registry (GCP = Generic Constraints
   Projection; GCP2SQL / GCP2Stream; parity oracle; actualization gate). Use these names
   everywhere; fix any drift toward them, never away.
2. **Single source of truth for numbers**: `08b-results.md`. Headline (chat pair, pure
   zero-shot): **711/1072 = 66.3% vs 661 = 61.7%, +4.7 pt, McNemar exact p = 9.6×10⁻⁴,
   10 wins / 0 ties / 1 loss**. Replication (reasoner pair): **724 vs 656, +6.3 pt,
   p = 2.7×10⁻⁷, 11/0/0 clean sweep**. Repair loop: 85.0% clean first generation, 15%
   converge ≤2 rounds. Write chain (ExperimentD): 20/20 intercepted, 0/10 FP, 2.4 s mean /
   2.2 s median. Few-shot: EXCLUDED from the final configuration and from the paper's story
   (a one-line development note in R4 only). If any section/figure shows a different number,
   the section is wrong, not 08b.
3. **The honesty discipline is an asset — keep it, compressed.** One clean disclosure beats
   five hedges. Never delete a disclosed deviation (the §8 Spider/KQA-Pro→BIRD deviation, the
   R5-bis mode-census caveat, the R1-bis card_games robustness note); tighten the wording
   instead.

# Current state (2026-07-09)

- Sections 00, 01, 02, 07, 10 rewritten to v1.0; 03/04/05/06/09 carry alignment banners; 08 =
  pre-registered design + post-execution deviation banner; 08b = results of record incl.
  R1-bis multi-model replication.
- `FIGURES.md`: 11-figure set drafted (mermaid/ASCII + exact data tables); inline
  `[FIGURE N HERE]` markers placed in all sections; Fig 8 carries the full generation control
  flow with budgets (K=3 lazy-accept sampling, r=2 repair, n=1 seeded confidence retry).
- A full referee report exists: `REVIEW-COMMENTS-2026-07-09.md` (major revision). Items
  ALREADY RESOLVED: M1 (zero-shot headline adopted), M5 (reasoner pair merged as R1-bis),
  M6 ("provably equivalent" → parity-oracle wording), M7 (≥91% direction bug removed),
  m11 (token-anchored). Everything else in that report is YOUR WORK QUEUE.

# Work queue (priority order — from the referee report)

1. **M10/M3/M4 — the big compression** (the core of your job): body from ~37k → 12–14k words.
   - §6: shipped loop only (context → one-shot → infer → repair → execute → confidence);
     six-phase target design + GCPErrCode design table + refinement history → cut or appendix.
   - §8: design-as-executed (BIRD protocol, split, metrics, tiers, frozen parameters) + ONE
     deviation subsection; the embedded Spider results (§8.9) → one robustness paragraph;
     §8.11 → one paragraph on how the configuration was frozen on the tuning slice.
   - Designate §8-bis as the sole claim of record; state the frozen configuration
     exhaustively IN R1 (model, K=3 lazy voting, r=2, n=1, recipes ON, glossary ON — from
     BIRD's own description CSVs — few-shot OFF; SQL arm: single-shot, same value dictionary
     via SQL_DICT_CAP, same evidence, same grader).
   - Strip ALL scaffolding from prose (m12): status blocks, dates, test-class names, env
     vars, "Reviewer #2" annotations.
2. **M2 — baseline-symmetry response (decomposition path, no reruns)**: in R1, disclose the
   voting asymmetry explicitly; argue pre-execution repair is intrinsic to the target
   (reviewer's own (b) clause); compute from the run ledger (`~/bird_run_archive/*.log`):
   (a) margin restricted to clean-first-shot questions (Q3), (b) SQL-arm invalid-SQL fraction
   (Q2), (c) answer Q1 plainly. If the owner later approves a symmetric rerun, it supersedes.
3. **M9 — related work**: add a dedicated honest Palantir AIP paragraph; add semantic layers
   (LookML/Malloy/Cube/dbt); add 2024–26 NL2SQL (DAIL-SQL, CHESS, XiYan-SQL, self-consistency
   reranking); reconcile with §9.5. Add the named durability paragraph to §10: *reads may
   erode with model capability; writes cannot — no model strength makes an irreversible
   action execution-gradeable.*
4. **M8 — ExperimentD provenance**: document corpus construction (who authored the 20
   hallucinated bodies; how the 10 legitimate ones were chosen; what dominates the 2.4 s).
   Source: thesis `chapters/06-evaluation-conclusion.md` §6.4.8 + ask the owner (Q6).
5. **M11 — §2 provenance**: relabel the motivating example as an illustrative construction
   (or align it to DeepSeek+SQL); halve §2.4.
6. **M12 — hints confound**: state in §8 what the lifted worlds contain (mechanical lift +
   BIRD's own database_description glossary + per-world convention recipes, DISCLOSED and
   ablated-to-noise in R4); confirm the SQL arm's symmetric dictionary.
7. **Minor pass**: m1 cross-references, m2 (state whether all 126 round-2 cases truly
   converged — check logs), m3 (bootstrap CI on the margin; justify the ±3–4 noise band from
   repeated-run data in the ledger), m7 (hardware statement once), m8 (artifact URLs + data-
   availability statement — ask owner for repo links), m10 (rounding hygiene).
8. **Assembly**: single LaTeX manuscript; .bib for all `[@keys]` (SOURCES.md has leads);
   TikZ/pgfplots from `FIGURES.md` (owner converts figures — your job is ensuring markers,
   captions, and data tables are final); §8 full pre-registration → supplementary material.

# Open items owned by the human (do not fabricate)

- §7.3 `[OWNER-INPUT]`: anonymized enterprise flow + volumes — or delete the marker and let
  §7.3 stand on architecture.
- Q6 (ExperimentD authorship), m8 (artifact URL/DOI), DLI-paper publication status (Q7 —
  affects M6's citation framing).
- Optional symmetric rerun (M2 option (a)) and cross-vendor model replication: owner's call;
  the paper must be submittable without them.

# Definition of done

A single compiled manuscript (12–14k words body, 10–12 real figures), every referee item
either fixed or answered in a rebuttal-notes file (`REBUTTAL-NOTES.md`, one entry per M/m/Q),
zero internal scaffolding, zero number drift from 08b, and the honesty assets intact.

---
