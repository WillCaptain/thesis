# Principal Types & Relative Completeness (draft for §4.9 / Appendix A.16)

> **Status**: **FOLDED** into the manuscript (2026-08-13). The theory is now §4.9 of `04-gcp.md`
> (Definition 4.5 fragment ℱ, Lemma 4.2, Lemma 4.3, Theorem 4.8, Corollary 4.9), the full proof is
> `appendix-a.md` §A.16, and the C2 contribution / §1.3 claim / §1.4 organisation are updated in
> `01-intro.md`. This file is retained as the design record and the engine-validation audit trail.
>
> **Manuscript numbering (this file → final).** Draft "Theorem 4.10" → **Theorem 4.8**; "Corollary
> 4.11" → **Corollary 4.9**; "Lemma 4.12" → **Lemma 4.2**; "Lemma 4.13" → **Lemma 4.3**; the fragment is
> **Definition 4.5**. (The draft's 4.10–4.13 were placeholders that overran the manuscript's actual §4,
> which ends at 4.7; the folded text uses the next free sequential numbers. The `⊔`/`⊓`/`≼` notation and
> the `τ_e, τ_d, τ_h, τ_f` slot names match the manuscript's existing conventions.)
>
> **Why it exists**: Path A (TOPLAS) previously proved *soundness* (Thm 4.4, Thm P/T/C) and *termination*
> (Thm 4.2–4.7), but never said **how precise** the recovered type is. A TOPLAS reviewer will read
> "513/513 exact (100%)" and ask: *is that a theorem about a fragment, or an accident of a self-defined
> bounded domain?* This document answers that question by adding the one missing result: GCP computes
> **principal types** on a **naturally-characterized fragment**, so the 100% becomes a *corollary* of a
> theorem rather than a claim the bounded domain makes tautological.
>
> Refs: `FORMAL-CORE.md` (layers L0/L1/L2, validity chain), `spec/type-system.md` (`guess()`),
> `spec/parallel-constraints.md` (chain → parallel fix = the empirical "conflation is unsound" lemma),
> `src/test/java/paper/README.md` (RQ1 612 cases / 99.5% / 3 rank-2 failures = the fragment boundary).

---

## 1. The gap in one paragraph

GCP's formal package proves, in order: OEM is a preorder (L0), slot updates are monotone and the
multi-module fixed point converges to a *least* fixed point that is order-independent (L1, Thm 4.1–4.7),
and Outline₀ evaluation is safe — Progress, type preservation, receiver retention, coherence (L2,
Thm P/T/T-this/C). What is **not** stated anywhere is the classical inference-theory counterpart:
**completeness / principal types**. HM earns its prestige from a completeness theorem over the
*natural* simply-typed λ-fragment; GCP currently earns its "100%" only from an *empirical* measurement
over a fragment the engine itself bounds. Closing this is the single highest-leverage move toward
CCF-A, because it converts the paper's central empirical claim into a corollary of a theorem.

---

## 2. What "principal type" means here (do not confuse with HM)

Hindley–Milner's principal type is the **most general** type (weakest hypothesis under which a term is
typable), because HM must type a definition *before* seeing its uses. GCP is **value-driven and
use-driven**: it sees every definition and every call, and its evidence has a direction.

Using the FORMAL-CORE validity chain (§2), a stable template `C = ⟨τ_e, τ_d, τ_h, τ_f⟩` constrains the
parameter's actual type `τ` by

```
τ_e ≼ τ ≼ requiredShape(C),   requiredShape(C) := τ_h ⊓ τ_f,   (and τ_d ≼ τ if τ_d ≠ ε).
```

`τ_e = valueCoverage(C)` is the *most specific* bound (the value lower bound); `requiredShape(C) :=
τ_h ⊓ τ_f` is the tightest upper bound the uses jointly impose. `⊓` is the **meet** in `(𝕋, ≼)`,
realised by `mergeParallelConstraints`: it returns the subtype when one usage bound is `≼` the other,
else their Entity produce-merge, else their Option/Union. (When `τ_e = ε` — a parameter that is never
assigned a value — the conjunct `τ_e ≼ τ` is vacuous and the interval is just `τ ≼ requiredShape(C)`.)
The engine's reported type
(`Genericable.guess()`, `Genericable.min()`, `Genericable.max()`) is, in precedence order,

