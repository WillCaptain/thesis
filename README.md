# 博士学位论文：基于 Outline 语言的本体世界统一建模、查询与受控执行方法研究

本仓库存放上海交通大学博士学位论文《基于 Outline 语言的本体世界统一建模、查询与受控执行方法研究》的完整 Markdown 源码、矢量图素材、BibTeX 参考文献与可复现实验工程。所有章节均使用 Pandoc `[@key]` 风格引用记号，与 `refs/refs.bib`（共 81 条文献）一一对应。

论文围绕**本体治理型 AI 语义与执行平面（Ontology-Governed AI Semantic & Execution Plane, OG-ASEP）**展开，研究如何以单一语言和类型空间连接结构化业务世界、非结构化混合向量知识库、多跳集合查询、受控状态改变、探索流程固化与版本演化：

- **GCP**（`arXiv:2607.19693v4`）提供 Outline 的 OEM 结构匹配、四维约束传播和接收者类型保持，作为已发表语言类型基础（`Published`）；
- **VirtualSet（QRC）**（*Data & Knowledge Engineering* 修订稿 `2026-11-22.r32`）提供接收者保持惰性集合代数、平面关系双路径执行与求值后查询—行动能力连续性（`QRC`）基础，并在本文中向前后两端扩展为包含原生 `Vector`/`~embed`、`filter-before-top-k` `nearest`、PostgreSQL `pgvector` 单 SQL 下推、50 实体企业自然语言查询与双模多跳本体检索的混合查询中间层；
- **Entitir** 承载统一世界解释、lowering 前算子级授权监视器（`AuthorizationMonitor`）、逐条原文字符跨度核验（`ontology_rag_verify`）、主体绑定行动恢复、`Crystallize` 参数化流程固化算子以及使用点感知发布门与知识库代次原子发布（`active_generation`），构成博士论文综合方法与系统实证的核心对象。

> **编辑与归档边界**：`papers/` 全目录为严格只读的历史发表/投稿材料。论文装订正文由中英文摘要、`chapters/01..10`、`refs/refs.bib`、`appendix/A..D`、`acknowledgement.md` 与 `publications.md` 组成；`internal/` 与 `experiments/` 不进入装订链。

---

## 全局目录结构

```text
thesis/
├── README.md                          ← 本说明文件
├── abstract-zh.md                     ← 中文摘要（含 OG-ASEP 方法与七大轨道实证结论）
├── abstract-en.md                     ← 英文摘要（English Abstract）
├── chapters/
│   ├── 01-introduction.md             ← 第 1 章 绪论（含表 1-1 与图 1-1）
│   ├── 02-related-work.md             ← 第 2 章 相关工作与问题定位（含表 2-1）
│   ├── 03-outline-oem.md              ← 第 3 章 Outline 与可执行本体世界统一语义（含图 3-1）
│   ├── 04-gcp.md                      ← 第 4 章 GCP 类型与约束基础（含图 4-1）
│   ├── 05-ontology-persistence.md     ← 第 5 章 本体模式、关系与混合持久化解释
│   ├── 06-virtualset-query.md         ← 第 6 章 VirtualSet 混合查询与前置授权（含图 6-1）
│   ├── 07-controlled-decisions.md     ← 第 7 章 受控行动、决策与流程固化（含图 7-1）
│   ├── 08-world-evolution.md          ← 第 8 章 世界编译、代次发布与演化（含图 8-1）
│   ├── 09-experiments.md              ← 第 9 章 已有证据、实验设计与实证评估（含表 9-1..9-10 与图 9-1..9-2）
│   └── 10-conclusion.md               ← 第 10 章 总结与展望
├── appendix/
│   ├── A-proofs.md                    ← 附录 A 核心定理与边界命题证明
│   ├── B-grammar.md                   ← 附录 B Outline 文法（EBNF）
│   ├── C-virtualset-cases.md          ← 附录 C VirtualSet 案例代码与运行轨迹
│   └── D-reproducibility.md           ← 附录 D 实验复现规范与冻结证据归档清单
├── figures/                           ← 全书 8 张 UTF-8 SVG 学术矢量图（第 1/3/4/6/7/8/9 章）
├── refs/
│   └── refs.bib                       ← BibTeX 参考文献库（81 条，零缺失引用）
├── experiments/
│   ├── OG-ASEP-EXPERIMENT-DESIGN-20261123.md
│   └── og-asep-20261123/              ← 博士论文正式实验 Maven 线束、图表生成脚本与冻结 results/
├── internal/                          ← 不装订：主张—证据账本与过程管理记录
├── acknowledgement.md                 ← 致谢（个人姓名占位待填）
├── publications.md                    ← 攻读博士学位期间学术成果（正式证明字段待填）
└── papers/                            ← 严格只读参考材料（禁止修改）
```

