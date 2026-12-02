# Historical DLI-Framing Quality Assessment

> **Superseded framing note (2026-07-14)**: This assessment remains useful for its formal-quality and venue analysis, but its DLI/three-principle terminology is historical. The current manuscript is GCP-centric: OEM and future `this` are mechanisms of GCP.

> **日期**：2026-05-29
> **评估对象**：DLI 论文 v0.2（主文 ~16 500 词 / ~28-30 TOSEM 页；附录尚未迁移）
> **评估者**：papers/dli session
> **目的**：作为后续会话的 anchor——三个月后回看时能立即恢复对当前形式化质量水平的认知，避免重新做这次审视。
> **关联文档**：[`OUTLINE.md`](OUTLINE.md), [`SOURCES.md`](SOURCES.md), [`README.md`](README.md)

---

## 1. TL;DR

**当前 v0.2 的形式化质量是 CCF-B 顶会 / CCF-A 期刊水平，不是 CCF-A round-based 顶会水平**。可直接投 TOPLAS（CCF-A 期刊 rolling）/ ESOP / ECOOP / APLAS（CCF-B）。冲 OOPSLA / POPL / PLDI Research Track 需要补 4 个 gap，工作量 ~2-3 个月。

---

## 2. 三原理形式化质量逐节审视

### 2.1 Principle 1 — OEM (§3) — ✅ 基本扎实

**已做**：
- Definition 3.1（OEM 关系结构性定义）
- 8 条规则 R1-R8 derivation system
- 双向委托协议 OEMCapable
- Theorem 3.1（preorder：自反 + 传递）+ proof sketch
- Proposition 3.2（开放扩展性）+ proof sketch
- §3.5 read-only premise 显式 commit

**潜在硬伤**：
- ⚠️ Proposition 3.2 的证明依赖 "`tryIamYou` 实现只引用既有类型" —— 这是 informal 的 meta-level 假设，未形式化为元理论命题。审稿人可能问"你怎么保证 future extension 的 `tryIamYou` 不会通过反射 / hash code 访问到已存在类型的内部状态？"
- ⚠️ R8 (Option) 只写了 R8a 和 R8b 两条，docx 是 3 个子情形——Appendix A.2 证明 Option 传递性时（场合 5）需要 cross-check 是否能从 R8a + R8b 组合导出所有 docx 子情形

**判定**：CCF-B 充分，CCF-A 顶会需要补元理论形式化。

### 2.2 Principle 2 — GCP (§4) — ⚠️ 大体扎实，有两处可被攻击

**已做**：
- 3 个 Definition（Genericable / 投影函数 / ERROR 状态）
- Lemma 4.1（结构化上界 meet 字段解释）+ proof sketch
- 7 个 Theorem 含 proof sketches：
  - Theorem 4.1（单调性）
  - Theorem 4.2（局部收敛 O(|𝕋|)）
  - Theorem 4.3（全局收敛 O(N·|𝕋|)）
  - Theorem 4.4（**conditional** soundness）
  - Theorem 4.5（投影终止 O(N·|𝕋|·k)）
  - Theorem 4.6（多模块收敛 O(M·N·|𝕋|)）
  - Theorem 4.7（**conditional** order independence）
- §4.6 R1-R5 推导规则（descriptive，非 derivation rules）
- §4.7 Algorithm 1 multi-module fixed-point
- 复杂度 bound 都明确
- Soundness / Order-independence 显式标注 conditional

**关键缺陷**：

1. **Theorem 4.4 soundness 只是 preservation 的安全近似 argument，没有 progress** —— 完整 PL soundness = progress（well-typed terms 不会 stuck）+ preservation（reduction 保持 type）。当前只 sketch 了 preservation。POPL / OOPSLA reviewer 会立即指出。
2. **Theorem 4.6 outer-iteration bound 论证不严格** —— proof sketch 说"outer iterations bounded by `|𝕋|` because at least one Genericable must strictly advance per outer iteration"。但单一外循环可能让多个 Genericable 同时变化，bound 实际可能是 `O(M·N·|𝕋|)` outer iterations。需要重证或重述。
3. **§4.6 R1-R5 是 descriptive，不是 formal derivation rules** —— 例如 R1 "Lambda — initialise parameter Genericables" 不是 `Γ ⊢ x->body : (τ_p → τ_r)` 形式的 derivation。完整的 typing judgement system 还未给出。

**判定**：CCF-B 充分，CCF-A 顶会需要补 progress + 完整 derivation rules + Theorem 4.6 重证。

