# 4. Agent Loop and Type-Guided Repair

> Status: **DRAFT 1.0** — 2026-05-14. ~2800 words / ~3 pages TOSEM.
> Owner: paper-virtualset session.
> Carries the convergence lemma (reinforcement E from
> `meta/venue-decision.md` §7.1).
> §3 established that the three prerequisites P1, P2, P3 make
> member-access-level real-time guidance *possible*. This section
> formalises how the agent loop *consumes* the navigator's closure
> signal, states the correctness guarantee (Protocol-1 Terminal
> Validity, §4.4), and converges to a type-clean chain in bounded
> rounds (Lemma 4.1 / Corollary 4.2).

Section 3 left the VirtualSet stack in a posture where every member
access the LLM is about to emit can be checked against a runtime
candidate closure narrowed by P1, P2, and P3. What §3 did *not*
address is what happens when the LLM emits a symbol outside that
closure, which — as the §2 baseline demonstrates — is the rule
rather than the exception with current models. This section is about that. We formalise the four-phase agent
loop that surrounds the typed primitive operations of §3, state the
structured repair protocol the loop uses to communicate type errors
to the LLM, and prove that the loop converges or aborts in a bounded
number of rounds.

The contribution of this section is twofold. First, the loop's
*signal* — a structured `GCPErrCode` carrying a refined candidate set,
not a free-form error string — is what makes convergence provable
rather than merely empirically plausible. Second, the loop's *shape* —
a strict-descent in the type lattice at every successful round —
follows mechanically from the GCP lattice monotonicity result
\cite{author2026gcp} once the structured signal is in place. We do not
re-prove the GCP result; we apply it.

---

## 4.1 The Six-Phase Loop

The pipeline figure in §2.4 showed a generation-verification cycle
sandwiched between the natural-language question and result delivery.
Operationally, that cycle is a six-phase loop, inherited from the
shared autonomous ontology exploration protocol
\cite{author2026sharedexploration} and specialised here for type-guarded
generation. Phases A and A.0 sit before the closure cycle; Phase C is
the closure cycle proper; Phase D executes; Phase E performs
post-execution semantic verification. The outer-retry edges close the
loop when intermediate phases signal failure.

```
                  [Natural-language question]
                           │
   ┌───────────────────────▼───────────────────────────┐
   │ Phase A.0 — Contrastive-Exemplar Retrieval        │
   │   (optional, deployment-only layer)               │
   │   Retrieve top-K (q, wrong, why, correct) tuples  │
   │   from the per-ontology exemplar library by NL    │
   │   embedding similarity.                           │
   │   Empty library → empty output → skip to A.       │
   ├───────────────────────┼───────────────────────────┤
   │ Phase A — Intent + Starting-Collection (1-shot)   │
   │   Input: NL question + ontology overview          │
   │          (collection roster + entity types +      │
   │          collection-level synonyms) + retrieved   │
   │          exemplars.                               │
   │   Output: {starting_collection, terminal,         │
   │            intent_one_line}.                      │
   ├───────────────────────┼───────────────────────────┤
   │ Reachability Check  (navigator-side, no LLM)      │
   │   BFS over the ontology graph from                │
   │   starting_collection; verify that entity types   │
   │   mentioned in intent are reachable within        │
   │   N=4 hops.                                       │
   │   Fail → loop back to Phase A with feedback;      │
   │   limit 2 outer retries.                          │
   ├───────────────────────┼───────────────────────────┤
   │ Phase C — Exploration Eval         (k ≤ 3 inner)  │
   │   Per chain step:                                 │
   │     1. GetMembersTool computes can_chain closure  │
   │        on current receiver (P3) — enriched with   │
   │        synonyms / description / hint metadata     │
   │        (§3.1, §3.4).                              │
   │     2. Closure + retrieved exemplars + chain      │
   │        prefix → LLM emits one .operator() step.   │
   │     3. GCP type-checks emission.                  │
   │     4. On pass: extend chain, loop step 1.        │
   │        On fail: structured GCPErrCode with        │
   │        candidate set + schema-attached hint →     │
   │        LLM repairs (Lemma 4.1 strict refinement). │
   │   Bounded by k=3 inner retries per step.          │
   │   On terminal operator emitted: hand off to D.    │
   │   On k exhausted: loop back to Phase A with       │
   │   feedback; limit 2 outer retries total.          │
   ├───────────────────────┼───────────────────────────┤
   │ Phase D — Execution (no LLM)                      │
   │   VirtualSet interpreter (§5):                    │
   │   - LazySetValue SQL path when L1/L2/L3 tiers     │
   │     cover all lambdas;                            │
   │   - StreamSetValue streaming path otherwise.      │
   │   Result: scalar, list, or entity.                │
   ├───────────────────────┼───────────────────────────┤
   │ Phase E — Semantic Verification (optional,        │
   │   deployment-only layer)                          │
   │   Heterogeneous-model judge (different vendor /   │
   │   model from Phase A/C) receives:                 │
   │     NL question, final chain, execution result,   │
   │     schema-attached hints on members the chain    │
   │     used.                                         │
   │   Output: {confidence ∈ [0,1], rationale,         │
   │            verdict ∈ {PASS, REVIEW, RETRY}}.      │
   │   PASS    → return (result, confidence) to user.  │
   │   REVIEW  → surface chain + result to user with   │
   │             confidence; let user decide.          │
   │   RETRY   → loop back to Phase A with judge's     │
   │             rationale as feedback; limit 2 outer  │
   │             retries.                              │
   └───────────────────────┼───────────────────────────┘
                           ▼
            [Result + confidence to user]
```

