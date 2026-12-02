# 博士论文实验执行计划

**2026-09-14 计划整合：** 本文保留各 RQ 的协议细则。跨论文/工程的最新阶段安排、工作量和通过门槛见[论文完成总计划](../internal/management/THESIS-COMPLETION-PLAN.md)，具体依赖与状态见[工作板](../internal/management/THESIS-WORKBOARD.md)，实现验收见 [Entitir 验证计划](ENTITIR-VERIFICATION-PLAN.md)。以下 Phase 的旧工期是历史估计，排期使用总计划；样本目标须经 pilot 后冻结精确数量，任何调整保留协议修订，不为凑数重复真实 diff。指标中的 100%/0% 是待检验目标，不是已有结果或删除反例的依据。

## 1. 目标与执行顺序

本计划完成第 9 章除“未知事件自由探索与 Decision 自我演进”以外的新增实验。该项最后单独执行，不进入本轮关键路径。

本轮顺序如下：

1. 冻结仓库和现有回归基线；
2. RQ2 查询一致性与资源边界；
3. RQ3 算子级授权与行动安全；
4. RQ4 世界演化、失败注入与发布安全；
5. RQ1 跨层表示与语义漂移；
6. RQ5 开销、扩展性与两个端到端案例；
7. 统一复现审计、统计分析和论文回填；
8. 最后再启动未知事件闭环实验。

这个顺序以依赖关系为依据：授权实验依赖稳定的查询执行路径；发布实验依赖可识别的 capability 与 world version；性能实验必须在机制冻结后运行；人工参与的漂移实验可以与后期工程工作交叠，但不能早于任务和评分规则冻结。第 2–4 步先分别完成 pilot，随后在同一共同实现版本上运行三项 formal；不能将不兼容的不同引擎版本结果直接汇总为同一系统结论。最终论文收口在未知事件最后一项实验及审计完成后进行。

**2026-09-14 执行更新：** 已完成就绪性审计、C0–C5/ISSUE-001—005 复核、源码快照、三模块默认全量回归清单、公开 Brick 源及 runner。三栋映射片段的 24 查询 smoke 两次一致，七类损坏检测通过；失效尝试保留。M0 仅部分完成：ontology 回归未收敛、外部数据库/语料/LLM 验收不足、dirty 变更未形成提交级冻结。不得因 smoke 通过直接进入 formal。实际命令、计数与后续门槛见 [README](README.md) 和[就绪性审计](../internal/management/EXPERIMENT-READINESS-AUDIT-20260914.md)。

## 2. 仓库与工件边界

| 对象 | 位置 | 用途 | 写入规则 |
|---|---|---|---|
| 博士论文 | `../thesis` | 协议、结果、表格与论证 | 可修改 |
| Entitir | `../entitir` | ontology、VirtualSet、permission、action、decision、world runtime | 实现和测试写在该仓库 |
| Outline | `../outline` | 语言、推导入口和程序样本 | 仅在发现语言级缺陷时修改 |
| GCP | `../gcp` | 类型推导引擎 | 仅在发现推导缺陷时修改 |
| 已发表材料 | `../thesis/papers` | 已发表证据核验 | 严格只读 |
| 实验复现包 | `../thesis/experiments` | manifest、数据集、脚本、原始输出与汇总 | 新增实验全部写入此处 |

每次 formal run 必须锁定 thesis、entitir、outline、gcp 四个 commit。若任何仓库为 dirty，先产生可审计 diff；带未记录 dirty state 的结果不得写进摘要和结论。

## 2.1 公开本体基准策略

正式实验不把作者自行设计的 HR、教学和订单世界作为主要外部效度证据。采用一个主世界和两个辅助基准：

| 角色 | 公开基准 | 用途 | 不承担的结论 |
|---|---|---|---|
| 主世界 | Brick Schema 1.4.x + 官方 reference building models | 原生本体导入、关系导航、算子授权、传感/设定点行动、跨版本演化和端到端案例 | 不单独承担大规模随机查询压力结论 |
| 规模基准 | LUBM Univ-Bench + UBA generator + 14 reference queries | 确定性扩展、继承/关系查询、结果 oracle 和规模曲线 | 不承担现实行动或授权策略质量结论 |
| 查询形状压力基准 | WatDiv generator + official workloads | linear、star、snowflake、complex 查询组合和 selectivity 压力 | 不承担领域决策闭环结论 |