---

## 全书体量与图表资产一览（当前冻结状态）

| 文件 | 行数 | 字符数 | 核心内容状态 |
|---|---:|---:|---|
| `abstract-zh.md` | 14 | 3,151 | 中文摘要（含确定性与真实异构大模型闭环实证数据） |
| `abstract-en.md` | 14 | 7,488 | 英文摘要（English Abstract） |
| `chapters/01-introduction.md` | 182 | 10,420 | OG-ASEP 背景、技术路线总图（图 1-1）与贡献归属（表 1-1） |
| `chapters/02-related-work.md` | 163 | 9,901 | 语义层、NL2SQL、多跳 GraphRAG、访问控制与五维定位（表 2-1） |
| `chapters/03-outline-oem.md` | 382 | 12,673 | OG-ASEP 五组件架构（图 3-1）、定义 3.1–3.4 与四项跨层不变式 |
| `chapters/04-gcp.md` | 338 | 10,114 | GCP v4 OEM、四维约束（图 4-1）、定义 4.1–4.3 与接收者保持 |
| `chapters/05-ontology-persistence.md` | 285 | 11,169 | 定义 5.1–5.3、精简脊柱准则 5.1 与混合向量持久化（表 5-1..5-2） |
| `chapters/06-virtualset-query.md` | 233 | 10,804 | 混合查询、三路下推（图 6-1）、不变式 6.1 与算子授权（定义 6.1–6.2） |
| `chapters/07-controlled-decisions.md` | 420 | 15,125 | 双边界治理、双闭环架构（图 7-1）、原文核验与 `Crystallize`（定义 7.1–7.3） |
| `chapters/08-world-evolution.md` | 257 | 10,912 | 使用点冲击重检、多阶段发布门与代次原子切换（图 8-1，定义 8.1–8.3） |
| `chapters/09-experiments.md` | 388 | 36,396 | 确定性与真实大模型闭环实验评估（表 9-1..9-10，图 9-1..9-2，`M-NOTE-1..4`） |
| `chapters/10-conclusion.md` | 94 | 7,411 | 研究总结、RQ1–RQ5 + C5 定量回答、局限与展望 |
| `appendix/A-proofs.md` | 530 | 20,618 | 核心定理纸笔证明与跨层边界反例命题（A.1–A.19） |
| `appendix/B-grammar.md` | 251 | 10,826 | Outline EBNF 与文法—转换器映射 |
| `appendix/C-virtualset-cases.md` | 522 | 21,278 | VirtualSet 案例、Agent 交互与决策轨迹 |
| `appendix/D-reproducibility.md` | 117 | 7,053 | `og-asep-20261123` 一键复现命令与冻结归档清单 |
| `refs/refs.bib` | 922 | 34,518 | 81 条 BibTeX 文献（全书引用键 100% 匹配） |

装订正文与附录 Markdown 源经过提纯精炼后合计 **205,342 字符**（纯中文汉字约 **6.45 万字**，含 **26 个编号形式化定义/不变式/性质块** 与 **20 张连续编号学术表**，折合上交大博士论文排版版面约 **11.5–13 万版面字**），配套 **8 张 SVG 学术矢量图**：

