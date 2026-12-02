# Appendix A. EBNF Grammar

> **Authoritative source**: `outline/outline/src/main/resources/outlineParser.gm` and `outlineLexer.gm` (translated to standard EBNF notation; the original uses MSLL grammar syntax)
> **Notation**: `|` choice; `?` optional; `*` zero-or-more; `+` one-or-more; `(...)` grouping; `'literal'` terminal; UPPER_CASE lexical token defined in §2

This appendix transcribes the grammar of the parser as currently implemented. Where MSLL syntax differs from standard EBNF (e.g., the `'` suffix on rule names to mark left-recursion variants), the rule has been renamed for clarity.

## A.1 Top-Level

```ebnf
root            ::= module_statement? import_statement* statement+ export_statement?

statement       ::= comment
                  | variable_declarator
                  | expression_statement
                  | return_statement
                  | outline_declarator
                  | function_declarator
```

## A.2 Modules

```ebnf
module_statement
    ::= 'module' module_path

module_path
    ::= module_segment ('.' module_segment)*

module_segment
    ::= ID | Symbol | 'outline'

import_statement
    ::= 'import' ( '*'
                 | (ID | Symbol) ('as' (ID | Symbol))?
                       (',' (ID | Symbol) ('as' (ID | Symbol))?)* )
        'from' factor_expression ';'

export_statement
    ::= 'export' (ID | Symbol) ('as' (ID | Symbol))?
                 (',' (ID | Symbol) ('as' (ID | Symbol))?)* ';'
```

## A.3 Declarations

```ebnf
variable_declarator
    ::= ('let' | 'var') assignment_lhs (',' assignment_lhs)* ';'

assignment_lhs
    ::= argument ('=' expression)?
      | (entity_unpack | tuple_unpack) '=' expression

argument
    ::= ID (':' declared_outline)?

outline_declarator
    ::= 'outline' Symbol '=' extend_outline (',' Symbol '=' extend_outline)* ';'

extend_outline
    ::= non_compound_type entity_type?
      | adt_type
      | reference_type '(' adt_type ')'
      | symbol_tuple_variant
      | reference_type Symbol reference_call? entity_type?

symbol_tuple_variant
    ::= Symbol tuple_type
      | Symbol '(' declared_outline ')'

function_declarator
    ::= 'fn' ID reference_type? function_args (':' non_func_type)? block ';'?

function_args
    ::= '(' (argument (',' argument)*)? ')'

return_statement
    ::= 'return' expression? ';'
```

## A.4 Type Expressions

```ebnf
declared_outline
    ::= func_type | non_func_type

non_func_type
    ::= adt_type | factor_type

non_compound_type
    ::= func_type | factor_type

func_type
    ::= reference_type? non_func_type '->' declared_outline

reference_type
    ::= 'fn'? '<' argument (',' argument)* '>'

reference_call
    ::= '<' declared_outline (',' declared_outline)* '>'

adt_type
    ::= (symbol_type | adt_factor_type | literal)
        (('|' | '&') (symbol_type | adt_factor_type | literal))+

adt_factor_type
    ::= ( 'Number' | 'Int' | 'Long' | 'Float' | 'Unit'
        | 'Double' | 'String' | tuple_type | '~this' | 'This' | literal_type
        | entity_type | array_type | map_type | '??' | '?' | ID
        | '(' declared_outline ')' ) reference_call? nullable_suffix?

factor_type
    ::= ( 'Number' | 'Int' | 'Long' | 'Float' | 'Unit'
        | 'Double' | 'String' | tuple_type | '~this' | 'This' | literal_type
        | entity_type | array_type | map_type | '??' | '?' | ID | Symbol
        | '(' declared_outline ')' ) reference_call? nullable_suffix?

nullable_suffix
    ::= '?'

literal_type
    ::= '#' literal
      | '#' Symbol

entity_type
    ::= reference_type? '{' (entity_field (',' entity_field)*)? '}'

entity_field
    ::= ('override' | 'overload')? ('let' | 'var')? ID
        (':' (declared_outline | literal))?

tuple_type
    ::= reference_type? '(' ('...' | declared_outline) ',' ')'
      | reference_type? '(' ('...' | declared_outline) (',' ('...' | declared_outline))+ ')'

array_type
    ::= '[' declared_outline ']'

map_type
    ::= '[' declared_outline ':' declared_outline ']'

symbol_type
    ::= Symbol (tuple_type | entity_type | '(' declared_outline ')')?
```

## A.5 Value Expressions

```ebnf
expression
    ::= lambda
      | assignment (is_expression | as_expression)?

assignment
    ::= complex_expression
        (('=' | '+=' | '-=' | '*=' | '/=') expression)?

complex_expression
    ::= if_expression
      | match_expression
      | ternary_expression

if_expression
    ::= 'if' '(' expression ')' expression ('else' expression)?

ternary_expression
    ::= poly_or_option_expression ('?' expression ':' complex_expression)?

poly_or_option_expression
    ::= or_expression (('|' | '&') or_expression)*

or_expression
    ::= and_expression ('||' and_expression)*

and_expression
    ::= equality_expression ('&&' equality_expression)*

equality_expression
    ::= relational_expression (('==' | '!=') relational_expression)*

relational_expression
    ::= numeric_expression (('<' | '>' | '<=' | '>=') numeric_expression)*

numeric_expression
    ::= term_expression (('+' | '-') term_expression)*

term_expression
    ::= unary_expression (('*' | '/' | '%' | '^') unary_expression)*

unary_expression
    ::= ('++' | '--' | '-' | '!') factor_expression
      | factor_expression ('++' | '--')?
```

