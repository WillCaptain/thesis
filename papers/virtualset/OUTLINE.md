# VirtualSet 论文 Outline (v0.1)

> **Status**: DRAFT — 2026-05-29 起草
> **Spec source**: [`../legacy/meta/split-decision.md`](../legacy/meta/split-decision.md) §1 + §5
> **Reviewer checklist**: [`../legacy/meta/review-reviewer2.md`](../legacy/meta/review-reviewer2.md) W1-W10 + M1-M14
> **GCP sibling**: [`../dli/`](../dli/) — VirtualSet 论文引用 GCP 论文的机制与定理，不重证
> **Application-content boundary**: VirtualSet 论文持有 C1/C2/C3 应用 + 系统贡献；GCP 论文持有理论；详见 [`SOURCES.md`](SOURCES.md)

---

## §0 Framing

**论文定位**：**系统 + 应用论文**（不是 PL 理论论文）。

VirtualSet 论文承担两件事：
1. **系统贡献**：VirtualSet 抽象 + 双路径 GCPToSQL 解释器（C1）；agent loop 六阶段协议（C2）；部署层模式（C3）
2. **应用实证**：NL2SQL × ontology 上的工程实验

**不承担**：
- GCP mechanisms 形式化（已让渡给 GCP 论文）
- P1/P2/P3 substrate-requirements paradigm 论证（在 GCP 论文 §6 首发）
- substrate 通用性主张（GCP 论文的范畴）

**目标 venue**（按 split-decision §7）：
- **CCF-B 稳底盘**：DASFAA 2027 / JCST 滚动 / APSEC
- **CCF-A 有戏**：ICDE 2027 Industry / FSE 2027 Industry
- 不再绑定 TOSEM / CCF-A 主刊

**关键路径依赖**：**finalize 必须等 GCP arXiv pin 住** —— 否则 reviewer #2 W7 self-citation 断链不解决。起草阶段（本 outline）不受此限制。

---

## §1 章节级 outline

| § | 章节 | 体量目标 | 主要素材源 | reviewer 根治 |
|---|------|---------|-----------|--------------|
| 1 | Introduction | ~1500 词 / ~2.5 页 | `legacy/01-intro.md` + `split-decision.md` §5 | W4 引用 GCP；W5 改标题 |
| 2 | Motivation: The Silent Plausibly-Wrong Number | ~1500 词 / ~2.5 页 | `legacy/02-motivation.md` + thesis chapter 5 应用一 | M3 标注 trace source；不重复 PL framing |
| 3 | Background: GCP Mechanisms & Outline | ~1000 词 / ~1.5 页 | GCP 论文 §1-§6 引用 + Outline tech report 引用 | W7 显式 cite GCP |
| 4 | VirtualSet Abstraction & Lazy Semantics (C1) | ~2500 词 / ~4 页 | `legacy/03-virtualset-design.md` §2-§3（去 P1/P2/P3 必要性论证） + thesis 5.2 | — |
| 5 | GCPToSQL Dual-Path Interpreter (C1) | ~3000 词 / ~5 页 | `legacy/05-implementation.md` GCPToSQL 节 + `appendix/A.13` semantic-equivalence proof + thesis 5.3 | W10 升格为主线（不再是 4 页副产品） |
| 6 | The Agent Loop: Six-Phase Protocol (C2) | ~2500 词 / ~4 页 | `legacy/04-agent-loop.md` 全部（六阶段 A.0/A/Reach/C/D/E） | W1 Invariant 4.0 降为 design statement；W2 全文统一 `O(L)` 工程上界，从 contribution 移除；W9 删 Lemma 4.1 |
| 7 | Deployment-Layer Accuracy Lifters: A.0 + E (C3) | ~1500 词 / ~2.5 页 | `legacy/04-agent-loop.md` Phase A.0 节 + Phase E 节 | W6 显式说明 A.0/E 在 substrate 之外 |
| 8 | Evaluation Design (no numbers yet) | ~2000 词 / ~3.5 页 | `legacy/06-evaluation.md` 实验设计部分（**只保留 design / RQ / dataset / baseline / protocol，剥离所有 Expected pattern 和 placeholder 数字**）+ `legacy/meta/experiment-plan.md` | W3 design only no numbers；W6 双列报告 substrate-only vs deployment-stack EX@1；W8 Spider/KQAPro headline，Entitir-Anon 辅证 |
| 9 | Related Work | ~1500 词 / ~2.5 页 | `legacy/07-related.md` 4 个 subdomain | W6 LMQL/Outlines 引用要给实测数据或明说 deferred；M9 ChatKBQA 措辞校准 |
| 10 | Discussion + Conclusion | ~700 词 / ~1.5 页 | `legacy/08-conclusion.md` 五大开放问题 | — |