### 2.3 Principle 3 — future `this` (§5) — ⚠️ static preservation 而非 runtime subject reduction

**已做**：
- T-ThisExtend 完整 derivation rule
- ⊕ 算子代数性质（width preservation + narrowing covariance）
- Theorem 5.1（pointwise type preservation）+ proof sketch
- Corollary 5.2（chain-wide preservation by induction on `k`）+ proof

**关键缺陷**：

1. **Theorem 5.1 是 static type preservation，不是 runtime subject reduction** —— 证明的是"GCP 推导出的链路返回类型不退化"，但未证明"运行时实际返回值类型仍是 `τ_recv` 的子类型"。完整 PL 论文 conventionally 期望两者都证。
2. **T-ThisExtend 是孤立规则** —— `Γ ⊢ this : This(τ_recv, τ_def)` 这个前提没有给出 `Γ` 怎么 derive 这个判断。通常需要 T-MethodEntry 引入 `This(τ_recv, τ_def)` decorator。完整的 typing judgement system 当前没有 enumerated。
3. **⊕ 算子的三种情形（默认 / override / overload）只是描述性的** —— 没有正式形式化各自的 derivation rule。

**判定**：CCF-B 充分，CCF-A 顶会需要补 runtime subject reduction + 完整 typing system + ⊕ 三种情形的 formal rules。

---

## 3. CCF-B vs CCF-A Venue 评估矩阵

| Venue 档次 | 例子 | 当前形式化是否达标 | 推荐顺序 |
|---|---|---|---|
| CCF-B 顶会 / 期刊 | ECOOP 2027, ESOP 2027, APLAS 2026, ICFP Industry, Onward!, 软件学报 | ✅ **达标**，小修即可投 | — |
| CCF-A workshop / industry | OOPSLA Onward! Papers, PLDI Industry | ✅ **达标** | — |
| **CCF-A 期刊（rolling）** | **TOPLAS**, JFP | ⚠️ **接近达标，预期 major revision**——TOPLAS 历史上接受 paper-length proofs，但 reviewer 大概率要求补 progress + 完整 typing system | 🥇 **优先 1** |
| **CCF-A round-based 顶会** | POPL, OOPSLA Research, PLDI Research | ❌ **不达标**——大概率第一轮 reject，缺失 progress + mechanized + 完整 typing system + Theorem 4.6 重证 | 不推荐当前投 |

---

## 4. 冲 CCF-A 顶会需要补的 4 个 Gap

| Gap | 工作量 | 描述 | 影响章节 |
|---|---|---|---|
| **G1. 完整 typing judgement system** | ~3 页 + 数周工作 | T-Lambda / T-App / T-Let / T-Match / T-Field / T-MethodCall / T-MethodEntry 全列；T-ThisExtend 不能孤立；§4.6 R1-R5 改写为 formal derivation rules | §4.6 + 新增 §5.x |
| **G2. Operational semantics + Progress** | ~2 页 + 数周 | 给出 `e ⇓ v` 评价规则；证明 Progress lemma（well-typed terms 不 stuck） | 新增章节，可能放 §4.8 之前 |
| **G3. Runtime subject reduction** | ~2 页 + 数周 | 证明 `if e : τ and e → e', then e' : τ`——这是与 Theorem 5.1 不同的 runtime 性质；同时 Theorem 4.4 soundness 也要补 runtime progress + preservation 的形式陈述 | §5 + §4.8 同时 |
| **G4. Mechanized proofs** | ~2-3 个月 | Coq / Lean / Isabelle 形式化 OEM preorder、GCP convergence、future `this` preservation；POPL 现在很多论文都有，不是硬性要求但越来越是 expectation | Appendix A 之外加 supplementary |

补完 G1+G2+G3：~7 页扩展，主文 28-30 → ~35-38 页（TOPLAS 适配；OOPSLA 需挤压到 supplementary）
补完 G4：另加 ~数月 mechanization 工作；获得 PL 顶会 reviewer 偏好

---

## 5. 推荐投稿路线

按 risk-adjusted expected value 排序：

### 路线 A：保守路线（CCF-B + CCF-A 期刊，2026 Q4 投出）

1. **现在做（~2 周）**：polish v0.2 → v1.0；迁移 Appendix A 证明；整理 refs.bib（~50 个 citation 占位符）；arXiv 提交
2. **2026 Q4 投 TOPLAS（CCF-A 期刊 rolling）** —— major revision 期望，按 reviewer 反馈再决定补 G1-G4 哪几项
3. **TOPLAS 卡住**：转投 ESOP 2027（CCF-B 顶会，~17 页）—— 当前形式化达标，可能小压缩
4. **ESOP 卡住**：APLAS 2026（CCF-B 区域顶会）

