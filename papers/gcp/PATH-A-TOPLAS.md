# Path A: TOPLAS Submission Plan

> **Adopted**: 2026-07-17  
> **Decision**: Pursue TOPLAS (SCI / CCF-A journal). Path B (POPL/PLDI/OOPSLA Research) deferred.  
> **Leverage**: Formal G1–G3 are *extracted from* the existing `github/gcp` implementation, not invented from scratch.

---

## Goal

Submit a polished GCP manuscript to **TOPLAS**, with classical-style metatheory for a **core fragment** `Outline₀`.

**Formal SSOT (keep neat):** [`FORMAL-CORE.md`](FORMAL-CORE.md) — layered L0/L1/L2, theorems P/T/T-this/C, proof-obligation checklist. Extraction notes live in `g1-*.md` / `appendix-b.md`; do not dump code names into the main text.

| Phase | Deliverable | Status |
|---|---|---|
| A0 | v1.0 polish + refs.bib | ✓ 2026-07-17 |
| A1 / **G1** | Full `Γ ⊢ e : τ` for `Outline₀` | SSOT in FORMAL-CORE; notes in [`g1-outline0-typing.md`](g1-outline0-typing.md); §4.6.1 inserted |
| A2 / **G2** | Opsem + **Theorem P** | ✓ drafted in [`appendix-b.md`](appendix-b.md); stated in §4.8.1 |
| A3 / **G3** | **Theorems T, T-this, C** | ✓ drafted in App B; stated in §4.8.1 / §5 |
| A4 | Claim boundary aligned (§1.3 / §9) | ✓ |
| A5a | v1.0 polish + refs.bib + LaTeX sync | ✓ 2026-07-17 |
| A5b | Overleaf bundle + finalize checklist | ✓ [`SUBMISSION.md`](SUBMISSION.md) · `gcp-overleaf.zip` |
| A5c | arXiv pin + TOPLAS submit | **next** (author action) |

**Out of scope for Path A:** G4 mechanization; full Python/TS parsers; VirtualSet/Python *application-domain* empirics (companions).

**In scope (added 2026-07-25):** TypeEvalPy-paired inference evaluation (§8) — final exact **513/513 (100\%)** vs Codestral Q\&A 485/513; SOTA claim on all micro-benchmark fact IDs under the suite's Outline exact-match definition.

---

## Code → formalism map (`github/gcp`)

The implementation already separates the two semantic layers TOPLAS expects:

| Formal gap | Code locus | Spec locus |
|---|---|---|
| **G1 typing / inference** | `org.twelve.gcp.inference.*` (`OutlineInferencer` + `*Inference`) | `spec/type-system.md`, `spec/parallel-constraints.md` |
| **G1 Genericable / project** | `outline/projectable/{Genericable,ProjectSession,Function,…}` | same + paper §4 |
| **G1 OEM** | `Outline#is` / `canBe` / OEMCapable dispatch | paper §3 |
| **G1 receiver-preserving `this`** | `outline/decorators/This.java`, `ThisInference`, `ThisInterpretation` | paper §5 |
| **G2 opsem** | `org.twelve.gcp.interpreter.*` (`OutlineInterpreter` + `*Interpretation`) | Appendix B (new) |
| **G3 subject reduction** | Same term evaluated under Inferencer then Interpreter | proofs in App A / B |

### Core fragment `Outline₀` (what we formalise)

Keep the calculus small enough to prove; exclude import/export, async/await, for-loops, poly-dispatch edge cases from the *formal* claim (engine may still implement them).

**In `Outline₀`:**
- literals, identifiers, `let` / assignment
- λ / application (incl. curried residual)
- records / field access
- `this` / `this{…}`
- Option arms (R8) at type level only as needed for OEM

**Out of `Outline₀` (engine-only, mentioned in limitations):**
- `import`/`export`, `async`/`await`, `for`/`for-in`
- full Poly overload resolution
- Python `py2asf` front-end (pointer only)

### Inferencer → typing-rule map (G1)

| Rule (paper) | Primary class |
|---|---|
| T-Lit | `LiteralInterpretation` / literal outlines in BuiltinTypes |
| T-Var | `IdentifierInference`, `VariableInference` |
| T-Lam / R1 | `FunctionInference`, `ArgumentInference` |
| T-App / R5 | `FunctionCallInference` + `ProjectSession` |
| T-Let / T-Assign / R2–R3 | `VariableDeclaratorInference`, `AssignmentInference` |
| T-Field / R4 | `MemberAccessorInference` (`addDefinedToBe`) |
| T-Entity | `EntityInference` |
| T-This | `ThisInference` → `This(τ_recv, τ_def)` |
| T-ThisExtend | `ExtendTypeNodeInference` / `this{…}` path |
| T-Block / T-Return | `BlockInference`, `ReturnInference`, `FunctionBodyInference` |
| Declared fence / R0 | `addDeclared` on Genericable |

### Interpreter → evaluation-rule map (G2)

| Eval rule | Primary class |
|---|---|
| E-Lit | `LiteralInterpretation` |
| E-Var | `IdentifierInterpretation`, `VariableInterpretation` |
| E-Lam | `FunctionInterpretation` → `FunctionValue` |
| E-App | `FunctionCallInterpretation` |
| E-Assign | `AssignmentInterpretation` |
| E-Field | `MemberAccessorInterpretation` |
| E-Entity | `EntityInterpretation` → `EntityValue` |
| E-This | `ThisInterpretation` |
| E-ThisExtend | with-expression / entity extension path |
| E-Block | `BlockInterpretation` |

---

## Working method (important)

1. **Code is oracle for behaviour; paper is the abstraction.** When code and paper disagree, prefer the *stable-template / fresh-session* semantics already fixed in [`SOURCES.md`](SOURCES.md); note engineering write-back as out-of-calculus (already done in §4.4).
2. **Extract, don’t re-implement.** G1–G3 drafts cite class names in footnotes/remarks for audit, then strip for submission.
3. **Prove on `Outline₀` only.** Claim: “for the core fragment realised by Inferencer∩Interpreter visitors listed above.”
4. **Submit strategy:** Finish A0 polish in parallel with G1 draft. Prefer submitting with G1 integrated + G2/G3 in appendix (or G1–G3 all in) rather than waiting for perfection — TOPLAS can request expansion in major revision.

---

## Immediate next actions

1. Draft [`g1-outline0-typing.md`](g1-outline0-typing.md) — syntax + judgement form + T-rules for `Outline₀`
2. Scaffold [`appendix-b.md`](appendix-b.md) — value grammar + big-step rules mirroring Interpreter
3. v1.0 polish track (Status blocks, cross-refs, refs.bib) — parallel
4. After G1 stable: Progress lemma statement; then G3 preservation

---

## Decision log

| Date | Decision |
|---|---|
| 2026-07-17 | Adopt Path A (TOPLAS). Defer Path B. Start G1/G2 from `github/gcp` code. |
| 2026-07-25 | Add §8 Evaluation: TypeEvalPy-paired Outline port, final exact 513/513; SOTA vs Codestral Q\&A on same fact IDs. Application-domain empirics stay in companions. |
