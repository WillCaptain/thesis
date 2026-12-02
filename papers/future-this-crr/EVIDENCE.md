# Evidence dossier — verify before writing

**Purpose:** material to **confirm or falsify** Future-This claims before drafting prose.  
**Venue:** SCI/EI practice · COLA-class.  
**Draft:** [`paper.md`](paper.md) · demos: [`outline/docs/future-this-comparison.md`](../../../outline/docs/future-this-comparison.md)

Status legend: ✅ verified in-repo · 📎 external quote filed · ⏳ experiment still to run · ⚠️ claim must stay careful

---

## 1. Claims to verify

| ID | Claim (short) | Status | Evidence |
|----|---------------|--------|----------|
| C1 | Path A (`compose`/`gather`/extensions) can add stages **without** official op methods | 📎 | RxJava docs/issues; JEP 485; LINQ extend docs |
| C2 | Path A leaves result on **base** type — domain methods not retained after `map` | 📎⏳ | Karnok; Gatherers return `Stream`; LOC sketch TODO |
| C3 | Path B (custom base) needs **wrap / re-implement operator surface** | 📎 | Karnok blog (wrap every op; inheritance fights Java) |
| C4 | Java Stream has the **same** extensibility gap historically | 📎 | JEP 485: designers wanted intermediate extension point, didn’t know the shape |
| C5 | JS/Python can add fluent methods **without** chain type checking | ✅ | `snippets/js_*.mjs`, `python_*.py` ran; errors only at runtime |
| C6 | Outline: user `tag` survives `filter`/`take` / `generate` under CRR | ✅ | `FlowableExtendTest`, `AiFlowExtendTest` (ran green 2026-08-01) |
| C7 | Outline surface is annotation-light / JS-like for the demo | ✅ | Listing in `examples/future-this-compare` |
| C8 | Outline **rejects** ill-typed chain use (unlike JS) | ✅ | `FlowableExtendNegativeTest` (2026-08-01) |
| C9 | Naming self type ≠ constructing new family (`map` allocates) | 📎 | `snippets/ts_unsound_this_map.ts` + Java `Stream.map` → `Stream<R>` |
| C10 | future-this is **lightweight practical** exit—not unique theory ever | 📎 | Scala Factory / algebras exist; different cost/axis |

---

## 2. External quotes (copy into related work)

### 2.1 JEP 485 — Stream Gatherers (Path A for sync streams)

Source: https://openjdk.org/jeps/485

> The designers of the Stream API understood that it would be desirable to have an extension point so that anyone could define intermediate stream operations. At the time, however, they did not know what that extension point should look like.

Also: `gather` is the intermediate analogue of `collect(Collector)`; return type remains in the Stream API (base stream), not an application family type.

**Use for:** C1, C2, C4 — official admission of the gap; Path A solution.

### 2.2 Karnok — custom reactive base (Path B pain)

Source: https://akarnokd.blogspot.com/2016/03/writing-custom-reactive-base-type.html

Key points (paraphrase + paraphrase carefully in paper):

- Wrapping `Observable`/`Publisher` to add/hide ops: **each operator re-delegates** (`map` → `create(actual.map(...))`).
- Subclassing to share operators: “suffers from the same problem … **operators return the wrong type**.”
- Java Stream `BaseStream<T,S>` mentioned as same shape of problem.
- F-bound + `wrap`: “Quite a set of **generic type mangling**.”
- Chained `.map(...).take(1)` may **not find** subclass methods; must split assignments.
- Further subclassing: “the type system starts to **fight back**”; composition over inheritance recommended for RxJava itself.

**Use for:** C2, C3, C9.

### 2.3 RxJava — cannot add operator from outside

Source: https://github.com/ReactiveX/RxJava/issues/5862 (maintainer guidance)

> You can't add a new operator to `Flowable` or the other base classes from the outside of RxJava as the Java language lacks the features to do so. You'd need extension methods…

→ Use `compose` / `lift` / transformers instead (**Path A**).

Source: https://github.com/ReactiveX/RxJava/issues/3572

- Extending Observable loses child type after any base operator.
- Closed: not possible with Java type system; Kotlin extensions as workaround (**Path A**).

**Use for:** C1, C2, C3.

### 2.4 LINQ loses concrete collection type

Source: https://stackoverflow.com/questions/6802360/why-do-linq-operations-lose-the-static-type-of-the-collection

Community/consensus: operators defined on `IEnumerable<T>` return `IEnumerable<T>` — concrete `List`/`HashSet` static type not preserved.

**Use for:** C1, C2, C5 contrast (extensions ≠ CRR).

### 2.5 ECOOP’15 — Streams à la carte

Biboudis et al.: extensible pipelines via object algebras; pluggable semantics; Java lacks easy fluent recovery.

**Use for:** C10 — related, different axis (semantics vs domain family methods).

---

## 3. In-repo positive evidence (C6, C7) — ✅

