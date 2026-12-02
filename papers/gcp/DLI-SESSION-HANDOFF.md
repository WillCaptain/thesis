# Historical Handoff: superseded by the GCP-centric manuscript

> **Superseded 2026-07-14**: Do not follow this document's DLI-centric framing instructions. The manuscript is now the **GCP paper**: OEM is GCP's structural compatibility mechanism, receiver-preserving `this` is its fluent-chain projection extension, and Outline/VirtualSet plus Python annotation recovery are GCP realizations. Retain this file only for its appendix, references, venue, and submission checklists.

> **目标 session**：papers-dli session（独立 session，从此 prompt 启动）
> **来源 session**：papers-dli 起草 session (closed 2026-05-29)
> **日期**：2026-05-29
> **任务总览**：DLI 论文主文 v0.2 已完整（~16 600 词 / ~28-30 TOSEM 页）；本 session 负责完成 Appendix A 证明迁移、refs.bib 整理、v0.2 → v1.0 polish、arXiv 投稿。**预计工作量 2-3 周**。

---

## 一句话任务

把 `thesis/papers/dli/` 下的 v0.2 主文打磨成 v1.0 投稿稿，**核心两件事**：(1) 把 `thesis/appendix/A-proofs.md` 的 7 大定理证明迁移到 `papers/dli/appendix-a.md` 并英文化（**必须 cross-check 与 docx 的新理论一致**）；(2) 整理 refs.bib 把 50+ 个 `@citation` 占位符填实。完成后投 arXiv，pin 一个 immutable ID 供 VirtualSet 兄弟论文引用。

---

## 启动前必读（按顺序）

按以下顺序读这三份 anchor 文档，建立完整上下文：

