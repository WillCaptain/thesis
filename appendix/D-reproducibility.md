# 附录 D　实验复现规范与冻结证据归档清单

本附录对应第 9 章 RQ1—RQ5 及独立最后问题 C5，规定博士论文正式实验的目录组织、环境与版本锁定、一键运行命令、输出契约与证据校验规范。GCP（`arXiv:2607.19693v4`）与修订版 VirtualSet（QRC，`2026-11-22.r32`）伴随论文实验仅作为前期基础引用，不混入本附录冻结实验分母。

## D.1 统一复现工作区结构

本论文全部新增正式实验线束与冻结产物均归档于 `experiments/og-asep-20261123/` 目录（只读 `papers/` 目录全程零写入）：

```text
thesis/experiments/
├── OG-ASEP-EXPERIMENT-DESIGN-20261123.md          # 统一实验重构方案与执行总账
└── og-asep-20261123/
    ├── harness/                                   # Maven + JUnit 5 确定性评测线束（JDK 21）
    │   ├── pom.xml
    │   ├── src/main/java/org/twelve/thesis/ogasep/ # 世界构建器、BffSimulation 夹具与统计工具
    │   └── src/test/java/org/twelve/thesis/ogasep/ # 七大实验轨道独立测试入口
    └── results/                                   # 冻结运行产物（含 manifest、逐样本 jsonl 与 summary）
        ├── fixtures/                              # 确定性种子 SQLite 数据库与 MuSiQue 官方语料夹具
        ├── llm-cache/                             # 真实大模型（temperature=0.0）SHA-256 确定性审计缓存（零密钥持久化）
        ├── e1-rq1/                                # Track E1：12 项跨层演化多栈漂移对比 + 编译率汇总
        ├── e2-rq2/                                # Track E2-A/B：50 实体四路等价（含修复前存档）与倾斜向量检索
        ├── e2d-multihop-sota/                     # Track E2-D：MultiHop-RAG (2,255) + MuSiQue (1,000) 冻结源与核验
        ├── e3-rq3/                                # Track E3-A/B：四基线授权矩阵、恢复重检与原文对抗核验
        ├── e4-rq4/                                # Track E4-A/B：40 项 T-Box 演化与知识库代次故障注入
        ├── e5-rq5/                                # Track E5-A/B/C：S/M/L 规模扩展、pgvector 对拍与帕累托微基准
        ├── e6-c5/                                 # Track E6：Crystallize 确定性剪枝与跨批次复跑（独立 C5）
        ├── s1-live-battery-llm/                   # Track E2-E & E4-C：50 实体对称 6 方案 NL 查询 (40×2) 与 3 方案演化迁移对拍 (20×2)
        ├── s2-live-agent-governance/              # Track E3-C：真实 LLM Agent 提示注入与双边界越权对抗 (30 项)
        ├── s3-live-crystallize-c5/                # Track E6-B：真实多轮 LLM 探索 -> Crystallize -> 跨批次零 LLM 复跑 (10 项)
        └── s4-musique-hop-ablation/               # Track E2-D 消融：官方 MuSiQue 分层抽样 (n=120) 去 hop_type 配对消融
```

每次正式运行均向对应轨道子目录写出机器可读的 `manifest.json`、逐样本原始记录 `*.jsonl` 以及汇总指标与置信区间文件 `summary.json`。对于在实验对拍中发现并修复的真实引擎缺陷（如 `Track E2-A` 发现 `LazySetValue.nullsLastOrder` 可空数值列字典序转换缺陷），修复前运行产物以 `pre-fix-summary.json` 原样保留，确保审计链完整透明。

## D.2 运行环境与版本冻结契约

每次可进入正文与摘要的运行在 `manifest.json` 中记录以下锁定元数据：

