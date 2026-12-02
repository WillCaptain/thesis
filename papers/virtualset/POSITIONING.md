# Paper Positioning — FINAL (revised after think-twice) 2026-07-09

> GRADUATION CONSTRAINT GOVERNS: optimize for lowest-variance acceptance + thesis-identity
> alignment, not maximal ambition. This decision is FINAL — do not re-litigate in future sessions.

## FINAL scoping (supersedes anything below that conflicts)
1. IDENTITY: ontology world system (matches thesis RQ3 — the committee must see coherence).
2. CLAIM: strictly the measured result — "a typed, sound, navigation-oriented world interface
   beats direct SQL generation as an LLM target system (controlled, held-out, p=0.00117,
   BIRD)."
   Native-ontology superiority is MOTIVATION/DISCUSSION ONLY, never a measured claim —
   claiming it invites a native-ontology benchmark demand we cannot satisfy in time.
3. NATIVE-ONTOLOGY EVIDENCE: qualitative deployment case study (§7, Entitir production worlds).
   No new benchmark.
4. VENUE: SCI journal for graduation speed — Information Systems / DKE / KBS / WWW Journal
   (in that order). VLDB/SIGMOD resubmission is POST-graduation optional.
5. REMAINING EXPERIMENT: ~~multi-model paired run~~ **DONE 2026-07-12**: final reasoner
   fairness audit = 724 vs 681 against glossary+repair/voting SQL (+4.0pt, p=0.00117);
   the older 724 vs 656 plain-SQL result remains only as a reference. The experiment matrix is
   CLOSED. Cross-vendor replication = optional post-submission.
