# VirtualSet 论文 — claim-by-claim 验证与差异表

> **日期**：2026-06-16
> **方法**：把 §2/§4/§5/§6/§7/§8 的每条实现性声明对照 `entitir/ontology`、`entitir/aip`、`gcp` 实际代码逐条核验（file:line 证据），并实跑相关测试。
> **本轮已落地的修复**：①代码——`StreamingOverflowException` + `LazySetValue.boundedMaterialize()` 预检守卫 + `EvalExpressionTool` 结构化错误 + 回归测试 `OntologyWorldTest.test_streaming_overflow_raises_not_truncates`/`test_streaming_within_budget_returns_full_result`（257 测试全绿）；②论文——§5.6/§5.7 对齐、§5.3/§5.4/§4.1 改写为 IN(SELECT) 子查询真相、§5.8 行数修正、§6 全章 reframe（§6.0.1 实现现实表 + §6.5 taxonomy 更正 + reachability/k=3/ablation 标注）。
> **图例**：✅ 实现且测试 · 🟡 实现但与论文组织不同/被高估 · 🔴 论文与代码矛盾 · ⬜ 设计-only / 未实现 · 📝 本轮已改论文 · 🔧 本轮已改代码

---

## C1 — VirtualSet 抽象 + GCPToSQL 双路径解释器

| # | 论文声明 | 位置 | 代码现实（证据） | 判定 | 处理 |
|---|---|---|---|---|---|
| 1 | 双路径：每算子用 `tryX()→Optional.empty()` 决定 SQL vs streaming | §5.1 | `LazySetValue.filter/order_by/sum/map` 全部此模式 (LazySetValue.java:111-348) | ✅ | — |
| 2 | Lazy：chain 算子不触 I/O，仅 terminal 执行 | §4.3,§5.1 | filter/map/order_by/take 累积 `QuerySpec`，不触库 | ✅（group_by 为 grouped-lazy carrier，非纯 chain；已注明） | 📝 §4.1/§4.2 |
| 3 | L1：字段/布尔/算术谓词、算术 ORDER BY、聚合 | §5.2 | `tryTranslateNode`/`tryTranslateArithmetic*`/`tryExtractOrderByExpr` (GCPToSQL.java:462-698) | ✅ | — |
| 4 | 计算投影 `map(e->{...})` → `ProjectedSetValue` | §5.2 | `tryExtractMapProjection`→`ProjectedSetValue.create` (LazySetValue.java:336-341) | ✅ | — |
| 5 | L2：谓词融合 | §5.3 | 连续 filter 累积进 `QuerySpec.conditions`，`whereClause()` AND 连接 (QuerySpec.java:68) | 🟡 仅"累积式融合"，无 boolean-algebra 重排 | 📝 §5.3 改写 |
| 6 | L2：filter 下推穿过 map | §5.3 | **未实现且方向相反**——map 后 filter → streaming (ProjectedSetValue.java:154) | 🔴 | 📝 §5.3 明确"不做此重写" |
| 7 | L2：filter 下推穿过 join | §5.3 | **无 join 算子**（全代码无此算子） | 🔴 | 📝 §5.3 删除；§4.1 删 join |
| 8 | L3：边导航 → "JOIN 或相关子查询" | §5.4 | **从不发 SQL JOIN**；只发 `fk IN (SELECT id FROM t WHERE …)` 与相关标量子查询 (GCPToSQL.java:897,307) | 🔴 §5.4 示例 SQL 的 JOIN 是虚构 | 📝 §5.4 改写为 IN(SELECT) |
| 9 | L3：cardinality 决定 JOIN-vs-subquery | §5.4 | 无此决策；cardinality 只决定子查询形态（membership vs 相关聚合） | 🔴 | 📝 §5.4 改写 |
| 10 | L3：多跳/反向边导航 | §5.4 | `tryFKChainFieldComparison`/`tryReverseEdgeCount/Agg` 支持多跳与反向 (GCPToSQL.java:263-392) | ✅（以嵌套子查询实现） | 📝 §5.4 改措辞 |
| 11 | **预检 cardinality 守卫 + `STREAMING_OVERFLOW` + "无静默截断"** | §5.6,Claim 5.2 | **原代码相反**：`boundedMaterialize` 静默加 `LIMIT 10000`（无条件分支）或无界全量加载（有 filter 分支）；`STREAMING_OVERFLOW` 全代码不存在 | 🔴→✅ 最严重，已修 | 🔧 新增守卫+异常+错误面+回归测试；📝 §5.6/§5.7 对齐 |
| 12 | once-streaming-always-streaming（Claim 5.2 结构半） | §5.5,§5.7 | `StreamSetValue` 任何算子不返回 `LazySetValue` | ✅ | — |
| 13 | SQL ≡ Streaming（Claim 5.1） | §5.7 | 代码不可自证；AVG-含NULL（SQL 排除 NULL，stream `toDouble`→0.0）、字符串排序 collation 可能分歧 | 🟡 未决 | 待 §5.7 增设边界条件（建议） |
| 14 | 双路径解释器 ~3000 行 Java | §5.8 | 命名文件 ~2817 行；含 db 助手 ~3000 | 🟡 略高估 | 📝 §5.8 改 ~2800 |
| 15 | replay-from-log（SQLCapture） | §5.8 | `SQLCapture.record(...)` 遍布 terminal | ✅ | — |
| 16 | 反向边 N+1 未批处理（诚实披露） | §5.8 | 属实，按元素发相关 COUNT | ✅ 诚实 | — |
| — | 论文未提的真实 tier | — | LIKE 串匹配、`IN(...)` 列成员、`LOWER()` 归一化、skip/last/min/max/reduce/each/distinct/aggregate | 🟡 论文遗漏 | 📝 §4.1 已补部分算子 |

