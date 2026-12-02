# 第 6 章 VirtualSet 与受约束本体查询

## 6.1 本章定位

第 5 章说明 Outline 声明如何成为 Entitir 的本体模式、关系、原生向量存储和持久化对象。本章研究 OG-ASEP 的查询平面（$\mathcal{V}_{\text{rel+vec}}$）：用户或智能体如何在同一本体世界中构造关系查询与原生向量检索，系统如何在执行前检查查询，并在 SQL、向量索引（SQLite 内存排序 / PostgreSQL `pgvector`）与流式解释路径之间保持语义和安全边界。

VirtualSet 前期伴随论文给出了基于 `future-this` 的接收者保持集合推导、惰性集合代数、平面关系 SQL/Stream 双路径求值以及求值后查询到行动的能力编译（QRC）[@zhang2026virtualset]。这些结果是本章的研究基础，而不是博士论文重新申报的独立贡献。本章新增的问题是：

> 当 VirtualSet 表达式同时承担 50 实体复杂企业数据分析、非结构化多跳语义检索与决策证据输入时，能否在同一类型闭包内原生融合 `filter-before-top-k` 向量检索，并将类型化算子结构直接作为**求值前（pre-lowering）**细粒度读授权对象，保证授权结论不因 SQL、向量或 Stream 路径而改变？

因此，本章区分三层结论：

1. **前期伴随基础**：VirtualSet 的平面接收者保持集合类型化与关系 SQL/Stream 双路径基础 [@zhang2026virtualset]；
2. **本文扩展与落地的运行时机制**：原生 `Vector`/`~embed` 与 `filter-before-top-k` `nearest` 下推（SQLite 有界内存与 PostgreSQL `pgvector` 单 SQL）、可空数值排序等价修正、`AnalysisProfile` 驱动的复杂企业模式空兄弟表消歧，以及基于 `AuthorizationMonitor` 与 `FineGrainPolicy` 的 lowering 前细粒度算子/字段/边/出口权限拦截；
3. **能力模型的理论边界**：下文给出的完整参数化能力代数中，显式字段、边、聚合与物化出口约束已落地并在第 9.6 节验证，而跨查询差分推断预算与默认内部无主体 `eval` 入口（`ISSUE-001`）则如实作为系统边界保留。

本章集中讨论读取和证据获取。action、decision、确认、事件实际化及写权限将在第 7 章统一讨论。

## 6.2 VirtualSet 作为本体查询中间语言

### 6.2.1 核心代数语法与接收者闭包

> **定义 6.1（关系—图—向量混合 `VirtualSet` 核心语法）**　给定本体世界模式 $S$，查询表达式定义为定义在具体实体接收者上的可组合算子链：
>
> $$
> e ::= x \mid e.\operatorname{filter}(\lambda x.p) \mid e.\operatorname{nearest}(q,k) \mid e.\operatorname{map}(\lambda x.v)
> \mid e.r() \mid e.\operatorname{aggregate}(f) \mid e.\operatorname{to\_list}(),
> $$
>
> 对任意表达式前缀 $e$，其实时合法后继成员集合由接收者闭包 $\operatorname{CanChain}_S(e)=\operatorname{Fields}(e)\cup\operatorname{Edges}(e)\cup\operatorname{Operators}(e)\cup\operatorname{Actions}(e)$ 唯一确定。

当生成成员 $m\notin\operatorname{CanChain}_S(e)$ 时，GCP 在任何数据库或向量引擎 I/O 发生前即返回精确定位到符号的类型诊断。在此架构下，SQL 与向量查询仅是良类型 `VirtualSet` 表达式的后端编译产物，而非大模型直接操纵的权威语义层（结构类型合法不替代业务口径判断）。

### 6.2.2 Future `this` 与实体维度保持

过滤、排序、截取与近邻检索等保持型算子通过第 4.7 节的 `This(\tau_{recv},\tau_{def})` 保留实体集合专有类型：

$$
\operatorname{filter}:(a\rightarrow \text{Bool})\rightarrow \text{this},
\qquad \operatorname{nearest}:(\text{Vector}\times\text{Int})\rightarrow \text{this},
\qquad \operatorname{order\_by}:\langle k\rangle(a\rightarrow k)\rightarrow \text{this}.
$$

若 $e:\text{Employees}$，则 $e.\operatorname{filter}(p):\text{Employees}$，后续链式调用仍可继续访问该实体特有的正向/反向关系边与受控行动。

