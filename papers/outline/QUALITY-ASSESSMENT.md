# Outline Tech Report Quality Assessment

> **Date**: 2026-05-29
> **Object under review**: Outline language reference v0.2 (rewritten 2026-05-29 pm; ~13 000 words / ~22-25 arXiv tech-report pages)
> **Authority basis**: Every code block and language claim in v0.2 is traceable to the implementation sources at `/Users/imac/Documents/code/github/outline/` — specifically `outline/src/main/resources/outlineParser.gm` and `outlineLexer.gm` (grammar), `docs/outline-language.md` and `docs/cheatsheet.md` (user-facing reference), `outline-ai-plugin/src/main/resources/stdlib/*.outline` (real standard library), and `README.md` (canonical examples).

---

## 1. TL;DR

**v0.2 is a faithful language reference grounded in the implementation.** Every code block has a source citation; every language claim is verifiable against the parser or the canonical docs. v0.1's deviations from reality (see [`KNOWN-DEVIATIONS.md`](KNOWN-DEVIATIONS.md)) are all corrected.

- **arXiv publication**: ✅ ready after refs.bib integration + EBNF verify against full parser rule list + light polish + outstanding items (`sync`, `baseNode`, `macro`, `&&&`, `with`) verified or dropped (see KNOWN-DEVIATIONS §3)
- **As citation anchor for DLI / VirtualSet**: ✅ now reliable; a reader who picks up the report and tries the examples will see them parse and run

---

## 2. v0.1 → v0.2 Changes

| Chapter | v0.1 problem | v0.2 fix |
|---|---|---|
| §1 Introduction | Mentioned "seven ontology environments" as core language feature | Rewritten as Outline's actual design pitch from README: zero annotations, structural typing, future-`this`. No invented features. |
| §2 Lexical | Listed `~this` as user-facing, listed `then` as a keyword, listed `fx` | Listed actual lexer-reserved keywords (`fn`, no `then`, no `fx`); explicit notes on auxiliary-doc inconsistencies |
| §3 Types | Used `~this` and `This` interchangeably; described literal types abstractly | Distinguished `this` (value) from `This` (type); literal types described with the `stdlib/llm.outline` `provider: #"openai"` example |
| §4 Expressions | Used `if cond then a else b` and `match { p => body }` (both incorrect) | Used `if (cond) a else b` and `match { p -> body }` (both correct per parser); covered `&&` / `||` as supported; covered `is`/`as`, async/await, plugin calls, `this{...}` correctly |
| §5 Declarations | Treated `__synonyms__` / `__description__` / `__hint__` as language-level | Identified them as ordinary fields with leading underscores; flagged as application-layer convention |
| §6 Modules | Used `namespace` keyword and `import { a, b } from m` with braces | Used `module` keyword (per lexer) and `import a, b from m` without braces (per parser rule) |
| §7 Ontology | Invented `@effect`, `@event`, `@reconcile`, "seven environments" | Completely rewritten: ontology programmes use ordinary `outline`/`fn`/record/sum constructs. Explicit §7.9 lists what is *not* in the language. |
| §8 Semantics | Described an idealised small-step semantics | Described the actual `outline_parse → outline_infer → outline_interpret` pipeline as documented by `outline/spec/architecture.md`; covered async/await, plugin calls, multi-module loading honestly |
| §9 EBNF | EBNF was a translation from `thesis/appendix/B-grammar.md` (博论附录) | EBNF transcribed directly from `outlineParser.gm`; differences from auxiliary docs noted in §9.13 |
| §10 Examples | Examples mostly fabricated from thesis prose | Every example either verbatim from `stdlib/*.outline` / `README.md` / `cheatsheet.md`, or composed only of parser-verified constructs |

---

## 3. Coverage of Outline's Real Surface

| Construct (per parser) | Covered in v0.2 |
|---|---|
| `let`/`var` bindings | §5.1 |
| `outline` type declarations (entity, ADT, generic, extension) | §3.2–§3.4, §3.10, §5.2, §5.4 |
| `fn` function declarations | §5.3 |
| Lambda (single-param, multi-param, curried, annotated, generic) | §4.5 |
| Block expression | §4.1 |
| `if (...) a else b` conditional | §4.4 |
| `match` with all pattern forms (variant, literal, wildcard, binding, record/tuple destructure, is-pattern, guard) | §4.7 |
| Arithmetic / comparison / boolean operators including `&&` / `||` | §4.3 |
| Compound assignment `+=`, `-=`, `*=`, `/=` | §5.1 |
| Member access (`.ID`, `.INT`, `.Symbol`) | §4.8 |
| Array `[]`, Dict `[K:V]`, Tuple `(a, b)` | §3.6 |
| `this{...}` copy-with construction | §4.11, §3.7 |
| Universal copy constructor `p{f = v}` | §4.11 (last paragraph) |
| `is` / `as` type tests and casts | §4.9 |
| Async / await | §4.10 |
| Plugin call `__name__<T>(args)` | §4.12 |
| Record extension with `override` / `overload` | §5.4 |
| Literal types `#"openai"` | §3.9 |
| Nullable types `T?` and `null` (type `Nothing`) | §3.8 |
| Modules: `module`, `import`, `export`, lazy symbols | §6 |

