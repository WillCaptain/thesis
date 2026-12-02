# OG-ASEP 统一实验方案与执行总账（以 `battery-forecast`、`ontology-rag` 与公开多跳/本体基准为核心）

> **创建日期：** 2026-11-23（最后更新：2026-11-24）  
> **执行状态：** **Phase 0–6 全部完成**（所有实验轨迹、原始输出与统计摘要已冻结于 `thesis/experiments/og-asep-20261123/results/`）  
> **红线守则：** 不修改 `papers/`；不触碰任何线上服务器或生产数据库；不编造未运行数字；保留真实缺陷发现与方法学披露（`M-NOTE-1..4`、`ISSUE-001/003/005`）；不提交或推送代码除非用户明确要求；C5（未知事件与流程固化，Track E6）严格独立于 RQ3（Track E3）。

---

## 1. 共同锁定基线与本地运行环境

| 组件 / 工具 | 本地状态与锁定版本 | 备注 |
|---|---|---|
| `thesis` | `main @ 8dc1645`（工作区含 `og-asep-20261123` 实验线束与第 1/9/10 章回填） | `refs/refs.bib` 已补充 `MultiHop-RAG`、`MuSiQue`、`IRCoT`、`HippoRAG`、`HippoRAG 2`、`GraphRAG`、`SemFlowRAG` |
| `entitir` | `main @ dd9d3d13`（含 `OntologyRagWorld` 8 定义脊柱、`Vector`/`~embed`、`analysis_world_profile`）+ 本地补丁 | 本地补丁含：(1) `LazySetValue.nullsLastOrder` 数值列字典序排序缺陷修复；(2) `org.twelve.entitir.ontology.routine.*`（`Crystallize` 固化闭环） |
| `ones` (`ontology-rag`) | `main @ 93f4744f9` | 含 `OntologyRagRetriever.java`（混合检索器），本地 Java + PostgreSQL 16.13 安全套件 42/42 全绿 |
| `shared` | `889ab5f` | 本地共享 Java 契约 |
| `outline` / `gcp` | 本地 `~/.m2`：`gcp:1.0-SNAPSHOT`、`outline:1.0-SNAPSHOT`、`ontology:1.0-SNAPSHOT` | 全部本地源码构建通过 |
| Java / Maven / Python | OpenJDK 21.0.6 / Maven 3.9.9 / Python 3.14.3 | 本机原生就绪 |
| 数据库与向量引擎 | SQLite（内嵌 JDBC）+ 本地 **PostgreSQL 16.13 + `pgvector` 0.8.0**（`127.0.0.1:5432`） | 本机已编译安装 `pgvector 0.8.0`，支持原生 `OPERATOR("public".<=>)` 下推对拍与微基准 |

---

## 2. 双主基准世界 + 两项公开多跳基准定位

1. **主基准世界 A — `battery-forecast`（结构化多域分析、受控执行与流程固化）**
   - **T-Box 规模**：6 个业务域（`core`、`process`、`bom`、`usage`、`quality`、`knowledge`）、50 个实体、755 个标量属性、74 条正向边（148 条双向导航）。
   - **A-Box 规模**：基于 `BffSimulation` 确定性种子生成的三级本地夹具：`S(12p)`（12 包 / 1,200 电芯 / 41,586 行）、`M(25p)`（25 包 / 2,500 电芯 / 86,368 行）、`L(50p)`（50 包 / 5,000 电芯 / 172,484 行，对齐生产审计规模），以及跨种子泛化集 `seed99`。
2. **主基准世界 B — `ontology-rag`（非结构化混合向量知识库、代次发布与原文核验）**
   - **治理世界（8 实体）**：`KnowledgeSpace`、`Document`、`DocumentVersion`、`Chapter`、`Chunk`、`KnowledgeEntity`、`Mention`、`EntityRelation`，`Chunk` 声明原生 `Vector` 与 `~embed: {"vector": "text"}`，含短期嵌入票据、SHA-256 模型指纹、`filter-before-top-k`（SQLite 10,000 候选失败关闭）、代次原子发布（`active_generation`）、RSA-2048/HMAC 签名调用与 `ontology_rag_verify` 原文锚点核验。
   - **多跳检索生产脊柱 v2（`OntologyRagWorld`，8 定义 = 5 实体 + 3 枚举）**：`Folder(6)`、`FolderLink(3)`、`Document(9)`、`DocumentLink(4)`、`Chunk(9)`（括号内为单实体标量/枚举属性数，全部满足 `WorldCapacityPolicy <= 10`）+ 3 个 768 维 `Vector` 字段。