6. THE BRIDGE (the user's key insight, 2026-07-09): the connection between NL2SQL and the
   ontology system is that the SAME typed expression extends from queries to ACTIONS —
   `virtualset.filter(...).action()` executes a DECISION derived from the question. Paper arc =
   TWO CHAINS, both measured: READ chain (BIRD held-out 1072, +4.0pt vs glossary+repair/voting SQL, p=0.00117)
   + WRITE chain (thesis §6.4.8 ExperimentD: action-body type guard, 20/20 hallucinated bodies
   intercepted, 0/10 false positives, 2.4s median — tests exist: ExperimentD_ActionTypeGuard,
   ExperimentD_DecisionLoopGating). The unanswerable-why: SQL reads can be graded by execution
   comparison; ACTIONS cannot be evaluated by executing them (irreversible) — pre-execution
   type guarding is the only possible protection, and it requires a typed world, not SQL text.
   BIRD measures what CAN be publicly measured; ExperimentD measures where soundness is
   existential. Keep ExperimentD scoped as reported in §6.4.8 (30-body v1) — do not promise a
   larger action benchmark.
7. EXECUTION MODEL (completes the two-chain story, 2026-07-09): one expression language, two
   execution modes selected by chain. READ chain -> SQL mode: >=91% of BIRD tuning-slice
   questions compile fully to set-oriented SQL via GCPToSQL (43/462 touched the stream
   fallback, an over-count — markers logged only on failing cases); equivalence pinned by the
   soundness parity oracle (in-memory reference semantics == pushdown SQL). Stream
   interpretation covers only the extreme-complexity tail. WRITE chain -> Stream mode BY
   DESIGN, not fallback: actions interpret per-entity with the type-guarded body bound to the
   entity (forkedInferWithBinding), where effects/policy hooks live — bulk-compiling writes to
   SQL would bypass exactly the guarantees that make actions safe. THE UNIFICATION: the read
   chain's "fallback" interpreter IS the write chain's primary engine — one semantics, two
   execution strategies; the in-memory path is not a limitation but the second half of the
   architecture. Present it this way in §5/§8.
   CONTEXT MODEL (architecture clarification, 2026-07-14): prompt authority is split from
   guidance. The shared System Outline declares the VirtualSet/group/aggregate algebra; the live
   World Outline declares one world's entities, fields, edges, and actions. A Global Recipe and
   World Recipe guide expression construction but cannot legalize a member: GCP checks the
   complete expression against the World Outline. SQL is therefore a read execution strategy,
   not the stage after an ontology world or the language of decisions.
8. THE FULL LOOP (owner's articulation, 2026-07-09 — the paper's "why" in final form):
   PERCEIVE -> DECIDE -> ACT-IN-SIMULATION -> EMIT -> ACTUALIZE-OR-VETO.
   (a) PERCEIVE (read chain, SQL mode): BIRD is not about NL2SQL — it is the EVIDENCE that when
       a decision needs facts, the data traversal is competitive and statistically ahead after the fair SQL audit (+4.0, p=0.00117).
   (b) DECIDE + ACT (write chain, stream mode): the action executes against the SIMULATED
       ontology world, type-guarded pre-execution (ExperimentD 20/20, 0 FP).
   (c) EMIT: the ontology DB change publishes EntitirEvent (code: MemoEntityValue emits
       CREATE/UPDATE events; BusinessListener; IntegrationRule).
   (d) ACTUALIZE-OR-VETO: OUTSIDE listeners decide whether the REAL world executes the
       simulated decision (deployed: decision-reactor AIPP, own `worlds` DB).
   Three independent safety layers: type guard (before simulated execution), accurate
   grounding (BIRD-proven), event-gated actualization (before real-world effect). The LLM
   never touches reality.
   SCOPING (graduation discipline): layers (a) and (b) are QUANTITATIVE claims (measured);
   layers (c)+(d) are ARCHITECTURE + the §7 deployment case study ONLY — no agent-benchmark
   claims, no "digital twin" grandiosity. The loop is presented as the deployed design that
   the measured layers make trustworthy.
9. CRITICAL PATH: multi-model run (1 day machine) → align 00/01/02 to scoped claim → merge 08b
   + repair histogram → §7 case study → related work → submit. ~1 focused week.


## The question
Are we an NL2SQL paper, or an ontology-world-system paper where NL2SQL is a side effect?

## The decision
**We are an ontology world system. BIRD/NL2SQL is the evaluation instrument — framed as our
deliberately-chosen ADVERSARIAL PROXY, not our goal and not a side effect.**

## Why (record the reasoning so it survives sessions)

1. **NL2SQL framing loses on arrival.** In that field the headline is absolute accuracy
   (ours: 67.5% on the BIRD evaluation split) judged against GPT-4-class pipelines at 70–75%. Our contribution is
   not a leaderboard number and must not be graded as one.

2. **Every unique asset is a system property**, meaningless as an NL2SQL trick but load-bearing
   as a systems contribution: token-level type guarding + repair loop (FIELD_NOT_FOUND etc.),
   edge navigation replacing joins, sound compile-to-SQL (SoundnessParityTest oracle),
   soundness/accuracy decoupling (measured: across all 11 BIRD DBs the engine never
   mis-computed one type-clean expression — all residual failures are model/gold).

3. **The adversarial-proxy move (the paper's rhetorical spine):** BIRD is SQL's home turf —
   relational schemas, gold SQL, SQL-shaped questions. We auto-lift those schemas into typed
   ontology worlds (the lift is itself a contribution: FK inference incl. `<table>_id`
   convention, faithful multi-FK column naming, `_ref` raw-FK fields) and STILL beat direct
   SQL after giving SQL the same official glossary source plus repair/voting: held-out 1072
   questions, 67.5% vs 63.5% (+4.0 pts), McNemar exact p = 0.00117. The measured claim stops
   there; native ontology worlds and decision systems are the motivation and future
   measurement target, not an unmeasured conclusion.

4. **Honesty assets to foreground:** strict dev/held-out split (462 tuning / 1072 held-out,
   margins reported on held-out only); zero-shot on BOTH sides; recipe ablated to noise;
   per-world few-shot ablated (1 real win in 4 — kept only card_games); the substrate-vs-SQL
   comparison shares question, evidence, model, and grader.

## What we claim / must NOT claim
- CLAIM: a typed, sound, navigation-oriented world is a better LLM generation target than SQL,
  demonstrated on SQL's own benchmark under a controlled, statistically significant,
  held-out comparison.
- CLAIM: hallucinations become type errors caught pre-execution and repairable (agent loop).
- DO NOT CLAIM: NL2SQL SOTA, leaderboard position, or superiority over GPT-4-class pipelines.

## Venue implication
DB/systems first (VLDB/SIGMOD, or CIKM/ISWC as fallback). Not an ACL-style semantic-parsing
track — the contribution shape (substrate + guarantees + controlled comparison) fits systems
reviewing.

## Known gaps before submission
- **Cross-vendor replication**: a non-DeepSeek paired run remains the cheapest way to remove the
  vendor-family objection.
- **Native-world/action evidence**: BIRD is an adversarial read-side proxy; native ontology
  tasks and larger action-body corpora would strengthen the decision-system claim.

## Data anchor (final, 2026-07-12)
Held-out 1072: VirtualSet 724 (67.5%) vs SQL + compact glossary + execution-feedback
repair/voting 681 (63.5%), +4.0 pt, McNemar p=0.00117, per-world 7/0/4. The point is not a
large NL2SQL leaderboard gain; it is a statistically reliable read-side result after baseline
symmetry, paired with typed pre-execution diagnostics and guarded actions for decision systems.