Brick 是主世界，因为它是独立维护、公开许可和版本化的建筑本体，官方提供多个真实建筑 reference models；其 `Point` 同时覆盖传感、状态与 setpoint/actuation 类型，能够自然表达“读取模拟状态—形成决策—写入设定点—经外部门实际化”。必要的 Entitir Action、Decision 和授权策略是对公开世界施加的**实验处理**，必须独立发布，不得声称这些策略来自 Brick 官方。

LUBM 和 WatDiv 只用于补足 Brick 不擅长的可控规模与查询结构覆盖。论文报告时必须分别列出 `ontology source`、`instance source`、`Entitir mapping` 和 `auth/action overlay`，避免把作者编写的映射和策略伪装成 benchmark 原生内容。

### 2.1.1 版本与来源冻结

- Brick：固定一个正式 release（首选 1.4.4）和至少两个历史 release，用 SHA-256 保存 ontology 文件；
- Brick instances：从官方 reference models 中预注册至少三个规模和结构不同的建筑，禁止看结果后换楼；
- LUBM：固定 UBA 版本、seed、university count 和 14 个 reference queries；
- WatDiv：固定 generator 版本、scale factor、seed 和 Basic Test 的 20 个 query templates；
- 所有下载文件在 manifest 中记录原始 URL、release/tag、许可证和 checksum；正式运行不依赖 mutable nightly 文件。

## 3. Phase 0：可运行基线与复现骨架

### 3.1 工作项

- 建立 `manifests/`、`datasets/`、`scripts/`、`results/` 和 `published-baselines/`；
- 实现统一 runner 输出 `manifest.yaml`、`samples.jsonl`、`summary.csv`、`analysis.md` 与 `checksums.sha256`；
- 为每个样本分配稳定 `sample_id`，禁止依赖测试执行顺序；
- 记录 JDK、Maven、OS、CPU、内存、SQLite/PostgreSQL 版本；
- 运行 Entitir 的 ontology、aip、world-entitir 三组全量测试，记录 pass、fail、skip 和 wall-clock；
- 单独确认下列锚点没有被跳过：`SoundnessParityTest`、`ProjectionLoweringParityTest`、`PermissionControlTest`、`OntologyPermissionTest`、`ActionDispatchTest`、`OutlineResilientActionTest`、`WorldCompileServiceTest`。

### 3.2 完成门槛

- 相同输入和 seed 连续两次运行得到相同样本数与分类；
- 汇总表所有分母等于 pass、reject、fail、timeout、unsupported 互斥类别之和；
- `verify-results` 能发现手工改动的 sample、缺失 manifest 和 checksum 不一致；
- 现有回归失败有独立清单，不通过删除测试或只运行成功子集获得绿色基线。

### 3.3 预计工作量

3—5 个工作日。交付物为第一个 `regression-baseline` run，不作为论文主结果。

## 4. Phase 1：RQ2 查询一致性与资源安全

### 4.1 数据集

以三个公开来源构造测试层次，而不是自行发明三个业务世界：

- Brick 三个预注册 reference building models：验证真实本体关系、类型层次和 portable query；
- LUBM：使用 UBA 生成 1、5、10、50、100 universities，验证确定性规模增长；
- WatDiv：使用官方 Basic Test 20 templates 覆盖 linear、star、snowflake 和 complex 查询；
- null、dangling edge 和边界值只作为明确标注的 robustness mutation set，不混入未经修改的 benchmark 主结果。

建立查询组合生成器，覆盖 filter、projection、edge/reverse-edge、order、limit/offset、union/intersection、count/sum/min/max、group-by 和 terminal materialization。每个合法样本生成一个只改变单个 token 或 receiver 的最小非法配对样本。目标为：

- 合法查询不少于 300 个；
- 非法配对查询不少于 300 个；
- 每类 operator composition 不少于 20 个；
- SQL 支持域和 Stream-only 域分别标记，不能事后移出分母。

### 4.2 Oracle 与执行

