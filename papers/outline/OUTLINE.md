# Outline Language Reference (Tech Report) — Outline

> **Status**: DRAFT v0.1 — 2026-05-29
> **Document type**: arXiv tech report (not a peer-reviewed paper)
> **Spec source**: [`../legacy/meta/split-decision.md`](../legacy/meta/split-decision.md) §1
> **Material sources**: 见 [`SOURCES.md`](SOURCES.md)
> **Publication target**: arXiv preprint, pinned at an immutable version for stable citation by the GCP paper and VirtualSet paper

---

## §0 Document Positioning

This is a **language reference**, not an academic paper. It defines Outline — the primary carrier language in which GCP is formalised and instantiated — at a level of detail sufficient for two purposes:

1. **Citation anchor for sibling papers.** The GCP paper [@dli-paper] and the VirtualSet paper [@vsrepo] cite Outline as their carrier language. This report provides the immutable arXiv version that those citations point to.
2. **Reader orientation for the language itself.** Someone reading the GCP paper or the VirtualSet paper, who has not seen Outline before, can consult this report for the grammar, the type system surface, and the ontology-as-program-text design.

The report does **not** carry the formal results of OEM (preorder, open extensibility), GCP (monotonicity, convergence, soundness, projection termination), or future `this` (type preservation). Those are in the GCP paper. The report covers the language design and surface syntax; it cites GCP for any formal claim.

The report does **not** carry the VirtualSet abstraction, the GCPToSQL interpreter, the agent loop, or any application benchmark. Those are in the VirtualSet paper. The report stops at the language level; applications are downstream.

## §1 Chapter Structure

| § | Chapter | Target length | Main source |
|---|---|---|---|
| 1 | Introduction | ~1000 words / ~2 pages | `OUTLINE.md` §0 + `thesis/chapters/03-outline-oem.md` §3.1 |
| 2 | Lexical Structure | ~500 words / ~1 page | `thesis/appendix/B-grammar.md` §B.1 |
| 3 | Type System Surface | ~1500 words / ~2.5 pages | `thesis/appendix/B-grammar.md` §B.5 + `thesis/chapters/03-outline-oem.md` §3.3.4 |
| 4 | Expressions and Patterns | ~1500 words / ~2.5 pages | `thesis/appendix/B-grammar.md` §B.6–B.8 + `thesis/chapters/03-outline-oem.md` §3.2 |
| 5 | Declarations | ~1500 words / ~2.5 pages | `thesis/appendix/B-grammar.md` §B.4 + `thesis/chapters/03-outline-oem.md` §3.3.5 record extension |
| 6 | Modules | ~800 words / ~1.5 pages | `thesis/appendix/B-grammar.md` §B.3 |
| 7 | Outline as a Language for Ontology Programmes | ~2000 words / ~3.5 pages | `thesis/chapters/03-outline-oem.md` §3.1 + `thesis/chapters/05-virtualset-ontology.md` ontology mode |
| 8 | Operational Semantics (Sketch) | ~800 words / ~1.5 pages | `thesis/chapters/03-outline-oem.md` §3.5 |
| 9 | EBNF Grammar (Appendix A) | ~1500 words / ~3 pages | `thesis/appendix/B-grammar.md` complete EBNF |
| 10 | Worked Examples (Appendix B) | ~1500 words / ~3 pages | `thesis/appendix/C-virtualset-cases.md` selections + `thesis/chapters/03-outline-oem.md` §3.4 worked examples |

**Total ~12 600 words / ~22-25 pages arXiv tech report format.**

## §2 Scope Boundary

### In scope

- Outline lexical and syntactic structure
- Surface type system (the *language-level* description of types, before GCP inference)
- Expression and pattern grammar
- Declaration forms (variable, outline / type, function, record extension)
- Module structure and import / export
- The ontology-as-program-text design (entity / relation / field / action / effect / event / reconcile in one syntax)
- Operational semantics at a sketch level (evaluation rules; not formal proof)
- Complete EBNF grammar
- Worked examples covering each declaration form and the seven ontology technical environments

### Out of scope (treated elsewhere)

- **OEM derivation system, transitivity, open extensibility, formal proofs** → GCP paper [@dli-paper] §3
- **GCP four-dimensional constraint model, convergence, soundness** → GCP paper [@dli-paper] §4
- **future `this` typing rule, preservation theorem, chain corollary** → GCP paper [@dli-paper] §5
- **P1/P2/P3 substrate-requirements paradigm** → GCP paper [@dli-paper] §6
- **VirtualSet abstraction, GCPToSQL, agent loop, evaluation** → VirtualSet paper
- **Python `py2asf` translator** → GCP-Python paper [@gcp-python-cgo]
- **Implementation details of the Outline parser / interpreter / runtime** → open-source artefact [@outlinerepo]

### Why a tech report and not a paper

Outline is not a *contribution* in the academic-paper sense. It is the *engineered language artefact* in which GCP is formalised and instantiated. Treating it as a paper would either inflate it with formal results that belong to the GCP paper or hollow it out into an artefact description with no thesis. The arXiv tech-report format is appropriate: it gives the language a citable, immutable document without requiring the format of a research contribution.

## §3 Writing Conventions

- **Cite, do not reprove.** Any formal claim about types, inference, or preservation cites the GCP paper. No theorem is restated here.
- **Grammar in EBNF.** The EBNF dialect uses `|` (choice), `?` (optional), `*` (zero-or-more), `+` (one-or-more), `(...)` (grouping), single-quoted terminals (`'let'`), underscore-prefixed lexical tokens (`_ID_`, `_STRING_`).
- **Examples in actual Outline syntax.** Every declaration form has at least one runnable example.
- **No empirical claims.** No benchmark, accuracy figure, or latency measurement. Cite the VirtualSet paper, GCP-Python paper, or GCP paper for these.

## §4 Open Questions (待 review)

1. **Final coverage of operational semantics (§8)** — full small-step rules vs sketch-level evaluation rules. Currently planned at sketch level (the GCP paper does not depend on full operational semantics; engineering implementation is in the artefact). Could be expanded if reviewers find the sketch too thin.
2. **Whether to include CHANGELOG / version compatibility section.** The Outline language has evolved; future arXiv revisions may need a change log. For v1, we omit it and rely on arXiv version pinning.
3. **Worked examples ordering and coverage.** Currently planned to cover each of the seven ontology technical environments with one example each. Could be reorganised by use case (NL-to-SQL example, decision example, etc.) if pedagogically clearer.

## §5 Drafting Order

1. **`OUTLINE.md`** (this file) + **`SOURCES.md`** + **`README.md`** — meta first
2. **§9 EBNF Grammar (Appendix A)** — anchor the grammar before describing it; ~1500 words from `thesis/appendix/B-grammar.md`
3. **§1 Introduction** — language design motivation; ~1000 words
4. **§2 Lexical** + **§3 Types** + **§4 Expressions** + **§5 Declarations** + **§6 Modules** — core language reference; ~6300 words total
5. **§7 Ontology Environments** — the seven-environment unified design; ~2000 words
6. **§8 Operational Semantics (sketch)** — ~800 words
7. **§10 Worked Examples (Appendix B)** — ~1500 words
8. **`QUALITY-ASSESSMENT.md`** + **`OUTLINE-SESSION-HANDOFF.md`** — meta last
