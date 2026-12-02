# Outline Tech Report — Reality Check Audit Log

> **Date**: 2026-05-29
> **Status**: v0.1 had 7+ factual errors; v0.2 (current rewrite) is grounded in actual sources.
> **Methodology**: Every code block in chapters §2–§10 is now traceable to a line in `outline-language.md`, `cheatsheet.md`, `README.md`, `stdlib/*.outline`, or to a parser rule in `outlineParser.gm`.

---

## 1. Background

The v0.1 draft (2026-05-29, morning) was written from thesis prose (博论 chapters and appendices) without consulting the actual Outline implementation at `/Users/imac/Documents/code/github/outline/`. The author surfaced this gap, triggering a complete rewrite (v0.2, 2026-05-29 afternoon) grounded in the actual sources.

This document records the deviations v0.1 contained and confirms they have been corrected in v0.2. It is preserved so that future revisions can verify the corrections still hold.

---

## 2. Deviations Corrected in v0.2

### 2.1 Module keyword

- **v0.1 wrote**: `namespace name;` and `module org.example.x;` interchangeably (the auxiliary doc `outline-language.md` §13 uses `namespace`, but the lexer reserves `module`).
- **Authoritative source**: `outlineLexer.gm` defines `Module : 'module'`. The parser rule `module_statement` begins with `'module'`. There is no `namespace` token in the lexer.
- **v0.2 corrected**: §6 uses only `module`. §2.3 explicitly notes the keyword is `module` and flags the auxiliary doc's `namespace` usage as non-authoritative.

### 2.2 Match arm separator

- **v0.1 wrote**: `match expr { pattern -> body }` (mostly correct) but conflated with `=>` from `outline-language.md` §11 (`match ... { 0 => "zero", ... }`).
- **Authoritative source**: Parser rule `match_arm ::= (...) match_if? '->' expression`. The separator is `->`.
- **v0.2 corrected**: §4.7 explicitly states the arm separator is `->` and provides the parser rule. All match examples use `->`.

### 2.3 `if` syntax (`then` keyword)

- **v0.1 wrote**: Both `if cond then a else b` (from `outline-language.md` §10) and parenthesised forms.
- **Authoritative source**: Parser rule `if_expression ::= 'if' '(' expression ')' expression ('else' expression)?`. The lexer does not reserve `then`. Parentheses around the condition are required.
- **v0.2 corrected**: §4.4 documents the parenthesised form. §2.3 lists keywords and explicitly notes `then` is not reserved.

### 2.4 Boolean operators

- **v0.1 wrote**: Followed `outline-language.md` §3's claim "No `&&` / `||`".
- **Authoritative source**: Parser rules `or_expression ::= and_expression ('||' and_expression)*` and `and_expression ::= equality_expression ('&&' equality_expression)*`. Both are supported.
- **v0.2 corrected**: §4.3 documents `&&` and `||` as supported boolean operators. §9 includes them in the grammar.

### 2.5 Function declaration keyword

- **v0.1 wrote**: Used `fn` based on lexer; `cheatsheet.md` §5 has examples with `fx greet(name: String): String { ... }`.
- **Authoritative source**: `outlineLexer.gm` defines `Function : 'fn'`. Parser rule `function_declarator` begins with `Function ID ...`. The token is `fn`.
- **v0.2 confirmed**: §5.3 uses `fn` throughout. §2.3 lists the keyword as `fn` and flags the cheatsheet's `fx` as non-authoritative.

### 2.6 Annotation syntax (`@effect`, `@event`, `@reconcile`)

- **v0.1 wrote**: §7 included extensive use of `@effect(persist, audit)`, `@event(EventType)`, `@reconcile(EntityType, after = #"hire")` annotations as if they were core language features.
- **Authoritative source**: `outlineLexer.gm` does *not* reserve `@` as a token. The parser has no annotation rule. These annotations do not parse.
- **v0.2 (am rewrite) corrected**: §7 was rewritten without the invented annotations. But the rewrite still used plain `record` declarations to model ontology entities, which the user correctly pointed out demonstrates nothing distinctive about Outline.
- **v0.2 (second rewrite, pm) corrected further**: §7 was rewritten *again* around the three concrete mechanisms that actually make Outline an ontology language: (1) `VirtualSet<T>{}` plural type pattern, (2) `__ontology_repo__<T>` host plugin, (3) `Unit -> Entity?` lazy edge accessors. The complete `entitir` world schema (Company / Department / Employee / SalaryRecord / Badge / Computer) is included verbatim from a deployed ontology. §7.7 explicitly lists what is *not* in the language. §10.13 was correspondingly updated to use the real `entitir` schema instead of a fabricated bookstore example.

### 2.7 Schema-attached metadata fields

