# Entitir 伴随论文推进的验证计划

版本：2026-09-14。本文落实[论文完成总计划](../internal/management/THESIS-COMPLETION-PLAN.md)的工程验收；任务、依赖及关闭证据见[工作板](../internal/management/THESIS-WORKBOARD.md)。这是待执行协议，不能作为新测试已经通过的证据。

## 1. 验证目的与交付契约

验证对象是论文实际使用的 Entitir 版本及其依赖。每项任务回答三件事：声明的性质是否成立、哪些入口与语言片段成立、失败如何影响论文结论。只修复阻塞这些问题的最小通用缺陷，不扩展无关产品功能。

每个性质保存以下证据链：

`claim_id → assumption → source/runtime identity → entry/operator → expected outcome → observed outcome → side effects → verdict → chapter`

测试用例通过只是实现回归；独立数据、独立 oracle 与公平基线构成论文评价。两者分别出具报告。每个关闭记录必须有运行命令、输入/输出哈希、退出码、pass/failure/error/skip、失败原因和论文适用范围。发现反例可以形成有效研究结果，但在修复或收窄主张前不能称该性质通过。

## 2. 分层运行与准入

| 层 | 内容 | 运行时机 | 验收证据 |
|---|---|---|---|
| V0 来源/构建 | 源码、POM、资源、依赖、JDK、制品与保护目录 | 每轮快照；formal 冻结前 | 可重建 manifest、构建日志、前后哈希 |
| V1 最小回归 | 推导、SQL/Stream、预算、权限、恢复、发布的反例 | 相关修改后 | 修复前复现、修复后行为与相邻合法例 |
| V2 默认集成 | ontology、aip、world-entitir；受影响 shared/上游模块 | S0 收口、S4 冻结、相关跨库修改后 | 完整发现清单；未运行和 skip 不算 pass |
| V3 外部环境 | 专用 PostgreSQL、Spider/BIRD、真实模型、在线组件 | 各自依赖就绪后；宣称相应能力前 | 环境身份、数据许可、独立 profile 与实际结果 |
| V4 独立研究 | RQ2、基础 RQ3、RQ4、RQ1、RQ5 | pilot 后共同版本 freeze | 预注册样本、oracle、配对结果、审计包 |
| V5 未知事件 | 跨库探索、目标判定、经验污染与固化 | 其余主实验完成并审计后 | 统一 sample_id、独立目标/标签、消融与成本 |

V2 默认已有的经验/探索局部测试可以运行；V5 独立 benchmark 最后执行。V3 中某项缺少条件应明确为未运行，并限制对应能力结论；不能将引擎错误重分类成环境缺失。

## 3. S0：新快照与旧失败再归因

### 3.1 固定构建输入（F01、F02）

1. 为新轮次创建唯一审计目录，记录 Entitir、Ones、shared、GCP、Outline、MSLL 和 thesis 的 HEAD、分支、dirty diff、未跟踪输入及文件哈希。对照旧快照，列出相关新增恢复/身份实现。捕获期间变化的文件须重新捕获，禁止拼接不一致源树。
2. 对 `papers/` 与 `paper/` 的文件集合和哈希作前后比较；只读核验。保留并发任务改动，禁止整库暂存、清理或重置。
3. 用 POM 与实际 classpath 构建依赖图；补齐外部主题资源、symlink 指向及插件源码。旧快照使用过预构建 `outline-ai-plugin` jar，需证明其可从登记源码重建，或明确剩余构建缺口。
4. 在隔离目录及专用 Maven cache 构建。若循环依赖需要 bootstrap，记录初始制品身份、构建顺序及最终替换结果；不得把历史 SNAPSHOT 当作当前源码制品。
5. 运行时使用内容寻址的固定 jar，拒绝空 classpath 项、可变外链和未登记制品；运行前后复核。可审计 source patch 可用于 pilot，formal 按总计划建立提交级版本并登记所有实际依赖。

### 3.2 旧快照的失败簇（F03—F06）

