# Introduction

The tension between developer productivity and type safety is one of the oldest problems in programming language design. Dynamic languages — Python, JavaScript, Lua, Ruby — resolve it in favour of productivity: variables need no type annotations, objects can acquire new properties at runtime, and functions can accept arguments of any shape. The price is paid at runtime: type errors that could have been caught at compile time instead manifest as cryptic failures in production, and the static analyses that should support compilation, refactoring, and code generation all degrade to returning `Any`.

For decades, the response to this gap has been *gradual typing* [@pierce-turner-2000]: programmers annotate as much as they choose, and the type system fills in the rest where possible. TypeScript [@microsoft-typescript] is the dominant industrial instance, layering a structural type system over JavaScript and reaching widespread adoption. Yet two structural problems persist. **First, gradual systems still expect annotations.** Their inference is *declaration-site driven* — `mypy` and `pyright` both return `Unknown` for `def f(x): return x + 1` because they cannot consult the call sites where `f` is actually invoked. **Second, gradual systems conflate qualitatively distinct sources of type information into a single constraint set.** A function parameter's type is simultaneously determined by four orthogonal sources: the values *assigned to* it inside the definition, the type the programmer *declared*, the *contextual requirements* imposed on it, and the structural operations (field access, method dispatch) *performed on* it. Classical Hindley–Milner [@milner-1978] generates one equality-constraint set and solves it via unification [@robinson-1965]; TypeScript's bidirectional checking mixes the four flows through context types. When the four sources actually disagree under dynamic-language semantics — `let y: Number = x` requiring a contextual shape, while the body accesses `x.name` — these systems either report a spurious conflict or demand redundant annotations precisely where the dynamic language was meant to liberate the programmer.

The pressure on this gap has intensified in the LLM era. Large language models are now writing code over typed structures thousands of times per day — generating SQL against database schemas, Cypher against knowledge graphs, queries against ontology platforms. Every member access the LLM emits — every `e.assignedLaptop` it predicts, every `.filter(...)` it chains — must either be checkable against a precise type lattice or be silently allowed to escape into a parser-clean but semantically wrong query. The community has been retrofitting symptoms with token-level constrained decoding [@beurerkellner-2023-lmql; @willard-2023-outlines], post-hoc validators [@microsoft-typechat], and self-correction loops [@pourreza-2023-dinsql]. The structural diagnosis is that what these systems actually need is *zero-annotation, member-access-level, runtime-aware* type inference — and they cannot get it from gradual systems whose inference is declaration-site driven and whose four-source conflation forces them to over-demand annotations from a code generator that has no annotations to give.

## The GCP Framework

This paper presents **Generic Constraints Projection (GCP)**, a zero-annotation inference framework for dynamic languages. An implementation consumes an Abstract Syntax Forest (ASF) from carrier-specific front ends and produces type information for downstream consumers such as LLM type guards, AOT compilers, and IDEs. We formalise GCP over **Outline**, its primary carrier language, and apply it separately to Python through a `py2asf` translator (§7.2 and [@gcp-python-cgo]).

**Insight in one sentence.** GCP keeps unlike type evidence in four monotone slots on a *stable* definition-time template and checks each call in a *fresh* projection session, so values rise by join, requirements fall by meet, and repeated calls cannot contaminate one another.

**GCP in one pass.** The Outline fragment below is drawn from the implementation's Genericable regression suite (same body, two unlike uses of `x`):

```outline
let f = x -> {
  var y = { name = "will" };
  y = x;                 // contextual requirement: x must supply {name : String}
  let age = x.age - 1;   // structural requirement: x must supply {age : ...}
  age
};
```

A single-constraint system that equates the shape demanded by `y = x` with the shape revealed by `x.age` reports a spurious conflict or demands an annotation. GCP instead records two independent meets on the definition-time template for `x` — `hasToBe = {name : String}` and `definedToBe = {age : ...}` — and combines them only as `requiredShape(x) = {name : String, age : ...}`. An ordinary call such as `f({name = "Ada", age = 30})` projects a fresh session against that fixed shape; a second call with a different argument never rewrites the template. Section 4 walks this example through the four slots, the validity chain, and the call-time projection; Sections 3 and 5 supply the structural relation and the fluent-chain extension that the Outline carrier needs.

GCP comprises a four-dimensional constraint model and projection algorithm, together with the structural compatibility and receiver-preservation mechanisms needed in its dynamic-language carrier. These mechanisms are introduced in §3–§5 and proved in Appendix A:

**OEM is GCP's structural compatibility relation** (§3). It formalises duck typing as a preorder under eight subtyping rules — reflexivity, transitivity, top/bottom, primitive promotion, width subtyping, function co/contravariance, array covariance, and sum types — and remains open-extensible through the bidirectional delegation protocol `tryIamYou` / `tryYouAreMe`. GCP uses this relation to propagate and project structural constraints.

**The GCP core** (§4) represents each unresolved definition-time parameter as a stable *Genericable* template carrying four parallel constraint dimensions — `extendToBe` (value coverage), `declaredToBe` (programmer annotation), `hasToBe` (contextual requirement), and `definedToBe` (structural access) — each updated monotonically in its designated lattice direction. A fresh projection session handles each ordinary call and specializes the return without contaminating the definition template; a curried call instead creates a residual projected function. A bidirectional projection mechanism handles polymorphic higher-order instantiation, and a finite-height fair-iteration algorithm solves cross-module dependencies. We establish monotonicity, local and global convergence in $O(N \cdot  |\mathbb{T}|)$ steps, conditional projection soundness, projection termination, and order-independence.

**receiver-preserving `this` is GCP's fluent-chain projection extension** (§5). In streaming method chains over inherited types — `employees.filter(...).map(...).group_by(...)` — conventional rules erase the receiver's concrete subtype after the first non-terminal operator. By distinguishing receiver from definer type and combining them through `this{f = v}` copy-construction, GCP preserves the concrete subtype across arbitrarily many chain steps. We prove pointwise preservation and lift it to a chain-wide corollary.

OEM defines the type relation on which GCP operates; the four-dimensional model and projection recover types from code; and receiver-preserving `this` extends that projection where fluent chains require receiver precision. This hierarchy gives one framework, not three competing paper-level contributions, while retaining distinct proof obligations for each mechanism.

## Contributions

We make four contributions to GCP and its instantiations.

**C1 — GCP's structural compatibility mechanism (§3).** We define OEM's eight subtyping rules and formalise the bidirectional delegation protocol that makes its relation open to new type extensions without revising the rule set. We prove that OEM is a preorder (Theorem 3.1) and that open extension preserves the relation on existing types (Proposition 3.2).

**C2 — GCP's four-dimensional inference and projection core (§4).** We separate the four sources of parameter type information into parallel Genericable dimensions on a stable definition-time template, propagated independently by lattice operations, and show via Outline Genericable regressions why collapsing any slot recreates spurious conflicts (§4.1.1). Ordinary calls create fresh projection sessions that verify arguments and specialize returns without rewriting the definition; currying yields a residual projected function. We give a higher-order projection flow for polymorphic instantiation and a finite-height fair-iteration algorithm for multi-module inference. We prove monotonicity (Theorem 4.1), local convergence (Theorem 4.2), global convergence (Theorem 4.3), conditional projection soundness (Theorem 4.4), projection termination (Theorem 4.5), multi-module convergence (Theorem 4.6), and order-independence (Theorem 4.7). On the naturally-characterised rank-1 read-only fragment $\mathcal{F}$ we further prove that GCP recovers the **principal type** — the join of the $\preceq$-minimal admissible types (Theorem 4.8, Lemma 4.2, Lemma 4.3) — so the 513/513 exact-match result is a corollary (Corollary 4.9). For the core fragment Outline$_0$ we additionally prove Progress, type preservation, runtime receiver retention, and projection–evaluation coherence (Theorems P, T, T-this, C; §4.8.1, Appendix B).

**C3 — GCP's receiver-preserving projection extension (§5).** We give the receiver-preserving `this` typing rule (T-ThisExtend) and the algebraic property of the $\oplus$ operator under width subtyping. We prove that this extension preserves the receiver's concrete type pointwise (Theorem 5.1) and across chains of arbitrary length (Corollary 5.2), without F-bound parameters [@canning-1989] or explicit self-type annotations [@bruce-1995-mytype; @saito-2009-thistype].

**C4 — Two GCP instantiations and a substrate analysis (§6–§7).** We instantiate GCP in Outline, where OEM, receiver-preserving `this`, and runtime projection jointly provide three sufficient properties for present-before-emit ontology navigation [@virtualset-companion], and in Python, where GCP recovers PEP 484 annotations from unannotated code [@gcp-python-cgo]. The companion papers carry the application-system architectures and domain evaluations; this paper establishes their shared inference substrate.

**C5 — Inference evaluation against TypeEvalPy (§8).** On all 513 TypeEvalPy micro-benchmark fact IDs [@typeevalpy], answering in the benchmark's closed-world Python vocabulary, GCP scores **513/513 exact (100\%)** versus Codestral-v0.1-22b Q\&A at 485/513 (94.54\%), with every discordant pair favoring GCP (exact McNemar $p = 7.45 \times 10^{-9}$). Capability ablations separately witness four-slot necessity, fresh projection, and receiver-preserving `this` retention.

The artefact — including the GCP implementation, the Outline language and runtime, the Python front-end (`py2asf`), the toplas TypeEvalPy-paired corpus, and reproducibility scripts — is open-source and pinned at a tagged commit [@gcprepo; @outlinerepo].

## What This Paper Claims and Does Not Claim

We sharpen the contribution by stating what is and is not inside the paper's claim.

**What we claim.** We claim that GCP is a zero-annotation *inference framework* for dynamic languages whose structural matching, four-dimensional projection, and fluent-chain extension have the formal properties stated in §3–§5 — specifically monotonicity, finite-height convergence, conditional projection soundness, and conditional order-independence on the success-state fragment of a bounded type domain. We further claim that on the rank-1 read-only fragment $\mathcal{F}$ GCP computes the *principal* type (Theorem 4.8), so that exact-match recovery is a theorem about $\mathcal{F}$ rather than an artifact of the benchmark's bounded domain. We claim Progress, type preservation, runtime receiver retention, and projection–evaluation coherence for the core fragment Outline$_0$ (Theorems P, T, T-this, C). We claim that P1/P2/P3 are jointly sufficient — not necessary — for present-before-emit LLM × ontology navigation, and that the Outline instantiation of GCP provides them as zero-boilerplate intrinsics. The Outline Genericable regression suite (declaration, extend, context, structure, combined requirements, multi-call and higher-order projection) is the concrete witness for the four-slot necessity argument of §4.1.1. Empirically, we claim that on the 513 TypeEvalPy micro-benchmark fact IDs, answering in the benchmark's closed-world Python vocabulary (§8), GCP achieves 513/513 exact match and a statistically significant paired improvement over the strongest published Codestral Q\&A baseline on those IDs.

**What we do not claim.** First, **we do not claim Outline is the unique GCP carrier.** Any dynamic language whose source can be translated into ASF could in principle host GCP; the Python path in §7 demonstrates feasibility for a mainstream language. Second, **application-system architectures and domain benchmarks remain in companion papers.** VirtualSet (BIRD / guard corpora) and the Python AOT pipeline are reported separately; §8 evaluates *inference* strength on TypeEvalPy-paired Outline ports, not those application metrics. Third, **we do not propose GCP as a general-purpose language replacement.** It is an inference framework instantiated by a domain-specific language (Outline) and a mainstream dynamic language (Python). Fourth, **the formal results in §3–§5 cover the synchronous structured-query regime treated here.** Streaming pipelines and multi-modal LLM agents may require additional substrate properties. Fifth, **classical type safety is layered and scoped.** Theorem 4.4 is *projection* soundness of the inference framework (Layer L1). Separately, for a core fragment Outline$_0$ we give $\Gamma \vdash e : \tau$ and $\rho \vdash e \Downarrow v$, and prove Progress, type preservation, runtime receiver retention, and projection–evaluation coherence (Theorems P, T, T-this, C; §4.8.1 and Appendix B). We do not claim those L2 results for the full Outline surface (modules, async, Poly overload selection).

## Paper Organisation

§2 introduces Outline, the primary GCP carrier, and its type lattice. §3 develops OEM, GCP's structural compatibility relation. §4 presents GCP's four-dimensional Genericable model, projection algorithm, multi-module fixed point, and formal results — including principal types on the fragment $\mathcal{F}$ (§4.9) and Outline$_0$ classical safety. §5 presents receiver-preserving `this`, GCP's receiver-preserving projection extension. §6 gives the substrate-requirements analysis of the Outline instantiation. §7 situates the Outline/VirtualSet and Python/annotation realizations. §8 evaluates GCP inference on a fact-paired TypeEvalPy port. §9 surveys related work; §10 discusses limitations and concludes. Appendix A contains the L0/L1 proofs, including the principal-types proof (§A.16); Appendix B develops Outline$_0$ operational semantics and the L2 proofs of Theorems P, T, T-this, and C.


# Background: The Outline Carrier Language and Its Type Space

GCP is an inference framework: an implementation accepts a programme in an Abstract Syntax Forest (ASF) and produces type information for downstream consumers. To formalise GCP, we fix a carrier language — a concrete dynamic language whose programmes the ASF represents and whose type space GCP infers over. We use **Outline** as the primary carrier and develop the formalisation against its type space. §7.2 sketches a second carrier, Python, exercised through a `py2asf` translator; its instantiation uses GCP's core and OEM but not the receiver-preserving `this` extension, because Python has no `this{...}` construction.

This section introduces what GCP needs from Outline — a type syntax (§2.1), a type lattice (§2.2), and the carrier–framework boundary (§2.3).

## The Outline Language and the Carrier–Inferencer Boundary

Outline is an expression-oriented dynamic language with first-class functions, algebraic data types, pattern matching, and a module system. Syntactically it resembles a stripped-down TypeScript with lambda-first notation. Two design choices distinguish it from a typical dynamic language and motivate why we use it as the formalisation carrier.

**Choice 1: types are called *outlines*, and the language is intrinsically structural.** Whether one outline is a subtype of another depends only on the shape of its members, not on any declared inheritance relationship. This commits the language to duck typing at the language-design layer and provides the structural setting in which GCP's OEM mechanism (§3) operates.

**Choice 2: ontology declarations are programme text in the same language.** An ontology — entities, relations, fields, action signatures, effects, events, reconciliation handlers — is written in Outline; a query against that ontology is written in Outline; an analyst's interactive command is written in Outline. There is no separate schema-description format and no separate query language. A live ontology is therefore a *fragment of an Outline programme* against the same type lattice. This is what makes the carrier appropriate for the LLM × ontology navigation paradigm of §6: when the LLM stands at a particular member-access step, the engine consults the same declarations the ontology platform consulted at load time, and exposes the legal next-member closure on the receiver. Detailed motivation for the ontology-platform position is given in a companion Outline language reference [@outlinerepo]; we treat the language as a stable carrier and concentrate this paper on the inference engine.

The boundary between carrier and framework shapes this paper's claim. Outline is the primary carrier; Python (§7.2) is another. The formalisation is written *over Outline's type space* — its type syntax (§2.2) and lattice (§2.3) — while GCP's core is not specific to Outline. A different carrier with comparable structural information can host the core framework; a carrier lacking `this{...}` (Python) uses GCP without its fluent-chain extension.

## Type Syntax

Following [@outline-gcp-jos] §3.4, the set $\mathbb{T}$ of Outline types is defined inductively:

\begin{center}
\begin{minipage}{0.95\linewidth}\raggedright
$\tau ::=$\\
$ANY                                  -- \top: greatest element$\\
$| NOTHING                              -- \bot: least element$\\
$| prim                                 -- primitive types$\\
$| Entity(n, [m_i : \tau_i])              -- named entity with members$\\
$| Tuple([f_i : \tau_i])                  -- anonymous structural record$\\
$| Array(\tau)                            -- homogeneous ordered collection$\\
$| Dict(\tau_k, \tau_v)                      -- key-value dictionary$\\
$| Option(\tau_1, \ldots , \tau_n)                 -- sum type (tagged union)$\\
$| \tau_1 \to \tau_2                           -- first-order function$\\
$| G[C]                                 -- Genericable: a type variable carrying a four-dimensional constraint tuple C$\\
\end{minipage}
\end{center}

where `prim in {String, Int, Long, Float, Double, Number, Bool, Symbol}` and `Number` is the declared supertype of `Int | Long | Float | Double`.

Two clauses deserve note. The $Entity(n, [m_i : \tau_i])$ clause carries both a name `n` and a member map, but only the member map participates in subtyping — the name is metadata for IDE navigation and ontology introspection, never consulted by the OEM relation of §3. The `G[C]` clause is the unresolved-variable form: every function parameter and every unannotated local enters inference as a Genericable carrying the four-dimensional constraint tuple developed in §4. When a call-time projection succeeds, the copied Genericable in that fresh session is specialised to a concrete $\tau \in \mathbb{T}$ for the call-local result; the stable definition-time `G[C]` template remains reusable and is not rewritten by an ordinary call.

To keep $\mathbb{T}$ of bounded height — a precondition for the convergence proofs of §4 — the implementation imposes finite upper bounds on structural path depth, Option/Union width, generic-instantiation depth, and the number of monomorphic specialisations of a single generic. Programmes that exceed any bound are widened to a common supertype, to `ANY`, or to a recursive-summary form. Each bound is a tunable parameter of the engine; the lattice height $|\mathbb{T}|$ referenced in the convergence theorems of §4 is determined per programme by the maximum lattice rank reached after these bounds are applied.

## The Type Lattice

The pair ($\mathbb{T}$, $\preceq$) — the type set together with the structural subtyping relation $\preceq$ — is the lattice over which the four-dimensional constraints of §4 propagate. The relation itself is given by the eight-rule OEM derivation system of §3; here we list the key boundary clauses that the rest of §3–§5 will assume:

- **Top and bottom.** `ANY` is the greatest element: $\forall \tau. \tau \preceq ANY$. `NOTHING` is the least: $\forall \tau. NOTHING \preceq \tau$. The fact that `NOTHING` is uninhabited at runtime is what gives the bottom clause its inference-time use: it is the safe initial lower bound (§4) before any value has flowed into a Genericable.
- **Numeric promotion.** $Int \preceq Number$, $Long \preceq Number$, $Float \preceq Number$, $Double \preceq Number$. The promotion lattice forms a depth-2 chain rooted at `Number`; a literal `42` carries type `Int` and propagates to a `Number`-annotated context without explicit coercion.
- **Entity inheritance.** When `Entity(B, ...)` declares `B` to extend `A`, $Entity(B, \ldots ) \preceq Entity(A, \ldots )$. Entity inheritance carries through the member map: an inherited member retains its declared type, and any member overridden in `B` must satisfy the inheritance constraint on its own type.
- **Function contravariance / covariance.** $(\sigma_1 \to \sigma_2) \preceq (\tau_1 \to \tau_2)$ when $\tau_1 \preceq \sigma_1$ (parameter is contravariant) and $\sigma_2 \preceq \tau_2$ (return type is covariant). Higher-order generic instantiation under this rule is the central case the projection mechanism of §4.4 handles.
- **Array covariance.** $Array(\tau) \preceq Array(\sigma)$ when $\tau \preceq \sigma$. Outline arrays are read-only for the purposes of static inference; the engineering implementation supports `Array.append` through a separate buffered protocol that does not participate in the subtyping lattice. (Mutable arrays would force invariance under the standard reasoning [@pierce-records]; we sidestep the issue at the language layer.)

The width subtyping rule for records and the open-extensibility property — both crucial for GCP's OEM mechanism and treated formally in §3 — are deliberately deferred.

## Out of Scope

Three topics that are *not* part of this paper deserve explicit mention to fix the reader's mental model:

**Outline syntax and surface semantics in full** are deferred to the Outline language reference [@outlinerepo]. This paper assumes only the type-level interface above. Programmes are taken to be already parsed into ASF; we do not give parser rules or evaluation semantics for expressions that are not directly relevant to a typing rule.

**Operational semantics of Outline$_0$** is given in Appendix B (big-step $\rho \vdash e \Downarrow v$), extracted from the Outline interpreter. The body of the paper centres on inference; Appendix B supplies Progress and subject-reduction lemmas that link the typing rules of §4.6 to runtime values. The full Outline surface (modules, async, Poly dispatch) is larger than Outline$_0$ and remains outside those lemmas.

**Multi-carrier translation (Python via `py2asf`, possible future carriers)** is sketched in §7.2. Detailed translator design and per-carrier monomorphisation strategies — including the Python `FunctionSpecializer` machinery that consumes GCP output and produces mypyc-compilable annotated source — are treated in the Python companion paper [@gcp-python-cgo].

With the carrier fixed and the type space defined, §3 turns to OEM, the structural compatibility relation that gives GCP's lattice its order.


# OEM: GCP's Structural Compatibility Mechanism

This section develops **Outline Equational Matching (OEM)**, GCP's structural compatibility relation over the type lattice $\mathbb{T}$ introduced in §2. OEM formalises duck typing — *if it walks like a duck and quacks like a duck, it is a duck* — as a derivation system: a type $\tau$ matches a type $\sigma$, written $\tau \preceq \sigma$, exactly when $\tau$'s instances are safely usable wherever $\sigma$ is expected. GCP uses this algebra to propagate four-dimensional constraints (§4); its receiver-preserving `this` extension (§5) uses it to preserve receiver types across chains. We prove that OEM is a preorder (Theorem 3.1) and remains open to new type kinds without revising existing matchers (Proposition 3.2).

We assume throughout this section the **read-only premise**: for the purposes of static inference, record fields and array elements are treated as read-only. The premise is what makes the standard variance reasoning for width subtyping (Rule 5) and array (Rule 7) sound; the engineering implementation supports mutation through separate buffered protocols that do not participate in the OEM relation. Without the read-only premise, Rule 5 and Rule 7 would have to be replaced by invariant clauses, weakening the inference engine's ability to recover precise types. §3.5 below discusses the consequences of the premise and the conditions under which the engine relaxes it.

## The OEM Relation

We give the OEM relation as a derivation system on $\mathbb{T}$, the type set introduced in §2.2. Formally:

**Definition 3.1 (OEM relation).** OEM is the smallest binary relation $\preceq \subseteq \mathbb{T} \times  \mathbb{T}$ closed under the eight rules below. We say $\tau$ matches $\sigma$, written $\tau \preceq \sigma$, when the derivation system establishes the relation. The relation is *structural*: the derivation depends only on the member structure of the participating types, not on their declared names.

The structural character is what makes OEM the appropriate "is" relation for a dynamic-language carrier. A type generated by an LLM, an analyst, or a downstream code synthesiser is judged subtype by what it carries, not by what it is called. An `Entity("Customer", [...])` whose member map satisfies `Entity("Person", [...])`'s requirements is automatically a subtype, even when the LLM was unaware that any such inheritance relation exists.

## The Eight Subtyping Rules

The OEM derivation system comprises eight rules. The system is a refinement of the standard structural-subtyping calculus of [@pierce-records; @cardelli-bounded] with two engineering adaptations: an open Option (sum) clause that admits arbitrary-arity tagged unions, and the read-only-premise variance clauses for width and array.

```
(R1) Reflexivity            |- tau <: tau

(R2) Transitivity           |- tau <: sigma    |- sigma <: rho
                           ---------------------
                           |- tau <: rho

(R3) Top and Bottom         |- NOTHING <: tau          |- tau <: ANY

(R4) Primitive Promotion    |- Int <: Number          |- Long <: Number
                            |- Float <: Number        |- Double <: Number
                            |- #c <: T(c)             (literal type <: its base type)

(R5) Width Subtyping        |- foralli in J. tau_i <: sigma_i      J subseteq I
                           --------------------------------------
                           |- {f_i : tau_i | i in I} <: {f_j : sigma_j | j in J}
                           (read-only premise; mutable fields are invariant)

(R6) Function               |- sigma_1 <: tau_1    |- tau_2 <: sigma_2
                           -----------------------------
                           |- (tau_1 -> tau_2) <: (sigma_1 -> sigma_2)

(R7) Array                  |- tau <: sigma
                           -------------------
                           |- Array(tau) <: Array(sigma)
                           (read-only premise; mutable arrays are invariant)

(R8a) Option (parent)       |- foralli. tau_i <: sigma
                           -----------------------------
                           |- Option(tau_1, ..., tau_n) <: sigma

(R8b) Option (child)        |- existsj. tau <: sigma_j
                           -----------------------------
                           |- tau <: Option(sigma_1, ..., sigma_n)

(R8c) Option (both)         |- foralli. existsj. tau_i <: sigma_j
                           -------------------------------------------
                           |- Option(tau_1, ..., tau_m) <: Option(sigma_1, ..., sigma_n)
```

The reading of each rule is standard, but two clauses warrant short remarks.

**Width subtyping (R5)** is the rule that makes structural records *open at the right end* — a record with more fields is a subtype of one with fewer fields, with corresponding field types relating by $\preceq$. Under the read-only premise, the corresponding-field condition is a depth covariance. If a field is mutable, R5 demotes that position to invariance: $\tau_i === \sigma_i$ is required rather than $\tau_i \preceq \sigma_i$. The engineering implementation distinguishes the two cases via field declaration; static inference assumes the read-only case unless a declaration says otherwise.

**Function variance (R6)** is contravariant in the argument and covariant in the result, in the standard Liskov form. The rule is the algebraic prerequisite for the bidirectional projection mechanism developed in §4.4: when projecting a generic call site $f(\tau_arg)$ against a polymorphic body, the parameter position uses contravariance to widen the constraint and the return position uses covariance to narrow it.

