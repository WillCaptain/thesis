# 博士论文实验就绪性审计（2026-09-14）

## 审计结论

当前允许推进**有记录源码快照上的离线 Brick smoke**，尚不允许将结果标记为 formal。RQ2 语义查询小样本不依赖完整授权、发布原子性或未知事件闭环；未知事件自我演进实验继续最后执行。此次不修改其他实现仓库，不推送、不部署，不触碰 `papers/`。

依据是当前生产源码、测试源码和重新构建的依赖链，而非交接文件中的历史通过数。可机器核对的工件在 [`experiments/audits/20260914-readiness/`](../../experiments/audits/20260914-readiness/)；仓库全部文件哈希见 `repositories-before.json`，实际构建输入见 `build-inputs.json`，精确源码副本见 `source-snapshot.tar.gz`。这些是 dirty 工作树的可追溯快照，**不是已提交 release 或在线部署证明**。

## 1. 主张—形式定义—实现—测试—独立实验

完整状态见更新后的 [`CLAIMS-EVIDENCE-LEDGER.md`](CLAIMS-EVIDENCE-LEDGER.md)。C0/C2/C3/C4 只有局部实现和回归证据；C1 尚无独立漂移实验；C5 的跨库机制可定位，但整个目标主张仍需统一 trace 和基准，不得把已有代码否定为“未实现”，也不得将局部经验测试升级为完整自我演进验证。

本次未核验在线 GCP/VirtualSet 的理论版本，不改变已发表基础归属。下一次理论核验必须读取用户指定的在线现行论文并记录版本/日期。

## 2. ISSUE-001—005 重新核对

| 问题 | 当前证据 | 状态与实验门槛 |
|---|---|---|
| 001 统一授权 monitor | `ontology/.../permission/Permission.java` 仍为 READ/WRITE/DECIDE/ADMIN；`OntologyWorld.queryIds` 在入口检查 READ。已有 `ExpressionEffectAnalyzer`、AIP eval effect guard 和 action checker 钩子，不能等同于 field/edge/operator/sink 义务抽取 | **开放，局部治理已有实现**。需穷尽 SQL、Stream、direct eval、global action、decision、resume 路径；不能称全部授权已经完成 |
| 002 group-by 物化预算 | `LazySetValue.materializeForGroupBy()` 直接调用 `materialize()`，后者 `repo.findAll` 后整体构造 List；普通 `boundedMaterialize` 在无显式 limit 时预检 count。源码注释“输出组数少”不能限制输入内存 | **开放，源码反例明确**。此外 direct `to_list` 和显式大 limit 也不受同一 guard；正式资源实验须逐路径量测并拒绝超预算 |
| 003 恢复再授权 | `ResumptionEngine` 已有 expiry、原子 claim、参数校验、`beforeResume`、持久化恢复审批和 retirement；`RecoveryActionsController` 验证身份及 ADMIN。`resumeAction(..., suppliedBy)` 仍接受标签；普通恢复接口没有携带当前可信 principal，action checker 默认空值允许 | **部分实现，问题未关闭**。需普通恢复与持久化恢复分测：换身份、撤权、scope/release 绑定、重放、过期；不能再写“没有恢复治理” |
| 004 未知事件端到端 trace | `ScoredSkill`、`DecisionSearchTool`、`AIPDecisionOrchestrator`；world-entitir 的 `EventGoalService`、`ExperiencePlanExecutionService`、`ExperiencePostconditionEvaluator`、`ExperienceFeedbackService`、`ExperiencePromotionService`；Ones `GenericAgentLoop` 与 provider/event continuation | **机制跨库存在，独立端到端实验待做，最后执行**。本轮只定位实现，不运行该 benchmark |
| 005 发布原子性/隔离 | `WorldSession.promoteToProduction` synchronized，先 clone/activate 后切换运行时；独立 staging/production 实例与恢复生命周期已有测试。`WorldDraftStore` 已持久化版本和 domain/recipe 快照，不能再写“没有 release”。`buildRuntimeClone` 仍复用 repository，运行时切换与持久化更新不构成已证实的共同事务 | **部分实现，问题未关闭**。需 compile/DDL/policy/pointer/event/rollback 失败注入、并发请求版本一致性与数据库隔离证据 |

上表源码路径以 Entitir 仓库根为基准；精确文件哈希绑定在审计工件中，不以可移动行号代替版本身份。测试存在与测试通过分别记录。

## 3. 可冻结的版本和依赖