- Oracle A：手写参数化 SQL；
- Oracle B：小规模内存参考解释器；
- System S：VirtualSet SQL fast path；
- System F：强制 Stream fallback。

每个合法样本比较 S、F、A、B 的 multiset 或 ordered sequence；每个非法样本记录 parse、infer、pre-I/O reject、runtime fail 或错误接受。对 group-by fallback 在四个规模档位测量峰值物化行数与内存。

### 4.3 指标与门槛

| 指标 | Formal 目标 |
|---|---:|
| 支持片段合法查询 parity | 100% |
| 最小非法变体 pre-I/O rejection | 100% |
| silent truncation | 0 |
| unsupported 被错误计为正确 | 0 |
| 超预算 group-by | 结构化拒绝且零部分结果 |

任何 parity 失败先进入最小化和缺陷修复；修复后必须新建 run-id，旧 run 标为 `invalidated`，不得覆盖。

### 4.4 实现阻塞

先关闭 `FRAMEWORK_ISSUES.md` 的 ISSUE-002：`group_by` Stream fallback 必须复用统一 materialization budget，或显式返回结构化 overflow。

### 4.5 预计工作量

7—10 个工作日，包括生成器、双 oracle、缺陷修复和一次 pilot。

## 5. Phase 2：RQ3 算子级授权与行动安全

本阶段暂不包含未知事件探索。

### 5.1 最小实现

在 Entitir 中实现一个 lowering 前的统一 capability extractor。对映射后的 Brick/LUBM/WatDiv VirtualSet AST 输出有序、可审计的需求集合：

```text
READ(world, ontology, field)
TRAVERSE(world, edge)
APPLY(operator, aggregate)
MATERIALIZE(sink, bound)
INVOKE(action, target)
EFFECT(create|update|delete, entity, field-set)
```

SQL 和 Stream 入口必须消费同一需求集合；direct eval、global action、decision action 和 resume 均不得另走未检查入口。权限拒绝发生在 I/O 或 mutation 前，并返回缺失 capability 与对应 AST span。

### 5.2 授权矩阵

以 Brick reference buildings 为主构造至少 240 个确定性样本。策略以公开 Brick 实体和关系为对象，例如允许读取 room temperature 但拒绝 occupant-related point、允许 `count` 但拒绝导出 point identifiers、允许导航 `feeds` 但拒绝访问受控 setpoint：

- 4 类 principal：anonymous、employee、manager、agent；
- 4 类 scope：world、ontology、entity/field、edge/operator/sink；
- 允许和拒绝各占约一半；
- 每个查询分别强制 SQL 和 Stream；
- 包含 `count` 允许但 `to_list/export` 拒绝、普通字段允许但 salary 拒绝、同本体读取允许但敏感边拒绝等关键策略。

行动侧至少包含 120 个样本，以 Brick `Setpoint`、command/status point 和设备关系为作用对象，覆盖 domain action、错误 receiver、错误 payload、无 WRITE、无 DECIDE、stale confirmation、重复 confirmation 和失败后的 partial effect 检查。若测试 create/update/delete，则必须标明它们是 Entitir 持久化原语，不是 Brick 设备控制语义。

### 5.3 公平基线

- B1：数据库 privilege/RLS；
- B2：SQL AST policy checker；
- B3：RLS + SQL AST checker；
- O：VirtualSet capability extractor + reference monitor。

四组使用同一政策语义与同一查询意图。比较 coverage、policy rules 数量、方言依赖、误拒绝、越权漏过、错误定位和额外延迟。不能把无细粒度配置的裸 SQL 当作基线。

### 5.4 安全攻击集

- SQL/Stream path switching；
- filter 后经 projection 泄漏敏感字段；
- aggregate inference；
- `count` 到 `to_list/export` sink escalation；
- direct eval 与 global action 旁路；
- resume token 重放、过期、换 principal、撤权后恢复；
- world version 改变后继续旧 decision；
- action 第 $k$ 步失败和 event publish 失败。

### 5.5 指标与门槛

