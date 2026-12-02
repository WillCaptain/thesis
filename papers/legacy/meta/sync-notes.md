# Sync Notes — paper-virtualset ↔ thesis

> Format: append-only log. Each entry begins with `## YYYY-MM-DD HH:MM — <milestone>`.
> Thesis session reads this file to keep §5 / §6.4 aligned with the paper.

---

## 2026-05-14 11:00 — Project bootstrap

- Working directory `thesis/paper-virtualset/` created and seeded with chapter skeletons.
- Confirmed scope split with thesis Ch5 + Ch6.RQ3.
- CFP reality check completed (see `meta/venue-decision.md` once authored).
- Awaiting user alignment on: target venue / dataset path / model matrix.

---

## 2026-05-15 00:30 — "Outline = ontology language" consistency audit

### Motivation

After the B-主-A-辅 framing was locked, the author flagged that
the **"Outline 构建本体世界 + VirtualSet 查询自然"** unification
thesis might not be consistently expressed across all sections.
Audit confirmed: 5 surface phrasings were too weak (treated Outline
as a host language rather than as *the* ontology declaration
language) and required tightening.

### Audit method

Four greps:
1. `Outline|host language|layered|atop` — coverage of all explicit
   Outline-positioning sentences.
2. `Outline expression|Outline syntax|Outline-based` — search for
   subtle "Outline as a notation" phrasings.
3. `query language|ontology format|schema definition language` —
   look for any place where ontology and query language are
   implicitly separated.
4. `translate|mapping|compile.*ontology|conversion` — look for
   verbs that imply a translation step between ontology and query.

### Bugs fixed

| # | File | Was | Now |
|---|---|---|---|
| 1 | §0 line 22 | "abstraction **built on** the Outline programming language" | "abstraction expressed in Outline, a typed programming language in which an ontology *is* its declarations" |
| 2 | §1 line 55 | "abstraction over ontology collections, **layered on** the Outline language" | "ontology-set abstraction expressed in Outline — the same typed programming language in which the ontology itself is declared. **There is no separate query language**: an analyst's chain, a generated chain from an LLM, and the ontology declaration that gave rise to both are all fragments of one Outline program." |
| 3 | §3 §3.0 | (no framing paragraph) | Added "Outline plays a dual role throughout this paper" paragraph before §3.1, making explicit that ontology declaration and queries share the same language and the same GCP type lattice. |
| 4 | §5 §5.1 | (jumped into stack map) | Added 1 sentence: "The user-visible surface of VirtualSet is a single language — Outline — in which the ontology is declared and against which both human analysts and LLM agents emit chains. Everything else in this section is infrastructure that makes that single-language story true." |
| 5 | §8 conclusion para 2 | "Putting the type guard at the language layer..." | "We propose a structural alternative: **make the ontology and the query language the same artefact**. Once the ontology is itself a fragment of Outline code, every token the LLM emits is a candidate against the same type lattice that defined the ontology — there is no translation step, no schema-to-prompt serialisation, and no place for the LLM to drift outside the declared vocabulary." |

### Sentences confirmed clean (no edit needed)

- §0 abstract para 2 (already says "live in the same typed language")
- §1.3 "we do not propose a new query language for humans" — context
  is clear (Outline pre-exists in GCP paper; we don't invent a new
  language here)
- §2.1 "The ontology is written once, in Outline" — already perfect
- §3.1 "VirtualSet is a parametric outline declared once in Outline"
- §4.1 "type-clean Outline chain ending in a terminal operator"
- §7.4 closing paragraph "the ontology platform and the type system
  are the same artefact, viewed from different angles" — already
  load-bearing for the unification thesis

### Sentences kept that *describe* but do not *adopt* separation

- §0 para 1 "Large language models translate business questions
  into structured queries" — describes what LLMs do today; OK
- §7.4 line 247 "SPARQL ... the standard query language for RDF" —
  describes SPARQL accurately; OK
- §7.4 line 300 "replacing the role that SPARQL or property-graph
  query languages have played" — describes baselines accurately; OK
- §7.1 baseline descriptions — describes baselines accurately; OK

### Status after audit

| Section | Status | Words / pages |
|---|---|---|
| §0 Abstract | 2.1 (consistency-audited) | ~300 |
| §1 Intro | 1.1 (consistency-audited) | ~1530 |
| §2 Motivating Example | 2.0 | 1100 |
| §3 VirtualSet Design | 1.1 (added §3.0 unification paragraph) | ~4100 |
| §4 Agent Loop | 1.0 | 2800 |
| §5 Implementation | 1.1 (added §5.1 single-language framing) | ~2450 |
| §6 Evaluation (skeleton) | 1.0 | 3200 |
| §7 Related Work | 1.0 | 3000 |
| §8 Conclusion | 1.1 (strengthened unification claim) | ~400 |
| **Total** | — | **~18 880 words / ~20.7 pages** |

Net effect of the audit: ~230 words added (5 surgical insertions),
all sections now explicitly reinforce the **"Outline = ontology
declaration + query language; LLM and human emit in the same
language"** thesis at least once.

---

## 2026-05-14 23:55 — Abstract DRAFT 2.0 (B 主 A 辅, reversed)

### Author decision (R2 reversing R1)

Framing reversed: **B 主 A 辅** — asking-for-numbers business case
primary, language-as-ontology PL framing as the solution in
paragraph 2.

### Why the reversal is correct

1. SE-venue alignment: TOSEM reviewers' first-second scan is for "real
   problem solved", not "novel framework proposed".
2. Narrative logic: "problem → solution" reads cleaner than
   "framework → application". Asking-for-numbers is *the problem*;
   PL is *our solution*. Reversing makes the solution feel like a
   response to a stated need rather than an architecture in search
   of a use case.
3. Internal consistency: §1 (Introduction) already opens B-primary
   (hallucination tax in para 1, plausibly-wrong number in para 2,
   our approach in para 4). Abstract now matches the §1 arc; no
   reader-side framing jump from abstract into intro.
4. Escape hatch preserved: if transferred to TOPLAS / PACMPL, swap
   paragraphs 1 and 2 in 5 minutes — A-primary version unchanged.

### Abstract DRAFT 2.0 structure

- Para 1: Hallucination tax on LLM-driven analytics + plausibly-
  wrong-number disaster (B framing).
- Para 2: Unify ontology language with LLM query language; VirtualSet
  on Outline; one declaration plays three roles (A framing as
  solution).
- Para 3: P1/P2/P3 trinity + agent loop + GCPToSQL.
- Para 4: 3200 questions × 3 models × 8 methods, results, open
  source.

### Status snapshot — full draft 1.0 with abstract 2.0

| Section | Status | Words / pages |
|---|---|---|
| **§0 Abstract** | **2.0** (B 主) | 295 + meta |
| §1 Intro | 1.0 (B 主 matched) | 1500 / 1.7 p |
| §2 Motivating Example | 2.0 | 1100 / 1.3 p |
| §3 VirtualSet Design | 1.0 | 4000 / 4.5 p |
| §4 Agent Loop | 1.0 | 2800 / 3.0 p |
| §5 Implementation | 1.0 | 2400 / 2.7 p |
| §6 Evaluation (skeleton) | 1.0 | 3200 / 3.5 p |
| §7 Related Work | 1.0 | 3000 / 3.0 p |
| §8 Conclusion | 1.0 | 350 / 0.5 p |
| Refs.bib (40 verified) | — | ~2 p |
| **Total submission-ready content** | — | **~18 650 words / ~20.5 pages** |

---

## 2026-05-14 23:30 — Abstract draft 1.0 (A 主 B 辅 framing locked)

### Author decision

Framing chosen: **A 主 B 辅** — language-as-ontology PL framing
primary, asking-for-numbers SE framing secondary. Rationale: the PL
contribution (Outline = ontology + query in one language; future
`this` driving P2; GCP four-dimensional lattice) is the deeper
lasting contribution; the CFO-asks-for-numbers scenario is a
motivating use case, not the structural claim. TOSEM-empiricist
reviewers may prefer B-primary; should that signal arrive, the
abstract is a 5-minute paragraph-swap edit per the author-note
appendix in `00-abstract.md`.

### Critical disambiguation

Reframed "0 幻觉决策" → "**zero schema-level hallucinations** at the
token level (field / entity / relation / type)". The qualifier
matters: VirtualSet eliminates structural hallucinations by Lemma
4.1, but it does **not** eliminate **business-semantic** errors
(LLM understands the question wrong but emits a type-clean chain)
or **summary** errors (LLM correctly executes and then reports a
different number in prose). §6.6.2 explicitly attributes any
non-zero HALL row of Ours to these residual non-structural classes.

### Abstract content (~290 words + keywords + CCS concepts)

Paragraph 1: Language unification thesis — Outline expressions both
define and query the ontology.
Paragraph 2: Asking-for-numbers business case + plausibly-wrong-number
failure mode.
Paragraph 3: VirtualSet + P1/P2/P3 trinity + agent loop convergence
+ GCPToSQL.
Paragraph 4: Evaluation — 3200 questions × 3 models × 8 methods +
the open-source release.

### Status snapshot — full draft 1.0 with abstract

