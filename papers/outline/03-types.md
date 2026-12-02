# 3. Type System Surface

> **Authoritative sources**: `outline/outline/src/main/resources/outlineParser.gm` (type-expression rules: `declared_outline`, `func_type`, `factor_type`, `adt_type`, `entity_type`, `array_type`, `map_type`, `tuple_type`, `nullable_suffix`, `reference_type`, `literal_type`) + `outline/docs/outline-language.md` §12, §16 + `outline/docs/cheatsheet.md` §7

This section describes the surface of Outline's type system — what types look like in source code and how they are written. The formal subtyping relation OEM, its derivation rules, and the open-extensibility property are in [@dli-paper] §3.

## 3.1 Primitive Types

The seven primitive type keywords reserved by the lexer:

```
Int      32/64-bit integer
Long     long integer (literal suffix L)
Float    floating-point (literal suffix f / F)
Double   double-precision floating-point (default for decimal-point literals)
Number   declared supertype of Int / Long / Float / Double
String   UTF-8 text
Unit     no meaningful value (return type for side-effect functions)
```

Two additional non-keyword primitives appear in the docs:

```
Bool     boolean type (true / false literals)
Nothing  bottom type (the type of null and diverging branches)
Any      top type (any value qualifies)
```

`Bool`, `Nothing`, and `Any` are recognised by the type engine even though they are not reserved as separate lexer tokens; `Bool` is inferred from `true`/`false` literals, `Nothing` from `null` and unreachable expressions, `Any` is the top of the lattice.

## 3.2 Records (Entities)

A record is a finite mapping from field names to values. Records are *structural*: their type is given by the field set, not by a declared name. From `cheatsheet.md` §3:

```outline
let p = { name = "Will", age = 10 };      -- Outline style (= form)
let q = { name:  "Will", age:  10 };       -- JS-style (: form, identical)

p.name                                      -- "Will"
p{ age = 11 }                               -- copy constructor; new record, same type
```

The `=` and `:` forms inside record literals are equivalent. The braces `{...}` are the record-literal syntax for values; the same brace syntax is used by `entity_type` in the type grammar for declaring record *types*.

A record's methods access the receiver via `this`:

```outline
let vec = {
  x = 3, y = 4,
  move_x = (dx: Int) -> this{ x = x + dx },
  len2   = () -> this.x * this.x + this.y * this.y
};
vec.move_x(1).len2();                       -- chain stays typed as vec's concrete type
```

The `this{...}` construction inside a method body is the *copy-with* form: it produces a new record carrying the receiver's concrete type, with the listed fields replaced. This is the value-level realisation of future `this` typing rule discussed in [@dli-paper] §5.

## 3.3 Named Type Declarations (`outline`)

The `outline` keyword introduces a named type. Per parser rule `outline_declarator`:

```outline
outline Person = { name: String, age: Int };          -- record / entity
outline Result = Ok | Err;                             -- sum (constant variants)
outline Box    = <a> { value: a };                     -- generic record
outline Shape  = Circle{r: Int} | Rect{w: Int, h: Int}; -- sum with per-variant structure
```

Multiple declarations may appear in one statement, separated by commas:

```outline
outline Currency = String, Amount = Double, Date = String;
```

## 3.4 Algebraic Data Types (Sum / Option)

Sum types use `|`:

```outline
outline Color  = Red | Green | Blue;                       -- constant variants
outline Status = Pending{name: String} | Approved{boss: String};  -- structural variants
```

Constant variants (`Red`, `Green`) are inhabited by themselves as values. Structural variants carry per-variant record structure. Per cheatsheet §7 *Structural ADTs*:

```outline
outline Status = Pending{name: String} | Approved{boss: String};

let a = Pending{name = "Will"};                   -- free literal (just a tagged record)
let s: Status = Pending{name = "Will"};            -- upcast at the binding site
let q = Status.Approved{boss = "Will"};            -- qualified upcast (eager check)

let show = x: Status -> match x {
  Pending {name as n}  -> n,
  Approved{boss as n}  -> n
};
```

Row polymorphism is the default: `Pending{name = "Will", extra = 42}` is still a `Status.Pending` because the variant's required fields are satisfied.

## 3.5 Function Types

Function types use `->`. Per parser rule `func_type : reference_type? non_func_type '->' declared_outline`:

```outline
Int -> String                  -- a unary function
Int -> Int -> Int              -- curried binary (right-associative)
(Int, String) -> Bool          -- tuple-parameter binary
<a, b> a -> b -> (a, b)        -- generic curried function with explicit type params
```

Generic type parameters in `<a, b>` are introduced by `reference_type`. Bounded generics are not currently surfaced in the user-facing syntax; type bounds are enforced by the inference engine through constraint propagation.

## 3.6 Collection Types

Three collection types, each with parser support:

```outline
[T]           -- Array of T            (parser rule: array_type ::= '[' declared_outline ']')
[K: V]        -- Dict (key: value)     (parser rule: map_type ::= '[' declared_outline ':' declared_outline ']')
(A, B)        -- Tuple                 (parser rule: tuple_type, requires ≥ 2 elements or trailing comma for the 1-tuple form)
```

