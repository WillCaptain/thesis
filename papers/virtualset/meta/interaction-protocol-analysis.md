# Interaction-Protocol Analysis：贪婪逐步 vs 整块发射 × 全局打底

> **Status**: ANALYSIS v1.0 — 2026-06-05
> **Owner**: papers/virtualset session
> **目的**:为 §6 agent loop / §8 evaluation 的改写提供 anchor。回答"LLM 怎么与 outline/GCP 交互才最准"这一设计问题,并把它落成代码改动点 + 评估 RQ。
> **代码证据来源**(`github/entitir`):
> - `aip/src/main/java/org/twelve/entitir/aip/tool/EvalExpressionTool.java`(`ontology_eval`,返回 `can_chain` 闭包)
> - `aip/src/main/java/org/twelve/entitir/aip/tool/GetMembersTool.java`(闭包/成员呈现)
> - `aip/src/main/java/org/twelve/entitir/aip/WorldSystemContext.java`(系统提示 + `worldSection()` 全局上下文)
> - `aip/src/main/java/org/twelve/entitir/aip/world/WorldAgentLoop.java`(tool-call loop)
> - `aip/src/test/java/paper/ExperimentB1_GuidedClosure.java`(协议一硬保证白盒)
> - `aip/src/test/java/paper/ExperimentB2_BlockLevelInference.java`(协议二段落级推导白盒)
> **关联**:`../06-agent-loop.md`(§6 六阶段 loop)、`../08-evaluation.md`(§8 design)、`../QUALITY-ASSESSMENT.md`、thesis §5.1.3(协议一/协议二定位)

---

## 1. TL;DR

1. **当前实现 = 协议一(先导式遍历 / guided closure)**,即"贪婪逐步 + 每步预呈现闭包"。它给**硬保证**:LLM 只能从预呈现的合法集里选,标识符幻觉由构造不可能(B1:链终态合法率期望 100%)。
2. **`EvalExpressionTool` 现在已经双能**:既接受整链表达式(整块发射),又对 collection 结果返回 `can_chain`(逐步闭包)。所以"换协议"本质是改 **agent 交互策略(系统提示 + loop driver)**,不是改类型引擎。
3. **关键洞见:交互被两条正交轴决定**——
   - **context 轴**:增量发现 vs 一开始就给全局 schema。
   - **emission 轴**:贪婪逐步闭包制导 vs 整块写完再静态推导。
   贪婪的近视弱点根源在 **context 轴**,不在 emission 轴。所以"全局打底"可以正交地治近视,同时 emission 轴一步不松、硬保证原样保留。
4. **决策:三个轴向选择都"提供两种 + 设默认",不做单选。**
   - context:默认**全局骨架打底**(大世界分层,小世界全量)。
   - emission:默认**贪婪+闭包制导**(扛硬保证头条),**整块发射**作为可选部署优化(扛延迟/成本)。
   - 理由见 §5:这不是和稀泥,是被"硬保证头条 + 部署变体 + §8 ablation 必需 + eval 工具已双能(零额外成本)"四件事强制。
5. **协议一与协议二不是二选一,而是按代码所在位置(locus)分工**:协议一守可枚举的本体导航面(硬保证),协议二守不可枚举的自由代码(lambda 体/谓词,静态块推导,零标注检出 ≥90%)。**替换式地用协议二取代协议一会交出硬保证这个核心差异点**,使论文塌向 TypeChat/PICARD 那类已被引用的 prior art。

---

## 2. 背景:当前实现就是协议一

`WorldSystemContext.BASE_PROMPT` 强制一套"层层发现、每步工具校验"的流程:

```
ontology_get_variables → ontology_search → ontology_get_members → ontology_eval(can_chain)
```

核心原则写死为 **Zero-Hallucination(ABSOLUTE)**:"你对本世界标识符没有任何先验知识……工具是 single source of truth"。`ontology_eval` 对 collection 结果回灌 `can_chain`(下一步合法算子 + edge call_syntax),LLM 据此再写下一步。这就是论文 §6 Phase C "compute closure → emit one step → type-check → loop" 的代码现身。

**这套设计当前是 lazy 的(按需发现),不是 eager 的(全局打底)**:`get_variables` 对大世界只返回 module 摘要,`get_members` 按实体按需拉。动机是大世界 scalability。`worldSection()` 只给 module/entity 概览 + decision templates + global actions + concept hierarchy,**不含每个实体的全字段/edge 明细**。

---

## 3. 核心洞见:两条正交轴

| | **emission = 贪婪逐步(闭包制导)** | **emission = 整块发射(静态推导)** |
|---|---|---|
| **context = 增量发现** | 现状(协议一 lazy)。硬保证;但近视 + O(L) 往返 | 退化成 TypeChat 式 compile-retry,且无全局——最差组合 |
| **context = 全局骨架打底** | **准确性最佳 + 保住硬保证**(推荐默认) | 意图对齐最好 + 延迟/成本最低,保证退成 catch-after-emit |

