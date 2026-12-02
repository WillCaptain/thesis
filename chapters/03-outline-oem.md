# 第 3 章 Outline 与可执行本体世界统一语义

## 3.1 设计目标与边界

### 3.1.1 本章解决的问题

第 1 章将可执行本体世界定义为结构、事实、查询、行动、决策和治理的组合。第 2 章指出，相关技术可以分别实现这些能力，但多个表示之间缺少共同语义时，仍可能发生跨层漂移。本章给出回答 RQ1 的**形式化语义模型**：如何以 Outline 程序为语言边界，对上述对象建立统一且可解释的语义模型。

本章不把“所有能力用同一种语法书写”当作充分条件。第 2.9 节已经表明，现有系统可以分别覆盖对象、查询、授权或版本，仍缺少可检查的共同身份。统一模型的**设计目标**至少需要满足以下六项要求（其经验效果与边界见第 9.4 节 `Track E1` 实验）：

1. 本体概念与关系在语言类型中有明确表示；
2. 查询的每个中间结果保留其本体类型和关系闭包；
3. action 与普通只读函数在世界效果上可以区分；
4. decision 能够引用查询证据和受控 action，而不是绕开它们；
5. permission 和 event 能够指向相同的世界对象与执行会话；
6. 模式变化可以追踪到查询、action、decision 和 policy 的依赖。

这六条在逻辑上属于统一语义模型的方法要求：本章定义它们的形式结构与跨层一致性义务，第 9 章再通过对照变更实验与大规模在线编译实验定量检验其降低漂移的效果。

### 3.1.2 Outline 不是内置本体关键字集合

Outline 是表达式优先、结构化类型的动态语言 [@outlineproject]。语言本身没有 `ontology`、`entity`、`relation` 或 `action` 专用关键字，也没有内置持久化语义。一个实体声明在语法上是普通 `outline` 结构，一个关系是函数类型字段，一个 action 也是函数类型字段。

Outline 之所以能够承载本体程序，来自语言与系统层的组合 [@zhang2026virtualset; @zhang2026gcp]：

1. `outline T = {...}` 表达实体的结构轮廓；
2. `VirtualSet<T>` 表达同类实体的可查询集合；
3. `Unit -> RelatedEntity?` 或 `Unit -> RelatedEntities` 表达惰性关系边；
4. `__ontology_repo__<T>` 一类宿主插件把集合绑定到持久化世界；
5. Entitir 从声明中提取 schema、关系和 action 元数据并构造运行时。

这一边界非常重要：本论文研究的是 **Outline 支撑的本体世界方法**，而不是声称上述所有能力都是 Outline 核心语言的原生特性。

### 3.1.3 统一不等于物理集中

统一语义不要求数据库、事件总线、外部 API 和大模型运行在同一进程，也不要求它们采用相同数据格式。本文所称的统一，是指它们的领域对象和操作能够映射到同一个 world identity、type identity 和 execution identity，并在进入外部系统之前经过共同的类型与治理规则。

因此，Outline 是语义控制面，Entitir repository、SQL 引擎、向量索引引擎、Stream runtime 和外部 action handler 是数据面或效果执行面。两者的映射是否正确，需要在第 5 至第 9 章分别验证。

### 3.1.4 OG-ASEP 五组件架构

> **定义 3.1（本体治理型 AI 语义与执行平面，OG-ASEP）**　可执行本体世界的语言控制面定义为五元组：
>
> $$
> \mathcal{P}_{\text{OG-ASEP}} = \langle \Sigma_W,\; \mathcal{V}_{\text{rel+vec}},\; \mathcal{G}_{\text{auth+prov}},\; \mathcal{C}_{\text{explore}\to\text{routine}},\; \mathcal{E}_{\text{evo}} \rangle.
> $$

上述五个分量并非彼此独立的子系统，而是**以 $\Sigma_W$ 为世界签名、对同一棵经 GCP 推导并保留具体接收者类型的 AST 所作的四次生命周期投射**（整体架构如图 3-1 所示）：