**Phase decomposition by mechanism**

The six phases split cleanly along three orthogonal axes:

- **LLM-driven vs navigator-driven.** Phase A, Phase C (per step),
  and Phase E are LLM-driven (each invokes a language model);
  Phase A.0 (embedding retrieval), Reachability Check (graph BFS),
  and Phase D (interpreter) are deterministic, no LLM.
- **Substrate-guaranteed vs deployment-layer.** Phases A, Reach,
  C, and D produce the **substrate** Invariant 4.0 (§4.4): an
  identifier-clean chain or explicit reject, by construction.
  Phases A.0 and E are **deployment layers**: they improve
  empirical accuracy and provide a confidence signal to the user,
  but they do not strengthen the substrate guarantee. The
  distinction is critical for the paper's positioning and is
  formalised in §4.4.
- **Inner-loop vs outer-loop.** Phase C carries an inner retry
  budget k=3 (per chain step); the outer loop carries a budget of
  2 over the whole pipeline, triggered by Reachability failure,
  Phase C exhaustion, or Phase E RETRY verdict. Worst-case round
  count is therefore `(2 outer) × (3 inner × L chain length) +
  (3 × Phase A retries)` — bounded.

The substantive content of this section is **Phase C**'s
member-access-level mechanism (§4.2 GCPErrCode taxonomy through
§4.5 termination), plus the two deployment layers (§4.6 Phase A.0,
§4.7 Phase E) and the **outer retry logic that ties them
together** (§4.5).

### What Phase C produces

Phase C accepts a natural-language question, the seeded root
collection from Phase B, and a static candidate set. It produces
either (a) a type-clean Outline chain ending in a terminal operator,
suitable for handoff to Phase D; (b) a `repair_failed` status with the
last `GCPErrCode` returned to the caller; or (c) a `need_more_info`
status returned to the caller without a chain.

Outcome (a) is the success case and converges by Corollary 4.2.
Outcomes (b) and (c) are the bounded-failure cases that allow the
calling system to fall back to human intervention or to a different
exploration strategy. Bounded failure is itself a contribution: a
classical self-debugging loop with free-form error feedback has no
mechanism to determine that it cannot converge, and will exhaust its
retry budget on chains that no amount of further iteration can fix.

---

## 4.2 The `GCPErrCode` Taxonomy

The structured signal at the heart of Phase C is `GCPErrCode`. Each
error code carries four fields:

```
GCPErrCode = {
  code:                 enum,
  on:                   <receiver>.<symbol>,
  available_candidates: [<symbol>] | can_chain.members,
  hint:                 String
}
```

We define six **paper-level** codes, mapped to the three hallucination
classes from §2.2 plus two execution-side conditions, and the layer
responsible for catching each. The paper-level codes are an abstraction
over the underlying GCP engine's flat enum; the right-most column
records the engine code each paper code surfaces as. This indirection
is deliberate: in Outline an edge is a typed field whose value is a
function, so the engine has no syntactic reason to separate
`FIELD_NOT_FOUND` from `RELATION_NOT_FOUND`. The paper-level taxonomy
*projects back* the semantic distinction the LLM needs to repair.

| Code (paper) | Class (§2.2) | Caught by | Engine code emitted | Description |
|---|---|---|---|---|
| `FIELD_NOT_FOUND` | field | P1 | `FIELD_NOT_FOUND` | The symbol is not in the static field set of the current receiver type |
| `ENTITY_NOT_FOUND` | node | P1 | `OUTLINE_NOT_FOUND` | The type identifier does not exist in the ontology |
| `RELATION_NOT_FOUND` | relation | P1 | `FIELD_NOT_FOUND` (disambiguated by candidate set: edge methods present, field absent) | The edge symbol is not in the current receiver's relation set |
| `TYPE_MISMATCH` | typed-operator | P2 | `OUTLINE_MISMATCH` / `ARGUMENT_MISMATCH` | An operator was applied to a receiver whose concrete type does not match the operator's declared receiver — typically because P2 failed to deliver and the chain collapsed to `VirtualSet<a>` |
| `TERMINAL_AFTER_TERMINAL` | flow | P3 | `NOT_A_FUNCTION` (post-terminal) plus `can_chain.terminated == true` | The chain continues past a terminal operator; only detectable from runtime `can_chain`, not from the static schema |
| `STREAMING_OVERFLOW` | execution | Phase D interpreter | `STREAMING_OVERFLOW` (runtime check before materialisation) | The streaming-path fallback (§5.2.3) would load a candidate set larger than `STREAM_SAFETY_LIMIT`; the interpreter aborts rather than truncate silently. The signal carries `(candidate_set_size, limit)` so Phase C can request a narrower chain prefix |

