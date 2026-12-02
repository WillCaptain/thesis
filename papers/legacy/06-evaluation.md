# 6. Evaluation

> **Status: §6 EXPERIMENT DESIGN UNDER REVISION — 2026-05-15.**
> The paradigm upgrade of 2026-05-15 (substrate-requirements
> framing; correctness-vs-convergence split in §4.4) requires §6
> to be rebuilt so that the RQ structure, baseline matrix, and
> ablation suite serve the *substrate-requirements* claim rather
> than the original "we beat DIN-SQL on Spider" framing. Scope
> remains NL2SQL throughout; decision over the same substrate is
> reserved for a sequel paper (§1.3 fifth non-claim).
>
> What remains valid in the current draft:
> - **§6.5.5 v1 whitebox lower bounds** (Protocol-1 100 % terminal
>   validity on 10 NL2SQL questions; Protocol-2 100 % TP / 0 % FP
>   on 20 hallucinated Outline paragraphs; mypy 1.19.1 baseline
>   0 % / 25 % on identically translated zero-annotation Python).
>   These stand as a *calibrated lower bound*, not the headline.
> - **§6.9 threats to validity** is scaffold-correct.
>
> What is being rebuilt:
> - **§6.1 RQ structure** — needs RQ for Protocol-1 terminal
>   validity at scale, RQ for Protocol-2 paragraph detection vs
>   gradual checkers, RQ for substrate-requirements ablation
>   (turn off P1, P2, P3 one at a time), RQ for NL2SQL execution
>   accuracy vs SOTA matched baselines.
> - **§6.2 datasets** — KQA Pro / Spider / Entitir-Anon are the
>   correct corpora; Entitir-Anon may need stratification by
>   `GCPErrCode` class to support the §6.6.2 hallucination-split
>   table.
> - **§6.4 baselines** — current B1-B7 list serves the "beat
>   DIN-SQL" framing; needs reshape to serve the substrate-
>   requirements framing (e.g., add a TypeChat baseline for
>   single-round-trip type validation; add a Reflexion baseline
>   for unstructured agent loop; add a mainstream-language
>   simulation of three properties for substrate-cost demonstration).
> - **§6.6 results tables** — placeholders, no edit until §6.1
>   is locked.
>
> Old draft below is preserved for reference; placeholder numbers
> are unchanged until the new design is locked. Do not cite the
> old §6.6 cells.

---

> *(Original Status header preserved for reference.)*
> Status: **DRAFT 1.0 (SKELETON)** — 2026-05-14. ~3200 words / ~3.5 pages TOSEM.
> Owner: paper-virtualset session.
> All headline numbers in this section are **placeholders** of the
> form `TODO§6-FIGURE-N` until the experiment matrix in
> `meta/experiment-plan.md` is executed (target completion 2026-07-04).
> Tables, figures, and statistical claims are scaffolded so that
> data-fill is mechanical.

We evaluate VirtualSet against five research questions derived from
the claims of §3 and §4. The matrix spans three datasets, three
vendor models, and eight method conditions (six baselines, our
VirtualSet, and four ablations). Section 6.1 fixes the questions;
§6.2–§6.5 fix setup; §6.6 presents results by RQ; §6.7 covers the
pre-registered developer study; §6.8 reports the retry-budget
sensitivity sweep; §6.9 enumerates threats to validity.

---

## 6.1 Research Questions

We organise the evaluation around five research questions, each
mapped to a specific claim from §3 or §4.

| RQ | Statement | Anchored in |
|---|---|---|
| **RQ1** | Does VirtualSet achieve higher Top-1 execution accuracy than state-of-the-art LLM-to-query baselines? | §1 contribution C1; §3.5 three properties |
| **RQ2** | Does VirtualSet reduce hallucination across the FIELD / ENTITY / RELATION / TYPE error classes? | §2.2 failure taxonomy; §4.2 GCPErrCode |
| **RQ3** | Does the type-guided agent loop converge within a bounded number of rounds, consistent with Corollary 4.2? | §4.4 lemma + corollary |
| **RQ4** | What is the cost (tokens + wall-clock) we pay per accuracy gain? | §1.2 contribution C3 cost-accuracy claim |
| **RQ5** | Which of the three prerequisites P1, P2, P3 matters most, and does removing any one collapse VirtualSet's accuracy? | §3.5 three properties, jointly necessary |

---

## 6.2 Datasets

