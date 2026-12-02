# Review Comments — VirtualSet paper (full referee report)

> Reviewer stance: sharp but constructive; calibrated to Information Systems / DKE / WWW Journal
> (CCF-B, SCI) standards. Draft reviewed: v1.0 sections 00–10 as of 2026-07-09.
> Recommendation: **Major revision.** The contribution is publishable at this tier; the current
> manuscript is not yet the paper that carries it.

---

## Summary of the submission (reviewer's understanding)

The paper proposes replacing SQL as the LLM's generation target with typed, navigation-oriented
set expressions (VirtualSet) over an entity–edge ontology world. Expressions are type-checked
before execution (hallucinated identifiers become compile-time errors driving a bounded repair
loop) and execute in one of two modes — compilation to a single SQL statement (GCP2SQL) or a
bounded stream interpreter (GCP2Stream) — whose agreement is checked by a soundness parity
oracle. The same expression language carries *actions*: writes execute type-guarded in a
simulated world and reach reality only through event-gated external listeners. Empirically, on
1,072 held-out BIRD questions with the construct model held constant, VirtualSet generation
answers 66.8% vs 61.7% for direct SQL (+5.1 pt, McNemar p = 0.0002); a failure analysis finds
no case of the engine mis-computing a type-clean expression; a 30-body corpus shows 20/20
hallucinated action bodies intercepted at 0 false positives.

## Overall evaluation

- **Significance / timeliness: high.** The write-chain asymmetry (wrong reads are detectable
  after execution; wrong writes are not gradeable by execution at all, so guarantees must act
  pre-execution) is the sharpest and most original idea in the paper, and it is timely.
- **Novelty: moderate-to-high**, but it lives in the *combination* (live-schema inference +
  dual-mode sound execution + one language spanning reads and guarded writes + the
  target-as-variable methodology). Individually, typed DSLs, ORM/GraphQL clients, semantic
  layers, and repair loops are all known; the paper must therefore win on framing and on the
  controlled comparison, and must confront the closest commercial peer (Palantir AIP) directly.
- **Technical rigor: mixed.** The headline protocol (held-out split, paired significance,
  ablations, gold-defect tiers) is above the field's norm. However, the manuscript contains
  internal contradictions, an asymmetric baseline harness, and several claims stated more
  strongly than the evidence supports (details below).
- **Presentation: currently unacceptable for a journal.** ~37,000 words of body text, three
  coexisting evaluation campaigns, lab-notebook narratives, and status-block scaffolding.
  Requires consolidation to a single coherent story at roughly 12–14k words.

---

# MAJOR COMMENTS (must address)

## M1. The abstract contradicts the results table (few-shot claim)

Abstract (00-abstract.md, "zero few-shot on either side") vs. §8-bis R1 table row
"**card_games (with R4 few-shot)**". One of the eleven headline databases was run with a
prompt-side lever the abstract explicitly disclaims — and R4 itself reports that lever is
worth ~+5 on card_games, i.e. a non-trivial share of the +55-question margin.

**Required:** either (a) rerun card_games zero-shot in the headline configuration and report
that number, or (b) revise the abstract and §1.1 to disclose the exception, and report the
headline margin both with and without card_games so the reader can see the substrate-only
margin. As written, this single inconsistency undermines trust in every other number.

**Related:** the headline figure (716/1072 = 66.8%) should be given a single, explicit
provenance: which frozen configuration, which reruns (if any) are folded in, and one number of
record. Any post-freeze rerun folded into the headline must be disclosed in R1 itself, not in
scattered footnotes.

## M2. Baseline parity — the central methodological threat

The claim is "model, evidence, and grading held constant; only the generation target varies."
But the two arms do not receive symmetric machinery:

1. The VirtualSet arm has a type-check-and-repair loop (up to 3 generations, §8-bis R3: 15% of
   questions used it). Does the direct-SQL arm receive the analogous *execution-error* repair
   loop (regenerate on SQLite syntax/runtime error, same n=3 budget)? §8.11 reports **40/300
   invalid SQL generations counted as failures** — this strongly suggests it does not.
