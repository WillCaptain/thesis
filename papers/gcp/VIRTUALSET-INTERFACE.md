# VirtualSet → Outline / GCP Interface Contract

> **Purpose**: Author-facing brief so Outline and GCP can cite VirtualSet correctly, and
> VirtualSet can depend on Outline/GCP without circular claims.
> **Audience**: Outline tech report + GCP paper authors (and any session polishing them).
> **Date**: 2026-07-14
> **VirtualSet status**: Information Systems draft in `papers/virtualset/IS/`

---

## 1. Paper roles (do not blur)

| Paper | Role | Venue posture |
|---|---|---|
| **Outline** (`papers/outline/`) | Citable language definition (carrier) | arXiv tech report |
| **GCP** (`papers/dli/`) | Four-dimensional inference framework, OEM, future `this`, P1/P2/P3 theory | PL journal / conference |
| **VirtualSet** (`papers/virtualset/`) | Typed ontology-world *system* for LLM reads + guarded decisions | Information Systems (systems + eval) |

Citation direction (intended):

```text
Outline  ←──  GCP  ←──  VirtualSet
  (lang)      (theory)     (system + BIRD + guard)
```

VirtualSet cites Outline and GCP as **background**.  
Outline and GCP may cite VirtualSet as a **motivating application / case study**, never as a proof of their theorems.

**BibTeX key in the GCP paper:** `@virtualset-companion` in `latex/manual-refs.bib`
(currently `@unpublished` with note “arXiv preprint forthcoming”). When VirtualSet is on
arXiv, replace the `note` with `eprint` / `archivePrefix` / `primaryClass` and rebuild.

---

## 2. What VirtualSet assumes from Outline

VirtualSet needs Outline to supply (and keep stable):

1. Expression-oriented program text (ontology declarations and queries share one language).
2. `outline` / entity declarations with fields, typed edges, and actions.
3. Parametric collection algebra used by `VirtualSet<a>` (filter/map/group/order/terminals).
4. Lazy chain accumulation until a terminal operator commits execution.
5. A language-level story for receiver-preserving collection methods (the *surface* that future `this` types).

VirtualSet does **not** need Outline to report BIRD numbers, parity results, or write-guard TP/FP.

---

## 3. What VirtualSet assumes from GCP

VirtualSet needs GCP to supply (and keep stable):

1. **OEM** — structural matching / subtyping over outlines.
2. **GCP** — four-dimension Genericable constraints + projection; `can_chain` / receiver closure.
3. **future `this`** — concrete receiver type preserved across fluent collection chains.
4. **P1/P2/P3** — substrate-requirements paradigm (schema-bounded naming; entity-dimension retention; runtime candidate-closure projection).

VirtualSet cites these as background. Its **own** guarantees are empirical / architectural:

- parity oracle (GCP2SQL ≡ GCP2Stream on exercised space),
- BIRD controlled comparison,
- failure sweep (no engine mis-computation of type-clean expressions),
- 30-body guard sanity corpus,
- event-gated actualization architecture (deployed; not an action benchmark).

---

## 4. What Outline / GCP should say about VirtualSet

Safe phrasing:

> GCP is instantiated in Outline, a carrier on which VirtualSet provides a typed ontology-world interface.
> In VirtualSet,
> which an LLM emits VirtualSet expressions that GCP checks before execution. Reads use a SQL
> fast path or bounded stream interpretation; actions reuse the same typed substrate inside a
> simulated world with event-gated actualization. System architecture and evaluation are reported
> in the companion VirtualSet paper.

Unsafe phrasing (avoid):

- “Outline / GCP achieves 67.5% on BIRD” (that is a VirtualSet *system* result).
- “OEM/GCP theorems imply the BIRD margin.”
- “We solve LLM decision-making” / digital-twin / CQRS closed loop (VirtualSet does not claim these).
- Treating the 30-body guard corpus as an action benchmark.

---

## 5. What VirtualSet should say about Outline / GCP

Already in IS draft spirit; keep:

> VirtualSet is implemented on Outline [Outline]. Its type-inference substrate is developed in
> the companion GCP report [GCP], which formalises OEM, four-dimensional projection, and future
> `this`. This paper’s claims do not
> require those proofs: execution claims are carried by the parity oracle, failure sweeps, and
> controlled evaluation reported here.

For anonymous review: anonymized companion / supplementary entries (as in `IS/refs.bib`).

---

## 6. Current VirtualSet claim snapshot (for alignment)

- Headline: BIRD eval split 1,072; VirtualSet 67.5% vs glossary+repair/voting SQL 63.5%; +4.0 pt; McNemar \(p=0.00117\).
- Not a text-to-SQL leaderboard claim.
- Prompt layers: System/World Outline = type authority; Global/World Recipe = guidance only.
- Layer order in architecture figure: L5 AIP → L4 expression → L3 GCP → L2 SQL/Stream → L1 world → L0 gate.
- Write evidence: TP=20 / FN=0 / FP=0 / TN=10 on a 30-body sanity corpus — report scale honestly.

---

## 7. Recommended next writing steps

1. **Outline first** (critical path): polish → arXiv pin → unblock GCP/VirtualSet citations.
2. **GCP next**: v1.0 polish + refs.bib → arXiv pin → VirtualSet finalizes `@gcp-paper`.
3. **VirtualSet IS**: add short Outline cite beside existing GCP cite (anonymized until pins exist).

Do not expand GCP §7 or Outline chapters into VirtualSet’s evaluation narrative.