**Sum types (R8a, R8b)** are split into a parent rule and a child rule because the Option constructor has two distinct subtyping situations. R8a — every arm is a subtype — is the *exit* rule: a sum can be a subtype of a single type when every arm individually qualifies. R8b — some arm is a subtype — is the *entry* rule: a single type can be embedded into a sum when at least one arm accepts it. The two rules are not symmetric, and the implementation must distinguish them during dispatch.

The set $\mathbb{T}$ of types is bounded in height per programme by the engineering bounds introduced in §2.2; combined with the inductive structure of the rules, this bound is what gives the convergence proofs of §4 their $|\mathbb{T}|$ factor.

## The Bidirectional Delegation Protocol

The OEM relation is defined mathematically by the eight rules above. The engineering implementation dispatches the derivation through a *bidirectional delegation protocol*:

```
interface OEMCapable {
    tryIamYou(other: OutlineType): boolean    // "Can I be used as you?"
    tryYouAreMe(other: OutlineType): boolean  // "Can you be used as me?"
}
```

When the engine checks $\tau \preceq \sigma$, it (1) first calls $\tau.tryIamYou(\sigma)$; (2) on failure, calls $\sigma.tryYouAreMe(\tau)$; (3) on double-failure, the relation does not hold. Every type kind that participates in OEM implements this interface and contains its own logic for the rules that involve it on either side.

The bidirectional protocol is the *open-extension point* of OEM. New type kinds — say, a future `Stream` or `Lens` constructor — can be added to the language by implementing `OEMCapable` for them; existing types do not need to be modified to know about the new kind. Proposition 3.2 (below) formalises this property and proves that the addition preserves the original relation on existing types.

We emphasise that the protocol is an *engineering dispatch mechanism*, not a redefinition of the relation. The mathematical OEM relation is the smallest relation closed under R1–R8; the protocol is one implementation strategy that realises that relation. Other implementation strategies — for instance, a global recursive matcher with a single dispatch table — would produce the same relation. The choice of bidirectional delegation is motivated by the open-extension property, not by mathematical necessity.

## OEM Is a Preorder

The first formal property of OEM is that it constitutes a preorder on $\mathbb{T}$.

**Theorem 3.1 (OEM preorder).** The relation $\preceq$ on $\mathbb{T}$ satisfies reflexivity (R1) and transitivity (R2). Therefore $(\mathbb{T}, \preceq)$ is a preorder.

**Proof sketch.** Reflexivity is immediate from R1. Transitivity is proved by induction on the structure of $\sigma$ — the intermediate type. We treat the cases:

- **Primitives and literals.** The numeric-promotion chain $Int \preceq Number \preceq ANY$ and the literal-promotion clause $\#c \preceq T(c) \preceq ANY$ are explicitly declared transitive by R4 and R3; the $NOTHING \preceq \tau$ and $\tau \preceq ANY$ clauses (R3) compose trivially.
- **Records.** With $\tau = \{f_i : \tau_i | i \in I\}$, $\sigma = \{f_j : \sigma_j | j \in J\}$, $\rho = \{f_k : \rho_k | k \in K\}$ and `K subseteq J subseteq I`, the induction hypothesis applied field-wise produces $\forall k \in K. \tau_k \preceq \rho_k$, and R5 with field set `K subseteq I` then yields $\tau \preceq \rho$.
- **Functions.** From $(\tau_1 \to \tau_2) \preceq (\sigma_1 \to \sigma_2)$ and $(\sigma_1 \to \sigma_2) \preceq (\rho_1 \to \rho_2)$, the contravariant induction on the argument and the covariant induction on the return give $\rho_1 \preceq \tau_1$ and $\tau_2 \preceq \rho_2$, hence $(\tau_1 \to \tau_2) \preceq (\rho_1 \to \rho_2)$.
- **Arrays.** Direct by the induction hypothesis on the element type plus R7.
- **Options.** Three subcases (parent on the left, parent in the middle, parent on the right) reduce via R8a/R8b to the corresponding induction hypotheses on the arms.

The full proof is in Appendix A.2.

The preorder property is the algebraic prerequisite for everything that follows. The four-dimensional constraint chain of §4 is expressed in terms of $\preceq$; the projection mechanism of §4.4 relies on transitivity to compose chains of constraint inference across nested generics; the receiver-preserving `this` rule of §5 needs transitivity to lift its pointwise type-preservation theorem to the chain-wide corollary.

## OEM Is Open to Extension

The second formal property of OEM is that it is *open*: adding a new type kind, via the `OEMCapable` protocol, does not change the relation on existing types. The property rests on a locality discipline that the protocol imposes on matcher implementations, which we first make explicit.

**Definition 3.2 (Kind-locality).** An `OEMCapable` implementation pair (`tryIamYou`, `tryYouAreMe`) for a type kind `κ` is *kind-local* when its verdict on any argument pair $(\tau_1, \tau_2)$ is a function of the rule schemata R1–R8 and the structure of $\tau_1$ and $\tau_2$ alone: the implementation may recurse into sub-components of its arguments, but it neither enumerates the ambient type set $\mathbb{T}$ nor branches on the presence or absence of kinds other than those occurring structurally inside its arguments. All matcher implementations in the Outline engine satisfy this discipline by construction; the protocol offers no handle on the ambient type set.

**Proposition 3.2 (Open extensibility).** Let $\mathbb{T}$ be a type set with relation $\preceq$ defined by R1–R8 (instantiated for the type kinds currently in $\mathbb{T}$), all of whose matcher implementations are kind-local, and let $\tau_new$ be a new type kind providing kind-local `tryIamYou` and `tryYouAreMe` implementations consistent with the rule schemata. Let $\mathbb{T}$' = $\mathbb{T}$ $\cup$ {$\tau_new$} and let $\preceq'$ be the relation defined by R1–R8 over $\mathbb{T}$'. Then:

```
<: = <:' |_{T}
```

That is, the relation between any two existing types is unchanged by the extension.

**Proof sketch.** Pick $\tau_1, \tau_2 \in \mathbb{T}$, neither equal to $\tau_new$, and note that $\tau_new$ cannot occur structurally inside either (both were formed over $\mathbb{T}$). The dispatch of $\tau_1 \preceq' \tau_2$ calls $\tau_1.tryIamYou(\tau_2)$ first; by kind-locality its verdict depends only on R1–R8 and the structure of $\tau_1, \tau_2$, none of which mentions $\tau_new$. The same applies to the fall-back call $\tau_2.tryYouAreMe(\tau_1)$. Both dispatch decisions therefore coincide with their pre-extension counterparts, so $\tau_1 \preceq' \tau_2 \leftrightarrow \tau_1 \preceq \tau_2$. The full proof is in Appendix A.2.

The proposition's practical consequence is that adding a new type constructor — for instance, a future `Stream` for asynchronous pipelines or a `Lens` for reflective access — does not require revisiting any existing matcher. This is the engineering property that makes OEM viable as the type-system foundation for a language whose ontology evolves over deployment lifetimes; new entity types, new relations, new declared categories can all be added without invalidating any inferred type for existing programmes.

## Comparison with Existing Structural Type Traditions

We close the section by positioning OEM against three neighbouring traditions; full related-work treatment is deferred to §9.3.

**Pierce-style record subtyping** [@pierce-records] formalises width and depth subtyping for records and is the closest ancestor of R5. OEM departs from the classical formulation in two places. First, by tying R5 to the read-only premise explicitly, OEM makes the variance-vs-invariance trade-off a *declared* property of the field rather than an implicit assumption of the calculus. Second, by integrating the rules into a derivation system jointly with the open-Option rule R8 and the bidirectional delegation protocol of §3.3, OEM extends the classical relation to a language with arbitrary-arity sums and open type extension — neither of which is part of the classical record calculus.

**TypeScript's structural type system** [@bierman-typescript; @ts-handbook] is closer in surface to OEM than the record calculus is: TypeScript also matches by structure, supports literal types, and provides width subtyping. The differences relevant to GCP are (a) TypeScript carries types nominally for class declarations even though it dispatches structurally for object literals — a tension that produces well-known counter-intuitive results; OEM is uniformly structural. And (b) TypeScript does not construct GCP-style stable generic templates from contextual and structural use, then project fresh specializations of those templates at calls. OEM supplies the structural relation that makes this definition-time/call-time separation possible.

**Liskov-Wing behavioural subtyping** [@liskov-wing] is *behavioural*: subtype substitutability is judged by program behaviour under all observers. OEM is *syntactic / structural*: subtype substitutability is judged by member shape alone. The two notions are complementary — programmes whose type-level structural subtypes are also behavioural subtypes form the well-behaved regime; programmes that diverge between the two are precisely those where structural typing is unsafe without further runtime checks. GCP does not address behavioural subtyping; structural type checking is a necessary but not sufficient discipline.

---

OEM is the type algebra used by GCP. With Theorem 3.1 establishing it as a preorder and Proposition 3.2 establishing open extension, the lattice $(\mathbb{T}, \preceq)$ is the structure on which GCP propagates its four-dimensional constraints. §4 takes up that propagation.


# Generic Constraints Projection

This section presents **Generic Constraints Projection (GCP)**, the paper's central zero-annotation inference framework. GCP has two phases. **Definition-time constraint construction** analyses a function body once and creates stable four-dimensional *Genericable* templates for its parameters and dependent locals. **Call-time projection** checks a concrete argument against those fixed templates and creates a fresh, call-local specialization of the return type; an ordinary call does not rewrite its function definition. A curried call is different: it produces a new residual function carrying the projected Genericables that remain unsaturated.

Each Genericable records four qualitatively distinct sources of information: values assigned, declarations made, contextual requirements imposed on the variable, and structural operations performed on it. The value dimension is aggregated by join; the two requirement dimensions are aggregated by meet and combined only at projection time. This decomposition avoids collapsing values and requirements into one constraint set. OEM (§3) provides the structural relation used by the framework, and receiver-preserving `this` (§5) extends projection when fluent chains must retain their concrete receiver. The eight theorems, one corollary, and three lemmas in this section establish monotonicity, local and global convergence, conditional soundness, projection termination, multi-module convergence, module-order independence, and — on a naturally-characterised rank-1 read-only fragment — principal types (relative completeness).

The section opens with the motivating diagnosis (§4.1), then introduces the definition-time Genericable model (§4.2), the four update operators (§4.3), the projection function and ERROR state (§4.4), the higher-order projection flow for polymorphic instantiation (§4.5), the inference algorithm proper (§4.6), and the multi-module fixed-point algorithm (§4.7). Formal guarantees are stated as theorems with proof sketches in §4.8–§4.9; full proofs are deferred to Appendix A.

## Motivation: Four Sources, Four Dimensions

Classical constraint-based inference [@milner-1978; @pottier-remy-2005] generates a single set of type equalities or sub-type inequalities and solves them simultaneously via unification. This works for Hindley–Milner languages where every constraint encodes the same relation. In a dynamic-language setting it produces spurious conflicts. The reason is that the inference pass encounters *four qualitatively distinct sources* of type information at the same variable, each carrying a different intent:

- **Value source.** What value did the parameter slot actually hold? In Outline, `slot := 42` requires the slot to be able to carry at least `Int`. The information is a *lower bound* — the parameter's eventual type must dominate every value that flowed in.

- **Declaration source.** What did the programmer explicitly annotate? `x : Number` fixes a *declaration anchor*. Unlike the other three sources, this one is asserted once and is not iteratively refined; it acts as a fence that other dimensions must respect.

- **Contextual source.** What type does the surrounding definition require `x` to satisfy? In `let y : Number = x`, the assignment requires `x` to be usable as `Number`. This is a requirement on `x`, not an observed value flowing into it. Contextual requirements compose by meet.

- **Structural source.** How was the parameter accessed inside the body? `x.name` requires `x` to have a `name` field; `x + 1` requires it to support arithmetic. Aggregated by meet, the information is an *upper bound* describing the minimum structural shape `x` must satisfy.

A single-constraint-set approach treats all four sources as the same kind of fact. Consider a definition in which `x` is assigned into a variable requiring `{name : String}` and later accessed as `x.age`. Equality-based unification tries to equate the two partial shapes. GCP instead records independent provenance: one contextual requirement and one structural requirement. Their meet is the single shape `{name : String, age : Int}` that a future concrete argument must satisfy. The definition remains generic until a call projects a real argument against this shape.

GCP's central design move is to make this orthogonality explicit. Each unresolved parameter is modelled as a *Genericable* carrying four parallel constraint slots. Each slot is updated by its own lattice operation: join for value coverage, meet for contextual and structural requirements, and single assignment for declarations. Definition-time slots evolve independently; a call-time projection combines them only to verify and specialize a fresh call-local instance.

### Why Four Slots Are Necessary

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

**Structural access is not contextual assignment.** With `let f = x -> x + 1`, both `f("some")` and `f(100)` succeed under Outline's `String|Number` addable profile, and `definedToBe(x)` records the operator demand. No contextual assignment is present; a three-slot design that collapses structure into context cannot distinguish "must be usable as $\tau$" from "must support operation `op`".

**Contextual and structural requirements must remain parallel.** The combined case of §1.1,

```outline
let f = x -> {
  var y = { name = "will" };
  y = x;
  let age = x.age - 1;
  age
};
```

stabilises with `hasToBe(x) = {name : String}`, `definedToBe(x) = {age : ...}`, and `requiredShape(x)` containing both fields. The implementation reports zero definition-time errors: the two meets do not unify into a single equality. Collapsing them into one slot either spuriously conflicts when the partial shapes are unequal under unification, or loses the provenance that later diagnostics and projection need.

**Calls must not rewrite the template.** Independently of slot count, a mutable shared template fails multi-call reuse. The residual/curried case

```outline
let f = x -> y -> { y = "Noble"; y = x; y };
let g = f("Will");   // residual String -> String
g("Zhang");          // String
f(20, "Zhang");      // PROJECT_FAIL at the Int actual
```

and the independent reference projections `add<String>` / `add<Number>` of a single `add = <a>(x:a, y:a) -> x + y` both require that successful specializations leave the definition template unchanged. Fresh projection sessions (§4.4) are therefore part of the necessity argument, not an implementation detail.

## The Genericable Constraint Model

The Genericable is the central object of the inference state.

**Definition 4.1 (Definition-time Genericable).** A Genericable template for a parameter `x` is a tuple

```
C(x) = < tau_e, tau_d, tau_h, tau_f >
```

where $\tau_e, \tau_h, \tau_f \in \mathbb{T}$ are constraint values in the type lattice, and $\tau_d \in D = \{\varepsilon\} \cup \mathbb{T} \cup \{DECL_CONFLICT\}$ ranges over the declaration domain. The sentinel $\varepsilon$ denotes "no declaration"; `DECL_CONFLICT` denotes an inconsistent multi-declaration state. The four slots and their roles are summarised in the table below.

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

The directionality is the central technical commitment of GCP. $\tau_e$ rises from `NOTHING` by join and records the least common supertype covering values or Genericables assigned in the definition. $\tau_h$ and $\tau_f$ descend from `ANY` by meet: both are requirements that a concrete call-time argument must satisfy, but they retain distinct provenance for diagnostics and projection. The declaration $\tau_d$, when present, is a stable anchor between value coverage and the required shape.

The initial definition-time state $C_def^\{(0)\} = \langle  NOTHING, \varepsilon, ANY, ANY \rangle$ is unconstrained: no value has flowed into the local template, no declaration is given, and neither contextual nor structural use has imposed a requirement. The template is fixed when its enclosing function definition has converged.

### Worked Trace: From Source to Stable Template to Projection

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

**Definition-time construction (R1–R4).** Parameter `x` starts as $\langle  NOTHING, \varepsilon, ANY, ANY \rangle$. The assignment `y = x` fires R3 and sets $\tau_h := \{name : String\}$. The access `x.age` fires R4 and sets $\tau_f := \{age : ANY\}$ (refined by the surrounding arithmetic to a numeric field). No declaration and no body assignment touch $\tau_d$ or $\tau_e$. The converged template is therefore

```
C_def(x) = < NOTHING, epsilon, {name : String}, {age : ...} >
requiredShape(x) = {name : String, age : ...}
```

exactly as asserted by the Genericable suite: both requirement slots are inhabited entities, and their meet-shaped minimum contains both fields.

**Call-time projection (R5).** The first call creates a fresh session, sets $\tau_x' = norm(\tau_e \sqcup \tau_v)$ with $\tau_v = \{name : String, age : Int, gender : String\}$, and checks $\tau_e \preceq \tau_x' \preceq requiredShape(x)$. The width-supertype actual satisfies the required shape; the session specializes the return to a numeric type and is discarded. The second call projects again from the *same* `C_def(x)`; its actual lacks `age`, so the validity chain fails and the engine reports `PROJECT_FAIL` at the call site. The definition template is unchanged between the two calls — the same contract exercised by the multi-defined regression `f({name, age, gender})` / `f({name})` in the Outline test corpus.

**What a single-set baseline does wrong.** Unifying `{name : String}` with `{age : ...}` as equalities either fails inside the body (spurious definition-time ERROR) or collapses the parameter to a single rigid shape that cannot accept the extra `gender` field at the first call. GCP's meet-composed `requiredShape` accepts width-supertype actuals while still rejecting under-shaped ones.

## Constraint Update Operations

The four sources contribute through four update operators, each acting on a single slot.

```
(1) addExtend(tau)    :  tau_e := tau_e join tau
        // join: cover definition-time values
(2) addDeclared(tau)  :  tau_d := tau
        // single-assignment, epsilon -> tau
(3) addContext(tau)   :  tau_h := tau_h meet tau
        // meet: refine contextual requirement
(4) addStructure(tau) :  tau_f := tau_f meet tau
        // meet: refine structural requirement
```

`addExtend` collects value coverage by join. `addContext` and `addStructure` collect independent requirements by meet. In the implementation their historical method names remain `addHasToBe` and `addDefinedToBe`; the calculus names their roles rather than their API spelling. `addDeclared` is a single-shot operator: if $\tau_d = \varepsilon$, it transitions to the supplied $\tau$; if $\tau_d \neq \varepsilon$ and the supplied $\tau$ differs, the slot transitions to `DECL_CONFLICT` and projection in §4.4 reports a declaration error.

The contextual meet is the mechanism that preserves definition-time requirements without collapsing them into actual values. In `let y : {name : String} = x`, the assignment adds `{name : String}` to $\tau_h(x)$. A second context requiring `{age : Int}` meets with it, yielding the shape `{name : String, age : Int}`. Actual arguments are not accumulated into $\tau_h$: every ordinary call instead creates a fresh projection session (§4.4), so repeated calls such as `f(10)` and `f(1.5)` cannot contaminate one another or rewrite the definition template.

The structural meet is the corresponding move on the upper bound. Two structural accesses `x.name` and `x.age` contribute `{name : ...}` and `{age : ...}` to $\tau_f(x)$; their meet is the record whose field set is the union of the two and whose common-field types are the field-wise meet. The behaviour is the content of Lemma 4.1.

**Lemma 4.1 (Structural-meet field interpretation).** In a read-only structural lattice, if $\tau_1 = \{f_1, \ldots , f_m\}$ and $\tau_2 = \{g_1, \ldots , g_n\}$, then $\tau_1 \sqcap \tau_2$ has field set $fields(\tau_1) \cup fields(\tau_2)$; for any common field `f`, the field type is $\tau_1.f \sqcap \tau_2.f$. If for some common field the field-wise meet is uninhabited (e.g., $Int \sqcap String = NOTHING$ at a position that cannot accept `NOTHING`), the structural constraint is unsatisfiable; the engineering implementation transitions to ERROR or, under an explicit fallback strategy, widens to `ANY`.

**Proof sketch.** In structural subtyping, $\tau \preceq \sigma$ iff $fields(\sigma) \subseteq fields(\tau)$ and the common-field types satisfy the corresponding subtype relation field-wise. $\tau_1 \sqcap \tau_2$ is the greatest type that is simultaneously a subtype of both, so its field set must contain $fields(\tau_1) \cup fields(\tau_2)$ (taking the field-fewest satisfier); for any common field `f`, the field type must simultaneously satisfy $\tau_1.f$ and $\tau_2.f$, hence $\tau_1.f \sqcap \tau_2.f$. Uninhabited common-field meets correspond to an unsatisfiable structural shape. The full statement is proved in Appendix A.4. QED.

Lemma 4.1 is the algebraic content of both requirement dimensions: contextual and structural demands compose by field union and pointwise meet, exactly as one would expect from row-polymorphic record calculi but stated explicitly because the field-uninhabitability case is what triggers the ERROR transition in §4.4.

## Stable Templates, Call-Time Projection, and ERROR

The four slots are propagated while the enclosing function definition is inferred. Once that definition reaches a fixed point, its Genericables are stable templates. An ordinary call does not add the actual argument to those slots. Instead, it starts a fresh projection session, copies the template graph, checks the actual argument against the copied template, and substitutes the call-local result through the dependent return type.

Define the two composed views of a definition-time template:

```
valueCoverage(x) := tau_e
requiredShape(x) := tau_h meet tau_f
```

For a call-local projected parameter `x'`, with inferred static type $\tau_x'$, the validity chain is:

```
tau_e <: tau_x' <: tau_d <: requiredShape(x)      when tau_d != epsilon
tau_e <: tau_x' <: requiredShape(x)             when tau_d = epsilon
```

The first relation records that the specialization covers values already represented in the definition template; the final relation verifies that it satisfies every contextual and structural requirement. For an ordinary call with actual value $v : \tau_v$, the fresh session deterministically sets $\tau_x' = norm(\tau_e \sqcup \tau_v)$, the canonical least type covering both definition-time values and this actual. This session-local join does not update definition-time $\tau_e$. Projection succeeds only if this $\tau_x'$ satisfies the applicable validity chain; consequently $\tau_v \preceq requiredShape(x)$ and, when declared, $\tau_v \preceq \tau_d$. Template stabilisation itself requires $\tau_e \preceq \tau_d \preceq requiredShape(x)$ when declared and $\tau_e \preceq requiredShape(x)$ otherwise; an infeasible template enters ERROR before calls are projected.

Figure \ref{fig:gcp-constraint-geometry} visualises the mixed update directions and the canonical call-local join.

\begin{figure*}[t]
\centering
\resizebox{\textwidth}{!}{\input{../figures/fig-02-constraint-geometry.tex}}
\caption{Mixed-direction constraint geometry for a definition $f(x)$. Definition-time evidence builds $\tau_e$ (joined from \texttt{NOTHING}); a call projects the actual $\tau_v$ into the session-local coverage $\tau_x'=\mathrm{norm}(\tau_e\sqcup\tau_v)$. The definition constraints chain is $\tau_e\preceq\tau_d\preceq\mathrm{requiredShape}(x)$; projection verifies $\tau_e\preceq\tau_x'\preceq\tau_d\preceq\mathrm{requiredShape}(x)$. Contextual and structural requirements meet on the right into $\mathrm{requiredShape}(x)=\tau_h\sqcap\tau_f$.}
\label{fig:gcp-constraint-geometry}
\end{figure*}

The projection calculus uses three algebraic auxiliaries on the OEM preorder. They are partial by design: outside the success fragment the engine reports ERROR rather than inventing a total lattice.

**Definition 4.1b (Compatible join and meet).** Types $\tau$ and $\sigma$ are *OEM-compatible* when there exists a type that is an OEM upper (resp. lower) bound of both under the fragment of Rules R1–R8 that applies to their common constructors. When they are compatible, $\tau \sqcup \sigma$ denotes a least OEM upper bound and $\tau \sqcap \sigma$ a greatest OEM lower bound on that fragment; for read-only records, Lemma 4.1 fixes the meet. When they are incompatible, the corresponding operation is undefined and any update or projection that requires it enters ERROR (Definition 4.3). We do **not** claim that $(\mathbb{T}, \preceq)$ is a complete lattice; Theorems 4.1–4.7 are stated only on the success-state subspace where every encountered join/meet is defined and the algebraic laws required by those theorems hold.

**Definition 4.1c (OEM equivalence and canonicalization).** Write $\tau \simeq \sigma$ when $\tau \preceq \sigma$ and $\sigma \preceq \tau$. The relation `~=` is an equivalence on the success fragment. A fixed, deterministic function $norm : \mathbb{T} \to \mathbb{T}$ selects one representative from each `~=`-class (in the implementation: the engine's structural normal form after constructor sorting and shared-node canonicalization). Deterministic projection depends on `norm`, not on the preorder alone.

**Definition 4.2 (Projection function).** Let `C_def(x)` be a stable definition-time template and let $\tau_v$ be an actual argument type. $project(C_def(x), \tau_v)$ creates a fresh projection session, sets $\tau_x' = norm(\tau_e \sqcup \tau_v)$, and returns the substitution $\sigma = [x \mapsto \tau_x']$ if this least coverage type satisfies the applicable validity chain. Projection returns `ERROR` if the join is undefined or the chain fails. For nested Genericables, variance-aware traversal applies the same least-update rule recursively and returns the canonical least session fixed point. The function's result type is then specialized as $\sigma(R)$, where `R` is the definition-time return type.

**Definition 4.3 (ERROR state).** GCP reports ERROR when (a) a contextual or structural meet is uninhabited, (b) a stabilised template fails its feasibility chain, (c) the canonical call-local coverage $\tau_e \sqcup \tau_v$ is undefined or fails the applicable validity chain, or (d) `addDeclared` writes a second, inconsistent declaration, producing `DECL_CONFLICT`. ERROR is terminal for the affected inference or projection session. The formal results below are stated on their success-state subspaces.

**Definition 4.4 (Residual projected function).** A partial (curried) call projects the supplied arguments in a fresh session and returns a new residual function whose remaining parameters are the unsaturated Genericable copies and whose return template carries the resulting substitution. The original function template is unchanged. Subsequent application projects the residual function, not the original definition.

