# Venue Decision — VirtualSet Paper

> Status: **DECIDED 2026-05-14** (subject to user confirmation of this document)
> Owner: paper-virtualset session
> Reviewed by: user (Alexisuv)

---

## 1. TL;DR

| Slot | Venue | Rationale |
|------|-------|-----------|
| **Primary (Plan A)** | **TOSEM** (ACM Trans. on Software Engineering and Methodology) | Rolling, CCF-A, ~30 pages, strong fit for "LLM × code generation × tooling" |
| **Backup (Plan B)** | **TSE** (IEEE Trans. on Software Engineering) | Rolling, CCF-A, ~20 pages, similar fit slightly more empirical |
| **Acceptance fork** | ICSE 2028 / FSE 2028 **journal-first** track | Extract 12-page companion once TOSEM accepts |
| **Hedge if PL voice dominates** | TOPLAS | Pure PL journal; longer review cycle (often > 12 months) |

---

## 2. Reality Check (2026-05-14)

| Originally suggested venue | Status today | Note |
|---|---|---|
| ICSE 2026 | ❌ concluded | — |
| ASE 2026 (Research) | ❌ closed 2026-03-26 | NIER also closed 2026-05-12 |
| OOPSLA 2026 R1 / R2 | ❌ closed 2025-10-10 / 2026-03-17 | — |
| ICSE 2027 | abstract 2026-06-23 | **6 weeks** — too tight given user's stated 8–10 week schedule and the need for a ≥3-model × ≥3-dataset matrix |
| OOPSLA 2027 R1 | ~2026-10/11 (est.) | Acceptable, but PACMPL ≠ rolling — discarded under user's "journal-first" choice |
| FSE 2027 | 2027-03-31 | Acceptable Plan-B contingency |
| TOSEM / TSE | rolling | **CHOSEN** |
| PACMPL (POPL/OOPSLA/PLDI/ICFP) | round-based, not rolling | Common misconception; excluded from journal path |

---

## 3. Why TOSEM (Plan A)

### 3.1 Fit
1. **Topic alignment**. TOSEM has actively published LLM-driven code generation,
   schema-aware query synthesis, and type-system tooling in recent issues.
   Our "VirtualSet + present-before-emit navigator (Protocol 1) + paragraph-level GCP inference (Protocol 2) + agent loop" sits squarely in
   that lane.
2. **Page budget**. A 25–35 page journal slot accommodates the **full**
   contribution: VirtualSet abstraction, agent protocol, GCPToSQL, the
   `≥3 datasets × ≥3 models × 6 baselines` matrix, ablations, and case
   studies. The original 10–12 page ACM double-column structure would force
   us to truncate the evaluation — exactly where peer reviewers push back.
3. **No deadline cliff**. Rolling submission removes the single-shot risk
   that doomed ICSE 2027 for this timeline.
4. **CCF / SCI signal**. TOSEM is CCF-A, SCI Q1, well-recognized at SJTU.

### 3.2 Anti-fit (acknowledged risks)
1. **Review latency** — TOSEM typical first decision: 3–6 months; full
   accept-to-publish often 9–15 months. Mitigation: parallel-prepare a
   FSE 2027 / OOPSLA 2027 R2 12-page extract; if TOSEM majors revision
   takes too long, divert to the conference track.
2. **Reviewer pool may be SE-empiricist** — they will demand:
   * Public benchmark inclusion (mitigated: KQA Pro + Spider)
   * Replication package (mitigated: open-source stack already exists)
   * Statistical significance reporting (mitigated: ≥3 runs, paired tests)

### 3.3 Why not TSE
* TSE accepts similar work but historically less PL-flavored type-system
  content. Hold in reserve.

### 3.4 Why not PACMPL (OOPSLA/POPL)
* Misclassified as "journal" — it is round-based with conference-style
  deadlines and 12-page limits. Does not satisfy the user's "rolling, no
  ddl pressure" criterion.

### 3.5 Why not TOPLAS
* Review cycle commonly 12–24 months; LLM landscape moves faster than
  TOPLAS turnaround. Holds as long-shot if SE journals reject on PL grounds.

---

## 4. Structural Implications

Switching from 12-page conference to ~30-page TOSEM journal forces the
following changes vs. the original §5 outline:

| Section | 12p conference (original) | TOSEM target |
|---|---|---|
| Abstract | 200 w | 250–300 w |
| Intro | 1 p | 2–3 p (more context + extended contributions) |
| Motivating example | 0.5 p | 1–1.5 p (add second case w/ schema diff) |
| Background | 0.5 p | 2–3 p (room to summarize GCP/OEM/future-this w/o reproving) |
| VirtualSet design | 2 p | 4–5 p (full operator catalog + lazy semantics + worked example) |
| Agent loop | 1 p | 3 p (full `GCPErrCode` taxonomy + repair-prompt templates as figures) |
| Implementation | 0.5 p | 3 p (Entitir+world-one stack diagram + GCPToSQL fusion rules) |
| Evaluation | 3 p | 8–10 p (full matrix + ablations + threats + case studies) |
| Related | 1 p | 3 p |
| Conclusion | 0.3 p | 0.5 p |
| References | 0.7 p | ~2 p |

→ Chapter file sizes in `paper-virtualset/0X-*.md` will scale accordingly.

---

## 5. Submission Decision Tree

```
START (2026-05-14)
   │
   ▼
[10-week experiment & writing window]
   │
   ▼ (2026-07-23 target)
1.0 draft ready
   │
   ▼
Internal review (2 weeks)
   │
   ▼ (2026-08-06 target)
Submit to TOSEM
   │
   ├── Major Revision (3–4 months out)
   │       ▼
   │   Revise (4–6 weeks)
   │       ▼
   │   Resubmit → likely Accept
   │
   ├── Reject (3–4 months out)
   │       ▼
   │   Pivot to TSE (rework framing, ~4 weeks)
   │       ▼
   │   Submit TSE (2026-12 target)
   │
   └── Accept (rare on first submission)
           ▼
        Extract 12-page version → FSE 2028 journal-first
                                  (2028-03 ddl)
```

---

## 6. Hard "Do NOT do" List

* Do **not** submit the same content to a conference while TOSEM has it
  under review (most SE journals + conferences forbid concurrent submission).
* Do **not** restart formalization of GCP / OEM / future `this` — they
  are cited building blocks (the GCP journal version is itself a separate
  paper in submission to 软件学报).
* Do **not** rename "VirtualSet" mid-stream; the term carries identity in
  the thesis and prior internal documents.

---

## 7. CCF-A Probability Calibration (added 2026-05-14 R2)

Honest estimate (paper-virtualset session, after risk analysis):

| Configuration | TOSEM accept probability (after revisions) |
|---|---|
| Current framing, no reinforcements | 40–50% |
| + arXiv (A) + N=3200 (B) + SOTA baseline (C) | 55–65% |
| + Developer study (D) | 60–70% |
| **+ Convergence lemma (E) — full ABCDE** | **65–75%** |

User chose **full ABCDE**. Submission target accordingly slips to **2026-08-23**
(14 weeks from project start).

### 7.1 Top-7 Reviewer-Reject Risks (and mitigations now in plan)

| # | Risk | Mitigation | Status |
|---|------|------------|--------|
| 1 | GCP paper "in submission" un-verifiable foundation | **A**: GCP English version to arXiv by 2026-05-21 | ✅ planned |
| 2 | Straw-man baselines (B1–B5 are bare GPT-4) | **C**: + DIN-SQL (Spider side) + ChatKBQA or Pangu (KQA Pro side) | ✅ planned |
| 3 | Dataset N=1000 too small for TOSEM | **B**: scale to N=3200 (KQA Pro 2000 + Spider 1000 + Entitir 200) | ✅ planned |
| 4 | No developer study | **D**: N=12 developer task study, 3 weeks | ✅ planned |
| 5 | "Just LINQ-to-SQL with retries" novelty risk | Explicit comparison table in §1 + §7 (added to outline) | ✅ writing-time |
| 6 | Agent loop convergence not proven | **E**: convergence lemma + 1000-question empirical round distribution | ✅ planned |
| 7 | "Industrial deployment" oversell risk | Honest framing: "controlled industrial-style benchmark" (Entitir-Anon = receipt-managed business ontology, not real deployment) | ✅ language-locked |

### 7.2 Industrial validity stance (user-confirmed)

We will **not** claim production deployment. §5 will explicitly describe
Entitir-Anon as a "controlled industrial-style benchmark over a
de-identified business ontology of 50 entities / 100 relations". The
honest framing is more defensible than an exaggerated deployment claim.

---

## 8. Decision Log

| Date | Author | Change |
|------|--------|--------|
| 2026-05-14 R1 | paper-virtualset session | Initial draft after user selected "期刊优先 (TOSEM/TSE/PACMPL)" in alignment Q1. PACMPL excluded as round-based; TOSEM chosen as Plan A, TSE as Plan B, TOPLAS as long-shot hedge. |
| 2026-05-14 R2 | paper-virtualset session | User-confirmed all 4 §9 defaults + full ABCDE reinforcement + honest industrial framing + arXiv-this-week. Submission target slipped to **2026-08-23** (14 weeks). CCF-A probability calibrated to 65–75%. |
