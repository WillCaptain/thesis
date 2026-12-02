# 5. Declarations

> **Authoritative sources**: `outlineParser.gm` (rules `variable_declarator`, `outline_declarator`, `function_declarator`, `entity_field`, `extend_outline`) + `outline/docs/outline-language.md` §12 + `outline/docs/type-entity-extension.md` (record-extension rules)

Three declaration forms in Outline: variable declarations (`let` / `var`), type declarations (`outline`), and function declarations (`fn`). Plus the record-extension form used when an `outline` declaration extends another.

## 5.1 Variable Declarations

Per parser rule `variable_declarator ::= ('let'|'var') assignment (',' assignment)* ';'`:

```outline
let name = "Will";                          -- immutable, inferred String
let age: Int = 42;                          -- immutable, explicit type
var counter = 0;                            -- mutable
var x = 1, y = 2, z = 3;                    -- multi-binding in one declarator
```

The right-hand side of `=` is any expression. The type annotation `: Type` after the identifier is optional and acts as a *constraint*: it does not change the type of the right-hand side (GCP infers it independently), but it asserts compatibility, raising an inference error if downstream use violates it.

Destructuring is supported on both record and tuple sides:

```outline
let {name, age} = person;                  -- record destructure
let (first, second) = pair;                 -- tuple destructure
```

`var` allows re-assignment with `=`; compound assignment operators `+=`, `-=`, `*=`, `/=` are also supported (per `assignment` parser rule).

## 5.2 Type Declarations: `outline`

The `outline` keyword introduces a named type. Per parser rule `outline_declarator ::= 'outline' Symbol '=' extend_outline (',' Symbol '=' extend_outline)* ';'`:

```outline
outline Person = { name: String, age: Int };          -- entity (record type)
outline Color  = Red | Green | Blue;                   -- ADT with nullary variants
outline Shape  = Circle{r: Int} | Rect{w: Int, h: Int}; -- ADT with structural variants
outline Box    = <a> { value: a };                     -- generic entity
outline Pair   = <A, B> { first: A, second: B };       -- generic with multiple params
```

The right-hand side of `=` (parser non-terminal `extend_outline`) admits several shapes:

- A bare entity type `{...}` — a record declaration.
- An ADT type `A | B | C` — sum / union.
- A `reference_type '(' adt_type ')'` form — parameterised ADT.
- A symbol-with-tuple-variant — variant constructors with tuple payload.
- A `reference_type Symbol reference_call? entity_type?` form — **record extension** (see §5.4 below).

Multiple type declarations can appear comma-separated in one statement:

```outline
outline Currency = String, Amount = Double, Date = String;
```

## 5.3 Function Declarations: `fn`

Per parser rule `function_declarator ::= Function ID reference_type? function_args (':' non_func_type)? block ';'?`:

```outline
fn greet(name: String): String {
    "Hello, " + name
}

fn factorial(n: Int): Int {
    if (n <= 1) 1 else n * factorial(n - 1)
}

fn <a, b> map_array(xs: [a], f: a -> b): [b] {
    match xs {
        []                -> [],
        [head, ...tail]  -> [f(head)] + map_array(tail, f)
    }
}
```

Notes from the parser:

- The keyword is **`fn`** (token `Function`). Auxiliary documents that use `fx` are non-authoritative; the parser accepts `fn`.
- Generic type parameters appear in `< >` before the parameter list.
- The return type `: T` after the parameter list is optional; GCP infers it from the body when omitted.
- The body is a `block` (`{ ... }`); the last expression is the return value.
- The trailing `;` after the closing brace is optional.

A named function via `fn` is equivalent in semantics to a `let` binding of a lambda, but with two differences: (1) the body can recursively reference the function by name, and (2) the declaration is hoisted within its scope, so forward references inside the same module work.

## 5.4 Record Extension

The most powerful form of `outline_declarator` is the record-extension form. Per parser rule `extend_outline`'s `reference_type Symbol reference_call? entity_type?` alternative:

```outline
outline Employee = Person {            -- Employee extends Person
    salary: Double,
    hire_date: String
};
```

The resulting `Employee` type has all of `Person`'s fields plus the declared additions. Under OEM, `Employee ≼ Person`.

### Extension semantics for same-named fields

When a field in the extension has the same name as a field in the base, the merge rule is governed by `outline/docs/type-entity-extension.md`:

**Default narrowing** — the new field type must be a subtype of the old (`new is old`); the result type is the new one:

```outline
outline Person = { age: Number };
outline Student = Person{
    age: Int                          -- OK: Int is Number, result age: Int
};
outline Bad = Person{
    age: String                       -- ERROR: String is not Number
};
```

**`override` modifier** — bidirectional compatibility (`new is old` or `old is new`); the result is the new type. This allows *widening* an inherited field:

```outline
outline Narrow = { value: Int };
outline Wide = Narrow{
    override value: Number             -- OK: Int is Number; result value: Number
};
```

If neither direction holds, `override` is rejected (it is not a union; for unions use `overload`).

**`overload` modifier** — explicit merge into a polymorphic field. The merge rule:

```
new is old  → result is old
old is new  → result is new
otherwise   → result is Poly(old, new)
```

```outline
outline SymbolBase = { value: Source };
outline Either = SymbolBase{
    overload value: Map               -- result: Poly(Source, Map)
};
```

The choice of `default narrowing` vs `override` vs `overload` for same-named fields is what makes Outline's extension discipline structurally safe: a name collision must be explicitly classified by the developer, not silently folded.

## 5.5 Method Declarations Within Records

Methods on records are ordinary fields whose value is a lambda. Inside the lambda body, `this` refers to the receiver:

```outline
outline Counter = {
    count: Int,
    inc:   () -> this{ count = this.count + 1 },
    get:   () -> this.count
};

let c1 = Counter{ count = 0 };
let c2 = c1.inc().inc();              -- count = 2
c2.get();                              -- 2
```

The same modifiers (`override`, `overload`) apply when an extension redefines an inherited method.

## 5.6 Implicit Schema Conventions

The language **does not have built-in support** for the schema-attached-metadata fields `__synonyms__`, `__description__`, `__hint__` that some application-layer designs use. These are conventional field names declared by application code (notably the VirtualSet system, see [@vsrepo]), not Outline language constructs. The Outline language treats `__name__`-style identifiers as ordinary `ID` tokens; the `__hint__` field on an entity is a string-typed regular field, distinguished only by naming convention.

Similarly, the language has **no built-in `@effect`, `@event`, or `@reconcile` annotations**. The current `outlineLexer.gm` does not reserve `@` as a token; annotation-style syntax does not parse. Application frameworks built on Outline (such as Entitir's ontology platform) use library-level patterns — typed fields, registered event-handler functions, scheduled reconciliation jobs — to express these concepts.

This is a deliberate design point. The Outline language stays minimal; application-layer semantics (effects, events, ontology actions) live in the host platform, which uses the language as a typed substrate but does not extend its syntax.

## 5.7 Visibility

Outline does not have explicit `public` / `private` modifiers. Visibility is governed by the `export` statement (covered in §6): a name is visible to other modules only if it is exported.

## 5.8 Forward References

A declaration in one module may reference a name declared later in the same module or in an imported module that has not yet been resolved. The Outline runtime uses a *lazy-symbol* mechanism to resolve such forward references at module-loading time, potentially via multiple fixed-point iterations across modules.

This is what makes mutually recursive declarations work without explicit forward declarations:

```outline
outline Tree = Leaf | Node{ value: Int, left: Tree, right: Tree };
                              -- Tree's right-hand side references Tree itself; OK
```

The cross-module fixed-point algorithm and its convergence guarantee are in [@dli-paper] §4.7. From the Outline source-level perspective, the property visible to the programmer is that forward references "just work".