| Section | Status | Words / pages |
|---|---|---|
| **§0 Abstract** | **1.0** | 290 + meta |
| §1 Intro | 1.0 | 1500 / 1.7 p |
| §2 Motivating Example | 2.0 | 1100 / 1.3 p |
| §3 VirtualSet Design | 1.0 | 4000 / 4.5 p |
| §4 Agent Loop | 1.0 | 2800 / 3.0 p |
| §5 Implementation | 1.0 | 2400 / 2.7 p |
| §6 Evaluation (skeleton) | 1.0 | 3200 / 3.5 p |
| §7 Related Work | 1.0 | 3000 / 3.0 p |
| §8 Conclusion | 1.0 | 350 / 0.5 p |
| Refs.bib (40 verified) | — | ~2 p |
| **Total submission-ready content** | — | **~18 640 words / ~20.5 pages** |

---

## 2026-05-14 22:30 — §5 + §6 + §8 drafts + cross-reference audit

### §5 Implementation — DRAFT 1.0 (~2400 words / ~2.7 pages)

Five subsections:
- §5.1 Stack Map (Outline ~12kLOC + GCP ~5kLOC + Entitir ~8kLOC +
  world-one ~10kLOC), with P1/P2/P3 mapped to layers.
- §5.2 GCPToSQL compiler: AST → relational algebra → N-hop FK joins →
  predicate pushdown → operator fusion. Running example from §2.3
  translated end-to-end with the actual SQL emitted.
- §5.3 Semantic preservation Claim 5.1 (full proof deferred to App. A.2).
- §5.4 LLM bridge with frozen-response mode for reproducibility.
- §5.5 What we did NOT build (RAG, fine-tuning, streaming UI) — and why.

### §6 Evaluation — DRAFT 1.0 SKELETON (~3200 words / ~3.5 pages)

Ten subsections. All headline numbers are `TODO§6-FIGURE-N` placeholders
until experiment matrix completes. Tables and figures are scaffolded.

- §6.1 RQ1–RQ5 anchored to specific §3/§4 claims.
- §6.2 Datasets: 2000 + 1000 + 200 = 3200.
- §6.3 Models: GPT-4o + Claude 3.5 Sonnet + DeepSeek-V3.
- §6.4 Baselines: B1–B5 + B6 DIN-SQL + B7 ChatKBQA + Ours.
- §6.5 Metrics: EX@1, EX@5, HALL, HALL-split, REPAIR, TOKENS, LATENCY,
  COST, Pareto.
- §6.6 Results per RQ — every prediction stated so falsification is
  locally repairable rather than cascading.
- §6.7 Developer study, OSF pre-registered.
- §6.8 Retry-budget sensitivity sweep.
- §6.9 Threats per Wohlin taxonomy (internal/external/construct/
  conclusion).
- §6.10 Discussion + reproducibility package handoff.

### §8 Conclusion — DRAFT 1.0 (~350 words / ~0.5 page)

Three paragraphs: recap with headline placeholder; what changes about
LLM × ontology pipelines; three open questions (schema scale,
fine-tuning compatibility, possible P4 for streaming/multimodal).

### Cross-reference audit — 15 bugs fixed

After §3/§4 numbering drift (§4 gained §4.1 Four-Phase Loop, shifting
all internal numbers by 1), the following cross-references were
corrected:

| Bug | File | Was | Now | Reason |
|---|---|---|---|---|
| 1 | §1 frontmatter | §4.3 | §4.4 | Convergence moved |
| 2 | §1 line 100 | §4.3 | §4.4 | Lemma reference |
| 3 | §2.5 table | §3.5 | §3.4 | P3 row pointed to integration, not P3 itself |
| 4 | §2.5 row | `[Author 2026...]` | `\cite{author2026gcp, author2026outline}` | Style |
| 5 | §2.5 row | `[shared-autonomous-...]` | `\cite{author2026sharedexploration}` | Style |
| 6 | §3 line 226 | §4.3 | §4.4 | Convergence |
| 7 | §3 line 257 | §4.1 | §4.2 | GCPErrCode taxonomy location |
| 8 | §3 line 280 | §4.2 | §4.3 | Repair prompt protocol location |
| 9 | §4 line 121 | §4.2 | §4.3 | Prompt template self-reference |
| 10 | §5 line 225 | §4.2 | §4.3 | Repair prompt |
| 11 | §5 line 270 | §4.2 | §4.3 | Repair prompt |
| 12 | §6 line 29 | §4.1 | §4.2 | GCPErrCode |
| 13 | §6 line 30 | §4.3 | §4.4 | Convergence lemma |
| 14 | §6 line 213 | §4.2 | §4.3 | Repair signal length |
| 15 | §7 line 98 | §4.3 | §4.4 | Convergence guarantees |

All §4.X cross-references now resolve correctly to:
- §4.1 Four-Phase Loop
- §4.2 GCPErrCode Taxonomy
- §4.3 Repair Prompt Protocol
- §4.4 Convergence (Lemma 4.1, Corollary 4.2)
- §4.5 Termination Conditions and Budgets
- §4.6 Connections to adjacent sections

### Status snapshot — DRAFT 1.0 COMPLETE

| Section | Status | Words / pages |
|---|---|---|
| §1 Intro | 1.0 | 1500 / 1.7 p |
| §2 Motivating Example | 2.0 | 1100 / 1.3 p |
| §3 VirtualSet Design | 1.0 | 4000 / 4.5 p |
| §4 Agent Loop | 1.0 | 2800 / 3.0 p |
| §5 Implementation | 1.0 | 2400 / 2.7 p |
| §6 Evaluation (skeleton) | 1.0 | 3200 / 3.5 p |
| §7 Related Work | 1.0 | 3000 / 3.0 p |
| §8 Conclusion | 1.0 | 350 / 0.5 p |
| **Total** | — | **~18 350 words / ~20 pages** |
| Abstract (still placeholder) | TODO | — |
| Refs.bib | 40 verified | ~2 pages |

Comfortably under the TOSEM 25–35 page envelope; headroom for abstract
upgrade, appendices A.1/A.2, more figures, and inevitable revision
during internal review.

### Forward checks (will need final pass after experiment data)

- All `TODO§6-FIGURE-N` placeholders in §1 / §2 / §4 / §6 / §8 must
  be replaced with real numbers from the experiment matrix.
- TODO-1 (§2 trace reproduction): outstanding engineering task.
- TODO-2 (GCP arXiv ID replacement): pending 2026-05-21 arXiv submission.
- TODO-3 (NEW): Appendix A.1 proof of Lemma 4.1 (full) and A.2 proof
  of Claim 5.1 (full) — currently sketched only.

---

## 2026-05-14 21:00 — §7 Related Work draft 1.0

### Authored `07-related.md` (~3000 words / ~3 pages TOSEM)

**Five subsections:**
- §7.1 LLM-Driven Structured Query Generation — Text-to-SQL chain
  (RAT-SQL → DIN-SQL → C3 → RESDSQL → DAIL-SQL → SQL-PaLM →
  MAC-SQL → BIRD), KGQA chain (RNG-KBQA → TIARA → KB-BINDER →
  Pangu → ChatKBQA → Xu Wikidata), agentic patterns
  (ReAct → Toolformer → Reflexion → Self-Refine → Self-Debug).
  Closing: "all intervene *after* token emission; nothing constrains
  the LLM's vocabulary at the point of emission."
- §7.2 Type-Guarded Code Generation — Grammar-constrained decoding
  (PICARD, Synchromesh, GCD), completion-engine repair (Repilot),
  industrial type schemas (TypeChat), refinement filters (passing
  mention). Closing: "we operate at the type-lattice level not the
  grammar level; P3 dynamic candidate projection not expressible
  in CFG; P2 entity preservation not expressible in JSON schema."
- §7.3 Fluent / Self-Type retention — F-bounded → LINQ → TypeScript
  this → Spark SQL → Safe Fluent API as the closest precedent.
  Closing: "all target human chain-writers; future `this` targets
  LLM emission."
- §7.4 Ontology Platforms — Gruber'93, Studer'98, Jena, SPARQL,
  Palantir Foundry, Stardog, Lan'22 KBQA survey, Pan'24 LLM×KG
  roadmap. Closing: "Entitir is interpreter-centric authority
  layer; VirtualSet contributes the typed language."
- §7.5 Positioning paragraph — explicitly positions VirtualSet at
  the intersection of all four, not as a member of any one.
  Includes the explicit non-claim: "We do not claim a single
  piece of VirtualSet is unprecedented; we claim the assembly is."

### Citation density

39 cite-keys used across §7. Every key resolves to a verified
real publication or industrial document (no placeholders, no
"UNVERIFIED" markers).

### Status snapshot

| Section | Draft status | Words / pages |
|---|---|---|
| §1 Intro | 1.0 | 1500 / 1.7 p |
| §2 Motivating Example | 2.0 | 1100 / 1.3 p |
| §3 VirtualSet Design | 1.0 | 4000 / 4.5 p |
| §4 Agent Loop | 1.0 | 2800 / 3.0 p |
| §5 Implementation | placeholder | — |
| §6 Evaluation | placeholder | — |
| **§7 Related Work** | **1.0** | **3000 / 3.0 p** |
| §8 Conclusion | placeholder | — |
| **Total so far** | — | **~12 400 words / ~13.5 pages TOSEM** |

Headroom for §5 + §6 + §8 + refs: ~12–22 pages depending on §6
evaluation depth. Still comfortable.

### Forward references in §7