**总计 ~17 700 词 / ~28-29 TOSEM 页 / ~20-22 双栏 industry track 页** —— 适配 ICDE Industry (12+ 页) / FSE Industry / DASFAA 全文。

---

## §2 章节级要点（待 expand）

### §1 Introduction

- **§1.0 hook**：业务问题 NL2SQL × 本体导航；silent plausibly-wrong number 故事；不需要 PL framing
- **§1.1 VirtualSet 方法**：引用 GCP 论文 §6 的 paradigm + GCP mechanisms；本论文是“在 NL2SQL × ontology 中实现 GCP-enabled substrate”
- **§1.2 Contributions C1-C3**：
  - C1 — VirtualSet 抽象 + GCPToSQL L1/L2/L3 双路径解释器架构
  - C2 — agent loop 在 NL2SQL × ontology 上的实证
  - C3 — 部署模式：contrastive exemplar (Phase A.0) + heterogeneous judge (Phase E)
- **§1.3 What we claim / do not claim**：
  - 不 claim 通用 paradigm（GCP 论文的范畴）
  - 不 claim GCP mechanisms 形式化（引用 GCP）
  - 不 claim "Hallucination-Free"（W5 改标题）
  - claim 在 NL2SQL × ontology 上的工程优势 + 部署模式
- **§1.4 paper organization**

**标题候选**（W5 删 "Hallucination-Free"）：
- "VirtualSet: A Type-Guarded NL2SQL System over Ontology-Grounded Schemas"
- "VirtualSet: Type-Substrate-Guarded LLM-to-SQL Generation over Ontologies"
- "Present-Before-Emit NL2SQL: A VirtualSet-Based System over Ontology-Grounded Schemas"

### §2 Motivation: The Silent Plausibly-Wrong Number

- **§2.1**：业务场景 —— 工业本体上的 NL 分析查询；分析师 → LLM → SQL → 报表的 throughput
- **§2.2 motivating example**：GPT-4o + bare Cypher 的三个错误（field hallucination / relation hallucination / off-by-one hint dependency）—— **trace 来自实测**（M3 要求）
- **§2.3 VirtualSet rescue trace**：同一个 query 在 present-before-emit 下的逐步执行
- **§2.4 Why member-access granularity, not token**：latency 论据 + 与 LMQL/Outlines token-level 对比

### §3 Background: GCP Mechanisms & Outline

- **§3.1 GCP mechanisms 简介**：OEM 结构 “is” 关系；GCP 四维约束与投影；future `this` 流式类型保持。**全部引用 GCP 论文 §3-§5**，不重证
- **§3.2 P1/P2/P3 paradigm 简介**：引用 GCP 论文 §6
- **§3.3 Outline carrier brief**：引用 Outline tech report
- **§3.4 边界声明**：本论文不 reformalise 任何 GCP mechanism 或 paradigm

### §4 VirtualSet Abstraction & Lazy Semantics (C1)