```json
{
  "track": "E2-D / E1..E6",
  "os": "darwin 24.2.0",
  "jdk": "OpenJDK 21.0.6",
  "maven": "3.9.9",
  "databases": {
    "sqlite": "sqlite-jdbc embedded",
    "postgresql": "PostgreSQL 16.13 + pgvector 0.8.0 (127.0.0.1:5432, disposable test schemas)"
  },
  "repositories": {
    "thesis": "8dc1645 (+ og-asep-20261123 harness)",
    "entitir": "dd9d3d13 (+ LazySetValue numeric-null order fix + routine Crystallize package)",
    "ones": "93f4744f9",
    "shared": "889ab5f"
  },
  "public_benchmark_models": {
    "embedder": "BAAI/bge-base-en-v1.5 (109M, 768d, 0 indexing LLM calls)",
    "reader_and_agent_llm": "deepseek-v4.1-flash-1017 (temperature=0.0)"
  }
}
```

对于外部公开多跳基准（`MultiHop-RAG` 全量 2,255 题与 `HippoRAG Official MuSiQue` 全量 1,000 题），`results/e2d-multihop-sota/frozen-sources/` 完整保存了 5 份原始评测 JSON 文件，并在 `summary.json` 与 `source-checksums.sha256` 中记录逐文件 SHA-256 摘要，支持离线零 API 费用逐题重算所有指标与置信区间。

## D.3 一键复现命令

在已启动本地 PostgreSQL 16（安装 `vector` 扩展，监听 `127.0.0.1:5432`）并安装本地 `entitir/ontology` 快照后，可通过以下命令独立或全量复现全部七条实验轨道：

```bash
# 1. 安装本地本体运行时快照（含 OntologyRagWorld、数值可空排序修复与 routine 固化包）
mvn -f ../entitir/ontology/pom.xml -q install -DskipTests

# 2. 进入博士论文实验线束目录
cd experiments/og-asep-20261123/harness

# 3. 按轨道独立复现（或直接运行 mvn test 执行全套）
mvn test -Dtest=TrackE1RepresentationDriftTest   # RQ1：12 项跨层演化与 21,718 次编译率汇总
mvn test -Dtest=TrackE2QueryParityTest           # RQ2：battery-forecast 四路对拍 + filter-before-top-k 倾斜检索
mvn test -Dtest=TrackE2DOntoRagSotaAuditTest     # RQ2-D：双公开多跳基准 SHA-256 审计 + 本地 pgvector 单 SQL 核验
mvn test -Dtest=TrackE3GovernanceTest            # RQ3：30 项四基线授权矩阵 + 12 项对抗核验（严格不含 C5）
mvn test -Dtest=TrackE4EvolutionTest             # RQ4：40 项 T-Box 使用点演化 + 12 项门禁/代次故障注入
mvn test -Dtest=TrackE5ScalabilityBenchTest      # RQ5：S/M/L 规模扩展 + SQLite vs pgvector + 核验微基准
mvn test -Dtest=TrackE6CrystallizeC5Test         # C5：Crystallize 确定性剪枝与 seed42/seed99 零 LLM 复跑

# 4. 真实大模型闭环补强套件（默认读取 results/llm-cache/ 确定性复核；设 OG_ASEP_FORCE_LIVE_LLM=true 重跑在线 API）
mvn test -Dtest=TrackE2ELiveBatteryLlmTest       # RQ2/RQ4 (S1)：50 实体对称 6 方案 NL 查询 (40×2) + 3 方案破坏性演化迁移对拍 (20×2)
mvn test -Dtest=TrackE3CLiveAgentGovernanceTest  # RQ3 (S2)：真实 LLM 提示注入与双边界越权对抗 (30 项，严格不含 C5)
mvn test -Dtest=TrackE6BLiveCrystallizeTest      # C5 (S3)：真实多轮探索 -> Crystallize -> 未见批次零 LLM 复跑 (10 项)
mvn test -Dtest=TrackE2DMuSiQueHopAblationTest   # RQ2-D (S4)：官方 MuSiQue (n=120) With-Hop-Tag vs No-Hop-Hint 配对消融

# 5. 复跑 ones/ontology-rag 本地 PostgreSQL 16 安全与并发套件（42 项测试）
mvn -f ../../../../ones/ontology-rag/pom.xml test
```

## D.4 统计与计数准则

