# 博士论文实验工作区

本目录服务于第 9 章 RQ1—RQ5，不再沿用旧实验拼盘的编号与目录。GCP 与 VirtualSet 会议论文结果属于已发表基础；本目录只管理 Outline 本体世界的独立综合评价。

## 实验矩阵

| RQ | 目标 | 主要工件 | 当前状态 |
|---|---|---|---|
| RQ1 | 表示重复与跨层漂移 | 变更任务、多表示基线、人工记录 | 未建立 |
| RQ2 | 类型拒绝、SQL/Stream parity 与资源边界 | 查询组合集、SQL/内存双 oracle | 密封 smoke + 活世界八项 denotation/结构拒绝 + 资源上界回归；formal 未运行 |
| RQ3 | 算子授权、行动安全与未知事件闭环 | 授权矩阵、未知/对抗事件、消融配置 | 授权搁置；不进入主结果 |
| RQ4 | 编译发布与演化安全 | compatibility 变更集、失败注入 | 活世界版本闸门 + 引擎失败注入/兼容使用点回归；formal 未运行 |
| RQ5 | 成本、扩展性与案例 | JMH/运行时指标、端到端 trace | 未建立 |

预备证据只计对上表协议有贡献者；清单与排除项见第 9 章 §9.11.3。

## 证据规则

1. 每个正式结果必须绑定 commit、world release、数据集、环境和随机种子；
2. 现有测试只能证明实现回归，不能直接作为任务准确率；
3. 在线模型的失败、超时和格式错误不得从分母中删除；
4. pilot、formal 和 invalidated 运行必须分开；
5. 原始结果落入新的 run-id，禁止覆盖已进入论文的记录；
6. 不向 `papers/` 写入任何内容。

详细目录和 manifest 契约见 [`../appendix/D-reproducibility.md`](../appendix/D-reproducibility.md)，主实验协议见 [`../chapters/09-experiments.md`](../chapters/09-experiments.md)。

后续阶段顺序和工期以[论文完成总计划](../internal/management/THESIS-COMPLETION-PLAN.md)为准，逐项依赖见[工作板](../internal/management/THESIS-WORKBOARD.md)。[`EXECUTION-PLAN.md`](EXECUTION-PLAN.md)保留各 RQ 的实验细则；[Entitir 验证计划](ENTITIR-VERIFICATION-PLAN.md)规定工程验收。RQ2、基础授权和发布先做 pilot，再冻结共同实现运行 formal。未知事件自我演进实验最后执行。

## 当前实现锚点

- 查询：`SoundnessParityTest`、`ProjectionLoweringParityTest`；
- 权限：`PermissionControlTest`、`OntologyPermissionTest`；
- 行动与恢复：`ActionDispatchTest`、`OutlineResilientActionTest`；
- 决策：`DecisionExamplesTest`、`DecisionCenterExecutionChainTest`；
- 自由探索：`CompanyQueryDeepSeekTest`、`OntologyAutonomousExploreServiceTest`、`HrEaiAutonomousExplorationOrchestratorTest`；
- 发布：`WorldCompileServiceTest`、`DecisionDraftSyncTest`、`HrEaiOutlineCompilationPublishTest`。

这些名称仅用于定位。正式运行前必须核对测试是否仍存在、是否被跳过以及完整 suite 的实际结果。

## 2026-09-14 实际交付与使用

[实验就绪性审计](../internal/management/EXPERIMENT-READINESS-AUDIT-20260914.md)及[更新后的主张账本](../internal/management/CLAIMS-EVIDENCE-LEDGER.md)已区分现有机制、局部回归和独立实验。ISSUE-001—005 均未达到关闭门槛。正式冻结尚被 ontology 回归、外部环境和未闭合的安全/资源性质阻塞。

三栋官方 Brick/Mortar 模型按固定 seed=42 映射，保留 63 个 Point、24 个 Equipment；完整源文件和映射损失见 [数据说明](datasets/brick-1.4.4/README.md)。两次可接受 smoke 分别为 [run-03](results/20260914-brick-smoke-03/analysis.md) 和 [run-04](results/20260914-brick-smoke-04/analysis.md)，各 24/24 查询与独立 SQL/Python oracle 一致。两次运行使用相同源码/运行时字节、sample_id、分类、结果和路径。[复现/篡改审计](audits/20260914-readiness/smoke-verification.json)检测了七类损坏。