## 6.3 查询算子与效果分类

### 6.3.1 运行时算子面

**表 6-1　`VirtualSet` 运行时算子分类与结果形态**

| 类别 | 代表算子 | 主要结果 |
|---|---|---|
| 约束 | `filter`、`take`、`skip`、`distinct` | 新集合 |
| 排序 | `order_by`、`order_desc_by` | 有序集合 |
| 向量检索 | `nearest`（原生向量分支） | 保持实体维度的 Top-$k$ 有序集合 |
| 投影 | `map`、`flat_map`、`flatten` | 标量或新集合 |
| 关系导航 | 单值边、数组边、反向边 | 目标实体集合 |
| 集合组合 | `union`、`intersect`、`except` | 组合集合 |
| 判定 | `exists`、`contains`、`any`、`all`、`none` | 布尔值 |
| 聚合 | `count`、`count_distinct`、`sum`、`avg`、`min`、`max`、`aggregate` | 标量 |
| 分组 | `group_by` | 分组结构 |
| 物化 | `first`、`last`、`to_list`、`each`、`reduce` | 值或可观察计算 |

这一分类也为授权提供稳定的语义词汇。策略可以直接约束“允许遍历哪条边”“允许读取哪个字段”“允许做哪类聚合”和“是否允许批量导出”。

### 6.3.2 纯查询与可观察效果

设读取效果标签为：

$$
\epsilon\in\{discover,read,navigate,aggregate,materialize,export\}.
$$

不同读取算子的风险并不相同：`filter` 的 predicate 会读取字段；`count` 不返回明细却可能泄露敏感群体是否存在；`group_by` 可能产生差分推断；`first` 与 `to_list` 的泄露规模不同；若 `each` 的 lambda 可以调用 action，则必须提升为写效果并由第 7 章处理。因此，ontology 级 `READ` 只是粗粒度入口条件。

## 6.4 惰性计划与双路径执行

### 6.4.1 惰性查询状态

`LazySetValue` 保存实体 schema、repository 和不可变 `QuerySpec`。非终端算子主要扩展查询状态：

$$
Q=(C,O,L,K,P),
$$

其中 $C$ 为条件，$O$ 为排序，$L$ 为 limit，$K$ 为 offset，$P$ 为投影或聚合信息。终端算子触发执行。惰性允许完整表达式在 I/O 前经历类型检查、授权检查和资源预算检查；若链构造阶段提前读取数据库，就会破坏这一边界。

### 6.4.2 SQL fast path

对可翻译片段 $F_{SQL}$，`GCPToSQL` 将查询计划 lowering 为集合式 SQL：

$$
Lower_{SQL}:F_{SQL}\times S\rightarrow SQL.
$$

直接字段谓词、连续 filter、排序、limit、投影和部分聚合可以下推；schema 中的外键信息支持把 edge navigation 翻译为 membership、子查询或相关查询。SQL 路径的正确性义务不是“成功生成字符串”，而是：

$$
Obs(Exec_{SQL}(e))=\llbracket e\rrbracket_S.
$$

观察包括值、多重集、顺序、空值、错误类别和终端行为。

### 6.4.3 Stream fallback

当 lambda 含用户函数、捕获变量或无法安全 lowering 的嵌套计算时，系统可以把 SQL 可翻译前缀物化，再由 `StreamSetValue` 解释剩余算子：

$$
e=e_{sql};e_{tail}
\Rightarrow Exec_{stream}(e_{tail},Materialize(e_{sql})).
$$

当前多数 fallback 通过预先 `count` 和 `STREAM_SAFETY_LIMIT` 防止无界物化；已有显式 limit 时直接使用该界限。超过阈值时应产生结构化 overflow，而不能静默截断，否则聚合结果会变错。

该保证不是无条件的。当前 `group_by` interpreter fallback 使用独立的 `materializeForGroupBy`，不应用同一 safety limit。虽然输出分组数可能较小，输入仍可能整体进入内存。因此本文将“所有 fallback 有界”作为目标性质，并把 group-by 路径记录为实现差距和资源安全实验对象。

### 6.4.4 Sound-or-bail

优化只能在可证明保持语义时使用。例如合并多个反向边查询为一个 `IN` 查询，必须确认目标 schema 相同、约束形状一致、没有 order/limit/offset 干扰，且重复源 id 不会改变 multiset 语义。否则执行器回退到保守路径。