2. §8.11 introduces K=3 early-agree result voting as part of "the system". Is voting active in
   the headline 1,072 run (§8-bis R1)? R1 is silent. If the VirtualSet arm votes and the SQL
   arm is single-shot, the manipulated variable is not the target; self-consistency is known
   to lift SQL generation too.
3. The VirtualSet arm benefited from ~14 engine fixes accumulated during the campaign; the SQL
   arm's harness presumably received no comparable investment.

**Required (one of):**
- (a) Give the SQL arm a symmetric repair-on-error loop (and voting, if the headline uses
  voting) and report the resulting comparison as the headline; or
- (b) Argue explicitly that pre-execution repairability *is* a property of the target
  (defensible: only a typed target yields structured pre-execution signals) — but then
  decompose the margin: how much comes from questions where SQL emitted invalid statements,
  how much from the 15% repair tail, how much from the 85% clean-first-shot majority. If the
  margin survives on the clean-first-shot subset alone, say so — that is the strongest
  possible answer and worth a table.

Also state in R1, explicitly: voting on/off, repair budget, recipe, data-dictionary settings
for BOTH arms (does the SQL arm receive the same per-column value dictionary? §8.9.4 says yes
for Spider; R1 must say for BIRD).

## M3. §8 pre-registers a design that was not executed, and violates its own scope contract

§8 pre-registers: Spider + KQA Pro headline, 3 vendor models (GPT-4o / Claude / DeepSeek),
nine baselines B1–B9 (with TypeChat B8 called "non-negotiable for the headline matrix"), an
N=12 developer study (RQ5), and the RQ6/RQ7 trap-suite experiments. What was executed: one
benchmark (BIRD), one model (deepseek-chat), one baseline (direct SQL), and none of RQ5–RQ7.
Additionally, §8 declares "no empirical numbers are reported in this section" and then embeds
~13,000 words of Spider results (§8.9–§8.11).

Disclosed deviation is better than hidden deviation, but the current structure actively
manufactures objections: the paper's own design section names the experiments that would
validate its sharpest claims (receiver-level guarding vs. the typed-codegen peer B9;
live-schema vs. build-time snapshot RQ7) and then does not run them.

**Required:** rewrite §8 as the design *as executed* (BIRD protocol, dev/held-out split,
metrics, tiers, frozen parameters), with one honest subsection recording the deviation from
the pre-registered plan. Move B1–B9 / RQ5–RQ7 to future work or delete. Move §8.9 (Spider) to
a short robustness subsection or online appendix. If the RQ6 receiver-level and RQ7
live-schema experiments can be run cheaply, they are the two whose absence reviewers will
feel most — they defend the *idea*, not just the number.

## M4. Three evaluation campaigns coexist; one claim of record is needed

The manuscript currently carries: (i) Spider dev-1034 with deepseek-reasoner (§8.9, ~+5 pt
head-to-head); (ii) BIRD 100-question engineering subset + two 300-question held-outs with
voting (+7.0 / +9.4, §8.11); (iii) BIRD 1,072 held-out with deepseek-chat (+5.1, §8-bis).
These use different models, different configurations, and partially different scoring, and
they disagree numerically. A reviewer cannot reconstruct one protocol.

**Required:** designate §8-bis (1,072) as the sole claim of record. State its frozen
configuration exhaustively. Compress §8.11 to one paragraph (how the configuration was frozen
on the tuning slice) and §8.9 to a robustness paragraph. Confirm explicitly that all engine
fixes and convention rules tuned on BIRD subsets were frozen **before** the 1,072 held-out run,
and that no held-out question influenced any fix.

## M5. Single construct model

The headline rests entirely on deepseek-chat. §10 L1 says a reasoner replication is
"executed/merging" — the paper cannot ship with that placeholder. For this venue tier, two
models is the floor; a non-DeepSeek model (to kill the vendor-artifact objection) is strongly
recommended. The multi-model paired result belongs in §8-bis R1 as a first-class table, not a
footnote.

## M6. Load-bearing dependence on an unpublished sibling paper; "provably equivalent" overclaim

