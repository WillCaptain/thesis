# 论文系列拆分决定备忘录

> **日期**: 2026-05-29
> **状态**: DECIDED（待执行）
> **作者**: paper-virtualset session × 作者
> **触发文档**:
> - `meta/review-reviewer2.md` (2026-05-27, Reviewer #2 模拟评审)
> - `meta/split-recommendation.md` (2026-05-27, 策略顾问视角拆分建议)
> **supersede**: `meta/venue-decision.md` 的 §1 TL;DR 表与 §5 投稿决策树（详见本备忘录 §7）

---

## 1. 决定（一句话）

> **2026-05-29 r3 校准**：原定位"GCP 论文"经证明依赖关系检查后修正为 **"DLI 理论篇"**（三原理 self-contained）。详见 §3 与决策日志 r3。

把当前规划中的 4 篇松散排队论文，收敛为 **2 篇主力 + 1 份 arXiv 引用源**，并放弃 2026-08-23 TOSEM 投稿节奏。

| 论文 | 定位 | 内容范围 | 目标 venue |
|------|------|----------|------------|
| **DLI 理论篇**（主力 1） | PL 理论，三原理 self-contained | **OEM**（原理一）+ **GCP**（原理二，含四维约束、单调性、收敛、健全性、投影终止、顺序无关 7 大定理）+ **future `this`**（原理三，含类型保持定理）；P1/P2/P3 substrate-requirements paradigm 在此首发。应用层只 sketch（VirtualSet 1 段 + Python AOT 1 段，引用各自的应用论文）。**博士论文 chapter 3 + chapter 4 + 附录 A 已经是 62 KB 成稿，工作量集中在英文化 + 重新框定 framing。** | OOPSLA / TOPLAS / PLDI / ESOP（venue 后定，按 ~25-35 页规划） |
| **VirtualSet**（主力 2，重写后） | **系统 + 应用** | VirtualSet 抽象、惰性语义、GCPToSQL L1/L2/L3 双路径解释器、agent loop NL2SQL 实证、Phase A.0 / Phase E 部署层。**引用 DLI 论文里 self-contained 的三原理 + 七大定理，不再有跨论文 self-citation 断链问题（reviewer #2 W7 根治）** | CCF-B 稳底盘：DASFAA / JCST / APSEC；CCF-A 有戏：ICDE Industry / FSE Industry |
| **Outline language reference** | arXiv tech report | 语法 + 操作语义 + ontology-as-program-text | arXiv，**不投顶会** |

**sharedexploration 不单独成篇**，并入 VirtualSet §4 agent loop 章节。

兄弟关系说明：DLI 论文和 VirtualSet 论文是**平级的两篇主力**，VirtualSet 不要被定位成"DLI 应用篇"的附庸——它有自己的系统贡献（双路径解释器、agent loop、部署模式），独立成立。DLI 论文也不会过度展开任何一个应用，应用层只 sketch 到能引出应用论文的程度。

---

## 2. 为什么拆：两份独立诊断高度一致

**Reviewer #2 视角**（详见 `meta/review-reviewer2.md`）：

- Soundness 1.5/5 — Invariant 4.0 tautological by definition (W1)；Corollary 4.2 全文不一致 (W2)；Lemma 4.1 已弱化为 inclusion (W9)；P1/P2/P3 必要性论证循环 (W4)
- Verifiability 2.0/5 — §6 主矩阵全是 placeholder (W3)；关键 building block 依赖未发表 self-citation (W7)；Entitir-Anon 自产自销 (W8)
- 标题 "Hallucination-Free" overclaim (W5)
- Overall preliminary verdict: **Reject (with revise and resubmit)**

**策略顾问视角**（详见 `meta/split-recommendation.md`）：

- 当前 VirtualSet 一篇承担了过多 framing 任务（substrate-requirements paradigm、P1/P2/P3 必要性、Invariant 4.0、Corollary 4.2），但形式化都在尚未发表的 GCP / Outline 里
- GCP 才是真正的 framing 论文，应该承担理论责任
- 投稿日历不可行（GCP 5 月底落地 + VirtualSet 8 月底投稿任一滑动即引发引用链断裂）

两份独立文档同时指认**同一个病根**：VirtualSet 这一篇撑不起 PL 理论 + SE 系统两块奖牌；让 GCP 把理论责任带走，VirtualSet 回到"系统 + 应用"的本分。这不是写作 polish 能修的，是**定位本身需要重置**。

---

## 3. 关键拐点：future `this` 是否单独成篇

讨论中独立澄清的问题。**结论：future `this` 不单飞**，作为 DLI 论文的**原理三**与 OEM、GCP 并列章节呈现。

三层理由：

1. **战术**：self-type / F-bound 是 30 多年老赛道（Canning'89 起），单一特性论文 PL 顶会接受度有限；现实期望 venue 是 ECOOP / Onward! / DLS（CCF-B 一档），不是 POPL/OOPSLA Research/PLDI。
2. **结构**：future `this` 的 soundness **确认依赖** GCP 的 lattice monotonicity 与 OEM 的传递性（作者 2026-05-29 确认；附录 A.11 证明依赖 A.2 + T-ThisExtend）。抽出来单独成篇要么把支撑它的 GCP + OEM 内容再搬一遍（重复工作 + self-citation 断链），要么 soundness 没法 self-contained。
3. **战略**：future `this` 是 DLI 论文最有传播力的卖点（"动态语言里 zero-annotation 的自动 self-type 推导"）。抽走会双输——DLI 论文失去 marquee demo，future `this` 失去理论底座。

**已锁定**：future `this` 留在 DLI 理论篇里，作为原理三占据完整章节。不再考虑独立成篇路径。

### 3.1 r3 校准：GCP 也不能脱离 OEM 独立成篇（拆分边界从 "GCP-only" 升级为 "DLI 三原理"）

2026-05-29 通读博士论文章节 4 + 附录 A 后发现：附录 A 的证明依赖图清楚显示，**GCP 的全部七大定理证明都依赖 A.2 OEM 传递性**（A.5 单调、A.6 局部收敛、A.7 全局收敛、A.8 健全、A.9 投影终止、A.10 顺序无关、A.11 future `this` 类型保持，全部回到 A.2）。

这意味着上一轮 split-decision r1 默认的 "GCP-only" 边界画错了：把 GCP 单独抽出来时，A.2 OEM 传递性要么搬走（造成与 OEM 内容的内容冲突 / 重复发表风险），要么 cite 一个尚未独立成篇的 OEM 论文——**这恰好是 reviewer #2 W7 标记的同款 self-citation 断链病灶**，只是换了主角。

因此真实的最小自包含理论单元是 **OEM + GCP + future `this` 三原理一起**——即"DLI 理论篇"。三原理在博士论文里也确实被定位为 DLI 的"三大原理"，故事弧本来就是完整的。这次校准让拆分边界与证明依赖关系一致。

应用层（VirtualSet × NL2SQL、Python AOT）从 DLI 论文里压缩到 sketch（每个 1-2 段），详细内容回到各自的应用论文，避免 DLI 论文体量失控。

---

## 4. 不做什么（防止后续讨论反复）

- ❌ **不**单独写 OEM / GCP / future `this` 任一原理的论文 → 三原理一起出 DLI 理论篇（r3 校准）
- ❌ **不**单独写 sharedexploration 论文 → 并入 VirtualSet §4
- ❌ **不**让 VirtualSet 继续承担 substrate-requirements 必要性论证 → 让渡给 DLI 论文，本文只复述 P1/P2/P3 作为设计依据
- ❌ **不**按 2026-08-23 TOSEM 节奏投 VirtualSet
- ❌ **不**重述 DLI / Outline 的形式化（four-dim lattice, future `this` typing rule, OEM transitivity）于 VirtualSet
- ❌ **不**在 DLI 论文里详细展开 VirtualSet 应用 / Python AOT 应用 → 应用层只 sketch
- ❌ **不**在 VirtualSet 标题 / abstract / contribution 列表中 overclaim "Hallucination-Free"
- ❌ **不**把 Invariant 4.0 当 theorem 卖；不在 VirtualSet contribution 里出现 `O(L · log M)` bound

---

## 5. VirtualSet 论文瘦身后的形态

**新 contribution 列表**（三条，不再四条）：

- **C1** — VirtualSet 抽象 + GCPToSQL L1/L2/L3 双路径解释器架构（**系统贡献**：lazy semantics、dual-path execution、semantic preservation claims 5.1/5.2/5.3）
- **C2** — agent loop 在 NL2SQL × ontology 上的实证（应用贡献：六阶段协议、`GCPErrCode` 反馈、收敛行为的工程描述）
- **C3** — 部署模式：contrastive exemplar (Phase A.0) + heterogeneous judge (Phase E)（部署层加固）

**章节级改动**：

- §1 / §3：删 substrate-necessity 强声明；P1/P2/P3 引用 GCP，本文只复述作为设计依据
- §4：Invariant 4.0 降级为 design statement，不再 theorem；Corollary 4.2 全文统一为 `O(L)` 工程上界，从 contribution 移除
- §5：双路径解释器**升格为主线**，不再被定位为副产品（reviewer #2 W10 已指认 §5 占 4 页与中心论点不在一条线——拆分后 §5 反而成了主线）
- §6：删 "Expected pattern" 类前置结论；实测扎实做出来，headline 留给 EX@1 / HALL / 延迟 / 成本
- §7：substrate matrix 调整或下移，避免 self-defined acceptance criteria
- 标题：删 "Hallucination-Free"，候选见 reviewer #2 W5

**关键路径依赖**：VirtualSet 重写**必须**等 DLI 论文（或至少 DLI arXiv 版本）pin 住引用版本之后才能 finalize。否则当前 self-citation 断链问题不解决。

---

## 6. DLI 理论篇是整个系列的关键路径

DLI 不落地，VirtualSet 没救（reviewer #2 W7 的结构性提交瓶颈）。

DLI 论文里必须做扎实的（**好消息：博论 chapter 3 + 4 + 附录 A 已经覆盖大部分，工作量集中在英文化与重新框定**）：

- **原理一 OEM**：自反 / 传递 / 开放扩展性（已有定理 3.1 + 命题 3.2 + 定理 4.5 / 附录 A.1–A.4）
- **原理二 GCP**：四维约束、单调性、局部 + 全局收敛、健全性、投影终止、顺序无关性（已有 7 大定理 / 附录 A.5–A.10）
- **原理三 future `this`**：T-ThisExtend 类型规则 + 类型保持定理（已有定理 3.3 / 4.8 / 附录 A.11）
- **P1/P2/P3 substrate-requirements paradigm 在此首发**（论文中央 framing，需要重新框定 intro）
- **`can_chain` 的可计算性 / 复杂度**（reviewer #2 W7 要求，附录 A 现有材料可能要补一条引理）
- **应用 sketch**：VirtualSet × NL2SQL 1-2 段 + Python AOT 1-2 段（细节回到各自的应用论文）

理想节奏：DLI **先**于 VirtualSet 落地（已被某 venue 接收，或已在 arXiv 上有 immutable 版本）。最低标准：DLI arXiv 版本与 VirtualSet 同窗口投稿。

---

## 7. 投稿日历重排（supersede `venue-decision.md` 的 §1 与 §5）

| 项 | 原计划（venue-decision.md） | 新计划（本备忘录） |
|---|---|---|
| ~~GCP arXiv~~ → **DLI arXiv** | 2026-05-21 ⏳ | 放松到 DLI 论文成熟为准，作为关键路径优先做（不再单 GCP，含三原理） |
| DLI 论文目标 venue | — | OOPSLA / TOPLAS / PLDI / ESOP，按 ~25-35 页规划；venue 后定 |
| VirtualSet 主投 | TOSEM, 2026-08-23 | **放弃**这个 deadline |
| VirtualSet 备投 | TSE / TOPLAS | 改投 CCF-B 窗口：DASFAA 2027 / ICDE 2027 Industry / JCST 滚动 / FSE 2027 Industry / APSEC |
| VirtualSet CCF-A 期望 | 65–75% | 不再绑定 CCF-A；CCF-B 稳 + CCF-A industry track 有戏 |
| Outline | 无独立投稿 | arXiv tech report |
| sharedexploration | 独立成篇 ⏳ | 并入 VirtualSet §4 |

`venue-decision.md` 的 §3 (TOSEM 适配性分析) / §6 (Hard "Do NOT do" List) / §7.1 (Top-7 Reject Risks) 仍部分有效，需要一次完整 update 校准。

---

## 8. 不变的部分（防止重写时丢失）

为防止 refactor 把对的东西也扔掉，明确这些**保留**：

- VirtualSet 抽象本身（lazy、type-guarded、ontology-set algebra）
- GCPToSQL 双路径解释器设计（L1/L2/L3 tiers、streaming fallback、pre-flight cardinality check）
- Phase A.0 + Phase E 部署层（contrastive exemplar、heterogeneous judge）
- 六阶段 agent loop 概念（A.0 / A / Reach / C / D / E）
- §6 主矩阵设计骨架（3200 题、3 datasets、3 models、6 baselines）— 实验**计划**保留，**Expected 结论**删除
- Entitir / Outline runtime / GCP engine 的开源 artefact
- Reproducibility pack（frozen log + replay-from-log）思路

---

## 9. 待作者确认的开放问题

> 2026-05-29 二次更新：原 #1 (future `this` 依赖关系) 与 #4 (GCP venue) 已答。
> #1 锁定为"依赖不可解耦，留在 GCP 里"（见 §3）。
> #4 暂搁置：GCP 内容先做，venue 后选。但篇幅约束需要给一个保守上界（建议先按 OOPSLA ~25 页 + appendix 写，TOPLAS 不限页可后扩）。

1. **VirtualSet 重写后是否仍包含 N=12 developer study？** 影响时间预算与 §6 章节体量。CCF-B 投稿对 developer study 的要求弱于 TOSEM，可以更轻；但 industry track（ICDE Industry / FSE Industry）可能反而欢迎 developer study。建议保留计划，根据最终目标 venue 再裁。
2. **Outline tech report 的提交时间窗。** 应在 GCP 论文成型之前还是之后？建议：**早于 GCP**，让 GCP 可以稳定引用 immutable arXiv 版本。
3. **博士论文章节与 VirtualSet 重写如何同步。** `sync-notes.md` 里有大量回流记录，重写后需要同步更新。
4. **GCP 论文写作期间，VirtualSet 草稿如何 freeze。** 建议：当前 1.0 全文 freeze 到 `paper-virtualset/snapshots/2026-05-29-pre-split/`，后续重写从 GCP 落地后启动，避免两边并行漂移。

---

## 10. 下一步行动（按重要性排序）

1. **Freeze 当前 VirtualSet 草稿到 `paper-virtualset/snapshots/2026-05-29-pre-split/`**（baseline 动作，避免后续重写时找不回当前状态）
2. **更新 `meta/venue-decision.md`**，加入本备忘录的决策拐点 + 新投稿日历 + DLI 边界校准 + supersede 标记
3. **DLI 理论篇优先做扎实**（关键路径）：
   - 起一个 `paper-dli/` 项目目录（或在 thesis repo 内分支）
   - 从 thesis chapter 3 + chapter 4 + appendix A 抽取 + 英文化
   - 应用层压缩到 sketch（VirtualSet 1-2 段 + Python AOT 1-2 段）
   - 重新框定 framing：把 P1/P2/P3 substrate-requirements paradigm 放进 DLI intro
   - 补充 reviewer #2 W7 要求的 `can_chain` 可计算性 / 复杂度引理（如附录 A 现有材料不足）
4. **VirtualSet 论文重写**（**DLI arXiv 落地后启动**）：
   - 新 outline（按 C1/C2/C3 三条 contribution）
   - 新 abstract（去 substrate-necessity 强声明、去 `O(L · log M)`）
   - 新标题（删 "Hallucination-Free"）
   - §3 / §4 / §5 / §6 / §7 / §8 章节级 patch
5. **sharedexploration 内容并入 VirtualSet §4**（agent loop 章节）
6. **Outline language reference 准备 arXiv tech report**（应早于或同步 DLI 论文，让 DLI 可以稳定引用 immutable 版本）
7. **§6 实测扎实跑完**（不再绑定 2026-08-23 截止日）

---

## 11. 关联文档

| 文档 | 关系 |
|------|------|
| `meta/review-reviewer2.md` | 触发本备忘录的 reviewer 视角诊断（W1-W10 + M1-M14） |
| `meta/split-recommendation.md` | 触发本备忘录的策略视角分析 |
| `meta/venue-decision.md` | 本备忘录 supersede 其 §1 / §5；其余部分待 update 校准 |
| `meta/experiment-plan.md` | VirtualSet §6 重写后需相应调整 |
| `meta/sync-notes.md` | 与博士论文 session 的同步记录；重写后同步更新 |

---

## 决策日志

| 日期 | 作者 | 变更 |
|------|------|------|
| 2026-05-29 | paper-virtualset session × 作者 | 初稿。基于 reviewer #2 review + split-recommendation 两份独立诊断，决定 2 主力 + 1 tech report 拆分，放弃 TOSEM 2026-08-23 节奏；future `this` 留在 GCP 不单飞；VirtualSet 兄弟关系而非附庸。 |
| 2026-05-29 (r2) | paper-virtualset session × 作者 | 作者确认 future `this` soundness 依赖 GCP lattice monotonicity 不可解耦 → §3 从"倾向"升级为"已锁定"。GCP venue 暂不定，内容先做。§9 待确认问题清单相应更新。 |
| 2026-05-29 (r3) | paper-virtualset session × 作者 | **拆分边界校准**：通读 thesis chapter 4 + appendix A 后发现 GCP 全部 7 大定理证明都依赖 A.2 OEM 传递性——把 GCP 单独抽出来会触发同款 self-citation 断链。修正：原"GCP 论文"升级为"**DLI 理论篇**"（OEM + GCP + future `this` 三原理 self-contained）；应用层压缩到 sketch；新增 §3.1 记录此次校准依据；§1 / §4 / §5 / §6 / §7 / §10 相应 patch。**好消息**：博论 chapter 3 + 4 + 附录 A 已是 62KB 成稿，工作量集中在英文化 + framing 重定，而非从零创作。 |
| 2026-05-29 (r4) | paper-virtualset session × 作者 | **物理拆分执行**：在 `thesis/papers/` 下建立四目录布局 `dli/` / `virtualset/` / `outline/` / `legacy/`；原 `thesis/paper-virtualset/` 整体重命名移动为 `thesis/papers/legacy/`；meta/ 全部跟 legacy 走（作者 r4 决定）；三个新论文目录写入占位 README + 关键路径说明；`thesis/papers/README.md` 总览说明演化叙事；本备忘录路径从 `paper-virtualset/meta/split-decision.md` 变更为 `papers/legacy/meta/split-decision.md`。 |
