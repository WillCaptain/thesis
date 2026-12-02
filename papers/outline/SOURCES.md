# Outline Tech Report Sources

> **Status**: DRAFT v0.1 — 2026-05-29
> **Configured by**: [`OUTLINE.md`](OUTLINE.md)

---

## ⚠️ Document-Type Boundary

**Outline tech report is a language reference, not a paper**. The boundary is sharper than the GCP / VirtualSet boundary:

| Content type | Belongs to |
|---|---|
| Outline lexical / syntax / surface types / declarations / modules / examples | **This tech report** |
| OEM derivation rules, GCP four-dimensional model, future `this` typing rule, P1/P2/P3 paradigm, all formal proofs | GCP paper [@dli-paper] |
| VirtualSet abstraction, GCPToSQL, agent loop, NL2SQL evaluation | VirtualSet paper |
| Python AOT, py2asf, mypyc integration | GCP-Python paper (软件学报投稿) |
| Outline parser / interpreter / runtime implementation details | Open-source artefact [@outlinerepo] |

**Rule**: when in doubt about whether content goes in this tech report or in a paper, choose the paper. The tech report is the minimum surface needed for the language to be citable.

---

## 1. Source Material Inventory

| File | Location | Volume | Role |
|---|---|---|---|
| `thesis/appendix/B-grammar.md` | `../../thesis/appendix/` | 248 lines / 11 KB | **EBNF authoritative source**; complete grammar in Chinese; English-translate for §9 |
| `thesis/chapters/03-outline-oem.md` | `../../thesis/chapters/` | 641 lines / 23 KB | **Language design narrative source**; §3.1 motivation, §3.2 core syntax, §3.5 compilation pipeline; sections relevant for §1, §3, §4, §5, §7, §8 |
| `thesis/appendix/C-virtualset-cases.md` | `../../thesis/appendix/` | 535 lines / 22 KB | **Worked examples source**; cases used in §10 |
| `thesis/chapters/05-virtualset-ontology.md` | `../../thesis/chapters/` | 337 lines / 24 KB | Historical ontology source; reuse only through the rewritten §7 stack boundary |
| `papers/dli/` | `../dli/` | sibling paper | Citation target for any formal claim |
| `papers/legacy/refs.bib` | `../legacy/` | 51 entries | BibTeX entries reusable |

---

## 2. Chapter-Level Source Mapping

### §1 Introduction

| Target | Source | Effort |
|---|---|---|
| §1.1 Purpose of this report | New writing | New |
| §1.2 Outline's design philosophy: ontology-as-program-text | `thesis/03-outline-oem.md` §3.1 | Translate + condense |
| §1.3 What this report covers / does not cover | `OUTLINE.md` §2 | Reorganise |
| §1.4 Relationship to GCP paper and VirtualSet paper | New writing | New |

### §2 Lexical Structure

| Target | Source | Effort |
|---|---|---|
| §2.1 Tokens (`_ID_`, `_Symbol_`, `_INT_`, `_FLOAT_`, etc.) | `thesis/appendix/B-grammar.md` §B.1 | Translate |
| §2.2 Comments | `thesis/appendix/B-grammar.md` §B.1 | Translate |
| §2.3 Keywords | `thesis/appendix/B-grammar.md` §B.1 | Translate |
| §2.4 The case-distinction rule (lowercase = value, uppercase = type) | `thesis/appendix/B-grammar.md` §B.1 explanation | Translate |

### §3 Type System Surface

| Target | Source | Effort |
|---|---|---|
| §3.1 Primitive types | `thesis/appendix/B-grammar.md` §B.5 + `thesis/chapters/03-outline-oem.md` §3.3.4 | Translate + integrate |
| §3.2 Records (Entity, Tuple) | Same | Same |
| §3.3 Algebraic data types (Option, sum types) | Same | Same |
| §3.4 Function types | Same | Same |
| §3.5 Array, Dict, generic references | Same | Same |
| §3.6 Type lattice (sketch) | Cite GCP [@dli-paper] §2.3 + sketch | New (citing) |
| §3.7 `this` and `This` decorators | `thesis/chapters/03-outline-oem.md` §3.4 + cite GCP [@dli-paper] §5 | Translate + cite |

### §4 Expressions and Patterns

| Target | Source | Effort |
|---|---|---|
| §4.1 Expression grammar | `thesis/appendix/B-grammar.md` §B.6 | Translate |
| §4.2 Operator expressions | Same | Translate |
| §4.3 Lambda expressions | Same | Translate |
| §4.4 Pattern matching | `thesis/appendix/B-grammar.md` §B.7 | Translate |
| §4.5 `this{...}` copy-with construction | `thesis/chapters/03-outline-oem.md` §3.4.3 + cite GCP [@dli-paper] §5.3 | Translate + cite |
| §4.6 Member access | `thesis/appendix/B-grammar.md` §B.6 | Translate |