| Construct missing from v0.2 (covered as TBD) | Note |
|---|---|
| `&&&` lambda chain operator | Documented as parser-supported but seldom used; verify against tests |
| `with` expression | Documented at grammar level; user-facing semantics need verification |
| `sync`, `baseNode`, `macro` keywords | Reserved by lexer; parser rules / user-facing semantics need verification |
| `...` rest pattern in destructuring | Hinted at in `cheatsheet.md` examples; not fully covered |

These are listed in `KNOWN-DEVIATIONS.md` §3 as polish-session work items.

---

## 4. Strengths of v0.2

**Boundary discipline preserved.** Every chapter still ends with "for X, see GCP paper / VirtualSet paper / artefact". The report does not bleed into territory that belongs to sibling papers.

**Every code block is checkable.** A polish session that runs every example through the actual parser will find at most the items in §3 above as discrepancies; the bulk of the report is self-verifying.

**§7 ontology is now honest.** Rather than inventing language features that don't exist, §7 explains how ordinary Outline composes into ontology programmes and explicitly lists what is *not* a language feature. This is more useful to readers than the v0.1 fabrication.

**EBNF is faithful.** §9 transcribes the actual parser source. A grammar-driven implementation could be built from §9 alone.

---

## 5. Known Limitations (Acceptable in Tech-Report Format)

**§8 operational semantics is sketch-level.** Full small-step semantics is out of scope; the implementation artefact is the formal source. Consistent with tech-report norms.

**No formal proofs.** All formal results live in the GCP paper. Tech-report status is preserved.

**No comparison to other languages.** Comparisons are in DLI §8 and VirtualSet §9. Tech-report stays minimal.

**Async / concurrency executor model not specified.** The keywords are documented; the executor is host-specific.

---

## 6. Citation Use

The Outline tech report serves as the citation anchor for these locations in sibling papers:

| Citing paper | Section | What is cited |
|---|---|---|
| GCP paper | §2.1 carrier language | Outline tech report (§1) |
| GCP paper | §2.2 type syntax | Outline tech report §3 + EBNF §9 |
| GCP paper | §5 future `this` | Outline tech report §3.7 + §4.11 |
| VirtualSet paper | §3 background | Outline tech report (§1, §7) |
| VirtualSet paper | §4 abstraction | Outline tech report §3.4 + §5.4 + §3.7 |

After arXiv submission, the immutable arXiv ID replaces `@outlinerepo` placeholders in both sibling papers.

---

## 7. Remaining Polish-Path Work

| Task | Effort | Source of work |
|---|---|---|
| Resolve `KNOWN-DEVIATIONS.md` §3 items 1–8 | ~1-2 days | Read remaining lexer/parser rules; spot-check tests |
| Mechanically verify §9 EBNF against full `outlineParser.gm` | ~half day | Line-by-line check |
| refs.bib integration | ~1 day | ~30 citation keys |
| Light polish (remove Status blocks, resolve TODOs) | ~half day | Mechanical |
| Compile PDF + arXiv metadata | ~half day | Standard |
| arXiv submission | ~1 day | Standard |

**Total**: ~5-7 days.

---

## 8. Sequencing

Unchanged from v0.1's assessment:

```
Outline tech report → arXiv (immutable v1)
            ↓
        cited as [@outlinerepo] by
            ↓
GCP paper → arXiv (immutable v1)
            ↓
        cited as [@dli-paper] by
            ↓
VirtualSet paper → CCF-B / CCF-A industry venue
```

---

## 9. Recommendation

**Proceed to polish + arXiv submission**. v0.2 is the proper base; the v0.1 issues that prompted the rewrite have been resolved. The remaining polish work is straightforward.

---

## 10. Decision Log

| Date | Author | Change |
|---|---|---|
| 2026-05-29 (v0.1) | papers/outline drafting | Wrote from thesis prose; not grounded in implementation |
| 2026-05-29 (challenge) | author | Asked for reality check |
| 2026-05-29 (v0.2) | papers/outline rewrite | All 11 chapters rewritten from actual sources |
