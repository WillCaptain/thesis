# 附录 B　Outline 语言文法（EBNF）

> **范围说明：** 本附录整理当前解析器实现文法的可读归并，用作第 3 章语法描述的参考补充，本身不替代第 4 章 GCP v4（`arXiv:2607.19693v4`）的形式化类型规则。

本附录给出 Outline 语言的规范化 EBNF 文法，作为正文第 3 章语法描述的形式化补充。文法采用扩展 BNF 记号：`|` 表示选择，`?` 表示可选，`*` 表示零次或多次，`+` 表示一次或多次，`(...)` 用于分组，终结符用单引号包围（如 `'let'`），词法记号（lexical token）以下划线开头或采用斜体（如 `_ID_`、`_STRING_`）。完整文法源自实现中的 `outlineLexer.gm` 与 `outlineParser.gm`（共 419 行），本附录在保持等价的前提下做了简化与归并，便于阅读。

## B.1　词法约定

Outline 的词法层区分**标识符**与**符号**，是 Outline 名称管理的基础：

```ebnf
_ID_         ::= [a-z_] [A-Za-z0-9_]*    // 变量、字段、参数：必须以小写或下划线开头
_Symbol_     ::= [A-Z]   [A-Za-z0-9_]*    // 类型名、ADT 变体：必须以大写字母开头
_INT_        ::= '0' | [1-9] [0-9_]*
_LONG_       ::= _INT_ [lL]
_FLOAT_      ::= _INT_ '.' [0-9]+ [fF]?
_DOUBLE_     ::= _INT_ '.' [0-9]+ ([eE] [-+]? [0-9]+)?
_STRING_     ::= '"' (_StringChar_ | _Escape_)* '"'
```

这一约定带来一个重要好处：在表达式中遇到 `Foo` 可以立即识别为类型或变体，遇到 `foo` 立即识别为值或字段，因此 OEM 类型解析与值绑定的命名空间在词法层就被分开，避免了大多数语言中"在解析阶段无法判断 `Foo.bar` 是类型选择还是值访问"的歧义。

注释采用 C 风格，单行注释 `// ...`，多行注释 `/* ... */`，均归入 HIDDEN 通道，不参与语法分析。

关键字一览：`let var fn outline module import export from is as if else match with async await this ~this This baseNode override overload return null true false`，以及类型保留字 `Int Long Float Double Number String Unit`。

## B.2　文法概览

整个文法以 `root` 为顶层规则，分为四块：模块与声明、类型表达式、值表达式、模式匹配与解构。

```ebnf
root           ::= module_statement? import_statement* statement+ export_statement?
statement      ::= comment
                 | variable_declarator
                 | expression_statement
                 | return_statement
                 | outline_declarator
                 | function_declarator
```

`statement+` 表示一个 Outline 文件必须包含至少一条语句；模块声明、导入与导出最多各出现一次。与传统命令式语言不同，Outline **没有独立的循环语句**——迭代统一以函数式风格表达（`Stream.map`、`array_iterate_range`），这一选择简化了控制流分析、消除了大多数副作用并使整个语言可被纯函数式解释器执行。

## B.3　模块、导入与导出

```ebnf
module_statement ::= 'module' factor_expression
import_statement ::= 'import' ('*' | import_item (',' import_item)*) 'from' factor_expression ';'
import_item      ::= (_ID_ | _Symbol_) ('as' (_ID_ | _Symbol_))?
export_statement ::= 'export' export_item ',' export_item* ';'
export_item      ::= (_ID_ | _Symbol_) ('as' (_ID_ | _Symbol_))?
```

模块路径采用表达式形式（`factor_expression`）而非字符串，以支持配置化路径解析；这是 Outline 作为可嵌入语言时与宿主路径系统对接的接口（参见第 3.5 节）。

## B.4　声明

变量声明、Outline 类型声明、函数声明三类构成 Outline 的所有顶层命名。

```ebnf
variable_declarator
    ::= ('let' | 'var') assignment_lhs (',' assignment_lhs)* ';'
assignment_lhs
    ::= argument ('=' expression)?
      | (entity_unpack | tuple_unpack) '=' expression
argument
    ::= _ID_ (':' declared_outline)?     // 注解可选

outline_declarator
    ::= 'outline' _Symbol_ '=' extend_outline (',' _Symbol_ '=' extend_outline)* ';'
extend_outline
    ::= non_compound_type entity_type?
      | adt_type
      | reference_type '(' adt_type ')'
      | symbol_tuple_variant
      | reference_type _Symbol_ reference_call? entity_type?
symbol_tuple_variant
    ::= _Symbol_ tuple_type
      | _Symbol_ '(' declared_outline ')'

function_declarator
    ::= 'fn' _ID_ reference_type? function_args (':' non_func_type)? block ';'?
function_args
    ::= '(' (argument (',' argument)*)? ')'
return_statement
    ::= 'return' expression? ';'
```