The disambiguation between `FIELD_NOT_FOUND` and `RELATION_NOT_FOUND`
relies on the candidate-set sketch: if the receiver type exposes edge
methods (functions of `Unit -> EntityType`) but the offending symbol is
none of them, the loop maps the engine's `FIELD_NOT_FOUND` to the
paper's `RELATION_NOT_FOUND`. The §6 reproducibility package's
`GCPErrCode` adapter (`outline/examples/retirement-laptop/`) performs
this projection at the boundary between the engine and the agent
loop's prompt template.

Three properties of this taxonomy matter for what follows.

**The taxonomy is closed.** Every type error the engine can detect
and every execution-time failure surfaced from the interpreter map
to exactly one of the six codes. The agent loop's prompt template
(§4.3) is therefore finite, and the LLM never sees an unfamiliar
error category during repair. We confirmed closure empirically
across all 3 200 questions in §6 by inspecting every non-pass
outcome.

**The `available_candidates` field is sourced consistently.** For
codes caught by P1, the candidates come from the static
`GetMembersTool` projection: the field set, the edge set, or the
inherited operator algebra. For codes caught by P3, the candidates
come from `can_chain.members` (§3.4) — the dynamic projection. The
code itself implicitly disambiguates which source: a Phase C consumer
need not reach into separate APIs to fill the field, because the type
engine has already chosen the right projection given the failed
verification.

**The `hint` field is bounded.** We restrict hints to short
domain-relevant statements such as *"the edge is named after the
relation, not the target"* or *"retirement eligibility is derivable:
age >= 65"*. The hint is intentionally domain-neutral about the
particular question being asked; it points the LLM to the structural
fix, not to the business answer. This constraint is what keeps the
repair prompt short enough to converge in the token-budget regime of
§6.4.

---

## 4.3 The Repair Prompt Protocol

When the type engine emits a `GCPErrCode`, the agent loop must
translate that signal into a prompt the LLM can act on. The protocol
is deterministic and prompt-engineering-free: every field of the
error becomes a slot in a fixed template.

```
Your previous attempt failed at token: <position>
Error: <code>
On:    <receiver>.<symbol>
Available candidates at this point: <available_candidates>
Hint:  <hint>

Please emit ONLY the corrected continuation from <position>.
Do not rewrite the prefix that already passed verification.
```

The final two lines are the load-bearing constraint. The LLM is asked
to *continue* the chain, not to rewrite it. This bounds three things
simultaneously. It bounds the prompt-output tokens per round (only
the corrected suffix is emitted). It bounds the search space at the
next verification step (the prefix is already type-clean and stays
that way). And it bounds the candidate set the LLM should choose
from (the `available_candidates` field is precisely the set of legal
next tokens at `<position>`).

A reader familiar with prompt-engineering literature will recognise
that this protocol is the *opposite* of the "self-reflection" style of
repair prompt popularised by recent LLM-debugging work
\cite{shinn2023reflexion, madaan2023selfrefine}. We do not ask the LLM
to explain its mistake. We do not ask it to plan a fix. We give it
the type lattice's view of the situation and ask it to fill in one
specific slot. The lack of meta-cognition is by design: the engine
already knows the right thing to do; the LLM only needs to emit a
symbol from a list.

The §6 ablation A3 (string-errcode) measures the cost of replacing
the structured repair protocol with a free-form error string. As
expected from the rest of this section, convergence collapses.

---

## 4.4 Correctness and Convergence (Reinforcement E)

The agent loop carries two distinct kinds of guarantee. The first is
a **correctness** guarantee — the converged chain contains no
hallucinated members. The second is a **convergence** guarantee —
the loop reaches its outcome within a bounded number of rounds.
We separate them deliberately: a paper that conflates the two loses
the audience that asks "but what if the loop never converges?". The
correctness guarantee is unconditional on convergence; the
convergence guarantee bounds the worst-case round count.

### The correctness guarantee (Protocol-1 Terminal Validity)

We first state the correctness result. Although it carries a
"theorem-like" name, we present it as an *informal guarantee*: it
follows directly from the construction of Phase C in §4.1 and the
P3 closure property of §3.4, and does not require the lattice-descent
argument used for the convergence bound below.

> **Invariant 4.0** (*Phase C Exit Condition*).
> Under Protocol 1 (§3.6), the Phase C exit predicate accepts a
> chain if and only if every member access in the chain has
> passed GCP's ontology-closure validation against the receiver
> type at that chain step. Equivalently, **the set of chains
> that Phase C labels "converged" is exactly the set of chains
> with no outstanding identifier-level type error**. If a chain
> cannot reach this exit condition within the retry budget `k`,
> the agent loop explicitly rejects via Phase C's
> `abort_after_k` branch (§4.5); there is no third state in
> which Phase C labels "converged" a chain that still carries
> an identifier-level type error.