| 仓库 | HEAD | 审计开始时 dirty 路径数 | 角色 |
|---|---|---:|---|
| thesis | `b43e369b1234694ea62b502295358fddc5c1c1a1` | 3（含交接和本轮审计脚本） | 协议和论文 |
| entitir | `3e3843d35f902de622e98220e36a65b355f7e9ac` | 221 | 本体/查询/应用 |
| ones | `7ced20886c89a0fabc9bfb262115f8e029737699` | 86 | 跨库路由；不进入本轮 Brick JVM |
| shared | `953ae7f3b8b729dc4c518a2f9d6d7a28212a675c` | 15 | 实际 Java 依赖及应用协议 |
| gcp | `6df639ad9a038a81475ce20833ef55c0bd5b12c9` | 8 | 推导/解释 |
| outline | `16276af4ee1e0e12732d7cccc751c1ab1bf43ae6` | 0 | 语言与 runtime |
| msll | `0226f896246752326c8cdce4c166ba59971e5e32` | 0 | 实际解析依赖，新增纳入清单 |

不能根据 HEAD 直接重建 dirty 行为；在正式冻结前必须由各仓库任务分离相关提交。保存源码快照允许 smoke 复核，不代替 formal 的可发布版本冻结。临时 Maven cache 由本地缓存复制，相关模块从快照重新构建；其余 jar 的哈希归档，不把 SNAPSHOT 版本字符串当作唯一身份。JDK 21.0.6、Maven 3.9.9、macOS 15.2/aarch64；详细硬件见 JSON。

## 4. 回归与缺失环境

本轮在 `/tmp/thesis-readiness-20260914` 的独立源码及 Maven cache 中运行。生产目录、用户 `.m2` 和其他会话的 `target/` 均不作为写入目标。外部数据库/LLM opt-in 环境变量不继承，BIRD/Spider 外部语料另行标记，避免把既有论文评测混入本轮基线。

ontology 全量默认 suite 已观察到旧 SQL 文本断言、枚举夹具失效、推导 StackOverflowError 及沙箱 socket 限制。它们不全是同一原因，也不能通过删除测试或只跑通过子集关闭。逐项 pass/failure/error/skipped、命令、退出码及耗时以 `baseline-attempt-*` 工件为准。依赖构建成功不代表测试成功。

专用可丢弃 PostgreSQL、真实 LLM/在线认证尚未验收；部分数据库测试包含 DDL/TRUNCATE，禁止指向用户世界。线上 Brick Core Pilot v2 的 world/release/deployment 身份本轮未重新验证；在本地两个实现仓库只找到零星 Brick 标识测试，未找到可直接重跑该在线 pilot 的数据导出包。因此新 smoke 独立从公开源构造，不冒用既往线上世界。

## 5. Brick 可复用资产与缺失项

