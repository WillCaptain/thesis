# 6. The Substrate-Requirements Paradigm (P1/P2/P3)

The GCP mechanisms of §3–§5 are formal results about inference; they do not themselves establish what kind of LLM × ontology system an implementation can support. This section closes that gap. We formulate *present-before-emit ontology navigation*, identify three substrate properties P1, P2, P3 sufficient to deliver it, and show that the Outline instantiation of GCP provides them as zero-boilerplate intrinsics. Mainstream typed languages provide comparable mechanisms only with boilerplate that an LLM cannot reliably emit.

We adopt a *sufficiency* posture deliberately. The earlier exposition of the paradigm (preserved in the legacy VirtualSet draft) argued necessity in addition to sufficiency, but the necessity argument was structurally circular: the paradigm's definition presupposed properties whose necessity the argument then tried to prove. We do not repeat that argument here; instead, we state the paradigm precisely, formulate the three properties as sufficient conditions, and demonstrate that the Outline instantiation of GCP realises them. Whether weaker substrate properties might suffice for a *different* navigation paradigm is left open.

## 6.1 The Present-Before-Emit Paradigm

The dominant pattern in type-guarded LLM code generation is *validate-after-emit*: the LLM emits a candidate, a checker validates it post hoc, an error returns, the LLM retries. TypeChat [@microsoft-typechat], DIN-SQL [@pourreza-2023-dinsql], MAC-SQL [@wang-mac-sql], ChatKBQA [@luo-chatkbqa], and the self-correction loops of Self-Refine and Reflexion all operate at this layer. The pattern is reactive: hallucinations occur, are detected, and are repaired.

We name a structurally distinct alternative: **present-before-emit ontology navigation**. Under this paradigm, at every chain step over an ontology, the substrate computes the *closure of legal next operators* on the current receiver — every field, edge, and method that the type system permits — and presents this closure to the LLM *before* the LLM emits. The LLM picks from inside the presented closure rather than emitting free-form and hoping the result validates. Hallucinated operators never appear in the LLM's input prompt, so they have no surface area through which to enter the chain. The reactive cycle of detect-and-repair is replaced by a proactive cycle of compute-and-present.

The paradigm is a procedural specification, not a type-system property. Its substrate requirements are what makes the procedural specification implementable.

## 6.2 Three Substrate Properties

We formulate three substrate properties as *sufficient conditions* for the present-before-emit paradigm. The formulation is stated in a positive theorem-style — each property says what a substrate provides, not what would be needed to "avoid collapse" into another paradigm.

**Property P1 (Schema-Bounded Operator Naming).** Every operator legal at any chain step is explicitly named in the substrate's schema. The schema enumerates the finite set of operators reachable from any type and provides type-level access to that set without runtime reflection. *Consequence*: the closure of operators at any chain step is finite and statically enumerable; the navigator can present it directly to the LLM.

**Property P2 (Entity-Dimension Retention Through Chains).** When a chain operator is applied to a receiver of an extended type, the type system retains the concrete extended type at the result, not the base type at which the operator was declared. *Consequence*: the closure at chain step `i+1` includes entity-specific members of the receiver at step `i`, not merely the base-type members.

**Property P3 (Runtime Candidate-Closure Projection).** Given a receiver type at a chain step, the substrate provides a runtime-accessible projection function `can_chain(prefix)` that returns the closure of operators legal *at that chain state* — including operators whose legality depends on prior chain operators that have already executed (e.g., a `terminal` operator that disallows further chaining). *Consequence*: the closure presented to the LLM reflects not only static type structure but also chain-state evolution.

These three properties are jointly sufficient for present-before-emit: P1 makes the closure finite; P2 keeps it informative through extension chains; P3 keeps it accurate through chain-state evolution. Any substrate providing all three can host the paradigm. We do not claim they are *jointly necessary* — alternative navigation paradigms (generate-then-bind, schema-injection-in-prompt, token-level constrained decoding) may have different sufficiency profiles. The substrate-requirements analysis is bounded to present-before-emit.

## 6.3 The Outline Instantiation of GCP Satisfies the Three Properties

GCP's OEM mechanism, receiver-preserving `this` projection extension, and runtime projection API realise P1, P2, P3 as zero-boilerplate intrinsics on the Outline carrier. We give the realisation constructively.

**P1 — Schema-Bounded Operator Naming via OEM + Outline's declaration calculus.** The Outline language declares entities, fields, methods, and relations as program text in the same syntax as the rest of the language (§2.1). GCP's OEM relation (§3) operates over `𝕋`, which is bounded in height per programme (§2.2). Together they entail that for any type `τ ∈ 𝕋`, the set of operators reachable from `τ` — every field, edge, method that OEM would admit — is finite and statically enumerable. The Outline runtime exposes this set as a type-level reflection API; the LLM-facing navigator queries it without any user-supplied annotation. P1 is delivered.