Figure \ref{fig:gcp-two-phase} summarises the resulting definition/call phase boundary. This separation gives GCP its reusable generic behaviour: one inferred function definition can be projected repeatedly against distinct arguments without one ordinary call changing the definition against which the next call is checked. The paper formalizes this non-mutating ordinary-call contract. An engineering write-back that may merge a projected copy into the source Genericable in some inference passes is ignored for the calculus; the formal object of study is the stable template plus a disposable projection session.

\begin{figure*}[t]
\centering
\resizebox{\textwidth}{!}{\input{../figures/fig-01-two-phase.tex}}
\caption{Two-phase GCP semantics. Definition-time evidence converges to a stable Genericable template. An ordinary call projects a fresh copy and discards the session without writing back. A partial call yields a new residual function value that re-enters definition-time evidence as its own definition; the original template remains unchanged.}
\label{fig:gcp-two-phase}
\end{figure*}

## Higher-Order Projection Flow for Polymorphic Instantiation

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

**Proof sketch.** Each projection step descends one level into a generic constructor and updates a bounded number of constraint variables, each of which can change its state at most $|\mathbb{T}|$ times by the lattice height bound (cf. Theorem 4.2 below). With nesting depth bounded by `d` and `k` type variables, the total number of state changes is bounded by $O(N \cdot  |\mathbb{T}| \cdot  k)$; algorithm termination follows. The full proof is in Appendix A.7. QED.

## The Type Inference Algorithm

The complete inference algorithm composes the four update operators of §4.3 with the projection of §4.4 and the higher-order projection flow of §4.5. Its operation on a representative set of constructs is given below; we limit the discussion to the rules needed for the soundness theorem in §4.8.

**(R0) Declaration — declaredToBe.** If a parameter `x` carries an annotation $\tau$, binding the parameter calls $addDeclared(x, \tau)$ once. A conflicting second declaration transitions the template to `DECL_CONFLICT`.

**(R1) Lambda — initialise parameter Genericables.** For each function parameter `x` in `x -> body`, initialise $C(x) = \langle  NOTHING, \varepsilon, ANY, ANY \rangle$. Subsequent inference rules visiting the body collect contributions to the four slots.

**(R2) Assignment — extendToBe.** A slot-mutating assignment $slot := \tau$ in an Outline mutable parameter slot calls $addExtend(slot, \tau)$. A Python parameter-name rebinding $x = \tau$ is *not* propagated to the entry-parameter Genericable; it is modelled as a fresh local binding `x_local`, and the entry parameter's $\tau_e$ is unaffected. This distinction is the carrier-semantic boundary referenced in §2.1.

**(R3) Contextual use — hasToBe.** When a Genericable `x` is consumed by a definition-time context that expects $\tau$, the rule calls $addContext(x, \tau)$. For example, in `let y : tau = x`, the assignment records $\tau_h(x) := \tau_h(x) \sqcap \tau$. Multiple contexts meet into a joint requirement. A raw actual argument at `f(arg)` is not an R3 update: it is supplied only to the fresh projection session of R5.

**(R4) Structural access — definedToBe.** A field access `x.name` calls `addStructure(x, {name : ANY})`. An operator use `x + 1` calls `addStructure(x, NumericLike[Int])` under the conservative-numeric policy of the Outline carrier; under a Python carrier supporting `__add__` overloads, the constraint is the Protocol-level `Comparable` or `Addable` profile rather than a literal-numeric type.

**(R5) Function call — fresh projection.** When `f(arg)` is encountered, inference copies the current definition-time parameter snapshot into a fresh session and evaluates `project(C(param), infer(arg))` according to Definition 4.2. On success, it specializes the copied return type through the resulting substitution; on failure, it reports a typed error. The session is discarded after an ordinary call. A partial application instead returns the residual projected function of Definition 4.4. During fixed-point construction the copied source may be a current, not-yet-converged snapshot; the soundness theorem below concerns projection from the converged `C_def`.

Rules R0–R5 together form the inner loop of a single-module pass. The fixed-point algorithm of §4.7 wraps the inner loop to handle inter-module dependencies.

### Outline$_0$: From Algorithmic Rules to a Typing Judgement

To keep classical verification neat, we distinguish the *inference algorithm* (R0–R5 / Algorithm 1) from a *core calculus* **Outline$_0$** on which Progress and type preservation are stated. Outline$_0$ comprises literals, variables, $\lambda$-abstraction and application, `let`/`var` binding, record construction and field access, sequencing, `this`, and `this{...}`. Modules, `async`, and Poly overload selection lie outside Outline$_0$.

On Outline$_0$ we use three cooperating judgements (full rules in Appendix B):

```
Gamma |-_def e |> Sigma
        definition-time Genericable construction (R0–R4)
Sigma; tau_v |-_proj e_f |> tau_r
        fresh call-time projection (R5 / Definition 4.2)
Gamma |- e : tau
        expression typing (uses stable Sigma at applications)
```

The expression rules are standard except at application, which *always* goes through projection:

\begin{center}
\begin{minipage}{0.95\linewidth}\raggedright
$\Gamma \vdash e_1 : \tau_1 \to \tau_2$\\
$\Gamma \vdash e_2 : \tau_v$\\
$\Sigma_\{e_1\}; \tau_v \vdash_proj e_1 \triangleright \tau_r$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-App})$\\
$\Gamma \vdash e_1(e_2) : \tau_r$\\
\end{minipage}
\end{center}

T-MethodEntry introduces $this : This(\tau_recv, \tau_def)$ when checking a method body; T-This and T-ThisExtend are as in §5.3. The algorithmic reading R0–R5 realises these judgements on the success-state fragment; Theorem 4.4 remains the projection-soundness result for L1 inference, while Theorems P–C below are the L2 classical package for Outline$_0$ only.

## The Multi-Module Fixed-Point Algorithm

For multi-module programs, GCP runs the rules of §4.6 in an outer fixed-point loop. The loop visits modules in any order, re-running inference on each until no Genericable in any module changes state.

```
Algorithm 1 — Multi-module fixed-point inference
Require: a set M of modules
Ensure:  inferred types for every parameter in every module

  1: Initialise: for each module m in M, create LazySymbol
                  placeholders for every parameter, with
                  C(x) = < NOTHING, epsilon, ANY, ANY >
  2: repeat
  3:    changed <- false
  4:    for each m in M do
  5:        inferred <- inferModule(m, currentState)
                  // apply R0–R5 of §4.6
  6:        newState <- oldState(m) \sqcup_{\mathrm{info}} inferred
                  // monotone per-slot accumulation
  7:        if newState != oldState(m) then
  8:            changed <- true
  9:            oldState(m) <- newState
 10:        end if
 11:    end for
 12: until not changed or maxRounds reached
 13: return inferred types
```

Here $\sqcup_\{\mathrm{info}\}$ is the product-information accumulation: join on $\tau_e$, meet on $\tau_h$ and $\tau_f$, and the declaration-domain update on $\tau_d$. The result type of an R5 projection may become an operand of a caller-side R2–R4 update, so `inferModule` is a state-dependent transfer over the current global snapshot even though R5 never writes into the callee template itself.

`LazySymbol` is the mechanism for forward references: when module `A` mentions a name defined in module `B`, the inference in `A` is allowed to reference the symbol without first running `B`. Subsequent fixed-point rounds resolve the placeholder once `B` has been processed. The parameter `maxRounds` is an engineering safety net; in success-state runs of the algorithm it never triggers, and the algorithm reaches its fixed point in $O(M \cdot  N \cdot  |\mathbb{T}|)$ module-evaluation events with $O(N \cdot  |\mathbb{T}|)$ effective Genericable state changes (Theorem 4.6 below).

## Formal Guarantees

The full formal results of GCP are stated below with proof sketches. Complete proofs are deferred to Appendix A.3–A.10.

**Theorem 4.1 (Monotonicity).** On the success-state subspace, definition-time constraint construction is monotone in the product information order: `addExtend` only raises $\tau_e$ by join; `addContext` and `addStructure` only tighten $\tau_h$ and $\tau_f$ by meet; `addDeclared` writes once from $\varepsilon$ to a determined type. Call-time projection operates on a fresh copy of this state and does not alter the definition-time order.

**Proof sketch.** Direct case analysis on the four operators under the mixed-direction product order: the $\tau_e$ coordinate follows $\preceq$, while $\tau_h$ and $\tau_f$ follow its dual. Projection is excluded because it constructs a session-local copy rather than updating the definition-time state. Full proof in Appendix A.3. QED.

**Theorem 4.2 (Local convergence).** For a single parameter, definition-time constraint construction converges in $O(|\mathbb{T}|)$ steps under the success-state subspace. Specifically: $\tau_e$ rises from `NOTHING` at most $|\mathbb{T}|$ times; $\tau_h$ and $\tau_f$ descend from `ANY` at most $|\mathbb{T}|$ times; $\tau_d$ is written at most once. The total effective state changes are bounded by $3 \cdot  |\mathbb{T}| + 1$.

**Proof sketch.** By Theorem 4.1, each dimension can transition along a strictly monotone chain in the lattice. Lattice height is bounded by $|\mathbb{T}|$ (the engineering bounds of §2.2 enforce this), so each dimension stabilises in at most $|\mathbb{T}|$ steps. Full proof in Appendix A.5. QED.

A consequence is that definition-time iteration starts from the least-information state $C_def^\{(0)\} = \langle  NOTHING, \varepsilon, ANY, ANY \rangle$ in the mixed-direction product order and reaches a fixed point: every effective update advances one coordinate, and finite height rules out an infinite advancing chain. This argument requires only the structurally compatible success-state fragment, not a claim that the partial OEM operations form a complete lattice.

**Theorem 4.3 (Global convergence, single module).** For a single module containing `N` parameters, the inference algorithm terminates in $O(N \cdot  |\mathbb{T}|)$ effective constraint updates.

**Proof sketch.** Each of the `N` parameters contributes at most $O(|\mathbb{T}|)$ updates by Theorem 4.2; the sum is $O(N \cdot  |\mathbb{T}|)$. Full proof in Appendix A.6. QED.

**Theorem 4.4 (Projection soundness, conditional).** Under the read-only premise (fields and array elements treated as read-only; invariant in mutable positions), the carrier-language scope restriction (Outline parameter-slot semantics; Python parameter-name rebinding modelled as a fresh local binding), and the success-state premise (the template has not entered ERROR), if a call-time session successfully derives $project(C_def(x), \tau_v) = \sigma$, then its canonical call-local type $\tau_x' = norm(\tau_e \sqcup \tau_v)$ satisfies the applicable validity chain. Consequently the actual argument satisfies the stable required shape (and the declaration fence, when present), while variance-aware substitution makes $\sigma(R)$ a safe approximation of the runtime result. The definition template `C_def(x)` is unchanged by the ordinary-call projection.

**Proof sketch.** Definition 4.2 supplies the canonical least call-local coverage $\tau_x' = norm(\tau_e \sqcup \tau_v)$ below the applicable declaration and required-shape bounds. Transitivity therefore gives $\tau_v \preceq requiredShape(x)$ and, when declared, $\tau_v \preceq \tau_d$. Variance-aware substitution propagates $\tau_x'$ through the copied return template; Appendix Lemma A.3 establishes determinism and the required substitution property. The read-only premise preserves structural reasoning, and session locality preserves the original definition template for later calls. Outside the stated premises, the engine widens to `ANY` or transitions to ERROR. Full proof in Appendix A.8. QED.

**Theorem 4.5 (Projection termination, restated).** Repeated from §4.5 for completeness: the projection algorithm on bounded-depth nested generics terminates in $O(N \cdot  |\mathbb{T}| \cdot  k)$ steps. Full proof in Appendix A.7.

**Theorem 4.6 (Multi-module convergence).** For `M` modules containing `N` parameters in total, Algorithm 1 reaches its fixed point in $O(M \cdot  N \cdot  |\mathbb{T}|)$ module-evaluation events, while the number of *effective Genericable state changes* is $O(N \cdot  |\mathbb{T}|)$.

**Proof sketch.** We separate the two cost measures. Each of the `N` parameters contributes at most $O(|\mathbb{T}|)$ effective state changes by Theorem 4.2, so the whole run admits at most $O(N \cdot  |\mathbb{T}|)$ productive Genericable updates. Call an outer sweep *productive* if at least one Genericable advances during it; productive sweeps are therefore bounded by $O(N \cdot  |\mathbb{T}|)$ (plus one final non-productive sweep that detects convergence). Each sweep re-evaluates all `M` modules, so the number of module-evaluation events is $O(M \cdot  N \cdot  |\mathbb{T}|)$. The informal bound "outer iterations $\leq$ $|\mathbb{T}|$" is incorrect: a single sweep may advance several Genericables at once. Full proof in Appendix A.9. QED.

**Theorem 4.7 (Order-independence).** When every complete sweep reprocesses all constraints, the variance-aware projection and resulting module transfers are deterministic and monotone on the success-state fragment, the encountered join/meet operations are commutative, associative, and idempotent, `maxRounds` does not prematurely truncate, and the run does not enter ERROR, the converged Genericable templates are independent of the order in which modules are visited by Algorithm 1.

**Proof sketch.** Model each module as a state-dependent transfer $U_m(\Sigma)$ whose inference includes deterministic R5 projection over the current callee snapshots and whose output is accumulated by $\sqcup_\{\mathrm{info}\}$. Variance-aware least projection makes these successful-state transfers monotone; accumulation makes them inflationary. Every productive complete sweep therefore consumes at least one of the finitely many strict coordinate advances, and the first subsequent non-productive sweep terminates. Finite chaotic iteration from the least-information environment reaches the same least common fixed point under any module order satisfying the hypotheses. If `maxRounds` truncates or ERROR is reached, the run is explicitly outside the claim. Full proof in Appendix A.10. QED.

### Classical Safety on Outline$_0$ (Layer L2)

Theorems 4.1–4.7 concern the *inference* layer. Separately, Appendix B gives a big-step semantics $\rho \vdash e \Downarrow v$ for Outline$_0$ and proves the following classical results (numbered P/T/C so they do not collide with 4.x). Premises: success-state fragment, read-only variance as in §3, and $\rho \models \Gamma$ (runtime environments respect typing contexts).

**Theorem P (Progress).** If $\Gamma \vdash e : \tau$ and $\rho \models \Gamma$, then either `e` is a value or there exists `v` such that $\rho \vdash e \Downarrow v$.

**Theorem T (Type preservation).** If $\Gamma \vdash e : \tau$, $\rho \models \Gamma$, and $\rho \vdash e \Downarrow v$, then $typeof(v) \preceq \tau$.

**Theorem C (Projection–evaluation coherence).** If a stable template $\Sigma$ projects successfully as $\Sigma; \tau_v \vdash_proj e_f \triangleright \tau_r$ and the corresponding application evaluates as $\rho \vdash e_f(a) \Downarrow v_r$ with $\Gamma \vdash a : \tau_v$, then $typeof(v_r) \preceq \tau_r$.

The runtime lift of receiver-preserving `this` preservation (Theorem T-this) is stated with Theorem 5.1 in §5. Full proofs: Appendix B.

## Principal Types and Relative Completeness

The results so far establish that GCP is *monotone* (Theorem 4.1), *convergent* (Theorems 4.2–4.3, 4.6), *order-independent* (Theorem 4.7), and *conditionally sound* (Theorem 4.4) — but none of them says how *precise* the recovered type is. We close that gap here: on a naturally-characterised fragment, GCP recovers the **principal type**, so the exact-match evaluation of §8 becomes a corollary of a theorem rather than an empirical observation over a self-bounded domain.

**Definition 4.5 (fragment $\mathcal{F}$).** A program is in the *rank-1 read-only* fragment **$\mathcal{F}$** iff:

1. **Rank-1.** No rank-2 polymorphism: no higher-rank instantiation where a `Generic` must be universally quantified inside another function position (the Church-numeral `mul = m -> n -> f -> m(n(f))` is the canonical excluded form). This is the same boundary that makes Hindley–Milner complete [@wells-1999], so the clause is natural, not engine-specific.
2. **Read-only.** The §3 read-only premise: record/array members are not mutated after construction.
3. **Success-state.** The derivation never enters `ERROR` (Definition 4.3).
4. **Bounded principal type.** `guess(C)` lies strictly below every finite bound of §2.2 — structural path depth, Option/Union width, generic-instantiation depth, and monomorphic-specialisation count — so the fixed-point iteration reaches `guess(C)` before any widening fires.

Clause (4) restates §2.2 verbatim and is the honest scoping: a program whose principal type would exceed one of those bounds is widened to a common supertype, to `ANY`, or to a recursive-summary form (sound, incomplete). $\mathcal{F}$ is exactly the class on which GCP is complete. Note that $\mathcal{F}$ is a *completeness* fragment and is distinct from Outline$_0$ (§4.6.1): Outline$_0$ restricts the *language* to the evaluable immutable core, while $\mathcal{F}$ restricts the *programs* to rank-1 with a bounded principal type; the two share the read-only premise.

Recall the admissible interval of Definition 4.4: $\tau_e \preceq \tau \preceq requiredShape(C)$ (with $\tau_d \preceq \tau$ when declared). Write `A(C)` for the *inhabited* admissible types and `Min(C)` for its $\preceq$-minimal elements.

**Lemma 4.2 (value-collection exhaustiveness).** On the success-state fragment, the least fixed point of Algorithm 1 has, for every `x`, $\tau_e(x) = \sqcup \{ typeof(v) | v is a value assignable to x at any reachable point \}$. In particular no value source is missed: value evidence reaches `extendToBe` through exactly four paths — assignment, default argument values, call-site projection write-back, and Option-arm merge — all converging on `addExtendToBe`, whose merge is a join over *compatible* values (incompatibility is a rejection, not a silent drop). Full enumeration: Appendix A.16.

**Lemma 4.3 (join-completeness of the admissible interval).** For every `C` in $\mathcal{F}$, `A(C)` is non-empty, `Min(C)` is finite, and $\sqcup Min(C) \in \mathbb{T}$.

**Theorem 4.8 (principal types / relative completeness).** On $\mathcal{F}$, for every parameter `x` whose stable template `C` is in $\mathcal{F}$, GCP's reported type is admissible and $guess(C) = \sqcup Min(C)$ — the join of the $\preceq$-minimal inhabited admissible types.

**Proof sketch.** *Admissibility*: $\tau_e \preceq guess(C)$ is the `addExtendToBe` gate and $guess(C) \preceq requiredShape(C)$ is the `addHasToBe`/`addDefinedToBe` upper-bound gate; both hold in the success state, discharged by Theorem 4.4. *Principal*: `guess` returns the declared annotation when present (the unique minimal admissible type); otherwise the value coverage when it already satisfies every use (`domainAlreadySatisfiedByUpper` skips those uses — again the unique minimal type); otherwise the meet of the uses — the join of the minimal inhabited subtypes of `requiredShape(C)`, e.g. $String \sqcup Number = String|Number$ for `a -> a + 1`. Lemma 4.2 supplies the value join, Lemma 4.3 makes $\sqcup Min(C)$ well-defined, and the case analysis on `guess`'s precedence closes the equality. Full proof: Appendix A.16.

**Corollary 4.9 (exact-match completeness).** If the TypeEvalPy oracle label for a fact ID is the principal type of the corresponding Outline port, and that port is in $\mathcal{F}$, then GCP's reported label equals the oracle. The 513/513 of §8 is this corollary instantiated over the 513 fact IDs; §8.2 cites it, and §8.4's threats-to-validity is upgraded from "benchmark-directed development is a risk" to "the benchmark programs lie in $\mathcal{F}$, which is characterised independently."

---

Theorems 4.1–4.7 establish GCP as a monotone, convergent, conditionally projection-sound *inference framework* on a bounded type domain; Theorem 4.8 and Corollary 4.9 additionally establish that on the rank-1 read-only fragment $\mathcal{F}$ it computes the *principal* type, converting the empirical exact-match result of §8 into a corollary. Theorems P, T, and C add classical Progress and preservation for the core fragment Outline$_0$, without claiming those results for the full Outline surface language (see §1.3). §5 develops GCP's receiver-preserving `this` projection extension, which uses OEM transitivity (§3.4) and lifts static preservation (Theorem 5.1) to a runtime statement (Theorem T-this) and a chain-wide corollary.


# receiver-preserving `this`: GCP's Fluent-Chain Projection Extension

This section presents **receiver-preserving `this`**, GCP's flow-preserving projection extension for method chains in the presence of subtype extension. When a base class declares a method that returns "itself", existing solutions — F-bounded polymorphism, Scala self-types, TypeScript `this` types, Rust `Self`, and Swift `Self` — require the base class to *anticipate* extensions through a self-referential type parameter or annotation. receiver-preserving `this` removes that requirement: the base is authored without knowledge of a future extension, yet GCP retains the extension's concrete receiver type across the chain. We prove pointwise type preservation (Theorem 5.1) and its chain-wide lift (Corollary 5.2).

OEM is GCP's algebra of types — a relation on $\mathbb{T}$ — while the four-dimensional model of §4 is its inference core. receiver-preserving `this` is neither a separate framework nor a peer algorithm: it is a typing rule whose conclusion GCP projection (§4.4) produces when a fluent chain requires receiver preservation.

## Motivation: Type Degradation in Fluent Chains over Extended Types

Consider a base streaming abstraction:

```outline
outline Stream = <a> {
    data:   [a],
    filter: (p: a -> Bool) -> ???,
    map:    <b> (f: a -> b) -> ???
};
```

What return type should `filter` declare? If it returns `Stream<a>`, then any extension of `Stream` — for instance, an `AiFlow` that adds an LLM `prompt` method, or a `JudgeFlow` that adds a verdict-routing `judge` method — *degrades* to the base type after a single call. The extension's added members are no longer reachable in the chain. Long-form fluent APIs over extended types become impossible to write without losing type information at every operator step.

Existing solutions to this degradation all impose a cost on the base. **F-bounded polymorphism** [@canning-1989] requires the base to declare `Stream<Self extends Stream<Self>>`, complicating every method signature with a self-referential type parameter. **Scala self-types** [@odersky-scala-spec] require the base trait to declare `this: T =>` and the extension to satisfy a self-type bound. **TypeScript polymorphic `this`** [@bierman-typescript] is the closest in surface to receiver-preserving `this` but has limited propagation depth and interacts awkwardly with structural subtyping in long chains. **Rust `Self`** [@rust-reference] works elegantly with the ownership model but requires trait-bound choreography across nested trait hierarchies.

All five share a deeper limitation: the base class must *anticipate* that extensions might exist. The base must carry a `Self`-like parameter or self-type annotation in its declaration. In a setting where the base is authored before any extension is known — for instance, an ontology platform's `VirtualSet` abstraction authored years before the ontology of `Employee`, `Department`, `Project`, $\ldots$ extensions is even drafted, or, more pressingly, a stream library used by LLM-generated extensions the base author never imagined — this anticipation is structurally impossible. receiver-preserving `this` removes that requirement. The Outline regression suite includes the corresponding chain

```outline
outline Base = <i, o> {
  data: [i],
  map: (f: i -> o) -> this{ data = data.map(d -> f(d)) }
};
outline Stream = <i> Base<i> {
  filter: (pred: i -> Bool) ->
    this{ data = data.filter(d -> pred(d)) }
};
let result = Stream{ data = [1..10] }
  .filter(x -> x % 2 == 0)
  .map(x -> x * x);
```
which must infer without stack overflow or receiver erasure — the engineering witness for the static preservation claim of Theorem 5.1. The same degradation appears in ontology fluent chains such as `Employees.filter(...).assignedLaptop()`: after a conventional base return, the entity-specific edge is no longer in the closure. The companion VirtualSet system develops that ontology-world setting in full [@virtualset-companion].

## `this` Is the Receiver, Not the Definer

The conceptual move underlying receiver-preserving `this` is to read `this` as the *receiver* of the call — the entity on which the method is being invoked — rather than the *definer* — the entity in whose declaration the method appears. The two coincide in the standard nominal-OO reading, but in a structural-typing setting they need not, and the difference is what enables flow preservation.

```outline
let animal = {
    walk = () -> this,
    age  = 40
};

let me = animal {              // extension via record extension
    talk = () -> this,
    name = "Will",
    age  = 30
};

me.walk().talk().name;         // "Will"
```

`walk` is *defined* on `animal`. When `me.walk()` is invoked, `this` binds to the *receiver* `me`, so `walk()` returns `me` itself, not `animal`. The subsequent `.talk()` is then dispatched on `me`, which has the `talk` method; the final `.name` accesses `me`'s `name` field. The chain preserves all of `me`'s extensions without `animal` having declared anything about the possibility of being extended.

Figure \ref{fig:gcp-receiver-preserving-this} makes that contrast explicit against the conventional baseline. TypeScript can *write* a surface-similar fragment — methods that return `this`, objects that add fields — but the typed chain `me.walk().talk().name` does not go through: after `walk`, the static type collapses to the definer (`animal`), so `.talk` and `.name` are not members of the residual type. Polymorphic `this` helps *class* inheritance when the base anticipates subclasses; it does not give Outline-style unanticipated record extension the same chain retention. GCP's receiver-preserving `this` is what makes the Outline program above type-check and evaluate to `"Will"`.

\begin{figure*}[t]
\centering
\resizebox{\textwidth}{!}{\input{../figures/fig-04-receiver-preserving-this.tex}}
\caption{Receiver preservation on the running example \texttt{me.walk().talk().name}. Top: a conventional base return types \texttt{walk()} as the definer \texttt{animal}, so extension members \texttt{talk}/\texttt{name} are unavailable. Bottom: receiver-preserving \texttt{this} projects the actual receiver, so each step retains \texttt{me} and the chain yields \texttt{"Will"}.}
\label{fig:gcp-receiver-preserving-this}
\end{figure*}