已从 [Brick 官方资源页](https://brickschema.org/resources/) 验证 1.4.4 分发入口（页面日期为 2025-05-01），下载 1.4.4、1.4.3、1.4.2 Turtle，并保留原始字节、来源、HTTP 元数据和 SHA-256。官方仓库 v1.4.4 的许可证为 BSD-3-Clause。模型 `bldg1/bldg2/bldg3` 取自同页 Mortar reference models；**具体模型再分发许可尚待核实**，源清单保留 NOASSERTION，不能套用本体代码许可证。

固定协议 `brick-smoke-v1`：seed=42，每栋最多 32 个受支持的显式 Equipment–Point 关系，按哈希排序选择；每栋八个查询，共 24 个预注册 sample_id。映射只计算命名类 `rdfs:subClassOf` 可达性，保留 IRI 与原始类型来源，不执行 OWL/SHACL/import 推理；多类型节点的 kind 为词典序首个受支持类型，其余类型只保留作 provenance。

| 模型 | 原始 triples | 显式 hasPoint/isPointOf 去重关系 | 受支持关系 | 选入 smoke | 片段外关系 | 因规模上限未选 |
|---|---:|---:|---:|---:|---:|---:|
| bldg1 | 532 | 93 | 93 | 32 | 0 | 61 |
| bldg2 | 604 | 76 | 23 | 23 | 53 | 0 |
| bldg3 | 64 | 11 | 8 | 8 | 3 | 0 |

这不是三栋楼的完整本体导入，也不是 OWL 语义等价结果。未映射的 feeds/part、blank node、外部时序、单位等逐项保存在 fixture 中；本轮不添加 auth/action overlay。完整公开主基准、映射复核、至少 300 合法/300 非法组合、group-by 规模预算、公平授权基线和 formal 预注册仍待完成。

## 6. 推进门槛

先完成三栋楼的真实 Entitir normal/forced-Stream 与独立 SQL/Python 双 oracle smoke；然后同 seed 新 run 重跑并审计 checksum、缺样本、分母和篡改检测。只有这个小门槛通过，才扩展 RQ2。主张 C0–C5、ISSUE-001—005 和正式回归门槛不会因为 24 个 smoke 查询通过而自动提升。

## 7. 本轮实际收口

**最小 smoke 门槛已通过，formal 门槛未通过。** `20260914-brick-smoke-03` 与 `20260914-brick-smoke-04` 各 24/24 四路结果一致；两个 run 的输入、运行时身份、sample_id、分类、结果及查询路径相同。七种损坏检查全部生效，细节见 [`smoke-verification.json`](../../experiments/audits/20260914-readiness/smoke-verification.json)，自动结果表见 [`brick-smoke.md`](../../experiments/tables/brick-smoke.md)。

| 默认全量 suite | pass | failure | error | skip | 判定 |
|---|---:|---:|---:|---:|---|
| ontology | 1106 | 38 | 25 | 0 | 未通过；1 个 socket 环境错误，其余 62 项待修复/归因 |
| aip | 277 | 0 | 13 | 28 | 13 error 为隔离副本未挂载 Spider 语料，保留为环境缺口 |
| world-entitir 最后一次 | 457 | 0 | 0 | 17 | 默认 suite 通过；16 PostgreSQL、1 真实 LLM 跳过 |

逐用例记录、命令、退出码和重跑原因见 [`REGRESSION-REPORT.md`](../../experiments/audits/20260914-readiness/REGRESSION-REPORT.md)。首次 world-entitir 的 4 个主题错误是本轮捕获副本漏带 POM 声明的 `shared/theme/aipp-themes.json`，另 19 个为 socket 限制；补全资源并允许本机测试端口后重跑全量，不能把这些环境问题归为生产缺陷。ontology/aip 的失败不被下游通过所覆盖。

初始构建源归档另有 [supplement](../../experiments/audits/20260914-readiness/supplement/)：补齐主题资源和 outline-ai-plugin 源码；该插件的传递依赖本轮使用本地预构建 jar，精确字节已归档。这不满足全链从提交重建的 formal 标准。PostgreSQL 二进制工具在宿主机存在，但部分测试硬编码 localhost:5432 与专用库名，本轮未连接任何已有数据库。

复现准备中的两个失效尝试被保留：run-01 执行时 Maven 替换了 SNAPSHOT jar，虽 24/24 结果一致仍标为 invalidated；run-02 因 classpath 尾部分隔符被解释为当前目录，在运行时复制阶段失败，未运行样本。修复后运行时按内容寻址复制、前后校验，run-03/run-04 才作为可接受 smoke。详见 [run-index.json](../../experiments/results/run-index.json)。原始工件不被新结果覆盖。

后续顺序：最小化并修复阻塞 RQ2 的 ontology 失败与物化预算 → 完整映射/查询 pilot → 统一授权和恢复矩阵 → 发布实验 → 漂移/成本 → 最后未知事件自我演进。线上既有 Brick pilot、正式部署和博士最终排版均未在本轮验收。

## 8. 收尾时发现的并发改动：另记，不混入结果

`repositories-after.json` 与开始时清单比较发现 Entitir 36 个、Ones 18 个路径发生变化，HEAD 均未变化；shared/GCP/Outline/MSLL 源文件哈希未变。本轮所有构建写入临时副本，没有修改这些兄弟仓库；差异保留在 `boundary-verification.json`，不覆盖或提交其他会话工作。`papers/` 的 199 个文件前后 SHA-256 集合完全相同。

对关键恢复路径补读发现：`approveRecoveredAction(id, approver)` 已增加按当前实体/action/decision 定义重建、world-wide ADMIN 检查、恢复前 approver 权限撤销复检；`ResumptionEngine` 新增审计轨迹及终态审计失败保留 RUNNING 的处理；`RecoveryApprovalWriteTest`/`RecoveryAuditTest` 是新测试。以上文件已另存 `concurrent-source-observation.tar.gz` 与哈希清单，**未加入本轮编译和测试**，不能把 457 pass 或已有恢复通过项当作这些新逻辑的验证。

因此 ISSUE-003 保留开放，但不再笼统声称持久化恢复没有撤权检查实现。普通 `resume(id, params)` 仍没有当前调用者 principal 参数；最新 shared boundary 设计文件也明确新的跨 Host 请求绑定 wire 尚未激活。后续在该会话收敛后重新捕获、构建并测试，不追着变化中的工作树将多个时点拼成一个“已验证版本”。本轮可接受 Brick run 的内容寻址运行时保持稳定，结果不受这些外部改动影响。
