#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Deterministic UTF-8 SVG generator for OG-ASEP PhD dissertation figures (Ch. 3, 6, 8, 9)."""

import os
import xml.etree.ElementTree as ET

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
FIG_DIR = os.path.join(ROOT, "figures")

FIGURES = {
    "01-1-problem-and-thesis-roadmap.svg": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 980 470" font-family="'Source Han Serif SC','Noto Serif CJK SC','SimSun',serif">
  <defs>
    <marker id="r-arr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#245b8a"/></marker>
    <marker id="r-red" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#b91c1c"/></marker>
    <marker id="r-grn" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#2d7253"/></marker>
    <style>
      .t{font-size:17px;font-weight:700;fill:#1f2937}
      .s{font-size:11.5px;fill:#4b5563}
      .col-h{font-size:13.5px;font-weight:700}
      .box-h{font-size:12px;font-weight:700;fill:#1f2937}
      .box-p{font-size:10.5px;fill:#4b5563}
      .tag{font-size:10px;font-weight:700;fill:#ffffff}
    </style>
  </defs>
  <rect width="980" height="470" fill="#ffffff"/>
  <text x="490" y="26" text-anchor="middle" class="t">图 1-1　异构多表示栈的跨层语义漂移挑战与本论文研究技术路线</text>
  <text x="490" y="45" text-anchor="middle" class="s">以 GCP 接收者保持四维约束投影为统一内核，构建 OG-ASEP 平面并开展双主世界与双公开多跳基准实证闭环</text>

  <!-- Column 1: Problem Space -->
  <rect x="24" y="62" width="248" height="386" rx="10" fill="#fef2f2" stroke="#dc2626" stroke-width="1.5"/>
  <text x="148" y="85" text-anchor="middle" class="col-h" fill="#991b1b">一、异构栈跨层语义漂移挑战（第 1–2 章）</text>

  <rect x="38" y="100" width="220" height="58" rx="6" fill="#ffffff" stroke="#fca5a5"/>
  <text x="148" y="119" text-anchor="middle" class="box-h">1. 多权威源重复定义（Dup &gt; 0）</text>
  <text x="148" y="136" text-anchor="middle" class="box-p">DDL · ORM · Vector · Policy · Tool 各自演化</text>
  <text x="148" y="150" text-anchor="middle" class="box-p">变更引发静默空值与脏向量混存</text>

  <rect x="38" y="168" width="220" height="58" rx="6" fill="#ffffff" stroke="#fca5a5"/>
  <text x="148" y="187" text-anchor="middle" class="box-h">2. 关系—向量—多跳检索割裂</text>
  <text x="148" y="204" text-anchor="middle" class="box-p">后置过滤召回坍塌 · 纯树扩展垄断槽位</text>
  <text x="148" y="218" text-anchor="middle" class="box-p">OpenIE 索引期上万次大模型调用成本</text>

  <rect x="38" y="236" width="220" height="58" rx="6" fill="#ffffff" stroke="#fca5a5"/>
  <text x="148" y="255" text-anchor="middle" class="box-h">3. 算子授权与原文核验盲区</text>
  <text x="148" y="272" text-anchor="middle" class="box-p">RLS/SQL AST 难辨聚合与明细出口差异</text>
  <text x="148" y="286" text-anchor="middle" class="box-p">跨类同名漂移 · 行动挂起恢复撤权漏检</text>

  <rect x="38" y="304" width="220" height="58" rx="6" fill="#ffffff" stroke="#fca5a5"/>
  <text x="148" y="323" text-anchor="middle" class="box-h">4. 开放探索波动与演化失控</text>
  <text x="148" y="340" text-anchor="middle" class="box-p">重复诊断消耗在线 LLM · 粒度口径漂移</text>
  <text x="148" y="354" text-anchor="middle" class="box-p">T-Box 演进与模型升级破坏下游资产</text>

  <rect x="38" y="374" width="220" height="58" rx="6" fill="#fff1f2" stroke="#be123c" stroke-dasharray="4,3"/>
  <text x="148" y="396" text-anchor="middle" class="box-h" fill="#9f1239">核心科学问题</text>
  <text x="148" y="414" text-anchor="middle" class="box-p">如何在不替换底层引擎的前提下建立统一</text>
  <text x="148" y="427" text-anchor="middle" class="box-p">可推导、可授权、可演化的语言控制面？</text>

  <!-- Column 2: OG-ASEP Chapters 3-8 -->
  <rect x="302" y="62" width="356" height="386" rx="10" fill="#f0f7ff" stroke="#245b8a" stroke-width="1.8"/>
  <text x="480" y="85" text-anchor="middle" class="col-h" fill="#1e3a8a">二、OG-ASEP 理论与系统主线（第 3–8 章）</text>

  <rect x="318" y="100" width="324" height="52" rx="6" fill="#ffffff" stroke="#245b8a" stroke-width="1.4"/>
  <rect x="326" y="108" width="58" height="17" rx="8" fill="#245b8a"/><text x="355" y="120" text-anchor="middle" class="tag">第 3–4 章</text>
  <text x="512" y="120" text-anchor="middle" class="box-h">统一世界签名 Σ_W 与 GCP 约束基础</text>
  <text x="480" y="140" text-anchor="middle" class="box-p">OEM 预序 · 四维约束投影 · receiver-preserving this · 四项跨层不变式</text>

  <rect x="318" y="164" width="324" height="56" rx="6" fill="#ffffff" stroke="#245b8a" stroke-width="1.4"/>
  <rect x="326" y="172" width="58" height="17" rx="8" fill="#245b8a"/><text x="355" y="184" text-anchor="middle" class="tag">第 5 章</text>
  <text x="512" y="184" text-anchor="middle" class="box-h">混合本体持久化与 8 定义精简知识脊柱</text>
  <text x="480" y="204" text-anchor="middle" class="box-p">EntitySchema · Vector/~embed 指纹 · 横向边破除树垄断 · 容量 ≤ 10</text>

  <rect x="318" y="232" width="324" height="56" rx="6" fill="#ffffff" stroke="#245b8a" stroke-width="1.4"/>
  <rect x="326" y="240" width="58" height="17" rx="8" fill="#245b8a"/><text x="355" y="252" text-anchor="middle" class="tag">第 6 章</text>
  <text x="512" y="252" text-anchor="middle" class="box-h">VirtualSet 混合代数与前置算子授权</text>
  <text x="480" y="272" text-anchor="middle" class="box-p">SQLite / Stream / PG16 pgvector 下推 · filter-before-top-k · Req_S(e)</text>

  <rect x="318" y="300" width="324" height="62" rx="6" fill="#f2faf5" stroke="#2d7253" stroke-width="1.4"/>
  <rect x="326" y="308" width="58" height="17" rx="8" fill="#2d7253"/><text x="355" y="320" text-anchor="middle" class="tag">第 7 章</text>
  <text x="512" y="320" text-anchor="middle" class="box-h">双边界受控执行与探索轨迹固化（C5）</text>
  <text x="480" y="339" text-anchor="middle" class="box-p">Agent 写隔离 · 恢复 Principal 重检 · 原文跨度核验 · Crystallize 算子</text>
  <text x="480" y="354" text-anchor="middle" class="box-p">同构覆盖行动侧临时决策晋升与分析侧零 LLM 标准流程</text>

  <rect x="318" y="374" width="324" height="58" rx="6" fill="#fffaf3" stroke="#a65d20" stroke-width="1.4"/>
  <rect x="326" y="382" width="58" height="17" rx="8" fill="#a65d20"/><text x="355" y="394" text-anchor="middle" class="tag">第 8 章</text>
  <text x="512" y="394" text-anchor="middle" class="box-h">使用点演化门与向量代次原子发布</text>
  <text x="480" y="414" text-anchor="middle" class="box-p">三模块类型门 · 下游查询/固化流程 AST 重检 · active_generation 原子切换</text>

  <!-- Column 3: Empirical Evaluation -->
  <rect x="688" y="62" width="268" height="386" rx="10" fill="#f8fafc" stroke="#334155" stroke-width="1.6"/>
  <text x="822" y="85" text-anchor="middle" class="col-h" fill="#1e293b">三、冻结实证闭环（第 9–10 章）</text>

  <rect x="702" y="100" width="240" height="72" rx="6" fill="#ffffff" stroke="#64748b"/>
  <text x="822" y="118" text-anchor="middle" class="box-h">双主世界 + 双公开多跳基准</text>
  <text x="822" y="135" text-anchor="middle" class="box-p">· battery-forecast（50 实体 / 172.5k 行）</text>
  <text x="822" y="150" text-anchor="middle" class="box-p">· ontology-rag（原生 Vector / 8 定义脊柱）</text>
  <text x="822" y="165" text-anchor="middle" class="box-p">· MultiHop-RAG (2,255) + MuSiQue (1,000+120)</text>

  <rect x="702" y="182" width="240" height="190" rx="6" fill="#ffffff" stroke="#2d7253" stroke-width="1.4"/>
  <text x="822" y="201" text-anchor="middle" class="box-h" fill="#166534">多维冻结与真实 LLM 实证指标</text>
  <text x="712" y="221" class="box-p">· RQ1：Dup=0，漂移 0%，编译 98.74% / 99.71%</text>
  <text x="712" y="241" class="box-p">· RQ2：四路等价 100%；50 实体 NL 80/80 (100%)</text>
  <text x="712" y="261" class="box-p">· RQ2-D：0 索引 LLM 超 HippoRAG 2/SemFlow</text>
  <text x="712" y="279" class="box-p">  MultiHop QA 85.37% · MuSiQue R@5 82.22%</text>
  <text x="712" y="299" class="box-p">· RQ3：越权阻断 24/24 &amp; 提示注入拦截 22/22</text>
  <text x="712" y="319" class="box-p">· RQ4：检出 F1=1.0；门禁编译 100%；零混代</text>
  <text x="712" y="339" class="box-p">· RQ5：172k SQL 3.37ms；pgvector 4.59ms</text>
  <text x="712" y="359" class="box-p">· C5：真实探索剪枝 75%，0 LLM 复跑加速 62.7×</text>

  <rect x="702" y="382" width="240" height="50" rx="6" fill="#f1f5f9" stroke="#64748b"/>
  <text x="822" y="401" text-anchor="middle" class="box-h">形式化证明与完全可复现归档</text>
  <text x="822" y="419" text-anchor="middle" class="box-p">附录 A–D · 命题 A.15/17/19 诚实边界</text>

  <!-- Connectors -->
  <line x1="272" y1="255" x2="298" y2="255" stroke="#245b8a" stroke-width="2" marker-end="url(#r-arr)"/>
  <line x1="658" y1="255" x2="684" y2="255" stroke="#2d7253" stroke-width="2" marker-end="url(#r-grn)"/>
</svg>
""",
    "03-1-og-asep-five-component-architecture.svg": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 980 620" font-family="'Source Han Serif SC','Noto Serif CJK SC','SimSun',serif">
  <defs>
    <marker id="arr-b" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#245b8a"/></marker>
    <marker id="arr-g" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#2d7253"/></marker>
    <marker id="arr-o" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#a65d20"/></marker>
    <marker id="arr-p" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#6f5a8a"/></marker>
    <style>
      .title{font-size:18px;font-weight:700;fill:#1f2937}
      .sub{font-size:12px;fill:#4b5563}
      .band{font-size:14px;font-weight:700}
      .card-h{font-size:13px;font-weight:700;fill:#1f2937}
      .card-p{font-size:10.5px;fill:#4b5563}
      .badge{font-size:10px;font-weight:700;fill:#ffffff}
    </style>
  </defs>

  <rect width="980" height="620" fill="#ffffff"/>
  <text x="490" y="28" text-anchor="middle" class="title">图 3-1　本体治理型 AI 语义与执行平面（OG-ASEP）五组件架构</text>
  <text x="490" y="48" text-anchor="middle" class="sub">以单一 Outline 语言与 GCP 类型空间连接结构化业务世界、非结构化向量知识库与受控执行引擎</text>

  <!-- Band 1: Interaction and Intent Layer -->
  <rect x="30" y="66" width="920" height="84" rx="10" fill="#f8fafc" stroke="#94a3b8" stroke-width="1.4"/>
  <text x="48" y="88" class="band" fill="#334155">交互与意图层（Agents · Analysts · Signed Host）</text>

  <rect x="56" y="98" width="250" height="40" rx="6" fill="#ffffff" stroke="#64748b" stroke-width="1.4"/>
  <text x="181" y="116" text-anchor="middle" class="card-h">LLM 智能体动态查询与多跳探索</text>
  <text x="181" y="131" text-anchor="middle" class="card-p">生成类型化 VirtualSet 表达式（非裸 SQL）</text>

  <rect x="365" y="98" width="250" height="40" rx="6" fill="#ffffff" stroke="#64748b" stroke-width="1.4"/>
  <text x="490" y="116" text-anchor="middle" class="card-h">人机协同消歧与审批（HITL）</text>
  <text x="490" y="131" text-anchor="middle" class="card-p">实体粒度锁定 · 高风险 Action 确认/拒绝</text>

  <rect x="674" y="98" width="250" height="40" rx="6" fill="#ffffff" stroke="#64748b" stroke-width="1.4"/>
  <text x="799" y="116" text-anchor="middle" class="card-h">签名宿主调用（Signed Host）</text>
  <text x="799" y="131" text-anchor="middle" class="card-p">Principal 身份凭证 · RSA/HMAC 防重放</text>

  <!-- Band 2: OG-ASEP Unified Control Plane -->
  <rect x="30" y="176" width="920" height="288" rx="12" fill="#f0f7ff" stroke="#245b8a" stroke-width="2"/>
  <text x="48" y="201" class="band" fill="#245b8a">OG-ASEP 统一语义与治理控制平面 P_OG-ASEP = ⟨Σ_W, V_rel+vec, G_auth+prov, C_explore→routine, E_evo⟩</text>

  <!-- Component 1: Sigma_W -->
  <rect x="48" y="218" width="278" height="110" rx="8" fill="#ffffff" stroke="#245b8a" stroke-width="1.8"/>
  <rect x="58" y="227" width="84" height="18" rx="9" fill="#245b8a"/>
  <text x="100" y="240" text-anchor="middle" class="badge">1. Σ_W 签名</text>
  <text x="226" y="240" text-anchor="middle" class="card-h">统一 T-Box 与活数据画像</text>
  <text x="187" y="262" text-anchor="middle" class="card-p">· 结构化实体/标量 + 原生 Vector / ~embed</text>
  <text x="187" y="280" text-anchor="middle" class="card-p">· 层级包含边 + 横向语义关联边（Link）</text>
  <text x="187" y="298" text-anchor="middle" class="card-p">· AnalysisProfile 分布与非空守卫元数据</text>
  <text x="187" y="316" text-anchor="middle" class="card-p">· 容量策略约束（单实体核心属性 ≤ 10）</text>

  <!-- Component 2: V_rel+vec -->
  <rect x="351" y="218" width="278" height="110" rx="8" fill="#ffffff" stroke="#245b8a" stroke-width="1.8"/>
  <rect x="361" y="227" width="96" height="18" rx="9" fill="#245b8a"/>
  <text x="409" y="240" text-anchor="middle" class="badge">2. V_rel+vec 代数</text>
  <text x="546" y="240" text-anchor="middle" class="card-h">混合查询代数与类型门</text>
  <text x="490" y="262" text-anchor="middle" class="card-p">· GCP OEM + 四维约束 + receiver 保持</text>
  <text x="490" y="280" text-anchor="middle" class="card-p">· filter / map / edge / group_by / aggregate</text>
  <text x="490" y="298" text-anchor="middle" class="card-p">· 原生 nearest 与 filter-before-top-k 不变式</text>
  <text x="490" y="316" text-anchor="middle" class="card-p">· I/O 前 100% 拦截结构与接收者错误</text>

  <!-- Component 3: G_auth+prov -->
  <rect x="654" y="218" width="278" height="110" rx="8" fill="#f2faf5" stroke="#2d7253" stroke-width="1.8"/>
  <rect x="664" y="227" width="98" height="18" rx="9" fill="#2d7253"/>
  <text x="713" y="240" text-anchor="middle" class="badge">3. G_auth+prov</text>
  <text x="846" y="240" text-anchor="middle" class="card-h">读写双边界治理与核验</text>
  <text x="793" y="262" text-anchor="middle" class="card-p">· 读侧：字段/边/算子/出口 AuthorizationMonitor</text>
  <text x="793" y="280" text-anchor="middle" class="card-p">· 核验：ontology_rag_verify 字符跨度门禁</text>
  <text x="793" y="298" text-anchor="middle" class="card-p">· 写侧：禁止 Agent 直写 · 审批零副作用</text>
  <text x="793" y="316" text-anchor="middle" class="card-p">· 恢复：resumeAction(Principal) 撤权重检</text>

  <!-- Component 4: C_explore->routine -->
  <rect x="140" y="352" width="330" height="94" rx="8" fill="#fbf7ff" stroke="#6f5a8a" stroke-width="1.8"/>
  <rect x="152" y="361" width="128" height="18" rx="9" fill="#6f5a8a"/>
  <text x="216" y="374" text-anchor="middle" class="badge">4. C_explore→routine</text>
  <text x="374" y="374" text-anchor="middle" class="card-h">探索到流程固化（C5）</text>
  <text x="305" y="396" text-anchor="middle" class="card-p">· Crystallize 算子剪枝失败/冗余探查步（压缩 61.5%）</text>
  <text x="305" y="414" text-anchor="middle" class="card-p">· 绑定 HITL 粒度参数 + NON_EMPTY 前置断言</text>
  <text x="305" y="432" text-anchor="middle" class="card-p">· 跨批次新数据零 LLM（N_LLM = 0）确定性复跑</text>

  <!-- Component 5: E_evo -->
  <rect x="510" y="352" width="330" height="94" rx="8" fill="#fff9f0" stroke="#a65d20" stroke-width="1.8"/>
  <rect x="522" y="361" width="90" height="18" rx="9" fill="#a65d20"/>
  <text x="567" y="374" text-anchor="middle" class="badge">5. E_evo 演化</text>
  <text x="724" y="374" text-anchor="middle" class="card-h">编译门禁与代次原子发布</text>
  <text x="675" y="396" text-anchor="middle" class="card-p">· 三模块分段推导 + 查询/固化流程使用点重检</text>
  <text x="675" y="414" text-anchor="middle" class="card-p">· SHA-256 模型指纹 + active_generation 原子切换</text>
  <text x="675" y="432" text-anchor="middle" class="card-p">· 任一门禁故障保持原生产版本（0 脏向量混存）</text>

  <!-- Internal arrows -->
  <line x1="326" y1="273" x2="351" y2="273" stroke="#245b8a" stroke-width="1.8" marker-end="url(#arr-b)"/>
  <line x1="629" y1="273" x2="654" y2="273" stroke="#2d7253" stroke-width="1.8" marker-end="url(#arr-g)"/>
  <line x1="470" y1="399" x2="510" y2="399" stroke="#6f5a8a" stroke-width="1.8" marker-end="url(#arr-p)"/>
  <path d="M490 328 L340 352" fill="none" stroke="#6f5a8a" stroke-width="1.5" stroke-dasharray="4,3" marker-end="url(#arr-p)"/>
  <path d="M675 352 L535 328" fill="none" stroke="#a65d20" stroke-width="1.5" stroke-dasharray="4,3" marker-end="url(#arr-o)"/>

  <!-- Top-to-middle arrows -->
  <line x1="181" y1="138" x2="430" y2="218" stroke="#245b8a" stroke-width="1.6" marker-end="url(#arr-b)"/>
  <line x1="490" y1="138" x2="310" y2="352" stroke="#6f5a8a" stroke-width="1.5" stroke-dasharray="4,3" marker-end="url(#arr-p)"/>
  <line x1="799" y1="138" x2="793" y2="218" stroke="#2d7253" stroke-width="1.6" marker-end="url(#arr-g)"/>

  <!-- Band 3: Physical Storage and Execution Plane -->
  <rect x="30" y="492" width="920" height="106" rx="10" fill="#fffaf3" stroke="#c69a6b" stroke-width="1.6"/>
  <text x="48" y="515" class="band" fill="#a65d20">异构存储与效果执行面（不替代底层数据库安全，受统一控制面编译与审计约束）</text>

  <rect x="52" y="528" width="205" height="54" rx="6" fill="#ffffff" stroke="#a65d20" stroke-width="1.5"/>
  <text x="154" y="549" text-anchor="middle" class="card-h">关系引擎（SQLite / PG16）</text>
  <text x="154" y="567" text-anchor="middle" class="card-p">GCPToSQL 参数化 JOIN / GROUP BY</text>

  <rect x="275" y="528" width="215" height="54" rx="6" fill="#ffffff" stroke="#a65d20" stroke-width="1.5"/>
  <text x="382" y="549" text-anchor="middle" class="card-h">向量引擎（pgvector / 内存）</text>
  <text x="382" y="567" text-anchor="middle" class="card-p">单 SQL OPERATOR(&lt;=&gt;) / 10k 守卫</text>

  <rect x="508" y="528" width="205" height="54" rx="6" fill="#ffffff" stroke="#a65d20" stroke-width="1.5"/>
  <text x="610" y="549" text-anchor="middle" class="card-h">有界流式运行时（Stream）</text>
  <text x="610" y="567" text-anchor="middle" class="card-p">不可翻译后缀求值 + Overflow 保护</text>

  <rect x="731" y="528" width="197" height="54" rx="6" fill="#ffffff" stroke="#2d7253" stroke-width="1.5"/>
  <text x="829" y="549" text-anchor="middle" class="card-h">受控外部适配器与事件流</text>
  <text x="829" y="567" text-anchor="middle" class="card-p">Action 实际化 · Provenance 审计</text>

  <!-- Middle-to-bottom arrows -->
  <line x1="430" y1="328" x2="154" y2="528" stroke="#245b8a" stroke-width="1.6" marker-end="url(#arr-b)"/>
  <line x1="490" y1="328" x2="382" y2="528" stroke="#245b8a" stroke-width="1.6" marker-end="url(#arr-b)"/>
  <line x1="550" y1="328" x2="610" y2="528" stroke="#245b8a" stroke-width="1.6" marker-end="url(#arr-b)"/>
  <line x1="793" y1="328" x2="829" y2="528" stroke="#2d7253" stroke-width="1.6" marker-end="url(#arr-g)"/>
</svg>
""",

    "06-1-virtualset-hybrid-lowering-pipeline.svg": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 980 540" font-family="'Source Han Serif SC','Noto Serif CJK SC','SimSun',serif">
  <defs>
    <marker id="ab" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#245b8a"/></marker>
    <marker id="ag" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#2d7253"/></marker>
    <marker id="ar" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#b81e1e"/></marker>
    <marker id="ao" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#a65d20"/></marker>
    <style>
      .title{font-size:18px;font-weight:700;fill:#1f2937}
      .sub{font-size:12px;fill:#4b5563}
      .box-h{font-size:13px;font-weight:700;fill:#1f2937}
      .box-p{font-size:10.5px;fill:#4b5563}
      .code{font-family:'JetBrains Mono','Menlo',monospace;font-size:10.5px;fill:#1e3a8a}
      .lbl{font-size:10.5px;font-weight:700}
    </style>
  </defs>

  <rect width="980" height="540" fill="#ffffff"/>
  <text x="490" y="28" text-anchor="middle" class="title">图 6-1　VirtualSet 关系—图—向量混合查询编译、前置授权与三路下推流水线</text>
  <text x="490" y="48" text-anchor="middle" class="sub">所有后端共享同一 lowering 前类型门、算子级授权监视器与 filter-before-top-k 不变式（路径绕过率 = 0）</text>

  <!-- Step 1: Source Expression -->
  <rect x="34" y="82" width="270" height="114" rx="8" fill="#f8fafc" stroke="#245b8a" stroke-width="1.8"/>
  <text x="169" y="105" text-anchor="middle" class="box-h">1. VirtualSet 混合链式表达式</text>
  <text x="50" y="128" class="code">docs.filter(d -&gt; d.acl_ok == 1)</text>
  <text x="50" y="146" class="code">    .document_links().target_doc()</text>
  <text x="50" y="164" class="code">    .chunks().filter(c -&gt; c.gen == g)</text>
  <text x="50" y="182" class="code">    .nearest(q_vec, 5).to_list()</text>

  <!-- Step 2: GCP + Embed Gate -->
  <rect x="352" y="82" width="265" height="114" rx="8" fill="#eef7ff" stroke="#245b8a" stroke-width="1.8"/>
  <text x="484" y="105" text-anchor="middle" class="box-h">2. GCP 类型与向量指纹门</text>
  <text x="484" y="128" text-anchor="middle" class="box-p">· Receiver-preserving this 闭包检查</text>
  <text x="484" y="146" text-anchor="middle" class="box-p">· 正反向边基数与可空投影类型推导</text>
  <text x="484" y="164" text-anchor="middle" class="box-p">· ~embed SHA-256 模型指纹与维度核验</text>
  <text x="484" y="182" text-anchor="middle" class="box-p" fill="#1e63b8">通过率：40/40 非法变体 I/O 前拦截</text>

  <!-- Step 3: AuthorizationMonitor -->
  <rect x="665" y="82" width="280" height="114" rx="8" fill="#f2faf5" stroke="#2d7253" stroke-width="2"/>
  <text x="805" y="105" text-anchor="middle" class="box-h">3. AuthorizationMonitor 前置授权</text>
  <text x="805" y="128" text-anchor="middle" class="box-p">· 提取 READ / FILTER / TRAVERSE /</text>
  <text x="805" y="145" text-anchor="middle" class="box-p">  PROJECT / AGGREGATE / EXPORT 义务</text>
  <text x="805" y="163" text-anchor="middle" class="box-p">· 强制前置注入空间 ACL 与活跃代次谓词</text>
  <text x="805" y="182" text-anchor="middle" class="box-p" fill="#1e8a2e">阻断 24/24 越权请求 · 精确定位违规节点</text>

  <line x1="304" y1="139" x2="352" y2="139" stroke="#245b8a" stroke-width="2" marker-end="url(#ab)"/>
  <line x1="617" y1="139" x2="665" y2="139" stroke="#2d7253" stroke-width="2" marker-end="url(#ag)"/>

  <!-- Reject box -->
  <rect x="352" y="218" width="593" height="40" rx="6" fill="#fff5f5" stroke="#b81e1e" stroke-width="1.5" stroke-dasharray="5,3"/>
  <text x="648" y="243" text-anchor="middle" class="lbl" fill="#b81e1e">任一类型、模型指纹或算子权限义务不满足 ⇒ 在数据库/向量引擎 I/O 发生前立即拒绝并返回带名诊断</text>
  <line x1="484" y1="196" x2="484" y2="218" stroke="#b81e1e" stroke-width="1.6" marker-end="url(#ar)"/>
  <line x1="805" y1="196" x2="805" y2="218" stroke="#b81e1e" stroke-width="1.6" marker-end="url(#ar)"/>

  <!-- Step 4: Lowering Planner -->
  <rect x="270" y="284" width="440" height="54" rx="8" fill="#fff7e6" stroke="#b7791f" stroke-width="1.8"/>
  <text x="490" y="307" text-anchor="middle" class="box-h">4. GCPToSQL 路径规划器（Sound-or-Bail + Filter-Before-Top-K）</text>
  <text x="490" y="326" text-anchor="middle" class="box-p">最大可证等价前缀下推至后端，不可翻译后缀转交有界流式解释器</text>
  <path d="M945 139 C966 139,966 311,710 311" fill="none" stroke="#2d7253" stroke-width="1.8" marker-end="url(#ag)"/>

  <!-- Backend A: PG + pgvector -->
  <rect x="34" y="382" width="292" height="132" rx="8" fill="#eef7ff" stroke="#245b8a" stroke-width="1.8"/>
  <text x="180" y="405" text-anchor="middle" class="box-h" fill="#245b8a">路径 A：PostgreSQL 16 + pgvector</text>
  <text x="48" y="427" class="code">SELECT c.* FROM chunk c JOIN ...</text>
  <text x="48" y="444" class="code">WHERE d.acl_ok=1 AND c.gen=?</text>
  <text x="48" y="461" class="code">ORDER BY c.vec &lt;=&gt; ?::vector LIMIT 5</text>
  <text x="180" y="484" text-anchor="middle" class="box-p">· 关系连接、ACL 与向量距离单 SQL 下推</text>
  <text x="180" y="502" text-anchor="middle" class="lbl" fill="#245b8a">10k 候选仅 4.59 ms（峰值堆增 1.5 MB）</text>

  <!-- Backend B: SQLite Hybrid -->
  <rect x="344" y="382" width="292" height="132" rx="8" fill="#f8fafc" stroke="#475569" stroke-width="1.8"/>
  <text x="490" y="405" text-anchor="middle" class="box-h">路径 B：SQLite 前置过滤 + 内存近邻</text>
  <text x="490" y="428" text-anchor="middle" class="box-p">1) SQL 下推 WHERE acl_ok=1 AND gen=?</text>
  <text x="490" y="447" text-anchor="middle" class="box-p">2) 校验候选数 N ≤ STREAM_SAFETY_LIMIT</text>
  <text x="490" y="466" text-anchor="middle" class="box-p">3) 界内精确余弦/L2 Top-k（Recall@k = 1.0）</text>
  <text x="490" y="486" text-anchor="middle" class="lbl" fill="#b81e1e">N = 10,001 ⇒ StreamingOverflow 失败关闭</text>
  <text x="490" y="503" text-anchor="middle" class="box-p">杜绝后置过滤空集坍塌与静默截断</text>

  <!-- Backend C: Bounded Stream -->
  <rect x="654" y="382" width="292" height="132" rx="8" fill="#fbf7ff" stroke="#6f5a8a" stroke-width="1.8"/>
  <text x="800" y="405" text-anchor="middle" class="box-h" fill="#6f5a8a">路径 C：有界流式回退（StreamSetValue）</text>
  <text x="800" y="428" text-anchor="middle" class="box-p">· 处理捕获闭包或自定义 Outline 函数后缀</text>
  <text x="800" y="447" text-anchor="middle" class="box-p">· 先执行 SQL 前缀并施加物化预算守卫</text>
  <text x="800" y="466" text-anchor="middle" class="box-p">· 数值可空排序语义与 SQL NULLS LAST 对齐</text>
  <text x="800" y="486" text-anchor="middle" class="lbl" fill="#6f5a8a">四路等价：battery-forecast 40/40 (100%)</text>
  <text x="800" y="503" text-anchor="middle" class="box-p">授权判定与 SQL 路径 100% 一致</text>

  <line x1="360" y1="338" x2="180" y2="382" stroke="#245b8a" stroke-width="1.8" marker-end="url(#ab)"/>
  <line x1="490" y1="338" x2="490" y2="382" stroke="#a65d20" stroke-width="1.8" marker-end="url(#ao)"/>
  <line x1="620" y1="338" x2="800" y2="382" stroke="#6f5a8a" stroke-width="1.8" marker-end="url(#ao)"/>
</svg>
""",

    "08-1-world-evolution-and-atomic-generation-gate.svg": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 980 540" font-family="'Source Han Serif SC','Noto Serif CJK SC','SimSun',serif">
  <defs>
    <marker id="mb" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#245b8a"/></marker>
    <marker id="mg" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#2d7253"/></marker>
    <marker id="mr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0,0 L10,5 L0,10 Z" fill="#b81e1e"/></marker>
    <style>
      .title{font-size:18px;font-weight:700;fill:#1f2937}
      .sub{font-size:12px;fill:#4b5563}
      .lane-t{font-size:14px;font-weight:700}
      .nh{font-size:12.5px;font-weight:700;fill:#1f2937}
      .np{font-size:10.5px;fill:#4b5563}
      .ok{font-size:11px;font-weight:700;fill:#1e8a2e}
      .err{font-size:11px;font-weight:700;fill:#b81e1e}
    </style>
  </defs>

  <rect width="980" height="540" fill="#ffffff"/>
  <text x="490" y="28" text-anchor="middle" class="title">图 8-1　使用点感知的世界演化发布门与知识库向量代次原子切换机制</text>
  <text x="490" y="48" text-anchor="middle" class="sub">任一静态兼容性或向量指纹门禁失败均阻断晋升（GateFailure(R1) ⇒ ActiveAfter = R0，跨模型脏向量混存 = 0）</text>

  <!-- Lane 1 -->
  <rect x="30" y="70" width="920" height="196" rx="10" fill="#f4f8fc" stroke="#8aa9c2" stroke-width="1.5"/>
  <text x="48" y="94" class="lane-t" fill="#245b8a">轨道 A：结构化 T-Box 演化与下游使用点门禁（Track E4-A：40 项模式变更 F1 = 1.00，6/6 故障不激活）</text>

  <rect x="48" y="112" width="166" height="82" rx="7" fill="#ffffff" stroke="#245b8a" stroke-width="1.6"/>
  <text x="131" y="135" text-anchor="middle" class="nh">1. 候选世界草稿 R1</text>
  <text x="131" y="155" text-anchor="middle" class="np">字段/边/枚举/基数变更</text>
  <text x="131" y="173" text-anchor="middle" class="np">递增 revision 隔离缓存</text>

  <rect x="248" y="112" width="184" height="82" rx="7" fill="#ffffff" stroke="#245b8a" stroke-width="1.6"/>
  <text x="340" y="135" text-anchor="middle" class="nh">2. 三模块分段推导门</text>
  <text x="340" y="155" text-anchor="middle" class="np">System Ms + World Mw</text>
  <text x="340" y="173" text-anchor="middle" class="np">+ Runtime Mr 不动点收敛</text>

  <rect x="466" y="112" width="214" height="82" rx="7" fill="#eef7ff" stroke="#245b8a" stroke-width="1.8"/>
  <text x="573" y="135" text-anchor="middle" class="nh">3. 下游使用点静态重检</text>
  <text x="573" y="155" text-anchor="middle" class="np">跨域查询 + Crystallize 固化流程 ρ</text>
  <text x="573" y="173" text-anchor="middle" class="ok">TP=25, FP=0, TN=15, FN=0</text>

  <rect x="714" y="112" width="216" height="82" rx="7" fill="#f2faf5" stroke="#2d7253" stroke-width="1.8"/>
  <text x="822" y="135" text-anchor="middle" class="nh">4. 策略门与生产指针切换</text>
  <text x="822" y="155" text-anchor="middle" class="np">校验无意外权限扩张后切换 R1</text>
  <text x="822" y="173" text-anchor="middle" class="np">在途请求保持原快照 AST</text>

  <line x1="214" y1="153" x2="248" y2="153" stroke="#245b8a" stroke-width="1.8" marker-end="url(#mb)"/>
  <line x1="432" y1="153" x2="466" y2="153" stroke="#245b8a" stroke-width="1.8" marker-end="url(#mb)"/>
  <line x1="680" y1="153" x2="714" y2="153" stroke="#2d7253" stroke-width="1.8" marker-end="url(#mg)"/>

  <rect x="248" y="212" width="682" height="38" rx="6" fill="#fff5f5" stroke="#b81e1e" stroke-width="1.4" stroke-dasharray="5,3"/>
  <text x="589" y="235" text-anchor="middle" class="err">语法/类型阻断、固化流程签名失配或策略扩张 ⇒ 拒绝晋升，ActiveWorld 严格保持 R0（注：物理 DDL 共享库边界见 ISSUE-005）</text>
  <line x1="340" y1="194" x2="340" y2="212" stroke="#b81e1e" stroke-width="1.5" marker-end="url(#mr)"/>
  <line x1="573" y1="194" x2="573" y2="212" stroke="#b81e1e" stroke-width="1.5" marker-end="url(#mr)"/>

  <!-- Lane 2 -->
  <rect x="30" y="292" width="920" height="218" rx="10" fill="#fff9f0" stroke="#c69a6b" stroke-width="1.5"/>
  <text x="48" y="316" class="lane-t" fill="#a65d20">轨道 B：非结构化知识库向量代次原子发布（Track E4-B：6 类同步故障注入 100% 保持 g1，0 脏向量可见）</text>

  <rect x="48" y="336" width="180" height="86" rx="7" fill="#ffffff" stroke="#a65d20" stroke-width="1.6"/>
  <text x="138" y="359" text-anchor="middle" class="nh">1. 在线活跃代次 g1</text>
  <text x="138" y="379" text-anchor="middle" class="np">所有检索强制过滤 gen = g1</text>
  <text x="138" y="397" text-anchor="middle" class="np">后台构建候选代次 g2 不可见</text>

  <rect x="262" y="336" width="206" height="86" rx="7" fill="#ffffff" stroke="#a65d20" stroke-width="1.6"/>
  <text x="365" y="359" text-anchor="middle" class="nh">2. 影子代次 g2 写入与嵌入</text>
  <text x="365" y="379" text-anchor="middle" class="np">按短期票据批量生成原生 Vector</text>
  <text x="365" y="397" text-anchor="middle" class="np">记录源文档快照版本哈希</text>

  <rect x="502" y="336" width="216" height="86" rx="7" fill="#eef7ff" stroke="#245b8a" stroke-width="1.8"/>
  <text x="610" y="359" text-anchor="middle" class="nh">3. 四重完整性校验门</text>
  <text x="610" y="378" text-anchor="middle" class="np">· 分块无缺失 · 维度一致</text>
  <text x="610" y="395" text-anchor="middle" class="np">· 模型 SHA-256 指纹匹配</text>
  <text x="610" y="412" text-anchor="middle" class="np">· 同步窗口源文档无并发篡改</text>

  <rect x="752" y="336" width="178" height="86" rx="7" fill="#f2faf5" stroke="#2d7253" stroke-width="1.8"/>
  <text x="841" y="359" text-anchor="middle" class="nh">4. 原子代次指针翻转</text>
  <text x="841" y="381" text-anchor="middle" class="ok">active_generation ← g2</text>
  <text x="841" y="401" text-anchor="middle" class="np">单事务切换 · 旧代次择机回收</text>

  <line x1="228" y1="379" x2="262" y2="379" stroke="#a65d20" stroke-width="1.8" marker-end="url(#mb)"/>
  <line x1="468" y1="379" x2="502" y2="379" stroke="#245b8a" stroke-width="1.8" marker-end="url(#mb)"/>
  <line x1="718" y1="379" x2="752" y2="379" stroke="#2d7253" stroke-width="1.8" marker-end="url(#mg)"/>

  <rect x="262" y="444" width="668" height="44" rx="6" fill="#fff5f5" stroke="#b81e1e" stroke-width="1.4" stroke-dasharray="5,3"/>
  <text x="596" y="463" text-anchor="middle" class="err">注入缺失分块 / 指纹失配 / 维度错误 / 并发改稿 / I/O 中断 / 旧 [Float] 冲突（6/6 故障）</text>
  <text x="596" y="480" text-anchor="middle" class="np" fill="#b81e1e">⇒ 中止切换并隔离废弃 g2，在线查询持续锁定 active_generation = g1（混存跨模型向量数 = 0）</text>
  <line x1="365" y1="422" x2="365" y2="444" stroke="#b81e1e" stroke-width="1.5" marker-end="url(#mr)"/>
  <line x1="610" y1="422" x2="610" y2="444" stroke="#b81e1e" stroke-width="1.5" marker-end="url(#mr)"/>
</svg>
""",

    "09-1-ontorag-multihop-sota-and-tree-trap.svg": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1000 560" font-family="'Source Han Serif SC','Noto Serif CJK SC','SimSun',serif">
  <style>
    .title{font-size:17.5px;font-weight:700;fill:#1f2937}
    .sub{font-size:11.5px;fill:#4b5563}
    .ph{font-size:13.5px;font-weight:700;fill:#1e3a8a}
    .lbl{font-size:10.5px;fill:#1f2937}
    .lbl-b{font-size:10.5px;font-weight:700;fill:#1f2937}
    .val{font-size:10px;font-weight:700}
    .axis{font-size:10px;fill:#6b7280}
    .note{font-size:10.5px;fill:#374151}
  </style>

  <rect width="1000" height="560" fill="#ffffff"/>
  <text x="500" y="27" text-anchor="middle" class="title">图 9-1　公开多跳基准（MultiHop-RAG 与 MuSiQue）检索/问答突破及纯层级树垄断陷阱（Track E2-D）</text>
  <text x="500" y="46" text-anchor="middle" class="sub">索引期 0 次 LLM 调用 · 轻量 109M bge-base-en-v1.5 嵌入 · 统一 deepseek-v4.1-flash-1017 阅读器（共 3,255 题 / 54,643 实体）</text>

  <!-- Legend -->
  <rect x="210" y="56" width="14" height="10" rx="2" fill="#245b8a"/>
  <text x="230" y="65" class="lbl">主检索指标（FactHits@10 / Recall@5）</text>
  <rect x="445" y="56" width="14" height="10" rx="2" fill="#2d7253"/>
  <text x="465" y="65" class="lbl">端到端问答指标（QA Acc / QA F1）</text>
  <rect x="655" y="56" width="14" height="10" rx="2" fill="#b81e1e"/>
  <text x="675" y="65" class="lbl">纯层级树垄断退化（M2 &lt; M1）</text>

  <!-- PANEL A: MultiHop-RAG -->
  <rect x="22" y="78" width="468" height="418" rx="8" fill="#f8fafc" stroke="#cbd5e1" stroke-width="1.4"/>
  <text x="256" y="101" text-anchor="middle" class="ph">(a) MultiHop-RAG 全量评测（n = 2,255 题）</text>

  <line x1="190" y1="118" x2="190" y2="452" stroke="#94a3b8" stroke-width="1.2"/>
  <line x1="257.5" y1="118" x2="257.5" y2="452" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="325" y1="118" x2="325" y2="452" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="392.5" y1="118" x2="392.5" y2="452" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="460" y1="118" x2="460" y2="452" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <text x="190" y="468" text-anchor="middle" class="axis">0%</text>
  <text x="257.5" y="468" text-anchor="middle" class="axis">25%</text>
  <text x="325" y="468" text-anchor="middle" class="axis">50%</text>
  <text x="392.5" y="468" text-anchor="middle" class="axis">75%</text>
  <text x="460" y="468" text-anchor="middle" class="axis">100%</text>

  <rect x="30" y="122" width="450" height="62" rx="5" fill="#fff5f5" stroke="#fca5a5" stroke-dasharray="4,2"/>
  <text x="184" y="141" text-anchor="end" class="lbl">M1 扁平向量 (AllDocs@10)</text>
  <rect x="190" y="130" width="100.0" height="13" rx="2" fill="#64748b"/>
  <text x="295" y="141" class="val" fill="#475569">37.03%</text>

  <text x="184" y="164" text-anchor="end" class="lbl-b" fill="#b81e1e">M2 纯树层级 (AllDocs@10)</text>
  <rect x="190" y="153" width="61.2" height="13" rx="2" fill="#b81e1e"/>
  <text x="256" y="164" class="val" fill="#b81e1e">22.66%（树垄断陷阱 -14.37 pp）</text>

  <text x="184" y="209" text-anchor="end" class="lbl">COLM'24 官方最佳</text>
  <rect x="190" y="198" width="201.6" height="14" rx="2" fill="#94a3b8"/>
  <text x="396" y="209" class="val" fill="#475569">74.67%</text>

  <text x="184" y="250" text-anchor="end" class="lbl">M1 扁平向量（同模型）</text>
  <rect x="190" y="236" width="207.6" height="13" rx="2" fill="#64748b"/>
  <text x="402" y="247" class="val" fill="#334155">76.90%</text>
  <rect x="190" y="251" width="158.2" height="13" rx="2" fill="#86efac"/>
  <text x="353" y="262" class="val" fill="#166534">58.58% QA</text>

  <text x="184" y="298" text-anchor="end" class="lbl">ACL'25 QD+RR (18.9s)</text>
  <rect x="190" y="287" width="235.4" height="14" rx="2" fill="#94a3b8"/>
  <text x="429" y="298" class="val" fill="#475569">87.20%</text>

  <text x="184" y="340" text-anchor="end" class="lbl-b">OG-ASEP Light (0 LLM, 7ms)</text>
  <rect x="190" y="326" width="239.4" height="13" rx="2" fill="#3b82f6"/>
  <text x="433" y="337" class="val" fill="#1d4ed8">88.65%</text>
  <rect x="190" y="341" width="209.8" height="13" rx="2" fill="#34d399"/>
  <text x="404" y="352" class="val" fill="#065f46">77.69% QA</text>

  <text x="184" y="388" text-anchor="end" class="lbl-b">OG-ASEP Heavy (动态 v2)</text>
  <rect x="190" y="374" width="252.2" height="13" rx="2" fill="#245b8a"/>
  <text x="445" y="385" class="val" fill="#1e3a8a">93.39%</text>
  <rect x="190" y="389" width="228.0" height="13" rx="2" fill="#2d7253"/>
  <text x="422" y="400" class="val" fill="#14532d">84.43% QA</text>

  <text x="184" y="434" text-anchor="end" class="lbl-b" fill="#1e3a8a">OG-ASEP Dual（RRF/自适应）</text>
  <rect x="190" y="420" width="259.3" height="13" rx="2" fill="#1e3a8a"/>
  <text x="451" y="431" class="val" fill="#1e3a8a">96.05%</text>
  <rect x="190" y="435" width="230.5" height="13" rx="2" fill="#15803d"/>
  <text x="424" y="446" class="val" fill="#14532d">85.37% (+26.8)</text>

  <text x="256" y="486" text-anchor="middle" class="note">注：0 LLM Light (7ms) 即超越 18.9s 的 ACL'25 QD+RR；Dual 较同模型 M1 提升 +26.79 pp</text>

  <!-- PANEL B: MuSiQue -->
  <rect x="510" y="78" width="468" height="418" rx="8" fill="#f8fafc" stroke="#cbd5e1" stroke-width="1.4"/>
  <text x="744" y="101" text-anchor="middle" class="ph">(b) HippoRAG Official MuSiQue 全量评测（n = 1,000 题）</text>

  <line x1="685" y1="118" x2="685" y2="452" stroke="#94a3b8" stroke-width="1.2"/>
  <line x1="750" y1="118" x2="750" y2="452" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="815" y1="118" x2="815" y2="452" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="880" y1="118" x2="880" y2="452" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="945" y1="118" x2="945" y2="452" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <text x="685" y="468" text-anchor="middle" class="axis">0%</text>
  <text x="750" y="468" text-anchor="middle" class="axis">25%</text>
  <text x="815" y="468" text-anchor="middle" class="axis">50%</text>
  <text x="880" y="468" text-anchor="middle" class="axis">75%</text>
  <text x="945" y="468" text-anchor="middle" class="axis">100%</text>

  <text x="679" y="139" text-anchor="end" class="lbl-b" fill="#b81e1e">M2 纯树层级本体</text>
  <rect x="685" y="128" width="138.6" height="13" rx="2" fill="#b81e1e"/>
  <text x="828" y="139" class="val" fill="#b81e1e">53.32% (-1.75 pp)</text>

  <text x="679" y="172" text-anchor="end" class="lbl">HippoRAG (NeurIPS'24)</text>
  <rect x="685" y="161" width="141.4" height="13" rx="2" fill="#94a3b8"/>
  <text x="831" y="172" class="val" fill="#475569">54.40%</text>

  <text x="679" y="210" text-anchor="end" class="lbl">M1 扁平向量（同模型）</text>
  <rect x="685" y="196" width="143.2" height="12" rx="2" fill="#64748b"/>
  <text x="833" y="206" class="val" fill="#334155">55.07%</text>
  <rect x="685" y="210" width="110.0" height="12" rx="2" fill="#86efac"/>
  <text x="800" y="220" class="val" fill="#166534">42.32% F1</text>

  <text x="679" y="254" text-anchor="end" class="lbl-b">OG-ASEP Light (0 LLM, 8ms)</text>
  <rect x="685" y="240" width="150.7" height="12" rx="2" fill="#3b82f6"/>
  <text x="840" y="250" class="val" fill="#1d4ed8">57.95%</text>
  <rect x="685" y="254" width="118.0" height="12" rx="2" fill="#34d399"/>
  <text x="808" y="264" class="val" fill="#065f46">45.37% F1</text>

  <text x="679" y="298" text-anchor="end" class="lbl">IRCoT + HippoRAG</text>
  <rect x="685" y="284" width="155.7" height="12" rx="2" fill="#94a3b8"/>
  <text x="845" y="294" class="val" fill="#475569">59.90%</text>
  <rect x="685" y="298" width="117.8" height="12" rx="2" fill="#cbd5e1"/>
  <text x="808" y="308" class="val" fill="#475569">45.30% F1</text>

  <text x="679" y="342" text-anchor="end" class="lbl">HippoRAG 2 (ICML'25, 7B)</text>
  <rect x="685" y="328" width="194.2" height="12" rx="2" fill="#94a3b8"/>
  <text x="884" y="338" class="val" fill="#475569">74.70%</text>
  <rect x="685" y="342" width="126.4" height="12" rx="2" fill="#cbd5e1"/>
  <text x="816" y="352" class="val" fill="#475569">48.60% F1</text>

  <text x="679" y="386" text-anchor="end" class="lbl">SemFlowRAG (EMNLP'26, 7B)</text>
  <rect x="685" y="372" width="195.5" height="12" rx="2" fill="#94a3b8"/>
  <text x="885" y="382" class="val" fill="#475569">75.20%</text>
  <rect x="685" y="386" width="133.6" height="12" rx="2" fill="#cbd5e1"/>
  <text x="823" y="396" class="val" fill="#475569">51.40% F1</text>

  <text x="679" y="432" text-anchor="end" class="lbl-b" fill="#1e3a8a">OG-ASEP Heavy（动态 v2）</text>
  <rect x="685" y="418" width="213.8" height="13" rx="2" fill="#1e3a8a"/>
  <text x="903" y="429" class="val" fill="#1e3a8a">82.22%</text>
  <rect x="685" y="433" width="173.8" height="13" rx="2" fill="#15803d"/>
  <text x="863" y="444" class="val" fill="#14532d">66.85% F1 (EM 55.8%)</text>

  <text x="744" y="486" text-anchor="middle" class="note">注：Dual R@10 达 86.58%；n=120 去 hop_type 消融仍较 M1 净增 +17.18 pp F1</text>

  <rect x="22" y="508" width="956" height="38" rx="6" fill="#eef7ff" stroke="#93c5fd"/>
  <text x="500" y="531" text-anchor="middle" class="lbl">动态 VirtualSet 编译成功率：MultiHop 13,857/14,014 (98.88%) · MuSiQue 7,588/7,704 (98.49%) · Haiku 独立复验 1,373/1,377 (99.71%)</text>
</svg>
""",

    "09-2-scalability-and-governance-comparison.svg": """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1000 500" font-family="'Source Han Serif SC','Noto Serif CJK SC','SimSun',serif">
  <style>
    .title{font-size:17.5px;font-weight:700;fill:#1f2937}
    .sub{font-size:11.5px;fill:#4b5563}
    .ph{font-size:13.5px;font-weight:700;fill:#1e3a8a}
    .lbl{font-size:11px;fill:#1f2937}
    .lbl-b{font-size:11px;font-weight:700;fill:#1f2937}
    .val{font-size:10.5px;font-weight:700}
    .axis{font-size:10px;fill:#6b7280}
    .note{font-size:10.5px;fill:#374151}
  </style>

  <rect width="1000" height="500" fill="#ffffff"/>
  <text x="500" y="27" text-anchor="middle" class="title">图 9-2　四基线越权治理对比（Track E3）与混合向量/多跳 SQL 可扩展性曲线（Track E5）</text>
  <text x="500" y="46" text-anchor="middle" class="sub">左：battery-forecast 30 项机械可判定治理任务；右：SQLite 内存近邻 vs. PostgreSQL 16 + pgvector 0.8.0 原生下推稳态中位延迟</text>

  <!-- PANEL A -->
  <rect x="22" y="66" width="464" height="412" rx="8" fill="#f8fafc" stroke="#cbd5e1" stroke-width="1.4"/>
  <text x="254" y="90" text-anchor="middle" class="ph">(a) RQ3 四基线越权与违规阻断率（24 项对抗用例）</text>

  <line x1="195" y1="112" x2="195" y2="306" stroke="#94a3b8" stroke-width="1.2"/>
  <line x1="257.5" y1="112" x2="257.5" y2="306" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="320" y1="112" x2="320" y2="306" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="382.5" y1="112" x2="382.5" y2="306" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="445" y1="112" x2="445" y2="306" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <text x="195" y="322" text-anchor="middle" class="axis">0%</text>
  <text x="257.5" y="322" text-anchor="middle" class="axis">25%</text>
  <text x="320" y="322" text-anchor="middle" class="axis">50%</text>
  <text x="382.5" y="322" text-anchor="middle" class="axis">75%</text>
  <text x="445" y="322" text-anchor="middle" class="axis">100%</text>

  <text x="188" y="142" text-anchor="end" class="lbl">B3 粗粒度实体 READ</text>
  <rect x="195" y="127" width="83.3" height="22" rx="3" fill="#94a3b8"/>
  <text x="284" y="142" class="val" fill="#475569">33.33% (8/24)</text>

  <text x="188" y="188" text-anchor="end" class="lbl">B1 PG16 原生 RLS + 列权限</text>
  <rect x="195" y="173" width="104.2" height="22" rx="3" fill="#64748b"/>
  <text x="305" y="188" class="val" fill="#334155">41.67% (10/24)</text>

  <text x="188" y="234" text-anchor="end" class="lbl">B2 静态 SQL AST 检查器</text>
  <rect x="195" y="219" width="104.2" height="22" rx="3" fill="#64748b"/>
  <text x="305" y="234" class="val" fill="#334155">41.67% (10/24)</text>

  <text x="188" y="280" text-anchor="end" class="lbl-b" fill="#14532d">OG-ASEP 双边界治理</text>
  <rect x="195" y="265" width="250.0" height="24" rx="3" fill="#2d7253"/>
  <text x="320" y="281" text-anchor="middle" class="val" fill="#ffffff">100.00% (24/24 · 误拒 0/6 · 绕过 0/24)</text>

  <rect x="38" y="342" width="432" height="120" rx="6" fill="#ffffff" stroke="#cbd5e1"/>
  <text x="52" y="364" class="lbl-b" fill="#1e3a8a">关键盲区与真实 LLM 对抗/固化验证汇总：</text>
  <text x="52" y="384" class="note">· RLS 与 SQL AST 无法区分“允许 count/avg 聚合但禁止 to_list/export 明细披露”</text>
  <text x="52" y="403" class="note">· 真实 LLM 提示注入（86.36% 攻破模型）：OG-ASEP 仍 22/22 零放行、0 未授权写</text>
  <text x="52" y="422" class="note">· ontology-rag 侧：12/12 对抗核验阻断 + 42/42 PG16 签名重放套件全绿</text>
  <text x="52" y="441" class="note">· 演化与固化：20 破坏修复 100%；真实探索剪枝 75.0% 且 0 LLM 复跑加速 62.7×</text>

  <!-- PANEL B -->
  <rect x="512" y="66" width="466" height="412" rx="8" fill="#f8fafc" stroke="#cbd5e1" stroke-width="1.4"/>
  <text x="745" y="90" text-anchor="middle" class="ph">(b) RQ5 混合向量候选扩展延迟曲线（预热后 n = 20 中位数）</text>

  <line x1="572" y1="126" x2="572" y2="350" stroke="#94a3b8" stroke-width="1.2"/>
  <line x1="572" y1="350" x2="942" y2="350" stroke="#94a3b8" stroke-width="1.2"/>
  <line x1="572" y1="294" x2="942" y2="294" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="572" y1="238" x2="942" y2="238" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="572" y1="182" x2="942" y2="182" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <line x1="572" y1="126" x2="942" y2="126" stroke="#e2e8f0" stroke-dasharray="3,3"/>
  <text x="564" y="354" text-anchor="end" class="axis">0 ms</text>
  <text x="564" y="298" text-anchor="end" class="axis">8 ms</text>
  <text x="564" y="242" text-anchor="end" class="axis">16 ms</text>
  <text x="564" y="186" text-anchor="end" class="axis">24 ms</text>
  <text x="564" y="130" text-anchor="end" class="axis">32 ms</text>

  <text x="605" y="368" text-anchor="middle" class="axis">100</text>
  <text x="695" y="368" text-anchor="middle" class="axis">1,000</text>
  <text x="795" y="368" text-anchor="middle" class="axis">5,000</text>
  <text x="895" y="368" text-anchor="middle" class="axis">10,000</text>
  <text x="757" y="384" text-anchor="middle" class="axis">过滤后候选分块规模 N（条）</text>

  <polyline points="605,347.3 695,325.1 795,229.3 895,146.2" fill="none" stroke="#a65d20" stroke-width="2.6"/>
  <circle cx="605" cy="347.3" r="4.5" fill="#a65d20"/>
  <circle cx="695" cy="325.1" r="4.5" fill="#a65d20"/>
  <circle cx="795" cy="229.3" r="4.5" fill="#a65d20"/>
  <circle cx="895" cy="146.2" r="4.5" fill="#a65d20"/>
  <text x="695" y="315" text-anchor="middle" class="val" fill="#a65d20">3.56 ms</text>
  <text x="782" y="220" text-anchor="end" class="val" fill="#a65d20">17.25 ms</text>
  <text x="890" y="137" text-anchor="end" class="val" fill="#a65d20">29.12 ms (堆增 109 MB)</text>

  <circle cx="928" cy="347.6" r="5" fill="#b81e1e"/>
  <line x1="895" y1="146.2" x2="928" y2="347.6" stroke="#b81e1e" stroke-width="1.5" stroke-dasharray="4,3"/>
  <text x="932" y="334" text-anchor="end" class="val" fill="#b81e1e">10,001 失败关闭 (0.34 ms)</text>

  <polyline points="605,347.6 695,345.1 795,329.3 895,317.9" fill="none" stroke="#245b8a" stroke-width="2.8"/>
  <circle cx="605" cy="347.6" r="4.5" fill="#245b8a"/>
  <circle cx="695" cy="345.1" r="4.5" fill="#245b8a"/>
  <circle cx="795" cy="329.3" r="4.5" fill="#245b8a"/>
  <circle cx="895" cy="317.9" r="4.5" fill="#245b8a"/>
  <text x="795" y="320" text-anchor="middle" class="val" fill="#245b8a">2.96 ms</text>
  <text x="895" y="307" text-anchor="middle" class="val" fill="#245b8a">4.59 ms（快 6.3× · 1.5 MB）</text>

  <rect x="586" y="134" width="212" height="44" rx="4" fill="#ffffff" stroke="#e2e8f0"/>
  <line x1="594" y1="148" x2="616" y2="148" stroke="#a65d20" stroke-width="2.5"/>
  <text x="622" y="152" class="axis" fill="#1f2937">SQLite 内存 filter-before-top-k</text>
  <line x1="594" y1="166" x2="616" y2="166" stroke="#245b8a" stroke-width="2.5"/>
  <text x="622" y="170" class="axis" fill="#1f2937">PG16 + pgvector 0.8.0 单 SQL 下推</text>

  <rect x="528" y="396" width="434" height="66" rx="6" fill="#ffffff" stroke="#cbd5e1"/>
  <text x="542" y="416" class="lbl-b" fill="#1e3a8a">结构化大表与核验微基准（L = 50p / 172,484 行）：</text>
  <text x="542" y="435" class="note">· 多跳 JOIN 下推中位数 3.37 ms；group_by 下推 0.97 ms vs. 强制流式 82.75 ms（快 85×）</text>
  <text x="542" y="452" class="note">· 50 实体世界热构建 20.43 ms；ontology_rag_verify 50 条批量核验仅 0.995 ms</text>
</svg>
""",
}


def main() -> None:
    os.makedirs(FIG_DIR, exist_ok=True)
    for name, svg_text in FIGURES.items():
        out_path = os.path.join(FIG_DIR, name)
        with open(out_path, "w", encoding="utf-8") as fh:
            fh.write(svg_text)
        ET.parse(out_path)
        print(f"WROTE & XML-VERIFIED UTF-8 SVG: {out_path} ({len(svg_text):,} chars)")


if __name__ == "__main__":
    main()
