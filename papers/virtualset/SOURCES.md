# VirtualSet 论文素材源映射

> **目的**：列出 VirtualSet 论文每一节将从哪些既有材料抽取/改写/迁移。
> **状态**：DRAFT — 2026-05-29
> **配套**：[`OUTLINE.md`](OUTLINE.md), [`../legacy/meta/review-reviewer2.md`](../legacy/meta/review-reviewer2.md)（W1-W10 + M1-M14 checklist）

---

## ⚠️ Application-Content Boundary（关键）

**VirtualSet 论文持有 C1/C2/C3 系统 + 应用 contribution，不持有 GCP 理论 contribution**。以下三类内容**绝对不能**出现在本论文里：

### 1. GCP 机制形式化（属于 GCP 论文）

`papers/dli/` 是兄弟主力 PL 论文，持有：

- OEM 8 条规则 + Theorem 3.1（preorder）+ Proposition 3.2（open extensibility）
- GCP 四维约束模型 + 7 大定理（monotonicity / 局部 + 全局收敛 / soundness / projection termination / 多模块 / order independence）
- future `this` T-ThisExtend rule + Theorem 5.1 + Corollary 5.2
- P1/P2/P3 substrate-requirements paradigm 首发与论证
- substrate comparison matrix（与 TypeScript / Kotlin / Scala / Haskell 对比）

**❌ 这些内容一律不进 VirtualSet 论文**。VirtualSet §3 Background 只 cite GCP 论文，不重证。

### 2. Python AOT 应用细节（属于软件学报投稿稿件）

`legacy/GCP-软件学报.docx` 是已经投往《软件学报》的稿件。它的 contribution 与 VirtualSet 完全不重叠（不同 carrier / 不同应用），但**也不能在 VirtualSet 论文里讨论**——避免读者混淆 venue boundary。

### 3. 引用约束

- VirtualSet 论文 §3 Background **只 cite GCP / Outline tech report**，不 inline 引述 GCP 的定理 statement 之外的内容
- VirtualSet 论文 §1 Introduction 提到 P1/P2/P3 时**必须 cite GCP 论文 §6**，不重述必要性论证
- VirtualSet 论文 §6 提到 substrate guarantees 时**必须明确**只是 design-level reference，不是 theorem proved here

### 4. 反向边界（VirtualSet 论文持有的内容）

VirtualSet 论文 self-contained 持有 C1/C2/C3：

- VirtualSet abstraction + lazy semantics + 三类 operator 分类（C1，§4）
- GCPToSQL L1/L2/L3 双路径解释器架构 + semantic preservation claims 5.1-5.3（C1，§5）
- 六阶段 agent loop A.0/A/Reach/C/D/E（C2，§6）
- Deployment-layer accuracy lifters Phase A.0 + Phase E（C3，§7）
- NL2SQL × ontology evaluation design（§8）

GCP 论文引用 VirtualSet 论文时**仅引用应用结果**（在 GCP §7.1 sketch），不重复任何 C1-C3 细节。

---

## 1. 素材源全景