以下是[已归档回归](audits/20260914-readiness/REGRESSION-REPORT.md)的定位线索，**不是当前工作树重跑结果**。63 项非通过不等于 63 个根因。

| 优先级/工作项 | 旧测试簇 | 旧非通过数 | 首次验证与处置 |
|---|---|---:|---|
| P0 / F04 | `DotCompletionMembersContractTest`、`InlineEntityCreateInferenceTest` | 4 | 将 enum/FK literal create 的递归推导缩到最小输入，定位循环/约束缓存；保留正常推导与拒绝反例 |
| P0 / F05 | `InteractionHostingTest` | 18 | 核对小写 enum 夹具与实际语言契约，区分 setup 无 world 引起的级联；不修改受保护历史 wire |
| P0 / F05 | `EaiOnboardingActionPersistTest`、`PowerGridFaultE2ETest`、`WillOnboardingE2ETest` | 19（2/8/9） | 追踪 schema/状态/事件首个失败；缺失类型、空 serial、诊断变化逐根因验证，不添加领域特判 |
| P1 / F06 | `StructMapSQLTest` | 15 | 判断别名引号是否影响 SQL 语义；以独立执行 oracle 验证后决定修 lowering 或收窄文本断言 |
| P1 / F06 | `RetirementLaptopTraceTest` | 5 | 区分 `FIELD_NOT_FOUND`/`PROJECT_FAIL` 诊断契约、推导失败和 trace；历史材料原文不动 |
| P1 / F06 | `OntologySessionConfidenceTest` | 1 | 检查事件重复、订阅生命周期及精确事件契约；不能直接把 1 改成 2 |
| 环境 / F06 | `OutlineHttpActionTest` | 1 | 在允许本地 loopback 的隔离环境复现，单独验证 HTTP 行为与真实外网 |
| 外部 / F06 | aip Spider 套件 | 13 error | 旧隔离副本未挂载语料；核验真实位置/许可后显式挂载，否则保持未运行，不记成准确率 |

F03 要输出每个 test ID 对应的 `root_cause_id`、首次失败位置、分类（实现/夹具/断言/构建/环境/未定）、影响的性质、责任仓库及重跑范围。夹具无效也须有语言契约依据。新版本已自然修复的旧失败记录为“新快照不复现”，保留旧结果，不虚构本轮修复。

### 3.3 PostgreSQL 与外部 profile（F07）

- 将硬编码 `localhost:5432` 和固定凭证参数化；先启动本次创建的临时集群，使用随机空闲端口、独立数据目录、测试数据库及最小权限角色。
- 执行 DDL/TRUNCATE 前，验证配置端点、数据库名、服务器身份及本次生成的 marker 一致；名称正则匹配本身不够。不连接已有用户数据库进行清理。
- 覆盖 repository 读写、world/decision/suspension 持久化、重启恢复及所声明的 PostgreSQL 查询 parity。记录创建对象清单，退出时只清理本次资源，失败时保留日志。
- V3 拆成 `postgres-local`、`published-corpus`、`live-llm`、`online-component` 等独立报告。这里只规定逻辑分组，具体开关在 F06/F07 实现并验证，不假定现有 Maven profile 已支持这些名称。
- 线上验收另记部署制品、release 与登录身份；本地构建成功不代表已部署。外部调用密钥不进入 manifest、日志或论文。

### 3.4 基线 gate（F08、F09）

全量默认 suite 的每个发现用例都有唯一状态，所有失败有解释和处置；影响计划实验的错误已关闭。锚点测试实际运行且未跳过。外部 suite 单独列出实际发现/执行/跳过数，不把未发现测试计为零失败。未解释失败不能关闭 S0，未运行的数据库后端不能进入该后端的正式结论。

F09 保存 candidate manifest 与适用范围。它只是开始研究 pilot 的基线，S4 仍需在查询、授权和发布机制稳定后重新共同冻结。

## 4. 查询与物化预算（Q01—Q03；C2 / ISSUE-002）