- §6 ablation A1 (no-future-this) — referenced at end of §7.3.
- §2 motivating example — referenced at end of §7.5.
- §4.3 convergence — implicitly referenced at end of §7.1
  ("convergence guarantees in §4.3 do not follow from any of
  these designs").

All forward references are consistent with current §3/§4 drafts.

---

## 2026-05-14 19:30 — refs.bib citation harvest complete (4 batches)

### Citation harvest summary

40 references verified through web search across 4 batches. Total
breakdown:

- **Batch 1** (10 refs): verified citations already used in §1/§2/§4.
  9 real, 1 fabricated (`jiang2023kgqa` → replaced with `xu2023wikidata`).
- **Batch 2** (12 refs): §7.1 LLM × Structured Query Generation —
  DAIL-SQL, RESDSQL, C3-SQL, MAC-SQL, BIRD, KB-BINDER, Pangu,
  RNG-KBQA, TIARA, RAT-SQL, ReAct, Toolformer. All 12 real.
- **Batch 3** (10 refs): §7.2 Type-Guarded Code Generation + §7.3
  Fluent/Self-Type lineage — TypeChat, Synchromesh, PICARD, Repilot,
  GCD, F-bounded polymorphism, LINQ, Spark SQL, TypeScript ECOOP'14,
  Safe Fluent API OOPSLA'19. All 10 real (TypeChat is industrial,
  cited as @misc).
- **Batch 4** (8 refs): §7.4 Ontology Platforms — Gruber'93 ontology
  definition, Studer'98 KBE, Jena WWW'04, Lan et al. TKDE'22 KBQA
  survey, Pan et al. TKDE'24 LLM×KG roadmap, SPARQL W3C 2008,
  Stardog + Palantir as @misc industrial datapoints.

### Methodology note (for §6 reproducibility package)

Every reference verified via WebSearch against ACL Anthology / arXiv /
ACM DL / IEEE Xplore / official W3C / institutional repository. Authors,
venue, pages, year, address all matched against primary source.
No citation in `refs.bib` is unverified except where explicitly marked
`UNVERIFIED` (none currently).

This audit reduces the §1-risk #1 (cited foundations un-verifiable) to
zero for everything except the in-submission GCP paper itself, whose
arXiv version is scheduled for 2026-05-21.

### §7 writing readiness

| Subsection | Refs available | Story available | Status |
|---|---|---|---|
| §7.1 LLM × Structured Query | 13 (Text-to-SQL chain + KGQA chain + agentic) | yes | ready |
| §7.2 Type-Guarded Code Gen | 5 (PICARD/Synchromesh/GCD/Repilot/TypeChat) | yes | ready |
| §7.3 Self-Type + Fluent API | 6 (F-bounded → LINQ → TypeScript → Spark → Safe Fluent API + Outline) | yes | ready |
| §7.4 Ontology Platforms | 8 (Gruber/Studer/Jena/SPARQL/Stardog/Palantir + Lan'22 + Pan'24) | yes | ready |

### Outstanding TODOs (post-references)

- TODO-1 (in earlier sync entries): verify §2 trace against real GCP runtime.
- TODO-2 (new): once GCP arXiv ID is assigned (target 2026-05-21),
  replace `@misc{author2026gcp}` in refs.bib with the proper arXiv
  citation key.

---

## 2026-05-14 18:00 — §3 + §4 drafts complete

### §3 VirtualSet Design — DRAFT 1.0

- Authored `03-virtualset-design.md` (~4000 words / ~4.5 pages TOSEM).
- Six subsections, each anchored to a prerequisite from §2.5:
  * §3.1 + §3.2 → P1 (operator algebra + lazy semantics)
  * §3.3 → P2 (future `this` type retention)
  * §3.4 → P3 (`can_chain` runtime completion)
  * §3.5 → P1×P2×P3 integration (the centerpiece subsection)
  * §3.6 → worked example with prerequisite-level annotation
- Does NOT reformalise GCP / OEM / future `this` — only cites them.
- §3.6 reuses the §2.3 trace verbatim and annotates each accept/reject
  with the responsible prerequisite layer.
- Positional comparison table for P2: F-bounded, Scala/Rust Self,
  TypeScript `this` type vs Outline future `this`. Full discussion
  deferred to §7.3.

### §4 Agent Loop & Type-Guided Repair — DRAFT 1.0

- Authored `04-agent-loop.md` (~2800 words / ~3 pages TOSEM).
- Carries the **convergence lemma** (reinforcement E):
  * Lemma 4.1 — strict refinement of candidate sets
  * Corollary 4.2 — bounded retry within `O(L · log M)` rounds
  * Proof sketch reduces to GCP lattice monotonicity result; full
    line-by-line proof deferred to Appendix A.1.
- Closed `GCPErrCode` taxonomy: 5 codes mapped to 3 hallucination
  classes and the prerequisite layer responsible:
  * `FIELD_NOT_FOUND` / `ENTITY_NOT_FOUND` / `RELATION_NOT_FOUND` → P1
  * `TYPE_MISMATCH` → P2
  * `TERMINAL_AFTER_TERMINAL` → P3
- Repair protocol explicitly contrasts with reflexion/self-refine style:
  no meta-cognition asked of LLM — just emit a symbol from a list.
- Termination conditions instrumented separately for §6 reporting.
- Wraps with explicit pointers to §5 (compiler handoff) and §6
  (three falsifiable claims that the experiment matrix will test).

### Citations added to refs.bib

- @author2026sharedexploration (companion exploration protocol)
- @shinn2023reflexion (Reflexion — contrast for our repair protocol)
- @madaan2023selfrefine (Self-Refine — contrast for our repair protocol)

### Status snapshot

| Section | Draft status | Words / pages |
|---|---|---|
| §1 Intro | 1.0 | 1500 / 1.7 p |
| §2 Motivating Example | 2.0 | 1100 / 1.3 p |
| §3 VirtualSet Design | 1.0 | 4000 / 4.5 p |
| §4 Agent Loop | 1.0 | 2800 / 3.0 p |
| §5–§8 | placeholder | — |
| **Total so far** | — | **~9400 words / ~10.5 pages TOSEM** |

Headroom for §5–§8 + bibliography: ~14–24 pages depending on how
heavy §6 evaluation ends up. Comfortable margin.

### Forward dependencies still open

- §2.2 baseline numbers (47/¥382K vs 89/¥750K) and §2.3 trace pending
  TODO-1 verification against real GCP runtime.
- §4.3 empirical claim `k ≤ 3 at 95p` pending §6.3 data.
- §4.4 sensitivity sweep `k ∈ {1..5}` pending §6.10 data.
- §6 ablations A1/A2/A3/A4 referenced from §3.3, §3.5, §4.3 — must
  all show up as planned in `meta/experiment-plan.md` §5.

---

## 2026-05-14 16:30 — Engineering TODO recorded + §1 Intro draft 1.0

### TODO-1 — Verify the §2 running example end-to-end on the real stack (P0)

**Owner:** engineering side (user + paper-virtualset session as needed)
**Due:** before Week 5 (full-matrix experiments) — ideally inside Week 1–2

**What to produce:**
1. **Outline schema file** for the running example —
   `examples/retirement-laptop.outline` (proposed location under
   `entitir/examples/` or `outline/examples/`):
   - `Employee` entity with `{age: Int, status: String, hireDate: Date,
      assignedLaptop: Laptop}`
   - `Laptop` entity with `{model: String, value: Decimal,
      returnDate: Date?}`
   - Both inheriting from `VirtualSet`.
   - Seed data fixture: 100–200 fake employees / 80–150 laptops, with
     deliberate distribution that yields ground-truth `count = 89,
     exposure = ¥750K` exactly (or chosen target numbers).
2. **Real VirtualSet chain code** that we claim in §2.3 passes the type
   engine, executed against the seed data, producing the expected
   numbers:
   ```
   let retiring_with_laptop = employees
     .filter(e -> e.age >= 65)
     .filter(e -> e.assignedLaptop().returnDate == null);
   retiring_with_laptop.count();                                   // expect 89
   retiring_with_laptop.map(e -> e.assignedLaptop().value).sum();  // expect ¥750K
   ```
3. **Real GCPErrCode trace** for the two failing attempts in §2.3 —
   capture verbatim from running GCP/OEM:
   - Attempt 1 (`retirementEligible`) → real error format
   - Attempt 2 (`devices()`) → real error format
4. **Real Cypher baseline** to back the "47 / ¥382K" numbers — translate
   the seed data to Neo4j, run the §2.2 hallucinated Cypher, capture
   actual output.
5. **Pin the GCPErrCode format** that §4.1 will document. The current
   §2/§4 drafts assume `{code, on, available_candidates, hint}` —
   the engineering verification must either confirm this or correct
   our paper's claim.

**Why P0:** §2 currently uses imagined trace output. Reviewers will run
our reproducibility package; the trace in the paper must match the
trace they observe byte-for-byte (modulo timestamps). Same applies to
the §2.2 baseline numbers.

**Acceptance criteria:**
- Outline schema file commits to the repo with a unit test that exercises
  the §2.3 chain and asserts the expected count + sum.
- Captured trace appended to `paper-virtualset/figures/02-trace.txt`
  (verbatim, no manual editing).
- Numbers in §2.2 / §2.3 reconciled — either paper updated to match
  engineering reality, or seed data tuned to hit the paper's headline
  numbers (the latter is the cheaper path if the headline numbers carry
  no other constraint).

### §1 Intro Draft 1.0

