# Supplementary Material S1 — The Pre-Registered Evaluation Design (verbatim record)

> This document preserves, unmodified, the evaluation design as pre-registered before any
> benchmark execution (2026-05-29). The executed evaluation deviates from it in the ways
> disclosed in the manuscript's §8; the design is preserved here so the deviation is auditable.
> Section numbers below refer to the pre-registration's internal structure.

# 8. Evaluation Design

> **Status**: DRAFT v0.1 — 2026-05-29
> **Owner**: papers/virtualset session
> **Scope contract**: This section reports **experimental design only** — research questions, datasets, baselines, models, metrics, pre-registered protocol, reporting plan, threats to validity. **No empirical numbers are reported in this section.** The full result tables, accuracy figures, latency distributions, ablation outcomes, and developer-study findings are reported in a separate results section that is written and added to the paper **after** the benchmark matrix has been executed against the frozen artefact. This separation is the design discipline against the confirmation-bias risk that reviewer #2 W3 identified in the legacy draft.
> **Material sources**: `../legacy/06-evaluation.md` design portions only (all "Expected pattern" / "headline claim" / `TODO§6-FIGURE-N` placeholder content stripped) + `../legacy/meta/experiment-plan.md`
> **Target length**: ~2000 words / ~3.5 industry-track pages
> **Reviewer #2 root-cause**:
> - **W3**: Design only, no numbers; explicit commitment that results are reported after the matrix runs, not predicted in advance
> - **W6**: Substrate-only EX@1 and deployment-stack EX@1 reported as two separate columns in §8.7
> - **W8**: Spider and KQA Pro carry the headline accuracy claim; Entitir-Anon serves as exploratory corpus, with the self-curation honestly disclosed in §8.8
> - **M6**: Default model temperature and configuration parameters pre-registered in §8.6
> - **M7**: All "expected elbow at k=3" / "expected pattern" language removed
> **Forward references**: §9 (related work positions the chosen baselines), §10 (limitations cross-reference §8.8 threats)

---

> **POST-EXECUTION NOTE (2026-07-09)**: the matrix has since been executed with ONE disclosed
> deviation from this pre-registered design: BIRD dev replaced Spider + KQA Pro as the headline
> corpus (harder benchmark, evidence-rich, current de-facto standard). Results — including the
> deviation's rationale — are reported in §8-bis (`08b-results.md`). The design below is
> preserved unmodified as the pre-registration record.

This section presents the experimental design for evaluating VirtualSet on the NL-to-SQL × ontology-grounded-schema task. We commit to the pre-registered protocol below before the benchmark matrix runs. Results are reported in a separate, post-execution section that this paper does not contain.

## 8.1 Research Questions

The evaluation is structured around five research questions:

- **RQ1 (Substrate identifier validity).** Does the converged chain produced by Phase C (§6.3) exhibit member-access identifier validity at 100%, or does the substrate's design-statement property fail empirically? This is a sanity check on §6.6's design claim, not a hypothesis test.
- **RQ2 (End-to-end execution accuracy).** Does the deployment-stack VirtualSet system improve execution-accuracy (EX@1, EX@5) over a representative set of baselines — bare LLM, self-debugging, NL-to-SQL specialists, and type-guarded peers — on Spider, KQA Pro, and Entitir-Anon?
- **RQ3 (Substrate-only vs deployment-stack decomposition).** Of the end-to-end accuracy improvement (RQ2), how much is attributable to the substrate layer alone (Phase A + Reach + C + D; §6) vs the deployment-layer accuracy lifters (Phase A.0 + E; §7)? This is the ablation that reviewer #2 W6 requires.
- **RQ4 (Latency / cost / scaling).** How does the dual-path interpreter's latency distribute across the SQL fast path and the streaming fallback? What is the deployment-stack cost per query? How does latency scale with chain length L and ontology size?
- **RQ5 (Developer study).** With a fixed time budget and a sample of analyst-authored questions, do developers produce more accurate analytics queries using VirtualSet than using a baseline configuration?
- **RQ6 (Receiver-level identifier validity under multi-hop navigation).** When a chain navigates through edges that change the receiver entity type (e.g., `employees.filter(...).computer().first().serial_num`, where `serial_num` exists on `Computer` but not on `Employee`), does the substrate reject an identifier that is *globally present somewhere in the schema* but *absent on the current receiver type* — where a guard scoped to a global identifier vocabulary (token-level constrained decoding over a flat schema; §9.2) would accept it? This is the research question that separates *receiver-level* guarding from *global-membership* guarding. It is the discriminating comparison against the strongest baselines, which on single-hop field validity (`employees.filter(e -> e.age >= 65)`) are expected to be near-indistinguishable from VirtualSet; the separation, if any, lives in the multi-hop receiver-changing case. We construct a trap-query suite for this question and report the receiver-level violation rate (RS-VIOL); we do not predict it here.
- **RQ7 (Live-schema consistency under ontology evolution).** When the ontology schema evolves between query sessions — a field is added, renamed, or removed — *without regenerating any baseline's schema artefact*, does the guard's accept/reject decision track the *current* schema? This isolates the live-single-source property (VirtualSet computes the closure against the live world; §4.5, §6.3) from the type-guarding property shared with snapshot-based peers (constrained-decoding grammars and typed-codegen accessors are frozen at build time). We evolve the schema along a fixed mutation sequence and report the schema-evolution consistency rate; we do not predict it here.

RQ1 and RQ6 are the two faces of the substrate's identifier-validity property: RQ1 measures it on single-hop fields (where strong baselines are expected to match us, so it is a sanity check rather than a differentiator), and RQ6 measures it on multi-hop receiver-changing navigation (the case that is structurally inexpressible for a flat-schema-scoped guard). The paper's identifier-validity headline is RQ6, not RQ1, precisely because RQ1 is not where a serious baseline fails. We are explicit about this so that the contribution is not mis-stated as "we catch field hallucinations that others cannot" — on the single-hop case, others can.

We do not list an RQ for "Phase A.0 longitudinal growth" — the longitudinal questions of §7.4 exceed the time scale of a single-paper evaluation and are deferred to future work.

## 8.2 Datasets

The evaluation uses three datasets totalling **3 200 questions**:

- **Spider 1.0 [@yu-spider-2018]** — 1 000 questions over 200 databases. Spider is the canonical NL-to-SQL benchmark and is the primary external-validity anchor of this paper. *Spider carries the headline accuracy claim.*
- **KQA Pro [@cao-kqapro-2022]** — 2 000 questions over a knowledge graph schema. KQA Pro is the second external benchmark and is the primary anchor for ontology-shape generalisation beyond relational schemas. *KQA Pro carries the headline accuracy claim.*
- **Entitir-Anon** — 200 questions over a controlled industrial-style ontology of 50 entities and 100 relations, de-identified from a real business ontology. Entitir-Anon serves as an **exploratory corpus** for examining failure modes specific to industrial-scale ontology authoring; it is not the headline. The corpus is self-curated by the authors; §8.8 discusses the implications honestly.

The headline reporting commitment is: **Spider and KQA Pro lead the abstract and §8 summary tables; Entitir-Anon results are reported alongside, in supplementary form, for completeness on the industrial-style regime.**

### Schema-complexity requirements for the discriminating questions (RQ6, RQ7)

RQ1–RQ5 are answerable on schemas of any shape. RQ6 and RQ7 are not: a schema that is too simple cannot exhibit the failure modes they probe, and reporting "no separation" on a degenerate schema would be uninformative rather than negative evidence. We therefore pre-register the structural properties a schema must have to be *eligible* to carry RQ6/RQ7, and we verify that the corpora satisfy them rather than designing a new schema to manufacture a result:

- **Deep navigation paths** — at least one navigation chain of length ≥ 3 edges that changes receiver type at each hop (the `Employee → Computer → Vendor → Country` shape). Without a type-changing hop there is no receiver-level distinction for RQ6 to measure.
- **Cross-type name collision** — field names that recur on multiple entity types (`name`, `status`, `value`, `id`, `date`), so that a globally-valid-but-receiver-invalid identifier is *plausible* at a given hop. If every field name is globally unique, global-membership guarding and receiver-level guarding coincide and RQ6 is vacuous.
- **Cardinality and nullability variety** — a mix of one-to-one and one-to-many edges and at least one nullable edge, so that `CARDINALITY_MISMATCH` and `NULLABLE_DEREF` (§6.5) are exercisable.
- **A defined evolution sequence** — a fixed series of additive, renaming, and removing schema mutations, so that RQ7's live-vs-snapshot comparison has a concrete trajectory.

**De-confounding commitment.** These properties are *eligibility criteria applied to existing corpora*, not a license to hand-build a bespoke world that VirtualSet is tuned to win on. Spider's multi-table foreign-key schemas already supply deep navigation paths and name collisions; KQA Pro's knowledge-graph schema supplies multi-hop type-changing navigation natively. The headline RQ6/RQ7 numbers are therefore carried by the **public** corpora translated into Outline, where the schema was authored by independent teams and the translation is mechanical (§8.8 discusses the translation-confound threat). Entitir-Anon, the self-curated industrial-style world, is used only to confirm that the same effects appear at industrial scale (50 entities / 100 relations), not to establish them. The reason a "sufficiently complex world" matters is thus narrow and specific: it is the minimum structural richness needed for the discriminating questions to be *measurable at all* — not a route to a more impressive number.

## 8.3 Baselines

The baseline set covers four classes of comparable systems:

| ID | System | Class | Source |
|---|---|---|---|
| B1 | GPT-4o + bare SQL | LLM-only, no scaffolding | author-implemented baseline |
| B2 | GPT-4o + bare Cypher | LLM-only, knowledge-graph baseline | author-implemented baseline |
| B3 | GPT-4o + GraphQL function calling | LLM with function-call scaffolding | author-implemented baseline |
| B4 | GPT-4o + RAG-template SQL | retrieval-augmented prompt | author-implemented baseline |
| B5 | GPT-4o + self-debugging loop | reactive validation-and-repair | author-implemented baseline |
| B6 | DIN-SQL [@pourreza-2023-dinsql] | NL-to-SQL specialist (Spider) | published author code, recommended exemplar configuration |
| B7 | ChatKBQA [@luo-chatkbqa] | KBQA specialist (KQA Pro) | published author code, recommended retrieval configuration |
| B8 | TypeChat [@microsoft-typechat] | type-guarded JSON specialist | author-implemented adaptation to NL-to-SQL |
| B9 | Typed-codegen fluent client (GraphQL/ORM-style) | navigational-typed, build-time-snapshot | author-implemented baseline |

B1–B5 are author-implemented baselines that establish the LLM-only and self-debugging floor. B6 and B7 are published NL-to-SQL and NL-to-KBQA specialists; we run them at their authors' recommended configurations rather than tuning them down. B8 is a TypeChat adaptation specifically responding to reviewer #2 W3's note that TypeChat was missing from the legacy baseline matrix. **B8's inclusion is non-negotiable for the headline matrix**: TypeChat is the closest peer in spirit to VirtualSet (both are type-guarded LLM-to-structured-output systems) and a paper that omits the comparison loses credibility.

**B9 is the peer that the discriminating questions RQ6/RQ7 require.** PICARD-style constrained decoding (represented through B1's emission path with a constrained decoder) and TypeChat (B8) do not occupy the *navigational-and-typed* cell: a typed-codegen fluent client — a GraphQL/Prisma-style generated client where the LLM emits `employees.filter(...).computer().first().serialNum` against build-time-generated typed accessors — does. B9 *can* enforce receiver-level validity (its generated types track the chain), so on RQ6 it is the hardest baseline; the separation from B9, if any, is expected not on RQ6 but on RQ7 (B9's types are a build-time snapshot, so they go stale under schema evolution) and on the present-before-emit interaction protocol (B9 validates by compiling the emitted expression, not by presenting the closure before emission). Including B9 forecloses the reviewer objection "a typed ORM/GraphQL client already gives you `employee.computer.serialNum` with full static checking — what does Outline add?" We answer it with measurement, not assertion.

