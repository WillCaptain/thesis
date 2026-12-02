# Experiment Plan — VirtualSet Paper

> Status: **DRAFT 2026-05-14** — awaiting user sign-off before execution.
> Companion to `meta/venue-decision.md`.
> Target submission: TOSEM (rolling). Internal "1.0 draft" target: 2026-07-23.

---

## 0. Research Questions

| RQ | Statement | Headline metric |
|----|-----------|-----------------|
| **RQ1** | Does VirtualSet achieve higher execution accuracy than SOTA LLM-to-query baselines? | Top-1 / Top-5 EX@1 |
| **RQ2** | Does VirtualSet meaningfully reduce hallucination, and which class shrinks most? | Hallucination rate split by `GCPErrCode` |
| **RQ3** | Does the type-guided agent loop converge within a bounded number of rounds? | Mean / 95p repair rounds |
| **RQ4** | What is the cost (tokens + latency) we pay per accuracy gain? | Cost-accuracy Pareto |
| **RQ5** | Which design choices matter — future `this`, agent loop, structured `GCPErrCode`? | Ablation deltas |

---

## 1. Datasets (Mixed: Public + Industry-anonymized)

User-chosen path: **混合：公开 + 工业脱敏 (Q2 / option A)**.

### 1.1 Public benchmark — KGQA side