The lexer disambiguates `[T]` (Array) from `[K: V]` (Dict) by the presence of the `:` inside.

Array literals:

```outline
let nums  = [1, 2, 3];                       -- inferred as [Int]
let names = ["Alice", "Bob"];                -- inferred as [String]
let empty: [Int] = [];                       -- empty array; annotation needed for inference
```

Dict literals:

```outline
let info = ["name": "Alice", "age": "30"];   -- inferred as [String: String]
info["name"]                                 -- "Alice"
```

Tuple literals:

```outline
let pt    = (10, 20);                        -- (Int, Int)
let pair  = ("Alice", 30);                   -- (String, Int)
pt.0                                         -- 10 (positional access; numeric .N)
```

## 3.7 The `this` and `This` Decorators

Two related forms govern receiver typing:

- **`this`** (lowercase, value-level keyword) — inside a record's method body, refers to the receiver value. The compiler binds `this`'s static type to the receiver's *concrete* type at the call site, not the record's declared type, enabling future-`this` chaining.
- **`This`** (capitalised, type-level keyword) — in declared types, stands for the receiver's type. Appears in field signatures like `(p: a -> Bool) -> this{data = ...}`; the implicit return type uses the receiver type.

In practice, the surface usually does not write `This` explicitly — methods whose body ends in `this{...}` have their return type computed by the inference engine as the receiver type. From `stdlib/ai_flow.outline`:

```outline
outline AiFlow = {
    model:    String,
    ask:      String -> AiResult,
    data:     [String],
    map:      (f: String -> String) -> this{ data = data.map(f) },
    filter:   (p: String -> Bool)   -> this{ data = data.filter(p) },
    prompt:   (r: String -> String) -> this{ data = data.map(r) },
    complete: () -> this{
        data = data
            .map(p -> ask(p))
            .filter(r -> match r { Ok{text} -> true, _ -> false })
            .map(r -> match r { Ok{text} -> text, _ -> "" })
    }
};
```

Each operator returns `this{...}`. When `AiFlow` is extended by a subtype, the inherited operators preserve the subtype's concrete type through the chain. The formal typing rule (T-ThisExtend) and the chain-wide preservation theorem are in [@dli-paper] §5.

## 3.8 Nullable Types

A trailing `?` marks a type as nullable. Per parser rule `nullable_suffix ::= '?'`:

```outline
let name: String? = null;                    -- String | Nothing
```

`null` has type `Nothing` and unifies with any nullable type. `Nothing` is the bottom of the lattice; expressions that diverge (e.g., unreachable match arms) also produce `Nothing`.

Pattern matching commonly destructures nullables:

```outline
let n = match name {
  null  -> "anonymous",
  s     -> s
};
```

## 3.9 Literal Types

A literal type is denoted by `#` followed by a literal value. From `stdlib/llm.outline`:

```outline
outline OpenAI = LLM{
    provider: #"openai",                     -- literal type; field is frozen to this string
    model:    String,
    api_key:  String,
    base_url: String
};
```

A field declared with a literal type (e.g., `provider: #"openai"`) accepts only that single value; reassignment to any other string is rejected by the type engine. Literal types are useful for variant tagging and constant fields. The parser rule is `literal_type ::= '#' literal | '#' Symbol`.

## 3.10 The Generic Reference Form

A type with parameters is written using angle brackets. Per parser rule `reference_type ::= 'fn'? '<' argument (',' argument)* '>'`:

```outline
outline Box = <a> { value: a };              -- declaration with type parameter

let b: Box<Int> = Box{ value = 42 };          -- instantiation
```

The same syntax declares parameters for both records and functions:

```outline
outline Pair = <A, B> { first: A, second: B };
let id = <a>(x: a) -> x;                     -- generic lambda
```

GCP infers most type-parameter instantiations by projecting stable definition-time templates against concrete arguments; explicit instantiation is rarely needed in practice.

## 3.11 The Type Lattice

The full type lattice `(𝕋, ≼)` and its OEM subtyping derivation system are in [@dli-paper] §3. For surface-language purposes, the key boundary clauses are:

- **`Any`** is the greatest element: every type is a subtype of `Any`.
- **`Nothing`** is the least element: `Nothing ≼ τ` for every `τ`. `null` inhabits `Nothing`.
- **`Number`** is the supertype of `Int`, `Long`, `Float`, `Double` (numeric promotion).
- **Records** have width subtyping: a record with more fields is a subtype of a record with fewer (compatible) fields.
- **Functions** are contravariant in the parameter position, covariant in the result.
- **Arrays and dicts** are covariant under the read-only premise.
- **Sum types**: `Option(τ_1, …, τ_n) ≼ σ` when every arm `τ_i ≼ σ`; conversely, `τ ≼ Option(σ_1, …, σ_n)` when some `τ ≼ σ_j`.

The formal eight-rule OEM derivation system and the bidirectional delegation protocol that implements it (engineering interface name `OEMCapable` with `tryIamYou` / `tryYouAreMe`) are in [@dli-paper] §3 and §3.3.
