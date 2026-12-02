# 第 7 章 受控行动、决策与治理

## 7.1 本章目标

第 6 章把 VirtualSet 混合查询计划提升为证据访问的授权对象。本章研究 OG-ASEP 的受控执行与溯源平面（$\mathcal{G}_{\text{auth+prov}}$）以及从探索态向固化态演进的机制（$\mathcal{C}_{\text{explore}\to\text{routine}}$）：一个类型正确、证据访问合法的决策，如何在不把 LLM 输出直接等同于真实世界命令的前提下改变本体状态、验证非结构化证据出处，并进一步请求外部系统实际化或将探索分析固化为可复跑流程。

本章的核心命题是：

> 安全本体决策必须同时约束决策能够读取的证据集合与能够引起的状态转换，并使授权、证据原文核验、确认、执行、暂停恢复和实际化共享同一身份与 provenance 链。

VirtualSet（QRC）前期伴随论文已解决**已求值选择查询到延迟行动入口的能力连续性**（通过接收者限定字段见证校验 `G1/G2` 成员资格并阻断关系重映射后的陈旧审批）[@zhang2026virtualset]。本章在此之上向前后两端补齐完整的双边界执行与溯源平面：在前端建立**查询求值与降级之前**的算子/出口级证据授权与逐条原文字符跨度核验，在后端建立智能体直接写隔离、主体绑定挂起恢复重检、真实提示注入运行时兜底以及开放探索轨迹向零 LLM 流程的受控固化算子（`Crystallize`），并严格区分已落地的运行时门禁与跨存储事务边界。

## 7.2 威胁模型与信任边界

### 7.2.1 参与主体

设主体集合为：

$$
P=P_{user}\cup P_{role}\cup P_{agent}\cup P_{service}.
$$

- `USER` 表示自然人操作者或审批者；
- `ROLE` 表示可复用的权限集合；
- `AGENT` 表示 LLM 或自动智能体；
- `SERVICE` 表示受控内部服务或流水线。

攻击者不必控制数据库。只要能够诱导 agent 选择错误字段、扩大查询范围、调用错误 action、重放恢复请求或利用 fallback 绕过授权，就可能破坏机密性或完整性。

### 7.2.2 三个世界边界

本文区分三个状态域：

1. **语言计划域**：尚未执行的 Outline/VirtualSet 表达式；
2. **本体世界域**：Entitir repository 中的模拟或数字世界状态；
3. **外部实际域**：HR、财务、设备、邮件等真实系统。

类型检查约束计划域；权限和 decision lifecycle 约束本体状态变化；event consumer、审批策略和外部适配器约束实际化。任何一层通过都不能代替下一层的授权。

### 7.2.3 不在本文自动保证的内容

本文不假设：LLM 的业务判断必然正确、审批者不会犯错、外部 listener 自动幂等、多个 repository 写入天然原子，或事件发布等价于真实系统已经执行。安全主张限定于明确给出的 guard 与状态转换边界。

## 7.3 Action 语义与执行面

### 7.3.1 三个持久化原语

本体持久化最终归约为三类标准 action：

$$
create:T_{set}\times Record\rightarrow T,
$$

$$
update:T\times Patch\rightarrow Unit,
\qquad
delete:T\rightarrow Unit.
$$

`create` 是集合级能力，`update` 与 `delete` 是实体级能力；三者均由 schema 显式 opt-in，而不是 repository 存在即自动开放。更高层领域 action 用 Outline body 或注册 descriptor 组合查询、导航和这些原语。

### 7.3.2 声明、注册与调用

一个 action 可执行至少需要：

$$
Executable(a,T)
\iff Declared(a,T)\land Registered(a,T)
\land TypeCompatible(a,T).
$$

其中 `Declared` 来自 World Outline/`EntitySchema`，`Registered` 来自 `ActionRegistry`，`TypeCompatible` 要求调用实参与 descriptor signature 兼容。当前运行时支持 local Java function、Outline action、URL action、wildcard standard action 和 resilient action。

### 7.3.3 规范行动引用与效果摘要

