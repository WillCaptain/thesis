# OG-ASEP 论文重构蓝图 — 2026-11-23

## 1. 定位与不变约束

- **学位论文题目（保持不变，确保与开题及既有管理账本一致）**：
  《基于 Outline 语言的本体世界统一建模、查询与受控执行方法研究》
- **核心方法论名称**：
  **本体治理型 AI 语义与执行平面（Ontology-Governed AI Semantic & Execution Plane，简称 OG-ASEP）**
- **核心定位**：
  OG-ASEP 位于关系数据库、分析引擎与向量检索引擎之上，承担面向大模型与企业业务的**统一语义定义、混合代数编译、双边界授权、人机协同流程固化与版本演化治理**职责。物理存储、分布式扫描与底层索引仍由关系数据库、向量引擎与数据平台承担；本文研究的是其上层的语言化语义与受控执行平面。

### 不可突破的学术与证据边界

1. **已发表基础与新增贡献严格分界**：GCP（arXiv:2607.19693 v4）与 VirtualSet（arXiv:2607.18821 v2）始终记为已发表基础，不重复申报原有算法或 BIRD/Spider 原表为博士论文新增结果。
2. **保留既有 29 项已完成工作板任务与公开主基准**：Brick 1.4.4、LUBM、WatDiv 与 R02/A05/G01–G05 继续承担 RQ1–RQ5 的公开可复现正式实验；不删除、不弱化既有证据账本（`CLAIMS-EVIDENCE-LEDGER.md`）。
3. **零虚构**：不编造 R02 标签、A05 oracle、车队实测指标、生产 embedding 召回率或尚未运行的 formal 数字；不修改 `papers/`；未获要求不提交或推送。
4. **反例与缺口一并入账**：`battery-forecast` 的空 `knowledge` 层、粒度歧义与尚未实现的流程固化，`ontology-rag` 的跨 kind 同名实体漂移、模型越界概括与 SQLite 10,000 候选拒绝边界，均作为方法论设计动机与客观边界写入论文。

---

## 2. OG-ASEP 五元组方法论定义

将既有可执行本体世界签名 $\Sigma_W$ 组织为统一的五组件方法论平面：

$$
\mathcal{P}_{\text{OG-ASEP}} = \langle \Sigma_W,\; \mathcal{V}_{\text{rel+vec}},\; \mathcal{G}_{\text{auth+prov}},\; \mathcal{C}_{\text{explore}\to\text{routine}},\; \mathcal{E}_{\text{evo}} \rangle
$$

1. **统一 T-Box 与活数据画像（$\Sigma_W$）**：以 Outline 定义实体、标量字段、原生向量字段（`Vector` 与 `~embed` 声明）、正反向边、实体粒度（grain）、身份映射与时间窗，以及动作、决策与权限策略；数据实体保留在关系与向量表中，并伴随轻量级数据画像（行数、空值率、常量列标记、去重基数），使智能体在查询前获知 A-Box 的真实可区分性。
2. **关系—向量混合代数与执行前类型门（$\mathcal{V}_{\text{rel+vec}}$）**：基于 GCP 与 VirtualSet，把结构化关系遍历/聚合与非结构化语义检索（先过滤再 `nearest` 的 `filter-before-top-k`）统一于同一接收者类型化集合代数。所有表达式在数据库或向量 I/O 之前经 GCP 静态校验成员、可空性与链式接收者，并下推至 SQL、pgvector 或有界 Stream 路径。
3. **双边界治理与证据溯源（$\mathcal{G}_{\text{auth+prov}}$）**：读侧将 VirtualSet 算子映射为可组合能力义务（`READ` / `FILTER` / `TRAVERSE` / `PROJECT` / `AGGREGATE` / `EXPORT`），在 lowering 前统一判定；非结构化知识检索附加签名调用身份、文档级 ACL、代次过滤与逐条原文核验（`verify`）；写侧对确认、恢复、实际化与 provenance 实施联合约束。
4. **探索—人机协同—流程固化闭环（$\mathcal{C}_{\text{explore}\to\text{routine}}$）**：面向开放或新业务任务，以任务简报与世界助手（`topic.md` / `topic-helper.md` / playbook）初始化上下文；大模型沿本体世界执行只读画像与 VirtualSet 探索，通过人机协同（HITL）完成粒度消歧、方案确认与结论审定，所有尝试记录于 `trace.md`；**固化算子**从已验证轨迹中剪枝失败尝试、绑定已确认参数与前置断言，编译为可确定性复跑、免每轮 LLM 波动的参数化标准流程（Routine / Decision Template）。
5. **跨层演化与代次发布门（$\mathcal{E}_{\text{evo}}$）**：围绕草稿编译、多维兼容检查、使用点影响分析、代次原子发布与回滚，统一治理三类变更：结构化本体模式演进（如 `battery-forecast` `v1`–`v43`）、已固化 VirtualSet 流程的静态兼容性检验，以及非结构化知识库的模型指纹校验与代次原子切换。

