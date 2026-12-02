# GCP 论文素材源映射

> **目的**：列出 GCP 论文每一节将从哪些既有材料抽取/改写/迁移。
> **状态**：DRAFT — 2026-05-29 (r2: docx 权威源警告)
> **配套**：[`OUTLINE.md`](OUTLINE.md)

---

## ⚠️ Application-Content Boundary（2026-05-29 r3 校准）

**The GCP paper's contribution is the GCP framework**: its four-dimensional inference core, OEM structural-compatibility mechanism, and receiver-preserving `this` projection extension. P1/P2/P3 is an analysis of the Outline instantiation, not a second framework. No application-specific contribution belongs in this paper; the following material must remain in companion papers:

### 1. Python AOT 应用细节（属于软件学报投稿稿件）

`legacy/GCP-软件学报.docx` 是已经投往《软件学报》的稿件（标题"面向 Python 零手工标注 AOT 编译的泛化约束投影类型推导方法"）。它的 contribution 包括：

- Python 四维约束推导算法细节
- `py2asf` 转换器流水线（20 种 Python 语法模式的处理边界）
- `FunctionSpecializer` 单态化机制
- 实测数据（13.17× / 101.8% / 99.7% / 66ms / 15.95× geomean / 120× peak / 16.56× TheAlgorithms/Python）
- 表 3 / 表 4 等 benchmark 表
- mypyc bare / Numba JIT 对比
- 跨平台（ARM64 / x86-64）验证
- 22 个程序类别 + 53 个 benchmark 函数评估

**❌ 这些内容一律不进 GCP 论文。** §7.2 identifies Python annotation recovery as a realization and cites its companion paper.

### 2. VirtualSet x NL2SQL 应用细节（属于 VirtualSet 兄弟论文）

`papers/virtualset/` is the GCP paper's companion systems paper (CCF-B target; see `legacy/meta/split-decision.md` §1). Its contributions include:

- VirtualSet 抽象 + 惰性语义
- GCPToSQL L1/L2/L3 双路径解释器
- 六阶段 agent loop（A.0 / A / Reach / C / D / E）
- Phase A.0 contrastive exemplar library
- Phase E heterogeneous-model judge
- NL2SQL 主矩阵实验（3200 题 × 6 baselines × 3 models）
- N=12 developer study
- Entitir-Anon ontology corpus

**❌ 这些内容一律不进 GCP 论文。** §7.1 identifies the GCP-enabled Outline/VirtualSet realization and cites its companion paper.

### 3. 引用约束

- GCP 论文 §7 提到两个 realizations 时**只能 cite companion paper，不能列具体技术或实测数字**
- GCP 论文 abstract / §1 / §9 conclusion 提到应用时**同样只能 cite，不能给具体内容**
- 这一原则在 §1.3 "What we do not claim" 第二条已显式声明，并在 §7 的 scope contract 中重申

### 4. 反向边界（GCP 论文里**应该**有但兄弟论文不该重复的内容）

GCP 论文 self-contained 持有的 contribution：

- §1-§6 GCP framework theory + P1/P2/P3 Outline-instantiation analysis
- §3 OEM 8 条规则 + Theorem 3.1 + Proposition 3.2
- §4 GCP 四维约束模型 + Theorems 4.1-4.7（含证明梗概）
- §5 receiver-preserving `this` T-ThisExtend + Theorem 5.1 + Corollary 5.2
- §6 substrate-requirements paradigm + substrate comparison matrix
- §8 related work 6 节
- Appendix A 完整证明

兄弟论文（VirtualSet / GCP-Python）引用 GCP 论文时**仅引用上述理论结果**，不重复证明。

---

## ⚠️ 理论源协调记录（2026-07-15 更新）

`legacy/GCP-软件学报.docx` remains authoritative for the declaration domain, ERROR treatment, and several implementation details. However, the author has superseded its join-based `hasToBe` interpretation for this manuscript. The GCP paper formalizes stable definition-time Genericable templates and fresh call-time projection sessions:

| 语义点 | 本文采用的 author-defined semantics | docx / 旧材料 |
|---|---|---|
| **hasToBe 的更新算子** | `τ_h := τ_h ⊓ τ`（meet，从 `ANY` 向下；上下文需求） | docx 将其作为 join-based call-site lower bound |
| **hasToBe / definedToBe 关系** | `requiredShape(x) = τ_h ⊓ τ_f`；两者保留来源以支持诊断 | docx 将 `τ_h` 与 `τ_e` 合并为 `lower(x)` |
| **调用语义** | ordinary call copies a stable definition template into a fresh projection session; currying returns a residual projected function | docx interval projection does not make this phase separation central |
| **工程 write-back** | **忽略**。`FunctionCallInference` 在部分路径上会把投影副本写回源 Genericable；本文形式对象是稳定模板 + 可丢弃投影会话，不把该写回纳入演算 | gcp 实现细节，非本文语义 |
| **declaredToBe 槽位域** | `τ_d ∈ D = {ε} ∪ L ∪ {DECL_CONFLICT}`；ε 是"无声明"哨兵 | 保留 docx 设计 |
| **ERROR 吸收状态** | 显式 ERROR / projection failure | 保留 docx 设计 |
| **新增引理** | 结构 meet 的字段解释适用于 `requiredShape` | 扩展 docx 引理的使用范围 |

**对 GCP 论文章节的影响**：

- **§2 Background**：影响小（§2 只讲类型语法 + lattice，不涉及四维约束语义）—— §2 已用 docx §3.4 写完
- **§3 OEM**：docx §3.5 与博论 chapter 03 §3.3 大致一致，但 docx 可能含 width subtyping 的最新陈述——**写 §3 前需要对照 docx §3.5**
- **§4 GCP**：definition-time template / call-time projection semantics supersede both prior formulations; docx remains a source for declaration and ERROR mechanics
- **§5 receiver-preserving `this`**：docx 是 GCP + Python AOT 整合，**没有 receiver-preserving this 章节**（because Python 载体不激活）。§5 的源是博论 chapter 04 §4.7 + appendix A.11 + chapter 03 §3.4
- **Appendix A 证明**：prior proofs use incompatible `hasToBe` directions. The mixed-direction product order and fresh-session projection proof must be re-derived.

**做法**：
1. 写 §4 时以 author-defined template/projection semantics 为主；docx supplies declaration and ERROR details
2. 迁移 appendix A 时逐定理重证 mixed-direction monotonicity and session-local projection soundness

---

## 1. 素材源全景

| 文件 | 位置 | 体量 | 角色 |
|------|------|------|------|
| **`gcp-paper.md`** | `github/gcp/docs/paper/` | 845 行英文 | **GCP 论文骨架的主要英文源** — 12 章已写完整论文，framing 为 GCP-centric |
| **`gcp-软件学报.md`** | `github/gcp/docs/paper/` | 1903 行中文 | 中文整合版（理论 + Python AOT），含双语 abstract；可参考其论证组织 |
| **`gcp-python-cgo.md`** | `github/gcp/docs/paper/` | 557 行英文 | Python AOT 应用专文 — 留作未来独立论文；本论文 §7.2 realization pointer 引用此源 |
| **`thesis/chapters/03-outline-oem.md`** | `thesis/chapters/` | 641 行中文 | 博论第 3 章 — Outline carrier + OEM；最新 framing 版本 |
| **`thesis/chapters/04-gcp.md`** | `thesis/chapters/` | 802 行中文 | 博论第 4 章 — GCP core + receiver-preserving `this`；最新 framing 版本 |
| **`thesis/appendix/A-proofs.md`** | `thesis/appendix/` | 448 行中文 | 7 大定理 + 2 命题 + 1 推论的完整证明；**直接迁移到本论文 Appendix A** |
| **`thesis/01-introduction.md`** | `thesis/chapters/` | 201 行中文 | 博论第 1 章绪论 — historical three-principle framing; reuse only after GCP-centric reframing |
| **`thesis/02-related-work.md`** | `thesis/chapters/` | 187 行中文 | 博论第 2 章相关工作 — 6 节相关工作 |
| **`legacy/03-virtualset-design.md`** | `papers/legacy/` | ~5 页 | 原 VirtualSet 论文 §3 — **P1/P2/P3 substrate-requirements 论证（reviewer #2 W4 指认循环，本论文重写为去循环化版本）** |
| **`thesis/abstract-en.md`** | `thesis/` | 6.5 KB | 博论英文摘要 |
| **`github/gcp/spec/`** | `github/gcp/` | 8 文件 | GCP 规约（type-system, parallel-constraints, error, etc.） |

