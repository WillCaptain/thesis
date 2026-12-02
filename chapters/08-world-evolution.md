# 第 8 章 世界编译、发布与演化

## 8.1 本章目标

前两章分别讨论运行中的混合查询授权与受控状态改变治理。本章研究 OG-ASEP 的版本与演化平面（$\mathcal{E}_{\text{evo}}$），覆盖三类相互耦合的演化对象：结构化 T-Box 模式演进（如电池分析世界 `battery-forecast` 历经 `v1`–`v43` 的 43 个版本快照）、已固化 VirtualSet 标准流程的使用点兼容性，以及非结构化混合向量知识库的代次发布与嵌入模型迁移。被执行的 World Outline、runtime action、固化流程、向量代次和 policy 必须属于一个**可识别、可追溯**的世界版本。

本章回答 RQ4：本体世界从编辑、编译、验证到发布时，如何发现并限制跨层不一致？核心观点是：

> 世界发布不是“源码能够通过类型推导”，而是把语言模块、schema、数据与向量代次迁移、权限策略、固化流程、运行时行为和恢复信息一起提升为不可混淆的 release。

Entitir 已实现 draft world compilation、三模块 published forest、request-scoped execution inference、revision-aware cache、已固化流程使用点重检以及知识库代次指针（`active_generation`）切换。本章先忠实描述这些已实现并经第 9.7 节验证的机制，再区分完整持久化 release manifest、独立数据库 schema 隔离（`ISSUE-005`）与跨存储事务回滚等后续演化目标。

本章内容分为两层：第一层是已落地的编译与门禁机制，包括 draft 编译、三模块类型门、请求级 execution ASF、使用点兼容性检查、`promoteToProduction` 对象级切换与知识库代次原子激活（整体协同机制如图 8-1 所示，并在第 9.7 节 `Track E4-A/B` 中通过 40 项模式变异与 12 项故障注入验证）；第二层是架构边界说明，例如默认 `buildRuntimeClone` 仍复用同一物理 repository（附录命题 A.18–A.19，`ISSUE-005`），因此内存态快照不污染不等同于底层关系表 DDL 的自动回滚。

![图 8-1　使用点感知的世界演化发布门与知识库向量代次原子切换机制](../figures/08-1-world-evolution-and-atomic-generation-gate.svg)

## 8.2 世界工件与版本身份

### 8.2.1 四类模块

一个可执行世界包含：

$$
W=(M_s,M_w,M_r,M_e),
$$

其中：

- $M_s$：共享 System Outline 与 VirtualSet 算子；
- $M_w$：实体、字段、关系、repository binding 和 world exports；
- $M_r$：published decision、trigger、action stub 与 executor；
- $M_e$：一次请求临时生成的 execution module。

draft 编译通常处理 $M_s+M_w$；published build 要求恰好形成 $M_s+M_w+M_r$ 三个 AST；执行时基于已发布 forest 另建只含 $M_e$ 的 request ASF，并从缓存连接前三个模块。

### 8.2.2 当前 fingerprint 与 revision

`WorldCompileService` 使用 SHA-256 摘要标识 world/runtime 源码组合；`DraftWorldCompileRegistry` 以 `worldId` 保存单调递增 revision，并将 revision 与 fingerprint 同时纳入 world forest 和 runtime infer cache key。

可抽象为：

$$
CacheKey=(worldId,revision,slot,hash(code,binding)).
$$

`invalidateWorld` 增加 revision，并删除该 world 的 forest 及 runtime infer cache。这可以阻止编辑缓存跨 revision 误用。

但当前 revision 是 JVM 内缓存代次，不是持久化 release version；fingerprint 也没有覆盖数据库 schema 状态、权限、外部 action descriptor、依赖版本和迁移结果。因此二者不能单独作为完整世界身份。

### 8.2.3 规范发布清单（Release Manifest）