### §5 Declarations

| Target | Source | Effort |
|---|---|---|
| §5.1 `let` / `var` variable declarations | `thesis/appendix/B-grammar.md` §B.4 | Translate |
| §5.2 `outline` type declarations | Same | Translate |
| §5.3 `fn` function declarations | Same | Translate |
| §5.4 Record extension (`Base{...}` and `outline Sub = Base{...}`) | `thesis/chapters/03-outline-oem.md` §3.3.5 | Translate |
| §5.5 Schema-attached metadata (`__synonyms__`, `__description__`, `__hint__`) | `thesis/chapters/03-outline-oem.md` §3.3.5 + reference VirtualSet paper §4.5 | Translate + cite |
| §5.6 `override` / `overload` modifiers | `thesis/chapters/03-outline-oem.md` §3.3.5 | Translate |

### §6 Modules

| Target | Source | Effort |
|---|---|---|
| §6.1 Module structure | `thesis/appendix/B-grammar.md` §B.3 | Translate |
| §6.2 Import statements | Same | Translate |
| §6.3 Export statements | Same | Translate |
| §6.4 Lazy symbols / forward references | `thesis/chapters/03-outline-oem.md` §3.5.3 lazy symbol mechanism | Translate + cite GCP [@dli-paper] §4.7 multi-module fixed-point |

### §7 Outline as a Language for Ontology Programmes

| Target | Source | Effort |
|---|---|---|
| §7.1 Entity declarations | `thesis/chapters/05-virtualset-ontology.md` ontology mode | Translate |
| §7.2 Relations (edges) | Same | Translate |
| §7.3 Fields | Same | Translate |
| §7.4 Action declarations | Same | Translate |
| §7.5 Effect annotations | Same | Translate |
| §7.6 Event handlers | Same | Translate |
| §7.7 Reconcile handlers | Same | Translate |
| §7.8 The unified-syntax payoff (single source of truth) | `thesis/chapters/05-virtualset-ontology.md` + `thesis/chapters/01-introduction.md` § single-source-of-truth | Translate + integrate |

### §8 Operational Semantics (Sketch)

| Target | Source | Effort |
|---|---|---|
| §8.1 Evaluation strategy (eager, expression-oriented) | `thesis/chapters/03-outline-oem.md` §3.5 | Translate |
| §8.2 Evaluation rule sketches | Same | Translate (sketch only; cite GCP [@dli-paper] §4 type inference for typing-side) |
| §8.3 Pattern matching evaluation | Same | Translate |
| §8.4 Module loading and lazy resolution | Same | Translate |
| §8.5 Note: full formal semantics is left to the open-source artefact | New writing | New |

### §9 EBNF Grammar (Appendix A)

| Target | Source | Effort |
|---|---|---|
| Complete EBNF | `thesis/appendix/B-grammar.md` §B.1–B.10 entire | **Direct translate** (mechanical work) |

### §10 Worked Examples (Appendix B)

| Target | Source | Effort |
|---|---|---|
| §10.1 Entity declaration with members and edges | `thesis/appendix/C-virtualset-cases.md` selection | Translate |
| §10.2 Function declaration with pattern matching | Same | Translate |
| §10.3 Record extension via `outline Sub = Base{...}` | `thesis/chapters/03-outline-oem.md` §3.3 example | Translate |
| §10.4 `this{...}` chain preservation example | `thesis/chapters/03-outline-oem.md` §3.4.4 Stream → AiFlow → JudgeFlow | Translate |
| §10.5 Module structure | New writing | New |
| §10.6 Ontology declaration end-to-end (one entity + one relation + one action + one effect) | `thesis/appendix/C-virtualset-cases.md` + new writing | Translate + new |

---

## 3. Work Distribution

| Status | Content |
|---|---|
| ✅ **Direct translate from Chinese** | §2 lexical / §3 types / §4 expressions / §5 declarations / §6 modules / §9 EBNF / partial §10 examples |
| 🔄 **Translate + integrate** | §1 intro (multi-source) / §7 ontology-stack mechanisms / §8 semantics |
| 🆕 **New writing** | §1.4 sibling-paper relationship / §3.6 lattice sketch (citing GCP) / §7.8 unified-syntax payoff / §10.5–10.6 final examples |
| 📌 **Cite, do not reprove** | Every formal claim (OEM transitivity, GCP soundness, future `this` preservation) is cited to the GCP paper |

**Total effort estimate**: ~70% mechanical translation + ~20% integration + ~10% new writing. Considerably lower than the GCP / VirtualSet papers because the tech report does not produce new research contribution.