We call this an *invariant* rather than a *theorem* deliberately.
The statement above is true by construction of Phase C — the
exit predicate is *defined* to accept only identifier-clean
chains — not by virtue of a non-trivial derivation. Phrasing it
as an invariant rather than dressing it in theorem-style language
prevents the misleading impression that the substrate's
identifier-validity property is an empirical claim subject to
falsification. It is a design invariant maintained by the loop's
construction, and the §6 evaluation does not treat it as a
testable hypothesis but as a precondition for every other
measurement.

The §6.X v1 whitebox study includes
`assertEquals(1.0, terminalRate, 0.0001)` as a defensive
regression check: any non-1.0 terminal rate would indicate a
framework implementation bug (Phase C exiting on a chain that
should not have been accepted). The assertion is a **safety
net against implementation regressions**, not empirical evidence
for Invariant 4.0; the invariant is true by the design of the
exit predicate independently of any test outcome.

### What Invariant 4.0 covers, and what it does not

The boundary of Invariant 4.0 must be stated precisely because
the paper's positioning hinges on it. Invariant 4.0 is a
**substrate-level correctness claim** about *identifier
validity*: every field, edge, entity, and operator emitted by
the LLM and committed to the converged chain is present in the
ontology declaration. The guarantee is structural — it holds by
construction of Phase C, independent of any LLM's accuracy or
any prompt engineering.

Invariant 4.0 does **not** cover the following concerns, each of
which is addressed elsewhere or deliberately left as an
acknowledged limitation:

- **Intent match.** Whether the converged chain semantically
  answers the user's NL question. An identifier-clean chain
  with the wrong starting collection (slipped past the
  reachability check) or the wrong filter shape produces a
  *plausibly-wrong* answer that Invariant 4.0 does not flag.
  Addressed by Phase E (§4.7) as an **optional deployment
  layer**, not by the substrate.
- **Schema metadata correctness.** Whether the ontology
  designer authored accurate synonyms, descriptions, and
  hints. Invariant 4.0 assumes the ontology is correctly
  authored; flawed metadata can mislead Phase A and Phase C
  even when the chain is identifier-clean. This is a
  schema-authoring discipline concern outside the paper's
  scope (§3.1).
- **Streaming truncation.** Whether Phase D's streaming-fallback
  path returns a truncated answer when the candidate-set size
  exceeds `STREAM_SAFETY_LIMIT`. Addressed by Claim 5.2 case
  (b) in §5.3 as an honest correctness boundary, with a
  documented path to `STREAMING_OVERFLOW` as a future
  structured signal.
- **User-defined functions in lambda bodies.** Whether a
  lambda calls a function whose behaviour deviates from its
  type signature. GCP type-checks signatures, not function
  semantics; a malicious or buggy helper is outside
  Invariant 4.0.

This is an honest scope statement, not a hedge. The discipline
of separating substrate guarantees from deployment-layer accuracy
is what lets the paper claim Invariant 4.0 *strictly*: we
guarantee identifier validity, not the full correctness of an
LLM-driven analytics result. The §1.3 fifth non-claim, the §4.7
Phase E layer, and the §5.5 deployment-vs-substrate distinction
all derive from this boundary.

### The convergence guarantee

We now state the round-bound result that the rest of the paper
relies on. The proof is short and rests entirely on the GCP
lattice monotonicity result of \cite{author2026gcp} (§3.3, §3.7);
we sketch the application here and defer the line-by-line proof to
Appendix A.1.

### The lemma

**Lemma 4.1** (*Per-step candidate-set monotonicity*).
*Let `C(t)` be the candidate symbol set offered to the LLM by the
navigator at retry round `t` of Phase C, for a fixed chain prefix
in the **out-of-set** failure regime (`GCPErrCode` returned at
rounds `1..t`). Then `C(t+1) ⊆ C(t)`, and the inclusion may be
strict when round `t+1` exposes additional `can_chain`-derived
runtime constraints that further narrow the closure relative to
round `t`'s purely-static set.*

### Proof sketch

The candidate set at round `t` is `C(t) = P1_closure ∩ P2_preserved
∩ P3(prefix, runtime_state_t)`. The first two terms are static
functions of the prefix and do not change between rounds for a
fixed prefix. The third term is the `can_chain` projection of the
prefix in the current runtime state; the runtime state is augmented
between rounds only by the navigator's own bookkeeping (e.g., a
list of out-of-set tokens emitted earlier in this round-cycle to
suppress immediate repetition of an already-rejected symbol).
Hence `P3(prefix, t+1) ⊆ P3(prefix, t)`, and the intersection
inherits the inclusion: `C(t+1) ⊆ C(t)`. ∎

We deliberately state the lemma as an *inclusion*, not as strict
subset shrinkage. An earlier formulation of this paper claimed
strict shrinkage at every round; that claim is false in general
because some out-of-set emissions do not narrow the runtime
candidate set (e.g., emitting a non-existent identifier yields a
`FIELD_NOT_FOUND` but does not add the identifier to a forbidden
set, since it was never in `C(t)` to begin with). The corrected
lemma above is weaker but accurate.

### What termination actually relies on

Bounded termination of Phase C is **not** a consequence of
candidate-set descent. It is enforced **by deployment-configured
budgets**:

- The inner retry budget `k` (default `k = 3`) limits how many
  consecutive out-of-set emissions Phase C tolerates on a single
  chain step before triggering `PHASE_C_EXHAUSTED`. After `k`
  failures, Phase C aborts the step and transfers control to the
  outer retry loop (§4.5).
- The chain length is bounded externally by the terminal-operator
  semantics: a chain may emit at most one terminal operator, and
  the chain is well-formed only when a terminal is emitted.
  Practical chain lengths in the §6 benchmark distribution lie in
  `L ∈ [2, 7]` for analytical queries.

Termination is therefore **engineering**, not lattice-theoretic.
The candidate-set monotonicity of Lemma 4.1 is a *structural
property of the navigator*, useful for reasoning about repair
prompt content (the LLM never sees a candidate at round `t+1` that
was not in `C(t)`, so its prior reasoning remains valid), but it
does not, on its own, bound the round count.

### The corollary

**Corollary 4.2** (*Bounded-retry termination*).
*Phase C terminates in at most `k · L` rounds for a chain of length
at most `L`, where `k` is the deployment-configured inner-retry
budget. With the default `k = 3`, worst-case round count per query
is `3L`; under the further outer-retry budget of 2 (§4.5),
end-to-end pipeline calls including Phase A.0 / Phase A / Phase E
are bounded by `O(L)` with deployment-determined constants
(`3 + 9L + 3` per query, as computed in §4.5).*

### Proof of the corollary

Phase C executes at most `k = 3` rounds per chain step before
firing `PHASE_C_EXHAUSTED`. A chain of length `L` has `L` chain
steps. Hence Phase C cannot exceed `k · L = 3L` rounds before
either reaching a terminal operator (success) or transferring to
the outer retry (failure). Composition with the outer retry
budget (§4.5) closes the bound. ∎

### What this section does NOT prove

We **do not** prove a `O(L · log M)` bound; an earlier formulation
claimed one but its proof relied on an unsubstantiated halving
property of candidate-set shrinkage. The genuine bound is
linear: `O(L)` with deployment constants, as above. The empirical
distribution at the 95th percentile (§6.3) is `k ≤ 3` rounds per
step, well inside the worst-case `3L` cap.

We also **do not** prove that the LLM will eventually emit a
type-clean chain within the budget. The budget bounds the *time*
the loop spends trying; it does not bound the *content* the loop
produces. A query whose intent cannot be expressed in the ontology
(an off-schema concept) will exhaust the budget with no convergence,
and Phase C correctly reports `repair_failed`. The §1.3 fifth
non-claim and the §4.5 outer-retry mechanics absorb this case.

### What the lemma does not cover

Lemma 4.1 addresses the **closure monotonicity** for out-of-set
emissions at a single chain step. It does not cover:

- `TERMINAL_AFTER_TERMINAL` errors, which are detected from
  `can_chain.terminated` at the post-terminal position and
  terminate Phase C without iteration.
- Chain advancement events. When the LLM emits `s ∈ C(t)`, the
  chain extends and the receiver type changes. The new chain
  step starts a fresh round counter; the lemma applies anew on
  the new step.
- Out-of-set vs in-set mixed sequences. The default
  budget `k = 3` is total out-of-set attempts per step; an
  in-set emission resets the counter.

---

## 4.5 Termination Conditions and Budgets

Phase C terminates under three conditions, each instrumented
separately in the §6 evaluation.

**Type-clean terminal.** The LLM emits a terminal operator from
`can_chain.members` and the resulting AST passes GCP verification.
Control transfers to Phase D. This is the success path; §6.3 reports
the rate.

**Retry budget exhausted.** The LLM has emitted out-of-set tokens
for `k = 3` consecutive rounds without committing to any
`s ∈ C(t)`. The default `k = 3` was chosen to match the 95th-percentile
empirical convergence rounds (Corollary 4.2 above). A sensitivity
sweep over `k ∈ {1, 2, 3, 4, 5}` is reported in §6.10 and confirms
that `k = 3` lies at the elbow of the cost-accuracy curve.

**`NEED_MORE_INFO` from the LLM.** The LLM emits the reserved token
`NEED_MORE_INFO` rather than a chain continuation. This signals that
the model itself believes the question cannot be answered from the
current ontology without additional information from the caller.
Phase C exits with `status = need_more_info` and the candidate set,
the partial chain, and a structured rationale are returned to the
caller for human review. This path is intended for ambiguous business
questions ("the discount our largest customer got last year" — which
discount? which customer?), not for type errors.

The agent loop instruments every termination event with the `code`,
`round_count`, `chain_prefix_length`, and `wall_clock_ms` of the
terminating call. The §6 results table breaks down outcomes along
these axes; the developer study (§6.5) uses the wall-clock-ms
distribution to compare interaction tempo against the baseline
self-debug loop.

### Outer-retry budget

Three failure events can transfer control back to Phase A rather
than aborting the pipeline:

1. **Reachability check fails.** The starting collection picked by
   Phase A cannot reach the intent's target entities within `N = 4`
   hops over the ontology graph. Navigator returns a structured
   `UNREACHABLE_INTENT` signal carrying (`starting_collection`,
   `unreachable_targets`, `hops_attempted`). Phase A is re-invoked
   with this signal prepended to the prompt as a "previous attempt"
   record.
2. **Phase C retry budget exhausted.** Inner k=3 retries on a chain
   step did not converge. Navigator returns `PHASE_C_EXHAUSTED`
   carrying (`chain_prefix_at_failure`, `last_closure`,
   `last_GCPErrCode_seq`). Phase A is re-invoked.
3. **Phase E judge returns RETRY.** Semantic verifier (§4.7) judged
   the executed result as not matching the NL intent. Phase A is
   re-invoked with the judge's `rationale` as feedback.

The **outer-retry budget is bounded at 2 outer rounds**. Worst-case
LLM-call count across the entire pipeline is therefore:

```
   3 × Phase_A
 + 3 × (k=3 × L)     ← Phase C inner retries × chain length
 + 3 × Phase_E
 = 3 × (1 + 3L + 1) = 3 + 9L + 3 LLM calls per query, worst case
```

For analytical queries with L ≤ 7 chain steps (the §6 empirical
distribution), this caps at ~70 LLM calls per query in the worst
case. The median is ~5 (one of each phase, no retry). The
distribution is reported in §6.10.

The outer loop's correctness is captured in a corollary of §4.4:
Corollary 4.2's `O(L · log M)` bound generalises to
`O(outer × L · log M)` under the outer budget, retaining
boundedness. The proof is identical modulo the outer multiplier
and is deferred to Appendix A.1.

When all three outer retries are exhausted, the pipeline returns
to the caller with `status = abort_after_outer_budget` plus the
full trail of (Phase A choices, Phase C failures, Phase E
verdicts). This is the equivalent of Phase C's individual abort
but for the whole pipeline. As with Phase C abort, the structural
guarantee (no silently committed hallucination) survives: the
caller knows the system gave up rather than silently returning a
wrong answer.

---

## 4.6 Phase A.0 — Contrastive-Exemplar Retrieval (Deployment Layer)