> **定义 8.1（四模块世界工件与发布清单）**　可执行世界的源码与运行时由四类模块构成：$W=(M_s,M_w,M_r,M_e)$，分别对应共享系统模块、世界实体声明模块、已发布业务规则/行动模块以及单次请求级临时执行模块。一次完整版本发布的规范身份定义为十二元组：
>
> $$
> R=\langle id,parent,sourceHash,modules,exports,schemaHash,
> policyHash,actionHash,migrationHash,engineVersion,createdBy,time\rangle.
> $$

当前 `Entitir` 元数据层已持久化实体与运行时源码指纹及导出表，而跨重启的 `policyHash` 与 `migrationHash` 统一清单则作为完整发布治理模型的扩展契约（见表 8-1）。

## 8.3 Draft 编译

### 8.3.1 World forest

draft world 的基础编译过程为：

```text
System Outline + World Outline
    -> parse modules
    -> pre-register namespaces
    -> wire cached system module
    -> infer world AST
    -> finish forest fixed point
```

`cachedWorldForest` 只有在 worldId、revision 和 fingerprint 同时匹配时复用。无 worldId 时直接重新编译，不进入共享 registry。

### 8.3.2 Editor slot 与增量推导

`inferEditor` 支持 expression 等 editor slot，并可注入 entity receiver binding。优先路径只解析 runtime editor AST，将 system/world module 从缓存连接后推导；失败时尝试三模块完整路径或 expression fallback。

该设计降低每次编辑的重复推导成本，但存在一个报告边界：若 fast path 内部抛错，代码可能回退到另一条路径；只有最终 ASF 的 blocking diagnostics 才能决定编辑内容是否有效。路径成功不能由“没有抛出顶层异常”替代。

### 8.3.3 Draft 容错不等于发布通过

`compileWorldForest` 捕获异常并返回当前 ASF，便于编辑器继续提供诊断。因此 draft 编译是 resilient service，不是 fail-closed release gate。调用方若忽略 `allErrors()`，可能把不完整 forest 误认为成功。

本文要求显式状态：

$$
DraftResult=(forest,diagnostics,completeness,sourceHash).
$$

只有 `completeness=COMPLETE` 且无 blocking diagnostic 的结果才能进入发布候选。

## 8.4 Published forest gate

### 8.4.1 三模块约束

`buildPublished` 从 `PublishedMetaSource(entityOutlineCode,runtimeOutlineCode)` 构造 system、world、runtime 三模块 forest。若 AST 数量不是 3、解析抛错或存在非 warning 推导错误，则 `PublishedBuildResult.success=false`。

发布类型门可写为：

$$
TypeGate(R)\iff ASTCount(R)=3\land Errors_{blocking}(R)=\varnothing.
$$

输出还包含 source fingerprint 与 world export list，便于调用方记录构建证据。

### 8.4.2 Staged inference

`StagedForestInfer` 先注册模块 shell，复用已推导 System module，再依次推导 World 和 Runtime，最后执行一次 forest fixed point 解析跨模块 lazy placeholder。其依赖方向为：

$$
M_s\rightarrow M_w\rightarrow M_r.
$$

该顺序是模块可见性与缓存复用协议，不意味着用顺序规避 GCP 的兼容 join/meet 规则。任何 blocking error 都应阻断 release。

### 8.4.3 类型门的边界

`TypeGate` 能发现未定义成员、错误 receiver、模块 import/export 和 action body 类型问题，但不能证明：

- schema migration 不丢数据；
- 新权限没有扩大主体能力；
- action 外部 URL 或 local descriptor 与声明一致；
- 并发请求已切换到同一 release；
- published behavior 满足业务不变量；
- rollback 所需旧数据仍存在。

因此类型门是 promotion 的必要条件而非充分条件。它让第 3.6.4 节的 $Impact(\Delta\Sigma)$ 有一个语言前提：带 blocking diagnostic 的候选不能当作新的活动定义。类型门不计算 $Impact$ 本身，也不读取数据库里的行。

## 8.5 请求级执行隔离

### 8.5.1 请求级 ASF 不变式