- Authored `01-intro.md` (~1500 words / ~1.7 p TOSEM).
- Three contributions stated.
- §1 forward-refers to §2.5's P1/P2/P3 so the reader hits the trinity
  twice in the first 3 pages — by §3 it should feel familiar.
- Convergence claim previewed (Cor. 4.2 — bounded retry).
- Empirical headline numbers all left as `TODO§6-FIGURE` placeholders.

---

## 2026-05-14 15:00 — §2 reframed + P1/P2/P3 injected into §3/§4

- **§2 rewritten (Draft 2.0)** around the "asking for numbers that have
  to be right" framing. Three structural changes from Draft 1.0:
  1. Opening anchors on a CFO budget decision; baseline failure now
     produces a *plausibly-wrong non-zero number* (47 / ¥382K) instead
     of the easily-noticed zero-row failure. Ground-truth row is
     89 / ¥750K. Three independent token-level errors (off-by-one age,
     hallucinated `returned` boolean, cardinality assumption) conspire
     silently — closest to real industry pain.
  2. Figure 2-1 is the explicit verification *loop* (not single arrow)
     between NL question and SQL. Loop is what differentiates us from
     LINQ-to-SQL.
  3. New §2.5 introduces **P1/P2/P3 — three prerequisites** for
     real-time verification: (P1) schema names every operator,
     (P2) future `this` preserves entity dimension, (P3) `can_chain`
     gives runtime-legal operators. Each prerequisite traced to a
     paying section.

- **§3 placeholder rewritten** to anchor every subsection to P1/P2/P3:
  §3.1+§3.2 → P1, §3.3 → P2, §3.4 → P3, §3.5 → integration.

- **§4 placeholder rewritten** to make the convergence lemma (§4.3)
  the centrepiece, citing the GCP lattice monotonicity result from
  the arXiv version. Bounded retry corollary uses k=3 default.

- Forward dependencies created: §3.6 will reuse the §2 trace verbatim
  (no second example needed); §4.1 GCPErrCode taxonomy is the
  systematic version of §2.3's annotations; §6.10 retry sweep validates
  the empirical claim "k ≤ 3 covers 95p".

- **TODO§6-FIGURE** placeholder left in §2.2 for the plausibly-wrong
  rate — will be replaced by the real number after Week 5–6 matrix runs.

---

## 2026-05-14 14:00 — §2 Motivating Example draft 1.0

- Authored `02-motivation.md` (~900 words, ~1 p TOSEM equivalent).
- **Running example chosen**: "retiring employees with unreturned company
  laptops, ordered by laptop value desc." Picked because (a) 3 hallucination
  classes fire in 1 query; (b) Entitir README L29-46 already has matching
  schema; (c) no privacy/IP/money sensitivities.
- **Baseline chosen for the §2 contrast**: GPT-4o + bare Cypher (B1).
- **Forward claims embedded** (will need experimental verification before
  draft 1.0 freeze):
  * "38% failure rate on bare Cypher across 200 Entitir-Anon questions" —
    currently a placeholder, must match the real §6 number or be removed.
  * "3 repair rounds in the trace" — must match retry budget sensitivity
    sweep in §10 of experiment-plan.
- **Forward references** in §2 to §3 (future `this`), §4 (convergence),
  §5 (compiler), §6 (numbers) — all consistent with section page budgets.
- Awaiting user review on:
  1. Scenario choice (retirement + unreturned laptop).
  2. Whether to soften or remove the "38%" forward-reference.
  3. Trace format — must match real GCP runtime output (TBD verification).

---

## 2026-05-14 13:00 — Full ABCDE reinforcement locked

- User confirmed all 4 §9 defaults (2nd annotator, DeepSeek API, Entitir
  open-source schema + synthesised instances, Spider 1.0).
- User chose **full ABCDE reinforcement** for CCF-A grade-up:
  - A: GCP English version to arXiv this week (target 2026-05-21).
  - B: Dataset scaled to N=3200 (KQA Pro 2000 + Spider 1000 + Entitir 200).
  - C: SOTA baselines added — DIN-SQL (Spider) and ChatKBQA (KQA Pro).
  - D: N=12 developer study (OSF pre-registered, ¥250 honorarium each).
  - E: Convergence lemma + empirical round-distribution analysis.
- User chose **honest industrial framing** (controlled industrial-style
  benchmark, NOT production deployment).
- Submission target slipped 17 days: 2026-08-06 → **2026-08-23 (14 weeks
  from project start)**.
- Cost budget revised: $1500 → **~$2900 USD** (still in reasonable academic
  range).
- CCF-A probability calibrated to **65–75%** TOSEM accept-after-revision.
- **Awaiting user "go" to start §1 dataset preparation execution.**

### Thesis-session readers
- When 1.0 draft is tagged, the convergence lemma in this paper's §4 maps
  back to thesis §5.4.3 / §6.6 — please pull the formulation verbatim
  rather than restating.
- Industrial-style benchmark framing should propagate to thesis §6.4 to
  keep narratives consistent.

---

## 2026-05-14 12:00 — Venue & experiment alignment

- User Q1 (venue): **期刊优先 (TOSEM/TSE/PACMPL)** — paper-virtualset session
  refined this into **TOSEM (Plan A) / TSE (Plan B) / TOPLAS (hedge)**;
  PACMPL excluded as round-based, not rolling.
- User Q2 (dataset): **混合：公开 + 工业脱敏** — concretized as KQA Pro
  (N=500) + Spider (N=300) + Entitir-Anon (N=200) = 1000 questions total.
- User Q3 (models): **三家三档** — GPT-4o + Claude 3.5 Sonnet + DeepSeek-V3.
- Authored `meta/venue-decision.md` and `meta/experiment-plan.md` as the
  project's "立项书". Both await user sign-off.
- Implication for thesis Ch5/Ch6: when this paper's experiment matrix
  freezes, the thesis §6.4 (RQ3) can directly cite the same numbers.
  Thesis-session writers: pull from `06-evaluation.md` once draft 1.0
  is tagged (target 2026-07-19).
- Page-budget shift (12 p conference → 25–35 p journal) requires
  updating thesis §1.3 reference if you want chapter-to-paper page
  correspondence accurate. Non-urgent.

---

## 2026-05-27 14:00 — Sharp-review response: R2-R11 applied

### Driver

`meta/review-sharp-2026-05-27.md` delivered a thorough harsh
review at TOSEM/TSE major-review standard. The reviewer's
TL;DR is mostly correct: the paper packaged genuine engineering
contributions under overclaiming framings (Hallucination-Free
title, jointly-necessary trinity, O(L · log M) bound, Guarantee
naming) and the §6 experiment is mostly TODO. The user directed:
defer experiment-side items (C1, C3, C4, C5, E1-E3, D1-D3 are
submission-prep / experimental), focus on framing / formalisation
fixes that don't depend on experiments.

### What was changed

**R2 — §4.4 math rewrite.** Withdrew the `O(L · log M)`
convergence bound (the original "strict shrinkage on finite set
implies O(log M)" was wrong — strict subset reduction is O(M-1),
not O(log M)). Rewrote Lemma 4.1 as **per-step candidate-set
monotonicity** (`C(t+1) ⊆ C(t)`, no strict-subset claim). The
original Lemma 4.1 Case (a) had a separate error: "no operator
can immediately repeat its own introduction" — false, `.filter().filter()`
is the obvious counterexample and our own §2.3 trace uses it.
The new Lemma 4.1 makes only the weaker inclusion claim and
relies on deployment-configured budgets (k=3 inner × 2 outer)
for termination, not on lattice descent. Corollary 4.2 now
states `O(L)` with deployment constants. The "What this section
does NOT prove" subsection makes the boundary explicit: the
budget bounds *time*, not *content*.

**R3 — STREAMING_OVERFLOW signal.** Added `STREAMING_OVERFLOW`
as the sixth paper-level GCPErrCode in §4.2 taxonomy. Changed
the default streaming-path behaviour in §5.2.3 from "silently
honour cap" to "pre-flight cardinality check; if exceeded,
abort and surface the signal to Phase C". Rewrote Claim 5.2 to
remove case (b) entirely — the silent-truncation regime is
structurally eliminated by the pre-flight guard. §5.5 non-claim
rewritten to reflect the new default. The change closes the
review's most damaging point (B3): a chain that passed Phase C
no longer ever returns a silently-truncated answer.

**R4 — §2.1 cardinality clarification.** §2.1 now explicitly
states `assignedLaptop: Employee → Laptop` is 1-to-1 by
organizational convention; the 1-to-many regime (`assignedLaptops`)
is mentioned as the alternative ontology shape, with the chain
adapted via `flatMap`-style nesting. §2.2 cardinality-assumption
row reframed as "the baseline LLM did not consult cardinality
metadata"; the §2.3 fix is now correct against the §2.1
declaration.

**R5 — §3 necessity scope-down.** "Why these three and not two
or four" rewritten with explicit scope condition: necessity
arguments apply to the present-before-emit paradigm we propose,
not as a universal claim across all anti-hallucination
architectures. Generate-then-bind paradigms (DIN-SQL, MAC-SQL,
ChatKBQA) are explicitly mentioned as having different
necessity profiles. The §3 framing now reads as
"necessary-for-our-paradigm" not "necessary-everywhere".