**KQA Pro** ([Cao et al. 2022](https://aclanthology.org/2022.acl-long.422/))
* 117 K complex questions over a subset of Wikidata
* Each question carries a ground-truth KoPL program → executable answer
* **N = 2000** questions stratified by question type
  (set ops, count, compare, qualifier, multi-hop)
* Adaptation: re-encode the Wikidata subset as an Outline ontology
  (entity types, edges, fields) → register as a VirtualSet collection
* Ground-truth queries built by running KoPL → answer; we compare
  execution-equivalence not surface-form equivalence

### 1.2 Public benchmark — Text-to-SQL side

**Spider 1.0** ([Yu et al. 2018](https://yale-lily.github.io/spider))
* 200 distinct DBs × ~10 questions each = ~10 K
* **N = 1000** queries weighted by schema complexity
  (≥ 3 tables, ≥ 1 JOIN, ≥ 1 aggregation)
* Adaptation: encode each Spider DB schema as an Outline ontology;
  GCPToSQL targets SQLite to match Spider's evaluator
* Spider 1.0 chosen for ecosystem maturity (user-confirmed); Spider 2.0
  noted as future work in §6.6 threats

### 1.3 Industrial-style benchmark — Entitir-Anon

* From `entitir/` examples + de-identified business ontology
* Target schema scale: **≥ 50 entities / ≥ 100 relations / ≥ 200 fields**
* **N = 200** questions, authored in 3 categories:
  - "Find-X with predicate" (40 %) — single-entity filter
  - "Path / join query" (40 %) — multi-hop traversal
  - "Aggregate + group" (20 %) — terminal aggregation
* Ground-truth labelling: pair of (golden Outline expression, expected
  result set), independently checked by **2 annotators** (user-confirmed:
  second annotator from lab); target κ ≥ 0.8
* **Open-source plan** (user-confirmed): release full Entitir-Anon
  ontology schema **and** the 200 gold questions; instance data released
  as synthesised fixtures (preserves anonymization, enables reviewer
  re-execution)
* **Framing**: §5 explicitly labels this as a *controlled
  industrial-style benchmark over a de-identified business ontology*
  — not a production deployment.

### 1.4 Dataset summary

| Dataset | N queries | Schema | Side | Eval mode |
|---|---|---|---|---|
| KQA Pro (stratified sample) | 2000 | Wikidata subset | KGQA | EX-match against KoPL ref |
| Spider 1.0 (complexity-weighted) | 1000 | 200 small DBs | SQL | Spider evaluator (EM + EX) |
| Entitir-Anon | 200 | ≥ 50 ent / ≥ 100 rel | Industrial-style | Manual gold + EX |
| **Total** | **3200** | — | — | — |

---

## 2. Models (Three Vendors, Three Tiers)

User-chosen matrix: **三家三档 (Q3 / option A)**.

| Vendor | Model | Role | Pricing snapshot |
|---|---|---|---|
| OpenAI | `gpt-4o-2024-08-06` | Closed flagship | ~$2.50/M in, $10/M out |
| Anthropic | `claude-3-5-sonnet-20241022` | Closed flagship | ~$3/M in, $15/M out |
| DeepSeek | `deepseek-v3` (**API**, user-confirmed) | Open-source flagship | ~$0.27/M in, $1.10/M out |

> Held back from main matrix (reportable as "future work" if asked):
> Claude 3.5 Haiku, GPT-4o-mini, Qwen-2.5-72B-Instruct. These can be
> added in a Major Revision round if reviewers ask for breadth.

---

## 3. Baselines (upgraded 2026-05-14 R2 to include SOTA references)

| ID | Method | Implementation | Side |
|---|---|---|---|
| B1 | LLM + Text-to-Cypher (bare prompt) | Cypher template + schema dump in system prompt | KGQA |
| B2 | LLM + Text-to-SQL (bare prompt) | Same pattern, SQL output | SQL |
| B3 | LLM + GraphQL Function Calling | Schema-typed function tool, OpenAI function calling API | both |
| B4 | LLM + Retrieval-augmented templates | Top-5 nearest training pairs as exemplars | both |
| B5 | LLM + Self-debug loop (no type guard) | Execute → parse stderr → retry; same retry budget as Ours | both |
| **B6** | **DIN-SQL** ([Pourreza & Rafiei 2023](https://arxiv.org/abs/2304.11015)) | SOTA Text-to-SQL: schema linking + classification + decomposition | SQL |
| **B7** | **ChatKBQA** ([Luo et al. 2024](https://aclanthology.org/2024.findings-acl.122/)) | SOTA KGQA: fine-tuned generation + unsupervised retrieval | KGQA |
| **Ours** | LLM + VirtualSet (type-guarded loop) | Outline + GCP + agent loop, `GCPErrCode` repair prompts | both |

> "LLM" in B1–B5 will be swapped for each of the three vendor models.
> B6 (DIN-SQL) runs only on Spider; B7 (ChatKBQA) runs only on KQA Pro
> — both compared against Ours on the matching side.
>
> Cell count: 6 cross-side methods (B1–B5 + Ours) × 3 models × 3 datasets
> = 54 cells; plus B6 × 3 models on Spider (3 cells); plus B7 × 3 models
> on KQA Pro (3 cells) = **60 main-table cells** before ablations.

---

## 4. Metrics

| Metric | Definition |
|---|---|
| **EX@1** | Top-1 execution accuracy — generated query, when executed, returns a result set equivalent to gold |
| **EX@5** | Top-5 sampling (n = 5, temp = 0.7); EX accuracy if any of 5 matches |
| **HALL** | Hallucination rate — % of attempts whose **final accepted** query references a non-existent field / entity / relation / type (only catchable post-execution for baselines; live for Ours) |
| **HALL-split** | HALL stratified by `GCPErrCode ∈ {FIELD_NOT_FOUND, ENTITY_NOT_FOUND, RELATION_MISMATCH, TYPE_MISMATCH, TERMINAL_AFTER_TERMINAL}` |
| **REPAIR** | Mean number of repair rounds until type-pass (Ours) or execution success (B5) |
| **TOKENS** | Mean total tokens (input + output, summed across rounds) per query |
| **LATENCY** | Median end-to-end wall-clock per query (in seconds) |
| **COST** | TOKENS × per-vendor unit price (USD) |
| **Pareto** | Cost vs. EX@1 plot per dataset; report dominated/non-dominated points |

Statistical reporting: ≥ 3 independent runs per cell; report mean +
95 % CI from bootstrap (n = 1000). Paired Wilcoxon for Ours vs each
baseline; Bonferroni-correct over 5 baselines.

---

## 5. Ablations (RQ5)

| Variant | What is disabled |
|---|---|
| **A1: no-future-this** | Method chains revert to base `VirtualSet<a>` after each operator; `Employee.filter(...)` becomes `VirtualSet<a>` not `VirtualSet<Employee>` |
| **A2: no-agent-loop** | Single-shot generation; on failure, return error verbatim (no retry, no candidate hints) |
| **A3: string-errcode** | Replace structured `GCPErrCode + candidates + hint` with a single free-form error string; LLM sees only "type error: ..." |
| **A4: no-can-chain** | LLM only sees static schema; runtime `can_chain` not surfaced as candidate list |

Ablations run on Entitir-Anon (most controllable schema) with the
flagship model (GPT-4o) only — keeps cost bounded.

---

## 5b. Developer Study (D — added 2026-05-14 R2)

A complementary human evaluation to strengthen construct validity.

### 5b.1 Design
* **Within-subjects**, counter-balanced ordering.
* **N = 12** developers recruited from SJTU CS labs.
  Inclusion: ≥ 2 years industry experience or graduate research,
  familiar with at least one of {SQL, Cypher, GraphQL}.
* Each participant completes **5 tasks** (3 over Entitir-Anon, 2 over
  a Spider DB) using **two conditions** (Ours vs strongest baseline,
  randomized order):
  - Condition X: Ours (VirtualSet w/ agent loop visible)
  - Condition Y: B5 (Self-debug loop, no type guard — matched retry budget)
* 90-minute session per participant; honorarium ¥250.

### 5b.2 Measurements
| Metric | Type | Capture |
|---|---|---|
| Task completion time | continuous | screen recording |
| Task correctness | binary (gold-EX) | post-hoc evaluation |
| Self-reported confidence | 7-pt Likert | end-of-task survey |
| Perceived usability | SUS (10 items) | end-of-condition |
| Open-ended feedback | qualitative | exit interview |

### 5b.3 Analysis
* Paired Wilcoxon on completion time and correctness rates.
* Friedman's test across conditions if Likert.
* Thematic coding of open-ended responses (two coders, κ check).

### 5b.4 Pre-registration
Protocol + analysis plan will be pre-registered on OSF before any
data collection — locks the hypothesis tests against p-hacking
accusations.

---

## 6. Cost & Time Budget (R2: full ABCDE reinforcement)

### 6.1 Token cost estimate (worst case, full matrix)

```
Per query (worst case):  ~10 000 tokens including ≤ 3 repair rounds
Cells:                   60 main-table cells + 4 ablations × 200 q
Total queries:           60 × ~530 + 4 × 200 = ~32 600
Token cost upper bound:  3.26 × 10⁸ tokens

Vendor split (rough):
  GPT-4o:        1.1 × 10⁸ tok × $7.5/M   ≈ $825
  Claude 3.5:    1.1 × 10⁸ tok × $9.0/M   ≈ $990
  DeepSeek-V3:   1.1 × 10⁸ tok × $0.7/M   ≈ $77
  Ablations + retries safety margin × 1.3 ≈ + $560
  Developer study (12 × ¥250 ≈ $420)      ≈ $420
  arXiv submission (free)                  ≈ $0
  ─────────────────────────────────────────────
  TOTAL                                    ≈ $2900 USD
```

### 6.2 Wall-clock budget (14-week timeline)

| Week | Phase | Calendar | Output |
|---|---|---|---|
| 1 | **arXiv submission of GCP English version (A)**, dataset prep kickoff, pipeline scaffolding | 2026-05-15 → 05-21 | arXiv ID, dataset blueprint |
| 2 | Dataset preparation finalized (KQA Pro N=2000, Spider N=1000, Entitir N=200 gold); pipeline impl ongoing | 2026-05-22 → 05-28 | 3200-question corpus, second-annotator κ |
| 3 | Pipeline + B1–B5 baseline harness complete; pilot run on 50 queries × 1 model | 2026-05-29 → 06-04 | Pilot report |
| 4 | **SOTA baseline integration (C)**: DIN-SQL on Spider + ChatKBQA on KQA Pro; pre-registration of developer study on OSF | 2026-06-05 → 06-11 | B6/B7 harness ready; OSF preregistration |
| 5–6 | Full matrix execution (60 cells); **developer study recruitment + sessions (D)** in parallel | 2026-06-12 → 06-25 | Raw results JSONL; 12 study sessions logged |
| 7 | Ablation execution (A1–A4) + dev study data analysis | 2026-06-26 → 07-02 | Ablation results, study quant + qual |
| 8 | **Convergence lemma + proof writing (E)**; main-table + Pareto figures | 2026-07-03 → 07-09 | §4 convergence subsection + Tables 6-1..6-3 |
| 9 | Analysis deep-dive: HALL-split, qualitative thematic coding, threats-to-validity table | 2026-07-10 → 07-16 | §6.4 + §6.6 |
| 10–11 | **Draft 1.0** writing (all 8 sections + abstract) | 2026-07-17 → 07-30 | `paper-virtualset/0X-*.md` populated |
| 12 | Internal review (lab + advisor); revisions on §3 + §4 + §6 | 2026-07-31 → 08-06 | Draft 1.1 |
| 13 | Final polish: figures → TikZ, tables → LaTeX booktabs, refs.bib audit, reproducibility package upload | 2026-08-07 → 08-13 | Submission-ready PDF |
| 14 | Final compliance check (TOSEM submission guidelines, anonymization for double-blind), buffer for emergencies | 2026-08-14 → 08-22 | — |
| — | **TOSEM submission** | **2026-08-23** | — |

---

## 7. Reproducibility Package

* All datasets + sampling scripts + 1000-question gold corpus → Zenodo DOI
* Code: tagged release of `outline`, `gcp`, `entitir`, `ones` (commit
  hash pinned in paper)
* Prompts: every prompt template versioned and shipped as `prompts/*.txt`
* Seeds: model temperature, sampling seeds, retry budget all in
  `experiments/configs/*.yaml`
* Reviewer-runnable: single `make repro` reproduces all figures + tables
  in ≤ 4 hours on commodity hardware (assuming API access)

---

## 8. Threats to Validity (acknowledged upfront)

| Type | Threat | Mitigation |
|---|---|---|
| **Internal** | Prompt sensitivity inflates results | Lock prompts pre-experiment, run baselines with their *published* prompts not ours |
| **Internal** | Retry budget hand-tuned to favor Ours | Set retry budget = 3 for both Ours and B5; report sensitivity sweep 1–5 |
| **External** | Schema generalization beyond 3 datasets | Section discussion + future work; release schema-generation tooling |
| **External** | Closed-model results drift over time | Pin model version IDs in paper text; freeze responses to JSONL for archival |
| **Construct** | Hallucination labelling subjective | Two independent annotators on Entitir; agreement κ reported |
| **Construct** | EX-equivalence may admit "right answer for wrong reason" | Report both EX-match and structural-equivalence for Spider |

---

## 9. User-Confirmed Resolutions (R2)

All four §9 open questions from R1 plus the three reinforcement decisions
from the R2 alignment round are resolved:

| # | Question | Decision (2026-05-14) |
|---|---|---|
| 1 | Second annotator for Entitir-Anon gold | ✅ Recruit 1 labmate; report κ |
| 2 | DeepSeek-V3 hosting | ✅ Public API |
| 3 | Entitir-Anon release | ✅ Schema + 200 gold questions open; instance data via synthesised fixtures |
| 4 | Spider version | ✅ Spider 1.0 |
| R-A | arXiv submission timing | ✅ This week (by 2026-05-21) |
| R-B | Dataset N scale-up | ✅ N=3200 (2000 + 1000 + 200) |
| R-C | SOTA baselines | ✅ DIN-SQL (Spider) + ChatKBQA (KQA Pro) |
| R-D | Developer study | ✅ N=12, OSF-preregistered |
| R-E | Convergence lemma | ✅ Lemma + empirical round distribution |
| R-Ind | Industrial framing | ✅ "Controlled industrial-style benchmark" (no production-deployment claim) |
| R-Retry | Retry budget | ✅ Default = 3 rounds; sensitivity sweep 1–5 in §6 secondary table |

---

## 10. Sensitivity Sweep (R-Retry)

Run on Entitir-Anon (200 q) × GPT-4o × {Ours, B5}:

| Retry budget k | Expected EX@1 (Ours) | Expected EX@1 (B5) | Decision |
|---|---|---|---|
| 1 | low (single shot) | low | data point |
| 2 | rising | rising | data point |
| **3** (default) | **plateau region** | plateau region | **headline** |
| 4 | marginal gain | marginal gain | data point |
| 5 | diminishing | diminishing | data point |

Sweep cost: 200 q × 5 budgets × 2 methods × ~5k tok/q × $7.5/M ≈ $40.
Lets us defend "k=3" against reviewer questions in a single secondary table.

---

## 11. Decision Log

| Date | Author | Change |
|------|--------|--------|
| 2026-05-14 R1 | paper-virtualset session | Initial draft after user Q1/Q2/Q3 alignment. |
| 2026-05-14 R2 | paper-virtualset session | User confirmed all defaults + full ABCDE reinforcement; dataset N=3200; +DIN-SQL/+ChatKBQA baselines; developer study N=12; convergence lemma; retry sweep added; cost budget revised to ~$2900; submission target slipped to **2026-08-23** (14 weeks). |