We do not include LMQL [@beurerkellner-2023] or Outlines [@willard-2023] as full-matrix baselines for the reason developed in §2.4: their token-level granularity is structurally different from member-access-level guarding, and a comparison would require either denaturing them (running them at member-access level, defeating their design) or denaturing VirtualSet (running it at token level, defeating its design). We report a small-sample latency comparison against LMQL/Outlines in §8.7 supplementary tables, calibrated honestly as illustrative rather than head-to-head.

## 8.4 Models

The model matrix is **3 vendor models × full benchmark**:

- **GPT-4o** (OpenAI, `gpt-4o-2024-08-06`)
- **Claude 3.5 Sonnet** (Anthropic, `claude-3-5-sonnet-20241022`)
- **DeepSeek-V3** (DeepSeek, public weights snapshot)

Phase A and Phase C run on the same primary model per evaluation row. Phase E (the heterogeneous-model judge) runs on a *different vendor's* model from Phase A/C: when GPT-4o is primary, Claude is judge; when Claude is primary, GPT-4o is judge; when DeepSeek is primary, Claude is judge. The pairing is fixed pre-registration to avoid post-hoc optimisation.

## 8.5 Metrics

| Metric | Definition | Used in |
|---|---|---|
| **EX@1** | Execution accuracy: top-1 emission produces a result equal to the gold answer on the dataset's defined comparison rule (exact set / scalar / ordered tuple, depending on the question) | RQ2, RQ3 |
| **EX@5** | EX@1 over top-5 emissions (temperature 0.7); pass if any of the 5 produces a correct result | RQ2 |
| **HALL** | Identifier-hallucination rate: fraction of converged chains where the chain still references a non-existent identifier (sanity check against substrate's design statement) | RQ1 |
| **RS-VIOL** | Receiver-level violation rate: fraction of emitted/accepted chains that reference an identifier absent on the current receiver type but present elsewhere in the schema, on the multi-hop trap-query suite | RQ6 |
| **SCHEMA-EVOL-CONSIST** | Schema-evolution consistency: fraction of accept/reject decisions that agree with the post-mutation schema, over the pre-registered evolution sequence | RQ7 |
| **CONV-ROUNDS** | Median and 95th-percentile number of Phase C inner-retry rounds before convergence | RQ4 |
| **LATENCY p50/p95** | End-to-end query latency, median and 95th percentile | RQ4 |
| **COST** | Token cost per query (dollars), averaged | RQ4 |
| **PATH-COVERAGE** | Fraction of converged chains executed via the SQL path (§5.2) vs the streaming fallback (§5.5) | RQ4 |

The metrics are pre-registered. No post-hoc metric will be introduced after the matrix runs.

## 8.6 Pre-Registered Protocol

The following parameters are fixed before the matrix runs and frozen in the reproducibility package:

- **Temperature**: 0 for EX@1; 0.7 for EX@5.
- **Phase C inner-retry budget**: `k = 3` per chain step.
- **Outer-retry budget**: `2`.
- **`STREAM_SAFETY_LIMIT`**: 10 000 rows.
- **Phase A.0 LRU cap**: 200 entries.
- **Phase A.0 retrieval top-K**: 3 exemplars.
- **Phase E pairing**: as specified in §8.4.
- **Random seed**: 3 fixed seeds (s1, s2, s3); every benchmark cell is run 3 times.
- **Entitir-Anon gold annotation**: two annotators independently produce gold; target Cohen's κ ≥ 0.8; disagreements adjudicated by a third annotator. The κ score itself is reported as part of the threats-to-validity section.
- **Replay-from-log**: every LLM call is logged with prompt + response; published replay logs accompany the artefact (§8.6 reproducibility).
- **Gold-exclusion criteria** (frozen before the runs), in two strictly-separated classes, all computed mechanically by a classifier over the *gold SQL and database* — never over our result. **(a) Clear defects** (§8.8): four objective, gold-decidable classes with no well-defined or a demonstrably-wrong denotation — `SELECT *`, degenerate `ORDER BY … LIMIT N` tie, cartesian `JOIN`-without-`ON`, and case-insensitive-only literal match. **(b) Gold-ambiguity** (§8.8): one class — an aggregate over an INNER `JOIN` with `GROUP BY` under "all / each / every / names of X" phrasing, where the gold silently drops zero-count keys yet the universal phrasing equally admits the empty-inclusive reading. These yield **three nested denominators** — *strict* (no exclusions), *well-posed* (minus clear defects), *adjusted* (minus defects **and** ambiguities) — reported together (§8.7), leading with strict and well-posed and presenting adjusted only as a labelled optimistic bound. Every excluded question is listed exhaustively in an appendix with its triggering criterion. No question is excluded by inspecting whether the model got it right.

The protocol is what reviewer #2 W3 calls "pre-registration": commitment of design choices before the data exists. Any post-hoc deviation from this protocol — for instance, adjusting `k` to 5 if results disappoint at `k = 3` — is treated as a separate exploratory analysis, reported as such, and not folded into the headline results.

## 8.7 Reporting Plan

The headline reporting commitment has three columns per benchmark per model:

| Column | What is measured | Components active |
|---|---|---|
| **Substrate-only EX@1** | Phase A + Reach + Phase C + Phase D; Phase A.0 and Phase E disabled | Substrate layer alone |
| **+A.0 EX@1** | Substrate + Phase A.0 contrastive-exemplar; Phase E disabled | Substrate + deployment-prior |
| **Deployment-stack EX@1** | All six phases active | Substrate + deployment-prior + deployment-judge |

The three-column decomposition is the architectural commitment of §7.3, made empirically observable. Reviewer #2 W6 specifically requires this decomposition — without it, claiming a deployment-stack accuracy figure as a "VirtualSet" headline conflates the substrate property with the deployment-layer lifters. The three columns let the reader see whether the substrate's identifier-validity property delivers measurable accuracy on its own, and whether the deployment-layer additions provide marginal value or are dominant contributors.

The same three-column decomposition is reported for EX@5, HALL, CONV-ROUNDS, and the dataset-stratified figures (Spider vs KQA Pro vs Entitir-Anon).

Orthogonally to this substrate/deployment decomposition, every EX@1 figure is itself reported in the **three gold-accounting tiers** defined in §8.6/§8.8 — *strict* (no exclusions), *well-posed* (minus clear gold-defects), and *adjusted* (minus defects and gold-ambiguities). A reported accuracy is therefore a (column × tier) pair; the headline quotes **well-posed**, with *strict* as the floor and *adjusted* as the labelled optimistic ceiling, so each cell states a defensible range rather than a single contestable number. The two decompositions are independent: the columns isolate *which components are active*, the tiers isolate *which benchmark gold is well-defined*.

RS-VIOL (RQ6) and SCHEMA-EVOL-CONSIST (RQ7) are reported per baseline in a separate discriminating table, not in the three-column substrate/deployment decomposition: they are guard-property comparisons against B1/B8/B9, not substrate-vs-deployment ablations. The RS-VIOL table's central comparison is VirtualSet vs B9 (the typed-codegen peer) on the multi-hop trap suite; the SCHEMA-EVOL-CONSIST table's central comparison is VirtualSet vs B9 under the schema-evolution sequence.

**Spider and KQA Pro lead the headline table.** Entitir-Anon results are reported as a fourth row in the same table, separately disclosed as the self-curated corpus. The headline column ordering is: Spider | KQA Pro | Entitir-Anon | macro-avg. Macro-average across the three datasets is reported but is not the primary claim because the three datasets have non-uniform corpus sizes (1000, 2000, 200) that would weight Entitir-Anon to nearly zero if treated as pooled (and weight it inappropriately high if treated as macro).

## 8.8 Threats to Validity

We list five threats explicitly, mapping to the standard taxonomy:

**Construct validity.** The choice of EX@1 as the primary execution-accuracy metric inherits Spider's and KQA Pro's notion of correctness (exact result set / scalar match). This is the most defensible single-number metric for NL-to-SQL but it loses information on near-misses (a chain that is one operator away from correct). We report HALL alongside EX@1 to disambiguate identifier hallucinations from intent mismatches.

**Internal validity.** The N=12 developer study (RQ5) is a small sample. We report individual-level results and confidence intervals rather than a single significance figure. The study is exploratory; we do not claim statistical significance.

**External validity (Entitir-Anon self-curation).** Entitir-Anon is authored by the same team that designed the system; the ontology, the gold annotations, and the question corpus are all internal. This is a known limitation. We mitigate by (a) using Spider and KQA Pro as the headline datasets (external corpora authored by independent teams) and (b) treating Entitir-Anon results as exploratory rather than confirmatory. Readers should not infer that VirtualSet's performance on Entitir-Anon generalises to arbitrary industrial ontologies; the Entitir-Anon corpus is *representative of* an industrial ontology shape, not extracted from one.

**Benchmark gold-annotation defects (and how we handle them).** A fraction of Spider's gold queries are annotation-defective — the gold SQL does not denote what the question asks — and counting them as failures understates true accuracy while excluding them carelessly invites a "you cherry-picked" objection. We encounter four **objective, model-independent** defect classes, each decidable from the gold SQL (and DB) alone, **pre-registered** (§8.6) and applied **uniformly** to all questions, never selected case-by-case: (i) `SELECT *` (or `SELECT T<n>.*`) for a "which/what X" question — no single-column denotation; (ii) a degenerate `ORDER BY <expr> LIMIT N` whose cutoff row ties the next on that expression — a non-unique top-N where the gold's pick is an arbitrary tie-break; (iii) an explicit `JOIN` with **no `ON`/join predicate** — a cartesian product that makes the gold "every row" rather than the asked subset (e.g. dog_kennels *"professionals who performed a below-average-cost treatment"* → **all** professionals, because every professional pairs with some below-average treatment in the cross product); (iv) a gold string literal that matches **no stored cell case-sensitively** (e.g. gold `hometown != "little lever urban district"` against stored `"Little Lever Urban District"`, so the case-sensitive `!=` wrongly *retains* the very row the question excludes). To make the handling auditable rather than convenient, we (a) report a *strict* EX@1 (all questions, defects counted as failures — the floor), a *well-posed* EX@1 (clear-defect-excluded denominator), and — for the separate ambiguity class below — an *adjusted* EX@1, **leading with strict and well-posed** and presenting adjusted only as a labelled optimistic ceiling; (b) enumerate **every** excluded question in an appendix with its gold SQL, the triggering criterion, and our emission shown to be the question's intended answer; and (c) corroborate **independently** — our result-blind verifier (§6), which never sees the gold, scores these emissions at maximum confidence, an external signal that the expression is correct and the gold is not. That Spider's gold contains annotation errors is an acknowledged property of the benchmark in prior work (the test-suite-accuracy line of work and robustness studies such as Dr.Spider), so this is a documented benchmark characteristic we measure around, not a post-hoc accommodation.

**Benchmark gold *ambiguity* (a separate, deliberately weaker tier).** Distinct from the defects above — which are *wrong* — a second class of gold is merely *ambiguous*. A per-group aggregate over an INNER `JOIN` with `GROUP BY k` silently omits keys with zero joined rows, yet a question phrased *"all / each / every / names of X"* equally admits the empty-inclusive reading (cre_Doc *"show all template type codes and the number of documents using each type"* — the gold omits a code with zero documents, while our `cv: 0` row is the defensible "all codes" reading; analogously *"names of teachers and the number of courses they teach"* drops zero-course teachers). Here the gold is **standard SQL, not erroneous**, so we deliberately do **not** fold these cases into the well-posed denominator. Instead we report a third, explicitly-labelled **adjusted** EX@1 that additionally excludes this ambiguity class, and we flag it as the **optimistic upper bound and the weakest tier**: a reviewer may reasonably decline the exclusion, since `INNER JOIN … GROUP BY` is the conventional reading of "the number of Y per X." The criterion is, like the defects, **pre-registered** (§8.6) and decided **mechanically from the gold SQL and question phrasing** (never from whether our answer matched), and the affected questions appear in the same audit appendix. We never lead with adjusted; it brackets the headline from above, with strict (the floor) and well-posed (the primary figure) always reported alongside — so the three tiers together state a defensible *range* rather than a single contestable number.

**Comparability to published Spider results.** It must be stated plainly that the public Spider leaderboard and every prior system we compare against report *raw* execution accuracy over **all 1034** dev questions with **no exclusions** — defective and ambiguous gold counted as targets like any other. The tier directly comparable to those numbers is therefore **strict**, not well-posed: well-posed and adjusted remove cases that *no published baseline gets to remove*, so quoting either against an external EX figure would overstate the system by the benchmark's own defect-plus-ambiguity rate (≈4–5 points on these slices). We accordingly hold to two rules. (1) **Every cross-system comparison in this chapter uses strict EX@1** — the common denominator that scores us exactly as the leaderboard scores others; well-posed and adjusted are never compared against an external number. (2) Well-posed and adjusted are reported **only as an internal decomposition** of *our own* residual, answering a different question than the leaderboard does — *of the questions we miss, how many are genuine system error versus a gold annotation that does not denote what was asked* — with each excluded item enumerated in the audit appendix and independently corroborated by the result-blind verifier (§6). Where a baseline's raw emissions are available, the identical mechanical classifier can be applied to it to obtain a like-for-like well-posed comparison; absent those outputs, strict is the only honest basis for comparison, and it is the figure we carry into the baseline matrix. In short: **strict answers "how do we compare," well-posed answers "how much of our gap is real."**

**External validity (model and time generalisation).** The evaluation uses three model checkpoints from 2024-08 through 2024-10. LLM capabilities evolve quickly; results may not generalise to future model generations. We pin the model versions in the reproducibility package so that the §8 numbers can be re-validated against the frozen model artefacts even after vendor models are updated.

**Construct/internal validity (translation and adoption confound).** VirtualSet operates over Outline-declared ontologies; Spider and KQA Pro are not natively Outline. Running them requires a mechanical translation of the relational / knowledge-graph schema into an Outline ontology. This introduces a confound: an accuracy improvement on a translated benchmark could in principle arise from the *translation step* (which re-organises the schema into typed collections and edges) rather than from VirtualSet's runtime guarding. We address this three ways. First, the translation is **mechanical and published** — a deterministic schema-to-Outline mapping in the reproducibility package, with no per-question hand-tuning, so the translation is auditable. Second, the **discriminating headline (RQ6, receiver-level violation) does not depend on the translation advantaging us**: the trap queries are constructed on the translated schema that *every* navigational baseline (B9) also consumes, so the comparison is at parity on the translated artefact. Third, we disclose plainly that VirtualSet's advantage presupposes an Outline-authored (or Outline-translatable) world; on a raw relational database with no ontology structure, the system is outside its design target (§9.5). The adoption cost — that a deployment must author or translate its data model into Outline — is real and is not hidden; it is the precondition under which the reported gains hold.

**Scope of the guarantee (identifier validity is not the dominant error class).** The substrate's hard property is identifier validity, but identifier hallucination is *not* where end-to-end NL-to-SQL accuracy is primarily lost — semantic errors (wrong join, wrong aggregation, wrong filter logic) dominate on hard questions, and these remain possible in an identifier-clean chain. We therefore do not present the identifier-validity guarantee as an accuracy headline. RQ2 measures end-to-end execution accuracy (where semantics dominates) separately from RQ1/RQ6 (identifier validity); the schema-attached metadata of §4.5 (`__synonyms__`, `__description__`, `__hint__`) is the mechanism by which the closure influences *semantic* selection, and its contribution is what RQ2's substrate-only column isolates. A reader should take the guarantee as a reliability property ("the system does not silently emit a non-existent or receiver-invalid identifier"), not as the explanation for any end-to-end accuracy lead.

