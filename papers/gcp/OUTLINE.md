# GCP Paper Outline (v0.2)

> **Status**: DRAFT — 2026-05-29 起草
> **Spec source**: [`../legacy/meta/split-decision.md`](../legacy/meta/split-decision.md) §1 + §3 + §6
> **Material sources**: 见 [`SOURCES.md`](SOURCES.md)
> **Framing decision**: GCP-centric; OEM and receiver-preserving `this` are mechanisms of the GCP framework

---

## §0 Adopted Framing: GCP as the Single Paper-Level Contribution

The manuscript originally compared a GCP-centric path with a DLI-centric, three-principle path. We adopt the GCP-centric path.

| Element | Adopted role |
|---|---|---|
| **GCP** | The framework and central contribution: four-dimensional constraints, projection, and fixed-point inference. |
| **OEM** | GCP's structural compatibility relation and lattice. |
| **receiver-preserving `this`** | GCP's receiver-preserving projection extension for fluent chains. |
| **Outline** | Primary carrier language in which GCP is formalised and instantiated. |
| **VirtualSet** | Companion ontology-world system built on the GCP-enabled Outline realization. |
| **Python annotation recovery** | Second GCP realization; it uses OEM and the inference core, but not receiver-preserving `this`. |

This hierarchy gives reviewers one framework to evaluate rather than three co-equal names. OEM and receiver-preserving `this` remain visible and formally substantial, but their role is to make GCP applicable to structural dynamic languages and fluent chains. The P1/P2/P3 analysis is a consequence of the Outline instantiation, not an independent framework claim.

---

## §1 Section-Level Outline

| § | 章节 | 体量估算 | 主要素材源 |
|---|------|----------|-----------|
| 1 | Introduction | ~3 页 | `gcp-paper.md` §1 + `thesis/01-introduction.md` |
| 2 | Background: The Outline Language as Carrier | ~3 页 | `gcp-paper.md` §2 + `thesis/03-outline-oem.md` §3.2 |
| 3 | **OEM: GCP's Structural Compatibility Mechanism** | ~5 页 | `thesis/03-outline-oem.md` §3.3 + `gcp-paper.md` §4 + `appendix/A.2` |
| 4 | **Generic Constraints Projection** | ~8 页 | `thesis/04-gcp.md` §4.1-4.6 + `gcp-paper.md` §3 §5 §6 §7 + `appendix/A.3-A.10` |
| 5 | **receiver-preserving `this`: GCP's Fluent-Chain Projection Extension** | ~4 页 | `thesis/04-gcp.md` §4.7 + `appendix/A.11` + `thesis/03-outline-oem.md` §3.4 |
| 6 | The Substrate-Requirements Paradigm (P1/P2/P3) | ~3 页 | **新写**（首发）；参考 `legacy/03-virtualset-design.md` §3 论证（去循环化版本） |
| 7 | Applications (Sketch) | ~3 页 | sketch only：`legacy/` 全文 → VirtualSet × NL2SQL 1.5 页；`gcp-python-cgo.md` → Python AOT 1.5 页 |
| 8 | Related Work | ~3 页 | `gcp-paper.md` §11 + `thesis/02-related-work.md` |
| 9 | Discussion + Conclusion | ~1.5 页 | `gcp-paper.md` §10 + §12 |
| A | Appendix A: Proofs | ~10 页（supplementary） | `thesis/appendix/A-proofs.md` 整体迁移 + 英文化 |
| B | Appendix B: Operational Semantics (Outline₀; Path A) | ~3–5 页 | `github/gcp` Interpreter + [`appendix-b.md`](appendix-b.md) draft |

**主文（不含 supplementary）**：~33-36 页。
**含 appendix**：~46-49 页。

适配性：
- **TOPLAS** ✓（无页数限制）
- **OOPSLA / PACMPL** ⚠️（典型 22-25 页主文 + 无限附录；需把 §6/§7 压缩 1-2 页）
- **PLDI** ⚠️（典型 11-12 页主文 + 无限附录；需大幅压缩 §3-§5，可能不适合）
- **ESOP** ⚠️（典型 17 页含 ref；不太合适）

→ 倾向 **TOPLAS** 或 **OOPSLA**（venue 后定）。

---

## §2 章节级要点（待 expand）

### §1 Introduction

