# Handoff Prompt：博论 GCP 理论同步修订任务（历史版本，已停用）

> **目标 session**：博士论文 session（thesis-session）
> **来源 session**：papers-dli session（DLI 论文起草中）
> **日期**：2026-05-29
> **触发**：DLI 论文起草 §4 GCP 时发现博论 chapter 04 + appendix A 与 GCP 软件学报投稿稿（docx）的理论描述有实质性差异；DLI 论文已采用 docx 权威版本；博论需要同步修订以保持一致性

---

## 一句话任务

把博论 `chapters/04-gcp.md` 与 `appendix/A-proofs.md` 中的 **GCP 四维约束语义**修订为与 `papers/legacy/GCP-软件学报.docx` 一致的最新理论版本——这是同一团队的同一理论，但博论版本落后于软件学报投稿版本，需要同步。

---

## 背景：为什么要改

1. **`papers/legacy/GCP-软件学报.docx`** 是已经准备投稿《软件学报》的稿件（标题：「面向 Python 零手工标注 AOT 编译的泛化约束投影类型推导方法」，作者：张群辉、姚建国、张一凡），481 KB，2026-05-29 时间戳。这是 GCP 理论的**当前权威版本**。
2. **博论 `chapters/04-gcp.md`** 与 docx 比较过时——它的 hasToBe 语义、声明槽位域、ERROR 状态处理与 docx 不一致。
3. **博论 `appendix/A-proofs.md`** 的 A.5 / A.6 / A.7 / A.8 证明可能基于旧 hasToBe 语义（meet 上界）写就，需要 cross-check 并按新语义（join 下界）重证或重述。
4. **DLI 英文论文（`papers/dli/`）已采用 docx 权威版本**起草——博论与 DLI 论文必须保持一致，避免读者/评审在两份文档间发现矛盾。

详细的差异背景已经记录在 `papers/dli/SOURCES.md` 顶部的"⚠️ 权威源警告"区。建议在动手前先读这一节。

---

## 六处理论修订点（详细 diff）

| # | 修订点 | docx（权威，要改成这个） | 博论 chapter 04 / appendix A（落后，需要改） |
|---|---|---|---|
| **1** | **hasToBe 的更新算子** | `addDemand(τ): τ_h := τ_h ⊔ τ`（**join**，从 ⊥ 向上）。`τ_h` 是**下界**——表示"调用点实参覆盖下界"。 | `τ_h := τ_h ⊓ τ`（meet，从 ⊤ 向下）。`τ_h` 被当成上界——错。 |
| **2** | **hasToBe / definedToBe 关系** | `lower(x) = τ_e ⊔ τ_h`（**两个下界 join**），`upper(x) = τ_f`（独立上界）。**不再 `τ_h ⊓ τ_f` 合并**。 | `hasToBe ⊓ definedToBe` 作为合并下界，与 declaredToBe 形成约束链 `extendToBe ⊑ declaredToBe ⊑ hasToBe ⊓ definedToBe`。错。 |
| **3** | **declaredToBe 槽位域** | `τ_d ∈ D = {ε} ∪ 𝕋 ∪ {DECL_CONFLICT}`。**ε** 是"无声明"哨兵；**DECL_CONFLICT** 是重复不一致声明导致的状态。 | `τ_d ∈ 𝕋`，初始 ⊤。没有 ε 哨兵和 DECL_CONFLICT。 |
| **4** | **ERROR 吸收状态** | 显式引入（**定义 3.3**）保证约束传播为 total function——当 lower/upper 不相容、声明链断、DECL_CONFLICT 等情况进入 ERROR；ERROR 是 absorbing 的。所有单调性 / 收敛 / 健全性定理都默认讨论**未进入 ERROR 的成功推导路径**。 | 未引入 ERROR 吸收状态。 |
| **5** | **投影函数** | 形式化定义（**定义 3.2**）：`project(C(x))` 选取 `lower(x) ≼ T ≼ upper(x)`（带 τ_d 时再加 fence），策略包含 ε 处理、单态化、Union / `|` 表达、Any 回退。 | 未形式化为独立定义；零散散布在 §4.4 双向投影里。 |
| **6** | **引理 3.1（结构化上界 meet 字段解释）** | docx **新增**：在只读结构化子类型格中，`τ_1 ⊓ τ_2` 字段集是 `fields(τ_1) ∪ fields(τ_2)`；共同字段 `f` 的类型是 `τ_1.f ⊓ τ_2.f`；不可实例化时进入 ERROR 或回退 Any。**含完整证明**。 | 不包含此引理。 |

---

## 改动清单（要改的位置）

### A. `chapters/04-gcp.md`（**整章校准**）

