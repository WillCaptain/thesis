# Handoff Prompt: Outline Tech Report Polish & arXiv Submission Session

> **Target session**: papers-outline session (independent, starts from this prompt)
> **Source session**: papers-outline drafting session (closed 2026-05-29)
> **Date**: 2026-05-29
> **Task overview**: Outline tech report v0.1 is complete (~14 000 words / ~22-25 pages); this session does refs.bib + cross-reference audit + light polish + arXiv submission. **Estimated effort: 3-5 days**.

---

## One-line Task

Polish the v0.1 Outline tech report into a v1.0 arXiv-ready submission. The core work is **(1) fill ~30 `@citation` placeholders into refs.bib**, **(2) verify all internal § cross-references resolve**, **(3) light editing for arXiv style**, and **(4) submit to arXiv** in category cs.PL primary, cs.SE secondary. Once arXiv assigns an immutable ID, update both sibling papers (DLI / VirtualSet) to pin that ID in place of `@outlinerepo`.

---

## Required Reading (in order)

Read these four anchor documents in order to build complete context:

1. **[`README.md`](README.md)** — project overview + state tracker + product files
2. **[`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md)** — honest quality assessment + remaining-work checklist + sequencing with DLI / VirtualSet
3. **[`SOURCES.md`](SOURCES.md)** — chapter-level source mapping + Document-Type Boundary
4. **[`OUTLINE.md`](OUTLINE.md)** — chapter-by-chapter design with target lengths

These four are enough. Other anchor documents (individual chapter `.md` files) can be read on demand.

---

## Current State

### Completed (v0.1 draft, 2026-05-29)

| Section | File | Length |
|---|---|---|
| Preface | `00-preface.md` | ~200 words |
| §1 Introduction | `01-intro.md` | ~1100 words |
| §2 Lexical Structure | `02-lexical.md` | ~700 words |
| §3 Type System Surface | `03-types.md` | ~1400 words |
| §4 Expressions and Patterns | `04-expressions.md` | ~1500 words |
| §5 Declarations | `05-declarations.md` | ~1500 words |
| §6 Modules | `06-modules.md` | ~900 words |
| §7 Ontology-as-Program-Text | `07-ontology.md` | ~2200 words |
| §8 Operational Semantics (sketch) | `08-semantics.md` | ~900 words |
| Appendix A: EBNF Grammar | `09-grammar.md` | ~1600 words |
| Appendix B: Worked Examples | `10-examples.md` | ~1700 words |
| **Total** | | **~14 000 words / ~22-25 pages arXiv format** |

### Done framing decisions (do not revisit)

- **Tech report, not paper** — by design; do not inflate to paper status
- **Outline as carrier; theory in the GCP paper, applications in VirtualSet** — boundary commitment
- **Operational semantics sketch level only** — formal semantics deferred to artefact
- **Seven ontology technical environments** — the single substantive original content (§7)
- **EBNF mechanical-translation-faithful to thesis Appendix B** — engineering reference

---

## Remaining Work (in priority order)

### Priority 0 (CRITICAL): Reality Check Against Actual Implementation

⚠️ **This is non-negotiable. The v0.1 draft was written from thesis prose without consulting the actual Outline implementation. Known deviations are recorded in [`KNOWN-DEVIATIONS.md`](KNOWN-DEVIATIONS.md). The polish session must do the reality check before any other polish task.**

**Steps:**

1. **Read** `/Users/imac/Documents/code/github/outline/docs/outline-language.md` end to end
2. **Read** `/Users/imac/Documents/code/github/outline/docs/cheatsheet.md`
3. **Read** `/Users/imac/Documents/code/github/outline/spec/*.md`
4. **Spot-check** real `.outline` files in `outline-ai-plugin/src/main/resources/stdlib/`
5. **Spot-check** real test code in `outline-ai-plugin/src/test/` and `outline-aipp/src/test/`
6. **Extract** the authoritative keyword list from the lexer source
7. **Verify** the §9 Appendix A EBNF against the actual grammar file

**For each discrepancy found**, rewrite the v0.1 chapter to match the implementation. Known sections at high risk (in order):

- §6 Modules (`module` vs `namespace`, import syntax)
- §4.6 Pattern matching (`->` vs `=>` arm separator)
- §7 Ontology environments (annotation syntax `@effect`, `@event`, `@reconcile`)
- §10 Worked examples (every example must compile against the real parser)
- §5.4 Record extension and §4.5 `this{...}` copy-constructor (verify universal vs specialised forms)
- §2.3 Keywords (extract from lexer)

**Acceptance criterion for Priority 0**: every code block in the tech report parses on the actual Outline parser. If a code block does not parse, fix the code block or remove it.

Only after Priority 0 is complete do the remaining priorities proceed.

### Priority 1: refs.bib

**Goal**: All `@citation` placeholders resolve to real BibTeX entries.

**Steps**:

1. Extract: `grep -hoE '@[a-zA-Z0-9-]+' papers/outline/*.md | sort -u > citations_used.txt`
2. Expected citation keys to find or write entries for:
   - `@dli-paper` — sibling paper (placeholder until DLI arXiv finalises)
   - `@vsrepo` — VirtualSet paper / artefact (placeholder)
   - `@outlinerepo` — Outline implementation artefact (GitHub URL)
   - `@gcprepo` — GCP implementation artefact
   - `@entitirrepo` — Entitir platform artefact
   - `@gcp-python-cgo` — Python AOT paper (placeholder)
   - External: Google Scholar BibTeX for Pierce records, Cardelli bounded poly, Bierman TypeScript, Milner W, etc.
3. Output: `papers/outline/refs.bib`
4. Reuse: `../legacy/refs.bib` has 51 entries some of which are reusable

### Priority 2: Cross-reference audit

**Goal**: Every `§X.Y` reference resolves to a real section.

**Steps**:
1. `grep -hoE '§[0-9]+(\.[0-9]+)*' papers/outline/*.md | sort -u` — extract all section references
2. Verify each reference exists; mark broken ones as TODO
3. Fix or replace each TODO

Common bugs to watch for: §4.5 (this{...} construction) is referenced from §3, §5, §7 — verify it appears at §4.5 not §4.4.

### Priority 3: EBNF mechanical verification

**Goal**: Appendix A (§9) is faithful to `thesis/appendix/B-grammar.md` (the Chinese original).

**Steps**:
1. Read `../../thesis/appendix/B-grammar.md` line-by-line
2. Compare each rule in §9 of this report to the corresponding rule in `B-grammar.md`
3. Fix any translation errors (most likely targets: precedence rules, operator listings, lexical token character classes)

### Priority 4: Polish

**Goal**: Remove draft artefacts; consistent style.

**Tasks**:
- Remove all `> Status: DRAFT v0.1 ...` and `> Material source: ...` quote blocks from chapter tops (they are useful in development, not in final submission)
- Resolve any remaining `TODO` markers in the body
- Spell-check
- Verify no Chinese characters leak into the English document (run a regex check for `\p{Han}`)
- Light editing for clarity and tone (do not rewrite)

### Priority 5: arXiv submission

**Goal**: arXiv preprint with immutable version ID.

**Steps**:
1. Compile to PDF (preferred: LaTeX via Pandoc; alternative: direct markdown compile)
2. Write the arXiv abstract metadata (a 200-word abstract; can derive from `00-preface.md`)
3. arXiv submission categories:
   - Primary: **cs.PL** (Programming Languages)
   - Secondary: **cs.SE** (Software Engineering)
4. Submit; arXiv assigns an immutable ID (e.g., `arXiv:2606.XXXXX`)
5. **Notify the DLI and VirtualSet sessions immediately** by updating their `SOURCES.md` files with the immutable arXiv ID

---

## Acceptance Criteria

v1.0 complete when:

- [ ] All `@citation` placeholders in v0.1 chapters now resolve to entries in `refs.bib`
- [ ] All `§X.Y` cross-references resolve correctly
- [ ] EBNF §9 is verified faithful to `thesis/appendix/B-grammar.md`
- [ ] No `TODO` markers remain in the chapter bodies
- [ ] PDF compiles without errors at ~22-25 pages
- [ ] arXiv submission succeeds, immutable arXiv ID is assigned

---

## Do Not Do

- ❌ **Do not inflate the tech report to paper status** — it should remain a language reference, not a research paper
- ❌ **Do not add formal proofs** — those belong to the GCP paper
- ❌ **Do not add empirical claims** — no benchmarks, no accuracy figures
- ❌ **Do not expand operational semantics beyond sketch level** — §8 stays at its current depth
- ❌ **Do not compare to other languages** — that is in DLI §8 and VirtualSet §9
- ❌ **Do not restructure chapters** — the 10-chapter layout is committed
- ❌ **Do not delay arXiv submission to wait for DLI / VirtualSet** — Outline tech report is the *anchor* for those papers; submitting it first is the right sequence
- ❌ **Do not rewrite for "more academic" prose** — tech reports can be more direct than papers

---

## Important Principles

1. **Tech report serves citation purpose** — the audience is downstream papers and tool builders, not peer reviewers; structure for clarity, not for academic novelty
2. **Outline arXiv submission unblocks DLI / VirtualSet** — every day of delay here delays both downstream papers
3. **EBNF is the most reusable artefact in the report** — invest in its mechanical correctness
4. **§7 (ontology environments) is the substantive original content** — it justifies the report's existence as more than an artefact dump

---

## Related Documents (within thesis/papers/outline/)

- [`README.md`](README.md) — project overview + state tracker
- [`OUTLINE.md`](OUTLINE.md) — chapter design
- [`SOURCES.md`](SOURCES.md) — chapter-level source mapping
- [`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md) — quality assessment + finalize path
- `00-preface.md` to `10-examples.md` — v0.1 main body
- **`refs.bib`** — this session creates this file

## Related Documents (other directories)

- `../dli/` — sibling GCP paper (directory name retained for compatibility); cites Outline tech report; will be updated with immutable arXiv ID after submission
- `../virtualset/` — sibling VirtualSet paper; cites Outline tech report; same
- `../../thesis/appendix/B-grammar.md` — original Chinese EBNF source
- `../../thesis/chapters/03-outline-oem.md` — original Chinese language design narrative

---

## Decision Log

| Date | Author | Change |
|---|---|---|
| 2026-05-29 | papers/outline session × author | Initial draft. Outline tech report v0.1 complete; this prompt hands off to polish + arXiv submission session. Estimated effort: 3-5 days. |

Task ends here. Estimated finalize-path time: **3-5 days** (refs.bib 1 day + cross-ref audit 0.5 day + EBNF verify 0.5 day + polish 1 day + arXiv submission 1-2 days).