1. **统一世界签名与运行态对齐（$\Sigma_W$，第 3、5 章）**：以单一 Outline 源声明结构化业务实体与非结构化知识实体（含原生 `Vector` 与 `~embed` 契约）、正反向边与受控行动，由 GCP OEM 派生跨层一致的类型空间，并辅以只读数据画像对齐物理表非空状态；
2. **向混合查询与三路下推投射（$\mathcal{V}_{\text{rel+vec}}$，第 4、6 章）**：利用 GCP `future-this` 在任意长度关系导航与 `filter-before-top-k` `nearest` 链上保持具体实体接收者，消除一对多连接扇出与可空三值逻辑偏差，并在 I/O 前校验后安全下推至 SQLite、PostgreSQL/`pgvector` 或有界流；
3. **向双边界权限与溯源投射（$\mathcal{G}_{\text{auth+prov}}$，第 6、7 章）**：在读取求值前直接从 GCP 推导后的接收者类型化 AST 提取字段、关系遍历、聚合与导出出口义务（配合求值后 QRC 能力连续性与原文字符跨度核验），阻断自由 SQL 降级后的语义擦除旁路；
4. **向探索轨迹编译固化投射（$\mathcal{C}_{\text{explore}\to\text{routine}}$，第 7 章）**：利用每步探索表达式均具备显式 GCP 输入输出接收者类型的性质，对人机协同轨迹做静态死分支剪枝与参数化提升，沉淀为零大模型复跑的标准流程；
5. **向跨模块演化冲击与诊断修复投射（$\mathcal{E}_{\text{evo}}$，第 8 章）**：通过 GCP `StagedForestInfer` 在激活前对下游查询与已固化流程执行全量使用点重投影，输出具名接收者约束诊断驱动上线前修复，并配合向量代次指针实现故障零脏激活。

![图 3-1　本体治理型 AI 语义与执行平面（OG-ASEP）五组件架构](../figures/03-1-og-asep-five-component-architecture.svg)

## 3.2 本体世界的静态模型

### 3.2.1 世界签名

> **定义 3.2（可执行本体世界静态签名）**　一个本体世界的静态签名定义为八元组：
>
> $$
> \Sigma_W = (\mathcal{T}, \mathcal{F}, \mathcal{R}, \mathcal{V},
>             \mathcal{A}, \mathcal{D}, \mathcal{P}, \mathcal{M}),
> $$

其中 $\mathcal{T}$ 为实体、枚举与辅助结构类型集合，$\mathcal{F}$ 为标量与原生向量字段集合，$\mathcal{R}$ 为有向关系边集合，$\mathcal{V}$ 为 `VirtualSet` 集合及其算子签名，$\mathcal{A}$ 为受控行动描述符集合，$\mathcal{D}$ 为决策模板与固化流程集合，$\mathcal{P}$ 为主体、角色与权限策略集合，$\mathcal{M}$ 为模块导出与依赖关系。

将 $\Sigma_W$ 拆分为八个正交分量是为了在类型推导、查询下推、算子授权与版本演化中精确定位故障根源：$\mathcal{T},\mathcal{F}$ 支撑声明与物理列的往返一致性；$\mathcal{R}$ 使跨实体关系遍历独立于本行投影而成为一等 AST 节点；$\mathcal{V}$ 保持链式集合代数中的具体实体接收者；$\mathcal{A},\mathcal{D}$ 隔离状态变更与只读求值；$\mathcal{P},\mathcal{M}$ 则提供读写共享的主体策略上下文与模块级变更冲击边界。附录定义 A.14 与命题 A.15 严格界定了 $\Sigma_W$ 的形式边界：静态签名本身并不自动蕴含跨存储实现等价，后者需结合第 5–8 章运行时不变量共同确立。

### 3.2.2 实体与字段

实体类型 $T \in \mathcal{T}$ 由有限字段映射表示：

$$
T = \{f_1:\tau_1, f_2:\tau_2, \ldots, f_n:\tau_n\}.
$$

字段类型可以是基本类型、可空类型、枚举、原生向量类型 `Vector`、记录、集合、函数或另一个实体的引用。当实体承载非结构化文本（例如知识库中的文档切片 `Chunk`）时，可在声明中附带声明式嵌入绑定 `~embed: {v -> src}`，指明向量字段 $v$ 由源文本字段 $src$ 结合固定模型指纹生成，从而将非结构化语义检索的元数据与结构化关系字段置于同一 T-Box 中。Outline 使用结构形状判断表达式是否满足所需类型；OEM 与 GCP 的精确定义将在第 4 章给出。

例如：

```outline
outline Company = {
    id:   Int,
    name: String,
    departments: Unit -> Departments
};
```