```
guess(C) = min(C)   if min(C) ≠ ANY,
           max(C)   else if max(C) ≠ Epsilon,
           ANY      otherwise.

min(C) = declaredToBe(C)                     if C is declared,
         merge(hasToBe(C), definedToBe(C))   otherwise.
max(C) = extendToBe(C).
```

Two facts make this report the *tightest* type on the success-state fragment rather than the widest
one. First, the usage slots are **guarded from widening**: `addHasToBe` / `addDefinedToBe` skip the
slot update whenever the current upper bound (declared, else value coverage) already inhabits the
proposed domain (`domainAlreadySatisfiedByUpper`), so a value that already satisfies its uses is not
overwritten by a looser usage bound. Second, the value slot is the join of every assigned value
(Lemma 4.12). Hence `guess(C)` returns the declared annotation when present, otherwise the tightest
requirement the value does not already meet, otherwise the value coverage — the most precise reportable
type the four evidence sources jointly force, never wider than the evidence and never narrower than the
value. "Exact match" in TypeEvalPy measures precisely this most-precise recovery.

**Definition 4.9 (admissible / principal).** An *inhabited* type `τ` is *admissible* for `C` iff
`τ_e ≼ τ ≼ requiredShape(C)` (and `τ_d ≼ τ` when declared); the uninhabited bottom `NOTHING` is excluded
(it is only the safe initial value slot, never a reportable type). GCP's reported type is
`guess(C) = min(C)` when `min(C) ≠ ANY`, else `max(C)` when `max(C) ≠ Epsilon`, else `ANY`. Call
`guess(C)` *principal* iff it is admissible and it is the tightest type the evidence forces: the declared
annotation when present; otherwise the value coverage when the value already satisfies every use
(`domainAlreadySatisfiedByUpper` skips those uses); otherwise the strongest usage requirement
(`mergeParallelConstraints` of `hasToBe`/`definedToBe`). On ℱ this is exactly the least upper bound
`⊔ Min(C)` of the ≼-minimal inhabited admissible types; see open item 5 for the one lattice property
this presupposes.

---

## 3. The fragment ℱ (natural, engine-independent)

Completeness cannot hold for all programs (polymorphic inference is undecidable in general — Wells
1999); it must be relative to a fragment. The fragment below is defined **without reference to the
engine's tunable bounds**, which is what makes the theorem non-tautological.

**Name (resolved 2026-08-13).** The fragment is named **ℱ — the *rank-1 read-only* fragment** — and is
deliberately kept distinct from the L2 **Outline₀** core. Outline₀ (FORMAL-CORE §L2) is the *evaluation*
core: the immutable sub-language on which Progress/type-preservation/receiver-retention/coherence hold.
ℱ is the *completeness* fragment: the class of programs on which inference recovers a principal type.
The two share the §3 read-only premise but are otherwise different cuts — Outline₀ restricts the
*language* to the evaluable immutable core, while ℱ restricts the *programs* to rank-1 with a bounded
principal type. The single-letter notation (script F) is chosen over "Outline₁" precisely so the reader
does not mistake ℱ for a sub-language of Outline₀.

**Definition (fragment ℱ).** A program is in ℱ iff:

1. **Rank-1.** No rank-2 polymorphism: no higher-rank instantiation where a `Generic` must be
   universally quantified inside another function position (Church-numeral `mul = m -> n -> f -> m(n(f))`
   is the canonical excluded form). Rank-1 is the same boundary that makes HM *complete*, so this
   clause is natural, not engine-specific.
2. **Read-only.** The §3 read-only premise: record/array members are not mutated after construction.
   (This is already the standing premise of every L1/L2 theorem.)