| 文件 | 位置 | 体量 | 角色 |
|---|---|---|---|
| **`legacy/00-abstract.md`** | `../legacy/` | ~310 词 | 旧 TOSEM abstract；重写时**完全弃用** framing（PL 理论 framing），保留 abstract 结构 |
| **`legacy/01-intro.md`** | `../legacy/` | ~1500 词 | 旧 §1 Introduction；可保留 hook 故事；删除 P1/P2/P3 必要性论证；C1-C4 改为 C1-C3 |
| **`legacy/02-motivation.md`** | `../legacy/` | ~3 页 | 旧 §2 Motivation；motivating example 主体保留；M3 trace source 注明 |
| **`legacy/03-virtualset-design.md`** | `../legacy/` | ~5 页 | 旧 §3 VirtualSet Design；**大改**：删 §3 substrate-requirements 论证；保留 §3.2-§3.4 抽象设计 + 三类 operator 分类 |
| **`legacy/04-agent-loop.md`** | `../legacy/` | ~5 页 | 旧 §4 Agent Loop；**大改**：保留六阶段协议；删 Invariant 4.0 强表述 / Corollary 4.2 bound / Lemma 4.1；A.0 + E 拆出到新 §7 |
| **`legacy/05-implementation.md`** | `../legacy/` | ~5 页 | 旧 §5 Implementation；**升格**为本论文 §5 GCPToSQL 主线 |
| **`legacy/06-evaluation.md`** | `../legacy/` | ~3 页 | 旧 §6 Evaluation；**全删 Expected pattern / placeholder 数字**；只保留 design / RQ / dataset / baseline / metric / protocol |
| **`legacy/07-related.md`** | `../legacy/` | ~3 页 | 旧 §7 Related Work；保留 4 个 subdomain；substrate comparison matrix 移除（已在 GCP §6.4） |
| **`legacy/08-conclusion.md`** | `../legacy/` | ~0.5 页 | 旧 §8 Conclusion；五大 open questions 保留作为 §10 future work |
| **`legacy/refs.bib`** | `../legacy/` | — | 旧 references；可直接复用 |
| **`legacy/meta/review-reviewer2.md`** | `../legacy/meta/` | — | reviewer #2 simulated review；W1-W10 + M1-M14 是本论文的 acceptance checklist |
| **`legacy/meta/experiment-plan.md`** | `../legacy/meta/` | — | 实验计划；§8 design 参考 |
| **`papers/dli/`** | `../dli/` | ~17 000 词 | 兄弟 GCP 论文已起草；本论文 §3 Background 引用其 §3-§6 |
| **`thesis/chapters/05-virtualset-ontology.md`** | `../../thesis/chapters/` | ~5 页 | 博论第 5 章 — VirtualSet 应用一/二（NL2SQL + 决策）；本论文 §2-§4 可参考最新 framing |
| **`thesis/appendix/C-virtualset-cases.md`** | `../../thesis/appendix/` | ~5 页 | 博论附录 — VirtualSet 案例代码 + Agent 协议 + GCPToSQL + Entitir 平台细节；§4-§5 重要参考 |
| **`thesis/appendix/A-proofs.md`** §A.8 | `../../thesis/appendix/` | ~1 页 | 博论附录 — GCPToSQL 等价性 (定理 A.13)；§5.7 Claim 5.1 可引用 |

---

## 2. 章节级映射（VirtualSet 论文每章 → 素材源）

### §1 Introduction

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §1.0 hook (business problem) | `legacy/01-intro.md` 开篇 | — | 整合 |
| §1.1 VirtualSet approach | `legacy/01-intro.md` §1.1 + `OUTLINE.md` §2 §1 | `dli/01-intro.md` §1.1 引用 | **新写**（去 PL framing） |
| §1.2 Contributions C1-C3 | `legacy/01-intro.md` C1-C4 → 合并改为 C1-C3 | `split-decision.md` §5 | **改造** |
| §1.3 What we claim / do not claim | `legacy/01-intro.md` §1.3 | reviewer #2 W4/W5/W7 | **改造** |
| §1.4 paper organization | — | — | 新写 |

**新标题候选**（W5）：参见 OUTLINE.md §2 §1。

### §2 Motivation: The Silent Plausibly-Wrong Number

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §2.1 业务场景 | `legacy/02-motivation.md` §1 | — | 抽取 |
| §2.2 motivating example | `legacy/02-motivation.md` §2 | — | 抽取 + **标注实测 trace source**（M3） |
| §2.3 VirtualSet rescue | `legacy/02-motivation.md` §3 | `thesis/05-virtualset-ontology.md` 应用一 | 抽取 |
| §2.4 member-access granularity | `legacy/01-intro.md` §1.5 | — | 抽取（注意 M1 latency 论据需要测量） |

### §3 Background: GCP Mechanisms & Outline

| 目标内容 | 主源 | 工作量 |
|---|---|---|
| §3.1 GCP 三机制简介（OEM / GCP core / future `this`） | `dli/03-oem.md` / `dli/04-gcp.md` / `dli/05-future-this.md` 各章开篇段落 | **新写**（仅引用 + 简要描述；勿与 P1/P2/P3 substrate properties 混称） |
| §3.2 P1/P2/P3 paradigm 简介 | `dli/06-paradigm.md` §6.2 | 新写（仅引用） |
| §3.3 Outline carrier brief | Outline tech report（待 arXiv） | 新写（仅引用） |
| §3.4 边界声明 | — | 新写 |

**关键**：§3 总长 ~1000 词 / ~1.5 页。所有理论 detail 都 cite，不重述。

### §4 VirtualSet Abstraction & Lazy Semantics (C1)

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §4.1 VirtualSet base type | `legacy/03-virtualset-design.md` §3.2 + `thesis/05-virtualset-ontology.md` §5.2 | `thesis/appendix/C-virtualset-cases.md` | 整合 |
| §4.2 三类 operator | `legacy/03-virtualset-design.md` operator classification | — | 抽取 |
| §4.3 Lazy semantics | `legacy/03-virtualset-design.md` §3.3 + `legacy/05-implementation.md` LazySetValue 节 | — | 整合 |
| §4.4 与 future `this` 协同 | `legacy/03-virtualset-design.md` §3.4 P2 段（**去循环化版本**） | `dli/05-future-this.md` §5.6 引用 | 改造 |
| §4.5 Schema-attached metadata | `legacy/03-virtualset-design.md` §3.5 | — | 抽取 |
| §4.6 完整例子 | `legacy/03-virtualset-design.md` §3.7 worked example | `thesis/appendix/C-virtualset-cases.md` | 整合 |