这里 `Company` 的语义不是由 `entity` 关键字产生，而是由 Entitir 对 world declaration 的解释上下文确定。

### 3.2.3 单体—复数对

对于可持久化实体 $T$，本体程序通常声明一个复数类型 $T^+$：

$$
T^+ \triangleq \operatorname{VirtualSet}\langle T\rangle \oplus X_T,
$$

其中 $X_T$ 是该实体集合特有的创建方法、反向关系和集合级 action。实际 Outline 形式如下：

```outline
outline Companies = VirtualSet<Company>{
    create: {name: String} -> Company,
    departments: Unit -> Departments
};

let companies = __ontology_repo__<Companies>;
```

`VirtualSet<Company>` 提供通用集合代数，`Companies` 保存 Company 特有扩展。GCP 的 receiver-preserving `this` 使继承算子执行后仍保留 `Companies`，避免实体特有关系在链中被擦除 [@zhang2026gcp]。

### 3.2.4 关系

关系定义为：

$$
r = (T_s, n, T_t, c, d),
$$

其中 $T_s$ 为源实体类型，$n$ 为关系名，$T_t$ 为目标类型，$c \in \{0..1,1,0..*,1..*\}$ 为基数约束，$d$ 为导航方向或对应的反向边信息。

Outline 中的关系采用零参数函数形式：

```outline
department:  Unit -> Department?,
employees:   Unit -> Employees
```

零参数函数形式使关系访问保持惰性，并在语法树中保留显式调用节点：只有实际调用关系边时才触发跨实体导航与 `TRAVERSE` 权限义务，避免实体装载时将本行标量读取与跨本体关系遍历混同。

### 3.2.5 查询算子

VirtualSet 算子分为三类：

- **保持型算子**：如 `filter`、`order_by`、`take`，返回相同实体维度的集合；
- **变换型算子**：如 `map`、`group_by` 和关系导航，改变元素类型或集合维度；
- **终端算子**：如 `count`、`exists`、`first`、`to_list` 和聚合，产生标量、实体或物化结果。

一个查询表达式 $q$ 是由集合源、lambda、关系和算子（含面向原生向量字段的近邻检索算子 `nearest`）组成的有类型 AST。其静态判定写为：

$$
\Sigma_W;\Gamma \vdash q : \operatorname{VirtualSet}\langle T\rangle
$$

或对终端结果写为 $\Sigma_W;\Gamma \vdash q : \tau$。该判定只说明结构和类型合法；授权判定与执行判定分别在第 7 章和第 6 章定义。

### 3.2.6 实体粒度、身份链、时间窗与活数据画像

在包含数十个实体与数百个字段的多域企业世界中（例如覆盖 BOM、制造与工况的 `battery-forecast`），仅提供静态 T-Box $\Sigma_W$ 仍不足以支撑可靠的大模型探索：同一简称可能同时命中顶层汇总实体、子实体或装配位号，形成粒度歧义；历史装配与外部条码依赖有效时间窗（`valid_from` / `valid_to`）与置信度链接；而部分已声明实体或字段在当前实例状态 $I_k$ 中可能为空表或常量列。

为此，OG-ASEP 在 $\Sigma_W$ 与世界状态 $S_k$ 之间引入两类辅助语义层：

1. **粒度、身份与时间窗契约**：对实体标注主分析粒度 $Grain(T)$，对外部标识经显式身份实体（如 `IdentityLink`）解析，并对历史关系边标注有效时间窗；当自然语言目标解析出多个候选读法时，系统显式返回全部候选及其命中行数，要求人机协同确认后再进入分析，避免静默择一。
2. **只读活数据画像（Data Profile）**：定义世界状态 $W_k$ 上的只读统计投影

$$
\Pi_{\text{prof}}(W_k) : (T, f) \mapsto (n_{\text{rows}},\; r_{\text{null}},\; n_{\text{distinct}},\; \text{is\_const}),
$$

在智能体构造第一条复杂 VirtualSet 查询之前，暴露各实体的行数、空表状态、字段取值基数及常量标记，使探索聚焦于真实可区分字段，而不是在空表或常量列上消耗推理轮次。

需要区分实现现状与方法目标：Entitir 当前已通过 `analysis_world_profile` 在运行时提供全库与目标对比画像及多读数解析能力；而将 $Grain(T)$ 与时间窗约束纳入 Outline 静态类型检查，目前属于 OG-ASEP 的方法义务与后续扩展方向，尚未在编译器中形式化验证。

