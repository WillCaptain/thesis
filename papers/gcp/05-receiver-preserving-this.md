# 5. receiver-preserving `this`: GCP's Fluent-Chain Projection Extension

This section presents **receiver-preserving `this`**, GCP's flow-preserving projection extension for method chains in the presence of subtype extension. When a base class declares a method that returns "itself", existing solutions — F-bounded polymorphism, Scala self-types, TypeScript `this` types, Rust `Self`, and Swift `Self` — require the base class to *anticipate* extensions through a self-referential type parameter or annotation. receiver-preserving `this` removes that requirement: the base is authored without knowledge of a future extension, yet GCP retains the extension's concrete receiver type across the chain. We prove pointwise type preservation (Theorem 5.1) and its chain-wide lift (Corollary 5.2).

OEM is GCP's algebra of types — a relation on 𝕋 — while the four-dimensional model of §4 is its inference core. receiver-preserving `this` is neither a separate framework nor a peer algorithm: it is a typing rule whose conclusion GCP projection (§4.4) produces when a fluent chain requires receiver preservation.

## 5.1 Motivation: Type Degradation in Fluent Chains over Extended Types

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

All five share a deeper limitation: the base class must *anticipate* that extensions might exist. The base must carry a `Self`-like parameter or self-type annotation in its declaration. In a setting where the base is authored before any extension is known — for instance, an ontology platform's `VirtualSet` abstraction authored years before the ontology of `Employee`, `Department`, `Project`, … extensions is even drafted, or, more pressingly, a stream library used by LLM-generated extensions the base author never imagined — this anticipation is structurally impossible. receiver-preserving `this` removes that requirement. The Outline regression suite includes the corresponding chain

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

## 5.2 `this` Is the Receiver, Not the Definer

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

Two implementation details support this semantics in GCP. First, the `this` expression in a method body has type `This(τ_recv, τ_def)`, a type-system decorator that records both the receiver and the definer; at projection time, GCP rewrites `τ_recv` to the actual receiver's type at the call site. Second, inside a method body the `definedToBe` dimension on `this` is constrained by `τ_def`'s declared members only — the body cannot reach for extensions that exist on the receiver but not on the definer, preserving information hiding.

## 5.3 The T-ThisExtend Typing Rule

The full algebraic content of receiver-preserving `this` lives in the `this{f₁ = v₁, …, fₙ = vₙ}` construction — a "copy with extension" expression that produces a new value carrying the receiver's type with selected fields replaced.

```outline
outline Stream = <a> {
    data:   [a],
    filter: (p: a -> Bool) -> this{ data = data.filter(p) },
    map:    <b> (f: a -> b) -> this{ data = data.map(f) }
};
```

The return type of `filter` is `this{data = data.filter(p)}` — read as "the receiver's type, with `data` replaced by the filtered sub-array." When `filter` is invoked on an `AiFlow<String>` receiver, the result is `AiFlow<String>` with refined `data`; when invoked on a `JudgeFlow<String>` receiver, the result is `JudgeFlow<String>` with refined `data`. The base `Stream` author never anticipated either extension; both receive the preservation property as a consequence of the rule's structure.

The typing rule is given as a derivation step:

```
Γ ⊢ this : This(τ_recv, τ_def)
Γ ⊢ v_1 : σ_1    ⋯    Γ ⊢ v_n : σ_n
──────────────────────────────────────────────────────────────────  (T-ThisExtend)
Γ ⊢ this{f_1 = v_1, …, f_n = v_n} : This(τ_recv ⊕ {f_i : σ_i | i ∈ [1, n]}, τ_def)
```

The operator `⊕` is the field-wise extension operator. Its behaviour follows the OEM rules of §3.2 applied field-by-field:

