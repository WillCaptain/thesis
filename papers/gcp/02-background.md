# 2. Background: The Outline Carrier Language and Its Type Space

GCP is an inference framework: an implementation accepts a programme in an Abstract Syntax Forest (ASF) and produces type information for downstream consumers. To formalise GCP, we fix a carrier language — a concrete dynamic language whose programmes the ASF represents and whose type space GCP infers over. We use **Outline** as the primary carrier and develop the formalisation against its type space. §7.2 sketches a second carrier, Python, exercised through a `py2asf` translator; its instantiation uses GCP's core and OEM but not the receiver-preserving `this` extension, because Python has no `this{...}` construction.

This section introduces what GCP needs from Outline — a type syntax (§2.1), a type lattice (§2.2), and the carrier–framework boundary (§2.3).

## 2.1 The Outline Language and the Carrier–Inferencer Boundary

Outline is an expression-oriented dynamic language with first-class functions, algebraic data types, pattern matching, and a module system. Syntactically it resembles a stripped-down TypeScript with lambda-first notation. Two design choices distinguish it from a typical dynamic language and motivate why we use it as the formalisation carrier.

**Choice 1: types are called *outlines*, and the language is intrinsically structural.** Whether one outline is a subtype of another depends only on the shape of its members, not on any declared inheritance relationship. This commits the language to duck typing at the language-design layer and provides the structural setting in which GCP's OEM mechanism (§3) operates.

**Choice 2: ontology declarations are programme text in the same language.** An ontology — entities, relations, fields, action signatures, effects, events, reconciliation handlers — is written in Outline; a query against that ontology is written in Outline; an analyst's interactive command is written in Outline. There is no separate schema-description format and no separate query language. A live ontology is therefore a *fragment of an Outline programme* against the same type lattice. This is what makes the carrier appropriate for the LLM × ontology navigation paradigm of §6: when the LLM stands at a particular member-access step, the engine consults the same declarations the ontology platform consulted at load time, and exposes the legal next-member closure on the receiver. Detailed motivation for the ontology-platform position is given in a companion Outline language reference [@outlinerepo]; we treat the language as a stable carrier and concentrate this paper on the inference engine.

The boundary between carrier and framework shapes this paper's claim. Outline is the primary carrier; Python (§7.2) is another. The formalisation is written *over Outline's type space* — its type syntax (§2.2) and lattice (§2.3) — while GCP's core is not specific to Outline. A different carrier with comparable structural information can host the core framework; a carrier lacking `this{...}` (Python) uses GCP without its fluent-chain extension.

## 2.2 Type Syntax

Following [@outline-gcp-jos] §3.4, the set 𝕋 of Outline types is defined inductively:

```
τ ::=
    ANY                                  -- ⊤: greatest element
  | NOTHING                              -- ⊥: least element
  | prim                                 -- primitive types
  | Entity(n, [m_i : τ_i])              -- named entity with members
  | Tuple([f_i : τ_i])                  -- anonymous structural record
  | Array(τ)                            -- homogeneous ordered collection
  | Dict(τ_k, τ_v)                      -- key-value dictionary
  | Option(τ_1, …, τ_n)                 -- sum type (tagged union)
  | τ_1 → τ_2                           -- first-order function
  | G[C]                                 -- Genericable: a type variable carrying a four-dimensional constraint tuple C
```

where `prim ∈ {String, Int, Long, Float, Double, Number, Bool, Symbol}` and `Number` is the declared supertype of `Int | Long | Float | Double`.

Two clauses deserve note. The `Entity(n, [m_i : τ_i])` clause carries both a name `n` and a member map, but only the member map participates in subtyping — the name is metadata for IDE navigation and ontology introspection, never consulted by the OEM relation of §3. The `G[C]` clause is the unresolved-variable form: every function parameter and every unannotated local enters inference as a Genericable carrying the four-dimensional constraint tuple developed in §4. When a call-time projection succeeds, the copied Genericable in that fresh session is specialised to a concrete `τ ∈ 𝕋` for the call-local result; the stable definition-time `G[C]` template remains reusable and is not rewritten by an ordinary call.