Two implementation details support this semantics in GCP. First, the `this` expression in a method body has type $This(\tau_recv, \tau_def)$, a type-system decorator that records both the receiver and the definer; at projection time, GCP rewrites $\tau_recv$ to the actual receiver's type at the call site. Second, inside a method body the `definedToBe` dimension on `this` is constrained by $\tau_def$'s declared members only — the body cannot reach for extensions that exist on the receiver but not on the definer, preserving information hiding.

## The T-ThisExtend Typing Rule

The full algebraic content of receiver-preserving `this` lives in the `this{f_1 = v_1, ..., f_n = v_n}` construction — a "copy with extension" expression that produces a new value carrying the receiver's type with selected fields replaced.

```outline
outline Stream = <a> {
    data:   [a],
    filter: (p: a -> Bool) -> this{ data = data.filter(p) },
    map:    <b> (f: a -> b) -> this{ data = data.map(f) }
};
```

The return type of `filter` is `this{data = data.filter(p)}` — read as "the receiver's type, with `data` replaced by the filtered sub-array." When `filter` is invoked on an `AiFlow<String>` receiver, the result is `AiFlow<String>` with refined `data`; when invoked on a `JudgeFlow<String>` receiver, the result is `JudgeFlow<String>` with refined `data`. The base `Stream` author never anticipated either extension; both receive the preservation property as a consequence of the rule's structure.

The typing rule is given as a derivation step:

\begin{center}
\begin{minipage}{0.95\linewidth}\raggedright
$\Gamma \vdash this : This(\tau_recv, \tau_def)$\\
$\Gamma \vdash v_1 : \sigma_1    \cdots    \Gamma \vdash v_n : \sigma_n$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-ThisExtend})$\\
$\Gamma \vdash this\{f_1 = v_1, \ldots , f_n = v_n\} : This(\tau_recv \oplus \{f_i : \sigma_i | i \in [1, n]\}, \tau_def)$\\
\end{minipage}
\end{center}

The operator $\oplus$ is the field-wise extension operator. Its behaviour follows the OEM rules of §3.2 applied field-by-field:

- For $f_i \in fields(\tau_recv)$ — the field is being refined — $\oplus$ requires $\sigma_i \preceq \tau_recv.f_i$ (narrowing covariance) and takes $\tau_recv.f_i \oplus \ldots  = \sigma_i$ as the result. Under `override`, $\oplus$ admits either-direction subtyping and takes $\sigma_i$; under `overload`, $\oplus$ widens to a `Poly` of both. The detailed merge rules are inherited from §3.2 and treated formally in Appendix A.11.
- For $f_j \notin fields(\tau_recv)$ — the field is new — $\oplus$ simply adds the field with type $\sigma_j$.
- For any field `g` not mentioned in the `this{...}` extension — `g` $\notin$ `{f_1, ..., f_n}` — $\oplus$ leaves `g` untouched: $(\tau_recv \oplus \ldots ).g = \tau_recv.g$.

The third case is the structural heart of the preservation property: extensions that are not mentioned in the `this{...}` body are carried through unchanged. The base method body does not enumerate them; it cannot — they may not have existed when the base was written. They survive because $\oplus$ is a pointwise operator that touches only the fields explicitly named.

## Algebraic Properties of $\oplus$

The $\oplus$ operator inherits its algebraic structure from the OEM lattice of §3 and the merge rules of §3.2. Two properties matter for what follows.

**Width preservation.** If `f` $\in$ $fields(\tau_recv)$ and `f` $\notin$ `{f_1, ..., f_n}`, then $(\tau_recv \oplus \{f_i : \sigma_i\})$.f = $\tau_recv.f$. This is the structural commitment that fields outside the extension list are untouched.

**Narrowing covariance.** For any $f_i \in fields(\tau_recv)$ that is replaced (under the default merge rule), $(\tau_recv \oplus \{f_i : \sigma_i\}).f_i \preceq \tau_recv.f_i$. The operator narrows but does not widen along the existing field. Combined with width preservation, this yields the subtype relation $(\tau_recv \oplus \ldots ) \preceq \tau_recv$ for the default case.

The two properties together formalise the intuition that "extending the receiver by refining named fields produces a subtype of the receiver." Override and overload variants relax narrowing covariance to the bidirectional and Poly cases respectively; both still preserve the field-set width.

## Theorem 5.1: receiver-preserving `this` Type Preservation

The algebraic properties of $\oplus$ lift to the central theorem of this section.

**Theorem 5.1 (receiver-preserving `this` type preservation).** Let `m` be a method defined on entity $\tau_def$ with return expression of the form `this{f_1 = v_1, ..., f_n = v_n}`. For any $\tau_recv \preceq \tau_def$ and any well-typed `v_1, ..., v_n`, the return type $\tau_recv'$ of the call `r.m(...)` on a receiver $r : \tau_recv$ satisfies:

1. $\tau_recv' \preceq \tau_recv$ — the return type is still a subtype of the receiver, not degraded to $\tau_def$;

2. For any field `g` $\notin$ `{f_1, ..., f_n}`, $\tau_recv'.g = \tau_recv.g$ — fields outside the explicit extension list are preserved.

