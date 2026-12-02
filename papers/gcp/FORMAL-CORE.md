# Formal Core for TOPLAS (Outline₀)

> **Status**: DRAFT — Path A canonical formal package (2026-07-17)  
> **Principle**: Keep verification *layered, small, and non-overlapping*.  
> **Manuscript role**: Source of truth for classical safety on Outline₀; merge into §4.6 / §5 / Appendix A–B.  
> **Working drafts**: [`g1-outline0-typing.md`](g1-outline0-typing.md), [`appendix-b.md`](appendix-b.md) — detailed extraction notes; this file is the neat face.

---

## 0. Design of the verification (read this first)

We separate **three layers**. Each layer has its own judgements and theorems. No layer re-proves another.

| Layer | One-line meaning | Judgements | What is proved | Paper home |
|---|---|---|---|---|
| **L0** | What **`is`** means between types | `τ ≼ σ` (OEM) | Preorder, open extension | §3, App A.1–A.2 |
| **L1** | GCP inference: build templates + check calls | `⊢_def`, `⊢_proj`, Algorithm 1 | Monotonicity, convergence, projection soundness, order-independence | §4, App A.3–A.10 |
| **L2** | Classical safety of Outline₀ programs (not “how Outline hosts GCP”) | `Γ ⊢ e : τ`, `ρ ⊢ e ⇓ v` | Progress, type preservation, projection–runtime coherence | §4.6.1 / §4.8.1 / §5 / **App B** |

**Carrier vs L2.** Outline as GCP’s carrier language is §2. L2 assumes that carrier and proves safety for the core fragment Outline₀ only.

**Non-goals (kept explicit, never mixed into L2 claims):**
- full Outline surface (modules, async, Poly overload selection)
- engineering write-back from projection sessions into definition templates
- mechanization (G4 / Path B)

**Success-state fragment.** All L1/L2 theorems are stated on runs that never enter `ERROR` (Definition 4.3), under the read-only premise for width/array variance (§3).

```
                    ┌──────────── L0 OEM ≼ ────────────┐
                    │  Thm 3.1 preorder · Prop 3.2 open │
                    └───────────────┬──────────────────┘
                                    │ used by
              ┌─────────────────────┼─────────────────────┐
              ▼                     ▼                     ▼
     ┌──────────────┐    ┌──────────────────┐    ┌──────────────────┐
     │ L1 Genericable│    │ L1 Projection    │    │ L2 Typing Γ⊢e:τ  │
     │ ⊢_def · Σ     │───▶│ ⊢_proj · fresh   │───▶│ + Eval ρ⊢e⇓v     │
     │ Thm 4.1–4.3   │    │ Thm 4.4–4.5      │    │ Thm P, T, C      │
     │ Thm 4.6–4.7   │    │                  │    │ (this document)  │
     └──────────────┘    └──────────────────┘    └──────────────────┘
                                    │
                                    ▼
                         Thm 5.1 / Cor 5.2 (static)
                         + Thm T-this (runtime lift)
```

---

## 1. Outline₀ syntax (one grammar, shared by L1 and L2)

```
e ::= c | x | x -> e | e₁(e₂)
    | let x = e₁ in e₂ | var x = e₁ in e₂ | x := e
    | { fᵢ = eᵢ }ᵢ | e.f | this | this{ fᵢ = eᵢ }ᵢ | (e₁; …; eₙ)

τ ::= ANY | NOTHING | prim | #c
    | { fᵢ : τᵢ }ᵢ | Entity(n, { fᵢ : τᵢ }ᵢ) | Array(τ)
    | Option(τ₁,…,τₙ) | τ₁ → τ₂ | G[C] | This(τ_recv, τ_def)

C ::= ⟨τ_e, τ_d, τ_h, τ_f⟩          -- Genericable slots (§4.2)
v ::= c | ⟨λx.e, ρ⟩ | { fᵢ = vᵢ }ᵢ | [vᵢ] | unit
ρ ::= · | ρ[x ↦ v]
```

