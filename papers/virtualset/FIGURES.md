# Figure Set (drafts for LaTeX/TikZ conversion)

> **Status**: v1.0 — 2026-07-09. Eleven figures: placement, message, and a draft (mermaid or
> ASCII) faithful enough that TikZ conversion is mechanical. Data figures carry their exact
> data tables. Canonical names/numbers per ARCHITECTURE.md and 08b-results.md.

---

## Fig. 1 — The two failure modes (§1 or §2 opener)

**Message**: reads fail *detectably-after*, writes fail *irreversibly* — so the generation
target must carry guarantees before execution.

```
             LLM emits …           failure surfaces …        can it be caught after?
 READ   ──►  SQL SELECT      ──►   plausibly wrong number ──►  YES: execution comparison
                                                               (this is how benchmarks grade)
 WRITE  ──►  SQL UPDATE      ──►   mutated production DB  ──►  NO: the "result" IS the damage
                                                               (no benchmark grades writes)
                        ⇒ every write guarantee must act BEFORE the effect
```

---

## Fig. 2 — System architecture, six layers (§1.1 / §3; THE anchor figure)

**Message**: four prompt layers produce one checked expression; SQL is a read execution mode,
while actions run in the simulated world and cross an approval gate only through typed events.
(Refined from ARCHITECTURE.md.)

```mermaid
flowchart TB
    subgraph CTX["LLM context"]
      SYS["System Outline<br/>VirtualSet algebra"]
      GR["Global Recipe<br/>shared guidance"]
      WO["World Outline<br/>entities, edges, actions"]
      WR["World Recipe<br/>local conventions"]
    end
    REQ["Question + evidence + values"]
    CTX --> REQ
    REQ --> P
    P["L5 AIP loop<br/>complete VirtualSet expression"] --> L4
    L4["L4 Outline / VirtualSet expression"] --> G
    G{"L3 GCP checks against<br/>live World Outline"} -- "error + receiver closure" --> P
    G -- "type-clean" --> SQL
    SQL["L2 GCP2SQL<br/>translatable reads"] --> STRF
    subgraph STRF["GCP2Stream"]
      STR["complex read tail"]
      ACT["receiver-bound action"]
    end
    SQL <-. "parity" .-> STR
    STRF --> W[("L1 simulated ontology world")]
    W -- "typed change event" --> GATE["L0 actualization gate"]
    GATE -- approve --> REAL["real-world effect"]
```

TikZ SSOT: `latex/body.tex` label `fig:2`. Dashed frames around LLM context and the
GCP2Stream pair; recipe boxes use solid borders like outlines. L5 → L4 → L3 → L2 → L1 → L0.
IS inherits via `extract_figures.py`.

---

## Fig. 3 — GCP: four constraint kinds + projection (§3, theory)

**Message**: definition-time constraints form a stable Genericable template; each actual is checked in a fresh projection session.

```
                 ┌────────────────────────────┐
 declared_to_be ─┤                            │
 (annotation)    │                            │
 extend_to_be ───┤   Genericable  ⟨a⟩         │──── projection(actual) ───►  concrete outline
 (values seen)   │   (four monotone           │      e.g. a := Employee          + OEM `is`
 has_to_be ──────┤    constraint dimensions)  │                                  satisfaction
 (context/meet)  │                            │                                  check
 defined_to_be ──┤                            │
 (structural use)└────────────────────────────┘

 example:  filter(e -> e.age >= 65)
   e: defined_to_be {age: Int}      ← structural access
   stable requiredShape(e) includes {age: Int}
   fresh projection(Employee) ⇒ session-local e' = Employee ✓
   definition template remains unchanged
   counter:   e.retirementEligible ⇒ defined_to_be ⊄ Employee ⇒ FIELD_NOT_FOUND
```

---

## Fig. 4 — future `this`: the chain-broken problem and its fix (§3/§4, theory)

**Message**: without future `this`, extending a stream operator degrades the chain to the
base type; with it, the subtype survives every operator.

```
 WITHOUT future `this`                      WITH future `this`
 ─────────────────────                      ──────────────────
 employees : VirtualSet<Employee>           employees : VirtualSet<Employee>
    .filter(…)                                 .filter(…)
    : VirtualSet<a>   ← chain BROKEN:          : this  = VirtualSet<Employee>  ← preserved
    .assignedLaptop()  ✗ unknown member        .assignedLaptop()  ✓ entity member visible
                                               .sum(l -> l.value) ✓
 ⇒ operators can't be extended without      ⇒ new stream operators inherit into EVERY
   losing the entity dimension                 entity collection, chain intact
```