- §1.1 **动态语言类型推导的四源困境**——值源 / 声明源 / 需求源 / 结构源，单约束集塞不下（`gcp-paper.md` §1 motivation 几乎可直接搬，再加 LLM 时代的 ontology 浪潮做新 hook）
- §1.2 **The GCP framework**：四维 constraints + projection 是中心；OEM 提供结构 compatibility relation，receiver-preserving `this` 扩展 fluent-chain projection；Outline 是 primary carrier
- §1.3 **Contributions** 四条：
  - C1 — GCP structural compatibility: OEM 的结构等式匹配 + 开放扩展协议
  - C2 — GCP core: 四维约束模型 + 双向投影 + 多模块不动点 + 7 大形式化定理
  - C3 — GCP fluent-chain extension: receiver-preserving `this` 保持 receiver 类型
  - C4 — Two GCP realizations + P1/P2/P3: Outline/VirtualSet 与 Python annotation recovery；P1/P2/P3 是 Outline instantiation 的 sufficient substrate analysis
- §1.4 paper organization

### §2 Background: The Outline Language as Carrier

- §2.1 为什么需要 Outline（不是新语言 fetish——是 ontology world 的 single source of truth 设计目标决定的）。引用 outline tech report
- §2.2 Outline 类型语法（来自 `gcp-paper.md` §2.2）
- §2.3 Type lattice（来自 `gcp-paper.md` §2.3）
- §2.4 注：本文形式化的是 GCP 在 Outline primary carrier 上的版本；Python carrier 的简化实现参见 `gcp-python-cgo.md`

### §3 OEM: GCP's Structural Compatibility Mechanism

- §3.1 Motivation：duck typing 形式化为 "is" 关系（结构等式匹配）
- §3.2 子类型规则 R1-R8（来自 `appendix/A.1.2`）
- §3.3 Bidirectional delegation：`tryIamYou` / `tryYouAreMe` 双向委托协议
- §3.4 **Theorem 3.1**（OEM 自反 + 传递→预序）；证明摘要，详细在 Appendix A.1-A.2
- §3.5 **Proposition 3.2**（开放扩展性）；证明摘要
- §3.6 与 Pierce 记录子类型 / Liskov-Wing / TypeScript 结构类型对比（一段，详细在 §8）

### §4 Generic Constraints Projection

- §4.1 动机：单约束集塞不下四源（重申 §1.1，但形式化层面）
- §4.2 四维约束 Genericable 模型：`extendToBe` / `declaredToBe` / `hasToBe` / `definedToBe`
- §4.3 更新算子语义：addExtend / setDeclared / addContext / addStructure
- §4.4 Stable templates + call-time projection + ERROR: `valueCoverage := extendToBe`; `requiredShape := hasToBe ⊓ definedToBe`; ordinary call → fresh disposable session; currying → residual projected function; engineering write-back ignored by the calculus
- §4.5 双向投影机制（高阶函数零标注泛型实例化）
- §4.6 inference rules
- §4.7 多模块不动点
- §4.8 **形式化保证**：
  - Theorem 4.1 单调性（A.5）
  - Theorem 4.2 局部收敛 `O(|𝕋|)`（A.6）
  - Theorem 4.3 全局收敛 `O(N · |𝕋|)`（A.7）
  - Theorem 4.4 健全性（A.8）
  - Theorem 4.5 投影终止 `O(N · |𝕋| · k)`（A.7）
  - Theorem 4.6 多模块收敛、Theorem 4.7 顺序无关性（A.9–A.10）

### §5 receiver-preserving `this`: GCP's Fluent-Chain Projection Extension

- §5.1 Motivation：流式 API + 子类型扩展，链路上的 receiver 类型不退化
- §5.2 `this{...}` 语法构造的语义
- §5.3 T-ThisExtend 类型规则
- §5.4 ⊕ 算子的代数性质
- §5.5 **Theorem 5.1（≡ 定理 3.3 / 4.8 / A.11）receiver-preserving `this` 类型保持**
- §5.6 **Corollary 5.2（≡ 推论 A.12）** 调用链全程保持具体类型
- §5.7 GCP extension 对 Outline × ontology navigation 的关键意义（提示后续 §6 P2）

### §6 The Substrate-Requirements Paradigm (P1/P2/P3) — 新写

- §6.1 LLM × ontology 导航的 present-before-emit 范式（**从 `legacy/03-virtualset-design.md` 的 P1/P2/P3 论证迁移并去循环化**——按 reviewer #2 W4 建议改为"任何提供有限候选枚举的系统必须具有..."的正面陈述）
- §6.2 三性质：
  - **P1** schema-bounded operator naming
  - **P2** entity-dimension retention through chains
  - **P3** runtime candidate-closure projection