## C2 — 六阶段 agent loop

| # | 论文声明 | 位置 | 代码现实（证据） | 判定 | 处理 |
|---|---|---|---|---|---|
| 17 | `can_chain` 接收者级闭包投影 | §6.3 | `OntologyWorld.completionsForCollection` (OntologyWorld.java:3334)，`ontology_eval` 返回 (EvalExpressionTool.java:97) | ✅ 真实且 RQ6 白盒测试 | — |
| 18 | Phase D 派发到 §5 解释器 | §6.4 | `EvalExpressionTool` 分支 Lazy/Stream/scalar/list/entity | ✅ | — |
| 19 | 六阶段 A.0/A/Reach/C/D/E loop | §6.0 | **不存在**；真实是 `AIPDecisionOrchestrator` 扁平 tool 循环（PLANNING/INVESTIGATION/EXECUTION/SYNTHESIS + Phase 2B），maxRounds 25/8 | ⬜→🟡 | 📝 §6.0.1 实现现实表 |
| 20 | Phase A 输出 `{starting_collection,terminal,intent_one_line}` | §6.1 | 无此结构化 intent 抽取 | ⬜ | 📝 §6.0.1 标 design-only |
| 21 | Reachability BFS（≤4 跳）+ outer-retry | §6.2 | 无本体图 reachability；无 k=3/outer-2 常量 | ⬜ | 📝 §6.2 status 标注 |
| 22 | Phase C present-before-emit 每步 + k=3 内预算 | §6.3 | 真实是"evaluate-then-present-`can_chain`"；无每算子检查点；硬配额 ≤3 `ontology_eval`/run | 🟡 组织不同 | 📝 §6.0.1/§6.6 |
| 23 | **`GCPErrCode` 8 码 taxonomy** | §6.5 | **仅 `FIELD_NOT_FOUND` 存在**；引擎把 member-not-on-receiver 全塌缩到它（`RetirementLaptopTraceTest` 注释自承）；其余 7 码不存在 | 🔴 | 📝 §6.5 改为 target taxonomy + 状态列 |
| 24 | `STREAMING_OVERFLOW` 属 `GCPErrCode` | §6.5 | 是解释器级信号，非 GCP 类型码 | 🔴 | 🔧+📝 已建为 `StreamingOverflowException`，§5.6/§6.5 已注明 |
| 25 | O(L) 收敛界（6L） | §6.6 | 属设计常量；真实驱动用 maxRounds+配额 | 🟡 | 📝 §6.6 status |
| 26 | **C2 ablation 量化 loop 贡献** | §8/Exp C | `ExperimentC_Ablation.runAblation()` `return` 硬编码占位值（0.87/0.55…）+ `TODO` | 🔴 伪造数据 | 📝 §6.6/§8 标注必须移除；待真跑或删 |

