# Outline Language Reference (Tech Report)

> **Status**: ✅ v0.2 main body complete — 2026-05-29 (rewrite based on actual implementation; supersedes v0.1)
> **Document type**: arXiv tech report (not a peer-reviewed paper)
> **Publication target**: arXiv preprint, primary cs.PL / secondary cs.SE; pinned at immutable version
> **Authority basis**: Every code block and language claim is verifiable against `/Users/imac/Documents/code/github/outline/` — lexer, parser, stdlib, and user-facing docs
> **Related**: sibling GCP paper [`../dli/`](../dli/) + sibling VirtualSet paper [`../virtualset/`](../virtualset/)

---

## What This Is

This is a **language reference** for **Outline** — the typed dynamic language in which GCP is formalised and instantiated, and on which the VirtualSet system for type-substrate-guarded NL-to-SQL generation is built.

The report is published as an **arXiv tech report**, not as a peer-reviewed paper, because Outline as a language artefact is not an academic contribution in itself — the contributions live in the sibling papers. The tech report's purpose is to provide a **citable, immutable language definition** that the sibling papers can stably reference.

## Scope Boundary

| Content type | Location |
|---|---|
| Outline lexical / syntax / surface types / declarations / modules / examples | **This tech report** |
| OEM derivation rules, GCP four-dim model, future `this` rule, P1/P2/P3 paradigm, formal proofs | GCP paper [`../dli/`](../dli/) |
| VirtualSet abstraction, GCPToSQL, agent loop, NL-to-SQL benchmarks | VirtualSet paper [`../virtualset/`](../virtualset/) |
| Python AOT compilation | GCP-Python paper (software journal submission) |
| Outline parser / interpreter / runtime implementation | Open-source artefact ([cited as `@outlinerepo`]) |

---

## Work Products (2026-05-29 drafting session)

### Meta documents

- ✅ [`OUTLINE.md`](OUTLINE.md) — 10-chapter outline + chapter target lengths + drafting order
- ✅ [`SOURCES.md`](SOURCES.md) — chapter-level source mapping + Document-Type Boundary
- ✅ [`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md) — quality assessment + finalize path (3-5 days)
- ✅ [`OUTLINE-SESSION-HANDOFF.md`](OUTLINE-SESSION-HANDOFF.md) — independent session handoff prompt for polish + arXiv submission

### Main body (v0.2 — rewritten from actual implementation)

- ✅ [`00-preface.md`](00-preface.md) — Preface
- ✅ [`01-intro.md`](01-intro.md) — §1 Introduction (Outline's design: zero annotations, structural typing, future-`this`)
- ✅ [`02-lexical.md`](02-lexical.md) — §2 Lexical Structure (per `outlineLexer.gm`)
- ✅ [`03-types.md`](03-types.md) — §3 Type System Surface (per parser type rules + docs)
- ✅ [`04-expressions.md`](04-expressions.md) — §4 Expressions and Patterns (`if (...)` form, `match { -> }`, `&&`/`||`, async/await, plugins)
- ✅ [`05-declarations.md`](05-declarations.md) — §5 Declarations (`let`/`var`/`outline`/`fn`, record extension with default/override/overload)
- ✅ [`06-modules.md`](06-modules.md) — §6 Modules (`module`, import without braces, lazy symbols)
- ✅ [`07-ontology.md`](07-ontology.md) — §7 Outline as a Language for Ontology Programmes (uses ordinary constructs; **no `@effect/@event/@reconcile`** — those don't exist in the language)
- ✅ [`08-semantics.md`](08-semantics.md) — §8 Operational Semantics: the parse/infer/interpret pipeline
- ✅ [`09-grammar.md`](09-grameer.md) — Appendix A: EBNF Grammar (transcribed from `outlineParser.gm`)
- ✅ [`10-examples.md`](10-examples.md) — Appendix B: Worked Examples (every block from canonical sources)
- ✅ [`KNOWN-DEVIATIONS.md`](KNOWN-DEVIATIONS.md) — audit log: v0.1 errors corrected in v0.2; outstanding lower-priority items for polish session

**Total ~13 000 words / ~22-25 pages arXiv tech report format**

---

## Status

- [x] Meta documents (OUTLINE / SOURCES / QUALITY-ASSESSMENT / HANDOFF / **KNOWN-DEVIATIONS**)
- [x] **Main body v0.2** (rewritten 2026-05-29 from actual implementation sources, superseding v0.1)
- [ ] Resolve `KNOWN-DEVIATIONS.md` §3 outstanding items (`sync`, `baseNode`, `macro`, `&&&`, `with`, `...` rest pattern) — read full lexer/parser and test code
- [ ] refs.bib (next session)
- [ ] EBNF mechanical verification line-by-line against full `outlineParser.gm` (next session)
- [ ] v0.2 → v1.0 polish (next session)
- [ ] Compile every code block through actual Outline parser (acceptance criterion)
- [ ] arXiv submission (next session)
- [ ] Notify GCP / VirtualSet sessions with immutable arXiv ID for pinning

---

## Finalize Path

| Step | Effort | Done by |
|---|---|---|
| refs.bib integration | ~1 day | next session |
| Cross-reference audit | ~half day | next session |
| EBNF mechanical verification | ~half day | next session |
| Polish | ~1 day | next session |
| arXiv submission | ~1-2 days | next session |
| **Total** | **~3-5 days** | |

After arXiv submission:
1. Update `../dli/SOURCES.md` to pin the immutable Outline arXiv ID
2. Update `../virtualset/SOURCES.md` to pin the immutable Outline arXiv ID
3. Both sibling papers can finalize their citations

---

## Sequencing with GCP / VirtualSet Papers

```
Outline tech report → arXiv (immutable v1)
            ↓
    cited as @outlinerepo by:
            ↓
GCP paper → arXiv (immutable v1)
            ↓
    cited as @dli-paper by:
            ↓
VirtualSet paper → Information Systems / CCF-B systems venue
```

The Outline tech report is the **first to arXiv** (no peer review delay), unblocking the GCP paper, which in turn unblocks the VirtualSet paper.

**Citation contract with VirtualSet**: see [`VIRTUALSET-INTERFACE.md`](VIRTUALSET-INTERFACE.md)
(and the canonical copy [`../dli/VIRTUALSET-INTERFACE.md`](../dli/VIRTUALSET-INTERFACE.md)).

---

## Quick Reference

For a reader new to this directory:

- **What is Outline?** A typed dynamic language designed for ontology-as-program-text expression. See [`01-intro.md`](01-intro.md).
- **What does the language look like?** See [`02-lexical.md`](02-lexical.md) → [`03-types.md`](03-types.md) → [`04-expressions.md`](04-expressions.md).
- **What is the design payoff?** Seven ontology technical environments share one syntax. See [`07-ontology.md`](07-ontology.md).
- **EBNF Grammar?** See [`09-grammar.md`](09-grammar.md).
- **Worked examples?** See [`10-examples.md`](10-examples.md).
- **Quality assessment & next steps?** See [`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md).
- **For independent session handoff?** See [`OUTLINE-SESSION-HANDOFF.md`](OUTLINE-SESSION-HANDOFF.md).