要点:**贪婪的"近视"来自 context 轴**(没看到大局),不是 emission 轴的固有缺陷。给全局骨架直接治近视,而 emission 轴仍可保持闭包制导的硬保证。用户原话——"发挥 future this 优势、每步强类型校验、上下文还少"——成立,前提是 context 给的是**骨架**而非 full-dump(见 §6 caveat)。

---

## 4. 三档配置(供 §8.7 三列报告 + 新 ablation)

- **A. 全局打底 + 贪婪逐步**:准确性最佳、**硬保证(HALL≈0、链终态 100%)**、仍 O(L) 往返。→ substrate-only 头条配置。
- **B. 全局打底 + 整块发射**:意图对齐最好、延迟/成本最低、保证退成 catch-after-emit。→ deployment 优化变体。
- **C. 全局打底(共同前置)**:三种 emission 风格的共同增益,正交,先做。

**四格 ablation(§8 新增 RQ)**:context(增量 / 全局骨架)× emission(贪婪 / 整块),报每格 EX@1 / EX@5 / HALL / CONV-ROUNDS / LATENCY p50/p95 / COST。这是设计旋钮对比,**不违反 §8.6 pre-registration 纪律**(不是预测结论),且**不依赖 DLI arXiv**——可立即开跑。

---

## 5. 决策:贪婪 vs 整块 —— 都提供,默认贪婪+全局打底

被四件事强制,非单选:

1. **贪婪档是硬保证头条的唯一来源。** §8.7 substrate-only 栏要报 HALL≈0 / 链终态 100%,只有闭包制导贪婪发射能由构造给出。只 ship 整块 → substrate-only 退成 catch-after-emit → 差异点丢失,W5 overclaim 风险复发。
2. **整块档是延迟/成本优化的部署变体。** 需要它存在才能报 Pareto、讲"也有更省模式"的工程故事。
3. **"都有"本身就是那条 ablation。** §8 反正要做对比,代码无论如何都要支持两条。
4. **几乎零维护成本(决定性)。** 两条路除 loop driver 外完全共享:同一 GCP 引擎、同一 `EvalExpressionTool`、同一闭包计算。贪婪=每步读 `can_chain` 调一次 eval;整块=整表达式调一次 eval。`EvalExpressionTool` 已两个都吃。所以"都给"是一个 config flag,不是两套引擎。

**默认 = A(全局骨架 + 贪婪闭包制导);可选 = B(全局骨架 + 整块);一个 policy flag 切换。**

---

## 6. Caveat(写代码与写论文都要钉住)

1. **别 full-dump,要分层。** 全灌整个 outline schema 会把 lazy 设计本要避免的 context 膨胀请回来:小本体(HR)无碍,工业大世界(1000+ 实体)会爆上下文/稀释注意力。给**全局骨架**(module → entity → collection 名册 + 一行描述 + edge 拓扑),而非每实体每 field/synonym/hint。骨架供规划,闭包供每步精确成员。实现:`worldSection()` 加结构骨架层,小世界全量、大世界骨架。
2. **全局打底不削弱硬保证,但要改 framing。** 保证来自**发射端**(从呈现闭包里选 / GCP 每步校验),不来自"藏 schema"。但 BASE_PROMPT 现把 zero-hallucination 卖成认识论叙事("你没有任何先验知识")——一旦全局打底,这套说辞软化。论文里**重述为机制性的**:守护在发射/推导时由类型引擎强制,与 LLM 看过什么无关。这个版本更强、更难被 reviewer 挑(保证不依赖信息隐藏)。
3. **全局打底治准确性,不治延迟/成本。** 贪婪逐步仍付 O(L) 往返。所以延迟/成本之争交给 emission 轴(整块),与准确性之争(已被全局打底解决)解耦。
4. **协议一/二按 locus 分工,别替换。** 协议一守可枚举本体导航面(硬保证);协议二守不可枚举自由代码(lambda 体/谓词,B2:静态块推导,检出 ≥90%、假阳 ≤2%、≤100ms,定位"零标注 × 静态检测",对照 mypy/pyright 零标注 <10%)。任一表达式都同时用到两者(导航链 = 协议一,链里的 lambda 体 = 协议二)。

---

## 7. 对 VirtualSet 论文的具体改写点