**Out of Outline₀:** `import`/`export`, `async`/`await`, `for`, Poly overload selection, Lazy placeholders.

---

## 2. Judgements (minimal set)

| Symbol | Reading | Layer |
|---|---|---|
| `τ ≼ σ` | OEM subtype | L0 |
| `Γ ⊢_def e ▹ Σ` | definition-time constraint construction | L1 |
| `Σ; τ_v ⊢_proj e_f ▹ τ_r` | successful call-time projection (fresh session) | L1 |
| `Σ; τ_v ⊢_proj e_f ▹ ERROR` | failed projection | L1 |
| `Γ ⊢ e : τ` | expression typing (uses stable Σ when needed) | L2 |
| `ρ ⊢ e ⇓ v` | big-step evaluation | L2 |
| `ρ ⊨ Γ` | environment respects typing context | L2 |

**Slot operators (L1 only):**
```
requiredShape(C)  := τ_h ⊓ τ_f
valueCoverage(C)  := τ_e
addExtend / addDeclared / addContext / addStructure   -- §4.3
```

**Validity chain (projection success):**
```
τ_e ≼ τ_x' ≼ τ_d ≼ requiredShape(C)     if τ_d ≠ ε
τ_e ≼ τ_x' ≼ requiredShape(C)            if τ_d = ε
where τ_x' = norm(τ_e ⊔ τ_v)
```

---

## 3. L2 typing rules (neat core)

Only rules needed for Progress / Preservation. Definition-time `⊢_def` realises paper R0–R4 and is unchanged in spirit from §4.6; we state the *expression* judgement cleanly here.

### 3.1 Basics

```
───────────── (T-Lit)       ────────────── (T-Var)
Γ ⊢ c : T(c)                Γ ⊢ x : Γ(x)
```

### 3.2 Functions and projection

```
Γ, x:G[C₀] ⊢_def e ▹ Σ      C₀ = ⟨NOTHING,ε,ANY,ANY⟩
Σ stable for (x -> e)
──────────────────────────────────────── (T-Lam)
Γ ⊢ (x -> e) : G[Σ]→R

Γ ⊢ e₁ : τ₁→τ₂
Γ ⊢ e₂ : τ_v
Σ_{e₁}; τ_v ⊢_proj e₁ ▹ τ_r
──────────────────────────────────────── (T-App)
Γ ⊢ e₁(e₂) : τ_r
```

*(T-Lam packages definition-time construction; T-App is the only call rule — projection is never an in-place update of Σ.)*

### 3.3 Data and control

```
Γ ⊢ eᵢ : τᵢ
──────────────────────────────────────── (T-Rec)
Γ ⊢ { fᵢ = eᵢ } : { fᵢ : τᵢ }

Γ ⊢ e : { …, f:τ, … }
──────────────────────────────────────── (T-Field)
Γ ⊢ e.f : τ

Γ ⊢ e₁ : τ₁     Γ, x:τ₁ ⊢ e₂ : τ₂
──────────────────────────────────────── (T-Let)
Γ ⊢ let x = e₁ in e₂ : τ₂

Γ ⊢ eᵢ : τᵢ     Γ ⊢ e : τ
──────────────────────────────────────── (T-Seq)
Γ ⊢ (e₁; …; eₙ) : τ
```

### 3.4 receiver-preserving `this`

```
──────────────────────────────────────────────── (T-MethodEntry)
Γ, this:This(τ_recv, τ_def) ⊢ e : τ
     (when typechecking body of method defined on τ_def,
      invoked on receiver of type τ_recv ≼ τ_def)

Γ(this) = This(τ_recv, τ_def)
──────────────────────────────────────── (T-This)
Γ ⊢ this : This(τ_recv, τ_def)

Γ ⊢ this : This(τ_recv, τ_def)
Γ ⊢ eᵢ : σᵢ
──────────────────────────────────────────────────────── (T-ThisExtend)
Γ ⊢ this{ fᵢ = eᵢ } : This(τ_recv ⊕ {fᵢ:σᵢ}, τ_def)
```