normal 路径允许引擎自行 fallback；forced Stream 使用真实 `LazySetValue.runInMemory`。`completed_repository_reads` 记录真实 repository 返回，`lowering_capture` 是 SQL 生成文本，不是完整 JDBC 拦截日志。例如类型过滤在 normal 走带谓词 SQL count，在 forced Stream 走行物化后求值；基础 count 本身可能仍由数据库计数。不能把全部样本都称作纯 SQL fast path 与纯内存路径。

`run-01` 因运行期间 Maven 替换 SNAPSHOT jar 被标记 invalidated，原始 24/24 输出仍保留；`run-02` 在复制运行时阶段失败，未运行样本。后续 runner 采用内容寻址的固定运行时副本，前后校验哈希。权威接受状态见 [run-index.json](results/run-index.json)，不覆盖失效运行。

2026-10-03 在 Ones/Entitir 活世界注入同一 fixture 后，交互式/代理复跑合法查询与结构非法探针（见 [live-world pilot](results/20261003-brick-live-world-pilot/analysis.md)）。同日用 20260914 源码快照重建工作区跑密封 [stream-parity smoke](results/20261003-brick-smoke-stream-parity/analysis.md)：24/24 四路一致，表见 [brick-smoke-20261003-stream-parity.md](tables/brick-smoke-20261003-stream-parity.md)。均非 formal。

在论文仓库根执行（以下只运行 smoke）：

```bash
# 已有结果的离线审计，不需要 Java、数据库或 Python 第三方依赖
python3 experiments/scripts/verify_results.py experiments/results/20260914-brick-smoke-03
python3 experiments/scripts/verify_results.py experiments/results/20260914-brick-smoke-04

# 当前会话临时构建树上新建 run；run-id 不得复用
python3 experiments/scripts/brick_smoke.py \
  --workspace /tmp/thesis-readiness-20260914 --run-id my-brick-smoke

# 从已接受结果生成表，不能用 invalidated run
python3 experiments/scripts/build_smoke_table.py \
  experiments/results/20260914-brick-smoke-03 experiments/tables/brick-smoke.md
```

结果目录提供 JSON 格式的 `manifest.yaml`（合法 YAML 1.2 子集）、samples、summary、analysis、checksums、源码输入、运行时身份和每路径原始输出。`experiments/.cache/runtime/` 为可丢弃本机运行时副本，不进入 Git；从哈希记录及源码重建后可重新运行。独立源码归档、附加 Maven 资源、实际依赖 jar 哈希及[逐测试回归清单](audits/20260914-readiness/REGRESSION-REPORT.md)均已保留。`outline-ai-plugin` 的传递依赖仍使用精确归档的预构建 jar，本轮未重建它；这也是不能宣称全链 formal 冻结的限制。

如 `/tmp` 副本已丢失，可从 `audits/20260914-readiness/source-snapshot.tar.gz` 与 `supplement/additional-sources.tar.gz` 解压到新的专用目录。创建独立 Maven cache 并按审计记录重建 GCP/MSLL/Outline/shared → ontology → aip → world-entitir；其余第三方依赖必须匹配保存的版本与哈希。`prepare_workspace.py` 可捕获当前工作树的新快照，但不能把之后变化的工作树冒充本轮源码；新源码应使用新审计目录和 run。

ontology 全量默认 suite 为 1106 passed / 38 failure / 25 error；AIP 为 277 passed / 13 error / 28 skipped（13 error 为外部 Spider 语料未挂载）；world-entitir 在补齐捕获资源和本地端口环境后为 457 passed / 17 skipped / 0 failure/error。后者的跳过为 16 PostgreSQL、1 真实 LLM。它们不是论文任务准确率。下一步先收敛 ontology 回归与 ISSUE-002，再扩展 RQ2；未知事件自我演进 benchmark 最后执行。

上述计数只绑定归档源码。本轮结束时 Entitir/Ones 仍有其他会话提交前的源码变更，尤其恢复审批已出现新的撤权检查与审计测试；已另存源观察，不并入先前测试结果。新工作树必须用新的 `--audit-dir` 和 run-id 捕获、构建及验证。