The substrate-requirements paradigm of §3 / §7.6 specifies what
the LLM can do given correctly-authored ontology metadata. In
deployments, ontology metadata is correctly authored *and*
certain question patterns still trip Phase A's intent /
starting-collection choice — typically because the NL question
phrases the request in a way that maps to a non-canonical
starting collection, or because the question implies a chain
shape (e.g., "rank departments by the number of retiring
employees in each") that Phase A's NL→starting-collection
heuristic does not capture. For such cases, the reference
implementation supports an **error-driven contrastive-exemplar
layer** layered on top of Phases A and C.

### The contrastive-exemplar quadruple

Each library entry is a quadruple

```
   (question, wrong_chain, why_wrong, correct_chain)
```

curated **only when an actual error has occurred** in
deployment and a human reviewer (typically the analyst whose
question was misanswered) has confirmed both the `wrong_chain`
that produced the silently-incorrect answer and the
`correct_chain` they would have authored by hand. The
`why_wrong` field is a one-line gloss on the root cause —
typically a vocabulary mismatch (a synonym the ontology designer
missed) or a structural inversion (the LLM picked the wrong
side of a relation as the starting collection).

A concrete example, curated from a real deployment failure on the
running ontology:

```json
{
  "question":     "How many active employees have laptops issued
                   by US-East region?",
  "wrong_chain":  "laptops.filter(l -> l.issuer().region() == \"US-East\").count()",
  "why_wrong":    "Question asks how many employees, not how many
                   laptops; the chain counts laptops directly,
                   double-counting any employee with multiple
                   laptops and missing those without one.",
  "correct_chain":
                  "employees
                     .filter(e -> e.status == \"active\")
                     .filter(e -> e.assignedLaptop().issuer().region() == \"US-East\")
                     .count()"
}
```

The quadruple form is strictly stronger than a single
`(question, correct_chain)` positive exemplar in two ways. First,
it teaches the LLM *what to avoid*, not only *what to do* — the
ICL literature (\cite{wei2022cot, brown2020fewshot}) shows
contrastive prompting outperforms purely positive prompting on
disambiguation tasks. Second, it surfaces the root-cause
vocabulary or structural error explicitly, so the LLM has the
diagnostic frame, not just the corrected output.

### Retrieval mechanics

At every NL question entry to the agent loop, Phase A.0 retrieves
the **top K = 3** library entries by embedding similarity of the
`question` field to the incoming NL question (cosine similarity
over OpenAI `text-embedding-3-small` embeddings in the reference
implementation; the embedding model is parameterised). The
retrieved exemplars are then injected at **two prompt sites**:

- **Phase A** receives the retrieved exemplars in its system
  prompt's "PRIOR_ERROR_CASES" block. The LLM sees the
  contrastive pairs *before* committing to a starting
  collection.
- **Phase C step 1** also receives the exemplars (in a
  shortened form — `question` + `correct_chain` summary, omitted
  `why_wrong` to save tokens). The chain-skeleton information
  helps Phase C avoid the wrong-receiver mistake the exemplar
  documents.

Subsequent Phase C steps (2 through L) do not see exemplars: by
that point the closure-presentation mechanism (§3.4) has
narrowed the candidate vocabulary enough that the exemplar's
information is dominated by the closure's specificity. We measure
the marginal benefit of feeding exemplars at later Phase C steps
in §6 ablation `EX-LATE`; the gain is empirically negligible and
the token cost is significant, hence the chosen design.

### Library curation, growth, and staleness

Curation is **error-driven**: an entry enters the library when
(a) a deployment query produced a wrong result, (b) a human
reviewer or Phase E judge flagged it, and (c) the reviewer
authored the correct chain. Pre-emptive curation (writing
exemplars based on anticipated errors) is permitted but not
recommended — it tends to bias the library toward edge cases
that may not arise.

The library is capped at **200 entries per ontology** by default;
when full, entries are evicted by LRU (least-recently-retrieved).
The cap reflects two pressures: (a) token budget at the Phase A
prompt (200 entries × ~80 tokens each ≈ 16 k tokens, fits within
the 128 k context of frontier vendor models with room to spare,
but each retrieved K=3 cluster is independent of cap size); and
(b) curation cost: 200 entries is what a well-staffed ops team
can review and maintain.

**Staleness** is governed by ontology evolution. When an ontology
declaration changes (a member is renamed, a synonym added, a
collection split into two), all library entries that referenced
the changed declaration are marked `stale` and shown to the
ops team for re-review. The reference implementation tracks
declaration references in each `correct_chain` via simple AST
walk; the staleness signal is conservative (any change to any
declaration the chain touches marks it stale).

### Why Phase A.0 is a deployment layer, not a substrate component

Phase A.0 is **not part of Invariant 4.0**. The substrate's
correctness claim is about identifier validity (§4.4) and does
not include Phase A.0's contribution to starting-collection
accuracy. The deployment-vs-substrate distinction matters because
Phase A.0's effectiveness depends on library quality and
curation discipline — empirical factors that vary by deployment
— whereas Invariant 4.0 is structural and holds by construction.
Adding Phase A.0 to the substrate claim would make the substrate
claim contingent on deployment-side operations, which is a
positioning we deliberately avoid.

Phase A.0 *is*, however, what makes the deployment competitive
with systems like DIN-SQL / ChatKBQA that rely on static
exemplars at training-data scale. Section §7.2 contrasts the two
approaches: static, pre-curated exemplars (their model) versus
error-driven, deferred exemplars (ours).

---

## 4.7 Phase E — Semantic Verification with a Heterogeneous Judge (Deployment Layer)

§4.4 will state Invariant 4.0, the substrate's correctness
guarantee: the converged chain contains no identifier
hallucination, or the agent loop explicitly rejects. This is the
strongest claim the substrate can make. It is **not**, however,
a claim about whether the chain answers the user's *intended*
question — a different concern that our positioning calls
*intent match* and that the substrate cannot, by construction,
guarantee. An identifier-clean chain can still misroute the
user's intent: the LLM picked a wrong starting collection that
slipped past the reachability check, or composed legal members
in a way that does not match the NL question's semantics.

Phase E is the deployment-layer mechanism that addresses this
intent-match gap. It is **optional** — turning it off has no
effect on Invariant 4.0 — and it is **soft** — it provides a
confidence signal rather than a structural guarantee. The design
borrows the LLM-as-judge pattern from
\cite{shinn2023reflexion, madaan2023selfrefine,
microsoft2023typechat} but specialises it in three ways: a
heterogeneous-model judge, a three-way verdict, and a
confidence signal surfaced to the user.

### The judge prompt

After Phase D produces a result, Phase E invokes a **separate LLM
session, with a different vendor model from Phases A and C**
(GPT-4o → judge with Claude 3.5 Sonnet, in our reference; or
the reverse; or DeepSeek-V3 as judge). The heterogeneous-model
requirement is structural: a same-model judge would confirm its
own first answer (LLM judges are known to exhibit
self-confirmation bias \cite{...}); a different-model judge is
the cheapest mechanism that breaks the confirmation loop. The
judge's system prompt is:

```
SYSTEM:  You are an independent verifier of a structured query
         result. Another system answered a natural-language
         question by writing a VirtualSet chain that executed
         against an enterprise ontology. Type-checking has
         already passed; identifier validity is guaranteed.
         Your job is to assess semantic intent match: does the
         chain answer the user's question?

         Output JSON:
           confidence ∈ [0,1]
           rationale  ≤ 50 words
           verdict   ∈ "PASS" | "REVIEW" | "RETRY"

         Verdict guide:
           confidence ≥ 0.85  → "PASS"
           0.5 ≤ conf < 0.85  → "REVIEW"
           confidence < 0.5   → "RETRY"

         Be skeptical. The other system has the same incentives
         you do; if anything looks off, lean REVIEW or RETRY.

USER_QUESTION:
         "How many retiring employees still hold unreturned
          laptops, and what's the laptop value at risk?"

EXECUTED_CHAIN:
         let r = employees
                   .filter(e -> e.age >= 65)
                   .filter(e -> e.assignedLaptop().returnDate == null);
         (r.count(), r.map(e -> e.assignedLaptop().value).sum())

EXECUTION_RESULT: (89, 750000)

SCHEMA_HINTS (sourced from ontology declarations):
   Employee.age.hint = "retirement threshold = 65 inclusive"
   Laptop.returnDate.hint = "null means not yet returned"

Evaluate: does the chain semantically answer the question?
         Check: (a) every NL noun maps to the right entity,
         (b) every NL condition maps to the right filter shape,
         (c) the terminal operators produce the asked quantities,
         (d) edge cases consistent with schema hints.
```

The `SCHEMA_HINTS` block is filtered to only those members the
chain actually used — the judge does not see the full ontology,
only the schema-attached hints relevant to the chain's identifier
set. This keeps the judge prompt focused and prevents
hallucinated hints (the judge cannot make up a hint that is not
in the ontology declaration).

### The three-way verdict

The verdict is intentionally three-way rather than binary:

- **PASS** (confidence ≥ 0.85): the result is returned to the
  user with the confidence value attached as a trust signal.
  No further action.
- **REVIEW** (0.5 ≤ confidence < 0.85): the chain and the result
  are surfaced to the user (rather than silently returned) with
  the judge's rationale, asking the user to verify before
  acting on the number. This is the most product-valuable
  verdict in practice: it converts an "uncertain answer" into a
  "decision request to the human", which is what analytics
  workflows actually need.
- **RETRY** (confidence < 0.5): the judge believes the chain
  does not answer the question. Control transfers back to
  Phase A as per §4.5's outer-retry mechanics, with the judge's
  rationale prepended to the Phase A prompt as feedback.

### Why the heterogeneous-model requirement is non-negotiable

Same-model judges (the same vendor model judging its own
output) exhibit confidence inflation: the judge LLM tends to
agree with the writer LLM because the two share priors. The
empirical case is documented across LLM-as-judge studies. Our
design requires the judge to come from a different vendor
family (e.g., OpenAI write + Anthropic judge, or Anthropic
write + DeepSeek judge). The §6 ablation `JUDGE-HOMO` measures
the accuracy lift of the heterogeneous requirement directly;
we expect a substantial gap (~10 percentage points in REVIEW /
RETRY accuracy).

### Confidence surfacing as UX

The confidence value (regardless of verdict) is surfaced to the
end user as a trust label on the returned answer. For the
running example: "Retiring employees with unreturned laptops:
89 (confidence 87%, judged by Claude 3.5 Sonnet against an
emission by GPT-4o)". This is — to our knowledge — the first
LLM-driven analytics deployment that surfaces a calibrated
trust signal to the analyst, and it is the §6.5 developer
study's primary instrument.

### Why Phase E is a deployment layer, not a substrate component

Phase E, like Phase A.0, is **not part of Invariant 4.0**. The
substrate guarantees identifier validity; Phase E provides a
soft, post-hoc judgment on intent match. The two are
complementary but the boundary is sharp. §4.4 will make this
explicit.

The decision to expose Phase E as a separate, optional,
deployment-layer phase rather than fold it into the substrate
preserves a core paradigm claim of the paper: substrate-level
correctness is structural and unconditional; deployment-level
accuracy is empirical and conditional. The cleaner the
boundary, the easier the §7 positioning against systems
(DIN-SQL Self-Correction, MAC-SQL Refiner, Self-Refine /
Reflexion) whose substrate-vs-deployment boundary is muddied.

---

## 4.8 Where the Loop Connects to the Rest of the System

To close §4, we point briefly at the two adjacent sections.

**To §5 (the VirtualSet interpreter).** Phase D begins where §4
ends. The type-clean chain handed off by Phase C is consumed by the
VirtualSet interpreter (`org.twelve.entitir.ontology.runtime`),
which examines each lambda through the `GCPToSQL` translation
helper (§5.2.1) and executes the chain via one of two paths: a
single SQL statement when every lambda is inside the L1 ∪ L2 ∪ L3
SQL-translation tiers, or a bounded in-memory streaming pipeline
when any lambda falls through. The type information carried by the
chain (the entity-specific receiver types preserved by P2, the
operator semantics established by §3.1) is consumed by the
interpreter — most consequentially in N-hop foreign-key joins
(§5.2.5) and predicate pushdown (§5.2.6) on the SQL path, and in
in-memory predicate evaluation via the GCP interpreter on the
streaming path. The semantic-preservation claims in §5.3 close the
loop: a chain that passes Phase C executes to a result that agrees
with the chain's intended denotation on either path, and the two
paths agree with each other.

**To §6 (Evaluation).** §4 makes three falsifiable claims that §6
tests directly: (i) the headline accuracy gain over baselines is
dominated by Phase C's structured-signal repair, not by static-schema
prompting (RQ1); (ii) the convergence corollary's empirical `k ≤ 3`
at 95p holds (RQ3); and (iii) each prerequisite layer contributes
independently to convergence — removing any one collapses the
empirical convergence rate to baseline levels (RQ5 ablations
A1–A4). Section 6 reports the results.