> **定义 7.1（规范行动引用与读写联合能力需求）**　为避免重命名或版本演进后旧权限误绑至新行为，受控行动采用包含版本与签名摘要的规范标识：
>
> $$
> \operatorname{ActionRef}=(worldVersion,ontology,scope,name,signatureHash).
> $$
>
> 行动效果摘要记为四元组 $\operatorname{Eff}(a)=\langle R,W,X,N\rangle$（分别表示证据读取能力集、本体写集合、外部实际化类别与宿主网络副作用；无法静态精确推导时取保守上界）。一次完整决策 $d$ 的联合能力需求定义为：
>
> $$
> \operatorname{Req}(d)=\operatorname{ReqEvidence}(d)\cup \operatorname{ReqActions}(d)\cup \operatorname{ReqActualize}(d),
> $$
>
> 其中 $\operatorname{ReqEvidence}(d)$ 由第 6 章定义 6.2 从证据查询 AST 提取，$\operatorname{ReqActions}(d)$ 与 $\operatorname{ReqActualize}(d)$ 分别约束本体状态变更与外部系统提交。

## 7.4 权限模型与职责分离

### 7.4.1 智能体写隔离与职责分离

Entitir 基础权限集为 `{READ, WRITE, DECIDE, ADMIN}`（支持 world、module 与 ontology 三级作用域及角色继承），并在授权层强制实施智能体写隔离：

$$
p.\text{type}=\text{AGENT}\Rightarrow \text{WRITE}\notin \operatorname{Perm}(p).
$$

智能体可持有 `READ` 与 `DECIDE` 以检索证据并提交决策提案（`INTENTION`），但任何状态写入必须经授权人类用户或预发布策略确认（`DECIDED -> EXECUTED`）。为防止绕过该分离原则，直接解释器调用、全局行动与挂起恢复入口均须纳入统一参考监视器。

### 7.4.2 策略判定与多执行点拦截

给定主体 $p$、联合需求 $\operatorname{Req}(d)$ 与会话上下文 $c$，策略判定点 $\operatorname{PDP}(p,\operatorname{Req},c)\rightarrow(decision,obligations)$ 在五个关键执行点强制拦截：查询终端算子、行动分派器、决策确认门、挂起恢复入口与外部实际化适配器。其中读侧细粒度算子/出口拦截由 `AuthorizationMonitor` + `FineGrainPolicy` 执行，写侧与恢复侧由 `OntologyWorld` 主体权限校验执行（第 9.6 节分别报告读侧、写侧与恢复侧阻断表现）。

## 7.5 Decision 生命周期

### 7.5.1 持久化 Decision 状态机

Entitir 的 `Decision` 实体具有如下状态转换：

```text
INTENTION --confirm--> DECIDED --execute--> EXECUTED
    |                     |
    +--reject----------> REJECTED
    +--withdraw--------> WITHDRAWN <---withdraw---+
```

更精确地：`reject` 仅允许从 `INTENTION` 进入 `REJECTED`；`withdraw` 可从 `INTENTION` 或 `DECIDED` 进入 `WITHDRAWN`；终态不可再次 withdraw。状态转换方法采用同步检查，registry 可将转换持久化。

### 7.5.2 模板执行与 Decision 对象不是同一概念

当前 Entitir 还存在 `DecisionTemplate`/`DecisionCenter` 的自动、手动、定时、ontology-change 和 upstream-decision 激活路径。这些路径可以产生 `DecisionOutcome` 并执行 action，但不应在论文中与持久化 `Decision` 的 `INTENTION → DECIDED → EXECUTED` 状态机混为一谈。

因此本文区分：

- **decision proposal**：带身份、证据快照和 action plan 的可审计对象；
- **template activation**：触发并运行预定义 decision logic 的调度事件；
- **decision execution**：通过授权后改变本体状态的 session。

统一模型要求自动路径也生成等价的审计节点，或能证明其属于预先批准的 published policy。

### 7.5.3 确认时重新验证

从生成 intention 到确认之间，本体状态、世界版本或权限可能改变。确认不能只检查 decision id 和 `DECIDE`：

$$
Confirm(p,d,s_t)
\Rightarrow
Permitted(p,d)\land Fresh(d,s_t)\land Preconditions(d,s_t).
$$

