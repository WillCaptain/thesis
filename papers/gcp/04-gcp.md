# 4. Generic Constraints Projection

This section presents **Generic Constraints Projection (GCP)**, the paper's central zero-annotation inference framework. GCP has two phases. **Definition-time constraint construction** analyses a function body once and creates stable four-dimensional *Genericable* templates for its parameters and dependent locals. **Call-time projection** checks a concrete argument against those fixed templates and creates a fresh, call-local specialization of the return type; an ordinary call does not rewrite its function definition. A curried call is different: it produces a new residual function carrying the projected Genericables that remain unsaturated.

Each Genericable records four qualitatively distinct sources of information: values assigned, declarations made, contextual requirements imposed on the variable, and structural operations performed on it. The value dimension is aggregated by join; the two requirement dimensions are aggregated by meet and combined only at projection time. This decomposition avoids collapsing values and requirements into one constraint set. OEM (§3) provides the structural relation used by the framework, and receiver-preserving `this` (§5) extends projection when fluent chains must retain their concrete receiver. The eight theorems, one corollary, and three lemmas in this section establish monotonicity, local and global convergence, conditional soundness, projection termination, multi-module convergence, module-order independence, and — on a naturally-characterised rank-1 read-only fragment — principal types (relative completeness).

The section opens with the motivating diagnosis (§4.1), then introduces the definition-time Genericable model (§4.2), the four update operators (§4.3), the projection function and ERROR state (§4.4), the higher-order projection flow for polymorphic instantiation (§4.5), the inference algorithm proper (§4.6), and the multi-module fixed-point algorithm (§4.7). Formal guarantees are stated as theorems with proof sketches in §4.8–§4.9; full proofs are deferred to Appendix A.

## 4.1 Motivation: Four Sources, Four Dimensions

Classical constraint-based inference [@milner-1978; @pottier-remy-2005] generates a single set of type equalities or sub-type inequalities and solves them simultaneously via unification. This works for Hindley–Milner languages where every constraint encodes the same relation. In a dynamic-language setting it produces spurious conflicts. The reason is that the inference pass encounters *four qualitatively distinct sources* of type information at the same variable, each carrying a different intent:

- **Value source.** What value did the parameter slot actually hold? In Outline, `slot := 42` requires the slot to be able to carry at least `Int`. The information is a *lower bound* — the parameter's eventual type must dominate every value that flowed in.

- **Declaration source.** What did the programmer explicitly annotate? `x : Number` fixes a *declaration anchor*. Unlike the other three sources, this one is asserted once and is not iteratively refined; it acts as a fence that other dimensions must respect.

- **Contextual source.** What type does the surrounding definition require `x` to satisfy? In `let y : Number = x`, the assignment requires `x` to be usable as `Number`. This is a requirement on `x`, not an observed value flowing into it. Contextual requirements compose by meet.

- **Structural source.** How was the parameter accessed inside the body? `x.name` requires `x` to have a `name` field; `x + 1` requires it to support arithmetic. Aggregated by meet, the information is an *upper bound* describing the minimum structural shape `x` must satisfy.

A single-constraint-set approach treats all four sources as the same kind of fact. Consider a definition in which `x` is assigned into a variable requiring `{name : String}` and later accessed as `x.age`. Equality-based unification tries to equate the two partial shapes. GCP instead records independent provenance: one contextual requirement and one structural requirement. Their meet is the single shape `{name : String, age : Int}` that a future concrete argument must satisfy. The definition remains generic until a call projects a real argument against this shape.

GCP's central design move is to make this orthogonality explicit. Each unresolved parameter is modelled as a *Genericable* carrying four parallel constraint slots. Each slot is updated by its own lattice operation: join for value coverage, meet for contextual and structural requirements, and single assignment for declarations. Definition-time slots evolve independently; a call-time projection combines them only to verify and specialize a fresh call-local instance.

### 4.1.1 Why Four Slots Are Necessary

The four-slot product is not an aesthetic choice. The Outline Genericable regression suite isolates each slot and then recombines them; the following cases are the minimal witnesses that collapsing any slot loses either precision or soundness of projection.

**Declaration is not a meet requirement.** With `let f = x : Integer -> x`, the call `f("some")` fails projection while `f(100)` succeeds and returns `Integer`. The annotation is a fence, not another meet operand: folding `declaredToBe` into `hasToBe` would treat a programmer assertion as a soft requirement and admit arguments that the declaration forbids, or force declaration and context into a single upper bound that rejects legitimate specializations.

**Value coverage is not a contextual requirement.** With

```outline
let f = x -> { x = 10; x };
f("some");   // PROJECT_FAIL
f(100);      // Integer
```

the body assignment raises `extendToBe(x)` to `Integer`. The failing call is rejected because the actual does not cover the definition-time values already committed in the template; it is not rejected because a context expected `String`. Merging `extendToBe` into `hasToBe` inverts the polarity of evidence and produces the wrong ERROR locus.

**Contextual requirement is not structural access.** With

```outline
let f = x -> {
  var y = "str";
  y = x;
  x
};
f("some");   // String
f(100);      // PROJECT_FAIL
```

the assignment `y = x` meets `hasToBe(x)` to `String` without ever reading a field of `x`. A system that only accumulates structural accesses misses this requirement.

**Structural access is not contextual assignment.** With `let f = x -> x + 1`, both `f("some")` and `f(100)` succeed under Outline's `String|Number` addable profile, and `definedToBe(x)` records the operator demand. No contextual assignment is present; a three-slot design that collapses structure into context cannot distinguish "must be usable as `τ`" from "must support operation `op`".