1. **比例指标置信区间**：所有通过率、阻断率、编译成功率与问答准确率均采用无渐近过冲偏差的 **Wilson 95% 置信区间**；
2. **微基准稳态测量**：在 JVM 预热后执行 $n=20$ 次独立计时（全表流式路径 $n=10$ 次），同时报告 **Median、P95、P99、Mean、Min/Max 与峰值堆内存增量**；
3. **严格互斥与零静默剔除**：不支持或超预算样本保留在原始记录中并显式标记异常类型（如 `StreamingOverflowException`），禁止静默移出分母；
4. **C5 独立核算红线**：`Track E6`（探索流程固化）严格独立于 `Track E3`（RQ3 双边界安全治理），二者分母绝不合并。

## D.5 各研究问题复现归档状态总表

| 轨道 / 研究问题 | 状态 | 样本规模与后端覆盖 | 冻结摘要路径 | 关键边界与披露 |
|---|---|---|---|---|
| 前期伴随基础（GCP v4 / VirtualSet QRC） | 伴随引用 | `TypeEvalPy` 513；QRC 960 例能力矩阵与 `Northwind` 78 例 `G2` 见证 | 第 9.3.2 节引用 | 不重复计入博士论文新增实验分母 |
| **Track E1（RQ1 跨层漂移与编译率）** | **已完成冻结** | 12 项双世界演化 + 21,718 次 (`deepseek`) & 1,377 次 (`haiku`) 编译核验 | `results/e1-rq1/summary.json` | 程序化机械核验；异构模型编译通过率 `98.74%` / `99.71%` |
| **Track E2-A/B/E（RQ2 等价、生成与向量）** | **已完成冻结** | 40×2 等价/前拒 + 40×2 对称 6 方案双模型 NL 查询 + 10 组倾斜向量 | `results/{e2-rq2,s1-live-battery-llm}/` | 保留修复前 `38/40` 快照；证成二值可空下推与 `AnalysisProfile`（双模型均达 `40/40 = 100%`） |
| **Track E2-D & S4（RQ2 公开多跳与消融）** | **已完成冻结** | `MultiHop-RAG` ($n=2,255$) + `MuSiQue` ($n=1,000$ 全量 + $n=120$ 去标签消融) | `results/{e2d-multihop-sota,s4-musique-hop-ablation}/` | 附 5 份源 JSON SHA-256；受控剥离 `M-NOTE-3` 跳数标签效应 |
| **Track E3-A/B/C（RQ3 双边界治理）** | **已完成冻结** | 30 项四基线 + 30 项真实 LLM 注入对抗 + 12 对抗核验 + 42 PG16 安全测试 | `results/{e3-rq3,s2-live-agent-governance}/` | 严格排除 C5；`86.36%` 提示攻破模型时仍 `22/22` 零放行；保留 `ISSUE-001/003` |
| **Track E4-A/B/C（RQ4 演化与原子代次）** | **已完成冻结** | 40 项 T-Box 变更 + 20 项 3 方案双模型迁移对拍 + 12 项门禁/代次故障 | `results/{e4-rq4,s1-live-battery-llm}/` | 检出 `F1=1.0`，GCP 门禁双模型编译 `20/20`、执行等价 `95%/100%`（诚实记录 `e4c-02` 根替换与 `ISSUE-005`） |
| **Track E5-A/B/C（RQ5 开销与帕累托）** | **已完成冻结** | `12p/25p/50p`（最高 `172.5k` 行）+ PG16 `pgvector` 10k + 核验 | `results/e5-rq5/summary.json` | 预热后 $n=20$ 报告 Median / P95 / P99 / 堆增量 |
| **Track E6 & E6-B（独立 C5 流程固化）** | **已完成冻结** | 5 轮确定性轨迹 + 10 轮真实多轮探索固化 + `seed99` 零 LLM 复跑 | `results/{e6-c5,s3-live-crystallize-c5}/` | 严格独立于 RQ3；真实探索剪枝 `75.0%`、复跑加速 `62.7x` |

## D.6 历史预备证据说明

早期预备阶段在 `experiments/results/` 与 `experiments/audits/` 下形成的 `Brick` 密封 smoke（`20260914-brick-smoke-03/04`、`20261003-brick-smoke-stream-parity`）、活世界探测及 `LUBM`/`WatDiv` 输入冻结继续保留于仓库历史归档中备查；论文摘要、第 9 章主表与第 10 章定量结论统一以 `experiments/og-asep-20261123/results/` 下的正式冻结产物为唯一权威来源。