`Fresh` 至少比较 world version、相关实体 version 或 evidence snapshot；`Preconditions` 重新运行关键 guard。当前实现已有 status 检查和 `DECIDE` 权限，但完整的 stale-evidence 检测是论文提出的增强。

## 7.6 暂停与恢复

### 7.6.1 Resilient action

当 resilient action 缺少必需参数时，系统创建 `ActionSuspension`，发布 `AWAITING_INPUT`，并保存 session、target entity、descriptor 和 deadline。恢复时重新建立 session context，发布 `RESUMED`，执行 descriptor，再发布 `DONE` 或 `FAILED`。过期 suspension 在恢复或后台 sweep 时失败。

该机制避免把缺参直接解释为任意默认值，并保留跨交互 action 的关联身份。

### 7.6.2 授权连续性：实现切片与剩余缺口

`OntologyWorld.resumeAction(id, params, Principal)` 在回调前强制要求当前主体对目标 ontology 持有 `WRITE` 权限，并在 `EntitirAuthContext` 下发布参数；同时提供 `ENTITIR_RESUME_REQUIRE_PRINCIPAL` / `withResumeRequiresPrincipal()` 以显式拒绝仅携带文本标签的 `suppliedBy` 路径，且恢复审批（`approveRecoveredAction`）保持零执行副作用（第 9.6.1 节验证了合法主体恢复与越权主体恢复阻断，本地跨 Host 签署调用与重放防护见第 9.6.2 节）。与此同时，在多副本生产 IdP 代理场景及默认未开启强制开关时，仅含标签的恢复重载仍使 `ISSUE-003` 作为明确系统边界保留。

引擎层 `ResumptionEngine.resume` 仍可被内部路径以无 Principal 方式调用。若仅依赖历史 suspending principal 或泄露的 suspension id，不能证明恢复仍被授权。本文继续要求 continuation capability：

$$
K=Sign(suspensionId,principal,actionRef,worldVersion,
requiredParams,expiresAt,nonce).
$$

完整恢复须验证签名、主体绑定、expiry、一次性 nonce、action/version 未漂移以及当前权限；参数须重新经过类型与字段授权检查。上述 $K$ 是设计义务，不是已部署定理。

### 7.6.3 恢复安全性质

若恢复成功，则应存在合法 suspension 和当前有效授权：

$$
Resume(K,v)\downarrow
\Rightarrow Valid(K)\land Unused(K)\land
Authorize(subject(K),action(K),v).
$$

同一 continuation 的第二次使用必须失败，从而避免重复外部或本体效果。

当前引擎层已实现的关键切片是：带 `Principal` 的 `resumeAction` 在回调前复检目标 ontology 的 `WRITE` 权限，且批准动作本身不产生执行副作用。至于加密签名凭证 $K$、默认全局关闭仅含 label 的恢复入口以及跨版本挂起绑定，则仍属架构扩展边界（`ISSUE-003` 保持显式记录）。

## 7.7 模拟世界与事件实际化

### 7.7.1 本体写入与 provenance

标准 action 首先写入 Entitir repository，并发布包含 entity、operation、before/after field delta、session 和 provenance 的事件。`EntitirWriteContext` 区分 published 与 runtime 来源，并携带 risk 和 confirmation 标签；session summary 汇总一次 decision session 的全部 ontology changes、confidence 和最终状态。

这使外部 listener 能够根据整个 session 而不是孤立行事件决定是否实际化。

### 7.7.2 事件不是外部执行证明

Entitir 的 event bus 提供 typed actualization boundary，但事件发布本身并不证明：

- 外部 listener 已收到或持久化事件；
- policy 已批准；
- 外部系统执行成功；
- retry 没有造成重复效果；
- 本体状态与外部状态最终一致。

因此，本章只把 event-gated architecture 视为可实现审批的边界。若要主张可靠实际化，还需要 durable outbox、acknowledgement、幂等键、retry policy 和 reconciliation protocol。

### 7.7.3 两阶段实际化模型

本文定义：

```text
s --simulate(a)--> s'
  --approve(g)--> pendingExternal
  --actualize(x)--> externalCommitted
```