To keep 𝕋 of bounded height — a precondition for the convergence proofs of §4 — the implementation imposes finite upper bounds on structural path depth, Option/Union width, generic-instantiation depth, and the number of monomorphic specialisations of a single generic. Programmes that exceed any bound are widened to a common supertype, to `ANY`, or to a recursive-summary form. Each bound is a tunable parameter of the engine; the lattice height `|𝕋|` referenced in the convergence theorems of §4 is determined per programme by the maximum lattice rank reached after these bounds are applied.

## 2.3 The Type Lattice

The pair (𝕋, ≼) — the type set together with the structural subtyping relation `≼` — is the lattice over which the four-dimensional constraints of §4 propagate. The relation itself is given by the eight-rule OEM derivation system of §3; here we list the key boundary clauses that the rest of §3–§5 will assume:

- **Top and bottom.** `ANY` is the greatest element: `∀τ. τ ≼ ANY`. `NOTHING` is the least: `∀τ. NOTHING ≼ τ`. The fact that `NOTHING` is uninhabited at runtime is what gives the bottom clause its inference-time use: it is the safe initial lower bound (§4) before any value has flowed into a Genericable.
- **Numeric promotion.** `Int ≼ Number`, `Long ≼ Number`, `Float ≼ Number`, `Double ≼ Number`. The promotion lattice forms a depth-2 chain rooted at `Number`; a literal `42` carries type `Int` and propagates to a `Number`-annotated context without explicit coercion.
- **Entity inheritance.** When `Entity(B, …)` declares `B` to extend `A`, `Entity(B, …) ≼ Entity(A, …)`. Entity inheritance carries through the member map: an inherited member retains its declared type, and any member overridden in `B` must satisfy the inheritance constraint on its own type.
- **Function contravariance / covariance.** `(σ_1 → σ_2) ≼ (τ_1 → τ_2)` when `τ_1 ≼ σ_1` (parameter is contravariant) and `σ_2 ≼ τ_2` (return type is covariant). Higher-order generic instantiation under this rule is the central case the projection mechanism of §4.4 handles.
- **Array covariance.** `Array(τ) ≼ Array(σ)` when `τ ≼ σ`. Outline arrays are read-only for the purposes of static inference; the engineering implementation supports `Array.append` through a separate buffered protocol that does not participate in the subtyping lattice. (Mutable arrays would force invariance under the standard reasoning [@pierce-records]; we sidestep the issue at the language layer.)

The width subtyping rule for records and the open-extensibility property — both crucial for GCP's OEM mechanism and treated formally in §3 — are deliberately deferred.

## 2.4 Out of Scope

Three topics that are *not* part of this paper deserve explicit mention to fix the reader's mental model:

**Outline syntax and surface semantics in full** are deferred to the Outline language reference [@outlinerepo]. This paper assumes only the type-level interface above. Programmes are taken to be already parsed into ASF; we do not give parser rules or evaluation semantics for expressions that are not directly relevant to a typing rule.

**Operational semantics of Outline₀** is given in Appendix B (big-step `ρ ⊢ e ⇓ v`), extracted from the Outline interpreter. The body of the paper centres on inference; Appendix B supplies Progress and subject-reduction lemmas that link the typing rules of §4.6 to runtime values. The full Outline surface (modules, async, Poly dispatch) is larger than Outline₀ and remains outside those lemmas.

**Multi-carrier translation (Python via `py2asf`, possible future carriers)** is sketched in §7.2. Detailed translator design and per-carrier monomorphisation strategies — including the Python `FunctionSpecializer` machinery that consumes GCP output and produces mypyc-compilable annotated source — are treated in the Python companion paper [@gcp-python-cgo].

With the carrier fixed and the type space defined, §3 turns to OEM, the structural compatibility relation that gives GCP's lattice its order.