## 3.3 本体世界的动态模型

### 3.3.1 世界状态与版本化实例

> **定义 3.3（世界动态状态与可执行世界实例）**　时刻 $k$ 的世界动态状态定义为四元组 $S_k = (I_k, G_k, X_k, H_k)$，其中 $I_k$ 为实体实例与标量/向量值，$G_k$ 为实例间关系边，$X_k$ 为在途决策、行动与挂起状态，$H_k$ 为事件与溯源历史。静态签名与动态状态共同构成带修订身份的可执行世界实例：
>
> $$
> W_k = (id_W,\; rev_W,\; \Sigma_W,\; S_k).
> $$

显式绑定修订号 $rev_W$ 使单次求值、固化流程与审计记录能够锚定唯一的世界定义快照。在实现边界上，进程内引用切换与底层物理库隔离分属两个层次（附录命题 A.19，第 8 章详述）。

### 3.3.2 只读求值

只读表达式的求值关系表示为：

$$
\langle q, W_k \rangle \Downarrow (v, \pi_q),
$$

其中 $v$ 为查询结果，$\pi_q$ 为逻辑查询计划。只读求值应满足：

$$
W_{k+1}.S = W_k.S,
$$

即查询本身不改变世界状态。缓存、日志等非领域可观察状态需在实现层另行说明。

VirtualSet 可以把 $\pi_q$ 降低为 SQL，也可以在不可下推点切换到有界 Stream。两条路径是否保持同一可观察结果，是第 6 章的查询一致性问题。

### 3.3.3 Action 与效果

定义 action 描述符：

$$
a = (T, name, \tau_{in}, \tau_{out}, \epsilon, impl),
$$

其中 $T$ 为目标本体，$\epsilon$ 描述潜在效果，$impl$ 是 Outline、宿主函数或外部服务实现。执行 action 的状态转换写为：

$$
\langle a, target, input, W_k \rangle
\xrightarrow{principal,session} W_{k+1}, result, events.
$$

仅有函数类型 `input -> output` 不足以证明 action 安全。系统还必须检查执行主体、目标范围、效果权限、确认状态和实现旁路，并对成功或失败形成事件。当前 Outline 核心语言没有完整 effect system；本文不能把 action 名称或函数形状等同于经过证明的效果类型。

### 3.3.4 Decision

Decision 将证据、裁决和 action request 连接起来。定义：

$$
d = (template, evidence, principal, outcome, requests, status, provenance).
$$

decision 的状态至少区分提出、运行、等待确认、成功、失败与跳过。它可以由规则或 LLM 生成 outcome，但二者的保证不同：规则执行可按固定语义复现，LLM 输出需要额外结构检查、权限和确认。论文不把 LLM 的语义正确性归约为类型正确性。

### 3.3.5 探索态与固化态标准流程

在 OG-ASEP 视角下，世界中的业务分析与决策任务分为两个相连的执行阶段：

- **探索态（Exploration Mode）**：面向新问题或未覆盖事件，由任务简报与世界助手（如 `topic.md` / `topic-helper.md`）提供上下文，大模型结合 $\Pi_{\text{prof}}(W_k)$ 与 VirtualSet 表达式展开受控遍历，通过人机协同完成目标消歧与方案确认，并将全部尝试（成功与失败）写入审计轨迹 `trace.md`；
- **固化态（Crystallized Routine Mode）**：将探索态中经人工审定的有效步骤抽象为参数化标准流程

$$
\rho = (\text{params},\; \text{DAG}_{\text{VirtualSet}},\; \text{precond},\; rev_W),
$$

其中 $\text{params}$ 锁定人工确认后的输入与粒度绑定，$\text{DAG}_{\text{VirtualSet}}$ 仅保留已剪枝的成功表达式，$\text{precond}$ 记录非空与基数前置断言，$rev_W$ 锚定世界修订号。固化后的标准流程在后续调用时直接按确定性路径执行，免除每轮大模型推理波动，并在世界演化时进入第 8 章的使用点兼容性检查。该固化算子的详细操作模型与当前实现边界在第 7.10 节给出。

## 3.4 治理语义

### 3.4.1 主体与权限