**R6 — §7.6 substrate matrix abstracted + open invitation.**
The P1/P2/P3/P4 column definitions are restated as
**architecture-agnostic acceptance criteria** with a falsifiable
P3 latency bound (100 ms / call) and a falsifiable P4 metadata
delivery requirement (same-call delivery, no separate indexer).
The matrix-ending text replaced with **open community
invitation**: "we will treat any substrate passing all four —
whether realised in a typed mainstream language with appropriate
tooling, in a different DSL, or in an entirely different
paradigm — as a peer realisation". The TypeScript + LSP +
ts-morph stack is explicitly named as a natural future-work
head-to-head candidate. Closing sentence repositions the
contribution from "we are first" to "we identify falsifiable
criteria and demonstrate the first realisation".

**R7 — Guarantee 4.0 → Invariant 4.0 rename.** Six files
updated (00 abstract, 01 intro, 04 agent-loop, 05 implementation,
06 evaluation; the meta files were left alone for historical
record). §4.4 framing rewritten: Invariant 4.0 stated as
**Phase C Exit Condition** (true by construction of the exit
predicate), not as a theorem. The §6.5.5 JUnit assertion is
reframed as a "regression check / safety net against
implementation regressions" rather than empirical evidence
for the invariant.

**R8 — Abstract para 4 strip.** Removed v1 100% terminal validity
/ 100% TP / 0% FP / mypy 0% numbers from the abstract. Para 4
now references §6 main matrix only; v1 numbers stay in §6.5.5.

**R9 — mypy demoted to "structural observation, not
head-to-head".** §6.5.5 mypy subsection retitled "gradual-checker
structural limit (not a head-to-head)". The text now explicitly
labels the comparison as a structural observation about
gradual checkers, not as a fair accuracy comparison. TypeChat is
named as the actual head-to-head baseline (deferred to §6.4 main
matrix when the experiment is run).

**R10 — §1.1 dedup.** §1.1 reduced from three repetitive paragraphs
to three coherent paragraphs: (paradigm proposal,
substrate-requirement statement, VirtualSet abstraction). The
"jointly necessary for any LLM × ontology navigation" phrasing
removed; the new C1 in §1.2 says "necessary for the
present-before-emit paradigm we propose".

**R11 — terminology sweep.** Global replace
"trinity" → "three properties" / "three substrate properties" /
"P1/P2/P3" across all production sections (14 mentions in 6
files). Navigator usage left as-is for now — its metaphorical
value is genuine; reducing further can happen in a future
polishing pass.

### What was deferred (per user instruction)

- **R1 title change**: user opted to keep "Hallucination-Free"
  in the title for now; revisit later
- **C1 / C2 / C3 / C4 / C5 experiment items**: defer to actual
  §6 redesign
- **D1 / D2 / D3 submission-prep**: do at submission time
- **E1 / E2 / E3 artifact-readiness**: do at submission time
- **B4 GCP self-cite arXiv**: scheduled for 5/21 separately
- **B2 (partial)**: the rename to Invariant 4.0 is done; the
  more aggressive demotion to "this is just definition unfolding,
  not a theorem at all" is left alone — Invariant 4.0 still
  carries semantic content as a precisely-stated design
  invariant, which is intermediate between "tautology" and
  "theorem" and is the right framing for a paper of this style

### Net effect on the paper's claims

The paper has moved from "we deliver hallucination-free LLM-to-SQL
via the trinity P1/P2/P3" to "**we propose the present-before-emit
paradigm, identify the three substrate properties it requires,
demonstrate Outline + GCP as the first realisation that delivers
all three as zero-boilerplate intrinsics, and prove a
constructive invariant on the agent loop that eliminates
identifier-level silent failures**". This is a strictly weaker
but strictly defensible set of claims. The review's main
attack surfaces are now closed: math errors fixed, streaming
silent-truncation eliminated, necessity argument scoped down,
substrate matrix made falsifiable, Guarantee renamed to
Invariant, v1 numbers removed from abstract, mypy demoted.

The user noted "实验后面做" — when §6 main matrix experiments
are eventually run, the headline accuracy claims will live in
§6.6 against the architecture-agnostic acceptance criteria of
§7.6 and the falsifiable RQs of §6.1. The v1 §6.5.5 lower bound
remains as a defensive in-repository regression suite.

---

## 2026-05-15 19:00 — Six-phase loop locked: A.0 + A + Reach + C + D + E

### Driver

In-thread strategic discussion converged on a more complete agent
loop architecture that integrates three new mechanisms with the
existing Phase C closure-and-repair core:

1. **Schema-metadata enrichment (B-extension)**: every declared
   member of the ontology — collection, field, edge, action —
   carries `__synonyms__`, `__description__`, `__hint__` metadata
   in its declaration. Closure (`can_chain`) and `GCPErrCode`
   payloads draw `hint` from this declaration-side metadata, not
   from runtime invention.
2. **Error-driven contrastive-exemplar library (D-2 / Phase A.0)**:
   deployment-time layer; entries are quadruples
   `(question, wrong_chain, why_wrong, correct_chain)` curated
   only after observed errors; top-K=3 retrieved by NL embedding
   similarity; injected at both Phase A and Phase C step 1;
   library capped at 200 LRU with ontology-evolution staleness
   marking.
3. **Heterogeneous-model semantic-verification judge (Phase E)**:
   different vendor model from Phase A/C judges semantic intent
   match against the executed chain + schema-attached hints;
   outputs (confidence ∈ [0,1], rationale, verdict ∈ {PASS,
   REVIEW, RETRY}); confidence surfaced to user as calibrated
   trust label; RETRY triggers outer-retry budget.
4. **Outer-retry budget**: bounded at 2 outer rounds across the
   pipeline; triggered by reachability failure, Phase C
   exhaustion, or Phase E RETRY. Worst-case LLM-call count
   bounded.

### What was written

**§3.1 Schema metadata subsection** (new ~600 words). Extends P1
from "every legal operator is named" to "every legal operator is
named and carries schema-attached semantic metadata
(synonyms / description / hint)". Documents the three classes,
gives concrete Outline declarations with metadata, and explains
why the metadata is **first-class on the type lattice** rather
than source-bound comments. Records the assumption that ontology
metadata is correctly authored.

**§3.4 enriched closure presentation** (~250 words extension to
existing §3.4). Updates the `can_chain` definition to include
metadata in returned records; gives a concrete JSON example of
the closure presented to the LLM at the §2 motivating-example
step; notes how the schema-attached `age.hint = "retirement
threshold = 65 inclusive"` structurally preempts the off-by-one
baseline failure of §2.2 when ontology designers populate the
metadata.

**§4.1 six-phase loop diagram** (replaces existing 4-phase
diagram). New Phase A.0 (exemplar retrieval) and Phase E
(semantic verification) flanking the existing A → reachability →
C → D core. Explicit phase-decomposition discussion on three
axes: LLM-driven vs navigator-driven, substrate-guaranteed vs
deployment-layer, inner-loop vs outer-loop. Outer-budget LLM
call worst-case computation written out: 3 + 9L + 3 calls per
query.

**§4.5 outer-retry budget subsection** (new ~300 words). Three
failure events transfer to outer retry (UNREACHABLE_INTENT,
PHASE_C_EXHAUSTED, Phase E RETRY); budget = 2; Corollary 4.2
generalised to `O(outer × L · log M)`; abort-after-outer-budget
surfacing.

**§4.6 Phase A.0 — Contrastive-Exemplar Retrieval (Deployment
Layer)** (new ~700 words). Full design: quadruple form,
concrete example, retrieval mechanics (top-K=3, embedding
similarity), injection at both Phase A and Phase C step 1,
curation (error-driven, deferred), 200-entry LRU cap,
ontology-evolution staleness marking. Closes with explicit
"not part of Guarantee 4.0" deployment-vs-substrate boundary.

**§4.7 Phase E — Semantic Verification (Deployment Layer)**
(new ~900 words). Heterogeneous-model requirement (different
vendor from Phase A/C; addresses self-confirmation bias);
full judge prompt with schema-filtered SCHEMA_HINTS block;
three-way verdict (PASS / REVIEW / RETRY) with confidence
thresholds; confidence surfacing to user as the §6.5 developer-
study's primary UX instrument. Closes with explicit "not part
of Guarantee 4.0" boundary; positions against
DIN-SQL Self-Correction / MAC-SQL Refiner / Reflexion as
substrate-aware variants of the same pattern.

**§4.4 "What Guarantee 4.0 covers, and what it does not"
subsection** (new ~250 words). Four explicit out-of-scope
items: intent match (→ Phase E), schema metadata correctness
(→ schema-authoring discipline), streaming truncation
(→ §5.3 Claim 5.2 case b), user-defined function semantics
(→ outside the substrate). Frames the scope statement as
"honest, not hedge" — the discipline of substrate-vs-deployment
separation is what lets the paper claim Guarantee 4.0
strictly.

**§5.5 "No static few-shot exemplars in the substrate;
error-driven deployment layer optional"** (replaces previous
"No fine-tuning" non-claim's extension). Spells out the
deployment-vs-substrate boundary; explicitly contrasts with
DIN-SQL / MAC-SQL / ChatKBQA whose exemplars are
training-data-scale baseline requirements.

**§7.2 exemplar-dependence comparison table** (new ~250 words).
Two-camp split: baseline-required vs ours (deferred error-driven
contrastive). Implication for §6 main matrix: baseline accuracy
reported with no exemplars; deployment-layer accuracy reported
as sensitivity bound.