---

## Fig. 5 — Motivating trace: the repair loop in action (§2.3, sequence)

```mermaid
sequenceDiagram
    participant A as Analyst
    participant L as LLM
    participant G as GCP guard
    participant E as GCP2SQL
    A->>L: "retiring employees still holding laptops?"
    L->>G: employees.filter(e -> e.retirementEligible)
    G-->>L: ✗ FIELD_NOT_FOUND · Employee.retirementEligible<br/>members(Employee): [age, status, hireDate, assignedLaptop]
    L->>G: …filter(e -> e.age >= 65).filter(e -> e.devices()…)
    G-->>L: ✗ FIELD_NOT_FOUND · Employee.devices<br/>members(Employee): […, assignedLaptop : Employee -> Laptop]
    L->>G: …filter(e -> e.assignedLaptop().returnDate == null)
    G-->>E: ✓ type-clean
    E-->>A: count = 89 · exposure = ¥750K   (one SQL statement)
```

---

## Fig. 6 — VirtualSet laziness: non-terminals accumulate, terminals execute (§4)

```
 employees ──filter(age≥65)──filter(laptop unreturned)──count()
    │              │                    │                  │
    ▼              ▼                    ▼                  ▼
 QuerySpec ⊕ WHERE age>=65   ⊕ WHERE returnDate IS NULL   EXECUTE:
 (no DB touch)  (no DB touch)     (no DB touch)           SELECT COUNT(*) … one statement
```

---

## Fig. 7 — Dual-mode execution + parity oracle (§5)

**Message**: two engines, one semantics — the oracle is the guarantee, the mode split is the
economics.

```
                     type-clean expression
                    ┌──────────┴──────────┐
             translatable?             not fully
                    │                      │
                    ▼                      ▼
              GCP2SQL                GCP2Stream
        one set-oriented SQL      bounded interpretation
          (majority of reads)          (complex tail; ALL actions)
                    │                      │
                    └───────┬──────────────┘
                            ▼
              PARITY ORACLE (SoundnessParityTest)
        in-memory reference semantics ≡ compiled SQL
           exercised across operator compositions
```

---

## Fig. 8 — The shipped generation process, with all budgets (n, K, r) (§6)

**Message**: the full per-question control flow with every parameter named — sampling budget
K, lazy-accept rule, repair budget r, seeded confidence retry n. (Headline configuration:
K=3 self-consistency with lazy accept, r=2 repair rounds, n=1 confidence retry; the
configuration is DISCLOSED in §8-bis R1 — the SQL arm is single-shot, and the margin
decomposition for the clean-first-shot subset is reported alongside.)

```mermaid
flowchart TB
    P["prompt = world schema-as-code + question + evidence"] --> S1
    subgraph SAMPLE["sample s = 1 … K   (K = 3, temperature: s1 = 0.0, s2.. = 0.7)"]
      S1["LLM generates VirtualSet expression"] --> C{"GCP whole-expression check"}
      C -- "type/eval error:<br/>token-anchored message + candidates" --> R["repair regeneration<br/>(round r ≤ 2)"]
      R --> C
    end
    C -- "clean" --> LA{"lazy accept?<br/>(s = 1 and 0 repairs)"}
    LA -- "yes (83.0% of questions)" --> X["execute (GCP2SQL / GCP2Stream)"]
    LA -- "no" --> V{"result vote across samples<br/>(agree by denotation key)"}
    V -- "majority / first-agreement" --> X
    X --> CF["clean-session confidence check<br/>(same model, no tools)"]
    CF -- "low confidence" --> RETRY["single seeded retry (n = 1)"]
    RETRY --> X
    CF -- "ok" --> ANS["answer / action"]
```

Measured (held-out 1,072): 84.3% type-clean on the first generation (83.0% also lazily
accepted); 41 converged after 1 repair round, 127 used the full 2-round budget (≥123
executable; residue counted as failures).

---

## Fig. 9 — The write chain: three protections in order (§7)

```
   instruction ("initiate recovery for those 89")
        │
        ▼
 ①  GCP type guard on the ACTION BODY (pre-execution)
        │   hallucinated field/relation/chain/receiver ⇒ REJECTED here
        │   [measured: 20/20 intercepted · 0/10 false positives]
        ▼
 ②  SIMULATED WORLD boundary (GCP2Stream, per-entity)
        │   mutation is real in the world — and nowhere else
        ▼
 ③  ACTUALIZATION GATE
        │   EntitirEvent → external listeners (decision-reactor:
        │   policy / human approval / downstream system)
        ▼
   real world executes …or the listener vetoes, and nothing happens
```