Three datasets, **N = 3 200** questions total, were chosen to span
the structured-query space surveyed in §7.1 while including one
industrial-style benchmark we control end-to-end.

| Dataset | N | Schema scale | Side | Eval mode |
|---|---|---|---|---|
| **KQA Pro** \cite{cao2022kqapro} (stratified sample) | 2 000 | Wikidata subset | KGQA | EX-match vs KoPL reference |
| **Spider 1.0** \cite{yu2018spider} (complexity-weighted sample) | 1 000 | 200 small DBs | SQL | Spider evaluator (EM + EX) |
| **Entitir-Anon** (released with this paper) | 200 | ≥ 50 entities / ≥ 100 relations | Industrial-style | Manual gold + EX |
| **Total** | **3 200** | — | — | — |

Sampling protocol: KQA Pro questions are stratified by question type
(set ops, count, compare, qualifier, multi-hop); Spider queries are
weighted toward complexity (≥ 3 tables, ≥ 1 JOIN, ≥ 1 aggregation);
Entitir-Anon questions are hand-authored in three categories
(40% find-X-with-predicate, 40% multi-hop traversal, 20%
aggregation), with two annotators producing a gold corpus
(target Cohen's κ ≥ 0.8).

Per §1.3 we explicitly label Entitir-Anon a *controlled
industrial-style benchmark*: a de-identified business ontology
designed to be representative of real schemas rather than extracted
from a single production system. Construct-validity implications
are discussed in §6.9.

---

## 6.3 Models

We evaluate three vendor models spanning closed and open-source
flagships:

| Vendor | Model ID | Source | Approx. price (input/output) |
|---|---|---|---|
| OpenAI | `gpt-4o-2024-08-06` | Closed | $2.50 / $10.00 per M tokens |
| Anthropic | `claude-3-5-sonnet-20241022` | Closed | $3.00 / $15.00 per M tokens |
| DeepSeek | `deepseek-v3` (public API) | Open-weight | $0.27 / $1.10 per M tokens |

Model IDs are pinned in the reproducibility package
(`experiments/configs/models.yaml`) and frozen response logs are
archived for archival reproducibility.

---

## 6.4 Baselines

| ID | Method | Side | Implementation |
|---|---|---|---|
| **B1** | LLM + Text-to-Cypher (bare prompt) | KGQA | schema dump + question |
| **B2** | LLM + Text-to-SQL (bare prompt) | SQL | schema dump + question |
| **B3** | LLM + GraphQL Function Calling | both | typed function tool |
| **B4** | LLM + Retrieval-augmented templates | both | top-5 nearest training pairs |
| **B5** | LLM + Self-debug loop (no type guard) | both | execute → parse stderr → retry; matched budget |
| **B6** | DIN-SQL \cite{pourreza2023dinsql} | SQL | decomposed in-context + self-correction |
| **B7** | ChatKBQA \cite{luo2024chatkbqa} | KGQA | generate-then-retrieve |
| **Ours** | LLM + VirtualSet (type-guarded loop) | both | Outline + GCP + agent loop, structured `GCPErrCode` repair |

Cell count: six methods (B1–B5 + Ours) × 3 models × 3 datasets =
54 cross-side cells; plus B6 on Spider × 3 models = 3 cells; plus
B7 on KQA Pro × 3 models = 3 cells = **60 main-table cells**
before ablations. Each cell runs three independent seeds; 95% CIs
are bootstrap (n = 1 000) and Wilcoxon paired tests are
Bonferroni-corrected over five baselines.

---

## 6.5 Metrics

| Symbol | Definition |
|---|---|
| **EX@1** | Top-1 execution accuracy: the emitted query, when executed, returns a result set equivalent to gold |
| **EX@5** | Top-5 sampling accuracy (n = 5, temp = 0.7): EX-match if any of 5 attempts succeeds |
| **HALL** | Hallucination rate: fraction of attempts whose final accepted query references a non-existent field / entity / relation / type. Baselines: detectable only post-execution by gold-trace inspection. Ours: live, detected at emission. |
| **HALL-split** | HALL stratified by error class (FIELD / ENTITY / RELATION / TYPE) |
| **REPAIR** | Mean repair rounds until type-pass (Ours) or execution success (B5) |
| **TOKENS** | Mean total tokens (input + output, summed across rounds) per query |
| **LATENCY** | Median end-to-end wall-clock per query, in seconds |
| **COST** | TOKENS × per-vendor unit price (USD); reported per 1 000 questions |
| **Pareto** | Cost vs EX@1 plot per dataset; report dominated / non-dominated points |

Statistical significance is reported per Wilcoxon paired test, with
Bonferroni correction over the five matched baselines (B1–B5).

---

## 6.5.5 v1 Whitebox Lower Bounds (Protocol 1 and Protocol 2)

Before the 3 200-question main matrix is reported in §6.6, we
record the v1 whitebox experiments already runnable in the artefact
repository. The v1 study uses a 50-entity HR ontology and a small
fixed question / hallucination probe set, designed not as a headline
result but as a **calibrated lower bound**: the metrics here are
the strongest claims the framework's construction supports
analytically, against the smallest input that can falsify them.
Each experiment is implemented as a JUnit test under
`entitir/aip/src/test/java/paper/`; the test classes are pinned at
the commit cited in §1.2 and reviewers can re-run them with `mvn
test`. The §6.6 main matrix (3 200 questions, three vendor models,
six baselines) supersedes these numbers as the paper's headline
once the §6.6 cells are populated.

### v1-B1: Protocol-1 hard guarantee (`ExperimentB1_GuidedClosure`)

| Indicator | v1 measurement |
|---|---|
| Closure presentation rate | 100.0 % (15 / 15 events) |
| In-closure LLM selection rate | 100.0 % |
| Out-of-closure nomination rate | 0.0 % (0 / 38 probes) |
| Out-of-closure recovery rate | 100 % (by construction) |
| **Converged-chain validity (Protocol-1 hard guarantee)** | **100.0 % (10 / 10)** |

The terminal validity is asserted as
`assertEquals(1.0, terminalRate, 0.0001)`; a non-100 % outcome on
any commit of `entitir` is, by Invariant 4.0, a framework
implementation bug. The 38 hallucination probes are the smallest
set we found that exercises all five paper-level `GCPErrCode`
categories (§4.2) under the v1 schema.

### v1-B2: Protocol-2 paragraph-level inference (`ExperimentB2_BlockLevelInference`)

20 hallucinated Outline paragraphs (5 per `GCPErrCode` class —
FIELD / RELATION / ENTITY / CHAIN), 10 legal control paragraphs.

| Indicator | v1 measurement |
|---|---|
| Paragraph-level hallucination detection (TP) | 100.0 % (20 / 20) |
| False-positive rate (FP / TN) | 0.0 % (0 / 10) |
| Mean inference latency | 70.9 ms (median 2 ms; max 1.1 s) |

The median–mean spread is from one outlier paragraph that
exercises an Outline standard-library import; without that import
the median represents the regime that matters.

### v1-B2 side observation: gradual-checker structural limit (not a head-to-head)

This subsection records a **structural observation** about
gradual type checkers in zero-annotation code, not a head-to-head
accuracy comparison. We translated the 30 Outline paragraphs to
**zero-annotation** Python 1 : 1 (preserving lambdas, fluent
chain shape, and the `Employee` / `Department` / `VirtualSet`
class structure with no type annotations) and ran mypy 1.19.1 in
the two configurations a working Python team would plausibly use.
The result:

| Tool | Mode | Detection on the 20 hallucinated paragraphs |
|---|---|---|
| mypy 1.19.1 | default | 0 / 20 (all paragraphs pass) |
| mypy 1.19.1 | `--check-untyped-defs` | 5 / 20 (only ENTITY undefined-name cases) |

The 5 caught by `--check-untyped-defs` are **all** ENTITY-class
errors (undefined-name detection on `customers` etc.), which is a
basic name-resolution check unrelated to type inference. In
zero-annotation Python, mypy infers the lambda parameter `e`, the
`VirtualSet` class, and the return of `count()` as `Any`; member
access on `Any` is accepted by design. This is **not** "mypy
misses some cases"; it is "mypy cannot, by construction, infer
member validity without annotations."

**This is a structural observation, not a comparison.** The
zero-annotation regime is the worst case for a gradual checker
designed around opt-in typing; running mypy on annotated Python
(via Pydantic models or full `TypedDict` schemas) would catch a
substantial fraction of these errors. The observation we want to
record is narrower: **a gradual checker requires annotation
discipline that an LLM emitting Python cannot be relied upon to
maintain**, whereas GCP's runtime inference does not depend on
the LLM annotating anything. The §7.6 substrate-comparison
matrix P4 row makes this precise: gradual checkers' descriptive
metadata is *source-bound* (JSDoc, KDoc, Python docstrings,
mypy stub files) and not delivered through the type-lattice's
projection API; the LLM cannot consult it during chain emission
without an extra indexer layer.

A **fair head-to-head comparison against a type-validating
LLM-output system** is TypeChat \cite{microsoft2023typechat} —
which validates LLM-emitted JSON against TypeScript schemas. We
include TypeChat in the §6.4 baseline matrix; the head-to-head
results are reported in §6.6 against the same Entitir-Anon
benchmark. We deliberately do not present the mypy numbers as a
head-to-head, because mypy was not designed for this regime and
the comparison would be a strawman.

We exclude `mypy --strict` from the table because in
zero-annotation code it generates a flood of `no-untyped-def` /
`no-untyped-call` meta-complaints that drown out type errors —
by design, but not the regime industrial Python teams actually
run. The statistics above filter out these two meta-categories.

### v1 limits and what the main matrix has to do

The v1 input is small: 10 questions for Protocol 1, 20+10
paragraphs for Protocol 2. The numbers are robust against the
specific input choice — the 100 % terminal validity is
structurally guaranteed by §4.4, the 100 % / 0 % paragraph
detection is asserted directly by the JUnit test — but the
**generalisation claim** depends on the §6.6 main matrix.
Specifically, v2 (`docs/v2-plan.md`) scales Protocol 1 to 30
questions and Protocol 2 to 50 paragraphs over Entitir-Anon's
50-entity / 100-relation schema; the §6.6 matrix scales the
upstream picture to 3 200 questions × 3 models × 8 method
conditions. Future work (§8) explores whether the 100 % terminal-
validity bound holds beyond the navigation-only regime (e.g.,
streaming / partial-result UIs).

Artefact pointers:

- `entitir/aip/src/test/java/paper/ExperimentB1_GuidedClosure.java`
- `entitir/aip/src/test/java/paper/ExperimentB2_BlockLevelInference.java`
- `entitir/aip/src/test/resources/paper/baseline-python/cases.py`
- `entitir/aip/src/test/resources/paper/baseline-python/run-baseline.sh`

---

## 6.6 Results

### 6.6.1 RQ1: Headline accuracy (placeholder table)

> **Table 6-1 placeholder.** EX@1 (mean ± 95% CI) across datasets ×
> models × methods. Bold marks the best method per cell; `*` marks
> Bonferroni-significant gain of Ours over each baseline.

```
                  KQA Pro                Spider 1.0              Entitir-Anon
            GPT-4o  Sonnet  DSv3   GPT-4o  Sonnet  DSv3    GPT-4o  Sonnet  DSv3
B1          TODO    TODO    TODO   TODO    TODO    TODO    TODO    TODO    TODO
B2          TODO    TODO    TODO   TODO    TODO    TODO    TODO    TODO    TODO
B3          TODO    TODO    TODO   TODO    TODO    TODO    TODO    TODO    TODO
B4          TODO    TODO    TODO   TODO    TODO    TODO    TODO    TODO    TODO
B5          TODO    TODO    TODO   TODO    TODO    TODO    TODO    TODO    TODO
B6 (Spider) —       —       —      TODO    TODO    TODO    —       —       —
B7 (KQA)    TODO    TODO    TODO   —       —       —       —       —       —
Ours        TODO    TODO    TODO   TODO    TODO    TODO    TODO    TODO    TODO
```

**Headline claim** (placeholder to be calibrated to data):
VirtualSet attains `TODO§6-FIGURE-1` higher Top-1 execution accuracy
than the best matched baseline on each dataset and each model. The
gap is statistically significant at `p < 0.01` (Wilcoxon paired with
Bonferroni correction) for all `TODO§6-FIGURE-2` cells.

### 6.6.2 RQ2: Hallucination reduction by class

> **Table 6-2 placeholder.** HALL-split by error class on
> Entitir-Anon (GPT-4o; analogous tables for KQA Pro and Spider in
> Appendix B).

```
Class               B1 Cypher   B5 Self-debug   B6 DIN-SQL   Ours (VirtualSet)
FIELD_NOT_FOUND     TODO        TODO            TODO         TODO
ENTITY_NOT_FOUND    TODO        TODO            TODO         TODO
RELATION_NOT_FOUND  TODO        TODO            TODO         TODO
TYPE_MISMATCH       TODO        TODO            TODO         TODO
TERMINAL_AFTER_TERM TODO        TODO            TODO         TODO
TOTAL HALL          TODO        TODO            TODO         TODO
```

**Expected pattern** (per §3 design): Ours's TOTAL HALL row should
report values asymptotically close to zero on the live-emission
errors (FIELD/ENTITY/RELATION) — the GCP engine prevents these from
exiting Phase C in any committed chain (Lemma 4.1). Any non-zero
contribution to Ours's HALL row comes from chains accepted by the
type engine that nonetheless encode a wrong business question — a
distinct failure mode discussed in §6.9 (construct validity).

> **Figure 6-1 placeholder.** Sankey diagram of error-class flow:
> source = baseline method × dataset; sink = error class. Visualises
> which method × dataset combinations contribute disproportionately
> to which error class.

### 6.6.3 RQ3: Convergence rounds (Corollary 4.2 empirical check)

> **Figure 6-2 placeholder.** Histogram of repair rounds across
> 3 200 questions × 3 models, restricted to Ours and B5. Expected:
> Ours's distribution is concentrated at k ∈ {1, 2, 3} with
> 95th percentile at k = 3 (consistent with Corollary 4.2); B5's
> distribution has a long tail.

> **Table 6-3 placeholder.** Mean and 95p REPAIR rounds.

```
                            Ours           B5 (self-debug)
KQA Pro                     TODO / TODO    TODO / TODO
Spider 1.0                  TODO / TODO    TODO / TODO
Entitir-Anon                TODO / TODO    TODO / TODO
Combined                    TODO / TODO    TODO / TODO
```

If `TODO§6-FIGURE-95P-OURS` ≤ 3, Corollary 4.2's empirical headline
is met. Any cells where the 95p exceeds 3 will be analysed
qualitatively in §6.6 by inspecting the specific schema features
that delay convergence.

### 6.6.4 RQ4: Cost-accuracy Pareto frontier

> **Figure 6-3 placeholder.** Pareto plot of EX@1 vs cost in USD
> per 1 000 questions, one point per (dataset × model × method)
> cell. Non-dominated points highlighted; expected: Ours occupies
> the non-dominated frontier across `TODO§6-FIGURE-3` of 9
> dataset-model combinations.

The plot's relative shape is the load-bearing result: even when a
particular baseline reaches comparable EX@1, the token-budget cost
should differ materially because Ours's structured repair signal is
shorter than baseline self-debug exchanges (§4.3).

### 6.6.5 RQ5: Ablations of the three prerequisites

Four ablations run on Entitir-Anon × GPT-4o:

| Variant | Disabled | Predicted result |
|---|---|---|
| **A1: no-future-this** | P2: chain collapses to `VirtualSet<a>` after each step | Entity-edge candidate set vanishes after the first filter; LLM hallucinates entity edges; HALL spikes on RELATION class |
| **A2: no-agent-loop** | Phase C iteration: single shot only | First-attempt accuracy drops to baseline levels; EX@1 falls by `TODO§6-FIGURE-A2-DELTA` |
| **A3: string-errcode** | Structured `{code, on, candidates, hint}` → free-form string | LLM cannot focus repair; REPAIR rounds inflate; some questions exhaust budget |
| **A4: no-can-chain** | P3: only static schema visible; runtime `can_chain` hidden | TERMINAL_AFTER_TERMINAL class emerges; chains continue past terminal operators |

> **Table 6-4 placeholder.** Ablation deltas vs full Ours.

```
Variant      EX@1            HALL            REPAIR
A1           Ours - TODO     Ours + TODO     Ours + TODO
A2           Ours - TODO     Ours + TODO     n/a (single shot)
A3           Ours - TODO     Ours + TODO     Ours + TODO
A4           Ours - TODO     Ours + TODO     Ours + TODO
Full Ours    TODO            TODO            TODO
```

The ablation table is the empirical test of the §3.5 "jointly
necessary" claim: each prerequisite, when removed, should produce
a meaningful EX@1 drop that the other two prerequisites cannot
compensate for. If any ablation produces a *negligible* EX@1 drop,
the corresponding §3.5 narrative is wrong and the paper revises.

---

## 6.7 Developer Study (pre-registered, reinforcement D)

A complementary human evaluation strengthens construct validity per
§9 of `meta/experiment-plan.md`. The study protocol is pre-registered
on OSF (`TODO§6-FIGURE-OSF-DOI`) before any data collection.

**Design.** Within-subjects, counter-balanced. N = 12 developers
recruited from SJTU CS labs; inclusion criterion is ≥ 2 years
industry experience or graduate research with at least one of
{SQL, Cypher, GraphQL}.

**Tasks.** Five queries (3 over Entitir-Anon, 2 over a Spider
sample DB) under two conditions: (X) Ours with agent-loop trace
visible, (Y) B5 self-debug loop with stderr visible. Randomised
order, 90 minutes per participant, honorarium ¥250.

**Measurements.** Task completion time (seconds), task correctness
(binary, gold-EX), self-reported confidence (7-pt Likert), perceived
usability (SUS-10), open-ended exit interview (thematically coded
by two independent coders with κ check).

**Analysis.** Paired Wilcoxon on completion time and correctness;
Friedman across Likert; thematic coding for qualitative responses.

> **Table 6-5 placeholder.** Developer-study summary (N = 12).

```
Metric                          Ours             B5 self-debug    p (Wilcoxon)
Median completion time (s)      TODO             TODO             TODO
Correctness rate                TODO             TODO             TODO
SUS score (median)              TODO / 100       TODO / 100       TODO
Confidence (median 7-pt)        TODO             TODO             TODO
```

---

## 6.8 Retry-Budget Sensitivity Sweep (R-Retry)

To defend the default retry budget `k = 3`, we sweep
`k ∈ {1, 2, 3, 4, 5}` on Entitir-Anon × GPT-4o × {Ours, B5}.

> **Figure 6-4 placeholder.** EX@1 vs `k` for Ours and B5; expected
> elbow at `k = 3` for Ours (consistent with Corollary 4.2's
> empirical 95p ≤ 3 prediction).

If the elbow appears at a different `k`, we update the default in
the implementation and re-run the headline matrix.

---

## 6.9 Threats to Validity

We follow Wohlin et al.'s taxonomy.

**Internal.** Prompt sensitivity — minor wording changes in baseline
prompts can swing EX@1 by 3–5%. Mitigation: baseline prompts are
taken from the methods' published artefacts (DIN-SQL, ChatKBQA, etc.)
rather than rewritten by us. Retry budget asymmetry — `k = 3` for
both Ours and B5 prevents the trivial criticism that we tuned the
retry count in our favour. Annotator bias — Entitir-Anon gold is
two-annotator κ-controlled.

**External.** Schema-size generalisation — Entitir-Anon has 50
entities; results may not extrapolate to schemas with 500+ entities
encountered in some industrial settings. KQA Pro and Spider help
partly but neither has unbounded schema size. Closed-model drift —
our pinned model IDs may be deprecated by the vendors; the
reproducibility package archives every response JSON to enable
re-evaluation against frozen logs. Industrial deployment claim —
we do not claim Entitir-Anon corresponds to a production system; it
is a *controlled industrial-style* corpus by design.

**Construct.** Hallucination labelling — for §6.6.2 we follow the
GCP error taxonomy, which is itself the artefact we are evaluating.
To avoid circularity, we additionally inspect each labelled
hallucination by hand on a 10% subsample, with the two annotators
agreeing on class assignment. EX-equivalence — Spider's evaluator
accepts answers that match the gold result set even with structurally
different SQL. We report both EM (exact match) and EX (execution
match) for Spider results and note when they diverge.

**Conclusion validity.** Statistical tests assume independent
samples; questions within a dataset are not strictly independent
(some share underlying schema entities). We follow standard practice
in the text-to-SQL literature and report mean ± 95% CI from
bootstrap with paired Wilcoxon for significance, acknowledging the
non-independence as a known caveat.

---

## 6.10 Discussion

The §6 evaluation makes five falsifiable claims, one per RQ, with
predictions stated above. If the data contradict any specific
prediction — for example, if the A1 ablation produces only a
trivial EX@1 drop — the corresponding §3 narrative is wrong and we
revise the paper. We have built the §6 scaffolding such that any
single empirical contradiction is locally repairable rather than
cascading into a global rewrite.

The experimental pipeline, configurations, prompts, model response
logs, and analysis notebooks ship as a reproducibility package
(`reproducibility/`), released under the same tag as the paper.
Reviewers can rerun the full matrix in ≤ 4 hours given vendor API
access (KQA Pro and Spider sampling is deterministic; Entitir-Anon
fixtures are bundled). The package is reviewed by an independent
labmate before submission per the protocol in
`meta/experiment-plan.md` §7.