### §5 GCPToSQL Dual-Path Interpreter (C1) — 升格为主线 (W10)

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §5.1 设计目标 | `legacy/05-implementation.md` §5.1 | — | 抽取 |
| §5.2 L1 single-operator rewrites | `legacy/05-implementation.md` GCPToSQL L1 节 | `thesis/appendix/C-virtualset-cases.md` §C.9 | 整合 |
| §5.3 L2 predicate fusion + pushdown | `legacy/05-implementation.md` L2 节 | — | 抽取 |
| §5.4 L3 N-hop joins + edge expansion | `legacy/05-implementation.md` L3 节 | — | 抽取 |
| §5.5 Streaming fallback | `legacy/05-implementation.md` `StreamSetValue` 节 | — | 抽取 |
| §5.6 Pre-flight cardinality + STREAMING_OVERFLOW | `legacy/05-implementation.md` §5.2.3 | — | 抽取 |
| §5.7 Semantic preservation claims 5.1-5.3 | `legacy/05-implementation.md` Claims | `thesis/appendix/A-proofs.md` A.13 | 整合 + 引用 GCP Appendix A |
| §5.8 实测开销 | — | （如有数据） | 新写（如有数据） |
| §5.2 expression rewrites + computed projections（v0.1.1 addendum） | entitir/ontology 2026-06 projection work：`GCPToSQL.java`（算术/ORDER BY 表达式）、`ProjectedSetValue.java`、`ProjectionSQL.java` | 回归测试：`StructMapSQLTest`、`VirtualSetSQLTest`、`OntologyWorldTest.test_mode_arithmetic_order_by_pushes_to_sql` | 已写入（2026-06-11） |
| §5.8 streaming cost profile + N+1 披露（v0.1.1 addendum） | gcp 解释器调优（Environment 内联槽位 / enum dispatch / stream-free builtins，实测 26–34%）；harness `outline/outline/src/test/java/InterpreterPerfBenchmark.java` | N+1 模式：`LazySetValue` reverse-edge 逐行 COUNT，batching 为 future work | 已写入（2026-06-11） |

### §6 The Agent Loop: Six-Phase Protocol (C2)

| 目标内容 | 主源 | 工作量 / reviewer 根治 |
|---|---|---|
| §6.0 六阶段总览 | `legacy/04-agent-loop.md` 开篇 | 整合；标注 A.0/E 是 deployment layer (W6) |
| §6.1 Phase A | `legacy/04-agent-loop.md` Phase A 节 | 抽取 |
| §6.2 Phase Reach | `legacy/04-agent-loop.md` Phase Reach 节 | 抽取 |
| §6.3 Phase C | `legacy/04-agent-loop.md` Phase C 节 | **改造**：删 Invariant 4.0 强表述（W1） |
| §6.4 Phase D | `legacy/04-agent-loop.md` Phase D 节 | 抽取（cite §5 dual-path） |
| §6.5 GCPErrCode taxonomy | `legacy/04-agent-loop.md` 错误码表 | 整合 |
| §6.6 Convergence (engineering) | `legacy/04-agent-loop.md` §4.4 §4.5 | **大改**：删 Corollary 4.2 bound (W2)；删 Lemma 4.1 (W9)；统一 `O(L)` 工程上界；不入 contribution 列表 |
| §6.7 设计权衡 | `legacy/04-agent-loop.md` §4.6 | 抽取 |

### §7 Deployment-Layer Accuracy Lifters (C3)

| 目标内容 | 主源 | 工作量 |
|---|---|---|
| §7.0 Why a separate chapter | — | 新写 (W6 explicit) |
| §7.1 Phase A.0 contrastive exemplar | `legacy/04-agent-loop.md` Phase A.0 节 | 抽取（M14 加 sensitivity analysis） |
| §7.2 Phase E heterogeneous judge | `legacy/04-agent-loop.md` Phase E 节 | 抽取（不掩盖 W6 attack） |
| §7.3 Layer hierarchy | — | 新写 |
| §7.4 Longitudinal considerations | `legacy/08-conclusion.md` 第 5 open question | 抽取 |

### §8 Evaluation Design (No Numbers Yet)

