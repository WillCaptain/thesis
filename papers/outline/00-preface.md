# Outline Language Reference

**A Type-Inferred, Expression-Oriented Dynamic Language**

## Preface

This is the language reference for **Outline** — a typed dynamic language whose type system is driven by **GCP (Generic Constraints Projection)**. Outline programmes carry no type annotations by default; the type engine reads how values are used and synthesises the types they must have. The language is expression-oriented (every construct produces a value), structurally typed (a record's type is its field shape, not a declared name), and supports a self-type chaining mechanism called *future `this`* that lets inherited methods follow their subtype through method chains.

Outline is the primary carrier language in which **GCP (Generic Constraints Projection)** [@dli-paper] is formalised and instantiated, and on which the **VirtualSet** system for type-substrate-guarded NL-to-SQL generation [@vsrepo] is implemented. Both sibling papers cite this report for the language they assume.

This report is published as an **arXiv tech report**, not as a peer-reviewed paper. Its purpose is to give Outline a citable, immutable surface definition. The formal results that justify Outline's type-system design — OEM as GCP's structural compatibility mechanism, GCP's four-dimensional inference, and the future-`this` projection extension's chain-wide preservation — are developed in the GCP paper [@dli-paper]. This report cites them but does not reproduce them.

The report describes Outline's lexical structure (§2), surface type system (§3), expressions and patterns (§4), declarations (§5), modules (§6), how ordinary Outline expresses ontology programmes without ontology-specific syntax (§7), and the runtime evaluation pipeline (§8). Appendix A is the complete EBNF grammar transcribed directly from the parser source. Appendix B contains worked examples drawn from the canonical Outline documentation and standard library.

**Version**: 0.2 (rewrite, 2026-05-29) — replaces an earlier draft that was written from thesis prose without consulting the implementation. This version is grounded in the actual lexer (`outlineLexer.gm`), parser (`outlineParser.gm`), standard library (`outline-ai-plugin/src/main/resources/stdlib/*.outline`), and the user-facing documentation.

**Format**: arXiv preprint, to be pinned at an immutable version for stable citation.

**License**: open source; see [@outlinerepo] for the implementation artefact.

## Keywords

programming language reference · type inference · structural typing · zero-annotation · expression-oriented language · row polymorphism · self-type chaining · sum types · ADT · embeddable language
