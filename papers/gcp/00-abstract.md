# Generic Constraints Projection: Four-Dimensional Type Inference for Dynamic Languages

## Title (draft)

**Generic Constraints Projection: Four-Dimensional Type Inference for Dynamic Languages**

Alternative shorter title: **GCP: Four-Dimensional Type Inference for Dynamic Languages**

## Abstract (v0.2, ~280 words)

Type inference for dynamically-typed languages faces a structural challenge that classical Hindley–Milner inference and modern bidirectional checking both sidestep: the type of a function parameter is simultaneously constrained by four qualitatively distinct sources — the values assigned inside its definition, the programmer's explicit declaration, the contextual requirements imposed on it, and the structural operations performed on it. Existing systems conflate these four sources into a single constraint set, producing spurious conflicts and forcing programmers to supply redundant annotations precisely where dynamic languages were meant to liberate them.

We present **Generic Constraints Projection (GCP)**, a zero-annotation inference framework for dynamic languages. Its one-sentence commitment is: keep unlike evidence in four monotone slots on a *stable* definition-time template, and check each call in a *fresh* projection session so repeated calls cannot contaminate one another. The four slots record value coverage (`extendToBe`), programmer declarations (`declaredToBe`), contextual requirements (`hasToBe`), and structural operations (`definedToBe`). Ordinary calls verify a concrete argument and specialize the return without rewriting the definition; currying yields a residual projected function. This separation prevents the spurious conflicts created when conventional inference treats unlike evidence as one equality-constraint set. On the success-state fragment of a bounded type domain we prove monotonicity, local and global fixed-point convergence in `O(N · |𝕋|)` steps, conditional projection soundness, projection termination, multi-module convergence, and order-independence. For a core fragment Outline₀ we further prove Progress, type preservation, runtime receiver retention, and projection–evaluation coherence.

GCP incorporates two mechanisms required to apply this model to structural dynamic languages. **Outline Equational Matching (OEM)** supplies its structural compatibility relation: an eight-rule derivation system and bidirectional delegation protocol (`tryIamYou` / `tryYouAreMe`) make matching a preorder that remains open to new type kinds. **receiver-preserving `this`** extends GCP projection for fluent APIs: it retains the concrete receiver type across method chains despite subtype extension, with pointwise type preservation and a chain-wide corollary.

We instantiate GCP in **Outline**, a dynamic language whose structural declarations provide a typed carrier for ontology worlds; the companion VirtualSet system [@virtualset-companion] uses this instantiation for LLM reads and guarded decisions. We also apply GCP to unannotated Python source to recover PEP 484 annotations for downstream compilation [@gcp-python-cgo]. On all 513 TypeEvalPy micro-benchmark fact IDs [@typeevalpy], answering in the benchmark's closed-world Python vocabulary, GCP scores **513/513 exact (100\%)** versus Codestral-v0.1-22b Q\&A at 485/513, with every discordant pair favoring GCP (McNemar $p = 7.45 \times 10^{-9}$). Application-system architectures remain in companion papers; here we establish the inference framework and its SOTA-facing evaluation.

## Keywords (draft)

type inference; dynamic languages; structural subtyping; duck typing; generalized constraint projection; four-dimensional constraint; lattice convergence; receiver-preserving `this`; zero-annotation inference

## ACM CCS Concepts (draft, 3 categories — TOSEM/OOPSLA convention is ≤ 3)

- Theory of computation → Logic → **Type theory**
- Software and its engineering → Software notations and tools → **General programming languages → Language features → Polymorphism**
- Software and its engineering → Software notations and tools → **Compilers**