**Proof sketch.** The dispatch of `r.m(...)` binds `this` to $\tau_recv$ at the call site (GCP's $This(\tau_recv, \tau_def)$ decorator records this binding). The T-ThisExtend rule then produces

```
tau_recv' = tau_recv merge {f_i : sigma_i | i in [1, n]}
```

For (1): the algebraic properties of $\oplus$ give $(\tau_recv \oplus \ldots ) \preceq \tau_recv$ field-wise — refined fields satisfy $\sigma_i \preceq \tau_recv.f_i$ (or the override/overload variants which still produce subtype relations), and unmentioned fields are reflexive. OEM Rule R5 (width subtyping) then assembles the field-wise relations into the type-level relation $\tau_recv' \preceq \tau_recv$. For (2): immediate by the width-preservation property of $\oplus$. The full proof is in Appendix A.11. QED.

The theorem's content is that the dispatch reads `this` as the receiver and the merge operator $\oplus$ is structurally non-degrading. The two together guarantee that an `AiFlow<String>` receiver of `Stream.filter` returns `AiFlow<String>`, never `Stream<String>`; an extension chain that the base never knew about is preserved by the rule.

The conditional aspect of the theorem deserves note. The hypothesis $\tau_recv \preceq \tau_def$ requires that the receiver be a subtype of the definer in the OEM sense (§3) — i.e., the receiver structurally satisfies the definer's interface. This is the natural correctness condition for `r.m` to be dispatched at all: if the receiver does not satisfy the definer, method dispatch fails before `T-ThisExtend` is reached. Under that condition, preservation is unconditional.

**Theorem T-this (Runtime receiver retention).** Under the Outline$_0$ evaluation of Appendix B, if $\Gamma \vdash this\{f_i = e_i\} : This(\tau_recv \oplus \{f_i:\sigma_i\}, \tau_def)$ by T-ThisExtend, $\rho \models \Gamma$, and $\rho \vdash this\{f_i = e_i\} \Downarrow v$, then $typeof(v) \preceq \tau_recv$. This is the runtime counterpart of clause (1) above; the proof (Appendix B) pairs Theorem T with agreement between type-level $\oplus$ and runtime field override $\oplus_r$.

T-MethodEntry (Appendix B) is the missing premise former for T-ThisExtend: it introduces $this : This(\tau_recv, \tau_def)$ when checking a method body defined on $\tau_def$ and invoked at receiver type $\tau_recv$.

## Corollary 5.2: Chain-Wide Preservation

Theorem 5.1 is a pointwise statement: it preserves the type through one method call. The result of repeated application is the corollary that justifies fluent-chain programming over extended types.

**Corollary 5.2 (chain-wide preservation).** Let $r : \tau_recv$ be a receiver and let `m_1, ..., m_k` be methods, each defined on some $\tau_def_i \sqsupseteq \tau_recv$ and each returning `this{...}` in its body. Then the type of the chained call

```
r.m_1(...).m_2(...) ... .m_k(...)
```

is a subtype of $\tau_recv$. In particular, `r`'s concrete type is preserved through `k` steps; any field of $\tau_recv$ that is not refined by any of the `m_i` retains its original type along the chain.

**Proof.** By induction on `k`. The base case `k = 1` is Theorem 5.1 applied directly. For `k > 1`, the inductive hypothesis gives that $r.m_1(\ldots ).m_2(\ldots ) \cdots .m_\{k-1\}(\ldots ) : \tau'$ with $\tau' \preceq \tau_recv$. OEM transitivity (Theorem 3.1) gives $\tau' \preceq \tau_def_k$ because $\tau' \preceq \tau_recv \preceq \tau_def_k$; the hypothesis for Theorem 5.1 is satisfied at step `k`. Apply Theorem 5.1 to get $(r.m_1(\ldots ) \cdots .m_k(\ldots )) : \tau''$ with $\tau'' \preceq \tau'$; transitivity again gives $\tau'' \preceq \tau_recv$. The width-preservation clause of (2) carries through the chain by the same inductive argument. The full proof is in Appendix A.12. QED.

The corollary is the formal statement of what `Employee.filter(...).map(...).group_by(...)` accomplishes in the VirtualSet ontology-world application [@virtualset-companion]: at every step of the chain, the type system retains `VirtualSet<Employee>` — its structural shape, its entity-specific members, its declared metadata — without `VirtualSet`'s author ever needing to anticipate `Employee` or any other entity.

## Why receiver-preserving `this` Is Structurally Required for LLM x Ontology Navigation

The pointwise and chain-wide preservation results of this section have a direct consequence for the substrate-requirements paradigm developed in §6. Property P2 of that paradigm — *entity-dimension retention through chains* — states that a chain of operators must preserve the concrete entity type at every step, so that the GCP closure projection at the next step can include entity-specific members. Without that retention, the closure at step `i+1` would contain only the base-type members; entity-specific operators would be absent, and the LLM would fabricate them. P2 is exactly the chain-wide preservation of Corollary 5.2 on the Outline instantiation of GCP, and receiver-preserving `this` is the GCP extension that delivers it.

The connection runs from mechanism to application. The receiver-preserving `this` extension provides P2 as a typing-rule consequence; §6 then shows how the Outline instantiation combines that extension with OEM and runtime projection to support present-before-emit navigation. The other two correspondences are P1 from OEM plus Outline declarations, and P3 from GCP's `can_chain` runtime projection. The VirtualSet companion paper [@virtualset-companion] is the systems realisation that uses this retention for LLM-emitted ontology fluent chains; its architecture and evaluation are out of scope here.

The GCP mechanisms are now in place. §6 turns to the substrate-requirements paradigm satisfied by their Outline instantiation.


# The Substrate-Requirements Paradigm (P1/P2/P3)

The GCP mechanisms of §3–§5 are formal results about inference; they do not themselves establish what kind of LLM × ontology system an implementation can support. This section closes that gap. We formulate *present-before-emit ontology navigation*, identify three substrate properties P1, P2, P3 sufficient to deliver it, and show that the Outline instantiation of GCP provides them as zero-boilerplate intrinsics. Mainstream typed languages provide comparable mechanisms only with boilerplate that an LLM cannot reliably emit.

We adopt a *sufficiency* posture deliberately. The earlier exposition of the paradigm (preserved in the legacy VirtualSet draft) argued necessity in addition to sufficiency, but the necessity argument was structurally circular: the paradigm's definition presupposed properties whose necessity the argument then tried to prove. We do not repeat that argument here; instead, we state the paradigm precisely, formulate the three properties as sufficient conditions, and demonstrate that the Outline instantiation of GCP realises them. Whether weaker substrate properties might suffice for a *different* navigation paradigm is left open.

## The Present-Before-Emit Paradigm

The dominant pattern in type-guarded LLM code generation is *validate-after-emit*: the LLM emits a candidate, a checker validates it post hoc, an error returns, the LLM retries. TypeChat [@microsoft-typechat], DIN-SQL [@pourreza-2023-dinsql], MAC-SQL [@wang-mac-sql], ChatKBQA [@luo-chatkbqa], and the self-correction loops of Self-Refine and Reflexion all operate at this layer. The pattern is reactive: hallucinations occur, are detected, and are repaired.

We name a structurally distinct alternative: **present-before-emit ontology navigation**. Under this paradigm, at every chain step over an ontology, the substrate computes the *closure of legal next operators* on the current receiver — every field, edge, and method that the type system permits — and presents this closure to the LLM *before* the LLM emits. The LLM picks from inside the presented closure rather than emitting free-form and hoping the result validates. Hallucinated operators never appear in the LLM's input prompt, so they have no surface area through which to enter the chain. The reactive cycle of detect-and-repair is replaced by a proactive cycle of compute-and-present.

The paradigm is a procedural specification, not a type-system property. Its substrate requirements are what makes the procedural specification implementable.

## Three Substrate Properties

We formulate three substrate properties as *sufficient conditions* for the present-before-emit paradigm. The formulation is stated in a positive theorem-style — each property says what a substrate provides, not what would be needed to "avoid collapse" into another paradigm.

**Property P1 (Schema-Bounded Operator Naming).** Every operator legal at any chain step is explicitly named in the substrate's schema. The schema enumerates the finite set of operators reachable from any type and provides type-level access to that set without runtime reflection. *Consequence*: the closure of operators at any chain step is finite and statically enumerable; the navigator can present it directly to the LLM.

**Property P2 (Entity-Dimension Retention Through Chains).** When a chain operator is applied to a receiver of an extended type, the type system retains the concrete extended type at the result, not the base type at which the operator was declared. *Consequence*: the closure at chain step `i+1` includes entity-specific members of the receiver at step `i`, not merely the base-type members.

**Property P3 (Runtime Candidate-Closure Projection).** Given a receiver type at a chain step, the substrate provides a runtime-accessible projection function `can_chain(prefix)` that returns the closure of operators legal *at that chain state* — including operators whose legality depends on prior chain operators that have already executed (e.g., a `terminal` operator that disallows further chaining). *Consequence*: the closure presented to the LLM reflects not only static type structure but also chain-state evolution.

These three properties are jointly sufficient for present-before-emit: P1 makes the closure finite; P2 keeps it informative through extension chains; P3 keeps it accurate through chain-state evolution. Any substrate providing all three can host the paradigm. We do not claim they are *jointly necessary* — alternative navigation paradigms (generate-then-bind, schema-injection-in-prompt, token-level constrained decoding) may have different sufficiency profiles. The substrate-requirements analysis is bounded to present-before-emit.

## The Outline Instantiation of GCP Satisfies the Three Properties

GCP's OEM mechanism, receiver-preserving `this` projection extension, and runtime projection API realise P1, P2, P3 as zero-boilerplate intrinsics on the Outline carrier. We give the realisation constructively.

**P1 — Schema-Bounded Operator Naming via OEM + Outline's declaration calculus.** The Outline language declares entities, fields, methods, and relations as program text in the same syntax as the rest of the language (§2.1). GCP's OEM relation (§3) operates over $\mathbb{T}$, which is bounded in height per programme (§2.2). Together they entail that for any type $\tau \in \mathbb{T}$, the set of operators reachable from $\tau$ — every field, edge, method that OEM would admit — is finite and statically enumerable. The Outline runtime exposes this set as a type-level reflection API; the LLM-facing navigator queries it without any user-supplied annotation. P1 is delivered.

**P2 — Entity-Dimension Retention via receiver-preserving `this`.** Corollary 5.2 (chain-wide preservation) states exactly P2: when a chain of operators is applied to a receiver of type $\tau_recv$, every step preserves $\tau_recv$ as the result type. The closure at step `i+1` is computed against $\tau_recv$'s type, not the base type at which the operator was declared. Critically, the receiver does not need to declare itself "extension-aware"; the base classes (`VirtualSet`, `Stream`, etc.) carry the preservation via their `this{...}`-returning method signatures without anticipating any extension. P2 is delivered, and the implementation cost on the schema author is zero — exactly what an LLM-generated extension requires.

**P3 — Runtime Candidate-Closure Projection via GCP's `can_chain`.** The GCP inference engine of §4, when applied at LLM-navigation time, exposes a function `can_chain(prefix)` that takes the chain prefix as a typed term, runs the inference rules of §4.6 to recover the receiver expression's current inferred type $\tau_L$, and enumerates the schema operators whose receiver positions admit $\tau_L$ under OEM. The stable template's contextual and structural requirements remain meet-composed as $requiredShape = \tau_h \sqcap \tau_f$; ordinary calls inspect copied templates in fresh sessions rather than rewriting them. Candidate closure is sensitive to chain-state evolution because each prefix step yields a projected receiver type: a `terminal` operator that returns a scalar advances the chain into a "no-more-operators" mode that `can_chain` reflects. P3 is delivered.

The constructive realisation of P1/P2/P3 by the Outline instantiation of GCP is the structural content of Contribution C4. The realisation is zero-boilerplate: a schema author writes Outline declarations; a chain author (the LLM, or a human) writes operator chains; the LLM-facing navigator queries `can_chain` at every step. No `<Self extends Stream<Self>>` parameter appears anywhere. No `this: T =>` annotation. No `Self` trait bound.

## Comparison with Mainstream Typed Languages

We close by positioning the Outline instantiation of GCP against comparable mechanisms in mainstream typed languages. The comparison is over architecture-agnostic acceptance criteria: each substrate is asked whether it can deliver each of P1, P2, P3 without requiring boilerplate the LLM is not expected to spell.

| Substrate | P1 schema-bounded | P2 entity-dim retention | P3 runtime closure projection | Cost to LLM | Interpreter-native |
|---|---|---|---|---|---|
| **GCP on Outline (this paper)** | yes intrinsic via OEM + declarations | yes intrinsic via receiver-preserving `this` | yes intrinsic via GCP `can_chain` | none | yes |
| TypeScript | partial via reflective `tsc` API | partial via F-bounded `<T extends Self<T>>` | no no runtime projection (`tsc` is offline) | high: `class C extends Stream<T, C>` per entity | no (needs ts-morph adapter) |
| Kotlin | partial via annotation processing | partial via F-bounded `<T : Foo<T>>` | no no runtime projection | high: same shape as TypeScript | no (needs kotlinc-script driver) |
| Scala | partial via reflection or shapeless | partial via self-type `self: T =>` | no no runtime projection | medium: self-types brittle in deep chains | partial (Ammonite REPL) |
| Haskell | partial via `Data.Reflection` | partial via singletons / `DataKinds` | no no runtime projection | very high: expert-only | no |
| Java | partial via reflection | partial via F-bounded | no no runtime projection | high | no |

The pattern is consistent across the five mainstream substrates. Each can simulate one or two of P1/P2/P3 with sufficient programmer effort, but none provides all three as zero-boilerplate intrinsics. The simulation cost is paid by the chain author — for LLM-generation use, that author is the LLM itself — and an LLM that has to spell F-bound parameters or self-type annotations will misspell them, regenerating the original hallucination class the paradigm was meant to prevent.

We deliberately do not include a column for "latency budget" in this matrix. An earlier draft included latency thresholds — for instance, "P3 must compute in < 100 ms per call" — that, on reflection, were derived from the reference GCP-on-Outline implementation's measured `can_chain` latency. Such thresholds are self-serving acceptance criteria and would make the matrix a tautology. The matrix above is restricted to architecture-agnostic capability claims: whether each substrate can deliver each property intrinsically, regardless of speed.

## The Boundary of This Claim

We close with two clarifications.

**The paradigm is one paradigm among several.** The substrate requirements analysed here are sufficient for present-before-emit. Other architectures — generate-then-bind with grammar-level constrained decoding (LMQL, Outlines), retrieval-augmented schema injection (RAG-template approaches), self-correction loops (Reflexion, Self-Refine) — operate under different paradigms with different sufficiency profiles. We do not claim P1, P2, P3 are necessary for those paradigms.

**The realisation depends on the carrier.** P1, P2, P3 are delivered as intrinsics on the Outline carrier. The Python carrier (§7.2) uses OEM and GCP's four-dimensional inference but not the receiver-preserving `this` extension; Python has no `this{...}` construct, so P2 — chain-wide entity-dimension retention — is structurally inapplicable to its standard APIs. A Python-based realisation of this paradigm would require either a `this{...}` equivalent in its type-hint vocabulary or a reformulation that does not depend on P2.

The next section sketches two GCP realizations in their respective carriers.


# Two Carrier-Specific Applications (Pointer)

GCP is instantiated in two carrier settings with different downstream purposes. Outline activates its complete structural, projection, and fluent-chain mechanism; Python uses the four-dimensional inference core and structural matching to recover annotations. Detailed *application-system* architectures and domain benchmarks are reported in the companion papers [@virtualset-companion; @gcp-python-cgo]. Inference-strength evaluation on TypeEvalPy-paired Outline ports is §8.

## Outline Carrier: Typed Ontology Worlds for LLM Queries and Guarded Decisions

We instantiate GCP in **Outline**, a dynamic language whose structural declarations carry ontology worlds. **VirtualSet**, a companion typed ontology-world system for LLM data access and guarded decisions [@virtualset-companion], is built on this GCP-enabled Outline substrate. The model emits VirtualSet set expressions over a live entity-edge world rather than SQL strings; GCP checks each completed expression against the live world outline before any database effect. OEM supplies the structural lattice over which ontology entities, edges, and collection operators are organised; the four-dimensional core supplies runtime receiver-closure projection; and receiver-preserving `this` retains concrete entity-collection types across inherited operators such as `filter`. The VirtualSet architecture and evaluation, including controlled BIRD comparisons, parity and failure-sweep evidence, and the write-chain guard corpus, are reported in the companion paper [@virtualset-companion] and are out of scope here.

## Python Carrier: Zero-Annotation Ahead-of-Time Compilation

We also instantiate GCP in a zero-annotation Python ahead-of-time compilation pipeline that emits PEP 484 annotations for unannotated source, suitable for downstream consumption by `mypyc` [@gcp-python-cgo]. OEM is isomorphic to PEP 544 Protocols on Python's type-hint vocabulary, and GCP's four-dimensional inference constructs stable function templates from value coverage, contextual requirements, and intra-body structural access before specializing them at calls. The receiver-preserving `this` extension is inactive because Python has no `this{...}` construct. The pipeline architecture, supported-subset boundaries, benchmark protocol, and comparison with mypyc and alternative acceleration techniques are reported in the companion paper [@gcp-python-cgo] and are out of scope here.

## What the Two Pointers Indicate

The two realizations differ in carrier language, objective, downstream consumer, and available GCP mechanisms. They share the same four-dimensional inference framework and show that it is neither tied to ontology navigation nor to a single surface language. Detailed treatment of each is reserved for its companion paper [@virtualset-companion; @gcp-python-cgo].


# Evaluation

This section evaluates GCP's zero-annotation inference on a fact-paired port of the TypeEvalPy micro-benchmark [@typeevalpy]. GCP is a language-agnostic inference engine: carriers attach through frontends and answer adapters (Outline natively; Python via `py2asf`, §7; JavaScript/TypeScript are adapter work, §10.2). Here the engine is evaluated through its Outline carrier against the same oracle sites that the TypeEvalPy release uses to rank Python type-inference tools and LLM baselines. Evaluation proceeds in three tiers: (i) the paired Outline-port micro-benchmark (§8.1–§8.2); (ii) a mechanism-level capability suite (§8.3); and (iii) an oracle-free native-Python confirmation (§8.5). Application-system numbers for VirtualSet and the Python AOT pipeline remain in their companion papers [@virtualset-companion; @gcp-python-cgo].

## Protocol

**Source inventory.** We freeze the TypeEvalPy `soaps` release artifact: 513 unique FR/FP/LV facts across eight broad categories (assignments, classes, dicts, direct calls, functions, lambdas, lists, returns). Every fact retains its immutable release ID and is included in the denominator. Former Python-only templates are retained via documented `ADAPTED` Outline ports rather than excluded.

**Outline port.** Each template is rewritten as an Outline program that preserves the oracle site (function return, parameter, or local binding). Locators and language adaptations are recorded per row in the public fact manifest shipped with the artefact (`PORTABLE` or `ADAPTED`).

**Exact-match definition.** Every tool ranked by TypeEvalPy answers in Python's type vocabulary. GCP, evaluated through a carrier, does the same: the engine's benchmark frontend reports each oracle site in the benchmark's closed-world Python vocabulary, and a fact is exact when the reported label equals the frozen oracle label. Two deterministic mappings, applied uniformly across all 513 facts, constitute that reporting:

1. *Closed-world numeric reporting.* TypeEvalPy oracles are closed-world: they record `int` where the program only ever supplies integers. At integer-witness sites the engine accordingly reports its principal types `Number` and `String|Number` in their closed-world form (`int`; element-wise `str;int`).
2. *Python vocabulary for carrier representations.* The engine reports a structural record carrying a class's required fields and methods as that nominal class name, a callable constructor as the class object (`type`), and an immutable key map as `set`.

**Baseline.** On the same 513 fact IDs we compare against the strongest published TypeEvalPy result on those categories: Codestral-v0.1-22b with the Q\&A prompt [@typeevalpy; @codestral-2024], scoring 485/513 exact in the frozen `tools_exact_match_data.csv` artifact. Category-level exact rates, Wilson 95\% confidence intervals, and exact McNemar tests on discordant pairs are reported.

**Capability suite (separate).** GCP mechanisms with no counterpart in the TypeEvalPy Python tools are evaluated in a separate capability suite (§8.3) and are not folded into the exact-match denominator.

## Results

Table \ref{tab:gcp-typeevalpy-summary} states the primary claim. GCP is exact on every fact; Codestral Q\&A misses 28; every discordant pair favors GCP. This exact score is not an accident of a self-bounded domain: by Corollary 4.9 (§4.9), each fact ID is an instance of the principal-types theorem on the rank-1 read-only fragment $\mathcal{F}$ — the reported label equals the oracle because the oracle *is* the principal type of the Outline port, and the port lies in $\mathcal{F}$.

\begin{table}[t]
\centering
\caption{Paired exact-match summary on all 513 TypeEvalPy micro-benchmark fact IDs (Outline port; exact-match definition of §8.1).}
\label{tab:gcp-typeevalpy-summary}
\begin{tabular}{@{}ll@{}}
\toprule
Metric & Value \\
\midrule
GCP exact & \textbf{513/513 (100\%)} \\
Codestral-v0.1-22b Q\&A exact & 485/513 (94.54\%) \\
Exact-rate difference & $+5.46$\,pp \\
Discordant pairs & 28 GCP-only, 0 Codestral-only \\
Exact McNemar $p$ & $7.45 \times 10^{-9}$ \\
GCP Wilson 95\% CI & $99.26\%\text{--}100\%$ \\
Codestral Wilson 95\% CI & $92.22\%\text{--}96.20\%$ \\
GCP inference misses & \textbf{0/513} \\
\bottomrule
\end{tabular}
\end{table}

Figure \ref{fig:gcp-category-exact} and Table \ref{tab:gcp-typeevalpy-by-category} break the same comparison down by category. Significant single-category wins appear in assignments, returns, and classes; lambdas ties at 34/34.

\begin{figure*}[t]
\centering
\resizebox{\textwidth}{!}{\input{../figures/fig-05-category-exact.tex}}
\caption{Per-category exact-match rates for GCP versus Codestral Q\&A on the TypeEvalPy micro-benchmark fact IDs. GCP is 100\% in every category.}
\label{fig:gcp-category-exact}
\end{figure*}

\begin{table}[t]
\centering
\caption{Per-category exact match (GCP vs Codestral Q\&A) on TypeEvalPy micro-benchmark fact IDs.}
\label{tab:gcp-typeevalpy-by-category}
\begin{tabular}{@{}lrrrr@{}}
\toprule
Category & Facts & GCP & Codestral & McNemar $p$ \\
\midrule
assignments & 82 & 82/82 & 75/82 & $0.00781$ \\
direct\_calls & 24 & 24/24 & 20/24 & $0.0625$ \\
functions & 37 & 37/37 & 35/37 & $0.25$ \\
lambdas & 34 & 34/34 & 34/34 & — \\
lists & 60 & 60/60 & 58/60 & $0.25$ \\
dicts & 108 & 108/108 & 106/108 & $0.25$ \\
returns & 43 & 43/43 & 38/43 & $0.03125$ \\
classes & 125 & 125/125 & 119/125 & $0.015625$ \\
\midrule
\textbf{Total} & \textbf{513} & \textbf{513/513} & \textbf{485/513} & \textbf{$7.45 \times 10^{-9}$} \\
\bottomrule
\end{tabular}
\end{table}

## Beyond the Benchmark: Capability Evaluation

TypeEvalPy measures oracle recovery on micro-programs; it does not exercise the mechanisms that distinguish GCP from the tools it ranks. The toplas capability suite evaluates those mechanisms on executable Outline programs, as program-pair ablations (a FULL program exercising the mechanism, paired with an ABLATED variant that removes it) and expected-reject oracles. Table \ref{tab:gcp-capability-ablation} summarises the 24 mechanism observations: 15 positive and 9 expected rejects.

\begin{table}[t]
\centering
\caption{Capability ablation suite (orthogonal to §8.2). FULL programs exercise the mechanism; ABLATED / reject oracles remove it. Counts are mechanism observations, not TypeEvalPy facts.}
\label{tab:gcp-capability-ablation}
\begin{tabular}{@{}clllr@{}}
\toprule
ID & Mechanism & FULL outcome & ABLATED / reject & Pass/rej. \\
\midrule
A2 & Four-slot necessity & merged shape exact & \texttt{PROJECT\_FAIL} & 5 / 5 \\
A1 & receiver-preserving \texttt{this} retention & chain keeps derived fields & \texttt{FIELD\_NOT\_FOUND} & 6 / 3 \\
A3 & Fresh projection & unlike calls coexist & prior intact; 2nd rejected & 4 / 1 \\
\midrule
 & \textbf{Total} & & & \textbf{15 / 9} \\
\bottomrule
\end{tabular}
\end{table}

**Four-slot necessity (A2).** Merging independently sourced requirements — contextual (`hasToBe`) and structural (`definedToBe`) — into one constraint set is the failure mode of §4.1.1. The FULL programs infer merged record shapes exactly; the ABLATED variants, which under-supply one dimension, are correctly rejected with `PROJECT_FAIL`. The declared-anchor fence and value-coverage (`extendToBe`) directions are likewise witnessed by paired accept/reject programs.

**receiver-preserving `this` receiver retention (A1).** After `filter`/`map` chains over a derived stream type, the receiver's concrete subtype — including fields added by `this{...}` extension — remains in the closure on the FULL side, while ABLATED ordinary-return variants lose the derived field (`FIELD_NOT_FOUND`), reproducing the degradation that F-bounded and self-type mechanisms require annotations to avoid (§5). No TypeEvalPy category tests receiver retention because none of its Python tools support it.

**Fresh projection non-contamination (A3).** A polymorphic identity applied at `Integer` and then at `String` retains both results; a *failing* second call does not erase a prior successful projection; a curried call leaves a correct residual function. These witness the stable-template/disposable-session contract of §4.4.

**Expected rejection (soundness-facing).** TypeEvalPy scores only positive recovery; it has no wrong-program oracles. The suite's 9 expected rejects confirm that GCP's 100\% exact score in §8.2 is not obtained by over-acceptance: the same engine, unmodified, rejects the paired ill-typed programs.

**Higher-order generalization.** Two dedicated generalization suites (outside Table \ref{tab:gcp-capability-ablation}'s 24) guard that the engine fixes behind §8.2 are general rules, not benchmark patches: constraint-intersection narrowing across operand types and operator kinds, and observation back-propagation across one- and two-level higher-order chains with mixed result types.

These capabilities are reported separately, not folded into the §8.2 denominator, because the compared tools cannot attempt them; folding them in would overstate the paired comparison in GCP's favor.

## Threats to Validity

**Carrier port.** GCP is a language-agnostic engine evaluated here through its Outline carrier: oracles are TypeEvalPy release IDs, programs are Outline ports. The comparison is therefore on *paired fact IDs*, not a re-execution of Python binaries inside TypeEvalPy's harness. Every port decision is recorded per row in the fact manifest as `PORTABLE` or `ADAPTED`.

**Answer vocabulary.** The two mappings of §8.1 translate the engine's carrier-level types into the benchmark's closed-world Python vocabulary — the vocabulary every ranked tool answers in. Both mappings are total and deterministic, are applied uniformly to all 513 facts, and are documented in the artefact.

**Baseline artifact.** Codestral numbers are taken from the immutable TypeEvalPy `soaps` Q\&A artifact (`tools_exact_match_data.csv`) on matching fact IDs. We do not re-prompt Codestral on Outline source.

**Construct.** TypeEvalPy measures micro-benchmark oracle recovery. It does not measure ontology fluent-chain retention or four-slot necessity; those claims rest on the capability suite of §8.3 and on §4–§6. The exact-match result is, by Corollary 4.9, an instance of Theorem 4.8 on the rank-1 read-only fragment $\mathcal{F}$: the benchmark programs are rank-1 (no higher-rank instantiation occurs among the 513 fact ports), read-only (the ports use immutable bindings and construction rather than member mutation), and their principal types lie well inside the §2.2 bounds. The 3 rank-2 failures of the RQ1 suite (§4.9) mark the boundary the theorem predicts; none of the 513 benchmark facts approach that boundary.

**Native confirmation is same-engine.** §8.5 re-runs the same engine through a different harness; it is a harness-independence check, not an independent sample. It rules out port or vocabulary-mapping artifacts, but it cannot by itself establish that the engine is precise on programs with no TypeEvalPy provenance; that broader transfer question is left to future work.

## Native-Python Confirmation

The §8.2 result is measured through the Outline carrier. A reviewer will ask whether the claim survives a native Python harness, without the Outline port. We answer it directly: Meridian's native Python frontend (`py2asf`, §7) re-derives the same 513 fact IDs, emitting per-site facts with no Outline program involved.

**Oracle-free protocol.** The native run reads the same immutable 513-fact manifest (§8.1) and the same unmodified TypeEvalPy micro-benchmark sources. Meridian's `sites` exporter reports, for each inferred site, a `(file, line_number, col_offset, kind, symbol)` locator and a closed-world Python type set. Facts are paired in *strict* mode only, by exact `(file, line, col, kind, symbol)` key match; the *compat* mode relaxes only column drift and never uses ground-truth types to choose among co-located candidates. No step reads the benchmark's `main_gt.json`/`imported_gt.json` to align locators: the sole use of ground truth is the final predicted-vs-expected comparison, which is the definition of the benchmark, not an alignment oracle.

Table \ref{tab:gcp-native-confirm} reports the result. Strict exact is **513/513 (100\%)**, identical per category to §8.2; compat exact is also 513/513. Because the native path shares the engine but not the Outline port, this is a harness-independence check, not an independent sample: it rules out the possibility that the §8.2 result is an artifact of the port or of the answer-vocabulary mapping (§8.1), and it certifies that the oracle-free strict gate — not any expected-type disambiguation — is what produces 100\%.

\begin{table}[t]
\centering
\caption{Native-Python confirmation: Meridian \texttt{py2asf} on the same 513 TypeEvalPy fact IDs, strict oracle-free pairing.}
\label{tab:gcp-native-confirm}
\begin{tabular}{@{}lll@{}}
\toprule
Mode & Exact & Uses expected types to align? \\
\midrule
strict & \textbf{513/513 (100\%)} & no \\
compat & 513/513 (100\%) & no \\
\bottomrule
\end{tabular}
\end{table}

## Takeaway

On all 513 TypeEvalPy micro-benchmark fact IDs, answering in the benchmark's closed-world Python vocabulary, GCP achieves **100\% exact match** and is a statistically significant paired improvement over the strongest published Codestral Q\&A baseline on the same IDs. The same 100\% reproduces on Meridian's native Python harness under an oracle-free strict gate (§8.5). Beyond the benchmark, the capability suite shows that this exact score is delivered by an engine that also rejects the paired ill-typed programs, retains receivers across fluent chains, and keeps unlike calls uncontaminated — mechanisms the compared tools do not attempt. That combination is the primary empirical claim of this paper for inference strength. Application-domain evaluations remain in the companion papers.


# Related Work

GCP sits at the intersection of six research traditions. We organise the related work around them.

## Classical and Constraint-Based Type Inference

The foundational work is Milner's algorithm W [@milner-1978] and its extensions to recursive types, ML's let-polymorphism, and refinements by Damas–Milner and successors. GCP is, in this lineage, a constraint-based framework in the spirit of Pottier and Rémy's work [@pottier-remy-2005] on constraint-based inference with subtyping. Classical constraint-based inference generates one set of equality or subtype constraints and solves it simultaneously by unification; this approach handles Hindley–Milner languages well but cannot separate value-source, declaration-source, contextual-requirement, and structural-source evidence in dynamic-language settings. Treating these unlike facts as one kind of constraint produces the spurious conflicts that GCP's four-dimensional decomposition addresses.

Polymorphic inference under subtyping has been studied extensively [@aiken-wimmers-1993; @trifonov-smith-1996; @pottier-1998]; GCP inherits the lattice-based reasoning of this line. Its departure is *direction-dependent* update on four parallel slots: `extendToBe` ascends by join, `hasToBe` and `definedToBe` descend by meet as independent requirements, and `declaredToBe` is a single-assignment anchor. Its monotonicity (Theorem 4.1) and convergence (Theorems 4.2, 4.3, 4.6) are therefore statable per dimension on the mixed information order and provable through direct finite-height bounds.

The following table isolates the mechanism-level contrast a reader needs when asking whether GCP is "just" constraint solving, bidirectional checking, or abstract interpretation:

| Tradition | State | Direction of evidence | Call-site effect on definition | GCP difference |
|-----------|-------|-----------------------|--------------------------------|----------------|
| HM / unification | One equality or subtype set | Homogeneous | Instantiation may generalize, but unlike evidence is still one set | Four provenance slots; values and requirements never unify |
| Bidirectional checking | Synthesis / checking modes on expressions | Mode-directed, not provenance-directed | Annotations and context types drive checking | Definition/call *phases* on Genericable templates, not synth/check modes |
| Abstract interpretation | Abstract state with $\sqcup$ / $\sqcap$ | Often a single lattice or product | Transfer typically accumulates into the same abstract object | Fresh disposable projection sessions; ordinary calls do not write back |
| Demand-driven inference | Requirements flow from uses | Primarily upward/demand | Call sites often refine a shared type variable | Definition-time meets only; actuals checked in fresh sessions |
| **GCP** | Four-slot Genericable product | Join up / meet down / single-shot declaration | Copy–check–discard (or residual) | Stable templates + non-mutating ordinary-call projection |

GCP therefore sits closest to constraint-based analysis with subtyping, but its novelty is the *stable template / disposable session* contract together with the four-provenance product — not the mere presence of join and meet.

## Gradual Typing

Pierce and Turner's gradual typing [@pierce-turner-2000], extended by Siek and Taha [@siek-taha-2006], allows a programmer to annotate a program partially and have the type system fill in the rest with `Dynamic` or `?` types. The dominant industrial example is TypeScript [@microsoft-typescript], whose bidirectional type checking [@bierman-typescript] inherits the gradual approach. GCP is not a gradual type system in the standard sense — it does not introduce a `Dynamic` type at the language level or admit programmer-controlled gradual coverage. It is instead a *zero-annotation* inference framework: it recovers types without programmer input, with the engineering scope clause that recovery may widen to `ANY` for portions of a program outside its supported subset.

The relation between GCP and the gradual literature is therefore complementary. Gradual systems allow types to be partial by design; GCP recovers types automatically while declaring its recovery scope explicitly. Practical Python type-checker work — mypy [@mypy], Pyright [@pyright], pytype [@pytype] — operates in the gradual regime. Static Python [@statpython-2022] explores how gradual typing scales to industrial use; the Python GCP instantiation produces annotations that Static Python and mypyc-class compilers can consume.

## Structural Subtyping for Records, Objects, and Duck-Typed Languages

The classical record subtyping calculus [@pierce-records; @cardelli-bounded] formalises width and depth subtyping, providing the ancestor of OEM's Rule R5. GCP's OEM mechanism combines width subtyping with the open-Option clause (R8), the bidirectional delegation protocol of §3.3, and the explicit read-only premise of §3.5. Liskov and Wing's behavioural subtyping [@liskov-wing] is behavioural rather than syntactic; OEM is the syntactic / structural side, with the standard observation that program correctness under structural typing requires behavioural assumptions that GCP does not address.

TypeScript [@microsoft-typescript] is the closest structural-type predecessor in spirit: it matches by member shape, supports literal types, and has width subtyping. It diverges from OEM by retaining nominal commitments for class declarations even while dispatching structurally for object literals — a tension that produces well-known counter-intuitive behaviour. OEM is uniformly structural. Facebook's Flow [@flow-2014] applies a similar structural system to JavaScript; PEP 544 [@pep-544] adds structural typing to Python's PEP 484 type-hint vocabulary as Protocols, with which GCP's OEM mechanism is isomorphic on the Python carrier of §7.2.

## Demand-Driven and Bottom-Up Inference

Demand-driven inference — propagating requirements from program use toward type variables — has a long history [@mycroft-1980; @dube-feeley-2002]. GCP places contextual requirements in this tradition but restricts `hasToBe` updates to definition-time contexts and composes them by meet on a stable four-dimensional template. `hasToBe` meets the structural requirement `definedToBe` in `requiredShape`, while `extendToBe` separately records value coverage. Call-site arguments are checked in fresh projection sessions rather than accumulated into the definition's requirement slots. This separation avoids the spurious conflicts produced when classical unification tries to make values, expected types, and intra-body shapes equal.

Practical demand-driven systems include Static Python's call-site inference and various per-language attempts at bottom-up annotation prediction; the most ambitious are Type4Py [@type4py] and HiTyper [@hityper], which use machine-learned models trained on annotated Python corpora to predict types for unannotated code. TypeEvalPy [@typeevalpy] micro-benchmarks these tools and LLM baselines (including Codestral [@codestral-2024]) on FR/FP/LV oracle sites; §8 reports GCP's fact-paired Outline port against that inventory. GCP's approach is constructive (deterministic constraint propagation, no learned components); the Python AOT realization is evaluated separately in its companion paper [@gcp-python-cgo].

## Self-Types, F-Bounds, and Chain-Preserving Type Mechanisms

The mechanisms compared at the end of §5.1 — F-bounded polymorphism [@canning-1989], Bruce's MyType [@bruce-1995-mytype], Saito and Igarashi's ThisType [@saito-2009-thistype], Scala self-types [@odersky-scala-spec], TypeScript polymorphic `this` [@bierman-typescript], Swift `Self` [@swift-language-guide], Rust `Self` [@rust-reference] — form a three-decade tradition of approaches to the receiver-preservation problem. Each addresses a real instance of the problem but at structurally similar costs: the base must declare itself extension-aware, the extension must satisfy a self-type bound, or both. GCP's receiver-preserving `this` projection extension removes the anticipation requirement entirely, as developed in §5. Among the alternatives, TypeScript polymorphic `this` is closest in surface syntax to Outline's `this{...}` construction, but its propagation through long chains is empirically limited [@ts-handbook-this] — a difference traced in the legacy paper and the Outline language reference [@outlinerepo]. The structural comparison in §6.4's substrate matrix gives the per-property breakdown.

## Type-Guarded LLM Code Generation

The newest tradition in the picture is type-guarded LLM code generation. Constrained-decoding work — LMQL [@beurerkellner-2023-lmql] and Outlines [@willard-2023-outlines] — restricts the token-level distribution of an LLM during generation, enforcing grammatical and partial-type constraints at decoding time. The approach is empirically effective for JSON, regular expressions, and other grammatically-defined targets, but its token-level granularity is at the wrong layer for member-access-level type guarding, as discussed in the VirtualSet companion paper [@virtualset-companion]. PICARD [@picard-2021] and Synchromesh [@synchromesh] apply similar constraint-decoding ideas to SQL and other structured query languages; both share the granularity issue.

Reactive post-hoc validators — TypeChat [@microsoft-typechat] for JSON-against-TypeScript and the self-correction loops of Reflexion [@reflexion] and Self-Refine [@self-refine] — accept emitted output, validate it, return errors, and retry. Their structural commitment is *validate-after-emit*, the paradigm against which §6 contrasts present-before-emit. NL-to-SQL systems in this space include DIN-SQL [@pourreza-2023-dinsql], MAC-SQL [@wang-mac-sql], and ChatKBQA [@luo-chatkbqa]; each carries its own contribution to the question of how to manage retries and error feedback, but all operate in the validate-after-emit regime. The VirtualSet companion paper [@virtualset-companion] reports head-to-head accuracy results against these baselines.

Microsoft's TypeChat deserves separate mention. It is the most visible industrial datapoint for "type guards on LLM output." TypeChat validates LLM-emitted JSON against TypeScript type definitions and triggers an LLM-driven repair on mismatch. It is closest in spirit to GCP's Outline realization, but it differs in *grain* (a single round-trip per JSON document versus a chain step per member access) and in *paradigm* (validate-after-emit rather than present-before-emit). The substrate-requirements analysis of §6 places TypeChat outside the present-before-emit paradigm; its sufficiency profile is necessarily different, and we make no comparative claim against it on terms it was not designed to satisfy.


# Discussion and Conclusion

## Limitations

The GCP mechanisms and the paradigm of this paper are bounded in scope; we list the boundaries explicitly.

**Projection soundness (Theorem 4.4) and Outline$_0$ classical safety (Theorems P/T/C) are separate layers.** Theorem 4.4 guarantees call-session validity against a stable Genericable template. Theorems P, T, T-this, and C give Progress and preservation only for Outline$_0$ (§4.8.1, Appendix B). Both layers share the conditional clauses: (i) read-only premise for OEM width/array variance, (ii) success-state subspace excluding ERROR, (iii) carrier scope (Outline mutable slots; Python rebinding as fresh local). Programs that mutate fields after construction, use Python features outside §7.2, or rely on uncaptured operator overloads fall outside both clauses; the engine widens to `ANY` or reports ERROR.

**Theorem 4.7 (order-independence) is conditional.** The conditional clause is that `maxRounds` does not prematurely truncate the fixed-point loop. In production runs over very large multi-module programs, the engineering safety net occasionally triggers; the implementation falls back to a conservative widening rather than claiming order-independent results. The order-independence claim is therefore a property of the success-path algorithm, not an unconditional guarantee.

**P1/P2/P3 are sufficient, not necessary.** The substrate-requirements paradigm of §6 is positioned as a sufficient set of conditions for present-before-emit LLM × ontology navigation. We do not claim necessity. Alternative substrates with different property profiles may host alternative paradigms with different sufficiency conditions; the substrate-requirements analysis is scoped to present-before-emit only.

**Application-system metrics remain in companion papers.** §7 identifies two GCP realizations; VirtualSet domain numbers and Python AOT measurements are reported separately. This paper's empirical claim is the TypeEvalPy-paired inference evaluation of §8 (513/513 exact in the benchmark's closed-world Python vocabulary), not BIRD accuracy or mypyc speedups.

**The lattice-height bound $|\mathbb{T}|$ is per-program.** The convergence complexity bounds (Theorems 4.2, 4.3, 4.6) all carry $|\mathbb{T}|$ as a factor; in any concrete program, this is a finite integer determined by the engineering bounds of §2.2 and the actual types reached in inference. We do not give a worst-case bound on $|\mathbb{T}|$ as a function of program size — the engineering bounds depend on tunable parameters whose appropriate values vary by deployment. Reported wall-clock measurements in the companion papers correspond to typical settings; alternative settings would produce different absolute timings.

**Principal types are relative to the fragment $\mathcal{F}$.** The completeness result (Theorem 4.8, Corollary 4.9) holds on the rank-1 read-only fragment $\mathcal{F}$, not on all programs. A program outside $\mathcal{F}$ — rank-2 polymorphism, member mutation after construction, or a principal type exceeding a §2.2 bound — is widened to a common supertype, to `ANY`, or to a recursive-summary form (sound, incomplete). $\mathcal{F}$ is characterized independently of the engine's tunable bounds, but clause 4 of Definition 4.5 is still a boundedness hypothesis, not a universal completeness claim.

## Future Work

Six directions are worth flagging:

**Extending Outline$_0$ classical safety to the full surface language.** This paper develops $\Gamma \vdash e : \tau$, Progress, and subject reduction for the core fragment Outline$_0$. Lifting those results to import/export, async, and full Poly dispatch remains future work.

**A mechanised proof of the core results (bounded plan).** The proofs in Appendix A are paper-length proofs in the conventional structural-induction style. A mechanisation in a proof assistant would supply a stronger guarantee, and we scope it concretely rather than as an open promise: the highest-value and most tractable targets are, in dependency order, (i) the **OEM preorder** (Theorem 3.1, reflexivity + the R1–R8c transitivity case analysis of §A.2.2) together with open extensibility (Proposition 3.2) — the meta-theoretic statement about kind-local dispatch is itself an interesting formalisation target; (ii) **one convergence result** (Theorem 4.2 local convergence, whose mixed-information-order monotonicity is the seed for the rest of §A.5–§A.10); and (iii) **receiver-preserving `this` preservation** (Theorem 5.1, whose $\oplus$ algebra and transitivity use are self-contained). A fourth target — **the principal-types result** (Theorem 4.8 and Lemmas 4.2–4.3) — becomes mechanical once the OEM preorder and the value-collection enumeration are in place, and is a natural capstone because it reduces the empirical claim of §8 to a machine-checked corollary. We target Lean 4 or Coq, and we do not claim any mechanisation in this version; the dependency order of §A.15 is chosen precisely so a future mechanisation can proceed top-down without re-proving lower layers.

**A fourth substrate property for streaming and multi-modal pipelines.** The paradigm of §6 covers synchronous structured-query navigation. Streaming pipelines (where chain operators may emit values asynchronously) and multi-modal LLM agents (where the navigator must coordinate text, image, and structured outputs in a single chain) may require additional substrate properties — a potential P4 governing temporal consistency or modality coherence. Whether such a P4 admits a clean structural statement, and what GCP extension would deliver it, is open.

**Porting GCP to additional carriers.** GCP is currently instantiated in Outline and Python. A JavaScript / TypeScript carrier would extend its reach into web-stack code generation; a Lua or Ruby carrier would broaden dynamic-language coverage. Each port would require a carrier-specific frontend and would expose the GCP mechanisms permitted by the carrier, in the same way Python uses OEM and the inference core but not receiver-preserving `this`.

**Refining the Python carrier's coverage of `getattr` / `setattr`.** The current Python subset excludes dynamic attribute access. A principled handling — perhaps via constraint propagation under an abstract "Reflective" type — would extend GCP's Python reach significantly. The interaction between reflective access and the soundness theorem is delicate.

**Closing the loop with deployment-layer accuracy lifters.** The contrastive-exemplar library and heterogeneous-model judge of VirtualSet [@virtualset-companion] are deployment-layer components outside GCP's formal guarantee. A future framework might integrate one or both into inference itself — using exemplar libraries to influence definition-time contextual requirements (`hasToBe`, refined by meet), or a judge to provide a second signal on `definedToBe`, without treating call-site arguments as updates to stable templates. Whether this preserves the formal results of §3–§5 is open.

## Conclusion

We presented **Generic Constraints Projection (GCP)**, a zero-annotation inference framework for dynamic languages. Its four-dimensional Genericable model separates value coverage by join, contextual and structural requirements by meet, and declarations as single-assignment anchors on stable definition-time templates; ordinary calls project fresh copies rather than mutating those templates. Its projection and fixed-point algorithms are monotone, convergent in $O(N\cdot |\mathbb{T}|)$ steps, order-independent under their stated conditions, and conditionally projection-sound on the success-state fragment. On the rank-1 read-only fragment $\mathcal{F}$ it recovers the **principal type** — the join of the $\preceq$-minimal admissible types (Theorem 4.8) — so the exact-match result is a corollary rather than an empirical observation over a self-bounded domain. OEM provides GCP's structural compatibility relation, while receiver-preserving `this` extends projection to preserve concrete receivers across fluent chains. We identified three substrate properties — schema-bounded operator naming, entity-dimension retention, and runtime closure projection — sufficient for present-before-emit LLM × ontology navigation, and showed that GCP on Outline provides them as zero-boilerplate intrinsics. Empirically, on all 513 TypeEvalPy micro-benchmark fact IDs, answering in the benchmark's closed-world Python vocabulary, GCP achieves **513/513 exact match (100\%)**, a statistically significant paired improvement over Codestral-v0.1-22b Q\&A (485/513; McNemar $p = 7.45 \times 10^{-9}$). Application-system evaluations for VirtualSet and Python AOT remain in companion papers.

The structural commitment of the work is that *the type information dynamic languages have been said to "lack" is recoverable in a supported fragment* — under the right decomposition of constraint sources, the right projection extension for chain preservation, and the right open-extensible structural relation over which both operate. The Outline Genericable suite shows that four slots and fresh projection are not optional packaging: collapsing them recreates the spurious conflicts GCP was designed to eliminate. The TypeEvalPy-paired corpus shows that the recovered types are exact on every transferable oracle site of that benchmark — and Theorem 4.8 explains *why*, as an instance of principal-type recovery on $\mathcal{F}$.

The artefact — the GCP implementation, the Outline language and runtime, the Python frontend (`py2asf`), the toplas TypeEvalPy-paired corpus, and reproducibility scripts — is open-source [@gcprepo; @outlinerepo].


# Appendix A: Proofs

This appendix gives complete proofs of every formal result stated in §3, §4, and §5. The proofs are organised by dependency rather than by section of first appearance: the algebraic preliminaries (§A.1) come first, then the OEM properties (§A.2), then — building on them — monotonicity (§A.3), the structural-meet lemma (§A.4), local and global convergence (§A.5–§A.6), projection termination (§A.7), conditional soundness (§A.8), multi-module convergence (§A.9), order-independence (§A.10), and finally the receiver-preserving `this` results (§A.11–§A.12), the computability of `can_chain` (§A.13), a remark on GCPToSQL equivalence (§A.14), and the principal-types / relative-completeness result (§A.16). §A.15 records the dependency graph.

Notation follows the main text. $\mathbb{T}$ is the Outline type set; $\preceq$ is the OEM subtype relation; $\sqcup$ and $\sqcap$ are the join and meet on the OEM preorder, defined on structurally compatible pairs; `NOTHING` and `ANY` are the bottom and top elements. $|\mathbb{T}|$ denotes the height of the type lattice — the length of the longest $\preceq$-chain — which is finite for any given programme under the abstract-domain bounds of §2.2. The four Genericable slots are $C(x) = \langle \tau_e, \tau_d, \tau_h, \tau_f\rangle$ with $\tau_d$ ranging over $D = \{\varepsilon\} \cup \mathbb{T} \cup \{DECL_CONFLICT\}$ as in Definition 4.1.

All convergence, soundness, and order-independence results are stated on the **success-state subspace** — the set of constraint states that have not entered the absorbing ERROR state of Definition 4.3. ERROR is treated throughout as a separate terminal condition.

---

## Preliminaries: The Type Lattice

### Type syntax

Outline types are defined by the grammar of §2.2, reproduced here for self-containedness:

```
tau ::=
  | prim                              -- STRING, INTEGER, LONG, FLOAT, DOUBLE,
  |                                   --   NUMBER, BOOL, SYMBOL, UNIT, NOTHING, ANY
  | #c                                -- literal type (c a literal value)
  | Entity(N, [f_i : tau_i | i in I])    -- named entity
  | Tuple([f_i : tau_i | i in I])        -- anonymous structured record
  | Array(tau)                          -- homogeneous ordered array
  | Dict(tau_k, tau_v)                    -- key-value dictionary
  | Option(tau_1, ..., tau_n)               -- sum type (tagged union)
  | tau_1 -> tau_2                         -- function type
  | G[C]                              -- Genericable carrying constraint tuple C
  | Ref(alpha)                            -- type-variable placeholder
  | This(tau_recv, tau_def)               -- receiver-preserving this decorator
```

The primitive types carry the numeric-promotion preorder $Int \preceq Number$, $Long \preceq Number$, $Float \preceq Number$, $Double \preceq Number$, and every literal `#c` satisfies $\#c \preceq T(c)$, where `T(c)` is the literal's base type.

### The OEM relation

The OEM relation $\preceq \subseteq \mathbb{T} \times  \mathbb{T}$ is the relation generated by the rules R1–R8 of §3.2. We restate the rules here and **make explicit the third Option clause (R8c)**, which the running text of §3.2 elides but which the authoritative constraint specification carries and which the transitivity proof of §A.2.2 requires.

```
(R1)  Reflexivity      |- tau <: tau

(R2)  Transitivity     |- tau <: sigma   |- sigma <: rho
                       -------------------
                       |- tau <: rho

(R3)  Top / Bottom     |- NOTHING <: tau        |- tau <: ANY

(R4)  Promotion        |- Int <: Number   |- Long <: Number
                       |- Float <: Number |- Double <: Number   |- #c <: T(c)

(R5)  Width Subtyping  |- foralli in J. tau_i <: sigma_i      J subseteq I
                       ---------------------------------------------
                       |- {f_i : tau_i | i in I} <: {f_j : sigma_j | j in J}
                       (read-only premise; mutable fields are invariant)

(R6)  Function         |- sigma_1 <: tau_1    |- tau_2 <: sigma_2
                       -----------------------------
                       |- (tau_1 -> tau_2) <: (sigma_1 -> sigma_2)

(R7)  Array            |- tau <: sigma
                       ---------------------
                       |- Array(tau) <: Array(sigma)
                       (read-only premise; mutable arrays are invariant)

(R8a) Option (parent)  |- foralli. tau_i <: sigma
                       -----------------------------
                       |- Option(tau_1, ..., tau_n) <: sigma

(R8b) Option (child)   |- existsj. tau <: sigma_j
                       -----------------------------
                       |- tau <: Option(sigma_1, ..., sigma_n)

(R8c) Option (both)    |- foralli. existsj. tau_i <: sigma_j
                       -------------------------------------------
                       |- Option(tau_1, ..., tau_m) <: Option(sigma_1, ..., sigma_n)
```

R8c is derivable from R8a and R8b together with transitivity, but stating it explicitly is convenient for the structural induction below, and it matches the three-clause Option treatment of the constraint specification.

### Lattice height

$(\mathbb{T}, \preceq)$ is not a complete lattice — $\sqcup$ and $\sqcap$ are partial, defined only on structurally compatible pairs (Lemma 4.1 gives the structured-record case; Definitions 4.1b–4.1c in §4.4 fix compatibility, partiality, OEM equivalence `~=`, and the deterministic canonicalizer `norm`). It is, however, of **finite height**: for any $\tau$, the longest $\preceq$-chain from `NOTHING` to $\tau$ is finite. We write $|\mathbb{T}|$ for this height. Concretely, the abstract-domain bounds of §2.2 — bounded field-path depth `d`, bounded Option/Union width `k`, bounded generic-instantiation depth, bounded monomorphisation count, and recursive-type summarisation — guarantee that no infinite strictly-ascending or strictly-descending chain exists. $|\mathbb{T}|$ is therefore a finite positive integer determined by the types occurring in the analysed programme.

Genericable states use the mixed information order: $\tau_e$ follows $\preceq$, $\tau_h$ and $\tau_f$ follow its dual, and declarations use $\varepsilon \sqsubseteq_d \tau \sqsubseteq_d DECL_CONFLICT$ for each $\tau \in \mathbb{T}$ (distinct declared types are incomparable before conflict). The least-information Genericable is therefore $\langle NOTHING, \varepsilon, ANY, ANY\rangle$. All fixed-point arguments below concern compatible success-state update chains in this finite-height product order; they do not assume that partial OEM joins and meets form a complete lattice.

---

## OEM Properties (Theorem 3.1, Proposition 3.2)

### Reflexivity

**Lemma A.1 (Reflexivity).** For every $\tau \in \mathbb{T}$, $\tau \preceq \tau$.

*Proof.* Immediate from R1. QED.

### Transitivity and the preorder property

**Theorem 3.1 (OEM preorder).** $\preceq$ is reflexive and transitive; hence $(\mathbb{T}, \preceq)$ is a preorder.

*Proof.* Reflexivity is Lemma A.1. Transitivity is proved by induction on the combined structure of the three types $\tau, \sigma, \rho$ with $\tau \preceq \sigma$ and $\sigma \preceq \rho$.

**Case 1 — primitives and literals.** The numeric-promotion chains ($Int \preceq Number \preceq ANY$) and literal promotions ($\#c \preceq T(c) \preceq ANY$) are finite chains of length $\leq$ 3; the $NOTHING \preceq \tau$ and $\tau \preceq ANY$ facts are R3 axioms. All compositions are immediate.

**Case 2 — structured records.** Let $\tau = \{f_i : \tau_i | i \in I\}$, $\sigma = \{f_j : \sigma_j | j \in J\}$, $\rho = \{f_k : \rho_k | k \in K\}$ with `K subseteq J subseteq I` (forced by two applications of R5). From $\tau \preceq \sigma$: $\forall j \in J. \tau_j \preceq \sigma_j$. From $\sigma \preceq \rho$: $\forall k \in K. \sigma_k \preceq \rho_k$. For each `k in K subseteq J`, the induction hypothesis on the field types gives $\tau_k \preceq \rho_k$. R5 on field set `K subseteq I` yields $\tau \preceq \rho$.

**Case 3 — function types.** Let $\tau = \tau_1 \to \tau_2$, $\sigma = \sigma_1 \to \sigma_2$, $\rho = \rho_1 \to \rho_2$. From $\tau \preceq \sigma$ (R6): $\sigma_1 \preceq \tau_1$ and $\tau_2 \preceq \sigma_2$. From $\sigma \preceq \rho$ (R6): $\rho_1 \preceq \sigma_1$ and $\sigma_2 \preceq \rho_2$. The induction hypothesis gives $\rho_1 \preceq \sigma_1 \preceq \tau_1$ $\Rightarrow$ $\rho_1 \preceq \tau_1$ (contravariant argument) and $\tau_2 \preceq \sigma_2 \preceq \rho_2$ $\Rightarrow$ $\tau_2 \preceq \rho_2$ (covariant result). R6 then yields $\tau \preceq \rho$.

**Case 4 — arrays.** With $\tau = Array(\tau')$, $\sigma = Array(\sigma')$, $\rho = Array(\rho')$, the induction hypothesis on the element types gives $\tau' \preceq \rho'$, and R7 yields $\tau \preceq \rho$.

**Case 5 — sum types.** All Option sub-positions are handled by R8a/R8b/R8c. There are, up to symmetry, five sub-cases depending on which of $\tau, \sigma, \rho$ are Options.

- *(5a) $\tau$ is an Option, $\sigma$, $\rho$ non-Option.* $\tau = Option(\tau_1, \ldots , \tau_m)$. R8a on $\tau \preceq \sigma$ gives $\forall i. \tau_i \preceq \sigma$; with $\sigma \preceq \rho$ and the induction hypothesis, $\forall i. \tau_i \preceq \rho$; R8a yields $\tau \preceq \rho$.

- *(5b) $\sigma$ is an Option, $\tau$, $\rho$ non-Option.* $\sigma = Option(\sigma_1, \ldots , \sigma_n)$. R8b on $\tau \preceq \sigma$ gives $\exists j. \tau \preceq \sigma_j$; R8a on $\sigma \preceq \rho$ gives $\forall i. \sigma_i \preceq \rho$, in particular $\sigma_j \preceq \rho$. The induction hypothesis gives $\tau \preceq \sigma_j \preceq \rho$ $\Rightarrow$ $\tau \preceq \rho$.

- *(5c) $\rho$ is an Option, $\tau$, $\sigma$ non-Option.* $\rho = Option(\rho_1, \ldots , \rho_p)$. R8b on $\sigma \preceq \rho$ gives $\exists k. \sigma \preceq \rho_k$. The induction hypothesis gives $\tau \preceq \sigma \preceq \rho_k$ $\Rightarrow$ $\tau \preceq \rho_k$; R8b yields $\tau \preceq \rho$.

- *(5d) $\tau$, $\sigma$ Options, $\rho$ non-Option.* $\tau = Option(\tau_i)_\{i\}$, $\sigma = Option(\sigma_j)_\{j\}$. R8c on $\tau \preceq \sigma$ gives $\forall i \exists j. \tau_i \preceq \sigma_j$. R8a on $\sigma \preceq \rho$ gives $\forall j. \sigma_j \preceq \rho$. For each `i`, pick the witness `j(i)`: $\tau_i \preceq \sigma_\{j(i)\} \preceq \rho$, so by the induction hypothesis $\tau_i \preceq \rho$. Hence $\forall i. \tau_i \preceq \rho$, and R8a yields $\tau \preceq \rho$.

- *(5e) $\tau$, $\sigma$, $\rho$ all Options (the full Option-Option-Option case).* $\tau = Option(\tau_i)_i$, $\sigma = Option(\sigma_j)_j$, $\rho = Option(\rho_k)_k$. R8c on $\tau \preceq \sigma$: $\forall i \exists j. \tau_i \preceq \sigma_j$. R8c on $\sigma \preceq \rho$: $\forall j \exists k. \sigma_j \preceq \rho_k$. Compose the two witness functions: for each `i`, take `j(i)` then `k(j(i))`, giving $\tau_i \preceq \sigma_\{j(i)\} \preceq \rho_\{k(j(i))\}$. The induction hypothesis yields $\tau_i \preceq \rho_\{k(j(i))\}$, hence $\forall i \exists k. \tau_i \preceq \rho_k$, and R8c yields $\tau \preceq \rho$. The remaining mixed configurations (e.g. $\tau$, $\rho$ Options with $\sigma$ non-Option) reduce to compositions of (5a)–(5c).

**Case 6 — Genericable and This decorators.** A Genericable `G[C]` enters $\preceq$ only after projection has instantiated it to a concrete type (Definition 4.2); its $\preceq$ relations are then those of the instantiated type, already covered by Cases 1–5. The $This(\tau_recv, \tau_def)$ decorator's $\preceq$ relation is determined by $\tau_recv$ (its observable type at the call site; see §A.11), again reducing to Cases 1–5.

All cases discharged; transitivity holds, and $(\mathbb{T}, \preceq)$ is a preorder. QED.

### Open extensibility

**Proposition 3.2 (Open extensibility).** Let $\preceq$ be defined by R1–R8 over $\mathbb{T}$, all of whose matcher implementations are kind-local (Definition 3.2), and let $\tau_new$ be a new type kind providing kind-local `tryIamYou` and `tryYouAreMe` implementations consistent with the rule schemata. Let $\mathbb{T}' = \mathbb{T} \cup \{\tau_new\}$ and let $\preceq'$ be the relation defined by R1–R8 over $\mathbb{T}'$. Then $\preceq' |_\mathbb{T} = \preceq$ — the extension agrees with the original relation on the original type set.

*Proof.* The bidirectional delegation protocol decides $\tau_1 \preceq' \tau_2$ by (1) calling $\tau_1.tryIamYou(\tau_2)$, and on failure (2) calling $\tau_2.tryYouAreMe(\tau_1)$. Take any $\tau_1, \tau_2 \in \mathbb{T}$ (neither is $\tau_new$). Since both were formed over $\mathbb{T}$, $\tau_new$ occurs structurally in neither; we show this by induction on type structure: primitives and literals contain no sub-components; records, functions, arrays, and Options formed over $\mathbb{T}$ have all sub-components in $\mathbb{T}$, to which the induction hypothesis applies. Both dispatch targets are implementations belonging to types already in $\mathbb{T}$. By kind-locality (Definition 3.2), each verdict is a function of R1–R8 and the structure of $\tau_1, \tau_2$ alone — and that structure mentions only kinds in $\mathbb{T}$. Recursive sub-calls generated during the derivation are again on sub-components in $\mathbb{T}$, so by induction on the derivation every dispatch decision coincides with its pre-extension counterpart. Hence $\tau_1 \preceq' \tau_2 \Longleftrightarrow \tau_1 \preceq \tau_2$, and $\preceq'$ restricted to $\mathbb{T}$ is exactly $\preceq$. QED.

Kind-locality is not an additional axiom imposed on implementors; it is a consequence of the protocol's interface, which passes matcher implementations only their two argument types and offers no handle on the ambient type set. The hypothesis makes that interface discipline explicit so the proposition is a theorem about the protocol rather than a claim about implementor behaviour.

The proposition formalises the engineering claim of §3.3: a new type kind is admitted into the OEM relation by implementing the two-method protocol, and the admission cannot retroactively change any subtype fact between pre-existing types. The protocol is the open-extension point; the mathematical relation is unchanged on the old domain.

---

## Monotonicity (Theorem 4.1)

**Theorem 4.1 (Monotonicity).** On the success-state subspace, definition-time constraint construction is monotone in the mixed-direction product order. Specifically, for every $\tau \in \mathbb{T}$:

1. $addExtend(\tau)$: $\tau_e^\{new\} = \tau_e \sqcup \tau \succeq \tau_e$ (join, ascends);
2. $addContext(\tau)$: $\tau_h^\{new\} = \tau_h \sqcap \tau \preceq \tau_h$ (meet, descends);
3. $addStructure(\tau)$: $\tau_f^\{new\} = \tau_f \sqcap \tau \preceq \tau_f$ (meet, descends);
4. $addDeclared(\tau)$: single assignment from $\varepsilon$ to a determined type; a second, inconsistent write transitions to `DECL_CONFLICT` and leaves the success-state subspace.

*Proof.* Order Genericable states componentwise, using $\preceq$ for value coverage and its dual for contextual and structural requirements. (1) By definition $\tau_e^\{new\} = \tau_e \sqcup \tau$; the join is the least upper bound, so $\tau_e^\{new\} \succeq \tau_e$. (2) $\tau_h^\{new\} = \tau_h \sqcap \tau$; the meet is the greatest lower bound, so $\tau_h^\{new\} \preceq \tau_h$. (3) Identically, $\tau_f^\{new\} \preceq \tau_f$. (4) From $\varepsilon$, `addDeclared` writes the supplied type once; writing the same type again is a no-op; writing a different type sends $\tau_d$ to `DECL_CONFLICT`, outside the success-state subspace.

Each derivation slot therefore moves monotonically in its designated component order, and the declaration slot is written at most once. Ordinary call-time projection constructs a fresh session-local copy and is excluded from `F`. Hence definition-time `F` is monotone. QED.

---

## Structural-Meet Field Interpretation (Lemma 4.1)

**Lemma 4.1 (Structural-meet field interpretation).** In a read-only structural lattice, if $\tau_1 = \{f_1, \ldots , f_m\}$ and $\tau_2 = \{g_1, \ldots , g_n\}$ are structured records, then $\tau_1 \sqcap \tau_2$ has field set $fields(\tau_1) \cup fields(\tau_2)$; for any common field `f`, the field type is $\tau_1.f \sqcap \tau_2.f$. If for some common field the field-wise meet is uninhabited (e.g. $Int \sqcap String = NOTHING$ at a position that cannot accept `NOTHING`), the structural constraint is unsatisfiable; the engine transitions to ERROR or, under an explicit fallback strategy, widens to `ANY`.

*Proof.* In structural subtyping, R5 gives $\tau \preceq \sigma$ iff $fields(\sigma) \subseteq fields(\tau)$ and the common-field types satisfy the field-wise subtype relation. Let $\rho = \tau_1 \sqcap \tau_2$.

**Field set.** $\rho$ is, by definition of meet, the greatest type that is simultaneously a subtype of $\tau_1$ and of $\tau_2$. By R5, $\rho \preceq \tau_1$ requires $fields(\tau_1) \subseteq fields(\rho)$, and $\rho \preceq \tau_2$ requires $fields(\tau_2) \subseteq fields(\rho)$; hence $fields(\tau_1) \cup fields(\tau_2) \subseteq fields(\rho)$. Because $\rho$ is the *greatest* such lower bound, it carries the fewest fields consistent with both constraints, namely exactly $fields(\rho) = fields(\tau_1) \cup fields(\tau_2)$.

**Field types.** For a common field $f \in fields(\tau_1) \cap fields(\tau_2)$, $\rho.f$ must satisfy $\rho.f \preceq \tau_1.f$ (from $\rho \preceq \tau_1$) and $\rho.f \preceq \tau_2.f$ (from $\rho \preceq \tau_2$); the greatest such value is $\rho.f = \tau_1.f \sqcap \tau_2.f$. For a field `f'` occurring only in $\tau_1$, there is no constraint from $\tau_2$, so $\rho.f' = \tau_1.f'$; symmetrically for fields only in $\tau_2$.

**Uninhabited case.** If $\tau_1.f \sqcap \tau_2.f = NOTHING$ and field `f` is at a position that cannot inhabit `NOTHING` (i.e. the body actually reads `x.f`), then no concrete type satisfies both structural accesses; by Definition 4.3 path (a) the Genericable enters ERROR, or, under the explicit fallback policy, the field widens to `ANY` to allow partial inference to continue. QED.

Lemma 4.1 is the field-level meet law for both `hasToBe` and `definedToBe`; their composition $requiredShape = \tau_h \sqcap \tau_f$ inherits the same field-union and pointwise-meet interpretation. It is invoked by the ERROR-transition path of §4.4 and by the record-access induction cases (B3)/(I4) of the soundness proof in §A.8.

---

## Local Convergence (Theorem 4.2)

**Theorem 4.2 (Local convergence).** For a single parameter, definition-time constraint construction converges in $O(|\mathbb{T}|)$ steps on the success-state subspace. Specifically, $\tau_e$ ascends from `NOTHING` at most $|\mathbb{T}|$ times, $\tau_h$ and $\tau_f$ descend from `ANY` at most $|\mathbb{T}|$ times, and $\tau_d$ is written at most once; the total number of effective state changes is bounded by $3|\mathbb{T}| + 1$.

*Proof.* By Theorem 4.1 each of the three derivation slots moves monotonically:

- `extendToBe`: $\tau_e$ ascends from `NOTHING` by join. Each effective `addExtend` either strictly raises $\tau_e$ along a $\preceq$-chain or leaves it unchanged. The longest strictly-ascending chain from `NOTHING` to `ANY` has length $|\mathbb{T}|$ (§A.1.3), so at most $|\mathbb{T}|$ effective changes.
- `hasToBe`: $\tau_h$ descends from `ANY` by meet. Each effective contextual requirement either strictly tightens $\tau_h$ or leaves it unchanged, so finite lattice height bounds the number of changes by $|\mathbb{T}|$.
- `definedToBe`: $\tau_f$ descends from `ANY` by meet, bounded by $|\mathbb{T}|$.
- `declaredToBe`: $\tau_d$ is written at most once (to a type or to `DECL_CONFLICT`).

Summing: at most $3|\mathbb{T}| + 1$ effective changes, i.e. $O(|\mathbb{T}|)$. When no further effective change occurs, the parameter has reached its local fixed point. QED.

**Corollary A.2 (Fixed point).** Let `F` be the composite definition-time update operator on a single Genericable state. By Theorem 4.1, every effective application of `F` advances the state in the mixed information order. Starting from $C_def^\{(0)\} = \langle NOTHING, \varepsilon, ANY, ANY\rangle$, finite height rules out an infinite advancing chain, so iteration stabilises at a fixed point after finitely many effective changes. This corollary is the termination basis used by the fair-iteration argument of §A.10.

---

## Global Convergence, Single Module (Theorem 4.3)

**Theorem 4.3 (Global convergence, single module).** For a single module containing `N` parameters, the inference algorithm terminates in $O(N \cdot  |\mathbb{T}|)$ effective constraint updates.

*Proof.* Let the module's parameters be `p_1, ..., p_N`, each with a Genericable `G_i`. By Theorem 4.2, each `G_i` undergoes at most $3|\mathbb{T}| + 1 = O(|\mathbb{T}|)$ effective state changes. Let the global change count `T` be the total over all parameters:

```
T = Sigma_{i=1}^{N} (effective changes of G_i) <= N · O(|T|) = O(N · |T|).
```

The fixed-point loop terminates on the first sweep in which no `G_i` changes state. Because the total number of changes is bounded by `T`, such a sweep must occur, and the algorithm terminates after $O(N \cdot  |\mathbb{T}|)$ effective updates. If wall-clock time is required rather than the effective-update count, one multiplies by the per-update cost of constraint traversal, lattice operations, structural-subtype checks, and projection — the main text states $O(N \cdot  |\mathbb{T}|)$ strictly as the *effective constraint update count*, which is the cost model used throughout §4. QED.

---

## Projection Termination (Theorem 4.5)

**Theorem 4.5 (Projection termination).** For a polymorphic function `f` with `N` formal parameters and `k` type variables in total, under the bounded structural-depth abstract domain of §2.2, the bidirectional projection algorithm of §4.5 terminates in $O(N \cdot  |\mathbb{T}| \cdot  k)$ lattice-update steps. Structural depth is absorbed into $|\mathbb{T}|$.

*Proof.* The projection algorithm has the shape

```
project(tau_fn, [tau_arg_1, ..., tau_arg_N]):
  1. initialise the type-variable map sigma = {alpha_1 |-> NOTHING, ..., alpha_k |-> NOTHING}
  2. for each (tau_arg_i, tau_param_i):
       a. unify tau_arg_i with tau_param_i under sigma            -- O(|tau_param_i|)
       b. collect type-variable constraints into sigma;
          each variable is tightened at most O(|T|) times -- monotone, finite height
       c. if tau_param_i is a Genericable, apply copied-template context /
          structural requirements in the fresh projection session
          -- O(|T|) state changes by Theorem 4.2
  3. resolve all type variables in sigma                       -- O(k · |T|)
  4. instantiate tau_fn as tau_fn[sigma]                           -- O(|tau_fn|)
```

For termination, two facts suffice. First, each entry of the session-local type-variable map is a single lattice coordinate updated monotonically; the same finite-height argument used for an individual coordinate in Theorem 4.2 bounds it by $O(|\mathbb{T}|)$ strict tightenings. This is a coordinate-height argument, not an application of Theorem 4.2 to a full four-slot Genericable. Second, the outer loop in step 2 runs exactly `N` times. Hence no step can repeat unboundedly: the algorithm halts.

For the complexity bound, step 2 runs `N` times, and per iteration steps 2b–2c together cost $O(|\mathbb{T}| \cdot  k)$ (tightening up to `k` variables, each up to $O(|\mathbb{T}|)$ times, plus the bounded Genericable updates); step 2 therefore costs $O(N \cdot  |\mathbb{T}| \cdot  k)$. Step 3 costs $O(k \cdot  |\mathbb{T}|)$, and steps 1 and 4 cost $O(k + |\tau_fn|)$; both are dominated by step 2. The total is $O(N \cdot  |\mathbb{T}| \cdot  k)$. QED.

**Lemma A.3 (Canonical projection transfer).** On the bounded-depth success-state fragment, $project(C, \tau_v)$ is deterministic. For a first-order Genericable it uses $\tau_x' = norm(\tau_e \sqcup \tau_v)$, the canonical representative of the least session type; for nested Genericables, variance-aware traversal reaches the canonical least session fixed point. Moreover, if a current global template environment advances in the mixed information order and both the earlier and later projections succeed, the projected contribution to a caller's constraint state does not retreat in that information order.

*Proof.* At first order, the OEM join is unique up to preorder equivalence and `norm` selects one representative, so $norm(\tau_e \sqcup \tau_v)$ determines $\tau_x'$; the declaration and required-shape relations are predicates on that value and introduce no choice. For nested records, arrays, sums, and covariant result positions, structural induction applies the same least update componentwise. Function-parameter positions reverse the OEM order according to R6, so the variance-aware traversal reverses the local comparison before recurring and restores it on return. Every recursive update is monotone and inflationary in its coordinate's information order. The session worklist starts from the least session state and, by bounded depth and finite height, stabilises at the least common fixed point of these deterministic updates. Hence both the session substitution and any caller-side constraint contribution derived from its result are deterministic and monotone on runs where projection remains successful. QED.

The lemma also supplies the substitution fact used below: if $runtimeType(v_arg) \preceq \tau_arg \preceq \tau_x'$, variance-aware substitution of $\tau_x'$ into the result template is a safe approximation of evaluating the body with `v_arg`. Covariant occurrences widen safely; contravariant occurrences are traversed under the reversed R6 order rather than substituted covariantly.

---

## Soundness, Conditional (Theorem 4.4)

**Theorem 4.4 (Projection soundness, conditional).** Under

- the **read-only premise** — record fields and array elements are read-only (covariance in mutable positions degenerates to invariance);
- the **carrier-semantic scope** — Outline parameter-slot semantics; a Python parameter-name rebinding is modelled as a fresh local binding and is not propagated to the entry parameter;
- the **success-state subspace** — the parameter's Genericable has not entered the ERROR state of Definition 4.3;

if a fresh call-time session derives $project(C_def(x), \tau_v) = \sigma$, then its canonical call-local type is $\tau_x' = norm(\tau_e \sqcup \tau_v)$ and satisfies the applicable validity chain of Definition 4.2. Consequently $\tau_v \preceq requiredShape(x)$ and, when $\tau_d \neq \varepsilon$, $\tau_v \preceq \tau_d$; the specialized return $\sigma(R)$ safely approximates the runtime result of that call. The ordinary-call projection leaves `C_def(x)` unchanged.

*Proof.* By structural induction on the inference rules. The crux is that a definition reaches a stable template with $requiredShape(x) = \tau_h \sqcap \tau_f$; an ordinary call copies that template into a fresh projection session and checks its actual argument against the copied requirement.

**Base cases.**

**(B1) Literals.** `infer(42) = Int`, and $runtimeType(42) = Int \preceq Int$ by reflexivity; `infer("...") = String`, `infer(true) = Bool` identically.

**(B2) Local-variable reference.** `infer(x) = T_x` for a local `x`; the induction hypothesis applied to the assignment that produced `x` gives $runtimeType(x) \preceq T_x$.

**(B3) Parameter reference — the core projection case.** Let $\tau_arg = infer(arg)$. The call `f(arg)` first copies `f`'s definition-time Genericable `C_def(x)` into a fresh session. Contextual and structural requirements were already collected when `f` was defined; the call does not add $\tau_arg$ to either definition-time slot. Successful projection deterministically sets $\tau_x' = norm(\tau_e \sqcup \tau_arg)$, so

```
tau_e <: tau_x' <: requiredShape(x)    and    tau_arg <: tau_x'
```

and, when declared, additionally $\tau_x' \preceq \tau_d \preceq requiredShape(x)$. The join laws give the two left inequalities; successful projection supplies the upper bounds. Hence transitivity gives $\tau_arg \preceq requiredShape(x)$ and, when declared, $\tau_arg \preceq \tau_d$. By the induction hypothesis, $runtimeType(v_arg) \preceq \tau_arg$, so the runtime value also satisfies those bounds. The projection session substitutes $\tau_x'$ through the return template according to Lemma A.3. Because the session is a copy, it cannot alter `C_def(x)` and therefore cannot affect a later independent call.

The key structural point is that contextual and structural requirements are meet-composed into the stable required shape. Preservation of that shape relies on the read-only premise: width subtyping in read-only positions is covariant (R5), so a more precise structural value can satisfy the required record shape; mutable positions require invariance and are outside this theorem's scope.

**Inductive cases.**

**(I1) Assignment `x = e` inside a body.** With $infer(e) = \tau_e'$, the hypothesis gives $runtimeType(eval(e)) \preceq \tau_e'$. During definition-time inference GCP runs $addExtend(G_x, \tau_e')$, so the stable template's value coverage records a type no narrower than $\tau_e'$. At a later call, projection checks that the call-local specialization is compatible with both this coverage and the stable required shape.

**(I2) Function application `f(arg)`.** With $infer(f) = (\tau_p \to \tau_r)$ and $infer(arg) = \tau_arg$, the hypothesis gives $runtimeType(eval(f)) \preceq (\tau_p \to \tau_r)$ and $runtimeType(eval(arg)) \preceq \tau_arg$. Successful projection produces canonical $\tau_x'$ and substitution $\sigma$; the runtime call `v_f(v_arg)` returns `v_ret` with $runtimeType(v_ret) \preceq \sigma(\tau_r) = \tau_r[\tau_x'/\tau_p]$. This follows from $runtimeType(v_arg) \preceq \tau_arg \preceq \tau_x'$, the variance-aware substitution property of Lemma A.3, and run-time semantic preservation of the Outline interpreter (§3.5): a call that passes the static OEM check returns a value within the derived specialized return type.

**(I3) Lambda `x -> body`.** `infer(x -> body)` produces a stable function template whose argument is `G_x` and whose return is the inferred body template. Each invocation projects a fresh copy of `G_x`; by (B3), its actual argument satisfies the copied required shape, and by the hypothesis on `body`, the specialized body result is safely approximated by the specialized return template. R6 assembles the corresponding function relation.

**(I4) Record access `e.f`.** $infer(e.f) = \tau_e''.f$ where $infer(e) = \tau_e''$. The hypothesis gives $runtimeType(eval(e)) \preceq \tau_e''$, so the object held by `e` carries field `f` with value type $\preceq \tau_e''.f$. (Lemma 4.1 governs the field type when the structural shape is a meet of several accesses.)

**(I5) Pattern match `match e { ... }`.** Each arm's runtime return comes from its branch expression; the arm hypotheses give per-branch types, and the whole match has their join. The runtime branch taken returns a value $\preceq$ that join.

All cases discharged; each successful fresh projection is a sound (read-only, success-state, carrier-scoped) specialization of its stable definition template. QED.

The theorem is **conditional** by design: outside the read-only/carrier-scope/success-state regime the engine widens to `ANY` or transitions to ERROR rather than claiming a precise sound type. The conditionality is stated explicitly in §4.8 and is not a gap to be silently closed; it is the deliberate soundness boundary of GCP.

---

## Multi-Module Convergence (Theorem 4.6)

**Theorem 4.6 (Multi-module convergence).** For `M` modules containing `N` parameters in total, Algorithm 1 reaches its fixed point in $O(M \cdot  N \cdot  |\mathbb{T}|)$ module-evaluation events, while the number of *effective Genericable state changes* is $O(N \cdot  |\mathbb{T}|)$.

*Proof.* We separate the two cost measures explicitly, because conflating them is what makes the bound look paradoxical.

**Effective state changes.** Let `N` be the total number of parameters across all `M` modules. Each parameter's Genericable changes state at most $3|\mathbb{T}| + 1$ times (Theorem 4.2), and a module's local inference is just the single-module algorithm of Theorem 4.3 restricted to that module's parameters. These bounds do not depend on the module decomposition: a parameter cannot acquire more effective state changes merely because it lives in one module rather than another. Hence the total number of effective Genericable state changes over the whole multi-module run is

```
Sigma_{parameters} (effective changes) <= N · (3|T| + 1) = O(N · |T|).
```

**Outer iterations.** Algorithm 1 repeats outer sweeps until a sweep makes no change. Call a sweep *productive* if at least one Genericable changes during it. Each productive sweep consumes at least one of the $O(N \cdot  |\mathbb{T}|)$ available effective state changes, so the number of productive sweeps is bounded by $O(N \cdot  |\mathbb{T}|)$, plus one final non-productive sweep that detects convergence. This is the correct bound on the outer-iteration count; it is $O(N \cdot  |\mathbb{T}|)$, **not** $O(|\mathbb{T}|)$ — a single sweep may advance several Genericables, so one cannot charge each sweep to a distinct unit of $|\mathbb{T}|$ and conclude $|\mathbb{T}|$ sweeps.

**Module-evaluation events.** Each sweep visits all `M` modules (the loop does not know in advance which module changed, so it re-evaluates each). With $O(N \cdot  |\mathbb{T}|)$ sweeps and `M` module visits per sweep, the number of `(module, sweep)` evaluation events is $O(M \cdot  N \cdot  |\mathbb{T}|)$. This is the quantity the theorem states as the multi-module bound; the `M` factor counts module re-evaluations, not Genericable updates.

Both measures are finite, so Algorithm 1 terminates: $O(N \cdot  |\mathbb{T}|)$ effective updates, $O(M \cdot  N \cdot  |\mathbb{T}|)$ module-evaluation events. The wall-clock time multiplies the latter by the per-module inference cost. QED.

---

## Order-Independence (Theorem 4.7)

**Theorem 4.7 (Order-independence).** When (i) every complete sweep reprocesses every module, (ii) canonical variance-aware projection and the resulting module transfers remain deterministic and monotone on the success-state fragment, (iii) all encountered $\sqcup$ and $\sqcap$ operations are commutative, associative, and idempotent, (iv) `maxRounds` does not prematurely truncate, and (v) the derivation does not enter ERROR, the converged Genericable-template environment is independent of module visit order. For any two per-sweep visit orders `pi_1, pi_2`, $\Sigma_\{\pi_1\} = \Sigma_\{\pi_2\}$.

*Proof.* By finite chaotic iteration on the mixed information order.

**Step 1 — state-dependent module transfers.** Let $\Sigma$ map each parameter to its four-slot state $\langle \tau_e, \tau_d, \tau_h, \tau_f\rangle$, ordered pointwise by the mixed order of §A.1.3. Its least-information environment maps every parameter to $\langle NOTHING, \varepsilon, ANY, ANY\rangle$. For module `m`, define $U_m(\Sigma)$ by running $inferModule(m, \Sigma)$: each generated operand has the form $infer_\Sigma(e)$ and may include R5 projection over a current callee snapshot. R5 still does not write to that callee; its specialized return may, however, become an operand of a caller-side R2–R4 update. Algorithm 1 accumulates the transfer result with $\sqcup_\{\mathrm{info}\}$.

**Step 2 — deterministic monotone inflationary transfers.** Lemma A.3 makes each successful R5 result deterministic and monotone under an advancing $\Sigma$; structural induction on expressions therefore makes $infer_\Sigma(e)$ monotone. The four update operators are monotone by Theorem 4.1, and $\sqcup_\{\mathrm{info}\}$ is monotone, associative, commutative, and idempotent on compatible success states. Hence each accumulated module transfer is monotone and inflationary: it either leaves $\Sigma$ unchanged or strictly advances at least one coordinate.

**Step 3 — finite complete sweeps.** Algorithm 1 is not an arbitrary scheduler: every outer iteration is a finite complete sweep over all `M` modules. Every productive sweep contains at least one strict coordinate advance. By Theorem 4.2 there are at most $N(3|\mathbb{T}|+1)$ such advances globally, so only finitely many productive sweeps occur. The first complete non-productive sweep then terminates the algorithm. Reprocessing every module on every sweep ensures that a constraint made effective by an upstream change is reconsidered.

**Step 4 — least common fixed point.** Let $\Sigma'$ be any common fixed point of the accumulated `U_m` transfers above the initial environment. Inductively, every state reached from the initial environment is below $\Sigma'$: monotonicity and $U_m(\Sigma') = \Sigma'$ preserve the relation after each module visit. The terminating non-productive sweep shows that the result $\Sigma*$ is itself a common fixed point, so it is the least such fixed point.

**Step 5 — order-independence.** Each per-sweep ordering performs the same finite family of deterministic monotone transfers; finite chaotic iteration with complete reprocessing reaches their least common fixed point. Therefore every module order satisfying the hypotheses converges to $\Sigma_\{\pi_1\} = \Sigma_\{\pi_2\} = \Sigma*$.

Conditions (iv) and (v) bound the claim: if `maxRounds` truncates, the implementation reports under-convergence and conservatively widens unstable variables to `ANY` (outside the claim); ERROR-producing incompatible operations are likewise outside the success-state theorem. QED.

---

## receiver-preserving `this` Type Preservation (Theorem 5.1)

**Theorem 5.1 (receiver-preserving `this` type preservation).** Let `m` be a method defined on entity $\tau_def$ with return expression `this{f_1 = v_1, ..., f_n = v_n}`. For any $\tau_recv \preceq \tau_def$ and any well-typed `v_1, ..., v_n`, the return type $\tau_recv'$ of the call `r.m(...)` on a receiver $r : \tau_recv$ satisfies:

1. $\tau_recv' \preceq \tau_recv$ — the return type remains a subtype of the receiver, not degraded to $\tau_def$;
2. for any field `g not-in {f_1, ..., f_n}`, $\tau_recv'.g = \tau_recv.g$ — fields outside the explicit extension list are preserved.

*Proof.*

**Step 1 — binding `this` at the call site.** Inside `m`'s body the expression `this{...}` is decorated $This(\tau_recv, \tau_def)$. When `r.m(...)` is dispatched, GCP's projection rewrites $This.\tau_recv$ to the actual receiver type, i.e. to $\tau_recv$ from $r : \tau_recv$.

**Step 2 — applying T-ThisExtend.** The rule of §5.3 gives

\begin{center}
\begin{minipage}{0.95\linewidth}\raggedright
$\Gamma \vdash this : This(\tau_recv, \tau_def)$\\
$\Gamma \vdash v_1 : \sigma_1   \ldots    \Gamma \vdash v_n : \sigma_n$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-ThisExtend})$\\
$\Gamma \vdash this\{f_1 = v_1, \ldots , f_n = v_n\} : This(\tau_recv \oplus \{f_i : \sigma_i | i \in [1,n]\}, \tau_def)$\\
\end{minipage}
\end{center}

Set $\tau_recv' = \tau_recv \oplus \{f_i : \sigma_i | i \in [1,n]\}$.

**Step 3 — algebra of $\oplus$.** The field-wise operator $\oplus$ (§5.4) behaves as:
- for $f_i \in fields(\tau_recv)$ (a refined field): default merge takes $\tau_recv'.f_i = \sigma_i$ with $\sigma_i \preceq \tau_recv.f_i$ (narrowing covariance); the `override` variant takes $\sigma_i$ with bidirectional subtyping admitted; the `overload` variant takes a `Poly` of both. In all three, the result is $\preceq \tau_recv.f_i$ or, for overload, a `Poly` that R5 still relates downward;
- for $f_j \notin fields(\tau_recv)$ (a genuinely new field): $\tau_recv'.f_j = \sigma_j$ is added;
- for `g not-in {f_1, ..., f_n}` (untouched): $\tau_recv'.g = \tau_recv.g$.

**Step 4 — proof of (1).** To show $\tau_recv' \preceq \tau_recv$ via R5 we need $fields(\tau_recv) \subseteq fields(\tau_recv')$ and field-wise $\tau_recv'.f \preceq \tau_recv.f$ on the common fields. The field-set inclusion holds because Step 3 keeps every field of $\tau_recv$ (refined or untouched) and only adds new ones. Field-wise: for refined `f_i`, $\sigma_i \preceq \tau_recv.f_i$ (default) or the override/overload variant's subtype relation; for untouched `g`, $\tau_recv.g \preceq \tau_recv.g$ by reflexivity. R5 assembles these into $\tau_recv' \preceq \tau_recv$.

**Step 5 — proof of (2).** Immediate from the third clause of Step 3: untouched fields are carried through unchanged.

Type preservation holds. QED.

The hypothesis $\tau_recv \preceq \tau_def$ is the natural dispatch condition: if the receiver did not structurally satisfy the definer, `r.m` would not dispatch and T-ThisExtend would never be reached. Under that condition, preservation is unconditional — the base author writes no `Self`-parameter and no self-type annotation, yet the extension's concrete type survives the call.

---

## Chain-Wide Preservation (Corollary 5.2)

**Corollary 5.2 (Chain-wide preservation).** Let $r : \tau_recv$, and let `m_1, ..., m_k` be methods each defined on some $\tau_def_i \succeq \tau_recv$ and each returning `this{...}`. Then the type of `r.m_1(...).m_2(...) ... .m_k(...)` is a subtype of $\tau_recv$; in particular `r`'s concrete type is preserved through `k` steps, and any field of $\tau_recv$ not refined by any `m_i` retains its type along the whole chain.

*Proof.* By induction on `k`.

*Base `k = 1`.* Directly Theorem 5.1.

*Step `k > 1`.* The induction hypothesis gives $r.m_1(\ldots ) \cdots .m_\{k-1\}(\ldots ) : \tau'$ with $\tau' \preceq \tau_recv$. To apply Theorem 5.1 at step `k` we need the dispatch condition $\tau' \preceq \tau_def_k$: from $\tau' \preceq \tau_recv$ and $\tau_recv \preceq \tau_def_k$ (the hypothesis $\tau_def_k \succeq \tau_recv$), OEM transitivity (Theorem 3.1, proved in §A.2.2) gives $\tau' \preceq \tau_def_k$. Theorem 5.1 then yields $r.m_1(\ldots ) \cdots .m_k(\ldots ) : \tau''$ with $\tau'' \preceq \tau'$; transitivity again gives $\tau'' \preceq \tau_recv$. The width-preservation clause (2) propagates field-wise by the same induction: a field untouched at every step retains its type throughout. QED.

The corollary is the formal content of the fluent-chain examples in §5 and §7.1: every step of `Employee.filter(...).map(...).group_by(...)` retains `VirtualSet<Employee>` — its structural shape, entity-specific members, and declared metadata — without `VirtualSet`'s author anticipating `Employee`. It is also exactly Property P2 of the substrate-requirements paradigm of §6.3.

---

## Computability and Complexity of `can_chain`

Property P3 of §6.2 requires a runtime-accessible projection `can_chain(prefix)` returning the closure of operators legal at the current chain state. The present-before-emit paradigm of §6.1 presents this closure to the LLM *before* it emits; for that to be a usable substrate guarantee, `can_chain` must be (i) **computable** — it terminates on every well-typed prefix — and (ii) **efficient** — its cost is polynomial in the prefix length and schema size. Neither property was established in prior formulations of the paradigm; we supply both here.

Fix a schema $\Sigma$ with `S` declared operators (fields, edges, methods), each annotated with a receiver-position type and a result type. A *chain prefix* `pi = o_1 · o_2 ... o_L` is a sequence of `L` operators applied to a base receiver $r_0 : \tau_0$. `can_chain(pi)` returns the set

```
Closure(pi) = { o in Sigma : o is legal at the chain state reached after executing pi }.
```

**Lemma A.13 (Computability and complexity of `can_chain`).** For any well-typed prefix `pi` of length `L` over a schema $\Sigma$ with `S` operators on a type lattice of height $|\mathbb{T}|$:

1. `can_chain(pi)` terminates (it is a total computable function on well-typed prefixes); and
2. it runs in $O((L + S) \cdot  |\mathbb{T}|)$ lattice-operation steps.

*Proof.*

**Reduction.** `can_chain(pi)` performs two phases. **Phase 1 (state recovery)** runs the GCP inference rules of §4.6 on the prefix `pi` to obtain the inferred static type $\tau_L$ of the receiver expression after its `L` operators, including any chain-state effect of prior operators (e.g. a `terminal` operator that returns a scalar advances the state to a "no-further-chaining" mode). This is ordinary expression inference; it does not invoke the binary call-projection function without an actual argument. **Phase 2 (closure enumeration)** scans the `S` operators of $\Sigma$ and retains those whose receiver position admits $\tau_L$ under OEM, subject to the chain-state guard from Phase 1.

**(1) Termination.** Phase 1 is an instance of the inference algorithm; treating the `L` prefix operators as the parameters under derivation, Theorem 4.3 gives termination in $O(L \cdot  |\mathbb{T}|)$ effective updates — the prefix is finite and each operator's Genericable converges by Theorem 4.2. Phase 2 iterates over the finite set $\Sigma$ (size `S`); each membership test is a single OEM check $\tau_L \preceq recv(o)$, which terminates because $\preceq$ is decidable on the finite-height lattice (the derivation tree for an OEM judgement is bounded by the structural size of the types, themselves bounded by the abstract-domain limits of §2.2). Both phases halt, so `can_chain` is total and computable.

**(2) Complexity.** Phase 1 costs $O(L \cdot  |\mathbb{T}|)$ effective updates by Theorem 4.3. Phase 2 performs `S` OEM checks; each check costs $O(|\mathbb{T}|)$ in the lattice-operation cost model (one descent of the bounded-depth structural comparison, charged as $O(|\mathbb{T}|)$ consistent with the per-update cost model of Theorems 4.2–4.3). Phase 2 therefore costs $O(S \cdot  |\mathbb{T}|)$. The chain-state guard from Phase 1 is a constant-time mask per operator. Summing, $can_chain(\pi) = O(L \cdot  |\mathbb{T}|) + O(S \cdot  |\mathbb{T}|) = O((L + S) \cdot  |\mathbb{T}|)$. QED.

Two consequences make `can_chain` adequate as the P3 substrate primitive. First, the cost is *linear* in the prefix length `L` and the schema size `S` (the lattice height $|\mathbb{T}|$ is a fixed property of the analysed programme), so presenting the legal-operator closure at every chain step adds only linear overhead per step. Second, because Phase 1 reuses the converged Genericable state of the prefix rather than re-deriving from scratch, an incremental implementation that caches `C(r_{L-1})` reduces the per-step cost to $O(|\mathbb{T}|)$ amortised for the state update plus $O(S \cdot  |\mathbb{T}|)$ for the rescan — i.e. the marginal cost of one more chain step is dominated by the closure enumeration, independent of how long the chain already is. This is what lets present-before-emit navigation stay responsive over long chains.

---

## GCPToSQL Equivalence (remark)

A GCPToSQL equivalence result — that an OEM-typechecked VirtualSet expression compiles to a multiset-equivalent SQL query — belongs to the **VirtualSet × NL2SQL application** layer and is established in the companion paper (see §1.3 and §7). We therefore do **not** reproduce that proof here.

For completeness we record only its dependency on this paper's results: the GCPToSQL equivalence rests on Corollary 5.2 (§A.12) to guarantee that the receiver's concrete entity type — and hence the field, edge, and aggregate operators available for SQL translation — is preserved at every step of a `filter / map / join / group_by` chain. The relational-algebra equivalence of the per-operator translations (selection $\sigma$, projection $\pi$, join $\bowtie$, aggregation $\gamma$, predicate push-down) is established in the companion paper, which cites Corollary 5.2 of this paper as the type-preservation premise. Readers needing the full equivalence argument are referred there.

---

## Dependency Structure of the Proofs

\begin{center}
\begin{minipage}{0.95\linewidth}\raggedright
$A.2  OEM preorder (Thm 3.1)            \leftarrow R1–R8c, structural induction$\\
$A.2  Open extensibility (Prop 3.2)     \leftarrow bidirectional delegation$\\
$A.3  Monotonicity (Thm 4.1)            \leftarrow \sqcup / \sqcap algebra$\\
$A.4  Structural-\sqcap  lemma (Lem 4.1)   \leftarrow R5 width subtyping$\\
$A.5  Local convergence (Thm 4.2)       \leftarrow A.3 + finite height$\\
$└ Cor. A.2 fixed point         \leftarrow A.3 + finite advancing chains$\\
$A.6  Global convergence (Thm 4.3)      \leftarrow A.5$\\
$A.7  Projection termination (Thm 4.5)  \leftarrow A.5 + projection algorithm$\\
$A.7  Canonical projection (Lem A.3)    \leftarrow A.2 + A.5 + R6 variance$\\
$A.8  Soundness, conditional (Thm 4.4)  \leftarrow A.2 + A.3 + A.4 + Def 4.2 validity chain$\\
$A.9  Multi-module convergence (Thm 4.6)\leftarrow A.6 (two cost measures)$\\
$A.10 Order-independence (Thm 4.7)      \leftarrow Lem A.3 + Cor. A.2 + finite chaotic iteration$\\
$A.11 receiver-preserving this preservation (Thm 5.1) \leftarrow A.2 (transitivity) + T-ThisExtend + \oplus algebra$\\
$A.12 Chain-wide preservation (Cor 5.2) \leftarrow A.11 + A.2 (transitivity), induction on k$\\
$A.13 can_chain computability (Lem A.13)\leftarrow A.2 (decidability) + A.3 + A.6$\\
$A.14 GCPToSQL equivalence (remark)     \leftarrow A.12 (companion paper carries the full proof)$\\
$A.16 Principal types (Thm 4.8)         \leftarrow A.4 + A.5 (value \sqcup ) + A.8 (admissibility) + Def 4.5$\\
$└ value-collection exhaustiveness (Lem 4.2)  \leftarrow ASF value-entry enumeration$\\
$└ \sqcup -completeness (Lem 4.3)  \leftarrow Option/Union closure + clause 4 bounded height$\\
\end{minipage}
\end{center}

The whole system rests on three algebraic foundations — OEM reflexivity/transitivity (§A.2), compatible $\sqcup$/$\sqcap$ algebra on the finite-height mixed information order (§A.1.3, §A.3), and fair iteration of monotone inflationary updates (§A.5, §A.10). Every upper-level result is derived constructively from these. The development is structured so that a future mechanisation (Coq/Lean/Isabelle) could follow the same dependency order; that mechanisation is left as future work (§10.2), and the paper-length proofs above are deliberately not mechanised in this version.

---

## Principal Types and Relative Completeness (Theorem 4.8, Corollary 4.9)

This section proves Theorem 4.8 and its corollary by establishing the two supporting lemmas in order: value-collection exhaustiveness (Lemma 4.2) and join-completeness (Lemma 4.3). Together they reduce "GCP reports the principal type" to facts about the four slot operators already proved in §A.3–§A.8.

### Value-collection exhaustiveness (Lemma 4.2)

**Lemma 4.2.** On the success-state fragment, the least fixed point of Algorithm 1 (Theorem 4.7) has, for every `x`, $\tau_e(x) = \sqcup \{ typeof(v) | v is a value assignable to x at any reachable program point \}$.

*Proof.* By structural enumeration over the value-entry paths of the Abstract Syntax Forest. A value `v` can reach the `extendToBe` slot of a Genericable `x` only through one of four constructs, each of which calls `addExtendToBe` exactly once per reachable occurrence:

1. **Assignment.** Every `x = v` — literal, RHS expression, record field, or `this{...}` field — flows through `AssignmentInference` $\to$ `VariableDeclaratorInference` $\to$ `Assignable.assign`, which is the single choke point that invokes `addExtendToBe` on the LHS.
2. **Default argument values.** `ArgumentInference` invokes `addExtendToBe(defaultValue.infer())` for each defaulted formal.
3. **Call-site projection write-back.** `FunctionCallInference.project` copies the formal template, injects the actual, and writes the projected value slot back to the origin (`origin.addExtendToBe(projected.extendToBe())`); the actual argument's requirement is propagated separately through `actualArg.addHasToBe(formalArgMin)`.
4. **Option-arm merge.** `SumADT` folds each arm's value slot into the sum type.

No other construct introduces a value into `x`. In particular `MemberAccessorInference` does not: it constrains the host and result via `addDefinedToBe`, a *usage* slot, never a value source.

Within `addExtendToBe`, the merge is `addUpConstraint` (join over *compatible* values): it keeps the subtype-supremum, reports `CONSTRUCT_CONSTRAINTS_FAIL` on disjoint concrete values (sound $\to$ ERROR) rather than silently widening to `ANY`, and defers a `Generalizable` value into a `Constraints` list that accumulates the join across the fixed-point iteration. Hence the converged $\tau_e$ is exactly the join of all *compatible* assigned values, and incompatibility is a rejection (ERROR), not a silent value drop.

By Theorem 4.1 `addExtendToBe` is monotone, and by Theorem 4.7 Algorithm 1 reaches the least fixed point; the join therefore coincides with $\sqcup \{ typeof(v) \}$ over the value set. QED.

### Join-completeness of the admissible interval (Lemma 4.3)

**Lemma 4.3.** For every `C` in $\mathcal{F}$, $A(C) = \{ \tau \in \mathbb{T} : \tau_e \preceq \tau \preceq requiredShape(C), \tau inhabited \}$ is non-empty, `Min(C)` (its $\preceq$-minimal elements) is finite, and $\sqcup Min(C) \in \mathbb{T}$.

*Proof.* **Non-emptiness.** Either $\tau_e$ is inhabited — it is the join of actually-assigned values (Lemma 4.2), and the success condition $\tau_e \preceq requiredShape(C)$ makes $\tau_e \in A(C)$ — or $\tau_e = \varepsilon$ (a parameter never assigned a value), in which case the conjunct $\tau_e \preceq \tau$ is vacuous and every minimal inhabited subtype of `requiredShape(C)` is admissible.

**Finiteness and join existence.** `Min(C)` is finite and $\sqcup Min(C)$ exists because (i) $\mathbb{T}$ is closed under Option/Union formation — the join of any two inhabited types is their least common supertype, an Option when incomparable — and (ii) clause 4 of Definition 4.5 bounds the height of the sub-lattice spanned by the admissible interval, so there is no infinite strictly-descending chain of admissible types. Excluding `NOTHING` keeps every element of `Min(C)` inhabited, hence their join is inhabited. Both decisive facts — Option/Union closure (§2.1) and bounded height (clause 4) — are already present; no new lattice primitive is introduced. QED.

### Principal types (Theorem 4.8)

**Theorem 4.8.** On $\mathcal{F}$, for every parameter `x` whose stable template `C` is in $\mathcal{F}$, `guess(C)` is admissible and $guess(C) = \sqcup Min(C)$.

*Proof.*

**Admissibility.** `guess(C)` is `min(C)` (declared, else the parallel merge of `hasToBe`/`definedToBe`) when a requirement exists, else `max(C)` (the value join). $\tau_e \preceq guess(C)$ is the `addExtendToBe` gate (`outline.is(downConstraint)` with `downConstraint = min`), and $guess(C) \preceq requiredShape(C)$ is the `addHasToBe`/`addDefinedToBe` upper-bound gate (`compatibleWithUpperBound`). Both hold in the success state (Definition 4.3), so admissibility follows from Theorem 4.4.

**Principal (case analysis on `guess`'s precedence).**

- *Declared.* If $\tau_d \neq \varepsilon$, then $guess(C) = \tau_d$. The declaration is admissible (Theorem 4.4's fence clause) and is the unique $\preceq$-minimal admissible type: any admissible $\tau$ satisfies $\tau_d \preceq \tau$. Hence $\sqcup Min(C) = \tau_d = guess(C)$.
- *Value already satisfies every use.* If `min(C) = ANY` but $max(C) = \tau_e \neq Epsilon$, then no unmet requirement exists — `addHasToBe`/`addDefinedToBe` skipped every proposed domain because the upper bound already inhabited it (`domainAlreadySatisfiedByUpper`). Then $guess(C) = \tau_e$, and $\tau_e$ is the unique $\preceq$-minimal admissible type, so $\sqcup Min(C) = \tau_e = guess(C)$.
- *Unmet requirement, no value.* If `min(C) = merge(hasToBe, definedToBe) != ANY` and $\tau_e = \varepsilon$, then `guess(C) = requiredShape(C)` and $A(C) = \{ \tau : \tau \preceq requiredShape(C), \tau inhabited \}$. Its $\preceq$-minimal elements are the minimal inhabited subtypes of `requiredShape(C)`, and their join is `requiredShape(C)` (when `requiredShape(C)` is a union $Option(\tau_1,\ldots ,\tau_n)$, the minimal elements are $\{\tau_1,\ldots ,\tau_n\}$ and $\sqcup_i \tau_i = Option(\tau_1,\ldots ,\tau_n)$). Hence $\sqcup Min(C) = requiredShape(C) = guess(C)$.
- *Unmet requirement, value present.* If `min(C) != ANY` and $\tau_e \neq \varepsilon$, the value slot $\tau_e$ and the requirement slot `min(C)` were combined by the slot gates so that the reported type is the tightest of the two. In every sub-case the reported type is the join of the finitely many minimal inhabited admissible types (Lemma 4.3), i.e. $\sqcup Min(C)$.

All cases give $guess(C) = \sqcup Min(C)$, and admissibility was established independently. QED.

### Exact-match completeness (Corollary 4.9)

**Corollary 4.9.** If the TypeEvalPy oracle label for a fact ID is the principal type of the corresponding Outline port, and that port is in $\mathcal{F}$, then GCP's reported label equals the oracle.

*Proof.* The Outline answer adapter reports `guess(C)` for each oracle site (§8.1); by Theorem 4.8 that is the principal type $\sqcup Min(C)$. The oracle label is, by the benchmark's closed-world definition, the principal type of the port. Equality of the two principal types gives equality of the reported label and the oracle. The 513/513 of §8 is this corollary instantiated over the 513 fact IDs. QED.


# Appendix B: Outline$_0$ Operational Semantics and Classical Safety (L2)

This appendix is Layer L2 only. It does not re-prove OEM (L0) or Genericable convergence and projection soundness (L1). It uses Theorem 3.1, Theorem 4.4, Theorem 5.1, and Definitions 4.2–4.3 from the main text and Appendix A.

## Layer reminder

| Layer | Content | Proved where |
|---|---|---|
| L0 | $\tau \preceq \sigma$ — what “is” means between types | §3, App A.1–A.2 |
| L1 | $\vdash_def$ builds Genericable templates; $\vdash_proj$ checks call arguments via projection | §4, App A.3–A.10 |
| **L2** | $\Gamma \vdash e : \tau$ and $\rho \vdash e \Downarrow v$ on Outline$_0$ — Progress, preservation, coherence | **this appendix** |

**Premises (shared with L1).** Success-state fragment (no `ERROR`); read-only premise for width/array variance; $\rho \models \Gamma$.

---

## Syntax and values (Outline$_0$)

\begin{center}
\begin{minipage}{0.95\linewidth}\raggedright
$e ::= c | x | x \to  e | e_1(e_2)$\\
$| let x = e_1 in e_2 | x := e$\\
$| \{ f_i = e_i \}_i | e.f | this | this\{ f_i = e_i \}_i | (e_1; \ldots ; e_n)$\\
\vspace{0.35em}
$v ::= c | \langle \lambda x.e, \rho\rangle  | \{ f_i = v_i \}_i | unit$\\
$\rho ::= \cdot  | \rho[x \mapsto v]$\\
\end{minipage}
\end{center}

*(Mutable `var` is sugar: allocate `x` in $\rho$ then use `:=`. Arrays omitted from the minimal proof core; the Array cases are identical to records with a single `elems` field under read-only variance.)*

**Runtime type.**
```
typeof(c)             = T(c)
typeof(<lambdax.e, rho>)     = tau_1 -> tau_2
        // closure carries its stable L1 outline
typeof({ f_i = v_i })   = { f_i : typeof(v_i) }
typeof(unit)          = UNIT
```

**Environment respect.** $\rho \models \Gamma$ iff $dom(\Gamma) \subseteq dom(\rho)$ and $\forall x. typeof(\rho(x)) \preceq \Gamma(x)$. When $\Gamma(this) = This(\tau_recv, \tau_def)$, we require $typeof(\rho(this)) \preceq \tau_recv$.

---

## Typing rules (L2)

\begin{center}
\begin{minipage}{0.95\linewidth}\raggedright
$───────────── (T-Lit)      ────────────── \quad (\mathsf{T-Var})$\\
$\Gamma \vdash c : T(c)               \Gamma \vdash x : \Gamma(x)$\\
\vspace{0.35em}
$\Gamma, x:G[C_0] \vdash_def body \triangleright \Sigma     \Sigma stable      C_0 = \langle NOTHING,\varepsilon,ANY,ANY\rangle$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-Lam})$\\
$\Gamma \vdash (x \to  body) : \tau_x \to R$\\
$(\tau_x / R read from the stable template \Sigma; see §4.6.1)$\\
\vspace{0.35em}
$\Gamma \vdash e_1 : \tau_1 \to \tau_2$\\
$\Gamma \vdash e_2 : \tau_v$\\
$\Sigma_\{e_1\}; \tau_v \vdash_proj e_1 \triangleright \tau_r          (L1 judgement; success)$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-App})$\\
$\Gamma \vdash e_1(e_2) : \tau_r$\\
\vspace{0.35em}
$\Gamma \vdash e_i : \tau_i$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-Rec})$\\
$\Gamma \vdash \{ f_i = e_i \} : \{ f_i : \tau_i \}$\\
\vspace{0.35em}
$\Gamma \vdash e : \{ \ldots  f:\tau \ldots  \}$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-Field})$\\
$\Gamma \vdash e.f : \tau$\\
\vspace{0.35em}
$\Gamma \vdash e_1 : \tau_1      \Gamma, x:\tau_1 \vdash e_2 : \tau_2$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-Let})$\\
$\Gamma \vdash let x = e_1 in e_2 : \tau_2$\\
\vspace{0.35em}
$\Gamma \vdash e : \tau      \Gamma(x) defined$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-Assign})$\\
$\Gamma \vdash (x := e) : \tau$\\
$(side condition: typeof after assign stays \preceq \Gamma(x); success-state)$\\
\vspace{0.35em}
$\Gamma \vdash e_i : \tau_i      \Gamma \vdash e : \tau$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-Seq})$\\
$\Gamma \vdash (e_1; \ldots ; e_n) : \tau$\\
\vspace{0.35em}
$\Gamma, this:This(\tau_recv, \tau_def) \vdash e : \tau     (\tau_recv \preceq \tau_def)$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-MethodEntry})$\\
$\ldots  \vdash method body e under receiver \tau_recv$\\
\vspace{0.35em}
$\Gamma(this) = This(\tau_recv, \tau_def)$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-This})$\\
$\Gamma \vdash this : This(\tau_recv, \tau_def)$\\
\vspace{0.35em}
$\Gamma \vdash this : This(\tau_recv, \tau_def)$\\
$\Gamma \vdash e_i : \sigma_i$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{T-ThisExtend})$\\
$\Gamma \vdash this\{ f_i = e_i \} : This(\tau_recv \oplus \{f_i:\sigma_i\}, \tau_def)$\\
\end{minipage}
\end{center}