---

## Fig. 10 — Evaluation protocol: what is held constant, what is manipulated (§8/§8-bis)

```
                    BIRD dev (11 DBs · 1534 questions)
                       │ relational→world LIFT (§8-bis R5)
          ┌────────────┴───────────────┐
   462 dev/tuning slice          1072 HELD-OUT (no configuration, prompt,
   (all configuration             or exemplar decision; freeze discipline
    decisions frozen here)        and its qualifications: §8.4)
                                       │
                           ┌───────────┴───────────┐
                           ▼                       ▼
                  ARM A: VirtualSet         ARM B: direct SQL
                  expression generation     + official glossary
                           │                       │
                     SAME construct model · SAME evidence · SAME official glossary source ·
                     SAME value dictionary · SAME denotation grader ·
                     SAME timeout envelope · zero-shot both
                           └───────────┬───────────┘
                                       ▼
                      EX@1 multiset comparison vs gold
              comparison: typed-world target system vs glossary-matched direct SQL
```

---

## Fig. 11 — Headline results (data figures; pgfplots)

**11a — per-database margin (bar chart, sorted).** Data (held-out, EX@1 STRICT;
paper-facing glossary-on comparison):

| database | n | VirtualSet % | SQL % | margin (pts) |
|---|---:|---:|---:|---:|
| financial | 72 | 72.2 | 51.4 | +20.8 |
| student_club | 110 | 79.1 | 66.4 | +12.7 |
| debit_card_specializing | 41 | 68.3 | 56.1 | +12.2 |
| formula_1 | 117 | 70.1 | 63.2 | +6.8 |
| card_games | 136 | 63.2 | 58.8 | +4.4 |
| codebase_community | 136 | 70.6 | 66.9 | +3.7 |
| european_football_2 | 91 | 68.1 | 64.8 | +3.3 |
| thrombosis_prediction | 116 | 44.0 | 44.8 | −0.9 |
| superhero | 83 | 88.0 | 89.2 | −1.2 |
| toxicology | 103 | 67.0 | 72.8 | −5.8 |
| california_schools | 67 | 56.7 | 64.2 | −7.5 |
| **TOTAL** | **1072** | **67.5** | **63.5** | **+4.0** |

Annotate: corrected SQL arm includes the official BIRD glossary rendered as compact SQL-native
`table.column` descriptions plus SQL-side repair/voting. Aggregate margin: +43 questions /
+4.0 points. Per-database: 7 wins, 0 ties, 4 losses; do NOT hide the negative bars.
McNemar exact on paired STRICT outcomes: 106 VirtualSet-only vs 63 SQL-only, p = 0.00117.

**11b — repair-round distribution (small inset or stacked bar).** Data:
`{0 rounds: 904 (84.3%), 1 round: 41 (3.8%), 2 rounds: 127 (11.8%)}` of 1072.

**11c — grouped margin bars, chat vs reasoner pairs.** Data (margin in points per DB;
original plain-SQL reference comparison):

| database | chat margin | reasoner plain-SQL margin |
|---|---:|---:|
| student_club | +10.0 | +12.7 |
| formula_1 | +8.5 | +12.8 |
| debit_card_specializing | +22.0 | +12.2 |
| european_football_2 | +7.7 | +5.5 |
| card_games | +0.7 | +5.9 |
| toxicology | +4.9 | +2.9 |
| financial | +4.2 | +6.9 |
| codebase_community | +1.5 | +2.9 |
| thrombosis_prediction | +1.7 | +5.2 |
| superhero | +2.4 | +2.4 |
| california_schools | −3.0 | +1.5 |
| **aggregate** | **+4.7 (p=9.6e-4)** | **+6.3 (p=2.7e-7)** |

Annotate: this is the original plain-SQL model-replication figure. The corrected glossary-on
SQL audit is Fig. 11a and should not inherit this paired p-value.

---

## Conversion checklist
- [ ] Fig 2 and Fig 8 from mermaid → TikZ (layered bands; measured rates as edge labels)
- [ ] Fig 5 mermaid sequence → TikZ sequence or listing-style trace
- [ ] Fig 11a/11b from tables → pgfplots
- [ ] All ASCII figures (1,3,4,6,7,9,10) → TikZ; keep the annotations verbatim
- [ ] Numbers must match 08b-results.md exactly (single source of truth)