1. **[`README.md`](README.md)** —— 当前状态 tracker + 所有产出文件清单
2. **[`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md)** —— 真实质量评估 + venue 路线 + 4 个 gap 清单 + 关键判断（**CCF-B + CCF-A 期刊水平，不冲 CCF-A round-based 顶会**）
3. **[`SOURCES.md`](SOURCES.md)** —— 章节级素材源映射表 + **顶部 ⚠️ 警告**（Application-Content Boundary + docx 权威源警告）

读完这三份就有完整上下文。其余 anchor 文档（OUTLINE.md / 各章节 .md）按需读。

---

## 当前状态盘点

### 已完成（v0.2 主文，2026-05-29 落地）

| 章节 | 文件 | 体量 |
|---|---|---|
| Abstract | `00-abstract.md` | ~280 词 |
| §1 Introduction | `01-intro.md` | ~1650 词 |
| §2 Background: The Outline Carrier | `02-background.md` | ~1500 词 |
| §3 Principle 1 — OEM | `03-oem.md` | ~2500 词 |
| §4 Principle 2 — GCP | `04-gcp.md` | ~4000 词 |
| §5 Principle 3 — receiver-preserving `this` | `05-receiver-preserving-this.md` | ~2000 词 |
| §6 P1/P2/P3 paradigm | `06-paradigm.md` | ~1700 词 |
| §7 Carrier-Specific Applications (Pointer) | `07-applications.md` | ~400 词（已重写） |
| §8 Related Work | `08-related.md` | ~1500 词 |
| §9 Discussion + Conclusion | `09-conclusion.md` | ~950 词 |
| **总计** | | **~16 500 词 / ~28-30 TOSEM 页** |

### 已做的关键 framing 决策（不要改回）

- **DLI-centric framing**（B 路径，OUTLINE.md §0）—— 不是 GCP-centric
- **应用层只 pointer，不展开**（§7 重写为 ~400 词）—— 避免与软件学报投稿冲突 + VirtualSet 兄弟论文偷跑
- **conditional soundness**（§4.8 Theorem 4.4）—— 不冲 unconditional progress + preservation
- **paper-length proofs 不 mechanize**（§9.2 future work）—— 不冲 POPL/OOPSLA Research Track

### 已识别的形式化空白（不必现在补）

| Gap | 工作量 | 何时补 |
|---|---|---|
| G1 完整 typing judgement system（T-Lambda / T-App / T-Let / T-Match / T-Field / T-MethodCall / T-MethodEntry） | ~3 页 + 数周 | TOPLAS reviewer 反馈要求时再补 |
| G2 Operational semantics + Progress | ~2 页 + 数周 | TOPLAS reviewer 反馈要求时再补 |
| G3 Runtime subject reduction（runtime 层 type preservation） | ~2 页 + 数周 | TOPLAS reviewer 反馈要求时再补 |
| G4 Mechanized proofs (Coq/Lean/Isabelle) | ~2-3 个月 | 不补 |

详见 `QUALITY-ASSESSMENT.md` §4。

---

## 剩余工作（按优先级）

### 优先级 1：Appendix A 证明迁移（**最关键，最易出错**）

**目标**：把 `../../thesis/appendix/A-proofs.md`（博论中文版 448 行）迁移到 `papers/dli/appendix-a.md`，英文化，并按 stable-template / fresh-projection semantics 重证。

**迁移清单**（每节状态见 `SOURCES.md` 章节级映射）：

| 博论 appendix A 节 | DLI 论文 Appendix A 节 | 理论校验需要 |
|---|---|---|
| A.1 预备：类型格定义 | A.1 | ⚠️ 校准类型语法 BNF 与 docx §3.4 一致 |
| A.2 OEM 自反 + 传递 | A.2 | 校准与 docx §3.5 R8 (Option) 一致（特别注意 Option-Option 子情形） |
| A.3 单调性（定理 4.1） | A.3 | ⚠️ **重证**：`τ_e` join 上升，`τ_h` / `τ_f` meet 下降；使用 mixed-direction product order |
| A.4 引理 3.1 结构化 meet 字段解释 | A.4（**新增**） | ⚠️ 从 docx 引理 3.1 翻译过来 |
| A.5 局部收敛（定理 4.2） | A.5 | ⚠️ **重证**：`τ_h` / `τ_f` 从 ANY 下降 ≤ |𝕋| 次；`τ_d` 从 ε 写入 1 次 |
| A.6 全局收敛（定理 4.3） | A.6 | 校准依赖 A.5 |
| A.7 投影终止（定理 4.6） | A.7 | 校准 |
| A.8 健全性（定理 4.4） | A.8 | ⚠️ **重证**：`requiredShape(x) = τ_h ⊓ τ_f`；fresh session does not mutate `C_def`；**显式标注 conditional** |
| A.9 多模块收敛（定理 4.6） | A.9 | ⚠️ 重证 outer-iteration bound（**本会话识别的可疑点**：proof sketch 说 `|𝕋|` outer iterations 实际可能是 `O(M·N·|𝕋|)`，需要重证或重述） |
| A.10 顺序无关（定理 4.7） | A.10 | 校准；**显式标注 conditional**（maxRounds 未触发） |
| A.11 receiver-preserving `this` 类型保持（定理 3.3 / 4.8 / A.11） | A.11 | 不变（不在 docx 范围内，博论是权威） |
| A.12 推论 A.12 chain-wide preservation | A.12 | 不变 |
| **A.13 `can_chain` 可计算性 + 复杂度** | A.13（**新增**） | ⚠️ **新写**（reviewer #2 W7 指认 legacy 缺这条；DLI 论文承担这个 contribution） |
| A.14 GCPToSQL 等价性 | A.14 | 不变（如保留；如压缩，引用 VirtualSet 论文 §5.7 Claim 5.1） |

**工作量估算**：~5 000-6 000 词。机械工作（英文化）占 ~60%，重证（A.3 / A.5 / A.8 / A.9）占 ~30%，新写（A.4 / A.13）占 ~10%。

**Cross-check 必读**：[`SOURCES.md`](SOURCES.md) 顶部理论源协调记录，特别是：

- hasToBe 算子：`⊓ (meet)`，作为 definition-time contextual requirement
- declaredToBe 槽位域：`{ε} ∪ 𝕋 ∪ {DECL_CONFLICT}`
- `requiredShape(x) = hasToBe ⊓ definedToBe`；ordinary calls use fresh projection sessions
- ERROR 吸收状态
- 引理 3.1（新）

### 优先级 2：refs.bib 整理

**目标**：把 v0.2 主文里 ~50 个 `@citation` 占位符填实。

**步骤**：
1. `grep -hoE '@[a-zA-Z0-9-]+' papers/dli/*.md | sort -u` 列出全部 citation key
2. 对每个 key：
   - 如果是公开论文（Pierce, Milner, Cardelli, TypeScript Bierman, etc.）—— Google Scholar 找 BibTeX 拷贝
   - 如果是我们自己的（`@dli-paper`, `@outlinerepo`, `@gcprepo`, `@entitirrepo`, `@vsrepo`）—— 写为 self-reference，arXiv 投稿前 finalize
3. 输出 `papers/dli/refs.bib`

**参考已有 refs.bib**：`../legacy/refs.bib` 包含 51 条 BibTeX，覆盖部分 citation key。可以从中迁移。

### 优先级 3：v0.2 → v1.0 polish

**目标**：清理草稿层 artefact，准备投稿。

| 任务 | 描述 | 工作量 |
|---|---|---|
| cross-reference audit | 每节的 `§3 / §4 / §5 / §6` 等内引用必须正确；TOC 与正文一致 | ~半天 |
| 复数主语单数动词修复 | grep 全文 "the three properties P1/P2/P3 is" 等错误 (reviewer #2 M11) | ~1 小时 |
| 删除每章顶部 Status block | v1.0 投稿稿不应保留 "Status: DRAFT v0.X" 这种 meta block；要么删，要么压缩为投稿版的版本信息 | ~1 小时 |
| 删除前向 reference 的 (citation) `[@dli-paper]` 自引用 | 论文是 self-contained 的，不应到处 self-cite；保留 §3.4 / §6 / §7 必要的对外引用 | ~半天 |
| 整体语言连贯性 | 逐章读一遍，连贯性 / 措辞统一 / 术语一致 | ~1-2 天 |

### 优先级 4：arXiv 投稿

**目标**：拿到 immutable arXiv ID，pin 给 VirtualSet 兄弟论文引用。

**步骤**：
1. 编译完整 PDF：主文 + Appendix A
2. arXiv submission 分类：选 cs.PL (Programming Languages) primary，cs.SE secondary
3. 摘要、关键词、ACM CCS 已 commit 在 `00-abstract.md`
4. arXiv 提交后拿到 immutable arXiv ID（e.g., `arXiv:2606.XXXXX`）
5. **立即通知 VirtualSet session**（更新 `papers/virtualset/SOURCES.md` 顶部，把 `@dli-paper` 占位符替换为 immutable arXiv ID）

---

## 工作流建议

按上面优先级**逐项推进**，每完成一项更新 README.md 状态。

**关键依赖**：Appendix A.3 / A.5 / A.8 / A.9 重证之前，必须先读 [`SOURCES.md`](SOURCES.md) 顶部权威源警告 + docx §3.1-§3.3（从 `legacy/GCP-软件学报.docx` 提取出来的 markdown 在 `outputs/gcp-软件学报-extracted.md` 或从 docx 重新提取）。

**完成 Appendix A 后做的 sanity check**：
- grep `τ_h ⊓` / `hasToBe ⊓` / `hasToBe ⊑ definedToBe` 等旧措辞，结果应为 0
- 每个 theorem statement 与正文 §4.8 一致
- 证明 chain 完整（A.5 → A.6 → A.7 等依赖链可追溯）

---

## 验收标准

v1.0 完成时应满足：

- [ ] Appendix A 包含 A.1 - A.14（含新增 A.4 引理 3.1 + A.13 `can_chain` 可计算性）
- [ ] 全文搜索 `τ_h ⊓` / `hasToBe ⊓ definedToBe` 等旧措辞结果为 0
- [ ] refs.bib 包含全部 v0.2 出现的 citation keys（除了 `@dli-paper` self-citation 在 arXiv 提交后填）
- [ ] cross-reference audit 通过（章节号 / Theorem 编号 / 公式编号互引正确）
- [ ] PDF 编译通过，~40-43 页（主文 28-30 + Appendix 10-13）
- [ ] arXiv 提交成功，拿到 immutable arXiv ID

---

## 不做的事

- ❌ **不补 G1 / G2 / G3 / G4** —— TOPLAS reviewer 反馈要求时再补；现在补会延误投稿
- ❌ **不冲 OOPSLA / POPL / PLDI Research Track** —— 已在 QUALITY-ASSESSMENT.md §3 决策，不要 reopen
- ❌ **不改 framing** —— DLI-centric 已 commit，不要切回 GCP-centric
- ❌ **不展开 §7 应用** —— 已重写为 pointer，不要加任何 empirical 数字或 architecture 细节（避免与软件学报投稿稿件 + VirtualSet 兄弟论文冲突）
- ❌ **不重新引入 P1/P2/P3 必要性论证** —— 已在 §6.5 明确 sufficiency 不 necessity
- ❌ **不延期 arXiv 投稿等到 VirtualSet finalize** —— 关键路径上 DLI 优先，VirtualSet 等 DLI arXiv pin

---

## 重要原则

1. **DLI 论文是关键路径** —— VirtualSet 兄弟论文等 DLI arXiv pin immutable 版本（reviewer #2 W7 self-citation 断链根治路径）。每延迟一天 arXiv 投稿，VirtualSet 投稿也延迟一天。
2. **Appendix A 是最容易出错的部分** —— 4 个定理（A.3 / A.5 / A.8 / A.9）需要按 docx 新理论重证，机械迁移会出错。**逐定理读 docx 对应章节**，不要批量迁移然后批量校对。
3. **refs.bib 是机械工作** —— 不要因为 refs.bib 卡住 polish；可以并行做。
4. **v0.2 主文不要 reopen** —— 主文 framing 已稳定；本 session 的目标是补 appendix + polish，不是重写主文。
5. **arXiv 投稿是终点，不是新工作的起点** —— arXiv 拿到 ID 之后，本 session 任务结束；如果 reviewer 反馈来了，开新 session 处理。

---

## 关联文档（在 thesis/papers/dli/）

- [`README.md`](README.md) — 项目总览 + 状态 tracker
- [`OUTLINE.md`](OUTLINE.md) — 9 章详细 outline + framing A/B 决策
- [`SOURCES.md`](SOURCES.md) — 章节级素材源映射 + **顶部权威源警告**
- [`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md) — 真实质量评估 + venue 路线
- `00-abstract.md` 至 `09-conclusion.md` — v0.2 主文 9 章 + abstract
- **`appendix-a.md`** — 本 session 待新建

## 关联文档（其他目录）

- `../legacy/meta/split-decision.md` — 拆分决定（r1-r4）；本 session 应理解但不需要修改
- `../virtualset/` — 兄弟主力论文；与本论文 boundary clean，互不干扰
- `../../thesis/appendix/A-proofs.md` — 博论附录 A（中文权威，但需按 docx 新理论 cross-check）
- `../legacy/GCP-软件学报.docx` — docx 权威源
- `outputs/gcp-软件学报-extracted.md`（如果上次提取还在）— docx 的 markdown 提取

---

## 决策日志

| 日期 | 作者 | 变更 |
|------|------|------|
| 2026-05-29 | papers/dli session × 作者 | 初稿。DLI 主文 v0.2 完成；本 prompt handoff 给独立 polish + arXiv 投稿 session。预计工作量 2-3 周。 |

任务到此结束。预计 finalize 路径总时长：**~2-3 周**（Appendix A 迁移 1-1.5 周 + refs.bib + polish 0.5-1 周 + arXiv 投稿 1-2 天）。