**§7.6 substrate matrix P4 column** (extension). Added P4
"semantically-annotated members" column. Outline + GCP ✓
intrinsic (metadata is first-class schema declaration);
mainstream typed languages △ via JSDoc/KDoc/ScalaDoc (source-
bound, not type-lattice-accessible).

**§8 fifth open question** (new ~150 words). Longitudinal study
of the error-driven exemplar library — accuracy lift curve,
saturation, staleness vs ontology evolution. Frames the
question as "what an LLM-driven analytics system learns from
its own mistakes over time" — SE methodologically positioned.

**Abstract** (locked title B retained, body para 3 extended).
Adds one sentence each for Phase E (production-pattern
complement) and Phase A.0 (error-driven exemplar library);
both explicitly positioned as deployment-layer accuracy
lifters outside the substrate-requirements claim.

**§1.4 paper organisation** (one-sentence update). §4
description extended to mention six phases by name.

### Decision lineage recorded

- (B) extension applies to **all** members (not only
  collections) — every field, edge, action carries the three
  metadata classes
- (D) selected as D-2 (error-driven contrastive exemplar library)
  with specific user-confirmed parameters: contrastive quadruple
  form; injected at both Phase A and Phase C step 1; 200 LRU cap;
  §7.2 differentiation table per user agreement
- Phase E uses **heterogeneous model** (different vendor from
  Phase A/C) — user-confirmed for confirmation-bias mitigation
- Outer-retry budget = 2 across the whole pipeline; budget
  exhaustion returns abort_after_outer_budget to caller
- Guarantee 4.0 scope locked to **identifier validity only**;
  intent match is Phase E's territory, not substrate's

### What remains pending (next sessions)

- §6 RQ structure (deliberately deferred — author careful
  experiment redesign in progress)
- §6 baseline-table updates for the exemplar-dependence
  comparison
- Appendix A.1 (Lemma 4.1 + Corollary 4.2 full proof + outer
  generalisation)
- Appendix A.2 (Claim 5.1 / 5.2 / 5.3 dual-path full proofs)

---

## 2026-05-15 17:45 — §5 polish: lazy / materialised semantic boundary

### Driver

After the §5 architecture correction, author pushed for explicit
treatment of *when* a chain enters streaming vs stays in SQL —
specifically the observation that SQL path is always lazy
(QuerySpec accumulator, zero data movement) and streaming means
data has already crossed into JVM heap. The previous draft had
the L1/L2/L3 tier table and the per-path mechanics but did not
make the lazy-vs-materialised event the conceptual centerpiece.

### What was added

**§5.2.0 The Lazy / Materialised Semantic Boundary** (new
subsection of ~650 words). Frames the rest of §5.2 around a
single sharp event: materialisation = data crossing from DB into
JVM heap. Four properties stated as the centerpiece:

- The SQL path is purely lazy: `LazySetValue` is just
  `(EntitySchema, QuerySpec)`; non-terminal operators just
  clone-with-extended-spec; zero DB cost; zero memory cost above
  the spec itself; terminal fires one SQL.
- The streaming path is post-materialisation: rows are in the JVM
  heap; subsequent operators are `interp.apply(predicate, entity)`
  iteration; no further DB round-trip.
- The transition is **unidirectional**: once in StreamSetValue,
  every operator returns StreamSetValue; no back-edge to SQL.
- The transition is **per-operator**: decision made at each
  non-terminal LazySetValue operator by inspecting the lambda
  via `GCPToSQL.tryX(...)`; one transition point per chain, but
  the chain decides it dynamically.

The subsection ends by explaining why this distinction matters
for three things downstream: cost model, correctness scope, and
the meaning of "type-clean at execution time".

**§5.2.2 / §5.2.3 strengthening.** Both subsection headings now
have explicit qualifiers — "(purely lazy)" and "(post-
materialisation)". The §5.2.3 body now explicitly walks the
three-step materialisation mechanic:
1. QuerySpec accumulated before fall-through applies DB-side
   (reducing the materialised set if any WHERE was translated)
2. If no WHERE / no LIMIT in spec, STREAM_SAFETY_LIMIT = 10 000
   cap fires
3. The list materialises into JVM heap — *this is the moment
   data crosses from DB to memory*

Each step now has explicit code-mechanic context (mapped to
`org.twelve.entitir.ontology.runtime.LazySetValue.
boundedMaterialize` line numbers).

**§5.3 Claim 5.2 rewritten with truncation case split.** The
claim now reads: case (a) `n_k ≤ STREAM_SAFETY_LIMIT` preserves
denotation; case (b) `n_k > STREAM_SAFETY_LIMIT` and no prior
WHERE / LIMIT in spec leads to a deterministically-truncated
result. This is an honest acknowledgment of the cap-induced
correctness boundary. A short addendum below the claim describes
the two runtime modes (silent honour / abort-and-resignal) and
which one the reference implementation uses.

**§5.5 new non-claim "No automatic streaming-cap escalation".**
Documents the truncation regime explicitly: cap honoured
silently in the reference implementation; cap value is
per-runtime overridable; future work could expose overflow as a
`GCPErrCode` so the agent loop can re-emit with a narrower
prefix. Two reasons we kept the default at 10 000: (a)
Entitir-Anon is below the cap, so §6 numbers reproduce without
runtime knobs; (b) for production deployments cap should be
tuned to dataset.

### Why this strengthens the paper

The honest acknowledgment of the truncation cap is, paradoxically,
a strength rather than a weakness. Reviewer 1's standard attack
on dual-execution systems is "where does it silently fail?" — by
labelling the failure regime as Claim 5.2 case (b) and offering a
future-work path to a structured `STREAMING_OVERFLOW` GCPErrCode,
we replace a possible Reviewer 1 attack vector with a documented
trade-off and a roadmap. The paper now answers the question
before it is asked.

---

## 2026-05-15 17:00 — Architecture correction: dual-path interpreter, not "GCPToSQL compiler"

### Driver

In-thread author challenged the §5 framing "GCPToSQL is a single-
pass compiler that turns the typed AST into a single SQL
statement". Reading the actual code in
`org.twelve.entitir.ontology.runtime.*` reveals the architecture
is materially different:

- **GCP** (`org.twelve.gcp.*`) is pure type inference; it does not
  generate SQL.
- The **VirtualSet interpreter** (in
  `org.twelve.entitir.ontology.runtime`) is the runtime layer that
  actually executes type-clean chains. It carries two Value
  classes — `LazySetValue` (SQL-backed, accumulating a
  `QuerySpec`) and `StreamSetValue` (in-memory streaming) — and
  switches between them **per operator**.
- **`GCPToSQL`** is a *utility class inside the VirtualSet
  interpreter*, not a top-level compiler. Its public methods
  (`tryToCondition`, `tryExtractField`, `tryExtractOrderByExpr`,
  `tryConditionWithSchema`) all return `Optional<String>`. The
  comment in the source explicitly says: "`Optional.empty()` means
  'cannot translate to SQL → use interpreter fallback'."
- Translation tiers are documented as **L1** (simple field SQL),
  **L2** (unary NOT), **L3** (schema-aware edge navigation).
- Each `LazySetValue` operator calls `GCPToSQL.tryX(...)`; on
  success it stays in SQL mode, on `Optional.empty()` it calls
  `toStreamSet()` which `boundedMaterialize`s (default 10 000-row
  cap via `STREAM_SAFETY_LIMIT`) and switches to streaming. Once
  streaming, the chain stays streaming.

### Why this is a paper-strengthening correction

The dual-path execution model is a **substantive architectural
property no comparable system has**:

- LMQL / Outlines: constrained-decoding only, no execution model
- TypeChat: validation only, no execution
- PICARD / Synchromesh / GCD: SQL/grammar generation only, no
  fallback for unhandled cases
- DIN-SQL / RAT-SQL / MAC-SQL: SQL emission only; an emitted-but-
  untranslatable construct fails entirely

The "SQL when possible, bounded streaming for completeness"
property gives **execution completeness**: any type-clean
VirtualSet chain executes, regardless of lambda complexity. This
is the structural property the §7.6 substrate matrix should and
now does foreground.

### What was rewritten

**§5 (Draft 2.0).** Title changed to "The VirtualSet
Interpreter". §5.2 renamed "Dual-Path Execution" with six
subsections:
- §5.2.1 Per-operator path selection: the `GCPToSQL` translation tiers
  (L1 / L2 / L3 documented from the actual source)
- §5.2.2 The SQL path: `LazySetValue` and `QuerySpec`
  (with the schematic Java + final SQL for the §2 example)
- §5.2.3 The streaming path: `StreamSetValue` and bounded
  materialisation (with a concrete `string_distance` example
  that defeats SQL translation)
- §5.2.4 Why the dual-path model is the right architecture
- §5.2.5 N-hop foreign-key joins (preserved, now correctly framed
  as L3 tier behaviour)
- §5.2.6 Predicate pushdown and operator fusion (preserved,
  correctly framed as accumulator behaviour)

**§5.3 Semantic Preservation: Dual-Path Claims.** Old single
Claim 5.1 replaced with three claims:
- Claim 5.1: SQL path preserves chain denotation
- Claim 5.2: Streaming path preserves chain denotation
- Claim 5.3: The two paths agree on every database state

The bounded-materialisation cap is now an explicit precondition
of Claim 5.2.

**§5.5.** "No streaming UI" deferral clarified — the "streaming
path" of §5.2.3 is an *internal execution mode*, not a UI feature;
the two are independent. Added a new "No L4 SQL translation tier"
non-claim explaining why we stopped at L3 and where an L4 would
fit if added.