- **§6 Phase C**:现写法是"每 chain step 呈现闭包、LLM 吐一步"。改为**双模式**:默认贪婪闭包制导(保留现叙述),新增整块发射模式("整表达式 → GCP 静态推导 → 结构化 GCPErrCode 修复")。**§6.0 substrate/deployment 架构分离 + W6 根治必须原样保留。**
- **§6 framing**:把 zero-hallucination 从认识论措辞改为机制性表述(见 §6 caveat 2)。
- **§4/§5 C1 叙事**:整块发射**比贪婪更能展示 future `this`**——它是"一次静态扫描即可精确定位 `.assignedLaptop().returned` 中 `returned` 不在 Laptop 上"的可见原因。把 future `this` 从幕后(驱动闭包重算)搬到台前(驱动整链 per-step 精确报错)。
- **§8.7 三列报告 + 新增 ablation 轴**:在现有 substrate-only / +A.0 / deployment-stack 之外,加 context×emission 四格(§4)。
- **§9 related work**:用"协议一硬保证 + 协议二静态块推导"的 locus 分工,把 VirtualSet 与 TypeChat / PICARD / Synchromesh / self-debug 区隔开——它们只有协议二那一档(catch-after-emit),没有协议一的 by-construction 硬保证。

---

## 8. 代码改动点(`github/entitir`)

- `WorldSystemContext.worldSection()`:加结构骨架层(分层:小世界全量 entity 字段/edge,大世界 module→entity→collection 骨架)。
- `WorldSystemContext.BASE_PROMPT`:软化 zero-hallucination 认识论措辞为机制性表述;增加 emission-mode 说明。
- loop driver(`AIPDecisionOrchestrator` / 相关 agent loop):加 `emissionPolicy ∈ {GREEDY_CLOSURE, WHOLE_BLOCK}` config flag。`EvalExpressionTool` / `GetMembersTool` / `can_chain` 闭包计算**不动**。
- paper 实验:复用 `ExperimentB1_GuidedClosure`(协议一)、`ExperimentB2_BlockLevelInference`(协议二),新增 context×emission 四格 end-to-end 实验。

---

## 9. 红线

- ❌ **不替换式地用整块取代贪婪** —— 交出硬保证 = 交出核心差异点。
- ❌ **不 full-dump 整 schema** —— 大世界 scalability 回归问题。
- ❌ **不破坏 §6.0 substrate/deployment 分离与 W6 根治**。
- ❌ **不在实测前写四格结果 narrative**(§8.6 pre-registration 纪律)。

---

## 9b. 实验 TODO（抗打防线，design-only，跑前不写结果）

> 红线复述:这些是 design,**不预测数字、不写 Expected pattern**(§8.6 pre-registration / W3)。先跑、再看、再写结论。

**头条判别实验(对强基线,赢点所在):**

- [ ] **RQ6 RS-VIOL — 多跳 receiver 级越界率**:构造 trap-query 套件,每题含一个"全局合法但当前 receiver 非法"的诱饵标识符(`.computer().first().serial_num` 错放 Employee 一类)。对 VirtualSet vs B1(constrained-decoding 路径)/ B8(TypeChat)/ **B9(typed-codegen,最硬对手)** 测 RS-VIOL。在 Spider/KQA Pro 翻译 schema 上构造(去混淆)。
- [ ] **RQ7 SCHEMA-EVOL-CONSIST — 活源一致性**:定一条 schema 演化序列(加/改名/删字段),不给基线 regen,测 accept/reject 与演化后 schema 的一致率。VirtualSet(live)vs B9(build 期快照)。
- [ ] **B9 typed-codegen 基线搭建**:GraphQL/Prisma 式生成带类型 fluent client,作为 RQ6/RQ7 的导航+类型+快照 cell 对手。

**主准确率与可靠性(原 §8 矩阵):**

- [ ] RQ1 HALL 单跳标识符合法性(sanity,非差异点)
- [ ] RQ2 EX@1/EX@5 端到端,8+1 基线 × 3 数据集 × 3 模型 × 3 seed
- [ ] RQ3 substrate-only / +A.0 / deployment-stack 三列分解
- [ ] RQ4 LATENCY p50/p95 / COST / PATH-COVERAGE / CONV-ROUNDS
- [ ] RQ5 N=12 developer study(并测 P4 零预期:加新实体+edge 到可查的改动行数/regen 步数,VirtualSet=0 vs B9=N)

**协议 ablation(本文档 §4 四格):**

- [ ] context(增量发现 / 全局骨架打底)× emission(贪婪闭包 / 整块发射)四格,报 EX@1 / HALL / CONV-ROUNDS / LATENCY / COST

**复杂世界 eligibility 校验(§8.2,跑 RQ6/RQ7 前置):**

- [ ] 确认语料满足:≥3 跳变 receiver 导航路径、跨类型同名字段碰撞、cardinality/nullable 多样、定义好的演化序列。**用既有公开语料校验,不新建定制世界**(W8)。

## 10. 决策日志

| 日期 | 作者 | 变更 |
|------|------|------|
| 2026-06-05 | papers/virtualset session × 作者 | 初稿。基于 entitir 真实代码(B1/B2 + EvalExpressionTool + WorldSystemContext)确立:交互被 context×emission 两正交轴决定;全局打底为无条件净赢;贪婪 vs 整块"都提供 + 默认贪婪+全局打底";协议一/二按 locus 分工不替换。落成 §6/§8 改写点 + 四格 ablation RQ。 |