3. **两项公开多跳标准基准（保障跨领域可复现外部效度）**
   - **`MultiHop-RAG`（COLM 2024）**：全量 $n=2,255$ 道多跳新闻问答（12,646 个本体实体，14,014 次在线 `VirtualSet` 求值）；
   - **`HippoRAG Official MuSiQue`（TACL 2022 / NeurIPS 2024）**：全量 $n=1,000$ 道 2–4 跳组合问答（`2hop=518`、`3hop=316`、`4hop=166`，精确对齐官方 11,656 段 Wikipedia 段落、41,997 个本体实体、7,704 次在线 `VirtualSet` 求值）及 $n=120$ 去跳数标签配对消融集（1,377 次独立求值）。

---

## 3. 已执行实验轨道与冻结结果汇总

所有 JUnit 评测线束位于 `thesis/experiments/og-asep-20261123/harness/`，冻结输出位于 `results/`：

| 轨道 | 对应问题 | 核心规模与对照 | 关键冻结结果 | 冻结产物路径 |
|---|---|---|---|---|
| **Track E1** | **RQ1**（跨层表示与漂移） | 12 项演化任务（`battery-forecast` 6 + `ontology-rag` 6，含 7 项破坏/门禁变更）；对比 `B1` 多表示、`B2` Schema-first 与 `OG-ASEP`；并汇总 3,255 题 `VirtualSet` 编译率 | `Dup(c)`: `3.67 (B1)` / `2.58 (B2)` $\to$ **`0.00 (OG-ASEP)`**；手工同步规则 `44 / 31 -> 0`；I/O 前静态拦截 `1/7 (14.29%)` / `2/7 (28.57%)` $\to$ **`7/7 (100.0%)`**，残留静默漂移 **`0.0%`**；真实 LLM 动态生成 `VirtualSet` 编译通过 **`21,445/21,718 (98.74%)`**（`haiku` 复验 **`1,373/1,377 = 99.71%`**） | `results/e1-rq1/summary.json` |
| **Track E2-A/B/E** | **RQ2**（查询等价、NL 查询与 `filter-before-top-k`） | `battery-forecast` 40 合法四路对拍 + 40 最小非法变体 + 40×2 对称 6 方案双模型 NL 查询；`ontology-rag` 10 组权限倾斜向量检索 + 10k 边界 | E2-A 四路等价 **`40/40 (100.0%)`**（修复 `LazySetValue` 数值排序缺陷前为 `38/40`，已归档 `pre-fix-summary.json`），I/O 前非法拒绝 **`40/40 (100.0%)`**；E2-E 对称 6 方案双模型 NL 查询 `EX` **双模型均达 `40/40 (100.0%)`（`80/80`，可空子集 `100%` vs 无画像裸 SQL `70%`）**；E2-B `filter-before-top-k` **`10/10` `Recall@k=1.0`**（后置过滤 `8/10` 坍塌为空），SQLite `9,999` 通过、`10,001` 抛 `StreamingOverflowException` | `results/{e2-rq2,s1-live-battery-llm}/` |
| **Track E2-D** | **RQ2 / RQ5**（公开多跳检索与问答外部效度） | `MultiHop-RAG` ($n=2,255$) + `MuSiQue` ($n=1,000$)，`0` 索引期 LLM，`109M bge-base-en-v1.5` + `deepseek-v4.1-flash-1017`；本地 PG16 `pgvector` `<=>` 单 SQL 下推核验 | 发现 **纯层级树垄断陷阱（`M2 < M1`：`-14.37 pp` / `-1.75 pp`）**；`MultiHop-RAG` Light（0 LLM, 7 ms）`FactHits@4=76.94% / QA=77.69%` 超 ACL'25 `QD+RR`，Heavy `FactHits@4=87.10% / QA=84.43%`，Adaptive Dual **`FactHits@10=96.05% / QA=85.37%`**（较同模型 `M1` `+26.79 pp`）；`MuSiQue` Heavy **`R@5=82.22% / EM=55.80% / F1=66.85%`**（Dual RRF `R@10=86.58%`，`3hop AllGold@5` `6.01%->54.43%`），超越 `IRCoT+HippoRAG`、`HippoRAG 2` 与 `SemFlowRAG`；完整披露 `M-NOTE-1..4` | `results/e2d-multihop-sota/summary.json` |
| **Track E3-A/B** | **RQ3**（双边界治理，严格不含 C5） | `battery-forecast` 30 项（6 合法 + 24 越权/行动/恢复）对比 PG16 RLS+GRANT、SQL AST、粗粒度 `READ` 与 `OG-ASEP`；`ontology-rag` 12 项对抗核验 + 42 项 PG16 安全集成测试 | E3-A 越权阻断 **`24/24 (100.0%)`** vs `B1 10/24 (41.67%)` / `B2 10/24 (41.67%)` / `B3 8/24 (33.33%)`，合法误拒 **`0/6`**，SQL/Stream 绕过 **`0/24`**，定位诊断 **`18/18`**（诚实记录 `ISSUE-001/003` 开放边界）；E3-B 对抗阻断 **`12/12 (100.0%)`**，PG16 协议安全套件 **`42/42`** | `results/e3-rq3/summary.json` |
| **Track E4-A/B** | **RQ4**（T-Box 演化与知识库代次原子发布） | `battery-forecast` 40 项 T-Box 变更（25 破坏 + 15 兼容，挂载 10 查询 + 5 固化流程）+ 6 阶段发布门失败注入；`ontology-rag` 6 类代次同步故障注入 | E4-A `TP=25, FP=0, TN=15, FN=0`（**`Precision=Recall=F1=1.0`**），6 阶段门禁失败 **`ActiveAfter == R0-v43 (6/6)`**（保留 `ISSUE-005` 共享库隔离说明）；E4-B 6 类故障 **`active_generation == g1 (6/6, 100%)`**，混存跨模型向量 **`0`** | `results/e4-rq4/summary.json` |
| **Track E5-A/B/C** | **RQ5**（规模开销、向量后端对比与成本帕累托） | `S(12p)/M(25p)/L(50p)` 20 次稳态微基准；SQLite vs PG16 `pgvector 0.8.0` 100..10k 对比；`ontology_rag_verify`；探索 vs 固化 & Light vs Heavy 帕累托 | 50 实体热构建中位数 **`20.43 ms`**；`L(50p, 172k 行)` 多跳 SQL 下推 **`3.37 ms`**（`P95=3.95 ms`），`group_by` SQL **`0.97 ms`** vs Stream `82.75 ms`；10k 向量候选下 **PG16 `pgvector` `4.59 ms` vs SQLite 内存 `29.12 ms`（快 `6.3x`，堆增 `1.5 MB` vs `109 MB`）**；`verify` 50 条 **`0.995 ms`**；固化流程运行时 LLM 调用 **`6 -> 0`** | `results/e5-rq5/summary.json` |
| **Track E6** | **C5**（独立最后问题：流程固化闭环） | `entitir/ontology` 新增 `Crystallize` 实现；5 轮 `battery-forecast` 探索轨迹剪枝、`seed42`/`seed99` 零 LLM 复跑与空表前置拦截 | 轨迹步骤 **`26 -> 10`（剪枝压缩率 `61.54%`）**，`seed42` 与未见批次 `seed99` 零 LLM 确定性复跑一致率 **`5/5 (100.0%, total_llm_calls=0)`**，空表 `NON_EMPTY_COLLECTION` 失败关闭 **`5/5 (100.0%)`**（严格不计入 RQ3 分母） | `results/e6-c5/summary.json` |