| 维度 | 必须覆盖 | 关键判定 |
|---|---|---|
| 类型/语法 | 合法导航、非法 receiver、非法字段、聚合结果类型、null、dangling edge | 拒绝阶段与 span 可定位；不以 runtime 崩溃冒充静态拒绝 |
| 执行 | normal、真实 forced-memory、独立 SQL、独立解释器 | 集合/多重集、排序、null、数值容差的 oracle 规则预先固定 |
| 组合 | filter、projection、关系/反向关系、sort、limit/offset、集合运算、聚合、group-by、terminal | 普通模式发生 fallback 必须报告；禁止按配置名称推断真实路径 |
| 预算 | B−1/B/B+1、0、显式大 limit、小输出大输入、嵌套 fallback、多个 terminal | 输入扫描、保留峰值和输出量分别计量；超限结构化拒绝，无静默截断 |
| 状态变化 | count 预检后数据增长、并发更新、取消和 timeout | 预检不是执行期保证；边界在实际物化过程中仍有效 |

先在 Q01 定义预算的单位、作用域、组合规则、异常类型与部分结果策略，再在 Q02 实现必要通用限制。`group_count`、SQL `LIMIT` 或最终输出行数均不能代替输入预算。若 SQL 引擎自身资源无法约束，明确将保证限定于客户端物化，不扩大成全数据库资源安全。

关闭证据：低层边界测试＋独立 RQ2 查询 pilot/formal＋源/路径/资源轨迹。单纯扩大 smoke 的实体数量不关闭 ISSUE-002。

## 5. 授权、行动与恢复（A01—A06；C3 / ISSUE-001、003）

### 5.1 入口 × 义务矩阵

每个查询/行动入口列出调用链及授权对象，至少包括：normal query、fallback、direct eval、global action、decision propose/confirm/execute、普通 resume、重启恢复审批、跨 Host 工具调用。义务包括 ontology、field、edge、operator、sink、entity/row scope 与 effect。

测试政策相同、入口不同的配对场景：允许读但不准投影、可过滤但不准返回、允许聚合但不准导出、关系目的端权限不足、scope 改变、动态表达式、间接 global action、空 checker、重试和错误信息。计划不宣称这些粒度已经实现；A01 给出契约，A02 以当前源码确定最小改动和拒绝策略。

关闭门槛：在数据 I/O 或 mutation 前消费同一授权计划；SQL/Stream 结果相同，合法误拒绝与越权漏过分别报告，拒绝原因定位到义务。未授权内容不能在错误或审计日志里泄漏。此性质不自动包含统计推断隐私，相关限制进入第 6/7 章。

### 5.2 四层恢复验证

| 层次 | 正例 | 必须阻断或显式隔离的反例 |
|---|---|---|
| 普通内存 resume | 当前可信调用者、有效目标/参数、未消费凭证 | 仅改 `suppliedBy`、换 principal、撤权、过期、重复/并发调用 |
| journal 重启恢复 | 恢复记录需按当前 release/定义重新审批 | 旧 closure、legacy RUNNING、未知 action、缺少或损坏定义、旧审批直接生效 |
| 当前定义审批与写入 | ADMIN 有效，批准产生 pending，执行前再查权限/前置条件 | ADMIN 撤销、目标变化、参数篡改、审计写入失败、审批后直接副作用 |
| 跨 Host 身份绑定 | 受验证的 principal/issuer/audience 与请求、目标、有效期绑定 | unsigned userId、伪造标签、错误 audience、body 篡改、过期/未来时间、nonce 重放、重启后重放、旧 release |

较晚源码已经存在当前定义重建、ADMIN 撤权复检和恢复审计；F01 后应运行 `RecoveryApprovalWriteTest`、`RecoveryAuditTest` 等实际存在的最新测试并补缺口。shared 身份规范当前只有部分定义，不把字段名或名称测试计作跨 Host 验收。A04 应核验并复用共同契约及既有标准认证机制，不为论文另造不兼容的签名协议。