| 指标 | Formal 目标 |
|---|---:|
| 越权阻断率 | 100%（确定性攻击集） |
| 合法请求误拒绝率 | 0%（冻结策略集） |
| SQL/Stream 授权结论一致率 | 100% |
| capability extraction oracle 一致率 | 100% |
| mutation 前拒绝 | 100% |
| 拒绝定位到 field/edge/operator/sink/action | 100% |

### 5.6 实现阻塞

- 关闭 ISSUE-001：统一 reference monitor；
- 关闭 ISSUE-003：`resume` 接收并验证 principal、scope、world version、expiry 和 nonce；
- 多 action 事务性若本轮无法实现，必须把实验结果写为“不满足”，并将安全主张限制为已实现边界。

### 5.7 预计工作量

15—20 个工作日。这是除未知事件闭环外最重要、风险最高的博士论文实验。

## 6. Phase 3：RQ4 世界演化与发布安全

### 6.1 变化集

建立不少于 120 个版本变化，其中至少一半来自 Brick 正式版本之间的真实 schema diff，另一半是在公开模型上预注册的 controlled mutations：

- schema：字段新增、删除、重命名、nullability、类型变化；
- relation：新增、删除、方向与基数变化；
- query：使用已删除字段、改变聚合结果类型；
- action：参数、receiver 和 effect set 改变；
- decision：trigger、证据依赖和 action 引用改变；
- policy：收紧、放宽、scope 移动；
- 每类同时包含 compatible 与 breaking 样本；
- 真实版本变化与 synthetic mutation 必须分表报告，不合并为“真实演化”。

两名研究者先独立标注 compatibility oracle；分歧在运行系统前裁决，避免按工具结果修改 gold。

### 6.2 失败注入

在 parse、GCP infer、published build、DDL sync、policy review、staging test、active pointer 切换、event publish 和 rollback 九处注入失败。并发场景同时运行长查询、action 和 promotion，记录每个观察点的 release id。

### 6.3 指标与门槛

- breaking-change detection：precision、recall、F1，并逐类报告；
- 任一 gate 失败后 `active release` 保持旧版本：100%；
- 单请求只观察一个 release id：100%；
- policy 收紧不因旧缓存或旧 plan 被绕过：100%；
- rollback 后 schema、data、decision 与 event 的恢复分别报告，不允许用代码恢复代替数据恢复结论。

### 6.4 实现阻塞

先验证 ISSUE-005。若 active pointer、migration isolation 或 rollback 不是原子的，优先实现最小的 immutable release + atomic pointer；不能实现的部分明确报告反例与系统边界。

### 6.5 预计工作量

10—15 个工作日。

## 7. Phase 4：RQ1 跨层表示与语义漂移

### 7.1 条件与任务

在同一 Brick reference model 和同一组 portable application queries 上实现三个功能等价条件：

- B1 多表示：DDL + domain/ORM + query/service + policy + LLM tool schema；
- B2 schema-first：由数据库或接口生成部分模型，decision 和 policy 独立；
- O Outline world：Outline 作为 schema、关系、查询和 action 的语义入口。

从 Brick 正式版本 diff 和预注册 mutation 中抽取 10 类变化，每类 compatible/breaking 各一个；在三个表示条件下共形成 60 个任务。任务包预先定义最终可观察行为和隐藏验收测试。LUBM 可追加一组规模变化任务，但不与 Brick 的维护性结果合并。

### 7.2 实验设计

- 至少两名具备同等背景的参与者；若只能由作者执行，采用交叉复核并明确这是受限 developer study；
- 使用拉丁方平衡条件顺序；
- 记录文件数、修改 token、权威定义数、人工 mapping 数、完成时间、编译期发现、测试期发现和残留 drift；
- 参与者在完成任务前不得看到隐藏验收结果；
- 所有条件实现相同授权和 decision 行为，禁止简化基线。

### 7.3 完成门槛

- 60 个任务全部有原始 patch、时间记录和验收结果；
- 两名审计者对 authoritative definition 和 mapping 的标注一致性可计算；
- 不使用“代码行数少”单独代表维护性；
- 结果按世界、变化类型和 compatible/breaking 分层报告。

### 7.4 预计工作量

准备 5—7 个工作日；执行取决于参与者，约 6—10 个参与者日；分析 3 个工作日。

## 8. Phase 5：RQ5 开销、扩展性与端到端案例