Every formal guarantee — OEM subtyping, GCP's seven theorems, future-`this` preservation, and
critically the GCP2SQL semantic-preservation argument ("[@dli-paper] Appendix A.13") — is
cited to a paper that is not yet published. The referee cannot verify any of it. Meanwhile the
abstract claims "two **provably equivalent** modes," yet §5.7 itself lists three known
semantic divergences (NULL aggregates, collation, predicate truthiness) and calls alignment "a
tracked correctness item, not a claimed property."

**Required:**
- Replace "provably equivalent" with what is defended: "equivalence empirically pinned by a
  soundness parity oracle across the operator-composition space" (or make the paper
  self-contained on the preservation argument).
- Reconcile §5.7's divergence list with §8.9.5 (the null-aggregate case appears fixed there —
  is the list current?). State the equivalence claim's exact current scope once.
- State the DLI paper's publication status; if unpublished, restructure so no *claim* of this
  paper depends on an unverifiable citation (the parity oracle + tests can carry the execution
  claims; the type-system theorems can be cited as "companion technical report" for background
  only).

## M7. The "≥91% SQL-mode" figure is unsupported in the claimed direction

§8-bis R5-bis: fallback markers "were logged only for failing cases." If instrumentation fires
only on failures, questions that *passed* while touching the stream fallback are invisible —
making 43/462 an **under**-count of fallback usage and "≥91%" unsupported (the text calls it
an "over-count," which appears backwards). This number is in the abstract.

**Required:** re-instrument (log the mode marker on every question) and remeasure on the
tuning slice, or remove the figure from the abstract and state it as a bound in the correct
direction. Also unify units: the abstract says "≥91% of query *chains*," R5-bis says
"*questions*."

## M8. Write chain (C3): evidence scope and corpus construction

The 30-body corpus is acceptable *as scoped* (the paper is admirably explicit that this is not
a benchmark), but the reader needs:

1. **Corpus construction methodology.** Who/what authored the 20 hallucinated bodies —
   hand-written by the authors, or sampled from an LLM told to write plausible action bodies?
   Author-written negatives risk being strawmen the guard trivially catches.
2. **Adversarial legitimacy of the TN set.** Are the 10 legitimate bodies near-misses
   (structurally close to the hallucinated ones), or easy positives? The 0-false-positive
   claim is only as strong as the TN set is hard.
3. What dominates the 2.4 s per check (the guard is deterministic — inference cost? world
   loading?), and how it scales with world size.
4. The §7.3 case study contains an unresolved "[OWNER-INPUT: …]" placeholder. Either obtain
   the deployment numbers or trim the case-study claims to what is evidenced. A production
   claim with a placeholder inside it will be read as aspirational.

## M9. Related work: missing the closest peers, and missing 2024–26 entirely

1. **Palantir AIP** is the elephant in the room: LLM over an enterprise ontology with actions
   and guardrails is *specifically* its pitch. §9.4 gives Foundry one sentence. A reviewer who
   knows AIP will consider the current treatment evasive. State the honest differentiation
   (open substrate with published type-inference semantics and a measured controlled
   comparison vs. a closed platform; whatever else is defensible) in a dedicated paragraph.
2. **Semantic layers** (LookML, Malloy, Cube, dbt semantic layer) occupy the "curated typed
   interface over relational data" cell and are absent.
3. **Post-2023 NL2SQL** is absent: DAIL-SQL, CHESS-class pipelines, XiYan-SQL,
   execution-consistency reranking / self-consistency for SQL, test-suite-based evaluation.
   For a 2026 submission this reads as a stale survey and — worse — self-consistency for SQL
   is directly material to M2 (voting parity).
4. **The durability argument should be explicit.** The paper's own 2×2 (§6.3.1) shows strong
   models barely need the per-step scaffold on reads; a reviewer will ask "won't the next
   model generation just write correct SQL?" The paper has the answer but never states it:
   *the read-side advantage may erode with model capability; the write-side advantage cannot,
   because no model strength makes an irreversible action execution-gradeable.* Make this a
   named paragraph in §10 — it disarms the most predictable idea-level rejection.

## M10. Length, register, and structure