`⊕` as in §5.4 (width preservation + narrowing covariance).

---

## 4. L2 evaluation rules (neat core)

```
──────────── (E-Lit)     ────────────── (E-Var)     ───────────────────── (E-Lam)
ρ ⊢ c ⇓ c                ρ ⊢ x ⇓ ρ(x)               ρ ⊢ (x->e) ⇓ ⟨λx.e, ρ⟩

ρ ⊢ e₁ ⇓ ⟨λx.e, ρ₀⟩     ρ ⊢ e₂ ⇓ v₂     ρ₀[x ↦ v₂] ⊢ e ⇓ v
──────────────────────────────────────────────────────── (E-App)
ρ ⊢ e₁(e₂) ⇓ v

ρ ⊢ eᵢ ⇓ vᵢ                           ρ ⊢ e ⇓ {…,f=v,…}
──────────────────── (E-Rec)          ──────────────── (E-Field)
ρ ⊢ {fᵢ=eᵢ} ⇓ {fᵢ=vᵢ}                 ρ ⊢ e.f ⇓ v

ρ(this)=v_r                           ρ ⊢ this ⇓ v_r    ρ ⊢ eᵢ ⇓ vᵢ
──────────────── (E-This)             v' = v_r ⊕ᵣ {fᵢ=vᵢ}
                                      ──────────────────────────── (E-ThisExtend)
                                      ρ ⊢ this{fᵢ=eᵢ} ⇓ v'
```

`⊕ᵣ` = runtime field override (width-preserving).

**Runtime type** `typeof(v)` (definitional):
```
typeof(c)           = T(c)
typeof(⟨λx.e,ρ⟩)    = the outline of that closure’s stable template (from L1)
typeof({fᵢ=vᵢ})     = { fᵢ : typeof(vᵢ) }
typeof([vᵢ])        = Array(⊔ᵢ typeof(vᵢ))
typeof(unit)        = UNIT
```

**Environment respect:** `ρ ⊨ Γ` iff `∀x∈dom(Γ). typeof(ρ(x)) ≼ Γ(x)` (and `this` matches `This(τ_recv,_)` when bound).

---

## 5. Metatheorems (clean numbering for TOPLAS)

Existing L0/L1 results keep their paper numbers. New L2 results use **P / T / C** so they never collide with Theorems 4.x.

### Already in the manuscript (L0 / L1) — do not renumber

| Id | Statement (short) |
|---|---|
| Thm 3.1 | OEM preorder |
| Prop 3.2 | Open extensibility |
| Lem 4.1 | Structural meet field interpretation |
| Thm 4.1–4.3 | Monotonicity; local / global convergence |
| Thm 4.4 | Conditional **projection** soundness |
| Thm 4.5 | Projection termination |
| Thm 4.6–4.7 | Multi-module convergence; order-independence |
| Thm 5.1 / Cor 5.2 | Static receiver-preserving `this` preservation / chain-wide |

### New L2 package (Outline₀ only)

**Theorem P (Progress).**  
If `Γ ⊢ e : τ` and `ρ ⊨ Γ`, then either `e` is a value, or there exists `v` such that `ρ ⊢ e ⇓ v`.  
*(Well-typed Outline₀ terms do not get stuck.)*

**Theorem T (Type preservation / subject reduction).**  
If `Γ ⊢ e : τ`, `ρ ⊨ Γ`, and `ρ ⊢ e ⇓ v`, then `typeof(v) ≼ τ`.

**Theorem T-this (Runtime receiver retention).**  
If `Γ ⊢ this{fᵢ=eᵢ} : This(τ_recv ⊕ …, τ_def)` via T-ThisExtend, `ρ ⊨ Γ`, and `ρ ⊢ this{fᵢ=eᵢ} ⇓ v`, then `typeof(v) ≼ τ_recv`.  
*(Runtime lift of Theorem 5.1; Cor 5.2 lifts by induction as before.)*