---

## 2. 章节级映射（GCP 论文每章 → 素材源）

### §1 Introduction

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §1.1 四源困境 motivation | `gcp-paper.md` §1 | `thesis/01-introduction.md` | 整合 + LLM hook |
| §1.2 GCP framework | `gcp-paper.md` §1 | `thesis/01-introduction.md` | 新写 / reframing |
| §1.3 Contributions C1-C4 | `thesis/01-introduction.md` 创新 1-4 + `gcp-paper.md` §1 contributions | `OUTLINE.md` §2.§1 | 整合 |
| §1.4 paper organization | — | — | 新写 |

### §2 Background: Outline Language

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §2.1 Outline 设计目标 | `thesis/03-outline-oem.md` §3.1 | `gcp-paper.md` §2.1 | 抽取 + 英文化 |
| §2.2 类型语法 | `gcp-paper.md` §2.2 | `appendix/A.1.1` | 直接迁移 |
| §2.3 Type lattice | `gcp-paper.md` §2.3 | `appendix/A.1.3` | 直接迁移 |

### §3 OEM: GCP's Structural Compatibility Mechanism

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §3.1 Motivation | `thesis/03-outline-oem.md` §3.3 开头 | `gcp-paper.md` §4 motivation | 整合 |
| §3.2 Subtype rules R1-R8 | `appendix/A.1.2` | `gcp-paper.md` §4 + `thesis/03-outline-oem.md` §3.3 | 英文化 |
| §3.3 Bidirectional delegation | `thesis/03-outline-oem.md` §3.3 OEMCapable 节 | `gcp-paper.md` §4 | 抽取 + 英文化 |
| §3.4 Theorem 3.1 (preorder) | `appendix/A.2.1-A.2.2` | `gcp-paper.md` §4 | 直接迁移 |
| §3.5 Proposition 3.2 (open extension) | `appendix/A.2.3` | `gcp-paper.md` §4 | 直接迁移 |
| §3.6 Comparison summary | `gcp-paper.md` §4 末 + `thesis/02-related-work.md` | — | 新整理 |

### §4 Generic Constraints Projection

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §4.1 Motivation (formal) | `thesis/04-gcp.md` §4.1 | `gcp-paper.md` §3.1 | 整合 + 英文化 |
| §4.2 Genericable 四维约束 | `thesis/04-gcp.md` §4.2 + `gcp-paper.md` §3 | — | 整合 + 英文化 |
| §4.3 更新算子语义 | `thesis/04-gcp.md` §4.2.2 + `gcp-paper.md` §3.4 | — | 整合 + 英文化 |
| §4.4 Projection + ERROR | `legacy/GCP-软件学报.docx` §3.3 | `github/gcp/spec/parallel-constraints.md` | Historical source used only for declaration/ERROR mechanics; its `lower = τ_e ⊔ τ_h` formulation is superseded by the author-defined stable-template semantics above |
| §4.5 双向 projection + 函数定义/调用合法性 | `thesis/04-gcp.md` §4.4 | `gcp-paper.md` §5 | 整合 + 英文化 |
| §4.6 双向投影 | `thesis/04-gcp.md` §4.4 | `gcp-paper.md` §5 | 整合 + 英文化 |
| §4.7 多模块不动点 | `thesis/04-gcp.md` §4.5 | `gcp-paper.md` §7 | 整合 + 英文化 |
| §4.8 形式化保证（6 大定理 statements） | `thesis/04-gcp.md` §4.6 | `appendix/A.5-A.10` 全部证明 | 抽取 statement + 英文化 |