`outline_declarator` 是命名类型的入口，可以引入实体类型、ADT 类型、带继承的扩展实体等多种形态。`reference_type _Symbol_ reference_call? entity_type?` 这一替代项对应第 3.2 节的实体结构和第 4.7 节的 receiver 扩展，是 future `this` 类型保留的语法基础。

## B.5　类型表达式

类型表达式分为函数类型与非函数类型两层，并通过 ADT 类型实现并/积运算。

```ebnf
declared_outline ::= func_type | non_func_type
non_func_type    ::= adt_type | factor_type
func_type        ::= reference_type? non_func_type '->' declared_outline

adt_type
    ::= adt_branch (('|' | '&') adt_branch)+
adt_branch
    ::= symbol_type | adt_factor_type | literal

factor_type
    ::= primitive_or_compound reference_call? nullable_suffix?
primitive_or_compound
    ::= 'Int' | 'Long' | 'Float' | 'Double' | 'Number'
      | 'String' | 'Unit'
      | 'This' | 'this'
      | tuple_type | entity_type | array_type | map_type
      | literal_type
      | '?' | _ID_ | _Symbol_
      | '(' declared_outline ')'

reference_type   ::= 'fn'? '<' argument (',' argument)* '>'
reference_call   ::= '<' declared_outline (',' declared_outline)* '>'
nullable_suffix  ::= '?'

entity_type      ::= reference_type? '{' (entity_field (',' entity_field)*)? '}'
entity_field     ::= ('override' | 'overload')? ('let' | 'var')? _ID_ (':' (declared_outline | literal))?

array_type       ::= '[' declared_outline ']'
map_type         ::= '[' declared_outline ':' declared_outline ']'
tuple_type       ::= reference_type? '(' tuple_elem (',' tuple_elem)+ ')'
tuple_elem       ::= '...' | declared_outline

literal_type     ::= '#' (literal | _Symbol_)
symbol_type      ::= _Symbol_ (tuple_type | entity_type | '(' declared_outline ')')?
```

`literal_type` 是 Outline 区别于多数主流语言的特性之一：`#"GCP-System"` 是一个只能容纳字符串字面值 `"GCP-System"` 的单元类型，可作为枚举默认值或区分标记。`This` 关键字与 `this` 在类型位置上含义相同，均指代当前实体的"接受者类型"，正是 future `this`（§4.7）所依赖的形式化记号。

## B.6　值表达式

```ebnf
expression          ::= lambda
                      | assignment (is_expression | as_expression)?
assignment          ::= complex_expression (('=' | '+=' | '-=' | '*=' | '/=') expression)?
complex_expression  ::= if_expression | match_expression | ternary_expression

if_expression       ::= 'if' '(' expression ')' expression ('else' expression)?
ternary_expression  ::= or_expression ('?' expression ':' complex_expression)?
match_expression    ::= 'match' _ID_ '{' match_arm (',' match_arm)* ','? '}'

or_expression       ::= and_expression       ('||' and_expression)*
and_expression      ::= equality_expression  ('&&' equality_expression)*
equality_expression ::= relational_expression (('==' | '!=') relational_expression)*
relational_expression ::= numeric_expression  (('<' | '>' | '<=' | '>=') numeric_expression)*
numeric_expression  ::= term_expression       (('+' | '-') term_expression)*
term_expression     ::= unary_expression      (('*' | '/' | '%' | '^') unary_expression)*
unary_expression    ::= ('++' | '--' | '-' | '!') factor_expression
                      | factor_expression ('++' | '--')?

factor_expression
    ::= expression_atom
      | _ID_ | _Symbol_
      | block
      | with_expression
      | async_expression | await_expression
      | factor_expression '[' expression ']'                              // 下标 / map 访问
      | factor_expression '.' (_ID_ | _INT_ | _Symbol_)                   // 字段访问
      | factor_expression '(' (expression (',' expression)*)? ')'         // 函数调用
      | factor_expression reference_call                                  // 显式实例化
      | factor_expression entity                                          // 类似 Symbol{...} 的实例字面值

expression_atom
    ::= 'this' | 'baseNode' | 'true' | 'false' | 'null'
      | number | _STRING_ | entity | tuple | array | map
      | '(' expression ')'

lambda          ::= reference_type? lambda_args '->' expression ('&&&' lambda)*
lambda_args     ::= _ID_ (':' non_func_type)?
                  | function_args (':' non_func_type)?
block           ::= '{' statement* '}'

entity          ::= '{' entity_first (',' entity_member)* '}'
entity_first    ::= property_assignment
                  | shorthand_member ',' entity_member
entity_member   ::= property_assignment | shorthand_member
property_assignment
    ::= ('override' | 'overload')? ('let' | 'var')? argument '=' expression
      | ('override' | 'overload')? ('let' | 'var')? _ID_ ':' expression
shorthand_member ::= ('override' | 'overload')? (('let' | 'var'))? _ID_
tuple           ::= '(' expression ',' (expression ',')* ')'
array           ::= '[' (array_enum_items | array_iterate_expression)? ']'
array_enum_items ::= expression (',' expression)*
array_iterate_expression
    ::= array_iterate_range (',' _INT_ ',' lambda ',' lambda)?
array_iterate_range ::= (_INT_ | _ID_)? '...' (_INT_ | _ID_)
map             ::= '[' (':' | literal ':' expression (',' literal ':' expression)*) ']'

with_expression ::= 'with' expression ('as' _ID_)? block
async_expression ::= 'async' expression
await_expression ::= 'await' factor_expression
```

