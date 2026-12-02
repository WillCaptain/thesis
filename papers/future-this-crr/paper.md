# Future-This: Constructing Concrete Stream Families for Extensible Reactive Programming

**Working title** · **LaTeX is SSOT:** [`latex/main.tex`](latex/main.tex) · This file is scratch only.  
**Target: SCI / EI practice · COLA-class**  
**Keywords:** stream extensibility; Reactive Streams; fluent APIs; self types; Concrete Receiver Retention; Outline; future-this

> **Implementation SSOT (Outline repo — do not fork facts):**  
> `outline/docs/future-this.md` · `outline/docs/future-this-comparison.md` · `outline/docs/flowable.md` §2.1 · §4.1 ·  
> `outline/examples/future-this-compare/` · `FlowableExtendTest` · `AiFlowExtendTest`  
> Companion theory (cite, do not re-prove): GCP [arXiv:2607.19693](https://arxiv.org/abs/2607.19693) · VirtualSet [arXiv:2607.18821](https://arxiv.org/abs/2607.18821)  
> **This paper lives at:** `thesis/papers/future-this-crr/` (LaTeX SSOT: `latex/main.tex`)

---

## 0. Venue fit & writing posture (internal — trim for submission)

### 0.1 Aim

| Aim | Not aim |
|-----|---------|
| **SCI / EI practice journals**; English **Journal of Computer Languages (COLA)**-class | CCF-A / POPL / PLDI (those belong to the **GCP** paper) |
| *Software: Practice and Experience*-style case + mechanism | Pure type-theory novelty of “polymorphic this” |
| Clear industrial problem + runnable artifact + ceremony comparison | Claiming extension is impossible |

### 0.2 What reviewers in this class want

1. **Recognizable pain** — Stream / Reactor / LINQ developers already feel Path A vs Path B.  
2. **Honest related work** — quote `compose`, Gatherers, Karnok, extension methods.  
3. **Simple mechanism** — `this{…}` + CRR; light formalization OK.  
4. **Evidence** — side-by-side code, tests, LOC/ceremony table; optional small case (AiFlow).  
5. **Usability / language engineering angle** — neat grammar is a feature, not a vanity claim.

### 0.3 Cover-letter pitch (≈90 words)

> Extending stream and Reactive Streams libraries forces a compose-versus-rewrite tradeoff: Path A adds stages on a base type; Path B keeps a concrete family only by re-wrapping operators; dynamic fluency drops chain checking. Outline’s future-this constructs receiver-typed stream values (CRR) so applications grow operators without that rewrite—under typed chains and a JS-like surface. Flowable and AiFlow demonstrate the approach with a ceremony comparison.

### 0.4 Suggested length

| Section | Approx. words (English journal) |
|---------|----------------------------------|
| Abstract | 150–200 |
| §1 Intro | 900–1200 |
| §2 Related | 1000–1400 |
| §3 Background | 400–600 |
| §4 Mechanism | 1200–1600 |
| §5 Flowable | 800–1000 |
| §6 AiFlow | 400–600 |
| §7 Evaluation | 800–1000 |
| §8–9 Discussion + Conclusion | 500–700 |
| **Total body** | **~7–10k words** (+ listings) |

### 0.5 Figures / tables to prepare first (before prose polish)

| ID | Content | Source |
|----|---------|--------|
| Fig.1 | Compose vs rewrite vs future-this (three columns) | this draft §1.1 |
| Fig.2 | `this{…}` constructs new family (diagram) | flowable.outline `map` |
| Listing 1 | Outline `my_flow` + `tag` (motivating) | §1.1 · `examples/future-this-compare` |
| Listing 2 | Reactor Path A / wrap Path B sketches | §1.2–1.3 |
| Listing 3 | Java `gather` still `Stream` (related) | JEP 485 |
| Table 1 | Scorecard (name / construct / 5-line tag / weight) | comparison doc |
| Table 2 | LOC ceremony (fill with real counts) | TODO measurement |

---

## Abstract

*(≈210 words — SCI/EI practice · COLA-class; trim if venue cap is 200)*

Extending stream and Reactive Streams libraries forces a familiar tradeoff. **Path A**—`compose` / `transform` / `lift`, Stream Gatherers, and host extension methods—adds custom stages without forking the library, but results stay on a **base** type (`Flux`, `Stream`, `IEnumerable`): domain operators are not first-class methods of a concrete family after inherited `map` or `filter`. **Path B**—a custom reactive or stream base—keeps a subtype only by **re-wrapping or re-implementing** the operator surface. Dynamic languages regain fluent family methods by dropping static checks along the chain. Self-type parameters and polymorphic `this` *name* a future receiver; they do not *construct* a new value of that concrete stream family.

We present **future-this** in Outline: `this{…}` constructs a fresh value of the concrete receiver family, and **Concrete Receiver Retention (CRR)** keeps application-added operators available at any position in a typed chain, with a JavaScript-like, annotation-light surface. A small Reactive Streams core (**Flowable**) implements core operators once; applications grow domain operators without rewriting that surface. Using Flowable and AiFlow, we compare ceremony against Path A, Path B, and unchecked dynamic extension. The claim is that **language-level construction of receiver-typed stream values** exits the compose-versus-rewrite tradeoff without surrendering typed chains or lightweight grammar.

---

## 1. Introduction

### 1.1 A small example that should be easy

Suppose an application wants a domain operator `tag(label)` on a cold stream: each element is prefixed with a label. The operator must be callable **before and after** ordinary stages such as `filter` and `take`—exactly as library methods are:

```text
source.tag("a").filter(p).tag("b").take(3)   // desired shape
```

This is not an exotic API. Logging, tracing, tenancy stamps, and AI session adornments all want the same shape: *my* method, then a standard operator, then *my* method again. What the developer wants is a **concrete stream family**—a type that carries both the inherited operators and the new domain ones—so that every position in the chain still exposes `tag`.

Listing 1 shows the desired Outline program (verified by our regression tests). The rest of this section explains why the same listing is awkward or expensive in mainstream typed Stream and Reactive Streams stacks.

**Listing 1.** Desired program: user-grown `tag` before and after `filter` / `take`.

```outline
import from_array from outline.flowable;

let my_flow = (xs) -> from_array(xs){
    tag = (t) -> this.map(x -> "[" + t + "] " + x)
};

my_flow([1, 2, 3])
  .tag("a")
  .filter(x -> true)
  .tag("b")          // still available: concrete family survived filter
  .take(3)
  .to_list()
// → [[b] [a] 1, [b] [a] 2, [b] [a] 3]
```

### 1.2 Path A — the stage can be added; the family cannot

Industrial guidance for Reactive Streams and Java Stream is clear: do not wait for a core release; inject a custom stage through an extension point.

On Reactor or RxJava, that point is `compose` / `transform` / `lift` (or a host extension method in Kotlin). The second `tag` in Listing 1 becomes something like another `map` or a second transformer—not a method on a retained application type:

```java
src.transform(f -> f.map(x -> "[a] " + x))
   .filter(p)
   .map(x -> "[b] " + x)    // not MyFlow.tag — result type is still Flux
   .take(3);
```

On Java Stream, **Gatherers** (`gather`) finally supply an intermediate extension point that the Stream designers long wanted [JEP 485]. The return type remains `Stream`. On LINQ and Kotlin `Flow`, extension methods make Path A *syntactically* pleasant, yet `Where` / `map` still return `IEnumerable` / `Flow`.

Path A ships product code. It does **not** deliver Listing 1’s type story: *after every inherited operator, my methods remain first-class on the concrete family*.

### 1.3 Path B — keep the family by rewriting the operators

To type Listing 1 as `MyFlow`, every operator that allocates a new publisher must return `MyFlow`. Adding `tag` is the easy part; the cost is a façade that **re-wraps** `map`, `filter`, `take`, `flatMap`, and the rest:

```java
MyFlow<R> map(Function<T,R> f) {
    return wrap(inner.map(f));   // again for filter, take, …
}
```

This is the “custom reactive base type” path documented by Karnok and repeatedly rediscovered in RxJava discussions: the family lives only after the fluent surface is rewritten. Self-type *parameters* (F-bounds, polymorphic `this`, Java `BaseStream`’s `S`) *name* a future receiver; stream `map` must *construct* a new publisher of that type. Naming without construction is why Path B collapses into wrap-every-operator.

### 1.4 Dynamic languages look fine—until the chain is unchecked

In JavaScript or Python, a factory can attach `tag` and re-wrap helpers so that Listing 1’s *call shape* runs. Nothing checks that `.no_such(1)` mid-chain is illegal until runtime. Dynamic fluency shows the ergonomic target; industrial typed Stream/RS stacks show the safety target. The gap is to have **both**.

### 1.5 Thesis

> Path A extends **behavior** but drops concrete family methods.  
> Path B keeps the family only by **rewriting the operator surface**.  
> Dynamic languages regain fluency by **dropping chain checking**.  
> **Future-this** constructs a new value of the concrete stream family so applications grow operators without that rewrite—under typed chains and a JavaScript-like, annotation-light surface.

We call the retained-family property **Concrete Receiver Retention (CRR)**. Outline’s `this{…}` is the construction form: stdlib `map` builds a fresh value of the receiver family rather than returning the same object or a base `Flux`. Applications extend that family (as in Listing 1) without forking the core operator list. We treat synchronous Stream APIs and Reactive Streams as one extensibility problem class: backpressure does not remove the family-construction gap.

### 1.6 Contributions

1. **Problem framing** for practice: compose/gather versus rewrite, with Stream and Reactive Streams in the same class, and a clear cut between *naming* a self type and *constructing* a family value.  
2. **Mechanism:** future-this (`this{…}`) and CRR in Outline, with annotation-light surface and structural checking along the chain (GCP inference cited, not re-proved).  
3. **Artifacts:** a small Reactive Streams core (**Flowable**) and a second family (**AiFlow**), each grown with application operators.  
4. **Evidence:** side-by-side ceremony against Path A, Path B, and unchecked dynamic extension, including a negative test that rejects ill-typed chains.

### 1.7 Non-goals

We do not claim Path A cannot implement custom *stages*, nor that JavaScript cannot add methods at runtime (it can—unchecked). We do not re-prove GCP, replace Scala collection factories, or claim priority over F-bounds as a naming device. We do not cover full Reactor/Rx operator matrices.

### 1.8 Roadmap

Section 2 situates Path A/B, self types, and construction-related work. Section 3 recalls the Stream/Reactive surface we extend. Section 4 presents future-this and CRR. Sections 5–6 show Flowable and AiFlow. Section 7 reports the comparison. Sections 8–9 discuss and conclude.

---


## 2. Related Work

**Canonical prose:** [`latex/sections/related.tex`](latex/sections/related.tex) (pain-point oriented).  
Do not expand this markdown section; edit LaTeX.

---

## 3. Background

### 3.1 Streams and Reactive Streams

- Sync streams: pull/push pipelines; intermediate ops allocate new stream objects.  
- Reactive Streams: `Publisher` / `Subscriber` / `Subscription`; `request`/`cancel`; cold vs hot.  
- Shared issue for this paper: **intermediate ops create new values** whose static type determines whether domain methods remain.

### 3.2 Outline carrier (minimal for COLA readers)

- Expression-oriented modules; structural entities; entity extension.  
- Annotation-light; types from GCP (cite).  
- Embeddable: `Outline.eval` on the JVM.  
- Stdlib is Outline source (`flowable.outline`), not a sealed Java megaclass of operators.

### 3.3 Failure mode (figure caption seed)

```text
MyFlow.map(f)  ⇝  BaseFlow     // family lost  (Path A / hardcoded returns)
MyFlow.tag(...)                // unavailable
// Path B: make map return MyFlow ⇒ re-wrap every operator
```

---

## 4. Future-This and Concrete Receiver Retention

### 4.1 Surface syntax

- `this` in member signatures/bodies denotes the concrete receiver family.  
- `this{ m = e, … }` constructs a **new** entity of that family with selected members replaced/extended (not `return this`).  
- Applications extend **factory results** (`from_array(xs){ … }`), never fork stdlib.

### 4.2 CRR (informal definition)

> **Concrete Receiver Retention (CRR):** after an in-family operator, the result remains a value of the concrete receiver family, so members introduced by entity extension remain applicable at later chain positions.

### 4.3 Why `map` must use construction

Outline Flowable (simplified from stdlib):

```outline
map = (f) -> {
    let upstream = this;
    this{   // NEW family value — CRR hinges on this
        subscribe = (downstream) ->
            upstream.subscribe({
                onSubscribe = (s) -> downstream.onSubscribe(s),
                onNext = (x) -> downstream.onNext(f(x)),
                onError = (e) -> downstream.onError(e),
                onComplete = () -> downstream.onComplete()
            })
    }
}
```

Contrast: builder-style polymorphic `this` that returns the same object cannot model a new subscription graph.

### 4.4 Construction rule (light formalization — enough for COLA)

```text
Γ ⊢ e : τ
Γ ⊢ { mᵢ = eᵢ } valid entity extension of τ
——————————————————————————————————————————
Γ ⊢ e{ mᵢ = eᵢ } : τ
```

In-family operator schema:

```text
map : (A → B) → This
// denotation allocates via this{…}, preserving family This
```

**TODO for writing:** 1 page relating to GCP receiver-preserving projection + Outline₀ runtime retention (cite theorems; do not reproduce full proofs).

### 4.5 Entity extension merge rules

Point to product doc `type-entity-extension.md` (`new is old`, `override`, `overload`). Paper needs a short subsection only.

### 4.6 Grammar neatness + strong checking (practice claim)

Three properties together (COLA/SPE-friendly):

1. **JS-like fluency** — factory wrap + methods; no `B extends Foo<B>` noise at the use site.  
2. **Annotation-light** — GCP synthesizes types from use (cite); programmers are not forced into TypeScript-grade annotation load for the demo patterns.  
3. **Checked chain** — illegal members / broken family use fail under projection; unlike JS/Python open objects.

Same intent in Java/Reactor needs transformers or wrap surfaces; in JS it needs no types—and gets no checking. Outline targets the conjunction.

---

## 5. Flowable: Small RS Core, User-Grown Operators

### 5.1 Design goals

- Reactive Streams semantics (P0: demand, cancel).  
- Small operator core: factories, `map`/`filter`/`take`, `flat_map` (c=1), `subject`, terminals.  
- Growth via future-this, not megacore releases.  
- Non-goals: public `Processor`; full Reactor matrix (document as intentional).

### 5.2 Application pattern (Listing 1)

```outline
import from_array from outline.flowable;

let my_flow = (xs) -> from_array(xs){
    tag = (t) -> this.map(x -> "[" + t + "] " + x)
};

my_flow([1, 2, 3])
  .tag("a").filter(x -> true).tag("b").take(3).to_list()
// → [[b] [a] 1, [b] [a] 2, [b] [a] 3]
```

### 5.3 Escape from the tradeoff

| | Path A `compose` | Path B wrap-all | Outline future-this |
|--|------------------|-----------------|---------------------|
| Add one domain op | Awkward transformer | After full wrap surface | Few lines on factory |
| After inherited `map` | Base type | Your type if every op wrapped | Family retained (CRR) |
| Who maintains operators | App + core megatable | **You rewrite fluent API** | Core once; apps extend |

### 5.4 Status

Documented Flowable L0/L0+ + extension model is **done** (product freeze); further core ops only on demand—consistent with “grow in applications.”

---

## 6. Second showcase: AiFlow (and VirtualSet pointer)

### 6.1 AiFlow

LLM / RAG / SSE / agent pipelines **on** Flowable. Same CRR: `my_session` + custom ops before/between/after `generate`. Shows the mechanism is not a toy `tag` demo.

### 6.2 VirtualSet

Cite as companion: typed ontology worlds / LLM generation target also rely on fluent retention. Do not re-evaluate VirtualSet here; one paragraph + citation.

---

## 7. Comparison and Evaluation (practice-journal style)

### 7.1 Research questions

- **RQ1:** Does future-this let applications add an operator without re-wrapping the core surface?  
- **RQ2:** Does the operator remain available after inherited `map`/`filter`/`take`?  
- **RQ3:** How does ceremony compare to Path A and Path B on Stream/RS stacks?  
- **RQ4:** Relative to JS/Python-style unchecked extension, does Outline still reject ill-typed chain uses while keeping annotation-light syntax? *(show with a negative test / type-error example)*

### 7.2 Qualitative scorecard

| System | Chain type-checked | New concrete family after `map` | ~5-line user `tag` | Annotation / syntax load |
|--------|--------------------|----------------------------------|--------------------|---------------------------|
| **Outline** | ✅ | ✅ | ✅ | low (JS-like) |
| JS / Python (dynamic) | ❌ | n/a (unchecked) | ✅ | lowest |
| TypeScript `this` | partial | ❌ unsound / builder | builder-only | medium–high |
| Java Stream + Gatherers | ✅ (base `Stream`) | ❌ | Path A | high |
| Reactor / RxJava | ✅ (base types) | ❌ / Path B rewrite | Path A or rewrite | high |
| LINQ / Kotlin Flow ext. | weak on concrete family | ❌ → base | Path A syntax | low syntax / type loss |
| Scala collection Factory | ✅ | ✅ (collections) | heavy | high |

### 7.3 Executable evidence

- `FlowableExtendTest` — RQ1/RQ2 for Flowable.  
- `AiFlowExtendTest` — RQ1/RQ2 for session family.  
- Example module `examples/future-this-compare`.

### 7.4 Ceremony / LOC study (TODO to fill before submission)

Measure lines needed for: (i) Outline Listing 1; (ii) Reactor `compose` equivalent without family methods; (iii) sketched Path B wrap of `{map,filter,take}` + `tag`. Report Table 2. Emphasize **order-of-magnitude / qualitative**, not microbenchmarks.

### 7.5 Threats to validity

- Outline is a research carrier; results are existence + ceremony, not adoption.  
- Path B sketches may be pessimistic or optimistic depending on language; we cite Karnok/Rx as industry judgment.  
- CRR formalization may cover a core fragment; document boundaries.  
- Gatherers/`compose` remain valid engineering choices when family methods are unnecessary.

---

## 8. Discussion

- **When Path A is enough:** one-off stages, no domain fluent API.  
- **When Path B appears:** frameworks that must brand a subtype—cost matches rewrite.  
- **Expression problem:** adding operators vs variants; our axis is *family construction under inheritance*.  
- **Element-type-changing `map`:** discuss design choice / future work (`This` vs `This<U>`).  
- **Why COLA/SPE:** mechanism is small; impact is library evolution practice.

---

## 9. Conclusion

Across synchronous streams and Reactive Streams, extensibility today is a **compose-vs-rewrite** tradeoff. Future-this supplies **construction** of concrete stream families so user-grown operators coexist with a small inherited core under CRR. Flowable and AiFlow demonstrate the practice; self-type *reference* alone does not solve this class of problem.

### Future work

- Stronger metatheory of CRR + entity extension.  
- Element-type-changing family operators.  
- Larger industrial case studies; optional controlled usability study for COLA/HCI-leaning venues.

---

## Acknowledgments

_TBD_

---

## References

*(Seed — expand to full BibTeX before submission)*

1. P. Canning et al. F-Bounded Polymorphism for Object-Oriented Programming. 1989.  
2. C. Saito, A. Igarashi. Self Type Constructors. OOPSLA 2009.  
3. Microsoft. TypeScript Handbook — Polymorphic `this` Types.  
4. Scala Documentation. Architecture of Scala Collections (CanBuildFrom / Factory).  
5. D. Karnok. Writing a custom reactive base type. Blog, 2016.  
6. Reactive Streams Specification. https://www.reactive-streams.org/  
7. Project Reactor / RxJava documentation; RxJava issues on custom operators / extending base types.  
8. OpenJDK. JEP 485: Stream Gatherers.  
9. A. Biboudis et al. Streams à la carte: Extensible Pipelines with Object Algebras. ECOOP 2015.  
10. Oliveira & Cook. Object Algebras / expression problem lineage.  
11. Q. Zhang. Generic Constraints Projection… arXiv:2607.19693, 2026.  
12. Q. Zhang. VirtualSet… arXiv:2607.18821, 2026.  
13. Outline project documentation (future-this, Flowable, AiFlow). https://github.com/WillCaptain/outline  

---

## Appendix A — Artifact pointers

| Artifact | Path |
|----------|------|
| Comparison demos | `docs/future-this-comparison.md` |
| Runnable example | `examples/future-this-compare/` |
| Flowable stdlib | `outline/src/main/resources/stdlib/flowable.outline` |
| Tests | `FlowableExtendTest`, `AiFlowExtendTest` |
| Naming / CRR | `docs/future-this.md` |
| Design pillars | `docs/PILLARS.md` |

## Appendix B — First-week writing checklist

- [ ] Lock title + abstract (this draft)  
- [ ] Draw Fig.1 (three-path tradeoff)  
- [ ] Paste Listing 1–3 from comparison doc; trim  
- [ ] Write §2.1–2.2 with quotes from RxJava + JEP 485  
- [ ] Formalize §4.4 to one page  
- [ ] Fill Table 2 LOC  
- [ ] Run tests; record commit hash for artifact  
- [ ] Choose target journal (COLA vs SPE vs other SCI/EI); adjust tone  
- [ ] Cut §0 before submission  