| Artifact | What it shows | Command |
|----------|---------------|---------|
| `FlowableExtendTest` | `tag` before/after `filter`/`take` | `cd outline && mvn -q -Dtest=FlowableExtendTest test` |
| `FlowableExtendNegativeTest` | `.no_such` after `filter` → inference error | `mvn -q -Dtest=FlowableExtendNegativeTest test` |
| `AiFlowExtendTest` | `tag` before/after `generate` | `mvn -q -Dtest=AiFlowExtendTest test` |
| `examples/future-this-compare/main.outline` | Paper Listing 1 | see example README |
| `stdlib/flowable.outline` `map` | uses `this{…}` not `return this` | read lines ~15–26 |

**Last local run:** `FlowableExtendTest` + `FlowableExtendNegativeTest` — exit 0 (2026-08-01).

Expected Flowable result string:

```text
[[b] [a] 1, [b] [a] 2, [b] [a] 3]
```

---

## 4. Snippets to collect / write (Path A · Path B · dynamic)

See [`snippets/`](snippets/).

| File | Role | Status |
|------|------|--------|
| `snippets/js_unchecked_tag.mjs` | C5 — dynamic fluency, no check | ✅ ran |
| `snippets/python_unchecked_tag.py` | C5 | ✅ ran |
| `snippets/reactor_compose_sketch.md` | C1–C2 Path A | ✅ draft |
| `snippets/karnok_wrap_sketch.md` | C3 Path B (points to blog) | ✅ draft |
| `snippets/path_b_wrap_facade_sketch.java` | C3 LOC façade | ✅ counted |
| `snippets/outline_positive.outline` | C6–C7 mirror of example | ✅ |
| `snippets/outline_negative_illtyped.outline` | C8 source twin | ✅ harness = `FlowableExtendNegativeTest` |
| `snippets/ts_unsound_this_map.ts` | C9 sketch | ✅ draft |

---

## 5. Pending verification experiments

### 5.1 Negative type test (C8 / RQ4) — ✅ done

`FlowableExtendNegativeTest` — `Outline.eval` of `.no_such` after `.filter` throws `OutlineException` containing `inference` (same surface as `OutlineEvalTest.inferenceErrorsSurface`). Snippet twin: `snippets/outline_negative_illtyped.outline`.

### 5.2 Ceremony / LOC table (C2, C3) — ✅ first fill

See [`measurements/loc-notes.md`](measurements/loc-notes.md). Headline numbers (full artifact, non-blank/non-comment):

| Stack | LOC | Notes |
|-------|-----|-------|
| Outline Listing 1 | 11 (9 w/o module/import) | family + `tag` only |
| Reactor `compose` | 10 | Path A — **no** retained `.tag` |
| Path B wrap façade | 22 | only 4 ops; real RS ≫ |
| JS snippet | 36 | unchecked fluency |

### 5.3 Optional: TypeScript unsound `map(): this`

Reproduce SO example (`new Array() as this` / subclass loses runtime type) — one short listing for C9.

### 5.4 Optional: `Stream.gather` mini-demo

If JDK 24+ available: show `gather` + `map` still typed as `Stream`, not `MyStream`.

---

## 6. Falsifiers (what would weaken the paper)

| If we find… | Then soften claim to… |
|-------------|------------------------|
| A typed RS library that adds app ops **and** keeps subtype **without** wrap-all | “rare / not mainstream JVM” |
| Outline negative test does **not** error | drop “checked chain” or fix inference bug first |
| Reviewers treat Scala Factory as same solution | emphasize RS + zero ceremony + annotation-light |
| Gatherers framed as solving everything | stress still base `Stream`, not family methods |

---

## 7. Bibliography queue (to download / BibTeX)

- [ ] JEP 485 HTML/PDF  
- [ ] Karnok 2016 blog (stable archive snapshot)  
- [ ] RxJava #5862, #3572  
- [ ] Saito & Igarashi OOPSLA 2009  
- [ ] Biboudis et al. ECOOP 2015 PDF  
- [ ] Canning et al. 1989  
- [ ] GCP arXiv:2607.19693  
- [ ] VirtualSet arXiv:2607.18821  
- [ ] TypeScript handbook polymorphic this  
- [ ] Scala collections architecture page  

---

## 8. Go / no-go for drafting prose

| Gate | Condition |
|------|-----------|
| **Start §1–§2 with quotes** | ✅ quotes in §2 filed |
| **Start §5 Flowable** | ✅ positive tests green |
| **Claim “checked vs JS” in abstract** | ✅ C8 green |
| **Submit-ready Table 2** | ✅ first fill in `measurements/loc-notes.md` (refine wording in prose) |
| **Full formalization §4** | ⏳ can draft light rules in parallel |

**Recommended next actions (in order):**

1. ~~C8 + LOC~~ done.  
2. Optional: archive JEP/Karnok HTML; JDK `gather` mini-demo if available.  
3. Expand `paper.md` into COLA/SCI-EI submission prose (Fig.1 + Listing 1–3 first).
