# 2. Lexical Structure

> **Authoritative source**: `outline/outline/src/main/resources/outlineLexer.gm` (the actual lexer grammar)
> **Verified against**: `outline/docs/outline-language.md` §1–§2, `outline/docs/cheatsheet.md` §2, `outline/docs/quickstart.md`

## 2.1 Tokens

Outline distinguishes **identifiers** (values, fields, parameters) from **symbols** (type names, ADT variant tags) by the first letter:

```
ID         ::= [a-z_] [A-Za-z0-9_]*       -- starts with lowercase or underscore
Symbol     ::= [A-Z]   [A-Za-z0-9_]*       -- starts with uppercase
INT        ::= '0' | [1-9] [0-9_]*
LONG_LIT   ::= INT [lL]
```

(The lexer's `ID` rule explicitly allows leading underscores; identifiers like `__llm__` and `__sqlite__` are ordinary IDs that the runtime dispatches to host plugins, see §7.)

Numeric literals carry suffixes (`L` for Long, `f` for Float) and accept underscore digit separators (`1_000_000`). Floating-point literals use a decimal point (e.g., `3.14`, `1.0e10`).

String literals are double-quoted (`"hello"`) and support standard escape sequences.

## 2.2 Comments

Single-line (`// ...`) and multi-line (`/* ... */`) comments are both routed to the lexer's HIDDEN channel and do not participate in parsing.

## 2.3 Keywords

The complete reserved keyword list, extracted from `outlineLexer.gm`:

```
let     var     override   overload   this    ~this   This
return  fn      null       module     import  export  from
is      as      baseNode   if         else    sync    with
match   async   await      outline    macro
```

Reserved type-name keywords:

```
String  Number  Int   Long   Float   Double   Unit
```

Boolean and unit literals:

```
true    false
```

Punctuation tokens of note: `->` (lambda arrow), `?` (nullable suffix), `??` (the type placeholder), `#` (literal-type prefix), `&&&` (lambda chain operator), `...` (rest/range pattern), `.` (member access).

Notes on commonly-asked points:

- **`then` is not a keyword.** The `if` expression syntax is `if (cond) thenExpr else elseExpr` (parentheses around the condition; no `then`). Documentation that shows `if cond then a else b` is describing intent, not the current parser. The authoritative form is in §4 below.
- **`fn`, not `fx`.** The lexer reserves `fn` (token `Function`); some auxiliary documents use `fx` informally. The parser accepts `fn`.
- **`module`, not `namespace`.** The lexer reserves `module`; the parser's `module_statement` rule begins with `'module'`. Some auxiliary documents use `namespace`; the authoritative form is `module`.
- **`~this` is a separate keyword.** Distinct from `this`; documented at the host-plugin level as a destructor-pattern marker. The user-facing language usually only needs `this`.
- **`baseNode`** (token `Base`) is reserved for compiler-internal use.
- **`This`** (capitalised) is the *type form* of `this` — appears in declared types like `(a -> b) -> This`. See §3.7.
- **`macro`** is reserved but does not yet have a stable user-facing surface; treat as unavailable.

## 2.4 The Case-Distinction Rule

The case-distinction (lowercase = value, uppercase = type or variant) is enforced at the lexical layer: token `ID` is restricted to lowercase-starting identifiers, token `Symbol` to uppercase-starting. The parser dispatches different productions for each, so `foo.bar` (member access on a value) and `Foo.Bar` (qualified type / variant reference) are distinguished without ambiguity.

This rule has practical consequences a programmer must respect: a variable cannot start with an uppercase letter; a type cannot start with lowercase. Numeric literals and string literals follow their own conventions independently.

## 2.5 Numeric Literal Suffixes

Following the lexer's `LONG_LIT` and `INT` rules (and the `number` parser production):

```
42         -- Int
42L 42l    -- Long
3.14       -- Double (default for decimal-point literals without suffix)
3.14f      -- Float (with f / F suffix)
1.0e10     -- Double (exponent notation)
1_000_000  -- Int with digit separator
```

Underscores in numeric literals are digit separators and are ignored by the lexer; they are useful for readability of large numbers.

## 2.6 String Escapes

Standard escape sequences inside double-quoted strings: `\n`, `\t`, `\r`, `\\`, `\"`, `\0`. Unicode escapes use `\u{XXXX}` notation.