`simulate` 只改变本体世界；`approve` 由策略或有权主体产生不可抵赖 grant；`actualize` 由受信 service 执行。失败时必须记录本体结果、外部结果和补偿状态，不能把“已模拟”标记为“已在真实世界完成”。

## 7.8 失败原子性与并发

### 7.8.1 当前边界

单个 `create`、`update`、`delete` 直接调用 repository 并随后发布事件。一个 decision session 可以执行多个 action，但当前接口没有给出跨 action、跨表和事件发布的统一事务契约。中途失败可能留下部分本体变更。

因此不能宣称：

$$
DecisionFailure\Rightarrow State'=State.
$$

除非具体 repository/action 组合提供事务或补偿证据。

### 7.8.2 目标性质

对原子 decision，目标是 all-or-nothing：所有 action 成功时，`Exec(d,s)` 返回
`(s', events)`；任一 action 失败时返回 `(s, failed)`，且原状态不发生部分改变。当前接口没有跨 action、跨表和事件发布的统一事务，所以这条 all-or-nothing 是目标陈述。中途失败可以留下部分本体变更，直到某个 repository 与 action 组合给出事务或补偿证据。

对无法原子的外部流程，应使用 saga/compensation，并显式报告 `PARTIALLY_ACTUALIZED`，而不是伪装为回滚成功。

### 7.8.3 并发与陈旧确认

若两个 decision 基于相同实体版本并发确认，后执行者可能覆盖先执行者。应采用 optimistic version、compare-and-set 或 serializable transaction，使 action 的 precondition 与写入成为同一并发控制单元。

## 7.9 安全性质

### 7.9.1 无直接 agent 写入

对所有 agent principal：

$$
Write(p,a)\downarrow\land p.type=AGENT
\Rightarrow ConfirmedDecision(a)\lor PublishedPolicy(a).
$$

当前禁止授予 `WRITE` 是实现基础；证明该性质还需覆盖解释器、repository、global action、decision-driven action 与 resumption 全入口。

### 7.9.2 读写联合最小权限

每次 decision 执行必须同时满足：

$$
ReqEvidence(d)\cup ReqActions(d)\subseteq Cap(p,c).
$$

这避免主体虽无权直接读取敏感字段，却借助 action 的返回值或条件分支间接推断；也避免具有读取权的 agent 自动获得相同 ontology 的写权。

### 7.9.3 完整 provenance

对每个持久化变化 $\Delta$，应能追溯到唯一执行链：

$$
Trace(\Delta)=
(principal,decision,template,evidenceHash,actionRef,
worldVersion,session,confirmation,event).
$$

缺少其中关键节点的变化必须被标记为 direct/legacy write，而不能错误归因于某次 confirmed decision。

### 7.9.4 实际化不可绕过

对需要外部实际化的效果 $x$：

$$
ExternalCommit(x)\Rightarrow
Approved(x)\land IdempotentKey(x)\land Audited(x).
$$

该性质属于 Entitir 与外部 adapter 的联合系统性质，不能仅由语言类型检查证明。

### 7.9.5 证据原文核验与防过推门禁

> **定义 7.2（非结构化证据逐条原文跨度核验门禁）**　在混合向量知识库世界（如 `ontology-rag`）中，对智能体引用的每一条检索证据断言 $h$，运行时核验谓词定义为：
>
> $$
> \operatorname{Verify}(p,h)\iff \operatorname{ExistsSource}(doc\_id,ver,gen)
> \land \operatorname{MatchesSpan}(h.\text{text},offset)
> \land \operatorname{Authorized}(p,doc\_id).
> $$

`ontology-rag` 在协议层结合 RSA/HMAC 签名宿主调用、PostgreSQL 重放索赔表、按文档 opt-in ACL 与 `ontology_rag_verify` 实施亚毫秒级逐条核验：凡字符偏移跨度越界、原文失配、跨代次过期引用或无权读取的断言均在门禁处拒绝，并显式区分“同片段共现提及（shared `Mention`）”与“实体等价”，阻断跨实体类型同名语义漂移（`graph-kind-drift`）。