---

## 3. 三层证据体系（公开主基准 + 双典型企业世界）

| 证据层 | 载体与当前核验事实 | 回答的论文问题 | 尚需闭合的实验/工程项 |
|---|---|---|---|
| **Tier 1：公开可复现核心基准** | Brick 1.4.4（24 Equipment / 63 Point 映射片段）、LUBM、WatDiv；已有 S0/D01–D04/Q01–Q03/A01–A04/R01/R03/H01 | RQ1–RQ5 正式受控实验（查询 parity、算子授权 vs. RLS/SQL-AST、R02/R04 兼容门、开销微基准） | 作者填写并冻结 R02（132 行）与 A05（10 行）→ R04/A06 → G01–G05 → P01–P04 |
| **Tier 2A：结构化多域分析案例** | `battery-forecast`（6 域、50 实体、755 属性、74 正向边、55 表 87,174 行、43 个版本快照、1 个已发布主题 `find-factor`、8 次 Sting 实测会话） | 验证大规模多域 T-Box 下的画像 + VirtualSet 探索、HITL 粒度消歧，以及 **探索 → 固化为确定性标准流程**（C5） | 实现并评测 **流程固化算子**（从 `trace.md` + HITL 生成参数化 VirtualSet Routine，验证无 LLM 确定性复跑与模式变更检出） |
| **Tier 2B：非结构化混合向量知识库案例** | `ontology-rag`（8 实体 `knowledge-world-definitions.json`、原生 `Chunk.vector: Vector` + `~embed`、SQLite 与 PostgreSQL/pgvector 的 `filter-before-top-k` 回归、签名调用 + 文档 ACL + 代次发布 + 逐条原文核验、7 个多文档图场景） | 验证同一套 Outline + VirtualSet 平面无缝覆盖非结构化知识检索与多跳图遍历，并量化模型越界概括与跨 kind 漂移等语义边界 | 冻结一组可复现评测切片，对比扁平向量 RAG 与本体治理混合检索（含过滤正确性、引用核验率与已知失败边界） |

---

## 4. 分章重构步骤（逐章推进，严格遵守证据边界）

每步完成一章，完成后核对主张账本一致性，再进入下一步。

