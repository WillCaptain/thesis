# 博士论文新会话交接（2026-09-14）

## 1. 接续目标，而不是另起论文

作者是上海交通大学博士生。当前题目：

**《基于 Outline 语言的本体世界统一建模、查询与受控执行方法研究》**。

中心问题是本体世界的跨层语义一致性：用 Outline 连接模式、关系、查询、行动、决策、权限和世界演化。GCP 与 VirtualSet 是已发表基础，不重复申报它们原有的问题和贡献；博士新增贡献应体现为统一语义、证据侧授权、受控状态转换及独立综合评估。不要恢复 DLI 合并概念。

本轮任务是完成博士论文证据闭环，不是继续无限扩展 Ones/Canvas 功能。通用引擎修复仅在阻塞具体实验时进入关键路径。

## 2. 不可违反的边界

- 用户一直要求不动 `paper/`；实际仓库目录为 `papers/`。两种名称均视为受保护来源，禁止编辑、移动或删除会议论文及材料。
- 用户给定的在线论文优先于本地旧稿：VirtualSet https://arxiv.org/html/2607.18821 ，GCP https://arxiv.org/html/2607.19693 。本交接没有重新获取内容；下一次理论核验须读取在线现行版本并记录版本号/日期，不能仅凭 README 中的 v4 标签。
- 未知事件自由探索与决策自我演进，用户明确表示已在另一个库实现。不要笼统写成“尚未实现”；先定位跨库实现，区分已有机制和尚无端到端证据。
- 用户要求未知事件自我演进实验最后执行。不要让它阻塞 RQ2、授权基础、发布安全和性能实验。
- 类型正确不等于业务正确、权限完整、事务原子性或现实执行成功。审批通过也不等于目标达成。
- 不宣称“NL2SQL 无法授权”：比较应包含数据库权限/RLS、SQL AST checker 等公平基线。
- GenericAgentLoop 和 Canvas 共享机制，但执行状态及资源作用域独立；通用引擎不得加入 Brick、HR、Entitir 或其他业务硬编码。
- 保留其他会话的工作区改动；正式实验不可依赖未记录的 dirty state。线上清理只能针对明确归属本次实验的数据，不得批量清空用户世界。

## 3. 新会话先读这些文件

按顺序读取：

1. `README.md`：当前十章目录、装订入口及交付占位项。
2. `internal/management/NEW-THESIS-PLAN.md`：主题、贡献和 RQ1–RQ5。
3. `internal/management/CLAIMS-EVIDENCE-LEDGER.md`：逐项主张及证据边界。
4. `experiments/EXECUTION-PLAN.md`、`experiments/FRAMEWORK_ISSUES.md`。
5. `chapters/09-experiments.md`、`appendix/D-reproducibility.md`。
6. `internal/management/THESIS-CONSISTENCY-AUDIT.md`。

这些管理记录早于近期代码修复。尤其 ISSUE-001—005、权限/恢复/发布状态必须重新核对当前源码，不能直接照搬“未实现”，也不能因某个测试通过就全部关闭。

## 4. 已完成到什么程度

- 论文已迁移到十章 Outline 本体世界主线；第 3、7、8 章承载综合方法，第 4、6 章重组已发表基础。
- 模拟世界—真实世界闭环图已存在：`figures/07-1-simulated-real-world-closed-loop.svg`。
- 第 9 章已有评价协议，尚不能当作完成的实证章；第 10 章与摘要仍须按最终结果回填。
- 本次检查 `experiments/` 仅有 README、执行计划和问题清单，未发现 manifests/datasets/scripts/results 正式结果包。因此不能声称 RQ1–RQ5 已完成。
- 会话历史中已通过后端建立 Brick 1.4.4 Core Pilot v2，并推进 Entitir 编辑 Agent 的世界创建能力。**本次未重新验证线上世界是否存在、当前 release 或部署版本**；下一会话应检查 `https://12th.ai/ones/` 和实际 Entitir 部署，不假设此前登录仍有效。
- 世界创建方式：公开 URL/本体导入、现有数据库反向建模、需求驱动新建。普通用户的提示应短，允许多轮澄清；不把研究者写好的完美长提示当作 Agent 自主建模成功的证据。

## 5. 近期工程验证：只是回归基线