上述性质对照表 7-1 具有清晰的覆盖层次：无直接 agent 写入在授权 API 层由 `validateAgentWrite` 保障、在 `executeAction` 层由 `WRITE` 检查保障，而默认无主体解释器入口、直接 repository 调用与默认未强制关闭的 label 恢复重载则如实记录于 `ISSUE-001` 与 `ISSUE-003`。读写联合最小权限方面，`AuthorizationMonitor` 结合 `FineGrainPolicy` 在 lowering 前拦截未授权字段、关系边、聚合算子与导出出口（第 9.6.1 节与数据库 RLS 及 SQL AST 检查器开展受控对比），但可选钩子在未配置为失败关闭时仍默认允许。完整 provenance 具备会话级变更事件，尚未将九元轨迹强制固化为每次物理写入的不可绕过约束；外部实际化幂等性则依赖适配器协同。第 9.6 节（RQ3）将查询拒绝、行动拒绝与恢复拒绝分开统计，而第 7.10 节的未知事件与流程固化（C5）则严格单列于第 9.9 节评测，不并入上述标准治理分母。

## 7.10 开放世界未知事件演化与分析探索轨迹固化（C5）

本节阐述贡献 C5（算子 $\mathcal{C}_{\text{explore}\to\text{routine}}$），严格独立于 RQ3 标准治理评测。在 OG-ASEP 架构下，开放世界探索向常规确定性能力的转化共享同一 `(前置守卫, 类型化步骤图, 后置契约)` 结构，并具化为**行动侧**与**分析侧**两类同构实例：第 7.10.1–7.10.5 节定义行动侧未知事件从受限临时决策（`TemporaryDecision`）向标准决策模板的演化闭环；第 7.10.6 节给出分析侧多跳诊断会话向零大模型参数化标准流程（`ParameterizedRoutine` $\rho$）的剪枝固化算子 `Crystallize`，并在第 9.9 节（`Track E6`）完成定量实证评测。

