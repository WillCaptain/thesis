# Outline 本体世界实验问题清单

2026-09-14 依据当前源码重新审计。版本、生产代码及测试证据见[实验就绪性审计](../internal/management/EXPERIMENT-READINESS-AUDIT-20260914.md)；逐项状态如下，五项均未达到关闭条件。

**快照边界：** 本轮结束时检测到其他会话继续修改 Entitir/Ones。回归和 smoke 只绑定已归档的构建输入；最新源码补记见审计 §8，不能将较早通过数套用到较晚工作树。

## ISSUE-001：统一算子授权 monitor 未闭合（开放）

- 影响：RQ3 查询授权、SQL/Stream/direct eval/global action/decision/resume 旁路。
- 已有：PermissionRegistry、ExpressionEffectAnalyzer、Host RuntimeEvaluate 只读 effect 闸、action/decision 可选 checker、实体级 `queryIds` READ。
- 2026-10-07 A01：已冻结政策单位与入口×义务矩阵（`20261007-a01-auth-policy/`）。
- 2026-10-07 A02：`AuthorizationMonitor` 已在 `queryIds`/`evalAuthorized`(+Stream) 消费同一计划；FineGrainPolicy 可拒 field/edge/operator/sink；AIP/Host 在绑定 `EntitirAuthContext` 时闸门。证据：`20261007-a02-auth-monitor/`。**问题仍开放**。
- 缺口：未绑定 principal 的 `world.eval`/工具仍可旁路；无生产 grantField API；resume/跨 Host 与 formal 攻击集仍属 A03–A06；可选 checker 默认仍允许（除非 `withFailClosedExecutionHooks`）。
- 2026-10-09 A05/A06 prep：公平基线脚手架与 query/action harness（`20261009-a05-fair-baselines/`、`20261009-a06-pilot-prep/`）；独立 oracle 与基线对照仍待人工。问题仍开放。
- 关闭条件：每个入口在 I/O/mutation 前消费同一授权计划；冻结攻击集与合法对照，报告定位信息和公平 RLS/SQL AST 基线（A02–A06）。

## ISSUE-002：物化预算未覆盖 Q01 全契约（开放）

- 影响：RQ2 资源安全；不阻塞有界小数据语义 smoke。
- 2026-10-06 Q02：`ensureWithinMaterializeBudget()` 已接到 interpreter group_by、to_list、each、reduce、evalFilter LazySet 与带 LIMIT 的 boundedMaterialize；超限抛 STREAMING_OVERFLOW，不截断。证据：`20261006-q02-materialization-budget/`。
- 2026-10-06 Q03：Brick 四路 24/24 且 B=10 对 63 Point overflow 仍有效；不能关闭本问题。
- 仍缺：Q01 三元组（retained_peak / output_count）分计量；COUNT 非并发快照；cancel/timeout；规模覆盖（Q03）。不能用 SQL 聚合或默认 10000 远大于 24/63 来关闭本问题。
- 关闭条件：统一输入预算或结构化 overflow、零部分结果；规模实验覆盖所有物化路径。

## ISSUE-003：恢复再授权已部分实现，当前身份/版本绑定未闭合（开放）

- 已有：ResumptionEngine expiry、参数校验、原子 claim、beforeResume、恢复审批与 retirement；RecoveryActionsController 验证身份及 ADMIN。A03 增加 `resumeAction(Principal)`、可选拒绝 label-only（`ENTITIR_RESUME_REQUIRE_PRINCIPAL` / `withResumeRequiresPrincipal`）、decision/recovered guard 优先当前 AuthContext 并复检 WRITE；批准仍零执行。
- 测试：`ResumeReauthContractTest`（普通/恢复分开、撤权、批准零副作用）、ResumptionParameterContractTest、RecoveredActionApprovalTest、RecoveryAuditTest 等。审计包：`experiments/audits/20261007-a03-resume-reauth/`。
- 缺口：默认仍允许 label resume；跨 Host 本地契约与 durable replay 已验证但生产 IdP/代理/多副本未验收；Host/AIP 入口未必改用 Principal 重载。
- 关闭条件：普通/持久化恢复分别验证当前 principal、scope、撤权、release、expiry 和一次性凭证；并发只执行一次不能替代授权证据；生产默认关闭 label bypass。
- 2026-10-07 A03：引擎侧当前 principal WRITE 复检与批准零副作用已有 JUnit 证据；问题因 Host/默认兼容与跨 Host 契约仍开放。
- 2026-10-07 A04：shared/Ones/Entitir 共同契约 `verified-request-v1` 与本地 Postgres 持久化 replay、Host→Entitir 边界审批已复跑（`20261007-a04-cross-host-identity/`）。生产 IdP/代理/多副本与默认开启仍未验收，问题仍开放。

## ISSUE-004：跨组件未知事件闭环缺少统一 benchmark（最后执行）

- 已有：Entitir 路由/探索/decision draft；world-entitir EventGoal、ExperiencePlan、Postcondition、Feedback、Promotion；Ones 通用循环与 provider/event continuation。
- 影响：未知事件候选、实际化、目标验证、经验污染和模板固化质量。
- 缺口：同一 sample_id 贯穿 match/explore/simulate/approve/actualize/verify/publish 的冻结 trace 与独立 oracle。
- 关闭条件：完整 benchmark；执行成功而目标未验证不能算学习成功。本轮只定位机制，不执行该项实验。

## ISSUE-005：发布版本/运行时分离已实现，原子性/数据隔离仍待证（开放）

- 已有：WorldDraftStore 持久化 release/domain/recipe；WorldSession.promoteToProduction synchronized 且先构造再切换；staging/production 独立实例、恢复时独立装载及 suspension lifecycle。
- 测试：WorldCompileServiceTest、MultiDomainReleaseLifecycleTest、PublishedEnvironmentRestoreTest、PublishedSuspensionLifecycleTest。
- 缺口：buildRuntimeClone 可共享 repository；运行时指针、版本字段、持久化与事件没有共同事务/回滚实验。不能写成没有 release，也不能由 synchronized 推出数据库级原子性。
- 2026-10-06：R01 已记录所有权表（`20261006-r01-release-ownership/`）。默认 promote **共享 repository**。问题仍开放。
- 2026-10-07 R03：九阶段失败注入与 pointer/schema/data/decision/event 分项 oracle 已本地复跑（`20261007-r03-failure-injection/`）。默认共享 repository 与 formal RQ4 仍开放。
- 2026-10-09 R04 prep：`20261009-r04-pilot-prep/` + `Rq4DefinitionDiffVerdictHarnessTest`（system verdicts only）；评分仍待 R02 独立标签冻结。问题仍开放。
- 关闭条件：编译、DDL、policy、promotion、event、rollback 注入失败；失败不激活、单请求单版本、撤权不被缓存绕过；schema/data/decision/event 恢复分别报告。

## 就绪性门槛

源码重建后的 ontology/aip/world-entitir 全量基线、可丢弃 PostgreSQL、dirty 变更分离及部署身份仍须完成。失败保留在审计包，Brick smoke 不得越过这些门槛升级为 formal。只在具体实验受阻时推进必要引擎修复。