主体集合包括用户、角色、Agent 和服务。当前 Entitir 权限集合为：

$$
Perm_0 = \{READ, WRITE, DECIDE, ADMIN\},
$$

作用域包括 world、module 和 ontology。用户或服务可以继承角色权限，Agent 可以持有 `READ` 和 `DECIDE`，但不能直接获得 `WRITE`。这些规则属于当前实现基线，不等于本文拟议的完整授权模型。

第 7 章将权限扩展为对查询 AST 的义务集合：

$$
Obl(q,p) = \bigcup_{n \in nodes(q)} obl(n,p),
$$

其中每个节点可以产生 `DISCOVER`、`READ`、`FILTER`、`TRAVERSE`、`PROJECT`、`AGGREGATE` 或 `EXPORT` 等义务。第 6–7 章给出该组合提取模型及 `AuthorizationMonitor` 实现，第 9.6 节进一步评估其阻断率与边界。

### 3.4.2 双边界安全

本文把安全决策分成两个相互依赖的边界：

1. **证据边界**：主体是否可以发现、过滤、遍历、投影、聚合或导出相应事实；
2. **行动边界**：主体是否可以提出、确认和执行会改变世界状态的 action。

令 $Auth_Q(p,q,W)$ 表示查询授权，$Auth_A(p,a,target,W)$ 表示行动授权。安全执行至少要求：

$$
ExecuteDecision(d,W)
\Rightarrow Auth_Q(d.p,d.evidence,W)
\land Auth_A(d.p,d.requests,W).
$$

实际系统中，提出 decision 的 Agent 与确认 action 的用户可能不是同一主体，因此最终规则需要引入主体链、委托和确认时点。上式仅给出双边界的最小结构。

### 3.4.3 事件与来源

事件记录世界中发生的事实，而 provenance 说明事实或决策的来源。定义事件：

$$
e = (id, session, actor, object, operation, status, payload, time, source).
$$

`session` 将查询、decision 和 action 关联起来；`status` 区分开始、完成、失败、等待输入和恢复。审计完整性要求关键状态转换产生事件，但“事件已发布”不自动等于不可抵赖、顺序一致或持久化可靠，这些性质需要单独评估。

## 3.5 从 Outline 程序到 Entitir 世界

### 3.5.1 三层映射

统一模型通过三层映射落地：

$$
Program_{Outline}
\xrightarrow{parse/infer}
Model_{typed}
\xrightarrow{interpret}
Runtime_{Entitir}
\xrightarrow{lower/dispatch}
Backend.
$$

第一层由 Outline 解析器、ASF 与 GCP 构造有类型 AST；第二层由 Entitir 提取 `EntitySchema`、关系、原生向量绑定与行动元数据；第三层将查询编译为 SQL/`pgvector` 或有界流，并将受控行动分派至执行器。跨层一致性要求同一世界身份、类型身份与主体身份贯穿三层映射而不发生静默丢失。

### 3.5.2 Schema 映射

当前 Entitir 支持 JSON 定义和 Outline 代码两条输入路径。两者最终形成 `EntitySchema`，包含表名、数据库列、单值外键、数组外键、反向边和 action 名称。可将该映射抽象为：

$$
\mathcal{E}: Decl_T \rightarrow
(Columns_T, Edges_T, ReverseEdges_T, Actions_T).
$$

例如基本字段映射到数据库列，实体引用映射到外键和导航方法，函数字段可能进入 action metadata。该映射的完整性和歧义将在第 5 章讨论，不能仅由示例推断为普遍双射。

### 3.5.3 Repository 与运行值

repository 为实体 CRUD、查询和聚合提供抽象接口。`MemoEntityValue` 表示持久化实体，`LazySetValue` 表示尚未执行的 SQL 路径集合，`StreamSetValue` 表示已切换到有界内存流的集合。实体字段、关系函数和 action 方法在运行值上被挂载，使语言层成员访问能够连接后端状态。

这一实现说明统一语义具有具体承载，但也暴露两个需要验证的问题：声明到存储映射是否保持类型含义，以及所有执行路径是否都经过相同的治理检查。

## 3.6 跨层一致性四项核心不变式

为使“消除跨层语义漂移”转化为可证伪的形式性质，本文在三层映射之上定义四项跨层一致性不变式：