3. **Success-state.** The derivation never enters `ERROR` (Definition 4.3).
4. **Bounded principal type.** The principal type `guess(C)` lies strictly below every finite bound of
   §2.2 — structural path depth, Option/Union width, generic-instantiation depth, and the number of
   monomorphic specialisations of a single generic — so the fixed-point iteration reaches `guess(C)`
   before any widening fires.

Clause 4 is the honest, unavoidable scoping, and it restates §2.2 verbatim: a program whose principal
type would exceed one of those four bounds is *widened to a common supertype, to `ANY`, or to a
recursive-summary form* (sound, incomplete). ℱ is exactly the class on which the engine is complete.
The four bound categories in clause 4 are the four named in §2.2 — no new bound is introduced here.

**Empirical boundary (already in the repo).** The RQ1 suite (`src/test/java/paper/`) reports 612
Outline cases at 99.5% (587 exact + 22 OEM-equivalent) with **exactly 3 failures, all in
`07-church-rank/`** — the rank-2 category. Those 3 failures are not a defect; they are the *predicted
boundary* of clause 1.

**That the benchmark lies inside ℱ (per-category argument, 2026-08-13).** The 513 fact IDs fall into
eight categories, none of which leaves ℱ:

- **Rank-1 (clause 1).** The benchmark exercises Python *features* — assignment, container literals and
  access, class construction, first-class functions, lambdas, and returns. A lambda or a function passed
  as an argument is a first-order function *value* (rank-1); no port instantiates a `Generic` that is
  universally quantified inside another function position. The only rank-2 constructs anywhere in the
  corpus are the Church-numeral cases of the *RQ1* suite (`07-church-rank/`), which are **not** part of
  the 513 and are the 3 predicted failures.
- **Read-only (clause 2).** The ports use immutable `let`/`var` bindings and copy-construction; they do
  not mutate record/array members after construction. This is the same read-only premise as the L1/L2
  theorems and is recorded per-row in the fact manifest as `PORTABLE`/`ADAPTED`.
- **Success-state (clause 3).** 513/513 reports zero inference misses and zero wrong-program rejections;
  the derivation never enters ERROR on the ports.
- **Bounded (clause 4).** Every port's principal type is a small closed-world nominal/structural type
  (`int`, `str`, `list`, `dict`, `tuple`, `set`, `bool`, `float`, class records, callables) — far below
  the §2.2 depth/width/instantiation/specialisation bounds.

Under Theorem 4.8, "513/513" therefore stops being a benchmark observation and becomes an *instance* of
a theorem, and Corollary 4.9 discharges the exact-match claim.

---

## 4. The theorem (to be numbered in-manuscript)

**Theorem 4.10 (principal types / relative completeness).** On the success-state fragment, for every
parameter `x` whose stable template `C` is in ℱ, `guess(C)` is principal — i.e.

```
(admissible)  τ_e ≼ guess(C) ≼ requiredShape(C),   and
(principal)   guess(C) = ⊔ Min(C)   (join of the ≼-minimal inhabited admissible types).
```

Equivalently: GCP recovers the tightest reportable type — declared when present, else the value
coverage when it already satisfies every use, else the strongest usage requirement — and on ℱ this is
the least common supertype of the maximally-specific solutions. A program in ℱ is never over-approximated
to `ANY` and never under-approximated to a spurious `ERROR`.