## A.6 Factor Expressions (Primary Expressions, Calls, Access)

```ebnf
factor_expression
    ::= expression_atom
      | ID
      | Symbol
      | block
      | with_expression
      | async_expression
      | await_expression
      | factor_expression '[' expression ']'              -- array / map access
      | factor_expression '.' (ID | INT | Symbol)         -- member access
      | factor_expression '(' (expression (',' expression)*)? ')'   -- function call
      | factor_expression reference_call                   -- generic instantiation
      | factor_expression entity                            -- symbol-entity-literal / copy-with

expression_atom
    ::= 'this' | 'baseNode' | 'true' | 'false' | 'null'
      | number | STRING | entity | tuple | array | map | factor

factor
    ::= '(' expression ')'

is_expression
    ::= 'is' declared_outline ('as' (ID | symbol_unpack))?

as_expression
    ::= 'as' declared_outline

async_expression
    ::= 'async' expression

await_expression
    ::= 'await' factor_expression

with_expression
    ::= 'with' expression ('as' ID)? block
```

## A.7 Match

```ebnf
match_expression
    ::= 'match' ID '{' match_arms '}'

match_arms
    ::= match_arm (',' match_arm)* ','?

match_arm
    ::= ( symbol_unpack | Symbol | ID | number | STRING | '_' | is_match_pattern )
        match_if? '->' expression

is_match_pattern
    ::= 'is' declared_outline

match_if
    ::= 'if' or_expression
```

## A.8 Destructuring

```ebnf
symbol_unpack
    ::= Symbol? (entity_unpack | tuple_unpack)

entity_unpack
    ::= '{' entity_id (',' entity_id)* '}'

entity_id
    ::= ID (('as' ID) | (':' unpack_fragment))?

tuple_unpack
    ::= '(' tuple_id (',' tuple_id)* ')'

tuple_id
    ::= ID | '_' | '...' | unpack_fragment

unpack_fragment
    ::= symbol_unpack | 'Number' | 'Int' | 'Long' | 'Float' | 'Double' | 'String'
```

## A.9 Literals and Composite Values

```ebnf
literal
    ::= 'this' | 'baseNode' | 'true' | 'false' | 'null'
      | number | '-' number | STRING
      | entity | tuple | array | map | lambda | factor

number
    ::= LONG_LIT | INT ('.' INT)?

entity
    ::= '{' entity_first (',' entity_member)* '}'

entity_first
    ::= property_assignment
      | shorthand_member ',' entity_member

entity_member
    ::= property_assignment
      | shorthand_member

property_assignment
    ::= ('override' | 'overload')? (('let' | 'var'))? argument '=' expression
      | ('override' | 'overload')? (('let' | 'var'))? ID ':' expression

shorthand_member
    ::= ('override' | 'overload')? (('let' | 'var'))? ID

tuple
    ::= '(' expression ',' ')'
      | '(' expression (',' expression)+ ')'

array
    ::= '[' (array_enum_items | array_iterate_expression)? ']'

array_enum_items
    ::= expression (',' expression)*

array_iterate_expression
    ::= array_iterate_range (',' INT ',' lambda ',' lambda)?

array_iterate_range
    ::= (INT | ID)? '...' (INT | ID)

map
    ::= '[' (':' | (literal ':' expression (',' literal ':' expression)*)) ']'
```

## A.10 Lambdas

```ebnf
lambda
    ::= reference_type? lambda_args '->' expression ('&&&' lambda)*

lambda_args
    ::= ID (':' non_func_type)?
      | function_args (':' non_func_type)?
```

## A.11 Statements and Comments

```ebnf
expression_statement
    ::= expression ((',' expression)* ';')?

block
    ::= '{' statement* '}'

comment
    ::= SingleLineComment | MultiLineComment
```

## A.12 Lexical Tokens (Summary)

From `outlineLexer.gm` (selected; full lexer grammar in the source file):

```ebnf
ID          ::= [a-z_] [A-Za-z0-9_]*
Symbol      ::= [A-Z]   [A-Za-z0-9_]*
INT         ::= '0' | [1-9] [0-9_]*
LONG_LIT    ::= INT [lL]
STRING      ::= '"' ... '"'                  (with standard escapes)

SingleLineComment ::= '//' .* (until end of line)         (HIDDEN channel)
MultiLineComment  ::= '/*' .*? '*/'                       (HIDDEN channel)

-- Reserved keywords
let var override overload this ~this This return fn null
module import export from is as baseNode if else sync with
match async await outline macro

-- Reserved type-name keywords
String Number Int Long Float Double Unit

-- Boolean
true false

-- Punctuation
->    (Arrow / function arrow)
?     (nullable suffix)
??    (DoubleQuestion type placeholder)
#     (Sharp / literal type prefix)
&&&   (AND_PLUS lambda chain operator)
...   (DOT_DOT_DOT)
.     (Dot)
```

The full lexer also defines numeric-literal suffixes (`L`, `l`, `f`, `F`), Unicode escapes for strings, and the `\\`, `\n`, `\t`, `\r`, `\0`, `\"` standard escapes.

## A.13 Differences from Some Auxiliary Documents

Two points where this grammar differs from informal documentation:

1. **`if` condition syntax**. Some documents show `if cond then a else b`. The parser uses `'if' '(' expression ')' expression ('else' expression)?`. The `then` keyword is not reserved; parentheses around the condition are required.
2. **Boolean operators `&&` / `||`**. Some documents say "no inline boolean operators". The parser explicitly defines `and_expression` and `or_expression` with `&&` and `||`. They are supported.

In both cases, the parser source is the authoritative reference.