`factor_expression` 是 Outline 表达式的“工作中心”：访问、调用和应用共享同一左递归结构，因此 GCP 可以对 `foo.bar(1).baz<Int>()` 逐调用点投影；future `this` 的类型规则见第 4.7 节。

## B.7　模式匹配与解构

```ebnf
match_arm
    ::= match_pattern match_if? '->' expression
match_pattern
    ::= symbol_unpack | _Symbol_ | _ID_ | number | _STRING_ | '_'
      | is_match_pattern
is_match_pattern ::= 'is' declared_outline
match_if         ::= 'if' or_expression

is_expression    ::= 'is' declared_outline ('as' (_ID_ | symbol_unpack))?
as_expression    ::= 'as' declared_outline

symbol_unpack    ::= _Symbol_? (entity_unpack | tuple_unpack)
entity_unpack    ::= '{' entity_ids (',' entity_ids)* '}'
entity_ids       ::= _ID_ (('as' _ID_) | (':' unpack_fragment))?
tuple_unpack     ::= '(' tuple_ids (',' tuple_ids)* ')'
tuple_ids        ::= _ID_ | '_' | '...' | unpack_fragment
unpack_fragment  ::= symbol_unpack | 'Int' | 'Long' | 'Float' | 'Double' | 'Number' | 'String'
```

`match` 模式既可按位置（tuple）也可按字段名（entity）解构，并允许结合 `is` 守卫做类型精化。其具体约束槽解释应以第 4.3—4.5 节和冻结实现为准。

## B.8　文法节点到 Converter 的映射

GCP 的 `GCPConverter` 维护一张 `Map<String, Converter>`，将上述每一条语法规则映射为 AST 构造器，主要分组如表 B-1：

**表 B-1　主要文法节点到 Converter 的映射**

| 文法节点 | Converter 名 | AST 节点类型 |
|---|---|---|
| `root` | `ProgramConverter` | `ProgramNode` |
| `module_statement` | `ModuleConverter` | `ModuleNode` |
| `import_statement` / `export_statement` | `ImportConverter` / `ExportConverter` | `ImportNode` / `ExportNode` |
| `outline_declarator` | `OutlineDefinitionConverter` | `OutlineDeclNode` |
| `variable_declarator` | `VarDeclareConverter` | `VarDeclNode` |
| `assignment` | `AssignmentConverter` | `AssignNode` |
| `expression` / `expression_statement` | `ExpressionConverter` / `ExpresionStatementConverter` | 各表达式节点 |
| `declared_outline` / `adt_type` | `DeclaredTypeConverter` | `TypeNode` |
| `func_type` / `factor_type` / `array_type` / `map_type` | 同名 Converter | 各类型节点 |
| `nullable_suffix` | `NullableTypeConverter` | `NullableTypeNode` |
| `entity_member_accessor` | `MemberAccessorConverter` | `MemberAccessNode` |
| `function_call` | `FunctionCallConverter` | `FunctionCallNode` |
| `reference_call` | `ReferenceCallConverter` | `ReferenceCallNode` |
| `array_map_accessor` | `AccessorConverter` | `IndexAccessNode` |
| `entity` / `tuple` / `array` / `map` | 同名 Converter | 各结构化字面值节点 |
| `property_assignment` | `PropertyAssignmentConverter` | `PropertyAssignNode` |
| `if_expression` / `match_expression` / `ternary_expression` | 同名 Converter | 控制流节点 |
| `with_expression` / `async_expression` / `await_expression` | 同名 Converter | 上下文/异步节点 |

新增语法时建议按"lexer/parser 增加规则 → 实现 converter（必要时新增 wrapper 节点）→ 在 `GCPConverter` 注册映射 → 增加 parse + infer 两层测试覆盖"的顺序进行；这一工程约束有助于维持文法、AST 与类型推导之间的接口一致性，是 §3.5 编译流水线增量演化的实践基础，而非已完成的形式化一致性定理。