| 节 | 改动 |
|---|---|
| §4.1 设计动机：从单一约束集到多维约束 | **不动**（动机段不依赖具体语义） |
| §4.2 四维约束 Genericable 模型 | **大改**：修订表 4-1，hasToBe 改为 join + 初始 ⊥ + 收敛方向"从 ⊥ 单调上升"；declaredToBe 槽位域改为 D，初始 ε；新加 ERROR 状态定义；新加投影函数 `project(C(x))` 定义；新加引理 3.1 |
| §4.2.3 约束链与并行约束 | **重写**：旧的"`extendToBe ⊑ declaredToBe ⊑ hasToBe ⊓ definedToBe`"约束链不再适用；改为新的 `lower(x) = τ_e ⊔ τ_h`，`upper(x) = τ_f`，带 τ_d 时 `lower(x) ⊑ T ⊑ τ_d ⊑ upper(x)`，否则 `lower(x) ⊑ T ⊑ upper(x)` |
| §4.2.4 并行约束合并规则 | **重写**：旧的 `mergeParallel(τ_h, τ_f)` 概念被 `lower(x) = τ_e ⊔ τ_h` 取代；定义域改为按 docx 引理 3.1 写就（仅在 `τ_f` 自身做结构化 meet 时使用） |
| §4.3 类型推导算法 | **小改**：按 docx §3.7 校准 5 条推导规则的措辞（特别是规则 (3) 调用点 hasToBe 和规则 (5) 函数调用投影的算子方向） |
| §4.4 双向投影：高阶函数的零标注泛型实例化 | **小改**：保留 student.test.score 例子；按 docx §3.6 调整论证措辞 |
| §4.5 多模块不动点与惰性符号 | **不动**（Algorithm 1 与 docx 一致） |
| §4.6 形式化保证：健全性、收敛性、顺序无关性 | **大改**：6 大定理的 statement 全部按 docx §3.3 校准——单调性（docx 定理 3.1）、最小不动点存在性（docx 定理 3.2，**新增**）、局部收敛（docx 定理 3.3）、全局收敛（docx 定理 3.4，复杂度改为 O(N·h)）、**条件**健全性（docx 定理 3.5，**显式标注条件**：读写分离、carrier-semantic scope、ERROR 状态外）、多模块全局收敛（docx 定理 3.9，O(MNh)）、顺序无关（docx 定理 3.10，**条件**：maxRounds 未触发）。证明梗概同步调整。 |
| §4.7 future `this` 在 GCP 中的实现机制 | **不动**（future `this` 不在 docx 范围内，博论是权威） |
| §4.8 本章小结 | **小改**：把"约束链 `extendToBe ⊑ declaredToBe ⊑ hasToBe ⊓ definedToBe`"措辞改为新版 |

### B. `appendix/A-proofs.md`（**逐定理 cross-check**）

| 节 | 改动 |
|---|---|
| A.1 预备 | **不动** |
| A.2 OEM 性质 | **不动**（OEM 在 chapter 3，与 docx §3.5 大致一致） |
| A.3 单调性与收敛性 | **重证**：A.5 单调性证明里关于 `addDemand` 的部分要改——旧版"`τ_h ⊓ τ` 由 ⊓ 代数定义单调下降"改为"`τ_h ⊔ τ` 由 ⊔ 代数定义单调上升"。A.6 局部收敛、A.7 全局收敛的复杂度论证保持，但要把 τ_h 的"下降链"改为"上升链"。**完整重写这三节** |
| A.4 健全性 | **重证**：A.8 健全性证明里 `lower(x) = τ_e`、`upper(x) = τ_h ⊓ τ_f` 改为 `lower(x) = τ_e ⊔ τ_h`、`upper(x) = τ_f`。归纳情形 (B3) 变量引用（函数参数）需要重写。**显式标注"条件"健全性**——读写分离前提 + ERROR 状态外 |
| A.5 投影终止性 | **小改**：与 docx 定理 3.8 对齐（措辞校准） |
| A.6 顺序无关性 | **小改**：**显式标注**"maxRounds 未触发"的条件 |
| A.7 future `this` 类型保持 | **不动** |
| A.8 GCPToSQL 等价性 | **不动**（依赖 future `this`） |
| **A.x 新增：引理 3.1 结构化上界 meet 字段解释** | **新增节**：把 docx 引理 3.1 + 完整证明搬过来 |
| A.9 证明的相互依赖关系 | **小改**：更新依赖图，加上引理 3.1 节点 |

---

## 不改动清单（保持原样）