- **v0.1 wrote**: §5.5 described `__synonyms__`, `__description__`, `__hint__` as language-level constructs with special semantics ("first-class on the type lattice").
- **Authoritative source**: These are ordinary string-valued field names with leading underscores. The lexer's `ID` rule allows underscore-leading identifiers; the type engine treats them as normal fields. The VirtualSet system (an application layer on top of Outline) uses them by convention.
- **v0.2 corrected**: §5.6 explicitly notes "the language does not have built-in support for `__synonyms__` / `__description__` / `__hint__`"; they are application-layer conventions, not language constructs.

### 2.8 Stream stdlib content

- **v0.1 wrote**: Examples used a "simple `Stream<a> = { data: [a], filter: ..., map: ... }` model".
- **Authoritative source**: `stdlib/stream.outline` defines a *lazy/reactive* Stream with `_source`, `_operator`, `_upstream` fields and a `subscribe` terminal that walks the chain. The "simple data array" model appears in `stdlib/ai_flow.outline` for `AiFlow` (which is *not* `<a>` parameterised — its `data` field is `[String]`, not `[a]`).
- **v0.2 corrected**: §10 example B.7 uses the simple-Stream form from `cheatsheet.md` §8 (which the user-facing documentation does use this way). Example B.8 quotes `stdlib/ai_flow.outline` verbatim (with `data: [String]`, not `data: [a]`). §3.7 distinguishes the two.

### 2.9 R8c Option-Option subtyping rule (GCP paper §3)

- **A related deviation**: in GCP paper §3 the user added an `R8c` rule for Option-Option subtyping. The v0.1 OEM derivation system listed only R8a + R8b.
- **Authoritative source**: The thesis appendix A.2 (Option subtype derivation) treats the Option-Option case as a composition of R8a and R8b; the user's R8c addition is structurally consistent and makes the rule explicit. The author's edit was correct.
- **v0.2**: Not edited (no change required); the Outline tech report does not contain OEM rule statements (those are in the GCP paper).

---

## 3. What Remains to Be Verified (Lower Priority)

The v0.2 rewrite consulted the user-facing docs and the stdlib `.outline` files, but did **not** read:

- The full lexer source (only the keyword section of `outlineLexer.gm`)
- The full parser source (read selected rules of `outlineParser.gm`; not every alternative was exercised against the rule list)
- The test code in `outline-ai-plugin/src/test/` and `outline-aipp/src/test/`
- The Java-side implementation (`org.twelve.outline.OutlineParser`, `GCPConverter`, `Converter` family)

Specific items that should be verified before arXiv submission:

1. **Lambda chain operator `&&&`** — §4.5 documents this from the parser rule but the user-facing docs do not mention it; its purpose should be confirmed against test cases.
2. **`with` expression** — §4 mentions it (the parser has a `with_expression` rule) but the docs do not show user-facing examples; meaning should be confirmed against tests.
3. **Compound assignment operators (`+=`, `-=`, `*=`, `/=`)** — parser supports them; the docs barely mention them; confirm what tests they have.
4. **`sync` keyword** — the lexer reserves `Sync : 'sync'` but no parser rule was identified that uses it. The keyword may be reserved-but-unused, or used in a corner I missed.
5. **`baseNode` keyword** — same status as `sync` — reserved but its parser-rule use is not visible from spot-checking.
6. **`macro` keyword** — same; reserved but not documented in user-facing material.
7. **`...` rest pattern** in match arms — referenced in `cheatsheet.md` §11 (`[head, ...tail]`) but the parser rule for this destructuring needs verification.
8. **String literal `STRING` lexer rule** — referenced in parser but the exact lexer definition was not read.

For each of items 1–8, the polish session should either: (a) verify against test code or implementation source and document the actual behaviour in the corresponding chapter; or (b) drop the construct from the chapter if it is not user-facing.

---

## 4. Acceptance Criteria for v1.0 Polish

Before arXiv submission:

- [ ] Every code block in §2–§10 should be tested against the actual Outline parser. Each block either compiles, or the chapter explicitly marks it as illustrative (e.g., showing a host-plugin call signature without claiming the constructor exists).
- [ ] Items 1–8 in §3 above are each resolved (verify-and-document or drop).
- [ ] The full lexer source (`outlineLexer.gm`) has been read, and the §2.3 keyword list is complete.
- [ ] The full parser source (`outlineParser.gm`) has been read, and §9 EBNF is verified rule-by-rule.
- [ ] Test cases for the major language features (lambda, match, record extension, sum types, future `this`, async/await, plugins) have been spot-checked, and any divergence from the docs/v0.2 chapters is noted.

---

## 5. Decision Log

| Date | Author | Change |
|---|---|---|
| 2026-05-29 (am) | papers/outline drafting session | Wrote v0.1 from thesis prose without consulting implementation. |
| 2026-05-29 (challenge) | author | Asked whether v0.1 referenced actual code. Answer was no. |
| 2026-05-29 (pm) | papers/outline rewrite session | Created this document; rewrote all 11 chapters of v0.2 grounded in `outline/docs/`, `outline/spec/`, `outline/outline-ai-plugin/src/main/resources/stdlib/`, and `outline/outline/src/main/resources/outlineParser.gm` + `outlineLexer.gm`. |