The body is ~37,000 words — roughly 3× this venue's norm — and much of it is lab-notebook
register: dated refinement narratives ("Refinement — 2026-06-23…"), internal test-class names,
environment-variable knobs, status blocks, design-vs-reality tables occupying half of §6.
Specific restructuring guidance:

- **§6** should present only the shipped loop (context → one-shot generate → type-infer →
  seeded regeneration → execute → verify-for-confidence) plus the 2×2
  capability/construction-mode result. The six-phase target design, the design-only
  GCPErrCode taxonomy (§6.5 — seven of nine rows are unimplemented), and the refinement
  history should be cut or moved to an appendix. A journal paper describes the system that
  exists; one paragraph may sketch the design direction.
- **§8.9–§8.11**: compress per M3/M4. The per-batch forensics, flight_2 archaeology, and
  fix-by-fix narratives are thesis material.
- **§2** is good but long; §2.4 (granularity argument) can be halved.
- The honesty discipline (pre-registration, tiers, disclosed deviation) is a genuine asset —
  keep it, but one clean disclosure paragraph beats five self-deprecating ones. Repeated
  hedging reads as lack of confidence and doubles length.
- Target: ~12–14k words body, 10–12 figures/tables. All figures are currently placeholders;
  they must exist for review (Fig. 2 architecture, Fig. 10 protocol, and Fig. 11a per-database
  margins are the load-bearing three).

## M11. Motivating example provenance (§2.2–§2.3)

The baseline trace is "GPT-4o + bare Cypher" in a paper whose evaluation is DeepSeek + SQL —
the mismatch is noticeable and unexplained. The specific numbers (47 vs 89; ¥382K vs ¥750K)
are presented as measured; §2.3's repair trace is "representative … normalized for
presentation." Either (a) rerun the motivating example with the paper's actual model and SQL
target so it previews the evaluation, or (b) clearly label the whole of §2 as an illustrative
construction. Also: the `__hint__` shown ("retirement threshold = 65 inclusive") encodes the
answer to the trap — see M12.

## M12. The metadata/hints confound must be addressed head-on

§4.5's schema-attached `__hint__`/`__synonyms__` mechanism, as illustrated, injects exactly
the domain knowledge the motivating failure requires. This invites the objection that the
system's advantage is curated metadata (human effort), not the typed target. The BIRD
evaluation is the answer — **if** the lifted worlds carry no hand-authored hints. The paper
should state prominently in §8 what metadata the lifted BIRD worlds actually contain
(mechanically lifted names/edges + auto-extracted value dictionaries only?), and confirm the
SQL arm receives the equivalent information (schema + same value dictionary). If true, this
*strengthens* the paper: the margin was earned without the §4.5 curation mechanism. If any
per-world hints/recipes were active in the headline run, disclose and ablate them in R4.

---

# MINOR COMMENTS

m1. Dangling cross-references: §2.4 cites "§5.4" for an 18–24 ms round-trip measurement that
    §5.4 does not contain; §1's forward references still describe §8 as the pre-registered
    design including retired RQs; §4.5 defers authoring discipline to "§8.8" — verify after
    restructuring.

m2. §8-bis R3: of 161 repaired questions, "35 converge after one round and 126 after two (the
    configured budget)" — exactly zero fail at budget? If the 126 includes non-converged
    cases, say so; if truly all converge, that is surprising and worth a sentence.

m3. Report a confidence interval on the +5.1 margin (paired bootstrap or Wilson on discordant
    pairs), not only the p-value. Also justify "per-database noise band ±3–4" (R1) with the
    repeated-run data it came from.

m4. Terminology drift: GCP2SQL vs `GCPToSQL` vs GCP2Stream; Outline vs MSLL; Entitir vs "the
    world platform" vs "Ones". One name per concept, one glossary table early.

m5. §5.8's N+1 correlated reverse-edge limitation vs. the engine-fix ledger (which suggests
    edge-`any()` pushdown landed): ensure §5.8's stated limitations reflect the frozen
    evaluation engine, not an older draft state.

m6. §6.3.1's 2×2 table: each cell is a single run with admitted ±12 pt variance; the text
    handles this honestly, but consider multi-seed medians for the final version, or move the
    table to an appendix and keep only the capability-floor finding (Kimi 8%) and the
    latency-halving finding in the body.

