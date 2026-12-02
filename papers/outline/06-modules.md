# 6. Modules

> **Authoritative sources**: `outlineParser.gm` rules `module_statement`, `import_statement`, `export_statement` + `outline/docs/outline-language.md` §13 + `outline/docs/cheatsheet.md` §12

Outline programmes are organised as **modules**. Each `.outline` file may declare a module name; modules may import names from other modules and export names for consumption.

## 6.1 Module Statement

The keyword is **`module`** (lexer token `Module`). Per parser rule `module_statement ::= 'module' module_path`:

```outline
module org.example.demo;

outline Person = { name: String, age: Int };
outline Employee = Person{ salary: Double };
```

The module name is a dot-separated path (`module_path ::= module_segment (Dot module_segment)*`); each segment is an `ID` or `Symbol` or the reserved word `outline`. The `module` statement, if present, must be the first non-comment statement in the file.

(Some auxiliary documents — notably `outline-language.md` §13 — use the word `namespace`. The authoritative keyword is `module`; the lexer does not reserve `namespace`.)

A file without a `module` statement is in the *anonymous* module, useful for scripts and one-off declarations.

## 6.2 Import Statement

Per parser rule `import_statement ::= 'import' ('*' | ((ID|Symbol) ('as' (ID|Symbol))? (',' (ID|Symbol) ('as' (ID|Symbol))? )*)) 'from' factor_expression ';'`:

```outline
import Person, greet from org.example.people;
import * from org.example.utils;
import VirtualSet as VS from org.example.platform;
import Employee, Department as Dept from org.example.ontology.hr;
```

Three import forms:

- **Selective**: `import a, b, c from m` — imports the named members only. Comma-separated; **no braces around the list**.
- **Wildcard**: `import * from m` — imports everything `m` exports.
- **Renamed**: `import x as y from m` — imports `x` and binds it as `y` locally.

The `from m` clause's `m` is a `factor_expression`, allowing computed module paths in tooling contexts (rarely used in regular code).

Mutual imports are legal — module A may import from B while B imports from A, provided the cross-reference does not create a value-initialisation cycle. The runtime's lazy-symbol mechanism resolves cross-module type and function references at module-loading time.

## 6.3 Export Statement

Per parser rule `export_statement ::= 'export' (ID|Symbol) ('as' (ID|Symbol))? (',' ...)* ';'`:

```outline
export Person, greet;
export Employee as Emp, Department;
```

Without an `export` statement, no names are visible to other modules. The `export` statement is typically placed at the end of the file.

Renaming on export is symmetric with renaming on import: the export declares the *outward* name, the import declares the *inward* name.

## 6.4 Inline Export Form

Per `outline-language.md` §13, names can also be exported inline by combining `export` with `let`:

```outline
export let PI = 3.14159;

namespace math;
export let E = 2.71828;
```

(Note: the `export let ...` form is documented in `outline-language.md`. The parser grammar does not show this as a separate rule, so the form may be a syntactic sugar handled at a higher layer. When in doubt, the `export name;` form at the end of the file is the universally supported syntax.)

## 6.5 Lazy Symbols and Forward References

Outline's name resolution permits *forward references*: a name in one module may reference a name in another module that has not yet been loaded, or a name in the same module declared later. The runtime mechanism is the **lazy symbol**:

```outline
module org.example.ontology.hr;

outline Employee = {
    name:       String,
    department: Department          -- forward reference; Department declared below
};

outline Department = { ... };       -- the actual declaration
```

When `Employee` is parsed, `Department` is not yet declared. The Outline runtime creates a lazy-symbol placeholder for `Department` and continues. When `Department` is subsequently declared, the placeholder resolves to the actual type.

Across modules, the same mechanism handles mutual recursion: modules `A` and `B` may reference each other, and the multi-module fixed-point algorithm (GCP's `inferModule` repeat-until-stable loop, [@dli-paper] §4.7) processes them in any order, re-running until all placeholders resolve and no inference state changes.

## 6.6 Module-Loading Lifecycle

For a multi-module program, the lifecycle is:

1. **Parse** — each file is parsed to an AST. Cross-module references become lazy-symbol placeholders.
2. **Module-name registration** — the runtime indexes modules by their declared `module_path`.
3. **Import resolution** — each import is matched to its source module.
4. **Multi-module fixed-point inference** — GCP runs `inferModule` on each module in turn, re-iterating until the inference state stabilises.
5. **Lazy-symbol resolution** — placeholders are bound to their concrete types.
6. **Export validation** — every name in an `export` clause must be a declared name.
7. **Ready to execute** — the program is fully type-resolved.

For the interactive REPL or the script-mode runner, the lifecycle proceeds incrementally; each top-level declaration triggers a localised version of steps 4–5.

The GCP API exposes three stages independently: `outline_parse` (syntax), `outline_infer` (types), and `outline_interpret` (runtime). Most real bugs surface at the `outline_infer` stage with a precise location, before any code runs.

## 6.7 Cyclic Dependencies

Outline permits cyclic *type-level* dependencies provided the cycle is resolvable through lazy symbols. Cyclic *value-level* initialisations (e.g., `let x = ... y ...` and `let y = ... x ...` where both right-hand sides need the other resolved before assignment) are not allowed and produce a runtime error.

The lazy-symbol mechanism's domain is types and forward function references; value initialisation must be acyclic.

## 6.8 Quickstart Example: Two Files

From `outline/docs/quickstart.md`, the multi-module example:

```java
// Java side: shared-ASF mode for multi-module parsing
ASF asf = new ASF();
OutlineParser parser = new OutlineParser(new GCPConverter(asf));

parser.parse("module math; let PI = 3.14;");
parser.parse("import PI from math; PI * 2");
```

Two modules share one ASF (Abstract Syntax Forest) so that the second's `import PI from math` resolves against the first's `module math`'s `PI` binding. In isolated mode (`new OutlineParser()`), each parse creates a fresh ASF and cross-module imports are not resolved.

## 6.9 Tooling Hooks

For host tooling (language servers, IDE integrations), the runtime exposes the module structure:

- The set of declared module names in the loaded ASF.
- The import graph (who imports from whom).
- Per-module's exported names with their inferred types.
- Per-module's declared names (for IDE indexing).

These are runtime-API features documented in the open-source artefact [@outlinerepo]; they are not user-visible language constructs.