## C3 — 部署层 lifters

| # | 论文声明 | 位置 | 代码现实 | 判定 | 处理 |
|---|---|---|---|---|---|
| 27 | Phase A.0 contrastive exemplar library（LRU 200, top-K 3 embedding） | §7.1 | 全代码无 exemplar/embedding/contrastive 实现 | ⬜ | 待：§7 改现在时为 future work（建议） |
| 28 | Phase E heterogeneous-model judge（PASS/REVIEW/RETRY） | §7.2 | 无 judge 代码 | ⬜ | 同上 |

## 评测 §8

| # | 论文声明 | 位置 | 代码现实 | 判定 | 处理 |
|---|---|---|---|---|---|
| 29 | `OntologyWorldTest.test_mode_arithmetic_order_by_pushes_to_sql` | README:81 | 存在并通过（类 116/116） | ✅ | — |
| 30 | `StructMapSQLTest` / `VirtualSetSQLTest` | §5.2 | 34/34、107/107 通过 | ✅ | — |
| 31 | `InterpreterPerfBenchmark`（26-34% 提速） | §5.8 | harness 存在可跑；但无内嵌 baseline，26-34% 不能自证（需对照优化前 checkout） | 🟡 | 待：§5.8/§8.6 注明 harness 仅测绝对耗时（建议） |
| 32 | 3200 题 Spider+KQA Pro+Entitir-Anon × B1-B9 矩阵 | §8 | **零实现**；另有 PhD-chapter harness（CWQ+KQA Pro、~300-500 题、B1/B2/B5），且其数据文件多数缺失 | ⬜ design-only | 待：§8 维持"design + post-execution results"定位，勿用现在时（已基本如此） |

---

## 仍待处理（按优先级）

1. **§7 改时态**（C3 #27/#28）：把 Phase A.0 / Phase E 的现在时陈述改为 future work，与"未实现"一致。
2. **删除/替换 Experiment-C 占位数（#26）**：任何 results 章引用 loop ablation 前，必须真跑或删除 `ExperimentC_Ablation` 的硬编码值。
3. **Claim 5.1 增设边界（#13）**：在 §5.7 显式排除 AVG-含NULL、字符串 collation 等 SQL↔stream 语义分歧，或给出对齐实现。
4. **§5.8/§8.6 标注 perf harness（#31）**：26-34% 需对照 baseline，注明 harness 仅测绝对耗时。
5. **（可选）L3 发 JOIN（#8/#9）/ filter 下推（#6）/ 批处理反向边 N+1（#16）**：作为 future work 已在论文标注；若要兑现需引擎工作。

## 一句话结论

可信、已测的内核是 **接收者级类型守卫 + SQL 下推（filter/count/sum/算术/边导航）**——"安全问数"在 SQL 可翻译链上成立。本轮已把最危险的矛盾（streaming 静默截断 vs §5.6 安全声明）从🔴修成✅，其余矛盾点（L3 JOIN 虚构、L2 下推、GCPErrCode 8 码、六阶段 loop、伪造 ablation、C3 未实现、§8 未实现）已在论文中诚实标注现实，等待按上表兑现或定位为 future work。