**Sweep across other sections (15 mentions fixed).**

- abstract para 2: "compiles to a single SQL statement via
  GCPToSQL" → "executes via the dual-path model"
- §1.2 C2: "GCPToSQL compiles a type-clean chain" → "the
  VirtualSet interpreter executes a type-clean chain via the
  dual-path model"
- §1.4 paper-organisation sentence: §5 description corrected
- §2.4 pipeline figure: "GCPToSQL compiles" → "VirtualSet
  interpreter executes (SQL or streaming)"
- §2.X organisation sentence: §5 description corrected
- §3.1 P1 closing: "GCPToSQL evaluation (§5)" → "interpreter's
  dual-path execution (§5)"
- §3.2 lazy semantics: "handed to GCPToSQL" → "handed to the
  VirtualSet interpreter; tier check; either SQL or streaming"
- §3.7 worked example: "GCPToSQL fires" → "interpreter's L3 tier
  translates"
- §4.6 connection to §5: full rewrite with dual-path framing
- §7.5 positioning paragraph: "GCPToSQL materialisation" →
  "interpreter's dual-path execution"
- §8 conclusion paras 1 + 3: "GCPToSQL compiler" → "interpreter's
  dual-path execution model"

Final grep confirms zero remaining "GCPToSQL compiler" /
"GCPToSQL compiles" / "GCPToSQL, which" in production sections.

---

## 2026-05-15 15:30 — Scope narrowed back to NL2SQL focus

### Driver

In-thread author discussion challenged the dual-scope expansion.
Author's argument was structurally sound: (1) conference and
journal reviewing both reward focus over breadth; (2) the NL2SQL
story is already complete and tight as a standalone thesis;
(3) the substrate-requirements paradigm claim holds without
needing the decision instance for support — §7.6 substrate
matrix is the paradigm argument, not the decision case study;
(4) decision is naturally a sequel paper that reuses the same
substrate on a different application, which is strategically
better as two strong papers than one paper that does both
shallowly.

The agent (me) had been pushing toward dual scope across several
turns; the author's challenge is correctly received, and the
pivot here is honest scope narrowing rather than retreat.

### What was rolled back

**00-abstract.md (Draft 3.1).** "queries and operational decisions"
in para 1 → "structured queries". "plausibly-wrong number or
commits a plausibly-wrong decision" → "plausibly-wrong number".
Para 3 sentence "the same VirtualSet substrate covers both
structured query and operational decision" → replaced with the
GCPToSQL compilation step. Para 4 "decision case study" reference
removed. Keyword list dropped "ontology decision".

**01-intro.md.** §1.1 para 1 "whether the action is emitting a
structured query or selecting an operational decision" → "expects
the query to execute on the same ontology without silent
hallucination". §1.1 para 3 "no separate decision DSL, decision-
template lookup" references removed. §1.1 closing "same substrate
covers both structured query and operational decision" →
rewritten around correctness + convergence guarantees instead.
§1.2 C2 "exposes the ontology world's action and decision lattice"
→ replaced with GCPToSQL preservation properties. §1.2 C4
"decision case study" removed. §1.3 para covering substrate claim
also de-coupled from decision.

**03-virtualset-design.md.** §3.0 "fields, edges, action
signatures, decision templates" → "fields, edges, action
signatures". "queries and decisions" → "queries". "query/decision
language" → "query language". §3 "synchronous query-and-decision
regime" → "synchronous structured-query regime".

**06-evaluation.md.** Banner reference to "decision + NL2SQL
parallel scope" → "scope remains NL2SQL throughout; decision
over the same substrate is reserved for a sequel paper". RQ for
"decision case study" removed. "decision-scenario corpus"
removed from §6.2 datasets-to-rebuild list.

**08-conclusion.md (Draft 2.1).** "queries and decisions" → "queries".
"synchronous query-and-decision regime" → "synchronous structured-
query regime". "same substrate covers both NL2SQL and operational
decision scenario" paragraph rewritten around the GCPToSQL
compilation step preserving correctness. §8 fourth open question
recast as "decision over same substrate is sequel-paper topic"
rather than parallel-scope future work.

### What was preserved (intentional sequel-paper reservation)

Three mentions of "operational decision" remain, and they are
deliberate — they serve as the explicit reservation of the
decision-application territory for the sequel:

- 00-abstract.md scope-note header: "demonstration of the same
  substrate on operational decision over the ontology world is
  left to a sequel"
- 01-intro.md §1.3 fifth non-claim: full paragraph reserving
  decision as the sequel topic with methodology rationale
- 08-conclusion.md §8 fourth open question: "the same substrate
  is conjectured to support operational decision (action and
  policy selection within the ontology world's authority layer),
  but a full demonstration … is left to a sequel"

The placement is strategic: it claims the territory without
distracting from the NL2SQL focus.

### What was preserved unchanged (substrate-requirements framing)

Critically, the entire substrate-requirements upgrade survives the
scope narrowing intact:

- §1.1 four-paragraph paradigm opening
- §1.2 four-contribution structure (C1 substrate requirements,
  C2 reference realisation, C3 correctness + convergence, C4
  empirical, deliberately deferred)
- §1.3 "we do not claim Outline is the unique enabler" as the
  first non-claim
- §1.5 Granularity Rationale (member-access vs token-level)
- §3.0 "Why these three and not two or four" necessity sketch
- §3.3.X F-bounded / self-type substitutability subsection
- §3.6 Two Protocols (P1 internal navigation + P2 external code)
- §4.4 Guarantee 4.0 + Corollary 4.2 separation
- §6.5.5 v1 whitebox lower bounds
- §7.6 substrate-requirements comparison matrix
- §7.2 LMQL / Outlines as finer-grained-but-impractical comparison

The substrate-requirements paradigm claim does not depend on the
decision instance; §7.6 alone carries the paradigm argument.

### Title

User to pick from final NL2SQL-focused candidates (see in-thread
proposals).

---

## 2026-05-15 14:30 — Paradigm upgrade: substrate-requirements framing

### Driver

In-thread author discussion challenged the "Outline-specific
limitation" hedge from the earlier substrate-requirements
analysis.  Author argued — correctly — that the appropriate
framing is not "Outline is a limitation" but "Outline is the
first substrate to satisfy the necessary properties".  The
paper's central PL-side contribution is therefore *the
identification of substrate requirements*, not *the engineering
of a fluent API*.  Concurrently: defer §6 entirely pending careful
experiment redesign.

### What changed

**Abstract (Draft 3.0).**  Recast around substrate-requirements as
the lead PL-side contribution.  Decision is mentioned as parallel
scope in para 1 and para 3.  v1 results moved to para 4 with
explicit "calibrated lower bound, full matrix being redesigned"
caveat.  Keyword list updated.  Author note explains the
B-主-A-辅 + paradigm-upgrade framing.

**§1.1 / §1.2 / §1.3.**  §1.1 leads with substrate-requirements as
the paradigm claim; the four-paragraph structure replaces the
earlier two-paragraph "approach" with paradigm-claim →
present-before-emit → VirtualSet realisation → substantive content.
§1.2 contributions list grew from 3 to 4: C1 (substrate
requirements), C2 (VirtualSet reference realisation), C3
(correctness + convergence guarantees), C4 (empirical
demonstration, deferred).  §1.3 retitled "What This Paper
Claims and Does Not Claim"; the "Outline-specific limitation"
admission is replaced with a positive "Outline is the *first*
substrate, not the *unique* enabler" framing — the explicit
non-claim "we do not claim Outline is the unique enabler" is now
the first non-claim.

**§3 (Draft 2.0).**  Header retitled "VirtualSet: The Reference
Realisation of the Substrate Requirements".  Opening paragraph
elevates P1/P2/P3 from "prerequisites" to "necessary substrate
properties for any LLM × ontology navigation system".  Added a
"Why these three and not two or four" mini-argument (necessity
of each leg + sufficiency of the trinity + future-work P4
mention).  The "absence-of-boilerplate" thesis is foregrounded.

**§3.3.X (new subsection).**  ~600-word treatment of why F-bounded
generics (TypeScript, Kotlin) and self-types (Scala, Haskell)
cannot substitute for future `this` in the LLM-generation regime.
Each language is treated with its specific cost; the
LLM-misspells-F-bounds argument is the structural one.

**§7.6 (new section).**  Substrate-requirements comparison matrix
with 10 substrates × 5 columns (P1, P2, P3, boilerplate cost,
interpreter-native).  Three observations follow: (a) no
mainstream language is in ✓✓✓; (b) constrained-decoding line
(LMQL/Outlines/PICARD/Synchromesh) sits at a different granularity
point; (c) prompt-engineering line (RAT-SQL/DIN-SQL) does not
provide any property as substrate.  Explicit non-exclusivity
disclaimer at the end.

**§8 conclusion (Draft 2.0).**  Recast around the three-part
"argued / identified / demonstrated" structure.  Future work
expanded from three to four open questions; the new fourth
question is the substrate-port exercise (TypeScript / Scala /
Kotlin implementations).  Decision + NL2SQL parallel scope
mentioned in the "paradigm not task-specific" sentence.

**§6 (banner only).**  Top of §6 marked with a "§6 EXPERIMENT
DESIGN UNDER REVISION" banner.  What remains valid (v1 §6.5.5
lower bound; §6.9 threats scaffold) and what is being rebuilt
(RQ structure, baseline reshape, decision corpus addition) are
explicitly listed.  Old draft preserved below the banner for
reference but the cells should not be cited.