**P2 — Entity-Dimension Retention via receiver-preserving `this`.** Corollary 5.2 (chain-wide preservation) states exactly P2: when a chain of operators is applied to a receiver of type `τ_recv`, every step preserves `τ_recv` as the result type. The closure at step `i+1` is computed against `τ_recv`'s type, not the base type at which the operator was declared. Critically, the receiver does not need to declare itself "extension-aware"; the base classes (`VirtualSet`, `Stream`, etc.) carry the preservation via their `this{…}`-returning method signatures without anticipating any extension. P2 is delivered, and the implementation cost on the schema author is zero — exactly what an LLM-generated extension requires.

**P3 — Runtime Candidate-Closure Projection via GCP's `can_chain`.** The GCP inference engine of §4, when applied at LLM-navigation time, exposes a function `can_chain(prefix)` that takes the chain prefix as a typed term, runs the inference rules of §4.6 to recover the receiver expression's current inferred type `τ_L`, and enumerates the schema operators whose receiver positions admit `τ_L` under OEM. The stable template's contextual and structural requirements remain meet-composed as `requiredShape = τ_h ⊓ τ_f`; ordinary calls inspect copied templates in fresh sessions rather than rewriting them. Candidate closure is sensitive to chain-state evolution because each prefix step yields a projected receiver type: a `terminal` operator that returns a scalar advances the chain into a "no-more-operators" mode that `can_chain` reflects. P3 is delivered.

The constructive realisation of P1/P2/P3 by the Outline instantiation of GCP is the structural content of Contribution C4. The realisation is zero-boilerplate: a schema author writes Outline declarations; a chain author (the LLM, or a human) writes operator chains; the LLM-facing navigator queries `can_chain` at every step. No `<Self extends Stream<Self>>` parameter appears anywhere. No `this: T =>` annotation. No `Self` trait bound.

## 6.4 Comparison with Mainstream Typed Languages

We close by positioning the Outline instantiation of GCP against comparable mechanisms in mainstream typed languages. The comparison is over architecture-agnostic acceptance criteria: each substrate is asked whether it can deliver each of P1, P2, P3 without requiring boilerplate the LLM is not expected to spell.

| Substrate | P1 schema-bounded | P2 entity-dim retention | P3 runtime closure projection | Cost to LLM | Interpreter-native |
|---|---|---|---|---|---|
| **GCP on Outline (this paper)** | ✓ intrinsic via OEM + declarations | ✓ intrinsic via receiver-preserving `this` | ✓ intrinsic via GCP `can_chain` | none | ✓ |
| TypeScript | △ via reflective `tsc` API | △ via F-bounded `<T extends Self<T>>` | ✗ no runtime projection (`tsc` is offline) | high: `class C extends Stream<T, C>` per entity | ✗ (needs ts-morph adapter) |
| Kotlin | △ via annotation processing | △ via F-bounded `<T : Foo<T>>` | ✗ no runtime projection | high: same shape as TypeScript | ✗ (needs kotlinc-script driver) |
| Scala | △ via reflection or shapeless | △ via self-type `self: T =>` | ✗ no runtime projection | medium: self-types brittle in deep chains | partial (Ammonite REPL) |
| Haskell | △ via `Data.Reflection` | △ via singletons / `DataKinds` | ✗ no runtime projection | very high: expert-only | ✗ |
| Java | △ via reflection | △ via F-bounded | ✗ no runtime projection | high | ✗ |

The pattern is consistent across the five mainstream substrates. Each can simulate one or two of P1/P2/P3 with sufficient programmer effort, but none provides all three as zero-boilerplate intrinsics. The simulation cost is paid by the chain author — for LLM-generation use, that author is the LLM itself — and an LLM that has to spell F-bound parameters or self-type annotations will misspell them, regenerating the original hallucination class the paradigm was meant to prevent.

We deliberately do not include a column for "latency budget" in this matrix. An earlier draft included latency thresholds — for instance, "P3 must compute in < 100 ms per call" — that, on reflection, were derived from the reference GCP-on-Outline implementation's measured `can_chain` latency. Such thresholds are self-serving acceptance criteria and would make the matrix a tautology. The matrix above is restricted to architecture-agnostic capability claims: whether each substrate can deliver each property intrinsically, regardless of speed.

## 6.5 The Boundary of This Claim

We close with two clarifications.

**The paradigm is one paradigm among several.** The substrate requirements analysed here are sufficient for present-before-emit. Other architectures — generate-then-bind with grammar-level constrained decoding (LMQL, Outlines), retrieval-augmented schema injection (RAG-template approaches), self-correction loops (Reflexion, Self-Refine) — operate under different paradigms with different sufficiency profiles. We do not claim P1, P2, P3 are necessary for those paradigms.

**The realisation depends on the carrier.** P1, P2, P3 are delivered as intrinsics on the Outline carrier. The Python carrier (§7.2) uses OEM and GCP's four-dimensional inference but not the receiver-preserving `this` extension; Python has no `this{…}` construct, so P2 — chain-wide entity-dimension retention — is structurally inapplicable to its standard APIs. A Python-based realisation of this paradigm would require either a `this{…}` equivalent in its type-hint vocabulary or a reformulation that does not depend on P2.

The next section sketches two GCP realizations in their respective carriers.
