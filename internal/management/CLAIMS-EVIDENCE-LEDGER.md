# 博士论文主张—证据账本（2026-11-24 实验冻结收口版）

本账本用于严格管理博士论文各项学术主张、已发表基础、系统实现证据、正式冻结实验与保留边界之间的对应关系，防止将会议论文既有贡献或超出实验范围的推论误写为本文结论。证据等级采用第 9 章统一词汇：`Published`、`Regression`、`Experiment`、`Case`、`Unverified`。

---

## 1. 核心主张与证据映射总表

| 编号 | 核心主张 | 当前状态 | 生产代码与机制证据 | 博士论文冻结实验证据（`experiments/og-asep-20261123/results/`） | 严格保留边界 |
|---|---|---|---|---|---|
| **C0** | Outline 可作为统一语言连接结构化/非结构化模式、混合查询、行动、决策与治理（OG-ASEP） | **已实现并验证** | `OntologyWorld`、`OntologyRagWorld`、`Vector`/`~embed`、`EntitySchema` | `Track E1–E6`、`E2-D/E`、`E3-C`、`E4-C`、`E6-B` 跨双企业世界与双公开多跳基准联合验证 | $\Sigma_W$ 为统一语义签名，不替代外部物理存储引擎 |
| **C1** | 统一平面显著降低跨层演化重复定义与静默语义漂移，并支撑高通过率动态查询编译（RQ1） | **已实现并验证** (`Experiment`) | 单一 Outline 世界派生 Schema、边、`~embed` 与授权锚点；`WorldCapacityPolicy <= 10` | `e1-rq1` & `s4-musique-hop-ablation`：12 项演化 `Dup=0`、I/O 前拦截 `7/7 (100%)`、静默漂移 `0%`；在线编译通过 `21,445/21,718 (98.74%, deepseek)` 与 `1,373/1,377 (99.71%, claude-haiku-5-5)` | 采用程序化机械核验，不声称开展了多人计时用户研究 |
| **C2** | 类型、数据画像与混合集合约束贯穿四路执行、50 实体自然语言查询、`filter-before-top-k` 与多跳推理（RQ2） | **已实现并验证** (`Experiment`) | `GCPToSQL`（含 PG16 `pgvector` `<=>` 单 SQL 下推）、`LazySetValue`、`AnalysisProfile` | `e2-rq2`：`battery-forecast` `40/40` 四路等价与 `40/40` I/O 前拒绝，倾斜向量 `10/10 Recall@k=1.0`；`s1-live-battery-llm`：50 实体对称 6 方案双模型 NL 查询均达 `40/40 (100.0%)`（`80/80`，可空语义 `100%` vs 裸 SQL `70%`）；`e2d` & `s4`：`MultiHop-RAG` `85.37% QA`、`MuSiQue` `82.22% R@5 / 55.80% EM`（$n=120$ 去跳数标签仍净增 `+17.18 pp F1`） | 完整保留修复前 `38/40` 快照与 `M-NOTE-1..4` 披露 |
| **C3** | 双边界治理同时约束证据获取（算子级授权 + 原文核验）与状态改变（行动/恢复重检及提示注入兜底）（RQ3） | **已实现并验证** (`Experiment`) | `AuthorizationMonitor`、`FineGrainPolicy`、`resumeAction(Principal)`、Signed Host、`ontology_rag_verify` | `e3-rq3`：确定性四基线阻断 `24/24 (100%)`（vs. PG16 RLS `41.67%`）；`s2-live-agent-governance`：`86.36%` 对抗提示攻破模型时运行时仍 `22/22 (100%)` 阻断、`0` 未授权写（vs. 粗粒度栈 `31.82%`）；`12/12` 对抗核验 + `42/42` PG16 测试 | 严格排除 C5；如实报告 `ISSUE-001` 与 `ISSUE-003` |
| **C4** | 使用点感知的世界编译、I/O 前诊断修复与代次原子发布门可阻断演化破坏与跨模型脏向量激活（RQ4） | **已实现并验证** (`Experiment`) | `WorldCompileService`、`StagedForestInfer`、`RoutineExecutor` 兼容性检查、`active_generation` | `e4-rq4` & `s1-live-battery-llm`：40 项 T-Box 变更检出 `F1=1.0`，20 项含一等代数枚举与 8 跳重构的演化经 GCP I/O 前门禁使双模型编译合法 `20/20 (100%)`、真实执行等价 `95.0% / 100.0%`（vs 变更说明盲迁 `35.0% / 30.0%`）；12 项门禁与代次故障注入 `100%` 零脏激活 | 保留 `e4c-02` 根集合替换边界与 `ISSUE-005` 物理表 DDL 隔离边界 |
| **C5** | 开放探索轨迹可经人机消歧与 `Crystallize` 算子固化为零 LLM 确定性复跑的参数化流程（独立问题） | **已实现并验证** (`Experiment`) | `org.twelve.entitir.ontology.routine`（`RoutineCrystallizer`、`ParameterizedRoutine`、`RoutineExecutor`） | `e6-c5` & `s3-live-crystallize-c5`：确定性剪枝 `61.54%` (`5/5` 复跑)；真实 `claude-sonnet-5-5` 多轮探索剪枝 `75.00%` (`40 -> 10` 步)，`seed99` 零 LLM 复跑 `9/10` 精确一致（`10/10` 基数一致），端到端加速 `62.7x` | 严格独立于 RQ3；开放世界写侧未知事件在污染经验下的因果正确性仍由人工审批兜底 |

---

## 2. 已发表基础边界（严格标 `Published`）

| 文献基础 | 论文中的定位 | 严格使用边界 |
|---|---|---|
| GCP (`arXiv:2607.19693v4`) | OEM、四维约束传播、调用点投影、跨模块推导与 `TypeEvalPy` 513/513 | 仅作为第 4 章静态类型基础引用，不计入第 9 章新增实验分母 |
| VirtualSet (`QRC` 修订稿, `2026-11-22.r32`) | 接收者保持集合类型化（`24/24`、`32/32`）与求值后查询—行动能力连续性（QRC 960 例矩阵、`Northwind` 78 例 `G2` 见证、40 例演化审批连续性；已移除早期 `BIRD`/`Spider`） | 仅作为平面接收者集合与求值后能力连续性基础引用；混合向量检索、50 实体自然语言查询、双模多跳本体检索、求值前算子级授权与 `Crystallize` 流程固化均属博士论文新增 |