- `chapters/01-introduction.md` — DLI 三原理 framing 不动
- `chapters/02-related-work.md` — 不动
- `chapters/03-outline-oem.md` — OEM 在 docx 与博论间大致一致，不动（除非读完 docx §3.5 后发现需要小改）
- `chapters/05-virtualset-ontology.md` — 应用层不依赖 GCP 内部 hasToBe 语义，不动
- `chapters/06-evaluation-conclusion.md` — 实验不动
- `appendix/B-grammar.md` — 不动
- `appendix/C-virtualset-cases.md` — 不动
- `appendix/D-reproducibility.md` — 不动
- `abstract-zh.md` / `abstract-en.md` — 高层描述不依赖具体算子方向，**多半不动**；但如果摘要里明确写了"hasToBe ⊓ definedToBe"之类的，需要校准
- DLI 三原理整体 framing 和"两载体两能力"叙事 **完全不动**

---

## 工作流建议

1. **先读 docx 的 §3.1-§3.3 + §3.6-§3.8** — 完整理解新版四维约束语义和 ERROR 状态。提取出来的 markdown 在 `/Users/imac/Library/Application Support/Claude/local-agent-mode-sessions/.../outputs/gcp-软件学报-extracted.md`（如果丢了，从 `papers/legacy/GCP-软件学报.docx` 用 python-docx 重新提取一次）。

2. **读 DLI 论文 §4 GCP**（`papers/dli/04-gcp.md`）—— DLI 论文已经基于 docx 权威版本起草完成。可以对照 DLI 论文 §4.2-§4.8 看英文版的新理论描述应该是什么样子，再翻译/改造为博论的中文表述。**博论与 DLI 论文不需要逐句对应**（博论更详细、有更多博论独有内容如 future `this` §4.7 / Outline 操作语义），但理论核心必须一致。

3. **逐节改 chapter 04**——按上面 A 表从 §4.2 开始。每改完一节后 grep `chapters/04-gcp.md` 看是否有未更新的旧措辞遗留（特别是 `τ_h ⊓` / `hasToBe ⊓ definedToBe` 这类）。

4. **逐定理改 appendix A**——A.5 (单调性) 和 A.8 (健全性) 是最关键的两节，需要按新语义重证。A.6 / A.7 / A.9 是配套调整。**新增引理 3.1** 节。

5. **改完后 sanity check**：从 chapter 04 的形式化保证一节走一遍依赖链，看每条定理的 statement 和 proof 都跟 appendix A 一致。

6. **同步更新 chapter 04 §4.8 本章小结 + 必要时 abstract** —— 避免摘要里残留旧措辞。

---

## 验收标准

修订完成时应满足：

- [ ] 全文搜索 `τ_h ⊓` / `hasToBe ⊓ definedToBe` / `hasToBe ⊑` 等旧措辞，结果为 0
- [ ] 全文搜索 `ε`、`DECL_CONFLICT`、`ERROR 状态` 等新概念，在 chapter 04 + appendix A 中正确出现
- [ ] 引理 3.1 在 appendix A 中作为独立节存在，含完整证明
- [ ] 6 大定理 statement 与 docx 一致（特别是健全性和顺序无关性显式标注 conditional）
- [ ] DLI 论文 `papers/dli/04-gcp.md` 与博论 `chapters/04-gcp.md` 在理论核心上不互相矛盾（可以详略不同、措辞不同，但语义一致）

---

## 参考材料

- **权威源**：`papers/legacy/GCP-软件学报.docx`（特别是 §3.1-§3.3 + §3.6-§3.8）
- **DLI 英文版的新理论表述**：`papers/dli/04-gcp.md` §4.2-§4.8（已经按 docx 起草完成的英文版）
- **DLI 论文 SOURCES 警告**：`papers/dli/SOURCES.md` 顶部"⚠️ 权威源警告"区
- **DLI 论文 § 1-§ 9**：`papers/dli/0X-*.md`，整体 framing 与博论一致，可对照

---

## 重要原则

1. **博论是中文，DLI 论文是英文** —— 不要把博论改成英文，也不要把 DLI 论文翻译回博论。只校准理论核心。
2. **博论比 DLI 论文更详细** —— 博论的 future `this` §4.7、Outline 操作语义、`Stream → AiFlow → JudgeFlow` 完整例子等内容在 DLI 论文里被压缩了。这些**博论独有的细节都保留**，不要为了和 DLI 论文对齐就删掉。
3. **不要碰应用层（chapter 5）和实验（chapter 6）** —— 它们以 chapter 4 为依赖，但不暴露 hasToBe 这层细节。
4. **维护"两载体两能力"叙事** —— 博论的 DLI 三原理 framing 是稳定的，本次修订只校准 GCP 章节的内部技术细节。

任务到此结束。预计工作量：~3-5 小时（chapter 04 修订 ~2-3 小时 + appendix A 重证 ~1-2 小时 + sanity check ~30 分钟）。