> **不变式 8.1（已发布三模块语法森林与请求级执行隔离）**　已发布世界满足类型门 $\operatorname{TypeGate}(R)\iff \operatorname{ASTCount}(R)=3\land \operatorname{Errors}_{\text{blocking}}(R)=\varnothing$。对任意在线查询或探索请求 $q$，`inferExecutionOnPublished` 创建独立请求级 ASF 连接已缓存的 $(M_s,M_w,M_r)$ 而绝不原地修改已发布森林：
>
> $$
> \operatorname{ASTCount}(Published)=3 \quad \land \quad \operatorname{Infer}(q,Published)\not\Rightarrow \operatorname{Mutate}(Published).
> $$

### 8.5.2 内存引用隔离与共享存储边界

需要严格区分两个隔离层次：在语言与内存对象层，请求级 ASF 与 `promoteToProduction` 的同步指针切换保证了已发布 AST 不被污染且进程内版本引用原子更替；在物理存储层，`buildRuntimeClone` 默认复用同一 `EntitirRepository`，因此默认配置不构成数据库级多版本快照或物理 DDL 自动回滚（附录命题 A.19，`ISSUE-005`；生产级跨库隔离需显式注入独立影子库连接）。

## 8.6 世界变化分类与使用点冲击分析

### 8.6.1 六维世界差异与多维兼容性

> **定义 8.2（六维世界差异与使用点冲击集）**　旧版本 $R_0$ 与候选版本 $R_1$ 的结构与策略差异分解为六个正交分量：
>
> $$
> \Delta=\operatorname{Diff}(R_0,R_1)=\Delta_T\cup\Delta_E\cup\Delta_V\cup\Delta_A\cup\Delta_P\cup\Delta_D,
> $$
>
> 分别对应标量类型/可空性（$\Delta_T$）、正反向边与基数（$\Delta_E$）、原生 `Vector`/`~embed` 模型指纹与维度（$\Delta_V$）、行动签名（$\Delta_A$）、权限策略（$\Delta_P$）与物理存储迁移（$\Delta_D$）。兼容性按六元组 $\operatorname{Compat}(\Delta)=\langle source,type,data,policy,behavior,rollback\rangle$ 判定；单次编译通过仅覆盖 $source/type$ 维度。候选版本激活前必须对已发布使用点集合执行静态重检：
>
> $$
> \operatorname{Uses}(m)=\{runtimeActions,decisionTemplates,routines,queries,
> vectorGenerations,policies,suspensions,externalAdapters\}.
> $$

在实现上，系统将全部已登记的下游 `VirtualSet` 查询与第 7.10.6 节固化的参数化标准流程 $\rho$ 在候选签名 $\Sigma_{R_1}$ 上执行 GCP AST 静态重推导，于上线前精确定位因字段改名、类型收窄、边删除或枚举收缩引发的破坏性变更（第 9.7.1 节在 40 项受控 T-Box 变异上达到 `Precision = Recall = F1 = 1.0`）。

### 8.6.4 临时决策的模板化

第 7 章自由探索产生的临时决策运行工件只有在结果验证后才可进入 draft；`TemporaryDecision` 是论文对该跨组件工件的统一称谓。现有代码库已经提供 decision draft 保存、staging 编译和 production promotion，论文在此明确其模板化语义：不是复制一次 expression，而是抽象可复用的事件 pattern、precondition、参数、typed action body、effect summary、权限和负例测试。一次实例中的 entity id、时间、临时证据值和 session secret 必须被参数化或删除。

模板候选仍是普通未发布工件，必须重新通过类型、兼容性、policy、回归与审批 gate。其来源链应保留原 unknown event、参考 decision、人工修改和实际化结果，使系统的“自我演进”可解释、可撤销，而非直接修改 active runtime。这段语义属于 C5 的机制说明。它的评测不进入 RQ4 的通过条件，仍留在最后问题。

## 8.7 Schema migration 与数据安全

### 8.7.1 当前 DDL sync

第 5 章已经说明：world build 调用 `SchemaDdlSync.dropOrphanEntityTables`，再对新 schema 执行 `createTable`；repository 可补充缺列。这是 additive create 与 orphan cleanup 的组合，不是完整 migration engine。