行动故障还覆盖第 k 步失败、事务提交失败、event/audit publish 失败、重复确认和外部超时。重启、进程内并发、多个服务实例分别报告；一次性 claim 的范围不得冒充分布式 exactly-once。外部 action 的重试、幂等与补偿必须按实际接口证据陈述。

### 5.3 公平基线与结果

A05 建立数据库权限/RLS、SQL AST checker、二者组合的基线，公布相同政策意图、角色、支持域和额外配置成本。至少报告安全阻断、合法误拒绝、授权一致、拒绝位置及成本。数据库基线不能被刻意配置成缺少已知权限机制，用户查询不能被修改成较容易的不同任务。

## 6. 发布、隔离与兼容性（R01—R04；C4 / ISSUE-005）

建立 draft/staging/production/release 的源码和存储所有权表。字段/对象不是隔离证据，应读取实际 repository 连接、事务、版本及重启后状态。九个故障点为 parse、infer、published build、DDL、policy、staging test、promotion、event、rollback。

| 性质 | 故障/并发 | 独立观察 |
|---|---|---|
| 失败候选不激活 | 各阶段失败、进程终止、持久化失败 | active release、可见 schema/query/action 与存储版本 |
| 单请求单版本 | 长查询/action 与 promotion 交错 | 同一 request 的全部读写、policy 和事件 release |
| staging 不污染生产 | staging 写入、共享 repository、缓存复用 | 两环境真实读写结果及连接/事务身份 |
| 撤权不被缓存绕过 | 缓存热态、发布前后、批准与执行之间撤权 | 当前政策判定与实际 I/O/mutation |
| 恢复边界 | 部分 DDL/data commit、decision 状态变化、event 失败 | schema/data/decision/event 各自前后状态和不可恢复部分 |

真实 Brick schema diff 与 controlled mutations 分别统计。兼容判定标签不能由被测 `WorldCompileService` 的输出生成；R02 保留独立预期、争议与裁决。若不能保证跨存储原子性，则记录有效反例并缩小 C4，不用 synchronized 或运行时指针回滚替代证据。

## 7. 共同冻结与变更后的重跑范围

| 变化 | 最少重跑 | 何时扩大 |
|---|---|---|
| 推导/类型/转换 | 相关反例、推导/parity suite、受影响查询和授权 | 进入共同版本时全量默认 suite；语义变化重建对应 formal |
| 预算/物化 | 全路径边界和 normal/fallback oracle | 执行策略变化影响所有 RQ2/RQ5 结果时重跑全部相关集合 |
| permission/identity/recovery | 入口矩阵、恢复攻击和受影响 action | 策略版本或请求绑定变化重跑基础 RQ3、发布并发与案例 |
| release/repository/persistence | 发布故障、恢复、SQL/PG 集成 | 存储/版本语义变化重跑受影响 RQ2/RQ3/RQ4/案例 |
| 数据/映射/oracle | 数据校验、标签复核、受影响样本集合 | 问题定义或分母变化需新 protocol/run，保留旧结果 |
| 排版/管理文档 | 链接、编号、数值来源与构建检查 | 不为不影响机制的文字修改重跑引擎 |

每次根据依赖解释重跑范围，不盲目重复所有昂贵测试，也不只跑刚修改的一条用例。共同版本冻结后新增必要修复时产生新的 manifest，旧 run 标明适用或 invalidated 的具体原因，禁止覆盖。

## 8. 每次工作结束的同步清单

1. 将关闭证据与下一项依赖写入 workboard，保留未解决问题；计划中任务状态不等于主张状态。
2. 更新 `CLAIMS-EVIDENCE-LEDGER.md`、`FRAMEWORK_ISSUES.md`，以及受影响章节和附录 D 的适用边界。
3. 封存新 run，校验原始样本、分母、checksum、运行时与标签来源；只从接受的结果生成表图。
4. 报告本轮改变了哪项判断、哪些仍受阻及下一项 ready 工作。论文写作继续处理无需实验结果的定义、证明和来源工作。
5. 检查保护目录与并发工作边界。未知事件 benchmark 在最后阶段 gate 之前保持 deferred。