| 步骤 | 目标章节 | 具体修订内容 | 边界守则 | 状态 |
|---|---|---|---|---|
| **Step 1** | 第 1 章 `01-introduction.md` | 引入 OG-ASEP 作为核心方法论定位；阐明结构化大数据栈与非结构化 RAG 栈割裂的共同根因；明确五元组框架、双典型案例角色与三层证据路线；保持 RQ1–RQ5 及 C5 拆分不变 | 不改动论文主标题；不宣称替代分布式存储；保留 T02 贡献边界表 | 已完成 |
| **Step 2** | 第 2 章 `02-related-work.md` | 在 §2.2.3 与 §2.9 中补充现代语义层（dbt / LookML / Foundry）与向量库 / GraphRAG 方案在五个维度上的对比，说明现有方案缺少统一类型代数与固化治理平面 | 保持缺口句核心骨架与表 2-1 口径一致；所有新增引用须真实可核查 | 已完成 |
| **Step 3** | 第 3 章 `03-outline-oem.md` | 将 OG-ASEP 五元组与四层体系结构正式写入第 3 章；补充实体粒度（grain）、身份链、时间窗与活数据画像（data profile）的形式位置，串联 $\Sigma_W$ 与四类一致性条件 | C0 保持“部分实现”；不把规划中的画像/粒度检查写成已全面形式化证明 | 已完成 |
| **Step 4** | 第 5 章 `05-ontology-persistence.md` | 新增混合持久化小节：形式化原生 `Vector` 字段、`~embed` 声明、模型指纹校验与关系/pgvector 双存储解释，结合 `ontology-rag` 的 8 实体模式与 `battery-forecast` 的 50 实体多域模式说明映射边界 | 明确区分 SQLite 内存 `nearest`（10,000 候选拒绝上界）与独立测试的 PostgreSQL/pgvector 路径；不宣称生产部署已完成 | 已完成 |
| **Step 5** | 第 6 章 `06-virtualset-query.md` | 在 VirtualSet 算子面与 lowering 中补充原生 `nearest` 算子与 `filter-before-top-k` 语义，说明向量检索如何与关系导航、代次/文档过滤和算子级授权统一于同一逻辑计划 | 明确标注 `nearest` 授权与多文档分批查询的现有实现边界；C2/C3 仍为部分实现 | 已完成 |
| **Step 6** | 第 7 章 `07-controlled-decisions.md` | 深化 §7.10，提出形式化的 **探索—人机协同—流程固化算子**（`Topic + Profile + VirtualSet Trace + HITL Bindings → Parameterized Routine`），阐明剪枝、参数锁定、前置断言、确定性复跑与原文核验机制 | 明确 `battery-forecast` 尚处于探索与报告阶段（`world_experiences` 为 0），固化算子为待实现与最后评测目标（C5 仍不并入 RQ3） | 已完成 |
| **Step 7** | 第 8 章 `08-world-evolution.md` | 在 §8.6 与 §8.8 中打通三类演化对象：结构化模式变更、已固化 VirtualSet 流程的使用点兼容性校验、以及非结构化知识库的代次原子发布与嵌入模型指纹变更迁移 | ISSUE-005 保持开放；明确旧 `[Float]` 到原生 `Vector` 需重建代次迁移而非原地兼容 | 已完成 |
| **Step 8** | 第 9 章 `09-experiments.md` | 将实验设计重构为 **Tier 1（公开主基准：Brick/LUBM/WatDiv）+ Tier 2（双方法论案例：`battery-forecast` 结构化分析与固化协议、`ontology-rag` 混合向量知识库与核验协议）**；实事求是登记已观察的工程切片与边界 | 绝不把未运行的 formal 指标填入主结果表；不把 `battery-forecast` 模拟运行或 `ontology-rag` 夹具测试写成生产验收 | 已完成 |
| **Step 9** | 摘要与第 10 章（仅口径对齐，不提前收口） | 同步中英文摘要与第 10 章框架中的 OG-ASEP 表述与双案例位置；所有 RQ1–RQ5 与 C5 结论仍保持“待正式运行收口” | 正式结论仅在 Tier 1 + Tier 2 接受运行完成后回填 | 已完成 |

---

## 5. 写作之后的实验与工程闭环顺序

1. **Tier 1 公开主基准**：作者冻结 R02 标签（132 行）与 A05 oracle（10 行）→ 完成 R04 / A06 → 冻结 G01 → 依次运行 G02 / G03 / G04 / G05 → P01–P04 性能评测 → H02–H04（若有独立复核者）。
2. **Tier 2A `battery-forecast` 流程固化闭环（C5）**：在 Entitir 中实现 `Trace + HITL → Parameterized VirtualSet Routine` 存储与确定性复跑，验证同一主题复跑零 LLM 依赖及 T-Box 变更静态检出。
3. **Tier 2B `ontology-rag` 混合检索评测切片**：在冻结语料与可复核查询集上评测 `filter-before-top-k` 正确性、原文核验拦截率、跨跳发现与已知语义边界。
4. **最终收口**：用已审计的接受运行回填第 1、9、10 章与中英文摘要，套用 SJTU 官方模板（T04）与真实作者成果/致谢（W03）试编译并逐页核查。