相关仓库根：`/Users/imac/Documents/code/github/{thesis,entitir,ones,shared,gcp,outline}`。

| 最近运行 | 结果 | 限定 |
| --- | --- | --- |
| Ones/world-one clean test，删除旧脚手架后 | 1,305 项：1,301 通过、4 跳过、零失败/错误 | 当前工作树，不是已部署版本 |
| Entitir/world-entitir clean test | 436 项：425 通过、11 跳过、零失败/错误 | 本会话此前的集成快照；之后变化应重跑 |
| shared/aipp-protocol clean install | 264 全部通过 | 含组件 HTTP/auth 隔离测试 |
| GCP 回调/实体投影 4 类回归 | 16 全部通过 | 不是 GCP 全量测试 |

已修复注册身份夹具、会话级页面清理断言、CSS 断言/共享样式、HR 反向 FK 运行副本、有界查询和 Unknown effect fail-closed 测试。HR 历史 wire 原文未改。重建当前 GCP→ontology→aip 依赖后，领域规则回归通过；这不代表本会话实现了全部上游修复。

跳过项审计：删除两份旧前端脚手架（4 用例），保留 15 项有效外部集成测试：13 PostgreSQL、1 真实 LLM、1 在线组件。前端拆分仍是技术债，并非因删除测试而完成。

详细记录在 Ones：

- `world-one/docs/generic-loop-cleanup-validation-20260914.md`
- `world-one/docs/skipped-test-audit-20260914.md`

临时日志：`/tmp/ones-skipped-audit-tests.log`、`/tmp/entitir-remaining-clean-tests.log`、`/tmp/shared-remaining-tests.log`。应将需要引用的结果转换为可持久保存、脱敏、带 checksum 的基线工件，而不是依赖 /tmp。

### Git / 发布状态

- 本次最后已提交 Ones 审计清理：`7ced2088`，分支 `codex/ones-performance-remediation`。
- **推送未完成**：安全审批拦截了向 `git@github.com:WillCaptain/ones.git` 的 push；已向用户请求该具体目的地的确认，尚无回复。不要声称推送或部署成功，也不要绕过拒绝。
- 该提交仅包括旧测试删除、计划归档和审计/验证文档；此前通用循环、测试修复及其他功能仍有大量未提交混合改动。
- Entitir、shared、GCP 等也有其他会话未提交工作。重新读取 git status/diff/HEAD；不要直接 `git add .`。本次未部署。

## 6. 论文剩余工作：按门槛推进

### P0：冻结研究与实现证据（立即开始）

1. 更新 C0–C5 账本：每项列出形式定义、生产代码、测试、独立实验和限制。
2. 重审五个关键问题：统一算子授权 monitor、group-by 物化预算、恢复再授权、未知事件端到端 trace、发布原子性/隔离。只凭当前代码与测试关闭问题。
3. 分离并提交相关改动，冻结依赖链。正式 run 至少记录 thesis/entitir/outline/gcp；凡涉及 Ones/shared/其他库，也记录全部实际依赖 commit 和部署制品。
4. 运行 ontology、aip、world-entitir 完整回归；上一轮 world-entitir 全绿不能替代前两个模块的全量基线。
5. 在专用可丢弃 PostgreSQL 中验证保留的数据库测试。部分测试包含 TRUNCATE/DDL，绝不可指向生产库。真实 LLM/在线认证验收另列，不掩盖缺环境。

完成标准：有可复建版本、完整 pass/fail/skip 清单和更新后的证据账本。

### P1：公开基准及可复现 runner

- 主世界：冻结 Brick 1.4.4（需验证来源）、官方 reference building models 至少三栋；两个历史 release 用于演化。
- 规模：LUBM/UBA 与 14 个参考查询；查询形状：WatDiv 官方 workload。
- 分开记录 ontology source、instance source、Entitir mapping、作者添加的授权/action overlay；不能把作者策略说成 Brick 官方设计。
- 保存来源 URL、license、版本、checksum、seed、mapping loss、unsupported constructs；不能把 RDF 导入成功说成完整 OWL 语义等价。
- 建立统一 runner：manifest.yaml、samples.jsonl、summary.csv、analysis.md、checksums.sha256，稳定 sample_id。
- smoke → pilot → freeze → formal → audit；失败、超时、拒绝均计入分母，失效运行保留，不覆盖旧结果。
- 线上编辑 Agent 的建模与澄清可作独立可用性案例；博士核心实验仍要能离线/脚本化复现。