**预期**：中稿概率 70-80%；最终落点至少 CCF-B 顶会一篇，运气好 CCF-A 期刊一篇。

### 路线 B：积极路线（冲 CCF-A round-based 顶会，2027 Q1 投出）

1. **2026 Q3-Q4（~3 个月）**：补 G1+G2+G3 三个 gap，~7 页扩展
2. **2026 Q4-2027 Q1**：尝试 G4 mechanized proofs（关键定理）
3. **2027 Q1 投 OOPSLA 2027 R1**：CCF-A 顶会
4. **OOPSLA reject**：转 PLDI 2027（CCF-A 顶会）

**预期**：中稿概率 30-40%（PL 顶会基础接受率）；最终落点不确定，可能 CCF-A 顶会但也可能落到 CCF-B 顶会路线 A 的同档。

**Risk**：3 个月补 gap 投入后若被 reject，VirtualSet 兄弟论文 + Outline tech report 的进度都会被延后；DLI 论文的"关键路径"地位会变成"卡其他人"的因素。

---

## 6. 当前卖点维度分析

DLI 论文 v0.2 的四个评估维度：

| 维度 | 当前水平 | 评价 |
|---|---|---|
| 形式化深度 | CCF-B 级（不是 CCF-A 级） | 9 个 theorem + 2 prop + 1 lemma + proof sketches；缺 progress + mechanized |
| 新颖性 | 中等高 | OEM 双向委托 / 四维约束 / future `this` zero-anticipation 都有新意；但每个独立看不是 paradigm-shifting |
| 应用 evidence | 零（按 r2 校准已剥离） | 不再是卖点（应用 deferred to companion papers） |
| paradigm-level claim | 高 | P1/P2/P3 substrate-requirements 是新 framing；reviewer #2 W4 已根治 |

**关键观察**：PL 顶会通常需要在**至少一个维度**做到 SOTA。当前 DLI 在四个维度都是"扎实但不顶尖"——这是 CCF-B 顶会 + CCF-A 期刊的 profile，不是 CCF-A round-based 顶会的 profile。

**如果要冲 CCF-A 顶会，最有性价比的发力点**：
- 形式化深度（补 G1-G4）—— 直接提升一个维度到 SOTA
- 应用 evidence（重新引入 substantial 应用）—— 但会与 split-decision 冲突；不推荐
- 新颖性 paradigm 升级 —— 工作量大，效果不确定

---

## 7. 建议（给后续会话）

1. **接受 DLI 论文是 CCF-B + CCF-A 期刊水平的现实**，不冲 round-based PL 顶会
2. **优先完成 Appendix A 迁移 + refs.bib 整理 → v1.0**，~2 周完成
3. **2026 Q4 投 TOPLAS** —— rolling 投稿无 deadline 压力，赌一把 CCF-A 期刊
4. **TOPLAS reviewer 反馈是 actionable 决策点**：
   - 如果说"补 progress / typing system 就接受"——花 1-2 个月补 G1+G2+G3，重新提交
   - 如果直接 reject——无损转投 ESOP 2027（CCF-B 顶会）
5. **Mechanized proofs (G4) 永远作为 future work**——除非有 substantial 改观，否则不投入 2-3 个月

---

## 8. 决策日志

| 日期 | 作者 | 变更 |
|------|------|------|
| 2026-05-29 | papers/dli session × 作者 | 初稿。完成 v0.2 主文后，对三原理形式化质量做真实审视；判定 CCF-B + CCF-A 期刊水平；列出冲 CCF-A 顶会需要补的 4 个 gap；推荐保守路线 A（TOPLAS → ESOP → APLAS）。 |
| 2026-07-17 | papers/gcp session × 作者 | **Adopt Path A (TOPLAS)**; defer Path B. Start G1–G3 *before* submit (not only on revision), extracting from `github/gcp` Inferencer/Interpreter. Working files: `PATH-A-TOPLAS.md`, `g1-outline0-typing.md`, `appendix-b.md`. G4 mechanization still out of scope. |
| 2026-07-17 | papers/gcp session × 作者 | **Formal SSOT** [`FORMAL-CORE.md`](FORMAL-CORE.md): layered L0/L1/L2; new L2 theorems numbered P/T/T-this/C (no collision with 4.x). Inserted §4.6.1, §4.8.1, §5 T-this into main text. Next: App B proofs in order P→T→T-this→C. |