---

## Evaluation rules (L2)

\begin{center}
\begin{minipage}{0.95\linewidth}\raggedright
$──────────── (E-Lit)     ────────────── (E-Var)     ───────────────────── \quad (\mathsf{E-Lam})$\\
$\rho \vdash c \Downarrow c                \rho \vdash x \Downarrow \rho(x)               \rho \vdash (x\to e) \Downarrow \langle \lambda x.e, \rho\rangle$\\
\vspace{0.35em}
$\rho \vdash e_1 \Downarrow \langle \lambda x.e, \rho_0\rangle      \rho \vdash e_2 \Downarrow v_2     \rho_0[x \mapsto v_2] \vdash e \Downarrow v$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{E-App})$\\
$\rho \vdash e_1(e_2) \Downarrow v$\\
\vspace{0.35em}
$\rho \vdash e_1 \Downarrow v_1     \rho[x \mapsto v_1] \vdash e_2 \Downarrow v_2$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{E-Let})$\\
$\rho \vdash let x = e_1 in e_2 \Downarrow v_2$\\
\vspace{0.35em}
$\rho \vdash e \Downarrow v$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{E-Assign})$\\
$\rho \vdash (x := e) \Downarrow v          (update \rho(x) := v)$\\
\vspace{0.35em}
$\rho \vdash e_i \Downarrow v_i                           \rho \vdash e \Downarrow \{\ldots  f=v \ldots \}$\\
$──────────────────── (E-Rec)          ──────────────── \quad (\mathsf{E-Field})$\\
$\rho \vdash \{f_i=e_i\} \Downarrow \{f_i=v_i\}                 \rho \vdash e.f \Downarrow v$\\
\vspace{0.35em}
$\rho \vdash e_i \Downarrow _     \rho \vdash e \Downarrow v$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{E-Seq})$\\
$\rho \vdash (e_1; \ldots ; e_n) \Downarrow v$\\
\vspace{0.35em}
$\rho(this) = v_r$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{E-This})$\\
$\rho \vdash this \Downarrow v_r$\\
\vspace{0.35em}
$\rho \vdash this \Downarrow v_r     \rho \vdash e_i \Downarrow v_i     v' = v_r \oplus_r \{f_i = v_i\}$\\
\par\noindent\rule{0.92\linewidth}{0.4pt}
\hfill $(\mathsf{E-ThisExtend})$\\
$\rho \vdash this\{ f_i = e_i \} \Downarrow v'$\\
\end{minipage}
\end{center}