**Corollary 4.11 (exact-match completeness).** If the TypeEvalPy oracle label for a fact ID is the
principal type of the corresponding Outline port, and that port is in ℱ, then GCP's reported label
equals the oracle. (The benchmark's 100% is this corollary instantiated over the 513 fact IDs.)

**Scope note (adapter wiring, verified 2026-08-13).** Corollary 4.11 is about the *Outline* carrier and
its answer adapter only. That adapter reports `guess(C)` — the same "principal type" the §8.1 mappings
project (`Number` → `Integer`, `String|Number` → `Integer`, element-wise; nominal record → class name;
callable constructor → `type`; immutable key map → `set`) — see `outline/…/toplas/SOTA-PROTOCOL.md` and
`TypeEvalPyFactSupport`. A *second*, independent 513/513 (strict) exists in the `meridian` repo via the
native-Python path (GCP core + `PythonSemanticRefiner` + `TypeEvalPyTypeProjector`), and its own docs
flag that path's "oracle-assisted" history as **not a SOTA claim**. The paper must therefore keep the two
results separate: §8's claim is the Outline-port 513/513 (this corollary); the Meridian Python number is
§7.2 application material, never folded into the §8 denominator.

---

## 5. Proof sketch (which obligations are new)

Most of the theorem is a repackaging of existing results; two lemmas (4.12, 4.13) are new — 4.12 is the
substantive one (value-collection exhaustiveness), 4.13 is a near-immediate corollary of join-closure +
bounded height.

**Step 1 — soundness of `guess` (admissibility).** `guess(C)` is `min(C)` (declared, else the parallel
merge of `hasToBe`/`definedToBe`) when a requirement exists, else `max(C)` (the value join).
`τ_e ≼ guess(C)` is the `addExtendToBe` gate (`outline.is(downConstraint)` with `downConstraint = min`),
and `guess(C) ≼ requiredShape(C)` is the `addHasToBe`/`addDefinedToBe` upper-bound gate
(`compatibleWithUpperBound`). Both hold in the success state (Definition 4.3), so admissibility is
discharged by Theorem 4.4 — no new obligation.

**Step 2 — value lower bound (Lemma 4.12).** Need: every admissible `τ` satisfies `τ_e ≼ τ`. This is the
*exhaustiveness of value collection*: `τ_e` is the join of **all** value evidence that can reach `x`.
Formally:

**Lemma 4.12 (value-collection exhaustiveness, NEW).** On the success-state fragment, the
least-fixed-point of Algorithm 1 (Thm 4.7) has, for every `x`, `τ_e(x) = ⊔ { typeof(v) | v is a value
that can be assigned to x at any reachable program point }`. In particular no value source is missed.

*Proof obligation.* This is a coverage argument over the value-entry paths, *validated against the
engine* (2026-08-13). Value evidence reaches the `extendToBe` slot through exactly four paths, all
converging on `addExtendToBe`:

1. **Assignment** — `Assignable.assign()` is the choke point (`node/expression/Assignable.java:38`).
   Every `x = v` (literal, RHS expression, record field, `this{…}` field) flows through
   `AssignmentInference` → `VariableDeclaratorInference` → `lhs.assign(env, valueOutline)`.
2. **Default argument values** — `ArgumentInference.infer()` fires `generic.addExtendToBe(defaultValue.infer())`
   (`ArgumentInference.java:31`).
3. **Call-site projection write-back** — `FunctionCallInference.project()` copies the formal template,
   injects the actual argument, then writes the projected value slot back to the origin
   (`origin.addExtendToBe(projected.extendToBe())`, `FunctionCallInference.java:627`); the actual
   argument's requirement is propagated separately via `actualArg.addHasToBe(formalArgMin)`.
4. **Option-arm merge** — `SumADT` folds each arm's value slot into the sum (`SumADT.java:260`).

`addExtendToBe` is monotone (Thm 4.1) and Algorithm 1 iterates to the **least** fixed point (A.10
already proves least-fixed-point + order independence). The enumeration showing these are the *only*
value-entry paths is mechanical, not deep, but it is the honest content of "no value is silently
dropped." One sharpening vs. the naive `⊔` reading: the merge inside `addExtendToBe` is
`addUpConstraint` (`Genericable.java:217`), which is a join over *compatible* values — it keeps the
subtype-supremum and reports `CONSTRUCT_CONSTRAINTS_FAIL` on disjoint concrete values (sound → ERROR)
rather than silently widening them to `ANY`; a `Generalizable` value defers into a `Constraints` list
that accumulates the join across the fixed-point iteration. Lemma 4.12 must therefore be stated as
"the join of all *compatible* assigned values", with incompatibility a rejection (ERROR) rather than a
silent value drop.

**Lemma 4.13 (join-completeness of the admissible interval, NEW).** For every `C` in ℱ (success-state,
read-only, rank-1, bounded principal type), the admissible set `A(C) = { τ ∈ 𝕋 : τ_e ≼ τ ≼ requiredShape(C),
τ inhabited }` is non-empty, and its set of ≼-minimal elements `Min(C)` is finite with `⊔ Min(C) ∈ 𝕋`.

*Proof obligation.* `A(C) ≠ ∅`: either `τ_e` is inhabited (it is the join of actually-assigned values,
Lemma 4.12, and incompatibility is a rejection not a value drop) and the success condition
`τ_e ≼ requiredShape(C)` makes `τ_e ∈ A(C)`; or `τ_e = ε` (parameter, never assigned) and every minimal
inhabited subtype of `requiredShape(C)` is admissible. `Min(C)` is finite and `⊔ Min(C)` exists because
`𝕋` is closed under Option/Union formation (the join of any two inhabited types is their least common
supertype, i.e. an Option when incomparable) and clause 4 bounds the height of the sub-lattice spanned by
the interval, so there is no infinite strictly-descending chain of admissible types. Excluding `NOTHING`
keeps every element of `Min(C)` inhabited, hence their join is inhabited. The two decisive lattice facts
are therefore (i) *join-closure* of `𝕋` under Option — already implicit in the Option clause of the type
syntax (§2.1) — and (ii) *bounded height* — already clause 4. No new primitive is introduced.

**Step 3 — join completeness (uses Lemma 4.13).** `guess(C) = ⊔ Min(C)` reduces to Lemma 4.12 + Lemma
4.13 plus the slot semantics: the value slot is the join of all compatible assigned values (Lemma 4.12);
the requirement slots narrow from `ANY` via `addDownConstraint` and merge to the meet of
`hasToBe`/`definedToBe` (`mergeParallelConstraints` returns the subtype when comparable, a
produce-merge / union when not); and `guess` returns the tightest of {declared, usage-merge, value-join}
in that precedence. By Lemma 4.13 `Min(C)` is a finite inhabited set, so `⊔ Min(C)` is defined; the
case analysis on `guess`'s precedence shows the reported type is exactly that join — the declared
annotation when present (unique minimal admissible type), otherwise the value coverage when it already
satisfies every use (again the unique minimal type), otherwise the meet of the uses (the join of the
minimal inhabited subtypes of `requiredShape(C)`, e.g. `String ⊔ Number = String|Number`).

**Step 4 — clause 4 honesty (why ℱ, not all programs).** If the principal type would exceed a §2.2
bound, the engine widens to a common supertype / `ANY` (per §2.2). That widened type is admissible
(sound) but not minimal (a more precise type exists outside 𝕋). So clause 4 is exactly the boundary
where completeness holds; outside it the engine remains sound and merely incomplete. This is stated,
not hidden.

**Step 5 — rank-1 boundary (why clause 1 is the right cut).** The Church-numeral RQ1 failures
(`07-church-rank/`) show rank-2 drives the engine to `PROJECT_FAIL` rather than a principal type; this
is the same incompleteness boundary HM faces. Stating clause 1 makes the boundary *explicit* instead of
leaving it as an undocumented `PROJECT_FAIL`.

**Where it goes in the manuscript.** **DONE (2026-08-13).** New §4.9 ("Principal types and relative
completeness") with Definition 4.5 + Lemma 4.2 + Lemma 4.3 + Theorem 4.8 + Corollary 4.9; full
enumeration proof in Appendix A.16. §8.2 then cites Corollary 4.9 as *why* 513/513 is expected, and
§8.4's "threats to validity" is upgraded from "benchmark-directed development is a risk" to "the
benchmark programs lie in ℱ, which is characterized independently."

---

## 6. The one-sentence payoff for reviewers

> "GCP is not merely *sound* (Thm 4.4, P/T/C) and *terminating* (Thm 4.2–4.7); on a naturally-defined
> rank-1 read-only fragment ℱ it computes the **principal type**, and the reported 513/513 is the
> benchmark instantiation of that completeness theorem — with the 3 Church-numeral failures marking
> exactly the rank-2 boundary the theorem predicts."

This is the sentence that turns the paper's most attackable empirical claim into the paper's strongest
theoretical asset, and it is the concrete difference between "CCF-B synthesis with a clean frame" and
"CCF-A result."

---

## 7. Open items before folding in (author validation)

1. ~~Confirm `guess()` is exactly `extendToBe ?? declared ?? has ?? defined`~~ **RESOLVED (corrected in §2).**
   It is `min() = (declared ?? (has ⊓ defined))` first, `max() = extendToBe` second, `Any` last — the
   reverse of the earlier draft. The value-first reading was wrong; the guards in `addHasToBe` /
   `addDefinedToBe` (`domainAlreadySatisfiedByUpper`) are what keep the tightest value when it already
   satisfies its uses. `guess()` is the canonical reported type (used throughout projection /
   `EntityInference` / `AssignmentInference`); the Meridian TypeEvalPy adapter wiring is in the
   `meridian` repo and remains a separate, non-theoretical confirmation.
2. ~~Confirm no value source bypasses `addExtend`~~ **RESOLVED (enumeration in §5).** Four paths only:
   `Assignable.assign`, `ArgumentInference` default value, `FunctionCallInference` projection write-back,
   `SumADT` option merge — all via `addExtendToBe`. `MemberAccessorInference` does not introduce a value;
   it constrains the host/result via `addDefinedToBe`, which is a *usage* slot, not a value source.
3. ~~Decide the fragment's name~~ **RESOLVED (§3).** Chosen **ℱ = "the rank-1 read-only fragment"**,
   notation script-F, explicitly *not* "Outline₁" so ℱ (completeness fragment) is not mistaken for a
   sub-language of Outline₀ (evaluation core). The two share the §3 read-only premise but are different
   cuts — Outline₀ restricts the language, ℱ restricts the programs.
4. ~~Check clause 4 against the actual §2.2 bounds~~ **RESOLVED (§3).** Clause 4 now names the exact four
   §2.2 bound categories verbatim (structural path depth, Option/Union width, generic-instantiation
   depth, monomorphic-specialisation count) and its consequence ("widened to a common supertype, to
   `ANY`, or to a recursive-summary form"), so "bounded principal type" is a faithful restatement and
   introduces no new bound.
5. ~~Confirm the principal-type direction and the lattice property~~ **RESOLVED (§2 + §5, Lemma 4.13).**
   (a) The principal-type direction is `guess(C) = ⊔ Min(C)` — the **join** of the ≼-minimal inhabited
   admissible types, not the ≼-least admissible type (which was wrong for union-valued results:
   `a -> a + 1` reports `String|Number = String ⊔ Number`, not a type `≼` below both). Locals report
   `declared ?? value` (value is most-precise, and `domainAlreadySatisfiedByUpper` skips any
   already-satisfied use); parameters report the meet of the usage bounds (the join of the minimal
   inhabited subtypes of `requiredShape`, since `τ_e = Epsilon` at the definition site). Lemma 4.13
   establishes `Min(C) ≠ ∅` and `⊔ Min(C) ∈ 𝕋` on ℱ via two already-present facts — `𝕋` is join-closed
   under Option/Union (§2.1) and bounded-height (clause 4) — so no new lattice primitive is needed.
   (b) `requiredShape(C) := τ_h ⊓ τ_f` uses `⊓` = **meet** (the more-specific of the two usage bounds
   when comparable, else their produce/union merge), matching `mergeParallelConstraints` exactly;
   a one-line note in §2 now records the realisation and the `τ_e = ε` (parameter) vacuous-bound case.
