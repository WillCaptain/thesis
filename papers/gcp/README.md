# Paper: Generic Constraints Projection (GCP)

> **Status**: local Path A + §8 TypeEvalPy eval; arXiv [`2607.19693`](https://arxiv.org/abs/2607.19693) (v2 still theory-only — replace pending)
> **Created**: 2026-05-29
> **Submit**: [`SUBMISSION.md`](SUBMISSION.md) · bundle [`gcp-overleaf.zip`](gcp-overleaf.zip) · SOTA handoff [`HIT-SOTA-HANDOFF.md`](HIT-SOTA-HANDOFF.md)
> **Spec source**: [`../legacy/meta/split-decision.md`](../legacy/meta/split-decision.md) §1 + §3 + §6 + §10

## 这是什么

This directory retains its historical `dli/` path, but the manuscript does **not** introduce DLI as a paper-level term. It is the GCP paper: a self-contained PL manuscript extracted from doctoral chapters 3–4 and Appendix A.

**GCP framework self-contained**：

- **GCP core** — four-dimensional constraints, projection, and fixed-point inference; Theorems 4.1–4.7
- **OEM** (Outline Equational Matching) — GCP's structural compatibility relation; Theorem 3.1 and Proposition 3.2
- **receiver-preserving `this`** — GCP's fluent-chain projection extension; Theorem 5.1 and Corollary 5.2

**P1/P2/P3 substrate-requirements analysis appears here first**, as an analysis of the Outline instantiation of GCP, not as a separate framework claim.

**应用层只 sketch**：VirtualSet × NL2SQL 1-2 段 + Python AOT 1-2 段，详细内容回到各自的应用论文，避免本论文体量失控。

## Source materials

主要从博士论文抽取：

| 博论位置 | 内容 | GCP 论文章节 |
|---|---|---|
| `thesis/chapters/03-outline-oem.md` | Outline carrier + OEM | §3 OEM |
| `thesis/chapters/04-gcp.md` | GCP 四维约束 + 7 大定理 + receiver-preserving this 类型规则 | §4 GCP + §5 receiver-preserving `this` |
| `thesis/appendix/A-proofs.md` | 7 大定理 + 2 命题 + 1 推论的完整证明 | Appendix A（直接迁移） |

工作量集中在：(a) 英文化；(b) intro / related 重新框定 framing（P1/P2/P3 paradigm）；(c) 应用层压缩到 sketch；(d) 补 reviewer #2 W7 要求的 `can_chain` 可计算性 / 复杂度引理（如附录 A 现有材料不足）。

## 目标 venue

**Path A adopted 2026-07-17 → TOPLAS (SCI / CCF-A journal).** Path B (POPL/PLDI/OOPSLA Research) deferred. See [`PATH-A-TOPLAS.md`](PATH-A-TOPLAS.md).

G1–G3 formalisation is extracted from the real `github/gcp` module (Inferencer → typing rules; Interpreter → opsem), not invented from scratch.

## 关键路径

The GCP paper is the series' theory reference. VirtualSet should cite its immutable arXiv version once available.

## 工作产出（2026-05-29 启动日）

- ✅ [`OUTLINE.md`](OUTLINE.md) — GCP-centric outline + 9 sections + appendix + length estimate + drafting order
- ✅ [`SOURCES.md`](SOURCES.md) — 章节级素材源映射表（70% 整合迁移 + 20% 改造 + 10% 新写）
- ✅ [`00-abstract.md`](00-abstract.md) — 第一版 abstract 草稿（v0.1, ~290 词）+ title 备选 + keywords + CCS
- ✅ [`01-intro.md`](01-intro.md) — §1 Introduction v0.1（~1700 词 / ~3 TOSEM 页，含 C1-C4 contributions + §1.3 What we claim/do not claim + §1.4 organization）
- ✅ [`02-background.md`](02-background.md) — §2 Background v0.1（~1500 词 / ~2.5-3 TOSEM 页，Outline carrier + type syntax + type lattice + scope clarification）
- ✅ [`03-oem.md`](03-oem.md) — §3 GCP structural compatibility mechanism
- ✅ [`04-gcp.md`](04-gcp.md) — §4 GCP core (authoritative docx semantics)
- ✅ [`05-receiver-preserving-this.md`](05-receiver-preserving-this.md) — §5 GCP fluent-chain projection extension
- ✅ [`06-paradigm.md`](06-paradigm.md) — §6 P1/P2/P3 analysis of the Outline instantiation
- ✅ [`07-applications.md`](07-applications.md) — §7 Outline/VirtualSet and Python realizations (pointers only; no empirical or architectural claims)
- ✅ [`08-related.md`](08-related.md) — §8 Related Work v0.1（~1500 词 / ~3 TOSEM 页，6 节：classical inference + gradual typing + structural subtyping + demand-driven + self-type/F-bound 系列 + LLM × 类型守护代码生成）
- ✅ [`09-conclusion.md`](09-conclusion.md) — §9 Discussion + Conclusion v0.1（~1000 词 / ~2 TOSEM 页，5 条 limitations + 5 个 future work + 结论）
- ⚠️ **Theory-source note**：`legacy/GCP-软件学报.docx` 仍是 declaration domain、ERROR 处理及相关实现细节的来源；`hasToBe` 的 meet 语义、稳定定义模板与新鲜投影会话以本文 §4 和 `SOURCES.md` 协调表为准，不采用 docx §3.3 的旧 interval formulation。Appendix A 已按当前语义重证。

## 关键素材源（其他位置）

- `github/gcp/docs/paper/gcp-paper.md` (845 行英文) — **closest English source for the GCP paper**
- `github/gcp/docs/paper/gcp-软件学报.md` (1903 行中文) — GCP + Python AOT 整合中文版
- `thesis/chapters/03-outline-oem.md` + `04-gcp.md` + `appendix/A-proofs.md` — 博士论文最新 framing 版本
- `../legacy/03-virtualset-design.md` — P1/P2/P3 论证素材（**需要去循环化重写**）

## 状态

- [x] OUTLINE 草案
- [x] SOURCES 映射表
- [x] Abstract v0.1
- [x] **GCP-centric framing adopted** — do not introduce DLI as a paper-level term; OEM and receiver-preserving `this` are GCP mechanisms
- [x] §1 Introduction v0.1
- [x] §2 Background: Outline language v0.1
- [x] §3 OEM: GCP structural compatibility mechanism
- [x] §4 Generic Constraints Projection
- [x] §5 receiver-preserving `this`: GCP projection extension
- [x] §6 P1/P2/P3 substrate-requirements paradigm v0.1
- [x] §7 Applications (sketched) v0.1
- [x] §8 Related Work v0.1
- [x] §9 Discussion + Conclusion v0.1
- [x] **主文 v0.1 全部完成（2026-05-29）**
- [x] **2026-05-29 r2 framing 校准**：去除与软件学报投稿稿件 + VirtualSet 兄弟论文的 contribution 重叠风险（5 个 patch：abstract / intro C4 / §1.3 / §7 重写 / §9 / SOURCES.md application-content boundary）
- [x] **主文 v0.2 完整（~16 600 词 / ~28-30 TOSEM 页）**
- [x] **2026-05-29 真实形式化质量评估** → [`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md)：判定 CCF-B + CCF-A 期刊水平；推荐保守路线 A（TOPLAS → ESOP → APLAS），不冲 CCF-A round-based 顶会
- [x] **2026-05-29 独立 session handoff prompt** → [`DLI-SESSION-HANDOFF.md`](DLI-SESSION-HANDOFF.md)：独立 polish + Appendix A 迁移 + refs.bib + arXiv 投稿 session 的完整启动指令（预计 2-3 周）
- [x] **Appendix A: Proofs（迁移 + 英文化 + docx cross-check + 重证/重述）完成（2026-06-04）** → [`appendix-a.md`](appendix-a.md)（~6440 词；A.1–A.15 全覆盖）
  - A.1–A.2：类型格 + OEM 预序/开放扩展；**补 R8c（Option-Option）** 并在传递性证明 case 5d/5e 处理 Option-Option(-Option) 子情形（docx §3.5 第 8 条三子句对齐）
  - A.3 单调性 / A.5 局部收敛 / A.8 健全性：按稳定模板 + 新鲜投影会话语义重证（`hasToBe`/`definedToBe` 为 meet；ordinary call 不写回定义）；(B3) 参数情形显式 re-derive
  - A.9 多模块收敛：**重述** outer-iteration bound 为双度量（有效更新 O(N·|𝕋|) + 模块重评估 O(M·N·|𝕋|)）；改正主文 §4.8 "outer iterations bounded by |𝕋|" 的错误论证（已加 polish 备注）
  - A.13 `can_chain` 可计算性 + 复杂度 O((L+S)·|𝕋|)：**新写**（reviewer #2 W7）
  - A.14 GCPToSQL：按 application-content boundary **压缩为 pointer**，引用 companion VirtualSet 论文
- [x] **§3.2 主文最小补丁**：补 R8c（Option-Option），与 docx + appendix 自洽
- [x] **2026-07-14 VirtualSet interface contract** → [`VIRTUALSET-INTERFACE.md`](VIRTUALSET-INTERFACE.md)；§7.1 对齐 VirtualSet IS framing（typed ontology worlds + guarded decisions；无 empirical 数字）
- [x] **2026-07-14 GCP-centric reframing** — manuscript and outline place OEM/receiver-preserving `this` inside GCP; Outline/VirtualSet and Python annotation recovery are realizations
- [x] **Path A (TOPLAS) adopted** → [`PATH-A-TOPLAS.md`](PATH-A-TOPLAS.md); Path B deferred
- [x] **Formal SSOT (neat layers)** → [`FORMAL-CORE.md`](FORMAL-CORE.md) — L0 OEM / L1 inference / L2 Outline₀; Theorems P, T, T-this, C
- [x] **§4.6.1 + §4.8.1 + §5 T-this** inserted into main text (statements; proofs still in App B)
- [x] **G1 / App B working notes** → [`g1-outline0-typing.md`](g1-outline0-typing.md), [`appendix-b.md`](appendix-b.md)
- [x] **Appendix B proofs** of Theorems P → T → T-this → C ([`appendix-b.md`](appendix-b.md))
- [x] **v1.0 polish (pass 1)** — Status blocks removed from §§0–9; Thm 4.5/4.6 numbering confirmed; dual-metric 4.6 sketch already in place; C2/§1.3/§1.4 mention L2; abstract mentions Outline₀ safety
- [x] **refs.bib** — 45 cited keys; build assemble reports none missing
- [x] **LaTeX / Overleaf sync** — `python3 latex/build.py` OK (includes App B); `gcp-overleaf.zip` refreshed
- [x] **Companion placeholders** — `@virtualset-companion`, `@gcp-python-cgo` (arXiv forthcoming)
- [x] **Figures v1.0** — grayscale; fig-04 = `me.walk().talk().name`; captions aligned
- [x] **Path A finalize** — no Inferencer empirics section; see [`SUBMISSION.md`](SUBMISSION.md)
- [ ] arXiv 提交（author metadata + final PDF check） — see [`SUBMISSION.md`](SUBMISSION.md)
- [ ] TOPLAS 投稿 — after arXiv pin