- For `f_i ∈ fields(τ_recv)` — the field is being refined — `⊕` requires `σ_i ≼ τ_recv.f_i` (narrowing covariance) and takes `τ_recv.f_i ⊕ … = σ_i` as the result. Under `override`, `⊕` admits either-direction subtyping and takes `σ_i`; under `overload`, `⊕` widens to a `Poly` of both. The detailed merge rules are inherited from §3.2 and treated formally in Appendix A.11.
- For `f_j ∉ fields(τ_recv)` — the field is new — `⊕` simply adds the field with type `σ_j`.
- For any field `g` not mentioned in the `this{...}` extension — `g` ∉ `{f_1, …, f_n}` — `⊕` leaves `g` untouched: `(τ_recv ⊕ …).g = τ_recv.g`.

The third case is the structural heart of the preservation property: extensions that are not mentioned in the `this{...}` body are carried through unchanged. The base method body does not enumerate them; it cannot — they may not have existed when the base was written. They survive because `⊕` is a pointwise operator that touches only the fields explicitly named.

## 5.4 Algebraic Properties of `⊕`

The `⊕` operator inherits its algebraic structure from the OEM lattice of §3 and the merge rules of §3.2. Two properties matter for what follows.

**Width preservation.** If `f` ∈ `fields(τ_recv)` and `f` ∉ `{f_1, …, f_n}`, then `(τ_recv ⊕ {f_i : σ_i})`.f = `τ_recv.f`. This is the structural commitment that fields outside the extension list are untouched.

**Narrowing covariance.** For any `f_i ∈ fields(τ_recv)` that is replaced (under the default merge rule), `(τ_recv ⊕ {f_i : σ_i}).f_i ≼ τ_recv.f_i`. The operator narrows but does not widen along the existing field. Combined with width preservation, this yields the subtype relation `(τ_recv ⊕ …) ≼ τ_recv` for the default case.

The two properties together formalise the intuition that "extending the receiver by refining named fields produces a subtype of the receiver." Override and overload variants relax narrowing covariance to the bidirectional and Poly cases respectively; both still preserve the field-set width.

## 5.5 Theorem 5.1: receiver-preserving `this` Type Preservation

The algebraic properties of `⊕` lift to the central theorem of this section.

**Theorem 5.1 (receiver-preserving `this` type preservation).** Let `m` be a method defined on entity `τ_def` with return expression of the form `this{f_1 = v_1, …, f_n = v_n}`. For any `τ_recv ≼ τ_def` and any well-typed `v_1, …, v_n`, the return type `τ_recv'` of the call `r.m(…)` on a receiver `r : τ_recv` satisfies:

1. `τ_recv' ≼ τ_recv` — the return type is still a subtype of the receiver, not degraded to `τ_def`;

2. For any field `g` ∉ `{f_1, …, f_n}`, `τ_recv'.g = τ_recv.g` — fields outside the explicit extension list are preserved.