m7. The abstract's "2.4 s mean per check" is oddly precise next to unstated hardware; give the
    reference machine once in §8 and strip per-number hardware qualifiers elsewhere.

m8. "The artefact is open source at tagged commits" — provide the actual URL/DOI and state
    what is included (both arms, lift pipeline, run ledger, replay logs). Journals at this
    tier increasingly require a data-availability statement.

m9. §9.5's refusal to compare against closed vendor systems is reasonable, but with M9's
    Palantir paragraph added, revise §9.5 so the two don't contradict (one says "we don't
    discuss closed systems", the other must discuss one).

m10. Numbers hygiene: R1's student_club row (84/110 = 76.4% shown as 76%) — check all rounding;
     ensure the strict/well-posed/adjusted tier vocabulary is used identically in §8 and §8-bis
     (Spider §8.9 adds AUDITED; BIRD §8-bis does not — say why once).

m11. The phrase "token-level feedback" (abstract, §1) is confusing given §2.4 argues *against*
     token-level guarding — you mean "token-anchored error messages" (the error points at the
     offending lexeme). Rephrase to avoid collision with constrained-decoding terminology.

m12. Status blocks, dates, "Reviewer #2 root-cause" annotations, memory/test-name references
     (`OrchestratorConfidenceRetryTest`, `SPIDER_ONESHOT`, env vars) must all be stripped from
     the submission; they are currently inside the prose, not just headers.

---

# QUESTIONS FOR THE AUTHORS (answer in revision or rebuttal)

Q1. Was K=3 result voting active in the headline 1,072-question run? If yes, what does the SQL
    arm's number become under the same voting budget?

Q2. Did the direct-SQL arm receive any regenerate-on-error loop? What fraction of its 411
    failures are invalid-SQL (non-executing) generations?

Q3. What is the headline margin restricted to the 85% of questions that were clean on first
    generation (no repair, no voting disagreement)?

Q4. Were all engine fixes frozen before the 1,072 held-out run? Provide the freeze
    commit/tag and the run dates.

Q5. What metadata do the lifted BIRD worlds contain beyond mechanically-derived structure?
    Were any hand-written hints or per-world recipes active in the headline configuration?

Q6. Who authored the 20 hallucinated action bodies in ExperimentD, and how were the 10
    legitimate bodies chosen to be non-trivial?

Q7. What is the publication status of [@dli-paper], on which all formal claims rest?

Q8. For the multi-model replication: same protocol, same held-out set? Report the paired
    per-database table, not just the aggregate.

---

# WHAT TO KEEP AND FOREGROUND (do not lose in revision)

- The write-chain asymmetry argument (§7.2) — the paper's most original idea; consider
  promoting it even earlier in §1.
- The target-as-manipulated-variable framing and the held-out + McNemar protocol.
- The soundness/accuracy decoupling (R2) and the parity oracle.
- The gold-defect tier methodology (strict/well-posed/adjusted, mechanical and symmetric) —
  compressed, this is a secondary methodological contribution.
- The honest scoping discipline of §1.3 — trimmed to one authoritative statement.

# SUGGESTED REVISION ROADMAP (priority order)

1. Merge the multi-model replication into R1 (blocks submission).
2. Resolve M1 (card_games / zero-shot contradiction) and fix the abstract.
3. Resolve M2 (baseline symmetry): run the SQL arm with repair-on-error (and voting if
   applicable), or decompose the margin as specified; add Q1–Q3 answers to §8-bis.
4. Restructure: §8 → design-as-executed; §8.9–8.11 → one robustness subsection; §6 → shipped
   loop only; total body to ~12–14k words. Produce the real figures.
5. Fix overclaims: "provably equivalent" (M6), "≥91%" (M7), abstract wording (m11).
6. Add Palantir/semantic-layer/2024–26 related work and the "reads erode, writes don't"
   durability paragraph (M9).
7. Fill or trim the §7.3 case study; document ExperimentD corpus construction (M8).
8. Final pass: strip all internal scaffolding (m12), cross-reference check (m1), artifact
   statement (m8).