**Contextual and structural requirements must remain parallel.** The combined case of §1.1,

```outline
let f = x -> {
  var y = { name = "will" };
  y = x;
  let age = x.age - 1;
  age
};
```

stabilises with `hasToBe(x) = {name : String}`, `definedToBe(x) = {age : …}`, and `requiredShape(x)` containing both fields. The implementation reports zero definition-time errors: the two meets do not unify into a single equality. Collapsing them into one slot either spuriously conflicts when the partial shapes are unequal under unification, or loses the provenance that later diagnostics and projection need.

**Calls must not rewrite the template.** Independently of slot count, a mutable shared template fails multi-call reuse. The residual/curried case

```outline
let f = x -> y -> { y = "Noble"; y = x; y };
let g = f("Will");   // residual String -> String
g("Zhang");          // String
f(20, "Zhang");      // PROJECT_FAIL at the Int actual
```

and the independent reference projections `add<String>` / `add<Number>` of a single `add = <a>(x:a, y:a) -> x + y` both require that successful specializations leave the definition template unchanged. Fresh projection sessions (§4.4) are therefore part of the necessity argument, not an implementation detail.

## 4.2 The Genericable Constraint Model

The Genericable is the central object of the inference state.

**Definition 4.1 (Definition-time Genericable).** A Genericable template for a parameter `x` is a tuple

```
C(x) = ⟨ τ_e, τ_d, τ_h, τ_f ⟩
```

where `τ_e, τ_h, τ_f ∈ 𝕋` are constraint values in the type lattice, and `τ_d ∈ D = {ε} ∪ 𝕋 ∪ {DECL_CONFLICT}` ranges over the declaration domain. The sentinel `ε` denotes "no declaration"; `DECL_CONFLICT` denotes an inconsistent multi-declaration state. The four slots and their roles are summarised in the table below.

\begin{table}[t]
\centering
\caption{Four Genericable slots of a definition-time template $C(x)$.}
\label{tab:gcp-four-slots}
\small
\begin{tabular}{@{}
  >{\ttfamily}l
  c
  >{\ttfamily}l
  l
  >{\raggedright\arraybackslash}p{0.18\linewidth}
  >{\raggedright\arraybackslash}p{0.34\linewidth}
  @{}}
\toprule
Slot & Symbol & Initial & Update & Direction & Role \\
\midrule
extendToBe & $\tau_e$ & NOTHING & $\tau_e := \tau_e \sqcup \tau$
  & rises from $\bot$ by join
  & value coverage from assignments and Genericable flows in the function definition \\
declaredToBe & $\tau_d$ & $\varepsilon$ & $\tau_d := \tau$ (once)
  & single assignment
  & declaration anchor, fenced by $\varepsilon$ / \texttt{DECL\_CONFLICT} \\
hasToBe & $\tau_h$ & ANY & $\tau_h := \tau_h \sqcap \tau$
  & descends from $\top$ by meet
  & contextual requirement from definition-time expected-type use \\
definedToBe & $\tau_f$ & ANY & $\tau_f := \tau_f \sqcap \tau$
  & descends from ANY by meet
  & structural requirement from access patterns \\
\bottomrule
\end{tabular}
\end{table}

The directionality is the central technical commitment of GCP. `τ_e` rises from `NOTHING` by join and records the least common supertype covering values or Genericables assigned in the definition. `τ_h` and `τ_f` descend from `ANY` by meet: both are requirements that a concrete call-time argument must satisfy, but they retain distinct provenance for diagnostics and projection. The declaration `τ_d`, when present, is a stable anchor between value coverage and the required shape.

The initial definition-time state `C_def^{(0)} = ⟨ NOTHING, ε, ANY, ANY ⟩` is unconstrained: no value has flowed into the local template, no declaration is given, and neither contextual nor structural use has imposed a requirement. The template is fixed when its enclosing function definition has converged.

### 4.2.1 Worked Trace: From Source to Stable Template to Projection

We now close the loop on the §1.1 / §4.1.1 combined example. Write

```outline
let f = x -> {
  var y = { name = "will" };
  y = x;
  let age = x.age - 1;
  age
};
f({ name = "Ada", age = 30, gender = "F" });
f({ name = "Will" });
```

**Definition-time construction (R1–R4).** Parameter `x` starts as `⟨ NOTHING, ε, ANY, ANY ⟩`. The assignment `y = x` fires R3 and sets `τ_h := {name : String}`. The access `x.age` fires R4 and sets `τ_f := {age : ANY}` (refined by the surrounding arithmetic to a numeric field). No declaration and no body assignment touch `τ_d` or `τ_e`. The converged template is therefore

```
C_def(x) = ⟨ NOTHING, ε, {name : String}, {age : …} ⟩
requiredShape(x) = {name : String, age : …}
```

exactly as asserted by the Genericable suite: both requirement slots are inhabited entities, and their meet-shaped minimum contains both fields.

**Call-time projection (R5).** The first call creates a fresh session, sets `τ_x' = norm(τ_e ⊔ τ_v)` with `τ_v = {name : String, age : Int, gender : String}`, and checks `τ_e ≼ τ_x' ≼ requiredShape(x)`. The width-supertype actual satisfies the required shape; the session specializes the return to a numeric type and is discarded. The second call projects again from the *same* `C_def(x)`; its actual lacks `age`, so the validity chain fails and the engine reports `PROJECT_FAIL` at the call site. The definition template is unchanged between the two calls — the same contract exercised by the multi-defined regression `f({name, age, gender})` / `f({name})` in the Outline test corpus.