### §5 receiver-preserving `this`: GCP's Fluent-Chain Projection Extension

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §5.1-5.2 Motivation + `this{...}` 语义 | `thesis/03-outline-oem.md` §3.4 + `thesis/04-gcp.md` §4.7 | — | 整合 + 英文化 |
| §5.3 T-ThisExtend 类型规则 | `appendix/A.11` 步骤 2 | `thesis/04-gcp.md` §4.7 | 直接迁移 |
| §5.4 ⊕ 算子 | `appendix/A.11` 步骤 3 | — | 直接迁移 |
| §5.5 Theorem 5.1 type preservation | `appendix/A.11` | `thesis/04-gcp.md` §4.7 | 直接迁移 |
| §5.6 Corollary 5.2 chain-wide preservation | `appendix/A.12 (推论 A.12)` | — | 直接迁移 |
| §5.7 LLM × ontology 意义提示 | **新写**——与 §6 P2 接续 | — | 新写 |

### §6 P1/P2/P3 Substrate-Requirements Paradigm — 新写 + 改造

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §6.1 present-before-emit 范式 | `legacy/03-virtualset-design.md` §3 开头 | `legacy/01-intro.md` §1.1 | **改造**：reviewer #2 W4 指认 legacy 必要性论证循环，本论文重写为"任何提供有限候选枚举的系统必须具有..."的正面陈述 |
| §6.2 三性质 P1/P2/P3 定义 | `legacy/03-virtualset-design.md` §3 必要性论证段 | — | 改造 |
| §6.3 Outline instantiation of GCP 满足三性质 | **新写**——与 §3/§4/§5 接续 | — | 新写 |
| §6.4 对比矩阵（TS/Kotlin/Scala/Haskell） | `legacy/03-virtualset-design.md` §3.3.X + `legacy/07-related.md` §7.6 | — | 改造 + 英文化 |
| §6.5 VirtualSet 论文复用此 framing 的提示 | **新写** | — | 新写 |

### §7 Applications (Sketched)

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §7.1 VirtualSet × NL2SQL on Outline | `legacy/02-motivation.md` + `legacy/03-virtualset-design.md` 摘要 | `thesis/05-virtualset-ontology.md` 应用一二 | **新写 sketch**（1.5 页） |
| §7.2 Zero-annotation Python AOT | `gcp-python-cgo.md` abstract + §1 | `thesis/05-virtualset-ontology.md` 应用三 | **新写 sketch**（1.5 页） |

### §8 Related Work

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §8.1 类型推导理论 | `gcp-paper.md` §11 + `thesis/02-related-work.md` | — | 整合 |
| §8.2 渐进类型 | `gcp-paper.md` §11 + `thesis/02-related-work.md` | — | 整合 |
| §8.3 结构化类型 | `gcp-paper.md` §11 + `thesis/02-related-work.md` | — | 整合 |
| §8.4 需求驱动 | `gcp-paper.md` §11 | — | 直接迁移 |
| §8.5 self-type / F-bound 系列 | `legacy/07-related.md` §7.3 + 新增 Canning'89 / Bruce / Saito-Igarashi 详细 | — | 新整理 |
| §8.6 LLM × 类型守护 | `legacy/07-related.md` §7.1 §7.2 §7.6 | — | 抽取（保留对 LMQL / Outlines / TypeChat / DIN-SQL 的引用，去 reviewer #2 W3 W8 指认的 strawman 表述） |