尤其是删除 orphan table 可能在 world 构造时直接产生不可逆数据变化。类型推导成功不应自动授权这类 DDL。

### 8.7.2 Migration plan

本文要求 promotion 前生成显式迁移计划：

$$
Mig=\langle preconditions,steps,backfill,validation,
rollback,dataLossClass\rangle.
$$

每个 destructive step 必须要求独立审批和可恢复备份。列重命名、类型收窄、nullable→required、关系基数改变和实体删除必须有数据级验证，而不能被 `createTable if not exists` 掩盖。

### 8.7.3 双读或 shadow validation

对风险 release，可在隔离 schema 或数据 snapshot 上构造 shadow world：

$$
Shadow(R_1,snapshot(S_0))\rightarrow ValidationReport.
$$

在候选版本上线前运行代表性查询、决策预演、策略矩阵与迁移不变量检查。正如第 8.5.2 节所述，默认 promote 路径上 staging 与 production 共享同一 `EntitirRepository`（仅运行时内存对象分离，`ISSUE-005`），因此在未引入独立物理库连接或影子表之前，不能将默认 staging 路径等同于数据库级物理隔离。第 9.7.1 节在 6 类发布门阶段故障注入下验证了“门失败不推进生产版本指针（`ActiveAfter == R0-v43`）”，该结论精确界定于对象级引用与活动代次指针层。

### 8.7.4 原生向量代次原子发布与嵌入模型迁移

对于包含原生 `Vector` 与 `~embed` 的非结构化知识世界（如 `ontology-rag`），演化不仅涉及 T-Box 结构变更，还涉及文档更新与嵌入模型/维度变化。若直接在活动数据上原地覆写 `Chunk` 与向量列，会导致新旧模型的向量混存于同一相似度空间，或使在线查询读到只完成部分切分/嵌入的半成品状态。

为此，`ontology-rag` 在应用层实现了**代次原子发布协议**：

1. **候选代次隔离写入**：同步新文档版本时，将新的 `DocumentVersion`、`Chapter`、`Chunk`、`Mention` 与 `EntityRelation` 全部写入新的候选 `generation`，在线查询仍通过前置过滤绑定到当前 `active_generation`；
2. **嵌入完备性与源快照双核验**：在切换代次前，校验候选代次内全部 `Chunk` 均已生成符合统一指纹 $\mathrm{sha256}(\text{model\_id} \parallel \text{"\textbackslash n"} \parallel \text{revision})$ 与维度的向量，并再次核对上游源文档快照未在同步窗口内发生并发修改；
3. **失败关闭切换**：仅当全部校验通过时才原子更新 `active_generation`；任一环节失败则保持原有 `active_generation` 不变，构成第 8.10.3 节“失败不激活”性质在知识库代次层的一个具体工程实例。

同时必须明确物理存储的**非原地迁移边界**：Entitir 早期基于 `[Float]` 的向量模式与原生 `Vector`/`~embed` 模式不支持原地兼容，嵌入模型或维度变更同样不能依赖第 8.7.1 节的 additive `SchemaDdlSync` 自动演进，而必须通过新建世界或新建代次并从权威原文重新同步与嵌入完成迁移。

## 8.8 联合发布门与演化安全性质

### 8.8.1 多阶段发布门与原子指针切换

> **定义 8.3（多阶段联合发布门）**　候选版本 $R_1$ 获准晋升为生产激活版本当且仅当六个门控谓词合取成立：
>
> $$
> \operatorname{Promotable}(R_1)\iff
> G_{\text{type}}\land G_{\text{compat}}\land G_{\text{policy}}\land
> G_{\text{migration}}\land G_{\text{test}}\land G_{\text{approval}},
> $$
>
> 依次对应三模块无阻塞推导、下游使用点兼容重检、权限扩张审计、数据/向量代次完备性核验、回归套件通过与授权主体批准。通过后系统更新活动指针并按复合键 $(worldId,releaseId,engineVersion,policyVersion,codeHash)$ 失效旧缓存。

### 8.8.2 核心演化性质与回滚边界