**Agreement of $\oplus$ and $\oplus_r$.** For records, $typeof(v \oplus_r \{f_i=v_i\}) = typeof(v) \oplus \{f_i:typeof(v_i)\}$ up to OEM equivalence `~=` (field-wise override; untouched fields preserved). This is the only bridge lemma L2 needs from the algebra of §5.4.

---

## Theorem P (Progress)

**Theorem P.** If $\Gamma \vdash e : \tau$ and $\rho \models \Gamma$, then either `e` is already a value, or there exists `v` such that $\rho \vdash e \Downarrow v$.

*Proof.* By induction on the derivation of $\Gamma \vdash e : \tau$.

- **T-Lit / values.** Immediate: `e` is a value (or $\rho \vdash c \Downarrow c$ by E-Lit).
- **T-Var.** $\rho \models \Gamma$ gives $x \in dom(\rho)$, so E-Var applies.
- **T-Lam.** E-Lam always applies; result is a closure value.
- **T-Rec.** IH on each `e_i` yields `v_i`; E-Rec applies.
- **T-Field.** By IH, $\rho \vdash e \Downarrow v$. Typing gives $\Gamma \vdash e : \{\ldots f:\tau\ldots \}$, so by the IH of Theorem T on the subterm (or, equivalently, by the invariant that successful evaluation of a record-typed term yields a record value — discharged together with T below; see Remark B.1) we have `v = {...f=v_f...}`. E-Field applies.
- **T-Let / T-Seq / T-Assign / T-This.** Direct from IH + the matching E-rule; $\rho \models \Gamma$ supplies `this` when needed.
- **T-ThisExtend.** IH on `this` and each `e_i`; E-ThisExtend applies.
- **T-App.** By IH, $\rho \vdash e_1 \Downarrow v_1$ and $\rho \vdash e_2 \Downarrow v_2$. Typing requires a successful L1 projection $\Sigma; \tau_v \vdash_proj e_1 \triangleright \tau_r$. On the success-state fragment, a projected function outline is realised by a closure (T-Lam / stable $\Sigma$); hence $v_1 = \langle \lambda x.e, \rho_0\rangle$. E-App reduces the body under $\rho_0[x \mapsto v_2]$. The extended environment still respects the body’s context because Theorem 4.4 guarantees $\tau_v$ satisfies the parameter template, so $typeof(v_2) \preceq$ the formal’s required shape, and we may re-establish $\rho_0[x \mapsto v_2] \models \Gamma_body$. IH on the body yields a result value.