若 $Pre_{opt}$ 是优化规则 $opt$ 的适用条件，则：

$$
Pre_{opt}(e)\Rightarrow Obs(Exec(opt(e)))=Obs(Exec(e)).
$$

当 $Pre_{opt}$ 不成立时，正确行为是拒绝优化，而不是猜测等价。

### 6.4.5 混合向量检索算子与 `filter-before-top-k` 语义

在 OG-ASEP 架构下，面向非结构化文本片段的向量检索不绕开 VirtualSet，而是以一等算子 `nearest` 嵌入同一惰性集合链：

$$
\text{chunks}.\mathrm{filter}(\lambda c.\,P_{\text{acl}}(c)\land P_{\text{gen}}(c)).\mathrm{nearest}(q_{\text{vec}}, k).
$$

因为 `nearest` 与 `filter` 一样保持当前 receiver 实体类型（`Chunk` 集合），其结果可以直接续接外键导航（如跳转到 `Chapter`、`DocumentVersion`、`Document`）以及第 5.5.4 节定义的跨目录/跨文档横向边（`FolderLink`、`DocumentLink`）或 `Mention`/`EntityRelation` 图遍历，构成统一的关系—图—向量查询计划。在复杂多跳检索场景下，这一可组合代数同时支撑两类互补检索范式：（1）**零大模型静态本体检索（Light Mode）**，利用单步混合检索叠加横向边与查询子句覆盖残差实现毫秒级多源召回；（2）**多轮动态 `VirtualSet` 遍历（Heavy Mode）**，由智能体根据前序命中实体的结构元数据迭代编写链式集合查询以精确定位深跳桥接证据（第 9.5.3 节在两项公开多跳基准上定量评估了这两种模式及其融合效果）。

> **不变式 6.1（`filter-before-top-k` 前置过滤与失败关闭预算）**　对任意带权限与代次谓词的近邻查询 $\text{chunks}.\operatorname{filter}(P_{\text{acl}}\land P_{\text{gen}}).\operatorname{nearest}(q_{\text{vec}}, k)$，空间边界、活跃代次与文档访问控制谓词必须在距离排序与 Top-$k$ 截断之前生效；当内存流式回退候选规模超出安全预算 $B_{\max}$（默认 $10,000$）时，执行器必须显式抛出 `StreamingOverflowException` 失败关闭，禁止返回静默截断结果。

后置过滤（post-filtering）在高权限倾斜分布下会导致合法候选被无权高分记录挤出 Top-$k$ 窗口（召回坍塌），并由残余返回条数间接暴露无权文档相似度分布。在双后端实现上，SQLite 路径先下推关系过滤再在有界内存内精确排序，而 PostgreSQL/`pgvector` 路径将关系连接、前置过滤与 `OPERATOR(<=>)` 距离排序编译为单条参数化 SQL（图 6-1）。

![图 6-1　VirtualSet 关系—图—向量混合查询编译、前置授权与三路下推流水线](../figures/06-1-virtualset-hybrid-lowering-pipeline.svg)

## 6.5 SQL/Stream 语义与授权一致性

### 6.5.1 路径透明性

对同时支持 SQL 与 Stream 的只读片段 $F_P$，期望：

$$
\forall e\in F_P,
Normalize(Exec_{SQL}(e))=Normalize(Exec_{Stream}(e)).
$$

规范化必须按算子语义确定：无序集合比较 multiset；显式排序保留顺序；浮点聚合采用规定误差；空值与缺失边不得任意互换。

VirtualSet 论文通过 parity oracle 和全失败样本审计报告了已覆盖组合空间中的一致性证据 [@zhang2026virtualset]。这是经验范围内的结论，不是对全部表达式的完备证明；locale-sensitive collation、非布尔 predicate 的三值逻辑和新算子组合仍须界定。

### 6.5.2 授权路径透明性

若同一表达式在 SQL 路径被拒绝，在向量检索或 Stream 路径却可以读取，攻击者就可以通过构造 `nearest` 链或不可下推 lambda 绕过策略。因此本文提出：

$$
Authorize(p,e,S,\Pi)
=Authorize(p,Lower_{SQL}(e),S,\Pi)
=Authorize(p,Lower_{Vec}(e),S,\Pi)
=Authorize(p,Lower_{Stream}(e),S,\Pi).
$$