> **性质 8.1（演化安全五项准则与失败不激活）**　受控世界演化围绕五项形式准则设计：
>
> 1. **发布封闭性**：$\operatorname{Published}(m,R)\Rightarrow \operatorname{FreeSymbols}(m)\subseteq \operatorname{Exports}(R)$；
> 2. **单次执行版本一致性**：$\operatorname{Start}(q,R_i)\Rightarrow \forall step\in q,\ \operatorname{Version}(step)=R_i$；
> 3. **门控失败不激活**：$\neg \operatorname{Promotable}(R_1)\Rightarrow Active'=Active=R_0$；
> 4. **非破坏迁移数据保持**：$\operatorname{Decode}_{R_0}(S_0)\simeq \operatorname{Project}_{R_0}(\operatorname{Decode}_{R_1}(\operatorname{Migrate}(S_0)))$；
> 5. **未审批权限不扩大**：$\operatorname{Cap}_{R_1}(p)\subseteq \operatorname{Cap}_{R_0}(p)$。

对于回滚操作，若 $R_1$ 尚未触发破坏性物理 DDL，可直接将活动版本或 `active_generation` 指针切回 $R_0$；一旦已发生破坏性表结构写入，则代码指针回退不等同于底层数据回退，须配合备份恢复或补偿迁移，且绑定于 $R_1$ 的挂起行动不得在 $R_0$ 上盲目复放。如表 8-1 所示，当前实现与第 9.7 节实验已完整验证准则 2（请求级 ASF 隔离）与准则 3（6 类发布门故障保持 `R0-v43`、6 类向量重索引故障保持 `g1` 且零混代向量），而跨重启完整清单、自动逆向 DDL 回滚与形式化权限格包含证明器则作为架构扩展边界保留。

## 8.9 实现覆盖与边界汇总

**表 8-1　世界生命周期与代次演化能力的验证状态**

| 能力 | 当前证据 | 状态 |
|---|---|---|
| system/world draft forest 与增量推导 | `compileWorldForest`、`StagedForestInfer`、`inferEditor` | 已实现 |
| revision-aware 编译缓存 | `DraftWorldCompileRegistry` | 已实现于 JVM 内 |
| published 三模块类型门与请求级隔离 | `buildPublished`、`inferExecutionOnPublished` | 已实现 |
| 下游查询与已固化流程的使用点 breaking-change 静态重检 | §8.6 AST 重推导 + `RoutineExecutor` 兼容性检查 | 已在 AST 可见资产上实现并在第 9.7.1 节经 40 项变异验证（`F1=1.0`） |
| 进程内原子切换与失败不激活门控 | `OntologyWorld.promoteToProduction` / `ReleaseGate` | 已实现并在第 9.7.1 节经 6 类故障验证（保持 `R0-v43`） |
| 非结构化知识库代次原子发布与指纹校验 | 候选 `generation` 写入 + 全量嵌入/源快照复核 + `active_generation` 切换 | 已实现并在第 9.7.2 节完成 6 类故障注入验证（保持 `g1`、零混代） |
| staging 独立数据库 schema 隔离 | 默认复用 `EntitirRepository`（命题 A.19，`ISSUE-005`） | 需调用方显式注入独立影子库实例 |
| 跨重启完整清单、自动逆向 DDL 回滚与跨版本挂起迁移 | 第 8.2.3 / 8.8 节形式协议 | 架构扩展边界 / 未来工作 |

## 8.10 本章小结

本章构建了 OG-ASEP 的世界编译与安全演化平面（$\mathcal{E}_{\text{evo}}$）：通过四模块分解与请求级执行隔离（定义 8.1、不变式 8.1）、六维差异与包含固化流程在内的使用点 AST 重推导（定义 8.2），以及多阶段发布门与知识库向量代次原子切换协议（定义 8.3、性质 8.1），确保破坏性模式演进与半成品向量重索引在上线前被阻断，同时忠实界定了进程内指针原子性与底层物理库事务之间的边界。至此，OG-ASEP 五个平面的理论模型与系统实现已全部建立；下一章将通过七条冻结实验轨道对其开展全面定量评估。