**What a single-set baseline does wrong.** Unifying `{name : String}` with `{age : …}` as equalities either fails inside the body (spurious definition-time ERROR) or collapses the parameter to a single rigid shape that cannot accept the extra `gender` field at the first call. GCP's meet-composed `requiredShape` accepts width-supertype actuals while still rejecting under-shaped ones.

## 4.3 Constraint Update Operations

The four sources contribute through four update operators, each acting on a single slot.

```
(1) addExtend(τ)    :  τ_e := τ_e ⊔ τ
        // join: cover definition-time values
(2) addDeclared(τ)  :  τ_d := τ
        // single-assignment, ε → τ
(3) addContext(τ)   :  τ_h := τ_h ⊓ τ
        // meet: refine contextual requirement
(4) addStructure(τ) :  τ_f := τ_f ⊓ τ
        // meet: refine structural requirement
```

`addExtend` collects value coverage by join. `addContext` and `addStructure` collect independent requirements by meet. In the implementation their historical method names remain `addHasToBe` and `addDefinedToBe`; the calculus names their roles rather than their API spelling. `addDeclared` is a single-shot operator: if `τ_d = ε`, it transitions to the supplied `τ`; if `τ_d ≠ ε` and the supplied `τ` differs, the slot transitions to `DECL_CONFLICT` and projection in §4.4 reports a declaration error.

The contextual meet is the mechanism that preserves definition-time requirements without collapsing them into actual values. In `let y : {name : String} = x`, the assignment adds `{name : String}` to `τ_h(x)`. A second context requiring `{age : Int}` meets with it, yielding the shape `{name : String, age : Int}`. Actual arguments are not accumulated into `τ_h`: every ordinary call instead creates a fresh projection session (§4.4), so repeated calls such as `f(10)` and `f(1.5)` cannot contaminate one another or rewrite the definition template.

The structural meet is the corresponding move on the upper bound. Two structural accesses `x.name` and `x.age` contribute `{name : …}` and `{age : …}` to `τ_f(x)`; their meet is the record whose field set is the union of the two and whose common-field types are the field-wise meet. The behaviour is the content of Lemma 4.1.

**Lemma 4.1 (Structural-meet field interpretation).** In a read-only structural lattice, if `τ_1 = {f_1, …, f_m}` and `τ_2 = {g_1, …, g_n}`, then `τ_1 ⊓ τ_2` has field set `fields(τ_1) ∪ fields(τ_2)`; for any common field `f`, the field type is `τ_1.f ⊓ τ_2.f`. If for some common field the field-wise meet is uninhabited (e.g., `Int ⊓ String = NOTHING` at a position that cannot accept `NOTHING`), the structural constraint is unsatisfiable; the engineering implementation transitions to ERROR or, under an explicit fallback strategy, widens to `ANY`.

**Proof sketch.** In structural subtyping, `τ ≼ σ` iff `fields(σ) ⊆ fields(τ)` and the common-field types satisfy the corresponding subtype relation field-wise. `τ_1 ⊓ τ_2` is the greatest type that is simultaneously a subtype of both, so its field set must contain `fields(τ_1) ∪ fields(τ_2)` (taking the field-fewest satisfier); for any common field `f`, the field type must simultaneously satisfy `τ_1.f` and `τ_2.f`, hence `τ_1.f ⊓ τ_2.f`. Uninhabited common-field meets correspond to an unsatisfiable structural shape. The full statement is proved in Appendix A.4. QED.

Lemma 4.1 is the algebraic content of both requirement dimensions: contextual and structural demands compose by field union and pointwise meet, exactly as one would expect from row-polymorphic record calculi but stated explicitly because the field-uninhabitability case is what triggers the ERROR transition in §4.4.

## 4.4 Stable Templates, Call-Time Projection, and ERROR

The four slots are propagated while the enclosing function definition is inferred. Once that definition reaches a fixed point, its Genericables are stable templates. An ordinary call does not add the actual argument to those slots. Instead, it starts a fresh projection session, copies the template graph, checks the actual argument against the copied template, and substitutes the call-local result through the dependent return type.

Define the two composed views of a definition-time template:

```
valueCoverage(x) := τ_e
requiredShape(x) := τ_h ⊓ τ_f
```

For a call-local projected parameter `x'`, with inferred static type `τ_x'`, the validity chain is:

```
τ_e ≼ τ_x' ≼ τ_d ≼ requiredShape(x)      when τ_d ≠ ε
τ_e ≼ τ_x' ≼ requiredShape(x)             when τ_d = ε
```

The first relation records that the specialization covers values already represented in the definition template; the final relation verifies that it satisfies every contextual and structural requirement. For an ordinary call with actual value `v : τ_v`, the fresh session deterministically sets `τ_x' = norm(τ_e ⊔ τ_v)`, the canonical least type covering both definition-time values and this actual. This session-local join does not update definition-time `τ_e`. Projection succeeds only if this `τ_x'` satisfies the applicable validity chain; consequently `τ_v ≼ requiredShape(x)` and, when declared, `τ_v ≼ τ_d`. Template stabilisation itself requires `τ_e ≼ τ_d ≼ requiredShape(x)` when declared and `τ_e ≼ requiredShape(x)` otherwise; an infeasible template enters ERROR before calls are projected.