**Theorem C (Projection–evaluation coherence).**  
If `Σ` is a stable definition-time template for `e_f`, `Σ; τ_v ⊢_proj e_f ▹ τ_r` (success), `ρ ⊨ Γ`, `Γ ⊢ e_f(a) : τ_r` by T-App with `Γ ⊢ a : τ_v`, and `ρ ⊢ e_f(a) ⇓ v_r`, then `typeof(v_r) ≼ τ_r`.

**Lemma Adeq (optional, artefact-facing).**  
On Outline₀ success-state programs, a terminating Inferencer run realises some `⊢_def` / `⊢_proj` derivation (up to `≃`). *Keep in artefact notes or App A; not required for TOPLAS main claim if Theorems P/T/C are proved on the calculus.*

---

## 6. Proof obligations (neat checklist)

Prove in this order. Each step cites only prior layers.

| # | Obligation | Depends on | Home |
|---|---|---|---|
| 1 | OEM rules closed; Thm 3.1 | — | App A.2 ✓ |
| 2 | Slot updates monotone; Thm 4.1–4.3 | L0 | App A.3–A.6 ✓ |
| 3 | Proj-Success ⇒ validity chain; Thm 4.4 | L0, Def 4.2 | App A.8 ✓ |
| 4 | T-App uses only fresh Σ copies | Def 4.2 | Lem G1.2 / App A.8 ✓ |
| 5 | **Theorem P** by induction on `Γ ⊢ e : τ` | E-rules total on typed forms | App B ✓ draft |
| 6 | **Theorem T** by induction on `⇓` (mutual with P) | typeof clauses, OEM | App B ✓ draft |
| 7 | **Theorem T-this** | T, ⊕/⊕ᵣ agreement, Thm 5.1 | App B ✓ draft |
| 8 | **Theorem C** | T, Thm 4.4 | App B ✓ draft |

---

## 7. What goes where in the manuscript

| Material | Location |
|---|---|
| L0 OEM | §3 (keep) |
| L1 Genericable + projection + Algorithm 1 | §4 (keep); replace descriptive R0–R5 with T-Lam / T-App + pointer to App B for P/T |
| L2 rules (short) | New §4.6.1 “Outline₀ typing and evaluation” (~1–1.5 pp) OR compact figure + App B |
| Theorems P, T, T-this, C | End of §4.8 + §5.5 (T-this next to Thm 5.1); proofs in App B |
| Full rule lists | Appendix B |
| Code class map | Artefact README only — **never** in TOPLAS main text |

---

## 8. Claim sentences (use these verbatim in §1.3 / §9)

**Do say:**
> For the core fragment Outline₀, we give a typing judgement `Γ ⊢ e : τ` and a big-step semantics `ρ ⊢ e ⇓ v`, and prove Progress, type preservation, runtime receiver retention for `this{…}`, and projection–evaluation coherence, under the success-state and read-only premises.

**Do not say:**
> GCP is a fully verified general-purpose type system for all of Outline / Python.

**Keep:**
> Theorem 4.4 is *projection* soundness of the inference framework; Theorems P/T/C are the classical safety package for Outline₀.

---

## 9. Merge plan (execution order)

1. Freeze this file as the formal SSOT (rules may tighten; numbering of P/T/C stays).
2. Insert §4.6.1 summary + theorem statements into `04-gcp.md` / `05-receiver-preserving-this.md`.
3. Expand `appendix-b.md` to full proofs of P → T → T-this → C.
4. Retire code remarks from submission text; keep map in [`PATH-A-TOPLAS.md`](PATH-A-TOPLAS.md).
5. v1.0 polish + refs.bib → arXiv → TOPLAS.

---

## Decision log

| Date | Note |
|---|---|
| 2026-07-17 | Created neat layered formal core (L0/L1/L2). New L2 theorems numbered P/T/T-this/C to avoid collision with 4.x. |
| 2026-07-17 | Clarified: L2 ≠ “how Outline represents GCP” (that is §2 carrier). App B proofs P→T→T-this→C drafted. |