**Proof sketch.** The dispatch of `r.m(…)` binds `this` to `τ_recv` at the call site (GCP's `This(τ_recv, τ_def)` decorator records this binding). The T-ThisExtend rule then produces

```
τ_recv' = τ_recv ⊕ {f_i : σ_i | i ∈ [1, n]}
```

For (1): the algebraic properties of `⊕` give `(τ_recv ⊕ …) ≼ τ_recv` field-wise — refined fields satisfy `σ_i ≼ τ_recv.f_i` (or the override/overload variants which still produce subtype relations), and unmentioned fields are reflexive. OEM Rule R5 (width subtyping) then assembles the field-wise relations into the type-level relation `τ_recv' ≼ τ_recv`. For (2): immediate by the width-preservation property of `⊕`. The full proof is in Appendix A.11. QED.

The theorem's content is that the dispatch reads `this` as the receiver and the merge operator `⊕` is structurally non-degrading. The two together guarantee that an `AiFlow<String>` receiver of `Stream.filter` returns `AiFlow<String>`, never `Stream<String>`; an extension chain that the base never knew about is preserved by the rule.

The conditional aspect of the theorem deserves note. The hypothesis `τ_recv ≼ τ_def` requires that the receiver be a subtype of the definer in the OEM sense (§3) — i.e., the receiver structurally satisfies the definer's interface. This is the natural correctness condition for `r.m` to be dispatched at all: if the receiver does not satisfy the definer, method dispatch fails before `T-ThisExtend` is reached. Under that condition, preservation is unconditional.

**Theorem T-this (Runtime receiver retention).** Under the Outline₀ evaluation of Appendix B, if `Γ ⊢ this{fᵢ = eᵢ} : This(τ_recv ⊕ {fᵢ:σᵢ}, τ_def)` by T-ThisExtend, `ρ ⊨ Γ`, and `ρ ⊢ this{fᵢ = eᵢ} ⇓ v`, then `typeof(v) ≼ τ_recv`. This is the runtime counterpart of clause (1) above; the proof (Appendix B) pairs Theorem T with agreement between type-level `⊕` and runtime field override `⊕ᵣ`.

T-MethodEntry (Appendix B) is the missing premise former for T-ThisExtend: it introduces `this : This(τ_recv, τ_def)` when checking a method body defined on `τ_def` and invoked at receiver type `τ_recv`.

## 5.6 Corollary 5.2: Chain-Wide Preservation

Theorem 5.1 is a pointwise statement: it preserves the type through one method call. The result of repeated application is the corollary that justifies fluent-chain programming over extended types.

**Corollary 5.2 (chain-wide preservation).** Let `r : τ_recv` be a receiver and let `m_1, …, m_k` be methods, each defined on some `τ_def_i ⊒ τ_recv` and each returning `this{…}` in its body. Then the type of the chained call

```
r.m_1(…).m_2(…) ⋯ .m_k(…)
```

is a subtype of `τ_recv`. In particular, `r`'s concrete type is preserved through `k` steps; any field of `τ_recv` that is not refined by any of the `m_i` retains its original type along the chain.

**Proof.** By induction on `k`. The base case `k = 1` is Theorem 5.1 applied directly. For `k > 1`, the inductive hypothesis gives that `r.m_1(…).m_2(…) ⋯ .m_{k-1}(…) : τ'` with `τ' ≼ τ_recv`. OEM transitivity (Theorem 3.1) gives `τ' ≼ τ_def_k` because `τ' ≼ τ_recv ≼ τ_def_k`; the hypothesis for Theorem 5.1 is satisfied at step `k`. Apply Theorem 5.1 to get `(r.m_1(…) ⋯ .m_k(…)) : τ''` with `τ'' ≼ τ'`; transitivity again gives `τ'' ≼ τ_recv`. The width-preservation clause of (2) carries through the chain by the same inductive argument. The full proof is in Appendix A.12. QED.

The corollary is the formal statement of what `Employee.filter(…).map(…).group_by(…)` accomplishes in the VirtualSet ontology-world application [@virtualset-companion]: at every step of the chain, the type system retains `VirtualSet<Employee>` — its structural shape, its entity-specific members, its declared metadata — without `VirtualSet`'s author ever needing to anticipate `Employee` or any other entity.

## 5.7 Why receiver-preserving `this` Is Structurally Required for LLM x Ontology Navigation

The pointwise and chain-wide preservation results of this section have a direct consequence for the substrate-requirements paradigm developed in §6. Property P2 of that paradigm — *entity-dimension retention through chains* — states that a chain of operators must preserve the concrete entity type at every step, so that the GCP closure projection at the next step can include entity-specific members. Without that retention, the closure at step `i+1` would contain only the base-type members; entity-specific operators would be absent, and the LLM would fabricate them. P2 is exactly the chain-wide preservation of Corollary 5.2 on the Outline instantiation of GCP, and receiver-preserving `this` is the GCP extension that delivers it.

The connection runs from mechanism to application. The receiver-preserving `this` extension provides P2 as a typing-rule consequence; §6 then shows how the Outline instantiation combines that extension with OEM and runtime projection to support present-before-emit navigation. The other two correspondences are P1 from OEM plus Outline declarations, and P3 from GCP's `can_chain` runtime projection. The VirtualSet companion paper [@virtualset-companion] is the systems realisation that uses this retention for LLM-emitted ontology fluent chains; its architecture and evaluation are out of scope here.

The GCP mechanisms are now in place. §6 turns to the substrate-requirements paradigm satisfied by their Outline instantiation.