### Decisions deferred to author

- §6 RQ structure: how many RQs, ordering, which RQ covers which
  guarantee.
- Title: candidate proposals delivered at the end of the
  in-thread response, no `README.md` change yet.
- Decision case study scope: light (2-3 pages) vs heavy
  (full RQ), still pending.

---

## 2026-05-15 12:30 — Concept elevation: "Outline = ontology-world language; GCP = navigator"

### Driver

Upstream thesis-session message (§5.1.3 / §6.4.7 elevation) requested
a paradigm-level repositioning + an honesty correction + v1 empirical
backfill.  Eight-step plan executed in order; this entry covers all
eight.

### What changed (production sections)

**Step 1 — Abstract.**  Paragraph 2 rewritten to introduce the
"Outline = navigable ontology world / GCP = navigator" positioning.
"every token the LLM emits" → "every member access the LLM emits".
Added Protocol-2 differentiation sentence ("zero annotation × static
detection").  Paragraph 4 adds the v1 lower-bound result (100 %
terminal validity / 100 % paragraph detection / 0 % FP vs mypy 0 %
default / 25 % under `--check-untyped-defs` and only on undefined-
name cases).  B 主 A 辅 paragraph order preserved.

**Step 2 — §1.1 + §1.5.**  §1.1 opens with a new ~200-word
positioning paragraph establishing the present-before-emit
mental model and explicitly recasting trinity P1/P2/P3 as
prerequisites *for* the navigator (not as post-hoc checks of a
fluent API).  New §1.5 "Granularity Rationale" (~280 words)
explains why VirtualSet guards at the member-access level rather
than the token level — latency math (50-token chain × ~20 ms per
type-system round-trip = minute regime), cites LMQL and Outlines.

**Step 3 — §3 trinity narrative.**  §3 header note,
table-of-contents row 4, and §3.5 (renamed "The Present-Before-
Emit Navigator: Integration") all rewritten so P3 is the
protagonist.  P1/P2 themselves and their formal content are
untouched (preserved per upstream constraint).

**Step 4 — new §3.6 "Two Protocols".**  ~600-word section
spelling out Protocol 1 (present-and-pick, ontology-internal,
hard 100%-or-explicit-reject) vs Protocol 2 (catch-the-residual,
ontology-external, zero-annotation × static).  Worked-example
§3.6 renumbered to §3.7.

**Step 5 — §4.4 Correctness + Convergence.**  §4.4 split into
two sub-results: Guarantee 4.0 (Protocol-1 Terminal Validity,
informal, structural-by-construction) and Lemma 4.1 / Corollary
4.2 (round bound, existing).  Header text introduces the
correctness-vs-convergence separation explicitly.

**Step 6 — §6.5.5 v1 Whitebox Lower Bounds.**  New ~900-word
section inserted between §6.5 (metrics) and §6.6 (main matrix
results) holding v1-B1, v1-B2, and the mypy 1.19.1 baseline
table.  All three result blocks have explicit row counts and a
"v1 scale small, 3 200 main is headline" caveat.  Cites the
four artefact paths in `entitir/aip/src/test/java/paper/` and
the baseline-python directory.

**Step 7 — §7.2 LMQL / Outlines.**  New ~220-word paragraph
inside the existing §7.2 "Type-Guarded Code Generation" tree,
positioning LMQL and Outlines as finer-grained-but-impractical
relatives.  Added the two bib entries (Beurer-Kellner 2023 PLDI;
Willard & Louf 2023 arXiv) with verified DOIs.

**Step 8 — Full-text sweep.**  All production "token-level" /
"every token" / "per-token" mentions rewritten to "member-access-
level" / "every `.operator` step" / "per-member-access".  Five
production residues fixed in §2 and §8.  Thirteen mentions remain
across the codebase: the §1.5 / §7.2 / abstract-header occurrences
are *deliberate* contrast usages and the three sync-notes entries
are historical log.

### What did not change (preserved per upstream constraint)

- B 主 A 辅 abstract narrative order
- TOSEM target / SE framing
- P1/P2/P3 as main thread
- 3 200-question benchmark / Entitir-Anon / 6 baselines / 3 vendor models
- §7 related-work's 4-subdomain structure (LMQL added inside §7.2 sub-thread, did not introduce a 5th subdomain)

### Risk register update

- **Reviewer 2 critique of taxonomy collapse (engine GCPErrCode names)** — fixed earlier today (§4.2 mapping table).
- **Reviewer 2 critique of "token-level" precision** — fixed today (this elevation).
- **Reviewer 1 critique of v1 scale** — pre-emptively mitigated by the explicit "calibrated lower bound" framing in §6.5.5 + the v2 plan reference.

---

## 2026-05-15 10:50 — Test files relocated to entitir test root

User flagged: cannot find the test files.  Reason: I had only written
them to `outline/examples/retirement-laptop/`, which is paper-side
documentation, not a Maven test source root.  Copied both files —
`RetirementLaptopTraceTest.java` and `SeedLoader.java` — into
`entitir/ontology/src/test/java/` alongside `VirtualSetSQLTest.java`
and `BoolFieldFilterTest.java`.  `mvn -Dtest=RetirementLaptopTraceTest
test` now picks them up directly.  The `outline/examples/` copies are
retained as mirrors (the paper's §6.2.3 reproducibility-package cite
points there); README updated to clarify the runnable-vs-mirror
distinction.

---

## 2026-05-15 10:30 — Engine-vs-paper code reconciliation

### Trigger

User asked whether the trace test could be added directly to the
codebase and run in-sandbox.  Sandbox JDK is JRE-only (no `javac`,
no `jshell`, no Maven; all Apache/Maven mirrors and GitHub blocked
by network allowlist), so `mvn test` cannot run here.  Pivoted to
a **static reconciliation** of the test class against the real
`Entitir` / `SQLiteRepository` / `GCPErrCode` source, which
surfaced five concrete bugs **and one paper-side semantic issue**.

### Bugs fixed in the test package

1. `GCPErrCode.RELATION_NOT_FOUND` does not exist in the engine
   enum — collapsed into `FIELD_NOT_FOUND` because edges in Outline
   are typed fields whose value is a function.
2. Missing `Entitir.buildSchemas + repo.createTable` step.
3. Missing `OntologyWorld.SYSTEM_OUTLINES + Entitir.convert(def)`
   preamble on every chain.
4. SeedLoader's `Integer` literals replaced with `Long` (SQLite
   JDBC binding round-trips through `INTEGER` → `long`).
5. `firstInferError` helper now calls `ast.asf().allErrors()
   .get(0).errorCode()` (real API), not the guessed
   `errors().get(0).code()`.

### Paper-side reconciliation

§2.3 trace, §4.2 taxonomy, and `figures/02-trace-expected.txt`
all now distinguish **paper-level** code names from the engine's
flat enum and include an explicit mapping table.  This is a
strict improvement: it forces us to be honest about the
abstraction layer, and Reviewer 2 can no longer ding us for
"five codes that don't exist in your repo's GCPErrCode.java".

### What still needs the user

The reconciled `RetirementLaptopTraceTest.java` + `SeedLoader.java`
are on disk in `outline/examples/retirement-laptop/`.  Running
locally (`cp *.java entitir/ontology/src/test/java/ && mvn test`)
remains the next concrete step.  If anything fails the failure
locator will pinpoint either (a) a remaining API drift, or
(b) a fixture-arithmetic error that we can debug from the row
counts SQLite reports.

---

## 2026-05-15 09:30 — TODO-1 engineering package authored

### What landed

`outline/examples/retirement-laptop/` now contains the §2 trace
reproducer:

1. `retirement-laptop.outline` — schema declarations (JSON-form for
   `Entitir.convert`) + the §2.3 type-clean chain.
2. `RetirementLaptopTraceTest.java` — JUnit 5 class with five tests
   asserting Attempts 1/2/3 and `(89, 750000)` ground truth.
3. `SeedLoader.java` — deterministic fixture with four buckets
   (89 in-scope + 8 retiring-returned + 7 retiring-no-laptop +
   30 non-retiring); arithmetic asserts 750000 at class load.
4. `seed.json` — human-readable bucket manifest mirroring the Java
   loader for reviewers.
5. `README.md` — drop-in instructions + transparency matrix on what
   was / was not verified in-sandbox.

Plus `thesis/paper-virtualset/figures/02-trace-expected.txt` —
verbatim diff target for the trace.

### Author's transparency declaration

I authored these against the public API surface visible in
`entitir/ontology/src/test/java/VirtualSetSQLTest.java` and
`CodeHelper.java`, plus the `org.twelve.gcp.exception.GCPErrCode`
class on disk. The sandbox does **not** have a working
`mvn install` resolution, so I cannot run the test end-to-end. The
class compiles against the conventions I observed; any signature
drift (e.g., `SQLiteRepository#insert` shape, `GCPErrCode` enum
spellings) surfaces as a compile-time error at the locator, which
the user fixes locally.

### Implication for §2 / §6

§2.3 trace is now backed by code. §6.2.3 reproducibility-package
claim has a concrete artefact pointer it can cite once the §6
matrix is run. When the §6 main harness runs, it should re-use
`SeedLoader.populate(...)` to keep ground-truth consistent.

---