> **定义 3.4（跨层一致性不变式 I1–I4）**
>
> - **不变式 I1（声明—模式一致）**：$\operatorname{Consistent}_{\text{schema}}(Decl_T, EntitySchema_T)$ 要求所有持久化标量列、原生 `Vector`/`~embed` 模型指纹、正反向外键与暴露行动签名在 Schema 层具备唯一且类型兼容的解释（第 5 章展开为 $\operatorname{Consistent}_{DSR}$）。
> - **不变式 I2（类型—查询多路径一致）**：对良类型且已授权查询 $\Sigma_W;\Gamma \vdash q:\tau$，任意后端求值满足可观察类型保持 $\operatorname{Execute}(q,W)=v \Rightarrow v \models \tau$，且在共同支持片段上满足多路径观察等价：
>   $$
>   \operatorname{Obs}(\operatorname{Exec}_{\text{sql}}(q,W)) = \operatorname{Obs}(\operatorname{Exec}_{\text{stream}}(q,W)).
>   $$
>   第 6 章严格界定该等式的算子、可空排序与有界物化支持域（附录命题 A.13/A.15），第 9.5 节在 50 实体 `battery-forecast` 上完成四路对拍验证。
> - **不变式 I3（授权—执行无旁路）**：未通过前置授权的查询或行动不得在任何执行后端产生领域可观察效果：
>   $$
>   \neg \operatorname{Auth}(x,p,W) \Rightarrow \neg \operatorname{BackendEffect}(x,p,W).
>   $$
>   授权判定必须先于 SQL、向量与 Stream 路径分叉及外部行动分派（附录命题 A.17，第 6–7 章实现，第 9.6 节验证）。
> - **不变式 I4（演化冲击封闭与失败不激活）**：定义变更 $\Delta\Sigma$ 的下游受影响资产集合为
>   $$
>   \operatorname{Impact}(\Delta\Sigma) = Q_{\text{affected}} \cup R_{\text{affected}} \cup A_{\text{affected}} \cup D_{\text{affected}} \cup P_{\text{affected}},
>   $$
>   其中 $R_{\text{affected}}$ 含已固化 `VirtualSet` 流程与活跃向量代次。候选版本未通过兼容性或同步完备性门禁时，活动版本指针必须保持不变（第 8 章与第 9.7 节验证；共享物理库下的 DDL 边界见附录命题 A.19，`ISSUE-005`）。

## 3.7 说明性案例

考虑如下精简人力资源本体声明：

```outline
outline Department = {
    id: Int,
    name: String,
    employees: Unit -> Employees
};

outline Employee = {
    id: Int,
    name: String,
    salary: Int,
    department: Unit -> Department?,
    suspend_access: String -> Unit
};

outline Employees = VirtualSet<Employee>{
    create: {name: String, salary: Int} -> Employee
};

let employees = __ontology_repo__<Employees>;
```

查询“研发部员工的平均薪资”写作：

```outline
employees
  .filter(e -> e.department().name == "Research")
  .avg(e -> e.salary)
```

同一表达式在进入底层引擎前同步生成四类可检查约束：（1）**I1 声明—模式**：`salary`、`department` 外键与 `suspend_access` 描述符在 `EntitySchema` 中一致挂载；（2）**I2 类型—查询**：可空边 `department()` 与数值聚合在 SQL 下推及流式回退上结果等价；（3）**I3 授权—执行**：自动提取 `Employee.read`、`Department.navigate` 与 `salary.avg` 算子义务，且后续若触发 `suspend_access` 须独立通过写侧审批与 `WRITE` 校验；（4）**I4 演化冲击**：一旦 `salary` 或 `department` 发生重命名或类型收窄，该查询或固化流程将在候选版本发布门处被静态标出。

## 3.8 本章小结

本章建立了 OG-ASEP 五组件架构（定义 3.1）、可执行本体世界静态签名 $\Sigma_W$（定义 3.2）、带版本身份的动态世界实例 $W_k$（定义 3.3）以及贯穿声明、查询、治理与演化的四项跨层一致性不变式 I1–I4（定义 3.4）。这一形式框架将结构化业务实体、非结构化向量知识、混合查询、受控行动、探索固化与版本发布纳入统一的语言控制面，同时通过附录命题 A.15、A.17 与 A.19 严格划定了静态签名与底层存储事务之间的理论边界。下一章将阐述支撑该控制面的 GCP 结构类型与约束推导基础。