- §6.3 Outline instantiation of GCP 满足三性质：
  - OEM + Outline declarations → P1 的结构子类型与 schema 基础
  - receiver-preserving `this` extension → P2（chain-preservation）
  - GCP projection → P3（runtime closure via `can_chain`）
- §6.4 与主流 typed languages 的对比矩阵（TypeScript / Kotlin / Scala / Haskell；摘自 `legacy/03-virtualset-design.md` §3.3.X）
- §6.5 这一框架被 VirtualSet 应用论文复用（见 §7.1 应用 sketch + 引用 VirtualSet paper）

### §7 Applications (Sketched)

> ⚠️ 应用层只 sketch；详细论文是独立 paper。

- §7.1 **Outline / VirtualSet realization**（~1.5 页）：GCP-enabled Outline 支撑 typed ontology worlds；引用 VirtualSet paper，不报告其系统或评测结果
- §7.2 **Python annotation-recovery realization**（~1.5 页）：通过 `py2asf` 翻译到 ASF 再送 GCP 推导，输出 PEP 484 标注供下游编译；引用 `gcp-python-cgo.md`

### §8 Related Work

- §8.1 类型推导理论（HM、Pottier & Rémy、constraint-based）
- §8.2 渐进类型系统（Pierce-Turner、Siek-Taha、TypeScript、mypy）
- §8.3 结构化类型系统（Pierce 记录子类型、Liskov-Wing、Flow）
- §8.4 需求驱动类型推导（Mycroft、自底向上变体）
- §8.5 self-type / F-bound / `this.type` 系列（Canning'89、Bruce MyType、ThisType Saito-Igarashi'09、Scala self-types、TypeScript polymorphic this）—— 给 receiver-preserving `this` 立 baseline
- §8.6 LLM × 类型守护代码生成（TypeChat、LMQL、Outlines、PICARD、Synchromesh） —— 为 §6 paradigm 立 baseline

### §9 Discussion + Conclusion

- §9.1 局限性
- §9.2 未来工作
- §9.3 总结

### Appendix A: Proofs

- 直接迁移 `thesis/appendix/A-proofs.md` 全部内容，仅做英文化
- 补 reviewer #2 W7 要求的 `can_chain` 可计算性 / 复杂度引理（如现有材料不足，新写一节 A.12）

### Appendix B: Operational Semantics (optional)

- Outline 表达式求值规则 + Genericable 求值器（来自 `thesis/03-outline-oem.md` §3.5 + `gcp-paper.md` §8）

---

## §3 Open Questions（待 review 时定）

1. **Framing**——GCP-centric framing is adopted; retain the hierarchy during polish rather than reintroducing DLI as a paper-level term.
2. **Appendix B (operational semantics) 收不收**——如果 venue 是 TOPLAS（无页限）收；OOPSLA 收到 supplementary；PLDI 不收。
3. **`gcp-python-cgo.md` 的内容是否预留独立论文**——目前 outline 把它当作 §7.2 sketch，未来 GCP-Python 论文独立。还有一个选项是直接在 GCP 论文里给完整 Python 应用，省一篇论文但增加体量到 ~50 页（不适合 OOPSLA）。
4. **是否在 §6 显式批 LMQL/Outlines 的 token-level 路线**——reviewer #2 W3 已指认 legacy 论文那段 latency argument 缺测量。本论文 §6 如果碰这个话题，需要实测 `can_chain` 延迟支撑。
5. **Outline tech report 是否引用 immutable 版本**——决定 §2 详细程度。若 tech report 已 arXiv pin，§2 可以非常薄；若尚未，需要稍展开。

---

## §4 起草顺序建议

1. **先起 abstract**（`00-abstract.md`）——它是 framing 的快速 sanity check，30 分钟出第一版
2. **接 §1 Introduction + §1.3 Contributions**——确定四条 contribution 措辞
3. 然后再按章节 1→9 起草，但每章前先抽取对应 SOURCES.md 列出的素材，避免反复检索
4. Appendix A 最后做（英文化是机械工作）

---

## §5 不要做的事

- ❌ 不从零写理论部分——所有定理 + 证明已在 `thesis/appendix/A-proofs.md` + `gcp-paper.md`
- ❌ 不重复跑实验——本论文不带实验（应用 sketch 引用各自论文的实验）
- ❌ 不展开 VirtualSet / Python AOT 细节——sketch only
- ❌ 不在主文里塞证明——证明全部到 Appendix A
- ❌ 不重述 Outline 完整语法 / 语义——引用 Outline tech report