Figure \ref{fig:gcp-constraint-geometry} visualises the mixed update directions and the canonical call-local join.

\begin{figure*}[t]
\centering
\resizebox{\textwidth}{!}{\input{../figures/fig-02-constraint-geometry.tex}}
\caption{Mixed-direction constraint geometry for a definition $f(x)$. Definition-time evidence builds $\tau_e$ (joined from \texttt{NOTHING}); a call projects the actual $\tau_v$ into the session-local coverage $\tau_x'=\mathrm{norm}(\tau_e\sqcup\tau_v)$. The definition constraints chain is $\tau_e\preceq\tau_d\preceq\mathrm{requiredShape}(x)$; projection verifies $\tau_e\preceq\tau_x'\preceq\tau_d\preceq\mathrm{requiredShape}(x)$. Contextual and structural requirements meet on the right into $\mathrm{requiredShape}(x)=\tau_h\sqcap\tau_f$.}
\label{fig:gcp-constraint-geometry}
\end{figure*}

The projection calculus uses three algebraic auxiliaries on the OEM preorder. They are partial by design: outside the success fragment the engine reports ERROR rather than inventing a total lattice.

**Definition 4.1b (Compatible join and meet).** Types `τ` and `σ` are *OEM-compatible* when there exists a type that is an OEM upper (resp. lower) bound of both under the fragment of Rules R1–R8 that applies to their common constructors. When they are compatible, `τ ⊔ σ` denotes a least OEM upper bound and `τ ⊓ σ` a greatest OEM lower bound on that fragment; for read-only records, Lemma 4.1 fixes the meet. When they are incompatible, the corresponding operation is undefined and any update or projection that requires it enters ERROR (Definition 4.3). We do **not** claim that `(𝕋, ≼)` is a complete lattice; Theorems 4.1–4.7 are stated only on the success-state subspace where every encountered join/meet is defined and the algebraic laws required by those theorems hold.