### §9 Discussion + Conclusion

| 目标内容 | 主源 | 辅源 | 工作量 |
|---|---|---|---|
| §9.1 局限性 | `gcp-paper.md` §10 + `thesis/06-evaluation-conclusion.md` | — | 整合 |
| §9.2 未来工作 | `legacy/08-conclusion.md` 五大开放问题 + `thesis/06-evaluation-conclusion.md` | — | 整合 |
| §9.3 总结 | `gcp-paper.md` §12 + `thesis/06-evaluation-conclusion.md` §6.7 | — | 整合 |

### Appendix A: Proofs

| 目标内容 | 主源 | 工作量 |
|---|---|---|
| A.1-A.11 全部证明 | `thesis/appendix/A-proofs.md` | 直接迁移 + 英文化（**机械工作**） |
| **A.12 `can_chain` 可计算性 + 复杂度** | **新写**（reviewer #2 W7 指认 legacy 缺这条） | 新写 |
| A.13 GCPToSQL 等价性 | `thesis/appendix/A.8`（如保留 VirtualSet 应用 sketch 需引用） | 直接迁移 或 略 |

---

## 3. 直接可复用 vs 需要改造

| 状态 | 内容 |
|------|------|
| ✅ **直接迁移 + 英文化** | Appendix A 全部证明（A.1-A.11）；类型语法 + lattice；T-ThisExtend 规则；7 大定理 statements |
| 🔄 **重新组织** | §1-§5 主体——素材都已存在；按 GCP-centric hierarchy 组织为 OEM mechanism → GCP core → receiver-preserving `this` extension |
| ✏️ **改造** | §6 P1/P2/P3 段落（reviewer #2 W4 指认循环，去循环化重写）；§8.6 LLM × 类型守护段落（reviewer #2 W3 W8 去 strawman） |
| 🆕 **新写** | §5.7（receiver-preserving this 对 LLM × ontology 意义提示）；§6.3 Outline instantiation of GCP 满足三性质；§6.5 VirtualSet 论文复用提示；§7.1 §7.2 realization sketches；Appendix A.12 can_chain 可计算性引理 |

**总工作量评估**：~70% 整合迁移 + ~20% 改造 + ~10% 新写。**远低于从零写一篇 30+ 页论文的工作量**。

---

## 4. Reviewer 视角加固清单（来自 reviewer #2 review）

GCP 论文承担起 framing 责任后，需主动回应这几条 reviewer 视角：

| reviewer #2 项 | GCP 论文应做的事 | 在本 outline 的位置 |
|---|---|---|
| W1 Invariant 4.0 tautological | 改造 §6 不依赖 legacy 那种 "by construction" 论证；用 P1/P2/P3 的形式化必要充分性陈述 | §6.2-6.3 |
| W4 P1/P2/P3 必要性循环论证 | 改写为"任何提供有限候选枚举的系统必须具有..."正面陈述 | §6.1-6.2 |
| W7 `can_chain` 可计算性 / 复杂度未陈述 | 新写 Appendix A.12 引理 | Appendix A.12 |
| W9 Lemma 4.1 弱化为 inclusion | 不再放进 GCP 论文（它是 legacy VirtualSet 的 agent loop 内部 lemma，VirtualSet 论文重写时删） | — |
| 跨论文 self-citation 断链 | GCP 论文 self-contained，证明 + 规则全在论文里 | 全论文 |

---

## 5. 已不在 GCP 论文范围内（避免混入）

- ❌ VirtualSet 抽象 + agent loop 六阶段 + GCPToSQL 双路径解释器 + §6 实验设计 → **VirtualSet 论文**
- ❌ Python AOT 详细实验 + GCP-Python 实现细节 → **未来 GCP-Python 论文**
- ❌ Entitir 平台细节 → **VirtualSet 论文** 或 Outline tech report
- ❌ Outline 完整语法 + 操作语义 → **Outline tech report**（GCP 论文只引用）