---

## 4. 分阶段工程与实验推进状态

| 阶段 | 核心产出 | 验收标准 | 状态 |
|---|---|---|---|
| **Phase 0** | 实验重构方案 + 统一目录 `thesis/experiments/og-asep-20261123/` | 方案冻结、代码库基线核对完成 | **已完成** |
| **Phase 1** | 基础构建、本地 PostgreSQL 16.13 + `pgvector` 0.8.0 编译安装、`battery-forecast` 本地夹具缓存 | `entitir/ontology` 与 `ontology-rag` 本地测试绿灯；`pgvector` 可用 | **已完成** |
| **Phase 2** | **Track E2（RQ2）+ Track E2-D（公开多跳双基准审计归档）** | 产出冻结 `e2-rq2/summary.json` 与 `e2d-multihop-sota/summary.json`（含 SHA-256 校验与 `M-NOTE-1..4`） | **已完成** |
| **Phase 3** | **Track E6 工程实现（`Crystallize`）+ Track E4（RQ4）** | `Crystallize` 测试全绿；产出 `e4-rq4/summary.json` 与 `e6-c5/summary.json` | **已完成** |
| **Phase 4** | **Track E3（RQ3）**：`battery-forecast` 四基线授权对比 + `ontology-rag` 12 对抗用例 + 42 项 PG16 套件 | 产出 `e3-rq3/summary.json`，诚实记录基线不对称与 `ISSUE-001/003` | **已完成** |
| **Phase 5** | **Track E1（RQ1）+ Track E5（RQ5）**：12 项多栈漂移评测 + `S/M/L` 与 `pgvector` 微基准 | 产出 `e1-rq1/summary.json` 与 `e5-rq5/summary.json` | **已完成** |
| **Phase 6** | **论文回填与口径收口**：更新第 9 章实验结果与讨论，同步回填第 1、10 章与中英文摘要 | 所有数字精确可追溯至 `results/` 冻结文件与 `sample_id` | **已完成** |