实现上不分别授权 SQL 字符串、向量检索请求和 Stream lambda，也不依赖 LLM 提示词约束作为安全边界。系统先从已通过类型检查的 VirtualSet 表达式提取规范化能力需求，并将主体对应的结构过滤谓词（如授权文档集与活动代次）前置并入查询计划，进行一次授权，之后才选择 lowering 路径。

## 6.6 授权感知查询计划

### 6.6.1 当前权限基础与缺口

Entitir 当前定义 `READ`、`WRITE`、`DECIDE`、`ADMIN` 四类权限，并支持 world、module、ontology 三种 grant scope、角色继承和 principal 类型约束。`OntologyWorld.queryIds` 在执行前检查目标 ontology 的 `READ`。

该粗粒度 `PermissionRegistry` 基线不能直接表达：允许读取 `department` 但不能读取 `salary`；允许沿 `department()` 导航但不能沿 `manager()`；允许 `count` 但不能 `to_list`；可以查看匿名聚合却不能按敏感字段 `group_by`；或禁止批量导出。为此，本文提出如下算子级能力提取模型，并通过 `AuthorizationMonitor` 与 `FineGrainPolicy` 实现其核心字段、边、聚合与出口拦截（第 9.6.1 节将其与数据库 RLS 及 SQL AST 检查器开展受控对比；上下文差分预算等高阶约束留作扩展边界）。

### 6.6.2 结构化能力提取与前置授权判定

> **定义 6.2（算子级能力提取与前置授权）**　对良类型表达式 $e$，能力提取函数 $\operatorname{Req}_S(e)=\{(o,t,m,\epsilon,c)\}$ 按语法结构归纳收集算子 $o$、实体接收者 $t$、目标成员/出口 $m$、效果标签 $\epsilon$ 与上下文约束 $c$：
>
> $$
> \begin{aligned}
> \operatorname{Req}(x.f) &= \operatorname{Req}(x)\cup\{(\text{read},\operatorname{type}(x),f,\text{read},c)\},\\
> \operatorname{Req}(x.r()) &= \operatorname{Req}(x)\cup\{(\text{navigate},\operatorname{type}(x),r,\text{navigate},c)\},\\
> \operatorname{Req}(x.\operatorname{filter}(\lambda y.p)) &= \operatorname{Req}(x)\cup\operatorname{Req}(p)\cup\{(\text{filter},\operatorname{type}(x),\bot,\text{read},c)\},\\
> \operatorname{Req}(x.\operatorname{nearest}(q,k)) &= \operatorname{Req}(x)\cup\{(\text{nearest},\operatorname{type}(x),\text{vec\_field},\text{read},c_{\text{top-}k})\},\\
> \operatorname{Req}(x.\operatorname{to\_list}()) &= \operatorname{Req}(x)\cup\{(\text{to\_list},\operatorname{type}(x),\text{sink},\text{export},c)\}.
> \end{aligned}
> $$
>
> 给定策略集 $\Pi$ 赋予主体 $p$ 的能力闭包 $\operatorname{Cap}_\Pi(p)$，前置授权判定定义为：
>
> $$
> \operatorname{Authorize}(p,e,S,\Pi) \iff \operatorname{TypeOK}(e,S)\land \operatorname{Req}_S(e)\subseteq \operatorname{Cap}_\Pi(p).
> $$

该归纳结构满足**拒绝单调性**：若 $e'$ 扩展 $e$ 且引入未获授义务 $\operatorname{Req}_S(e')\setminus\operatorname{Cap}_\Pi(p)\neq\varnothing$，则合法前缀绝不会为越权后缀背书，且监视器可直接输出具体违规算子与成员定位。

## 6.7 与自由 SQL 授权方案的结构差异

关系数据库自身具备视图、列级 `GRANT` 与行级安全（RLS）机制 [@postgresqlRLS]，自由 SQL 路线的治理瓶颈在于**语义反向重建**：当大模型直接生成包含别名、嵌套子查询、连接改写与聚合函数的任意 SQL 后，外部检查器难以可靠区分“允许在敏感字段上计算匿名聚合 `avg`/`count`，但禁止通过 `to_list` 披露明细或批量导出”，也难以还原跨表连接究竟对应哪一条本体业务关系。将授权前置到类型化 `VirtualSet` AST，使应用层语义监视与数据库层物理 RLS 形成互补纵深防御（第 9.6.1 节对 PostgreSQL RLS、静态 SQL AST 检查器、粗粒度 `READ` 与 OG-ASEP 进行了同策略四基线受控对比）。

