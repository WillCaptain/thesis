# 1. Introduction

> **Authoritative sources**: `outline/README.md` (language pitch) + `outline/docs/outline-language.md` §0 + `outline/docs/cheatsheet.md` (one-page reference) + `outline/spec/architecture.md` (module-architecture spec)

## 1.1 What Outline Is

**Outline is a type-inferred, expression-oriented dynamic language whose type system is driven by GCP (Generic Constraints Projection).** The most distinctive design choice is that programmes are written with *no type annotations*; the compiler synthesises types from how values are used, not how they are declared. From `outline/README.md`:

```outline
let full_name = p -> p.given + " " + p.surname;
--                  ^^^^^^^  ^^^^^^^^^
-- GCP reads the two field accesses and synthesises:
--   p : { given: String, surname: String }
full_name({ given = "Alice", surname = "Smith", age = 30 });
-- extras ok (row polymorphism)
```

Every Outline programme is a sequence of statements; the value of the programme is the last evaluated expression. The runtime exposes the language as three pipeline stages — `outline_parse`, `outline_infer`, `outline_interpret` — each independently callable via the host SDK.

## 1.2 Purpose of This Report

This report defines Outline at a level of detail sufficient for two purposes:

1. **As a citable, immutable language definition for sibling papers.** The GCP paper [@dli-paper] formalises GCP and its OEM structural-compatibility mechanism and future-`this` projection extension on Outline as primary carrier; the VirtualSet paper [@vsrepo] builds a system on top. Both cite this report for the language they assume.
2. **As an orientation document for readers new to Outline.** A reader unfamiliar with the language can consult §2–§10 to learn the syntax, types, expressions, declarations, modules, and worked examples, without committing to reading the implementation source.

The report is published as an arXiv tech report, not as a peer-reviewed paper. It does not introduce new research results. The formal results about Outline's type system live in the GCP paper; this report describes the language artefact that those results are stated over.

## 1.3 Design Philosophy

Three commitments distinguish Outline from comparable dynamic and gradually-typed languages:

**(1) Zero annotations as the default.** Type annotations are treated as constraints, not declarations. A binding like `let n = read()` is fully typed by GCP without writing any type. A binding `let n: Int = read()` adds a constraint: a downstream use of `n` that violates `Int` raises an inference error at the use site, not at the binding site.

**(2) Structural typing throughout.** A record's type is its field set, not its declared name. A record `{name = "Alice", age = 30}` automatically structurally matches any record type whose required fields are a subset of its field set — row polymorphism is the default, not an opt-in. Sum-type variants follow the same logic: a variant tagged `Pending{name = "Will"}` belongs to any sum that has a `Pending` variant requiring (at least) `name: String`.

**(3) `this` is the receiver, not the definer.** Inside a record method, `this` is bound at call time to the receiver's *concrete* value (not the declaring record's type). Combined with the copy-with form `this{f = v}`, this gives methods that "follow" subtypes: an inherited method called on an extended record returns a value of the extended type, not the base. This is GCP's future-`this` projection extension, formalised as a typing rule in the GCP paper [@dli-paper] §5.

## 1.4 A Short Worked Example

From `outline/README.md` (60-second tour):

```outline
-- 1. Bindings — let is immutable, var is mutable
let x = 42;                          -- Int
var n = 0; n = n + 1;

-- 2. Functions are expressions, curried by default
let add = x -> y -> x + y;
let add5 = add(5);                   -- partial application

-- 3. Records are structural; methods see themselves via `this`
let person = {
    name  = "Alice",
    age   = 30,
    greet = () -> "Hi, I'm " + this.name
};

-- 4. `if` and `match` are expressions that return a value
let label = if (person.age >= 18) "adult" else "minor";
let kind  = match person {
    { name = "root" }        -> "admin",
    { age = a } if a >= 18   -> "adult",
    _                        -> "other"
};

-- 5. Named types only when you want to name them
outline Shape = Circle{ r: Int } | Rect{ w: Int, h: Int } | Dot;

let area = s -> match s {
    Circle{ r }     -> r * r,
    Rect{ w, h }    -> w * h,
    Dot             -> 0
};
```

Five constructs in twenty-odd lines: bindings, lambdas, records with methods, conditional and `match` expressions, and a sum-type declaration. Every construct is documented in §3–§5 below.

## 1.5 What This Report Covers

§2 covers lexical structure: tokens, keywords, comments. §3 covers the surface type system: primitives, records, sum types, function types, generics, and the lattice's boundary clauses. §4 covers expressions and patterns: blocks, conditionals, lambdas, match expressions, member access, `is`/`as`, async/await, host plugins. §5 covers declarations: `let` / `var` / `outline` / `fn`. §6 covers modules: `module` declaration, imports, exports, the lazy-symbol mechanism. §7 discusses how ordinary Outline constructs combine to express ontology programmes — entities, relations, operations — without any ontology-specific syntax. §8 sketches operational semantics (parse / infer / interpret pipeline). Appendix A (§9) is the complete EBNF grammar transcribed from the parser source. Appendix B (§10) gives worked examples drawn from the canonical sources.

## 1.6 What This Report Does Not Cover

- **Formal type-system results.** OEM derivation rules, the proof of transitivity and open extensibility, the GCP four-dimensional constraint model, the convergence and soundness theorems, the future `this` typing rule and its preservation theorem, and the P1/P2/P3 substrate-requirements paradigm are all in the GCP paper [@dli-paper]. This report cites those results where relevant but does not reproduce them.
- **System-level applications.** The VirtualSet abstraction, the GCPToSQL dual-path interpreter, the LLM agent loop, and the deployment-layer accuracy lifters are all in the VirtualSet paper [@vsrepo]. Outline as a language enables these systems but does not define them.
- **Python AOT integration.** Outline's bridge to Python ahead-of-time compilation (via the `py2asf` translator and `mypyc` compilation) is treated in a separate paper (GCP-Python). This report describes only Outline as a host language.
- **Implementation internals.** The parser pipeline, AST representation, GCP type-engine internals, interpreter execution model, garbage collection, and host-plugin registration are all in the open-source artefact [@outlinerepo]. This report defines the language at the surface; the implementation is documented separately.

A reader looking for any of the above should consult the cited document.

## 1.7 Status of Outline

Outline is the primary carrier language for GCP and the VirtualSet ontology-query system. Both are production-use components of the `entitir` / `world-one` ontology stack, but the language itself is general-purpose and embeddable; it has been used for scripting, query DSLs, and as the substrate for the LLM-driven analytics pipeline described in [@vsrepo].

The language is open-source; the implementation is at [@outlinerepo]. The interactive playground at `https://12th.ai/playground/outline` ships 35+ lessons, including a "Unique Features" chapter that demonstrates the distinctive design choices listed in §1.3.