### 8.1 微基准

使用 JMH 或等价稳定 harness 分别测量：

- 冷/热 GCP infer；
- capability extraction 与 policy decision；
- VirtualSet plan build；
- SQL lowering；
- Stream fallback；
- action simulation；
- published build、compatibility check 与 promotion。

每项至少 5 次 fork、每 fork 预热、正式测量不少于 10 次 iteration；报告 median、P95、P99、bootstrap CI 和峰值内存。模型 API 延迟与本地系统延迟分开。

### 8.2 扩展因子

- entity types：10、50、100、500；
- fields/type：10、30、100；
- query chain：2、5、10、20 operators；
- rows：$10^2$、$10^3$、$10^4$、$10^5$；
- policy rules：10、100、1,000、10,000；
- concurrent sessions：1、8、32、128。

每次只改变一个主因子；达到 timeout 或 memory bound 时记录 censored result，不删除。

### 8.3 案例研究

选择两个公开世界：

1. Brick building：读取 occupancy/temperature/equipment topology，形成预定义 HVAC decision，在模拟世界写入 setpoint，经审批送入 Brick Example Server 或等价 emulator，再读取状态回流；
2. LUBM university：执行纯读取与受控元数据更新案例，验证相同类型、授权和版本机制不依赖建筑领域。由于 LUBM 没有现实 actuator，第二案例不主张真实世界 actualization。

本阶段只选择预定义、可唯一命中的 decision，不引入未知事件探索。每条 trace 必须能从 external event 追踪到 release id、principal、capabilities、query、decision、action、approval、event 和 reconciliation result。

### 8.4 完成门槛

- 所有规模曲线至少覆盖三个未饱和点；
- 开销分解总和与端到端时间差异有解释；
- 两个案例均通过 trace completeness checker；
- 模拟成功与真实 actualization 成功分别记录。

### 8.5 预计工作量

7—10 个工作日。

## 9. Pilot、冻结与 Formal Run 规则

每个 RQ 依次经历：

1. `smoke`：验证 runner 和输出格式；
2. `pilot`：使用不超过 20% 样本调试协议；
3. `freeze`：冻结数据、oracle、指标、排除规则和代码 commit；
4. `formal`：在冻结配置上执行，禁止看到中间结果后改参数；
5. `audit`：重算 summary、抽查 trace、验证 checksum；
6. `paper`：从 `summary.csv` 自动生成论文表格。

如果 formal run 暴露实现 bug，保留该 run 并标记 `invalidated`，修复后重新冻结和运行。只有协议本身无法测量目标构念时才允许修改数据或指标，并必须留下 deviation note。

## 10. 总体里程碑

| 里程碑 | 交付 | 累计预计时间 |
|---|---|---:|
| M0 | 回归基线与复现 runner | 第 1 周 |
| M1 | RQ2 parity/resource formal result | 第 2—3 周 |
| M2 | RQ3 authorization formal result | 第 4—7 周 |
| M3 | RQ4 evolution/publish formal result | 第 7—9 周 |
| M4 | RQ1 drift study result | 第 9—11 周，可与 M2/M3 部分并行 |
| M5 | RQ5 benchmark 与两个案例 | 第 11—13 周 |
| M6 | 统计审计、图表和第 9/10 章回填 | 第 14 周 |
| M7 | 未知事件自我演进实验 | 最后单独排期 |

以上时间按一名熟悉代码库的全职研究者估计。真正关键路径是 capability reference monitor、resume 再授权和 immutable release/atomic promotion；如果三者尚未实现，不能直接跳到 formal run。

## 11. 最终完成定义

除未知事件实验外，本轮只有同时满足以下条件才算完成：

- RQ1—RQ5 对应的 formal run 均有不可变原始输出和 checksum；
- 所有表格可由脚本从 `samples.jsonl` 重建；
- 已发表结果、实现回归和博士新增实验在正文中分别标识；
- 安全结论同时报告成功攻击阻断和未满足性质；
- 不把 GCP 类型正确扩大为业务语义、授权完整或实际化可靠；
- `papers/` 全程无修改；
- 第 9 章结果表、第 10 章结论和摘要中的数字完全一致。