- **§4.1 VirtualSet base type definition**：`VirtualSet<a>` 作为本体集合的 base abstraction
- **§4.2 三类 operator 分类**：filter/map/group-by 等链路算子 vs count/sum/exists 等 terminal 算子 vs window/limit/order-by 等 ordering 算子
- **§4.3 Lazy semantics**：`LazySetValue` 与 `StreamSetValue` 的运行时模型
- **§4.4 与 future `this` 的协同**：base class 不需要 anticipate 任何 entity 扩展；entity collection 通过 record extension 继承 VirtualSet 算法；GCP can_chain 在每个 chain step projecting 合法 closure
- **§4.5 Schema-attached metadata**：`__synonyms__` / `__description__` / `__hint__` 三类元数据用于 LLM 引导
- **§4.6 完整例子**：`Employees.filter(...).map(...).group_by(...).count()` 全 trace

### §5 GCPToSQL Dual-Path Interpreter (C1)

- **§5.1 设计目标**：每个 type-clean chain 都能执行；不只 SQL 路径
- **§5.2 L1 single-operator rewrites**：filter → WHERE / map → SELECT 投影 / count → COUNT(*) 等
- **§5.3 L2 predicate fusion + pushdown**：连续 filter 合并；filter pushdown 越过 map / join
- **§5.4 L3 N-hop joins + edge expansion**：本体边 `e.assignedLaptop` 编译为隐式 JOIN
- **§5.5 Streaming fallback**：当 lambda 体含 SQL 不可表达的逻辑时，进入 streaming 路径
- **§5.6 Pre-flight cardinality check + STREAMING_OVERFLOW**：避免大查询的 streaming 路径无限拉取
- **§5.7 Semantic preservation claims**：
  - Claim 5.1 (L1 + L2 SQL 路径与 streaming 路径在 type-clean chain 上多重集等价)
  - Claim 5.2 (pre-flight + STREAMING_OVERFLOW 保证 truncation 显式信号化)
  - Claim 5.3 (两条路径对 user 透明)
- **§5.7b Dialect-pluggable lowering（architectural consequence）**：VirtualSet = LLM-facing IR；GCP2SQL = pluggable engine lowering；exemplars stay dialect-agnostic；**不** claim multi-dialect accuracy（eval 仍单引擎）；与 few-shot-across-worlds ablation 正交
- **§5.8 实测：编译开销 + 路径选择策略**（如有数据）

### §6 The Agent Loop: Six-Phase Protocol (C2)

- **§6.0 六阶段总览**：A.0 → A → Reach → C → D → E（含 W6 注明 A.0/E 是 deployment layer）
- **§6.1 Phase A — Intent + Starting Collection**：从 NL 问题映射到本体起点（`Employees` / `Departments` 等）
- **§6.2 Phase Reach — Reachability Check**：起点是否可达；schema graph 上的连通性检查
- **§6.3 Phase C — Member-Access Closure Loop**：present-before-emit 在每个 `.operator` step 上的实施
- **§6.4 Phase D — Execution**：调用 §5 dual-path interpreter 执行 type-clean chain
- **§6.5 GCPErrCode taxonomy**：FIELD_NOT_FOUND / EDGE_NOT_FOUND / TYPE_MISMATCH / 等 ~12 个错误码
- **§6.6 Convergence behaviour (engineering bound)**：
  - 不 claim Invariant 4.0 as theorem（W1 降级为 design statement）
  - **不**列入 contribution（W1 + W2）
  - 工程实现：内部重试 ≤ k = 3 次后 abort；engineering observation 是 `O(L)` 工程上界（W2 全文统一 `O(L)`）
- **§6.7 Why six phases, not three / not twelve**：设计权衡讨论

### §7 Deployment-Layer Accuracy Lifters: A.0 + E (C3)

- **§7.0 Why a separate chapter** —— W6 显式说明：A.0 / E 不属于 substrate guarantee，是部署层加固
- **§7.1 Phase A.0 — Contrastive Exemplar Library**：
  - 错误驱动收集 quadruple `(question, wrong_chain, why_wrong, correct_chain)`
  - 200-entry LRU cap（M14 加 sensitivity analysis 提示）
  - LLM 检索匹配做 few-shot 指导