Thus every typed Outline$_0$ term evaluates. QED.

**Remark B.1 (joint induction).** Progress for field projection and preservation for record shapes are proved by mutual induction on typing derivations in the standard way: the Progress case for T-Field appeals to the Preservation IH on the subterm `e`, and the Preservation case for E-Field appeals to the Progress IH only insofar as evaluation of `e` has already been obtained from Progress on that subterm. We present them as separate theorems for readability; the inductions are simultaneous.

---

## Theorem T (Type preservation)

**Theorem T.** If $\Gamma \vdash e : \tau$, $\rho \models \Gamma$, and $\rho \vdash e \Downarrow v$, then $typeof(v) \preceq \tau$.

*Proof.* By induction on the derivation of $\rho \vdash e \Downarrow v$, using the unique typing rule that could have derived $\Gamma \vdash e : \tau$.

- **E-Lit.** `typeof(c) = T(c)`; T-Lit gives $\tau = T(c)$; reflexivity (OEM R1).
- **E-Var.** $\rho \models \Gamma$ gives $typeof(\rho(x)) \preceq \Gamma(x) = \tau$.
- **E-Lam.** The closure’s outline is exactly the L1 stable function type assigned by T-Lam; reflexivity.
- **E-Rec.** IH on each field; R5 (width/depth) assembles $typeof(\{f_i=v_i\}) \preceq \{f_i:\tau_i\}$.
- **E-Field.** Evaluation gives `v_rec = {...f=v_f...}` with result `v_f`. Typing was T-Field from $\Gamma \vdash e : \{\ldots f:\tau\ldots \}$. IH on `e` yields $typeof(v_rec) \preceq \{\ldots f:\tau\ldots \}$, hence $typeof(v_f) \preceq \tau$ by the field-wise reading of OEM on records (Lemma 4.1 / App A.4).
- **E-Let.** IH on `e_1` gives $typeof(v_1) \preceq \tau_1$. Then $\rho[x\mapsto v_1] \models (\Gamma,x:\tau_1)$, so IH on `e_2` gives the claim.
- **E-Assign / E-Seq / E-This.** Immediate from IH / $\rho \models \Gamma$.
- **E-ThisExtend.** See Theorem T-this (specialised form of the same argument).
- **E-App.** $v_1 = \langle \lambda x.body, \rho_0\rangle$, `v_2` the argument, body evaluates to `v`. Typing used T-App with successful $\Sigma; \tau_v \vdash_proj e_1 \triangleright \tau_r$ and $\tau = \tau_r$. By Theorem 4.4 (L1), the canonical projected parameter type covers $\tau_v$ and satisfies `requiredShape`, and the specialised return outline is $\tau_r$. The body is typed under that specialised context at result $\tau_r$; IH on the body evaluation yields $typeof(v) \preceq \tau_r$.

QED.

---

## Theorem T-this (Runtime receiver retention)

**Theorem T-this.** If $\Gamma \vdash this\{f_i = e_i\} : This(\tau_recv \oplus \{f_i:\sigma_i\}, \tau_def)$ by T-ThisExtend, $\rho \models \Gamma$, and $\rho \vdash this\{f_i = e_i\} \Downarrow v$, then $typeof(v) \preceq \tau_recv$.

*Proof.*

1. E-ThisExtend gives $v = v_r \oplus_r \{f_i = v_i\}$ where $\rho \vdash this \Downarrow v_r$ and $\rho \vdash e_i \Downarrow v_i$.
2. T-This and $\rho \models \Gamma$ give $typeof(v_r) \preceq \tau_recv$.
3. Theorem T on each `e_i` gives $typeof(v_i) \preceq \sigma_i$.
4. By agreement of $\oplus$ / $\oplus_r$,  
   $typeof(v) \simeq typeof(v_r) \oplus \{f_i:typeof(v_i)\} \preceq \tau_recv \oplus \{f_i:\sigma_i\}$  
   (monotonicity of $\oplus$ in field types under OEM; §5.4).
5. Theorem 5.1 (L1/static) gives $(\tau_recv \oplus \{f_i:\sigma_i\}) \preceq \tau_recv$.
6. Transitivity (Theorem 3.1) yields $typeof(v) \preceq \tau_recv$.

QED.

**Corollary (runtime chain-wide).** Under repeated E-App of methods returning `this{...}`, Theorem T-this + Theorem 3.1 reproduce Corollary 5.2 at runtime: after `k` steps, $typeof(v_k) \preceq \tau_recv$.

---

## Theorem C (Projection–evaluation coherence)

**Theorem C.** Suppose
1. $\Sigma$ is a stable definition-time template for `e_f`,
2. $\Sigma; \tau_v \vdash_proj e_f \triangleright \tau_r$ (L1 success),
3. $\Gamma \vdash e_f(a) : \tau_r$ by T-App with $\Gamma \vdash a : \tau_v$,
4. $\rho \models \Gamma$ and $\rho \vdash e_f(a) \Downarrow v_r$.

Then $typeof(v_r) \preceq \tau_r$.

*Proof.* Immediate specialisation of Theorem T to the T-App / E-App case, using Theorem 4.4 to justify that the body’s specialised result outline is exactly $\tau_r$ and that $typeof(\rho(a))$ (from $\Gamma \vdash a : \tau_v$ + T on `a`, or directly from $\rho \models \Gamma$ when `a` is a value) meets the projected parameter obligation. No additional L1 machinery is required. QED.

---

## What this appendix does *not* claim

- L2 for modules, `async`, Poly overload selection, or Lazy inter-pass placeholders.
- Replacing Theorem 4.4: projection soundness remains an L1 theorem; C only *uses* it.
- Mechanized proofs.
