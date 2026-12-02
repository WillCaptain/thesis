# 全量默认 suite 回归清单

| attempt | module | exit | total | passed | failure | error | skipped |
|---|---|---:|---:|---:|---:|---:|---:|
| baseline-attempt-01 | entitir/ontology | 1 | 1169 | 1106 | 38 | 25 | 0 |
| baseline-attempt-02 | entitir/aip | 1 | 318 | 277 | 0 | 13 | 28 |
| baseline-attempt-02 | entitir/world-entitir | 1 | 474 | 434 | 0 | 23 | 17 |
| baseline-attempt-03 | entitir/world-entitir | 0 | 474 | 457 | 0 | 0 | 17 |

计数来自每次实际 Surefire testcase；重跑分表保留，不能相加为独立样本或任务准确率。

## 原因与适用范围

- ontology：63 项非通过中有 1 项 OutlineHttpActionTest 受本地 socket 沙箱限制；其余 62 项涉及推导、夹具/断言或业务链回归，尚未修复与独立归因。七个指定查询/权限/行动/编译锚点均未跳过并通过。
- aip：13 项 error 是隔离副本未挂载 Spider 语料；28 项 skipped 保留原 suite 的外部实验条件。不把未挂载语料说成宿主机必然没有数据，也不把本轮当作已发表查询基准重跑。
- world-entitir 初次：4 项 error 来自审计副本漏带 Maven 声明的 shared/theme/aipp-themes.json，19 项来自本地 socket 限制；不是 23 个生产缺陷。
- world-entitir attempt-03：补全外部主题资源，允许本机测试 HTTP server 后重新运行全量默认 suite；457 passed、17 skipped、0 failure/error。17 跳过为 16 PostgreSQL 测试及 1 真实 LLM 测试。
- 存储 PostgreSQL 测试当前部分硬编码 localhost:5432 及专用数据库命名。虽然宿主机有 PostgreSQL 工具，本轮没有把这些测试连向任何已有服务；隔离数据库与端口可配置性仍待处理。
- 基线只运行默认 Maven suite；源目录中不匹配默认选择规则的外部实验、IT 和 main runners 不属于本次数量。构建阶段跳过测试的 GCP/MSLL/Outline/shared 不计作测试通过。
- 为审计下游模块，ontology/aip 失败后分别执行 build-only install；这些操作不会撤销已记录失败，也不产生全绿依赖链。

## 查询及治理锚点（ontology attempt-01）

| 测试类 | passed | failure | error | skipped |
|---|---:|---:|---:|---:|
| SoundnessParityTest | 43 | 0 | 0 | 0 |
| ProjectionLoweringParityTest | 6 | 0 | 0 | 0 |
| PermissionControlTest | 24 | 0 | 0 | 0 |
| OntologyPermissionTest | 18 | 0 | 0 | 0 |
| ActionDispatchTest | 12 | 0 | 0 | 0 |
| OutlineResilientActionTest | 1 | 0 | 0 | 0 |
| WorldCompileServiceTest | 6 | 0 | 0 | 0 |