- **§7.2 Phase E — Heterogeneous-Model Judge**：
  - 不同 vendor LLM 做 verdict ∈ {PASS, REVIEW, RETRY}
  - RETRY → outer retry
  - 显式说明 Phase E 改变 chain 选择（不掩盖 W6 attack）
- **§7.3 Where this fits in the substrate hierarchy**：明确分层
- **§7.4 Longitudinal considerations**：exemplar library 增长 / 老化 / 维护策略（§8.5 第 5 open question 的 motivation）

### §8 Evaluation Design (No Numbers Yet)

> **Critical**: **本章只写 design，不列任何 Expected pattern 或 placeholder 数字**（W3 + reviewer #2 confirmation-bias 警告根治）。
> 等真实数据跑完后另写 results 章节追加。

- **§8.1 Research Questions**：RQ1-RQ5（accuracy / hallucination / latency / cost / ablation）
- **§8.2 Datasets**：
  - Spider 1.0 [@yu-spider-2018]
  - KQA Pro [@cao-kqapro-2022]
  - Entitir-Anon (controlled industrial-style, **辅证 only**, W8)
  - 3 200 questions 总规模
- **§8.3 Baselines**:
  - B1 Cypher / B2 SQL bare / B3 GraphQL FC / B4 RAG-template / B5 self-debug
  - B6 DIN-SQL [@pourreza-2023-dinsql]
  - B7 ChatKBQA [@luo-chatkbqa] (M9 措辞校准：retrieval is entity binding, not exemplar retrieval)
  - **B8 TypeChat**（之前 missing；reviewer #2 W3 已指认）
- **§8.4 Models**：GPT-4o / Claude 3.5 Sonnet / DeepSeek-V3
- **§8.5 Metrics**：EX@1 / EX@5 / HALL / latency p50/p95 / cost per query
- **§8.6 Pre-registered protocol**：seed / temperature / call-context selection / κ inter-annotator agreement plan
- **§8.7 Reporting plan**：双列报告 substrate-only EX@1 vs deployment-stack EX@1（W6）；Spider/KQAPro headline，Entitir-Anon 辅证（W8）
- **§8.8 Threats to Validity**：
  - 构造效度（construct validity）
  - 内部效度（internal validity，含 N=12 developer study 提示）
  - 外部效度（external validity，含 Entitir-Anon 自产自销诚实声明 - W8）

### §9 Related Work

- **§9.1 LLM-driven structured query generation**：DIN-SQL / MAC-SQL / ChatKBQA / SQL-PaLM / 等
- **§9.2 Type-guarded code generation**：TypeChat / LMQL / Outlines / PICARD / Synchromesh
- **§9.3 Fluent / streaming APIs with self-type retention**：与 future `this` 机制的对比（引用 GCP 论文 §8.5）
- **§9.4 Ontology platforms with authority layers**：Palantir / Entitir / 其他工业平台
- **§9.5 Boundary: what we do NOT compare against**：诚实声明（reviewer #2 W6 / W8 应对）

### §10 Discussion + Conclusion

- **§10.1 Limitations**（5 条诚实声明，避免 reviewer overreach）
- **§10.2 What the result means**：含 **Authorization as receiver-scoped closure**（`can_chain` ∩ principal capabilities；NL2SQL 比 SQL GRANT 更易精确拒绝；**不** claim measured security eval；ACCESS_DENIED ≠ FIELD_NOT_FOUND；RLS 仍 defense in depth）
- **§10.3 Future Work**：含 capability-aware `can_chain` 评估；另参考 legacy open questions
- **§10.4 Conclusion**

---

## §3 Material Source Map (Brief)

详见 [`SOURCES.md`](SOURCES.md) 章节级映射表。Key sources:

- `../legacy/` 全部 9 章原稿 + 4 份决策文档
- `../dli/` 已起草版本（引用 §3-§6 GCP mechanisms + paradigm）
- `thesis/chapters/05-virtualset-ontology.md`（博论第 5 章应用一二）
- Outline tech report（待 arXiv）

---

## §4 Open Questions (待 review)

1. **§8 仅写 design 是否 acceptable for venue**？ICDE Industry 是否接受 "experiment plan only, results in follow-up" 的提交？需 venue 调研。如果不接受，要么等实测数据再 finalize（推迟投稿），要么把 §8 拆为 design + partial results。
2. **是否在 §6 保留 GCPErrCode taxonomy 完整表**？legacy 列了 12+ 错误码；本论文是否需要 8-10 个核心 + appendix 完整列表的形式？
3. **N=12 developer study 是否仍在 plan 内**？计划中（split-decision.md §9 第 2 个 open question）。如保留，§8 design 要包含其方法学。
4. **GCPToSQL claim 5.1 完整证明放在哪**？OPTION A：本论文 appendix。OPTION B：引用 GCP 论文 Appendix A.13 GCPToSQL semantic equivalence。倾向 B（让 GCP 论文承担形式化）。

---

## §5 Reviewer #2 W1-W10 + M1-M14 根治 Checklist

### 主要 W 项（致命级）

- [x] **W1**：Invariant 4.0 降级为 design statement（§6.6 处理）；contribution 列表不含
- [x] **W2**：`O(L · log M)` 全文统一为 `O(L)` 工程上界；从 contribution 移除（§6.6 处理）
- [x] **W3**：§8 only design，no Expected pattern，no placeholder numbers
- [x] **W4**：P1/P2/P3 必要性论证已让渡给 GCP 论文 §6；本论文仅复述
- [x] **W5**：标题删 "Hallucination-Free"（§1.0）
- [x] **W6**：A.0 / E 显式说明为部署层；§8 双列报告 substrate-only vs deployment-stack EX@1
- [x] **W7**：finalize 等 GCP arXiv（与本起草无关）
- [x] **W8**：Spider/KQAPro headline，Entitir-Anon 辅证（§8.7）；§8.8 外部效度诚实声明
- [x] **W9**：Lemma 4.1 不入本论文（agent loop 内部 lemma 移除）
- [x] **W10**：§5 GCPToSQL 升格为主线（~5 页）

### 次要 M 项（M1-M14）

- [ ] M1 latency 论据要测量
- [ ] M2 cross-reference audit 重做
- [x] M3 §2 motivating example trace 标注实测 source
- [ ] M4 §4.7 self-confirmation citation 修复
- [x] M5 CCS concepts ≤ 3
- [ ] M6 §8 pre-register temperature / model defaults
- [x] M7 §8 删除"expected elbow at k=3"
- [x] M8 §7.6 substrate matrix（已在 GCP §6.4，不在本论文）
- [x] M9 ChatKBQA 措辞校准
- [x] M10 风险评估写入 venue-decision.md
- [ ] M11 复数主语单数动词修复
- [x] M12 P3 100ms 阈值（已在 GCP §6.4 删除，不在本论文）
- [ ] M13 frozen log hash + 发布方式
- [ ] M14 Phase A.0 200-entry sensitivity analysis 加入 §7.1

---

## §6 起草顺序建议

1. **Abstract + §1 Introduction** —— framing 先 commit
2. **§2 Motivation** —— hook + example trace
3. **§3 Background** —— 引用 GCP 论文，建立依赖
4. **§4-§5 C1 系统贡献** —— VirtualSet 抽象 + GCPToSQL 双路径
5. **§6-§7 C2-C3 应用 + 部署** —— agent loop + 部署层
6. **§8 Evaluation Design** —— design only, no numbers
7. **§9 Related** + **§10 Conclusion** —— 收尾
8. **QUALITY-ASSESSMENT.md** —— 与 GCP 论文同套路：venue / formalization / known gaps