1. `figures/01-1-problem-and-thesis-roadmap.svg`（图 1-1：异构多表示栈的跨层漂移挑战与论文技术路线）
2. `figures/03-1-og-asep-five-component-architecture.svg`（图 3-1：OG-ASEP 五组件架构）
3. `figures/04-1-gcp-four-dimensional-constraint.svg`（图 4-1：GCP 四维约束模型）
4. `figures/06-1-virtualset-hybrid-lowering-pipeline.svg`（图 6-1：VirtualSet 混合编译与前置授权三路下推流水线）
5. `figures/07-1-simulated-real-world-closed-loop.svg`（图 7-1：模拟本体世界与真实世界双闭环架构）
6. `figures/08-1-world-evolution-and-atomic-generation-gate.svg`（图 8-1：世界演化使用点发布门与知识库代次原子切换）
7. `figures/09-1-ontorag-multihop-sota-and-tree-trap.svg`（图 9-1：`MultiHop-RAG` 与 `MuSiQue` 检索/问答突破及纯树垄断陷阱）
8. `figures/09-2-scalability-and-governance-comparison.svg`（图 9-2：四基线越权治理对比与 `pgvector`/多跳 SQL 扩展曲线）

---

## Pandoc 导出指令

```bash
# 1. 导出 Word 初稿（本机 pandoc 可直接运行，供审阅批注）
pandoc \
  --from markdown \
  --to docx \
  --bibliography=refs/refs.bib \
  --citeproc \
  --resource-path=.:chapters:figures \
  --toc --toc-depth=3 \
  abstract-zh.md abstract-en.md \
  chapters/01-introduction.md \
  chapters/02-related-work.md \
  chapters/03-outline-oem.md \
  chapters/04-gcp.md \
  chapters/05-ontology-persistence.md \
  chapters/06-virtualset-query.md \
  chapters/07-controlled-decisions.md \
  chapters/08-world-evolution.md \
  chapters/09-experiments.md \
  chapters/10-conclusion.md \
  appendix/A-proofs.md \
  appendix/B-grammar.md \
  appendix/C-virtualset-cases.md \
  appendix/D-reproducibility.md \
  acknowledgement.md \
  publications.md \
  -o thesis-draft.docx

# 2. 导出上交大标准 PDF（需安装 XeLaTeX 并放置 sjtu-thesis.tex 与国标 CSL）
pandoc \
  --from markdown+yaml_metadata_block \
  --to latex \
  --pdf-engine=xelatex \
  --bibliography=refs/refs.bib \
  --citeproc \
  --csl=chinese-gb7714-2015-numeric.csl \
  --template=sjtu-thesis.tex \
  --resource-path=.:chapters:figures \
  --toc --toc-depth=3 \
  abstract-zh.md abstract-en.md chapters/*.md appendix/*.md \
  acknowledgement.md publications.md \
  -o thesis.pdf
```

---

## 最终提交前核对清单

- [x] 完成 OG-ASEP 十章正文、四篇附录与中英文摘要的理论、系统与实验口径统一；
- [x] 完成 `Track E1–E6` 与 `Track E2-D`（`MultiHop-RAG` 2,255 题 + `MuSiQue` 1,000 题）冻结实验与附录 D 对齐；
- [x] 补齐第 1、3、4、6、7、8、9 章全部 8 张核心 SVG 矢量图并通过 XML 与路径校验；
- [x] 全文 81 条 BibTeX 文献键零缺失校验通过；
- [ ] 将 `acknowledgement.md` 中 `[…]` 占位符替换为真实导师、评委、合作方与家人姓名；
- [ ] 将 `publications.md` 按正式发表/录用/在投证明与软著证书原件填写完整；
- [ ] 接入上海交通大学 `SJTUThesis` LaTeX 模板（含封面、原创性声明与授权书）编译盲审/归档 PDF。