| 目标内容 | 主源 | 工作量 / reviewer 根治 |
|---|---|---|
| §8.1 RQs | `legacy/06-evaluation.md` RQs | 抽取 |
| §8.2 Datasets | `legacy/06-evaluation.md` §6.2 + `legacy/meta/experiment-plan.md` | 整合（Spider/KQAPro headline, Entitir-Anon 辅证 - W8） |
| §8.3 Baselines | `legacy/06-evaluation.md` §6.4 B1-B7 + **加 B8 TypeChat** (W3) | 改造 |
| §8.4 Models | `legacy/06-evaluation.md` §6.3 | 抽取 |
| §8.5 Metrics | `legacy/06-evaluation.md` §6.5 | 抽取 |
| §8.6 Pre-registered protocol | `legacy/06-evaluation.md` 各处零散 | 整合 (M6 default temperature) |
| §8.7 Reporting plan | — | **新写**：双列 substrate-only vs deployment-stack (W6) |
| §8.8 Threats to validity | `legacy/06-evaluation.md` §6.9 | 整合（含 Entitir-Anon 自产自销诚实声明 - W8） |

**关键**：删除所有 `legacy/06-evaluation.md` 里的 "Expected pattern" / "expected elbow at k=3" / `TODO§6-FIGURE-N` placeholder（W3 + M7）。

### §9 Related Work

| 目标内容 | 主源 | 工作量 |
|---|---|---|
| §9.1 LLM-driven structured query gen | `legacy/07-related.md` §7.1 | 抽取（M9 ChatKBQA 措辞校准） |
| §9.2 Type-guarded code gen | `legacy/07-related.md` §7.2 + LMQL / Outlines 实测数据补 (M1) | 改造 |
| §9.3 Fluent / streaming APIs | `legacy/07-related.md` §7.3 | 抽取 + cite GCP §8.5 |
| §9.4 Ontology platforms | `legacy/07-related.md` §7.4 | 抽取 |
| §9.5 What we do NOT compare | — | **新写**（reviewer #2 应对） |

**移除**：legacy §7.6 substrate comparison matrix（已在 GCP §6.4）。

### §10 Discussion + Conclusion

| 目标内容 | 主源 | 工作量 |
|---|---|---|
| §10.1 Limitations | `legacy/08-conclusion.md` | 整合 + 加 reviewer #2 应对各条 |
| §10.2 Future Work | `legacy/08-conclusion.md` 五大 open questions | 抽取 |
| §10.3 Conclusion | `legacy/08-conclusion.md` 末段 | 改造 |

---

## 3. 直接可复用 vs 需要改造

| 状态 | 内容 |
|------|------|
| ✅ **直接迁移** | §2 motivating example + trace（M3 注源）；§5 GCPToSQL L1/L2/L3 描述；§6 六阶段协议骨架；§7 A.0 + E 机制描述；§8 dataset / baseline / metric 设计；§9 related work 4 个 subdomain |
| 🔄 **重新组织** | §1 framing 从 PL 理论改为系统+应用；§3 从 substrate-requirements 重写为 background brief；§5 从副产品升格为主线（W10）；§7 从 §4 内子节抽出为独立章节 |
| ✏️ **去循环化 / 去强声明改造** | §1 contribution C4 删（移到 GCP 论文 C4）；§3 删 P1/P2/P3 必要性论证；§6 删 Invariant 4.0 强表述、Corollary 4.2 bound、Lemma 4.1；§7.6 substrate matrix 删；§8 删 Expected pattern；§9 删 self-serving 100ms 阈值 |
| 🆕 **新写** | §1.2 C3 部署模式贡献；§7 整章（之前在 §4 内）；§8.7 双列报告 plan；§9.5 what we do not compare；标题 |

**总工作量评估**：~60% 整合迁移 + ~25% 重新组织 + ~10% 去循环化改造 + ~5% 全新写作。比 GCP 论文（70% 整合 + 20% 改造 + 10% 新写）多一些 reorganisation 工作，因为 legacy 是 PL framing 现在要彻底切到系统+应用 framing。

---

## 4. 已不在本论文范围内（避免混入）

- ❌ OEM / GCP / future `this` 形式化（在 GCP 论文 §3-§5）
- ❌ P1/P2/P3 paradigm 必要性论证（在 GCP 论文 §6）
- ❌ substrate comparison matrix（在 GCP 论文 §6.4）
- ❌ Python AOT 内容（在软件学报投稿）
- ❌ Outline 完整语法 / 操作语义（在 Outline tech report）
- ❌ GCP mechanisms 的任何 theorem statement 之外的 detail