![模拟本体世界与真实世界的双闭环架构](../figures/07-1-simulated-real-world-closed-loop.svg){#fig:simulated-real-world-loop width=100%}

如图 7-1 所示，系统包含两个相互约束但不可混同的闭环。**状态闭环**把真实事件解释为本体世界状态，在仿真与审批后才通过 action actualize 到真实世界，并以外部结果回流和 reconcile 校准世界状态；**演化闭环**把未知事件产生的临时决策作为经验，经结果验证、回归测试、策略复核和版本化发布后加入标准 decision/action 库。前者解决“模型是否持续对应现实”，后者解决“系统如何在不在线篡改生产策略的前提下学习新事件”。

### 7.10.1 预定义决策的开放世界缺口

预定义 action 和 decision template 能覆盖已知事件类型，但真实世界不是封闭枚举。设事件 $u$ 到既有模板集合 $D$ 的匹配函数为 $Match(u,D)$。当最高匹配置信度低于阈值时：

$$
\max_{d\in D}Match(u,d)<\theta,
$$

系统不应强行命中语义不合适的 decision，也不应允许 agent 直接越过治理层执行任意 action。本文把这种情况称为 **unknown-event gap**。

### 7.10.2 经验检索与候选合成

现有系统已经实现分级匹配与受控自由探索；本文将跨库实现抽象为以下流程：

```text
unknown event
  -> retrieve similar events, decisions and actions
  -> synthesize a typed VirtualSet expression
  -> GCP type/receiver check
  -> capability, effect and resource check
  -> execute only in the ontology simulation world
  -> produce a temporary decision candidate
```

检索结果只是生成证据，不是执行授权。每条参考经验必须携带其 world version、适用条件、结果、审批状态和 provenance；失败、被拒绝或来自不同 schema version 的 decision 不能与已确认成功经验等权使用。

候选表达式 $e_u$ 可以重用相似 decision 的 action 结构，但必须在当前 World Outline 上重新推导：

$$
Candidate(u)=Infer_S(Generate(u,Retrieve(u,H))).
$$

VirtualSet 与 GCP 在此提供重要但有限的保证：不存在的字段、关系、错误 receiver、非法 action signature 和部分错误组合可在执行前拒绝。它们不保证检索到的经验与新事件在业务语义或因果关系上等价。

### 7.10.3 临时决策与仿真隔离

类型和权限检查通过的表达式先在本体仿真世界执行，其结果在本文统一记作 `TemporaryDecision`（这是对跨组件运行工件的论文级抽象，不要求代码中存在同名类）：

$$
TD=\langle event,evidence,retrievedCases,expression,
inferredType,effects,simulationResult,risk,confidence,releaseId\rangle.
$$

`TemporaryDecision` 不是普通查询结果，也不是现实世界命令。它必须进入第 7.5 节的确认流程；未批准时不得 actualize。高风险、超出既有 effect envelope 或涉及新外部目标的候选应要求更高级别审批，必要时禁止自动 promotion。

### 7.10.4 从临时决策到标准决策

一次被批准并成功实际化的临时 decision 只能成为**学习样本**，不能立即成为标准模板。否则一次偶然正确、审批失误或攻击样本会永久进入策略面。

本文从已有审批与版本发布机制中归纳受控固化条件：

$$
PromoteTD(td)\iff Approved(td)\land OutcomeVerified(td)
\land RegressionPassed(td)\land PolicyReviewed(td)
\land Versioned(td).
$$

满足条件后，系统从临时表达式抽象事件 pattern、precondition、typed action body、effect summary、权限需求和测试样例，形成 draft decision template，再通过第 8 章的 compile、impact analysis、approval 和 release promotion。由此得到：

```text
experience -> draft template -> validate -> publish -> future matching
```

这构成一种**人机协同、验证驱动的决策系统自我演进**，而不是不受控的在线自修改。

### 7.10.5 闭环性质

完整闭环为：

$$
Event\rightarrow Match\rightarrow Explore\rightarrow Simulate
\rightarrow Approve\rightarrow Actualize\rightarrow Verify
\rightarrow Learn\rightarrow Publish\rightarrow Match.
$$

闭环成立需要四类保证共同满足：GCP/VirtualSet 的结构正确性、capability 的访问与效果约束、仿真—审批—实际化隔离，以及第 8 章的验证发布机制。缺少任何一环，都只能称为自由生成或经验缓存，不能称为安全自我演进。

### 7.10.6 结构化分析探索向参数化标准流程的固化算子

> **定义 7.3（分析探索轨迹固化算子 $\operatorname{Crystallize}$）**　给定分析主题 $Topic$、世界活数据画像 $\Pi_{\text{prof}}(W_k)$、探索会话求值轨迹 $\tau_{\text{vs}}$ 与人机协同消歧绑定 $B_{\text{HITL}}$，固化算子编译生成绑定于当前世界修订号 $rev_W$ 的参数化标准流程 $\rho$：
>
> $$
> \operatorname{Crystallize}\big(Topic,\; \Pi_{\text{prof}}(W_k),\; \tau_{\text{vs}},\; B_{\text{HITL}}\big)
> \longrightarrow
> \rho = (\text{params},\; \mathrm{DAG}_{\text{VirtualSet}},\; \text{precond},\; rev_W).
> $$

该编译过程包含四个确定性阶段：

1. **无效与死分支轨迹剪枝**：剔除探索阶段触发类型错误（如 `E000012`）、空表误探或未被最终结论引用的冗余步骤，保留最小有向无环 `VirtualSet` 依赖图 $\mathrm{DAG}_{\text{VirtualSet}}$；
2. **人机粒度消歧参数化**：将自然语言中的多义口径固化为显式类型化参数槽（例如在 `battery-forecast` 审计中，“22号/50号”同时存在整包 `BatteryPack` 与包内电芯 `BatteryCell` 等三种合法粒度解释，经人工确认锁定整包粒度后沉淀为类型化参数契约）；
3. **画像非空前置守卫生成**：依据 $\Pi_{\text{prof}}(W_k)$ 自动注入集合非空断言 `NON_EMPTY_COLLECTION`（防止对空表执行查询并误判为“无异常”）；
4. **零大模型复跑与演化联动**：后续新数据批次直接执行 $\mathrm{DAG}_{\text{VirtualSet}}$（运行时大模型调用次数 $N_{\text{LLM}}=0$），且 $\rho$ 自动纳入第 8 章 T-Box 演化的静态使用点保护集。本研究在 `org.twelve.entitir.ontology.routine` 包中完整实现了 `RoutineCrystallizer`、`ParameterizedRoutine` 与 `RoutineExecutor`，并在第 9.9 节（`Track E6`）独立评测。

## 7.11 实现覆盖与前期工作边界

**表 7-1　双边界受控执行与探索固化能力的验证状态**

| 能力 | 核心实现组件 | 验证证据 | 状态 |
|---|---|---|---|
| 标准写动作显式开关与行动注册 | `EntitySchema`、`ActionRegistry`、`ActionDescriptor` | 运行时行动契约回归 | 已实现 |
| 求值后选择集至行动入口的能力连续性（QRC） | 接收者限定依赖归属与 `G1/G2` 见证校验 | 前期伴随论文 QRC 960 例能力矩阵与 `Northwind` 验证 [@zhang2026virtualset] | 前期伴随基础（不重复计分） |
| `AGENT` 直接写禁令与 `DECIDE` 生命周期 | `PermissionRegistry`、`DecisionExecutor` | 权限单测 + 第 9.6.1–9.6.2 节越权直写与提示注入拦截 | 已实现并验证 |
| 读侧字段/边/算子/出口前置拦截 | `AuthorizationMonitor`、`FineGrainPolicy` | 第 9.6.1–9.6.2 节确定性对比（`24/24`）+ 真实提示注入阻断（`22/22`） | 已实现并验证（保留 `ISSUE-001` 默认开关边界） |
| 挂起行动主体绑定恢复重检 | `ResumptionEngine`、`resumeAction(..., Principal)` | 第 9.6.1 节合法/撤权恢复验证 | 已实现并验证（遗留纯标签重载记为 `ISSUE-003`） |
| 签名调用、重放防护与逐条原文核验 | Signed Host、PG 重放索赔表、`ontology_rag_verify` | 第 9.6.3 节 `12/12` 对抗核验 + `42/42` PG16 套件 | 已实现并验证 |
| 未知事件行动侧演化骨架（C5 写侧） | 经验分级路由、决策草稿与晋升门控组件 | 组件回归（开放环境防污染依赖人工审批） | 受控演化框架 |
| 探索轨迹剪枝固化与零 LLM 复跑（C5 分析侧） | `RoutineCrystallizer`、`ParameterizedRoutine`、`RoutineExecutor` | 第 9.9 节 `Track E6` & `E6-B`（真实探索剪枝 `75.0%`，`seed99` 零 LLM 加速 `62.7x`） | 本文新增实现并独立验证 |
| 跨多表行动统一事务与持久化外部发件箱 | 外部适配器协同责任 | 架构边界分析 | 未来工作 |

在前期工作归属上，VirtualSet（QRC）伴随论文验证了已求值关系选择查询与延迟行动之间的接收者能力连续性（960 例六条件能力矩阵、`Northwind` 78 例 `G2` 见证校验及 40 例本体重映射审批演化）[@zhang2026virtualset]；本论文不重复申报该 QRC 实验矩阵，而是新增**求值前读侧算子/出口授权**、智能体提示注入对抗防御、撤权恢复拦截、非结构化逐条原文跨度核验及 `Crystallize` 流程固化闭环，并在第 9.6 节与第 9.9 节分别严格隔离评测 RQ3 与 C5。

## 7.12 本章小结

本章建立了 OG-ASEP 的双边界治理平面（$\mathcal{G}_{\text{auth+prov}}$）与开放探索固化机制（$\mathcal{C}_{\text{explore}\to\text{routine}}$）：通过规范行动引用与联合能力模型（定义 7.1）、智能体写隔离与带主体恢复重检、亚毫秒级逐条原文跨度核验（定义 7.2），把安全控制同时施加于证据获取与状态变更两侧；进而通过同构双实例与 `Crystallize` 编译算子（定义 7.3），将高开销的自由多跳探索转化为带非空守卫的零大模型参数化标准流程。下一章将研究当本体模式与嵌入模型随时间演进时，如何通过版本与代次发布门保障下游查询、固化流程与知识索引的持续一致。