**Definition 4.1c (OEM equivalence and canonicalization).** Write `τ ≃ σ` when `τ ≼ σ` and `σ ≼ τ`. The relation `≃` is an equivalence on the success fragment. A fixed, deterministic function `norm : 𝕋 → 𝕋` selects one representative from each `≃`-class (in the implementation: the engine's structural normal form after constructor sorting and shared-node canonicalization). Deterministic projection depends on `norm`, not on the preorder alone.

**Definition 4.2 (Projection function).** Let `C_def(x)` be a stable definition-time template and let `τ_v` be an actual argument type. `project(C_def(x), τ_v)` creates a fresh projection session, sets `τ_x' = norm(τ_e ⊔ τ_v)`, and returns the substitution `σ = [x ↦ τ_x']` if this least coverage type satisfies the applicable validity chain. Projection returns `ERROR` if the join is undefined or the chain fails. For nested Genericables, variance-aware traversal applies the same least-update rule recursively and returns the canonical least session fixed point. The function's result type is then specialized as `σ(R)`, where `R` is the definition-time return type.

**Definition 4.3 (ERROR state).** GCP reports ERROR when (a) a contextual or structural meet is uninhabited, (b) a stabilised template fails its feasibility chain, (c) the canonical call-local coverage `τ_e ⊔ τ_v` is undefined or fails the applicable validity chain, or (d) `addDeclared` writes a second, inconsistent declaration, producing `DECL_CONFLICT`. ERROR is terminal for the affected inference or projection session. The formal results below are stated on their success-state subspaces.

**Definition 4.4 (Residual projected function).** A partial (curried) call projects the supplied arguments in a fresh session and returns a new residual function whose remaining parameters are the unsaturated Genericable copies and whose return template carries the resulting substitution. The original function template is unchanged. Subsequent application projects the residual function, not the original definition.

Figure \ref{fig:gcp-two-phase} summarises the resulting definition/call phase boundary. This separation gives GCP its reusable generic behaviour: one inferred function definition can be projected repeatedly against distinct arguments without one ordinary call changing the definition against which the next call is checked. The paper formalizes this non-mutating ordinary-call contract. An engineering write-back that may merge a projected copy into the source Genericable in some inference passes is ignored for the calculus; the formal object of study is the stable template plus a disposable projection session.

\begin{figure*}[t]
\centering
\resizebox{\textwidth}{!}{\input{../figures/fig-01-two-phase.tex}}
\caption{Two-phase GCP semantics. Definition-time evidence converges to a stable Genericable template. An ordinary call projects a fresh copy and discards the session without writing back. A partial call yields a new residual function value that re-enters definition-time evidence as its own definition; the original template remains unchanged.}
\label{fig:gcp-two-phase}
\end{figure*}

## 4.5 Higher-Order Projection Flow for Polymorphic Instantiation

The basic four-dimensional propagation handles first-order parameters. Higher-order functions — those with parameters that are themselves functions — need a second mechanism: a *higher-order projection flow* that carries type information through nested generic positions inside a single fresh session. (We avoid the bare term "bidirectional projection" here to prevent confusion with Pierce–Dunfield bidirectional *type checking*, which is a synthesis/checking discipline rather than a call-session flow; OEM's own `tryIamYou` / `tryYouAreMe` protocol in §3.3 is a third, unrelated use of "bidirectional.")

Consider the polymorphic higher-order helper

```outline
lift = sel -> pred -> entity -> pred(sel(entity))

get_test_score = student -> student.test.score
is_passing     = s -> s >= 60
check_pass     = lift(get_test_score)(is_passing)
```

When `check_pass(alice)` is invoked with `alice : {test : {score : Int}}`, the engine must connect three layers: the outer `entity` parameter, the middle `sel : entity -> X` and `pred : X -> Bool`, and the structural demand `entity.test.score` revealed by composing `sel` with `pred`. Higher-order projection flow handles the connection in two directions inside one session, shown in Figure \ref{fig:gcp-bidirectional}. **Forward flow** instantiates a fresh copy of the definition-time `entity` Genericable with `alice`'s actual shape and checks that the shape satisfies the stable required template. **Backward flow** follows the body constraints from `pred(sel(entity))` into `sel`'s return and, through `sel`'s typing rule, into the copied `entity` template's structural requirement within the projection session. The original `entity` Genericable remains a reusable definition template; only the projection session contains `alice`'s concrete specialization and backward-flow refinements.

The same session-local discipline is exercised by the first-order higher-order suite case `let f = (x, y) -> y(x); f(10, x -> x * 5)`, which projects to `Integer` with an empty error set, and by the independent residual projections `add<String>` / `add<Number>` of a single polymorphic adder — each specialization is a fresh session over an unchanged definition template.

\begin{figure*}[t]
\centering
\resizebox{\textwidth}{!}{\input{../figures/fig-03-bidirectional.tex}}
\caption{Higher-order projection flow for \texttt{lift}. Forward flow supplies the concrete argument to a copied \texttt{entity} template; backward flow carries the body requirement through \texttt{pred} and \texttt{sel} inside the same projection session. The stable definition template remains unchanged.}
\label{fig:gcp-bidirectional}
\end{figure*}

The higher-order flow's value is isolation under reuse. The Outline regression suite composes the *same* `lift` and `get_score` with two predicates that demand incompatible middle shapes:

```outline
let lift = sel -> pred -> entity -> pred(sel(entity));
let get_score  = player -> player.test;
let is_passing = n -> n.points >= 60;   // wants .points
let is_ace     = n -> n.score  >= 90;   // wants .score
let check_pass = lift(get_score)(is_passing);
let check_ace  = lift(get_score)(is_ace);
let alice = { name = "Alice", test = { score = 85, gpa = 3.5 }, rank = 3 };
let pass = check_pass(alice);   // PROJECT_FAIL: test has score/gpa, not points
let ace  = check_ace(alice);    // succeeds
```

Inference reports exactly one ERROR, on `check_pass(alice)`. Critically, `get_score` stays polymorphic (it is *not* polluted with `points`), and `check_ace` requires `score` without inheriting `is_passing`'s `points` demand. A single-set unifier that equated `lift`'s middle type across both compositions would either mark `get_score` / `alice` wrongly or force `check_ace` to demand `points`. Fresh projection sessions keep the compositions separate; failure stays at the committing call site, not inside the reusable helpers.

**Theorem 4.5 (Projection termination).** The projection algorithm terminates in finitely many steps on inputs whose nested-generic structural depth is bounded.

**Proof sketch.** Each projection step descends one level into a generic constructor and updates a bounded number of constraint variables, each of which can change its state at most `|𝕋|` times by the lattice height bound (cf. Theorem 4.2 below). With nesting depth bounded by `d` and `k` type variables, the total number of state changes is bounded by `O(N · |𝕋| · k)`; algorithm termination follows. The full proof is in Appendix A.7. QED.

## 4.6 The Type Inference Algorithm

The complete inference algorithm composes the four update operators of §4.3 with the projection of §4.4 and the higher-order projection flow of §4.5. Its operation on a representative set of constructs is given below; we limit the discussion to the rules needed for the soundness theorem in §4.8.

**(R0) Declaration — declaredToBe.** If a parameter `x` carries an annotation `τ`, binding the parameter calls `addDeclared(x, τ)` once. A conflicting second declaration transitions the template to `DECL_CONFLICT`.

**(R1) Lambda — initialise parameter Genericables.** For each function parameter `x` in `x -> body`, initialise `C(x) = ⟨ NOTHING, ε, ANY, ANY ⟩`. Subsequent inference rules visiting the body collect contributions to the four slots.

**(R2) Assignment — extendToBe.** A slot-mutating assignment `slot := τ` in an Outline mutable parameter slot calls `addExtend(slot, τ)`. A Python parameter-name rebinding `x = τ` is *not* propagated to the entry-parameter Genericable; it is modelled as a fresh local binding `x_local`, and the entry parameter's `τ_e` is unaffected. This distinction is the carrier-semantic boundary referenced in §2.1.

**(R3) Contextual use — hasToBe.** When a Genericable `x` is consumed by a definition-time context that expects `τ`, the rule calls `addContext(x, τ)`. For example, in `let y : τ = x`, the assignment records `τ_h(x) := τ_h(x) ⊓ τ`. Multiple contexts meet into a joint requirement. A raw actual argument at `f(arg)` is not an R3 update: it is supplied only to the fresh projection session of R5.

**(R4) Structural access — definedToBe.** A field access `x.name` calls `addStructure(x, {name : ANY})`. An operator use `x + 1` calls `addStructure(x, NumericLike[Int])` under the conservative-numeric policy of the Outline carrier; under a Python carrier supporting `__add__` overloads, the constraint is the Protocol-level `Comparable` or `Addable` profile rather than a literal-numeric type.

**(R5) Function call — fresh projection.** When `f(arg)` is encountered, inference copies the current definition-time parameter snapshot into a fresh session and evaluates `project(C(param), infer(arg))` according to Definition 4.2. On success, it specializes the copied return type through the resulting substitution; on failure, it reports a typed error. The session is discarded after an ordinary call. A partial application instead returns the residual projected function of Definition 4.4. During fixed-point construction the copied source may be a current, not-yet-converged snapshot; the soundness theorem below concerns projection from the converged `C_def`.

Rules R0–R5 together form the inner loop of a single-module pass. The fixed-point algorithm of §4.7 wraps the inner loop to handle inter-module dependencies.

### 4.6.1 Outline₀: From Algorithmic Rules to a Typing Judgement

To keep classical verification neat, we distinguish the *inference algorithm* (R0–R5 / Algorithm 1) from a *core calculus* **Outline₀** on which Progress and type preservation are stated. Outline₀ comprises literals, variables, λ-abstraction and application, `let`/`var` binding, record construction and field access, sequencing, `this`, and `this{…}`. Modules, `async`, and Poly overload selection lie outside Outline₀.

On Outline₀ we use three cooperating judgements (full rules in Appendix B):

```
Γ ⊢_def e ▹ Σ
        definition-time Genericable construction (R0–R4)
Σ; τ_v ⊢_proj e_f ▹ τ_r
        fresh call-time projection (R5 / Definition 4.2)
Γ ⊢ e : τ
        expression typing (uses stable Σ at applications)
```

The expression rules are standard except at application, which *always* goes through projection:

```
Γ ⊢ e₁ : τ₁ → τ₂
Γ ⊢ e₂ : τ_v
Σ_{e₁}; τ_v ⊢_proj e₁ ▹ τ_r
──────────────────────────────── (T-App)
Γ ⊢ e₁(e₂) : τ_r
```

T-MethodEntry introduces `this : This(τ_recv, τ_def)` when checking a method body; T-This and T-ThisExtend are as in §5.3. The algorithmic reading R0–R5 realises these judgements on the success-state fragment; Theorem 4.4 remains the projection-soundness result for L1 inference, while Theorems P–C below are the L2 classical package for Outline₀ only.

## 4.7 The Multi-Module Fixed-Point Algorithm

For multi-module programs, GCP runs the rules of §4.6 in an outer fixed-point loop. The loop visits modules in any order, re-running inference on each until no Genericable in any module changes state.

```
Algorithm 1 — Multi-module fixed-point inference
Require: a set M of modules
Ensure:  inferred types for every parameter in every module

  1: Initialise: for each module m ∈ M, create LazySymbol
                  placeholders for every parameter, with
                  C(x) = ⟨ NOTHING, ε, ANY, ANY ⟩
  2: repeat
  3:    changed ← false
  4:    for each m ∈ M do
  5:        inferred ← inferModule(m, currentState)
                  // apply R0–R5 of §4.6
  6:        newState ← oldState(m) ⊔info inferred
                  // monotone per-slot accumulation
  7:        if newState ≠ oldState(m) then
  8:            changed ← true
  9:            oldState(m) ← newState
 10:        end if
 11:    end for
 12: until ¬changed ∨ maxRounds reached
 13: return inferred types
```

Here `⊔info` is the product-information accumulation: join on `τ_e`, meet on `τ_h` and `τ_f`, and the declaration-domain update on `τ_d`. The result type of an R5 projection may become an operand of a caller-side R2–R4 update, so `inferModule` is a state-dependent transfer over the current global snapshot even though R5 never writes into the callee template itself.

`LazySymbol` is the mechanism for forward references: when module `A` mentions a name defined in module `B`, the inference in `A` is allowed to reference the symbol without first running `B`. Subsequent fixed-point rounds resolve the placeholder once `B` has been processed. The parameter `maxRounds` is an engineering safety net; in success-state runs of the algorithm it never triggers, and the algorithm reaches its fixed point in `O(M · N · |𝕋|)` module-evaluation events with `O(N · |𝕋|)` effective Genericable state changes (Theorem 4.6 below).

## 4.8 Formal Guarantees

The full formal results of GCP are stated below with proof sketches. Complete proofs are deferred to Appendix A.3–A.10.

**Theorem 4.1 (Monotonicity).** On the success-state subspace, definition-time constraint construction is monotone in the product information order: `addExtend` only raises `τ_e` by join; `addContext` and `addStructure` only tighten `τ_h` and `τ_f` by meet; `addDeclared` writes once from `ε` to a determined type. Call-time projection operates on a fresh copy of this state and does not alter the definition-time order.

**Proof sketch.** Direct case analysis on the four operators under the mixed-direction product order: the `τ_e` coordinate follows `≼`, while `τ_h` and `τ_f` follow its dual. Projection is excluded because it constructs a session-local copy rather than updating the definition-time state. Full proof in Appendix A.3. QED.

**Theorem 4.2 (Local convergence).** For a single parameter, definition-time constraint construction converges in `O(|𝕋|)` steps under the success-state subspace. Specifically: `τ_e` rises from `NOTHING` at most `|𝕋|` times; `τ_h` and `τ_f` descend from `ANY` at most `|𝕋|` times; `τ_d` is written at most once. The total effective state changes are bounded by `3 · |𝕋| + 1`.

**Proof sketch.** By Theorem 4.1, each dimension can transition along a strictly monotone chain in the lattice. Lattice height is bounded by `|𝕋|` (the engineering bounds of §2.2 enforce this), so each dimension stabilises in at most `|𝕋|` steps. Full proof in Appendix A.5. QED.

A consequence is that definition-time iteration starts from the least-information state `C_def^{(0)} = ⟨ NOTHING, ε, ANY, ANY ⟩` in the mixed-direction product order and reaches a fixed point: every effective update advances one coordinate, and finite height rules out an infinite advancing chain. This argument requires only the structurally compatible success-state fragment, not a claim that the partial OEM operations form a complete lattice.

**Theorem 4.3 (Global convergence, single module).** For a single module containing `N` parameters, the inference algorithm terminates in `O(N · |𝕋|)` effective constraint updates.

**Proof sketch.** Each of the `N` parameters contributes at most `O(|𝕋|)` updates by Theorem 4.2; the sum is `O(N · |𝕋|)`. Full proof in Appendix A.6. QED.

**Theorem 4.4 (Projection soundness, conditional).** Under the read-only premise (fields and array elements treated as read-only; invariant in mutable positions), the carrier-language scope restriction (Outline parameter-slot semantics; Python parameter-name rebinding modelled as a fresh local binding), and the success-state premise (the template has not entered ERROR), if a call-time session successfully derives `project(C_def(x), τ_v) = σ`, then its canonical call-local type `τ_x' = norm(τ_e ⊔ τ_v)` satisfies the applicable validity chain. Consequently the actual argument satisfies the stable required shape (and the declaration fence, when present), while variance-aware substitution makes `σ(R)` a safe approximation of the runtime result. The definition template `C_def(x)` is unchanged by the ordinary-call projection.

**Proof sketch.** Definition 4.2 supplies the canonical least call-local coverage `τ_x' = norm(τ_e ⊔ τ_v)` below the applicable declaration and required-shape bounds. Transitivity therefore gives `τ_v ≼ requiredShape(x)` and, when declared, `τ_v ≼ τ_d`. Variance-aware substitution propagates `τ_x'` through the copied return template; Appendix Lemma A.3 establishes determinism and the required substitution property. The read-only premise preserves structural reasoning, and session locality preserves the original definition template for later calls. Outside the stated premises, the engine widens to `ANY` or transitions to ERROR. Full proof in Appendix A.8. QED.

**Theorem 4.5 (Projection termination, restated).** Repeated from §4.5 for completeness: the projection algorithm on bounded-depth nested generics terminates in `O(N · |𝕋| · k)` steps. Full proof in Appendix A.7.

**Theorem 4.6 (Multi-module convergence).** For `M` modules containing `N` parameters in total, Algorithm 1 reaches its fixed point in `O(M · N · |𝕋|)` module-evaluation events, while the number of *effective Genericable state changes* is `O(N · |𝕋|)`.

**Proof sketch.** We separate the two cost measures. Each of the `N` parameters contributes at most `O(|𝕋|)` effective state changes by Theorem 4.2, so the whole run admits at most `O(N · |𝕋|)` productive Genericable updates. Call an outer sweep *productive* if at least one Genericable advances during it; productive sweeps are therefore bounded by `O(N · |𝕋|)` (plus one final non-productive sweep that detects convergence). Each sweep re-evaluates all `M` modules, so the number of module-evaluation events is `O(M · N · |𝕋|)`. The informal bound "outer iterations ≤ `|𝕋|`" is incorrect: a single sweep may advance several Genericables at once. Full proof in Appendix A.9. QED.

**Theorem 4.7 (Order-independence).** When every complete sweep reprocesses all constraints, the variance-aware projection and resulting module transfers are deterministic and monotone on the success-state fragment, the encountered join/meet operations are commutative, associative, and idempotent, `maxRounds` does not prematurely truncate, and the run does not enter ERROR, the converged Genericable templates are independent of the order in which modules are visited by Algorithm 1.

**Proof sketch.** Model each module as a state-dependent transfer `U_m(Σ)` whose inference includes deterministic R5 projection over the current callee snapshots and whose output is accumulated by `⊔info`. Variance-aware least projection makes these successful-state transfers monotone; accumulation makes them inflationary. Every productive complete sweep therefore consumes at least one of the finitely many strict coordinate advances, and the first subsequent non-productive sweep terminates. Finite chaotic iteration from the least-information environment reaches the same least common fixed point under any module order satisfying the hypotheses. If `maxRounds` truncates or ERROR is reached, the run is explicitly outside the claim. Full proof in Appendix A.10. QED.

### 4.8.1 Classical Safety on Outline₀ (Layer L2)

Theorems 4.1–4.7 concern the *inference* layer. Separately, Appendix B gives a big-step semantics `ρ ⊢ e ⇓ v` for Outline₀ and proves the following classical results (numbered P/T/C so they do not collide with 4.x). Premises: success-state fragment, read-only variance as in §3, and `ρ ⊨ Γ` (runtime environments respect typing contexts).

**Theorem P (Progress).** If `Γ ⊢ e : τ` and `ρ ⊨ Γ`, then either `e` is a value or there exists `v` such that `ρ ⊢ e ⇓ v`.

**Theorem T (Type preservation).** If `Γ ⊢ e : τ`, `ρ ⊨ Γ`, and `ρ ⊢ e ⇓ v`, then `typeof(v) ≼ τ`.

**Theorem C (Projection–evaluation coherence).** If a stable template `Σ` projects successfully as `Σ; τ_v ⊢_proj e_f ▹ τ_r` and the corresponding application evaluates as `ρ ⊢ e_f(a) ⇓ v_r` with `Γ ⊢ a : τ_v`, then `typeof(v_r) ≼ τ_r`.

The runtime lift of receiver-preserving `this` preservation (Theorem T-this) is stated with Theorem 5.1 in §5. Full proofs: Appendix B.

## 4.9 Principal Types and Relative Completeness

The results so far establish that GCP is *monotone* (Theorem 4.1), *convergent* (Theorems 4.2–4.3, 4.6), *order-independent* (Theorem 4.7), and *conditionally sound* (Theorem 4.4) — but none of them says how *precise* the recovered type is. We close that gap here: on a naturally-characterised fragment, GCP recovers the **principal type**, so the exact-match evaluation of §8 becomes a corollary of a theorem rather than an empirical observation over a self-bounded domain.

**Definition 4.5 (fragment ℱ).** A program is in the *rank-1 read-only* fragment **ℱ** iff:

1. **Rank-1.** No rank-2 polymorphism: no higher-rank instantiation where a `Generic` must be universally quantified inside another function position (the Church-numeral `mul = m -> n -> f -> m(n(f))` is the canonical excluded form). This is the same boundary that makes Hindley–Milner complete [@wells-1999], so the clause is natural, not engine-specific.
2. **Read-only.** The §3 read-only premise: record/array members are not mutated after construction.
3. **Success-state.** The derivation never enters `ERROR` (Definition 4.3).
4. **Bounded principal type.** `guess(C)` lies strictly below every finite bound of §2.2 — structural path depth, Option/Union width, generic-instantiation depth, and monomorphic-specialisation count — so the fixed-point iteration reaches `guess(C)` before any widening fires.

Clause (4) restates §2.2 verbatim and is the honest scoping: a program whose principal type would exceed one of those bounds is widened to a common supertype, to `ANY`, or to a recursive-summary form (sound, incomplete). ℱ is exactly the class on which GCP is complete. Note that ℱ is a *completeness* fragment and is distinct from Outline₀ (§4.6.1): Outline₀ restricts the *language* to the evaluable immutable core, while ℱ restricts the *programs* to rank-1 with a bounded principal type; the two share the read-only premise.

Recall the admissible interval of Definition 4.4: `τ_e ≼ τ ≼ requiredShape(C)` (with `τ_d ≼ τ` when declared). Write `A(C)` for the *inhabited* admissible types and `Min(C)` for its ≼-minimal elements.

**Lemma 4.2 (value-collection exhaustiveness).** On the success-state fragment, the least fixed point of Algorithm 1 has, for every `x`, `τ_e(x) = ⊔ { typeof(v) | v is a value assignable to x at any reachable point }`. In particular no value source is missed: value evidence reaches `extendToBe` through exactly four paths — assignment, default argument values, call-site projection write-back, and Option-arm merge — all converging on `addExtendToBe`, whose merge is a join over *compatible* values (incompatibility is a rejection, not a silent drop). Full enumeration: Appendix A.16.

**Lemma 4.3 (join-completeness of the admissible interval).** For every `C` in ℱ, `A(C)` is non-empty, `Min(C)` is finite, and `⊔ Min(C) ∈ 𝕋`.

**Theorem 4.8 (principal types / relative completeness).** On ℱ, for every parameter `x` whose stable template `C` is in ℱ, GCP's reported type is admissible and `guess(C) = ⊔ Min(C)` — the join of the ≼-minimal inhabited admissible types.

**Proof sketch.** *Admissibility*: `τ_e ≼ guess(C)` is the `addExtendToBe` gate and `guess(C) ≼ requiredShape(C)` is the `addHasToBe`/`addDefinedToBe` upper-bound gate; both hold in the success state, discharged by Theorem 4.4. *Principal*: `guess` returns the declared annotation when present (the unique minimal admissible type); otherwise the value coverage when it already satisfies every use (`domainAlreadySatisfiedByUpper` skips those uses — again the unique minimal type); otherwise the meet of the uses — the join of the minimal inhabited subtypes of `requiredShape(C)`, e.g. `String ⊔ Number = String|Number` for `a -> a + 1`. Lemma 4.2 supplies the value join, Lemma 4.3 makes `⊔ Min(C)` well-defined, and the case analysis on `guess`'s precedence closes the equality. Full proof: Appendix A.16.

**Corollary 4.9 (exact-match completeness).** If the TypeEvalPy oracle label for a fact ID is the principal type of the corresponding Outline port, and that port is in ℱ, then GCP's reported label equals the oracle. The 513/513 of §8 is this corollary instantiated over the 513 fact IDs; §8.2 cites it, and §8.4's threats-to-validity is upgraded from "benchmark-directed development is a risk" to "the benchmark programs lie in ℱ, which is characterised independently."

---

Theorems 4.1–4.7 establish GCP as a monotone, convergent, conditionally projection-sound *inference framework* on a bounded type domain; Theorem 4.8 and Corollary 4.9 additionally establish that on the rank-1 read-only fragment ℱ it computes the *principal* type, converting the empirical exact-match result of §8 into a corollary. Theorems P, T, and C add classical Progress and preservation for the core fragment Outline₀, without claiming those results for the full Outline surface language (see §1.3). §5 develops GCP's receiver-preserving `this` projection extension, which uses OEM transitivity (§3.4) and lifts static preservation (Theorem 5.1) to a runtime statement (Theorem T-this) and a chain-wide corollary.