## 6.8 查询安全性质

> **性质 6.1（I/O 前置拒绝与三路 Lowering 授权路径无关性）**　在启用受保护求值入口的前提下，对任意查询 $e$、主体 $p$ 与执行路径 $m\in\{\text{SQL},\text{Vec},\text{Stream}\}$：
>
> 1. **I/O 前置拒绝**：$\neg\operatorname{TypeOK}(e,S)\lor\neg\operatorname{Authorize}(p,e,S,\Pi) \Rightarrow \operatorname{IO}(e)=\varnothing$；
> 2. **路径无关无旁路**：$\operatorname{Exec}_m(p,e)\downarrow \Rightarrow \operatorname{Authorize}(p,e,S,\Pi)$，即流式回退或向量检索分支严禁绕开前置授权与 ACL 谓词；
> 3. **结构化审计记录**：每次允许或拒绝均生成含 $(principal,worldVersion,expressionHash,requirements,decision,mode)$ 的不可混淆审计元组。

## 6.9 实现覆盖与已发表工作边界

**表 6-2　混合查询与前置算子授权能力的验证状态**

| 能力 | 实现机制 | 验证证据 | 状态 |
|---|---|---|---|
| 实时接收者类型化 `VirtualSet` 与 `future this` | GCP + World Outline | 前期伴随基础 [@zhang2026virtualset] + 本文逾 2.3 万次在线编译（`98.74%–99.71%`） | 已实现并验证 |
| 关系 SQL 下推、四路等价与企业 NL 查询 | `GCPToSQL`、`LazySetValue`、`AnalysisProfile` | 第 9.5.1–9.5.2 节 `battery-forecast` `40/40` 四路对拍（含修复可空数值排序缺陷）与 6 组对称双模型 NL 查询（双模型均达 `40/40 = 100.0%`） | 已在支持片段内验证 |
| 原生向量 `nearest` 与 `filter-before-top-k` | `OntologyRagWorld`；SQLite 有界排序 + PG16 `pgvector 0.8.0` 单 SQL `<=>` 下推 | 第 9.5.3–9.5.4 节倾斜召回（`10/10`）、3,255 题多跳基准、$n=120$ 去标签消融与第 9.8.2 节微基准 | 已实现并验证 |
| 流式物化安全预算上限 | `boundedMaterialize`、`StreamingOverflowException` | 第 9.5 节与第 9.8.2 节边界测试（`10,001` 候选 `0.34 ms` 失败关闭） | 已实现并验证 |
| 字段/边/算子/聚合/出口前置授权 | `AuthorizationMonitor` + `FineGrainPolicy` | 第 9.6.1 节 `Track E3-A/C` 四基线对比（`24/24`）与提示注入对抗（`22/22` 阻断） | 已实现（保留 `ISSUE-001` 默认无主体内部 `eval` 开关边界） |

在贡献归属上，前期伴随 VirtualSet 论文验证了基于 `future-this` 的组合接收者保持类型化（`24/24` 签名延续与 `32/32` 组合测试、45 次在线世界修订以及 49 项读取组合与 900 组规模对拍）及求值后查询—行动能力编译（QRC）[@zhang2026virtualset]。本论文不将上述伴随论文指标计入新增实验分母，而专注于原生向量 `filter-before-top-k` 混合下推、50 实体复杂企业自然语言查询与空兄弟表防护、双模多跳本体检索以及**读取求值前（pre-lowering）**的算子级授权，并在附录 A.8.1（命题 A.13）中严格界定 `GCPToSQL` 的形式支持域。

## 6.10 本章小结

本章构建了 OG-ASEP 的关系—图—向量混合查询平面（$\mathcal{V}_{\text{rel+vec}}$）：在统一接收者闭包（定义 6.1）下引入满足 `filter-before-top-k` 与有界失败关闭不变式（不变式 6.1）的原生 `nearest` 算子，并建立结构化算子能力提取模型（定义 6.2），确保类型检查与细粒度授权在 SQL、`pgvector` 与 Stream 分叉前完成一次性判定（性质 6.1）。下一章将把这一证据侧护栏与受控行动、挂起恢复、原文跨度核验及探索流程固化连接为完整的双边界执行平面。