完成标准：同一 seed 重跑得到一致分类/样本数，校验脚本能发现缺样本、分母错误和篡改。

### P2：RQ2 查询语义与资源边界

构造公开模型上的查询组合、非法导航、投影/聚合/关系查询，用独立 oracle 对照 SQL 与 Stream，报告 supported/unsupported 片段；验证所有物化路径的上限。运行规模与目标数以执行计划为起点，正式跑前预注册，不为凑数量事后补题。

### P3：RQ3 授权与行动安全（暂不做未知事件演进）

实现或核实从类型化表达式抽取 field/edge/operator/sink 义务的统一检查；SQL/Stream、direct eval、global action、decision、resume 均覆盖。实验含合法误拒绝、越权、sink escalation、撤权后恢复、重放、过期、换 principal、旧 release 与部分失败。

与 RLS、SQL AST checker 及组合基线比较；政策语义和任务意图相同。不把“Agent 无 WRITE”当作全部安全证据。

### P4：RQ4 演化与发布

用 Brick 真实版本差异加独立标注 controlled mutations，评估 breaking changes；在编译、DDL、policy、promotion、event、rollback 等阶段注入失败。验证 active release 不被失败候选替换、单请求版本一致、撤权不被缓存绕过。schema/data/decision/event 恢复分别报告。

### P5：RQ1 语义漂移与 RQ5 成本/案例

- RQ1：同任务比较多表示、schema-first、Outline world，保留修改 patch、时间、映射数、隐藏验收和残留漂移；至少独立复核，作者独自完成时明确有效性限制。
- RQ5：冻结机制后测冷/热推导、授权、lowering、fallback、action 与发布成本，报告分布/CI/资源；本地开销与模型延迟分开。
- 案例：Brick 的预定义 decision→模拟→审批→模拟执行器/现实接口→状态回流；LUBM 作非建筑域例子。仿真执行器不冒充真实设备验证。

### P6：最后执行未知事件自我演进

闭环：未知事件 → 检索既有 action/decision/experience → 类型化 VirtualSet 候选 → 仿真 → 审批 → 实际执行 → 后置条件/目标验证 → 经验记录 → 受审查的标准 decision 固化。

定位用户所说的跨库实现并记录接口；同一 sample_id 贯穿全链。测匹配/拒绝、候选语义正确性、审批修改量、目标达成、经验污染和复用质量。执行成功但目标未验证不得自动算学习成功；不是每次批准都应无条件晋升标准决策。

### P7：论文回填与 SJTU 交付

- 从审计后的结果自动生成第 9 章表图；同步第 10 章、摘要、附录 D、账本，删除预期数值/占位结论。
- 用在线 GCP/VirtualSet 最终版本核对理论、假设、引用与已有实验的归属。清楚区分已发表基础、工程回归、博士新增实验。
- 审核类型保持、查询 lowering、权限组合、世界演化性质的证明前提；限定未覆盖语言片段与外部副作用。
- 补必要架构/执行图、交叉引用、成果列表及作者贡献、致谢、封面和声明。
- README 的字符统计不是学校要求的正文字数。按作者所在学院、学位类型及当年官方规则重新核验模板、字数和提交规范；不能仅以通用校级经验判断可毕业。
- 真正跑通学校认可模板的 PDF/Word 输出并逐页检查。当前 README 中的模板/CSL 命令是建议，不能假定这些资源已具备或排版已验证。
- 最后做导师预审、创新性/已发表内容重复使用审查。不能由 Agent 保证答辩或毕业资格。

## 7. 新会话第一项具体任务

**先做一次“博士论文实验就绪性审计”，不要立刻泛改引擎或跑 formal。**

输出：更新后的主张—实现—证据矩阵、ISSUE-001—005 当前状态、可冻结的代码/依赖清单、Brick pilot 可复用资产及缺失项。然后在 `experiments/` 建复现骨架，优先完成一个 Brick + SQL/Stream parity 的最小 smoke run。

如缺少线上访问、目标数据库或代码推送权限，先完成可离线工作的部分，明确请求缺失授权；不要伪造部署、实验或访问结果。
