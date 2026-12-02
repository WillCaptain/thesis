# Appendix B. Outline₀ Operational Semantics and Classical Safety (L2)

This appendix is Layer L2 only. It does not re-prove OEM (L0) or Genericable convergence and projection soundness (L1). It uses Theorem 3.1, Theorem 4.4, Theorem 5.1, and Definitions 4.2–4.3 from the main text and Appendix A.

## B.0 Layer reminder

| Layer | Content | Proved where |
|---|---|---|
| L0 | `τ ≼ σ` — what “is” means between types | §3, App A.1–A.2 |
| L1 | `⊢_def` builds Genericable templates; `⊢_proj` checks call arguments via projection | §4, App A.3–A.10 |
| **L2** | `Γ ⊢ e : τ` and `ρ ⊢ e ⇓ v` on Outline₀ — Progress, preservation, coherence | **this appendix** |

**Premises (shared with L1).** Success-state fragment (no `ERROR`); read-only premise for width/array variance; `ρ ⊨ Γ`.

---

## B.1 Syntax and values (Outline₀)

```
e ::= c | x | x -> e | e₁(e₂)
    | let x = e₁ in e₂ | x := e
    | { fᵢ = eᵢ }ᵢ | e.f | this | this{ fᵢ = eᵢ }ᵢ | (e₁; …; eₙ)

v ::= c | ⟨λx.e, ρ⟩ | { fᵢ = vᵢ }ᵢ | unit
ρ ::= · | ρ[x ↦ v]
```

*(Mutable `var` is sugar: allocate `x` in `ρ` then use `:=`. Arrays omitted from the minimal proof core; the Array cases are identical to records with a single `elems` field under read-only variance.)*

**Runtime type.**
```
typeof(c)             = T(c)
typeof(⟨λx.e, ρ⟩)     = τ₁ → τ₂
        // closure carries its stable L1 outline
typeof({ fᵢ = vᵢ })   = { fᵢ : typeof(vᵢ) }
typeof(unit)          = UNIT
```

**Environment respect.** `ρ ⊨ Γ` iff `dom(Γ) ⊆ dom(ρ)` and `∀x. typeof(ρ(x)) ≼ Γ(x)`. When `Γ(this) = This(τ_recv, τ_def)`, we require `typeof(ρ(this)) ≼ τ_recv`.

---

## B.2 Typing rules (L2)

```
───────────── (T-Lit)      ────────────── (T-Var)
Γ ⊢ c : T(c)               Γ ⊢ x : Γ(x)

Γ, x:G[C₀] ⊢_def body ▹ Σ     Σ stable      C₀ = ⟨NOTHING,ε,ANY,ANY⟩
──────────────────────────────────────────── (T-Lam)
Γ ⊢ (x -> body) : τ_x → R
     (τ_x / R read from the stable template Σ; see §4.6.1)

Γ ⊢ e₁ : τ₁ → τ₂
Γ ⊢ e₂ : τ_v
Σ_{e₁}; τ_v ⊢_proj e₁ ▹ τ_r          (L1 judgement; success)
──────────────────────────────────────────── (T-App)
Γ ⊢ e₁(e₂) : τ_r

Γ ⊢ eᵢ : τᵢ
──────────────────────────────────────────── (T-Rec)
Γ ⊢ { fᵢ = eᵢ } : { fᵢ : τᵢ }

Γ ⊢ e : { … f:τ … }
──────────────────────────────────────────── (T-Field)
Γ ⊢ e.f : τ

Γ ⊢ e₁ : τ₁      Γ, x:τ₁ ⊢ e₂ : τ₂
──────────────────────────────────────────── (T-Let)
Γ ⊢ let x = e₁ in e₂ : τ₂

Γ ⊢ e : τ      Γ(x) defined
──────────────────────────────────────────── (T-Assign)
Γ ⊢ (x := e) : τ
     (side condition: typeof after assign stays ≼ Γ(x); success-state)

Γ ⊢ eᵢ : τᵢ      Γ ⊢ e : τ
──────────────────────────────────────────── (T-Seq)
Γ ⊢ (e₁; …; eₙ) : τ

Γ, this:This(τ_recv, τ_def) ⊢ e : τ     (τ_recv ≼ τ_def)
──────────────────────────────────────────── (T-MethodEntry)
… ⊢ method body e under receiver τ_recv

Γ(this) = This(τ_recv, τ_def)
──────────────────────────────────────────── (T-This)
Γ ⊢ this : This(τ_recv, τ_def)

Γ ⊢ this : This(τ_recv, τ_def)
Γ ⊢ eᵢ : σᵢ
──────────────────────────────────────────────────────── (T-ThisExtend)
Γ ⊢ this{ fᵢ = eᵢ } : This(τ_recv ⊕ {fᵢ:σᵢ}, τ_def)
```

---

## B.3 Evaluation rules (L2)

```
──────────── (E-Lit)     ────────────── (E-Var)     ───────────────────── (E-Lam)
ρ ⊢ c ⇓ c                ρ ⊢ x ⇓ ρ(x)               ρ ⊢ (x->e) ⇓ ⟨λx.e, ρ⟩

ρ ⊢ e₁ ⇓ ⟨λx.e, ρ₀⟩     ρ ⊢ e₂ ⇓ v₂     ρ₀[x ↦ v₂] ⊢ e ⇓ v
──────────────────────────────────────────────────────── (E-App)
ρ ⊢ e₁(e₂) ⇓ v

ρ ⊢ e₁ ⇓ v₁     ρ[x ↦ v₁] ⊢ e₂ ⇓ v₂
──────────────────────────────────────── (E-Let)
ρ ⊢ let x = e₁ in e₂ ⇓ v₂

ρ ⊢ e ⇓ v
──────────────────────────────────────── (E-Assign)
ρ ⊢ (x := e) ⇓ v          (update ρ(x) := v)

ρ ⊢ eᵢ ⇓ vᵢ                           ρ ⊢ e ⇓ {… f=v …}
──────────────────── (E-Rec)          ──────────────── (E-Field)
ρ ⊢ {fᵢ=eᵢ} ⇓ {fᵢ=vᵢ}                 ρ ⊢ e.f ⇓ v

ρ ⊢ eᵢ ⇓ _     ρ ⊢ e ⇓ v
──────────────────────────────────────── (E-Seq)
ρ ⊢ (e₁; …; eₙ) ⇓ v

ρ(this) = v_r
──────────────── (E-This)
ρ ⊢ this ⇓ v_r

ρ ⊢ this ⇓ v_r     ρ ⊢ eᵢ ⇓ vᵢ     v' = v_r ⊕ᵣ {fᵢ = vᵢ}
──────────────────────────────────────────────────────── (E-ThisExtend)
ρ ⊢ this{ fᵢ = eᵢ } ⇓ v'
```

**Agreement of `⊕` and `⊕ᵣ`.** For records, `typeof(v ⊕ᵣ {fᵢ=vᵢ}) = typeof(v) ⊕ {fᵢ:typeof(vᵢ)}` up to OEM equivalence `≃` (field-wise override; untouched fields preserved). This is the only bridge lemma L2 needs from the algebra of §5.4.

---

## B.4 Theorem P (Progress)

**Theorem P.** If `Γ ⊢ e : τ` and `ρ ⊨ Γ`, then either `e` is already a value, or there exists `v` such that `ρ ⊢ e ⇓ v`.

*Proof.* By induction on the derivation of `Γ ⊢ e : τ`.

- **T-Lit / values.** Immediate: `e` is a value (or `ρ ⊢ c ⇓ c` by E-Lit).
- **T-Var.** `ρ ⊨ Γ` gives `x ∈ dom(ρ)`, so E-Var applies.
- **T-Lam.** E-Lam always applies; result is a closure value.
- **T-Rec.** IH on each `eᵢ` yields `vᵢ`; E-Rec applies.
- **T-Field.** By IH, `ρ ⊢ e ⇓ v`. Typing gives `Γ ⊢ e : {…f:τ…}`, so by the IH of Theorem T on the subterm (or, equivalently, by the invariant that successful evaluation of a record-typed term yields a record value — discharged together with T below; see Remark B.1) we have `v = {…f=v_f…}`. E-Field applies.
- **T-Let / T-Seq / T-Assign / T-This.** Direct from IH + the matching E-rule; `ρ ⊨ Γ` supplies `this` when needed.
- **T-ThisExtend.** IH on `this` and each `eᵢ`; E-ThisExtend applies.
- **T-App.** By IH, `ρ ⊢ e₁ ⇓ v₁` and `ρ ⊢ e₂ ⇓ v₂`. Typing requires a successful L1 projection `Σ; τ_v ⊢_proj e₁ ▹ τ_r`. On the success-state fragment, a projected function outline is realised by a closure (T-Lam / stable Σ); hence `v₁ = ⟨λx.e, ρ₀⟩`. E-App reduces the body under `ρ₀[x ↦ v₂]`. The extended environment still respects the body’s context because Theorem 4.4 guarantees `τ_v` satisfies the parameter template, so `typeof(v₂) ≼` the formal’s required shape, and we may re-establish `ρ₀[x ↦ v₂] ⊨ Γ_body`. IH on the body yields a result value.

Thus every typed Outline₀ term evaluates. QED.

**Remark B.1 (joint induction).** Progress for field projection and preservation for record shapes are proved by mutual induction on typing derivations in the standard way: the Progress case for T-Field appeals to the Preservation IH on the subterm `e`, and the Preservation case for E-Field appeals to the Progress IH only insofar as evaluation of `e` has already been obtained from Progress on that subterm. We present them as separate theorems for readability; the inductions are simultaneous.

---

## B.5 Theorem T (Type preservation)

**Theorem T.** If `Γ ⊢ e : τ`, `ρ ⊨ Γ`, and `ρ ⊢ e ⇓ v`, then `typeof(v) ≼ τ`.

*Proof.* By induction on the derivation of `ρ ⊢ e ⇓ v`, using the unique typing rule that could have derived `Γ ⊢ e : τ`.

- **E-Lit.** `typeof(c) = T(c)`; T-Lit gives `τ = T(c)`; reflexivity (OEM R1).
- **E-Var.** `ρ ⊨ Γ` gives `typeof(ρ(x)) ≼ Γ(x) = τ`.
- **E-Lam.** The closure’s outline is exactly the L1 stable function type assigned by T-Lam; reflexivity.
- **E-Rec.** IH on each field; R5 (width/depth) assembles `typeof({fᵢ=vᵢ}) ≼ {fᵢ:τᵢ}`.
- **E-Field.** Evaluation gives `v_rec = {…f=v_f…}` with result `v_f`. Typing was T-Field from `Γ ⊢ e : {…f:τ…}`. IH on `e` yields `typeof(v_rec) ≼ {…f:τ…}`, hence `typeof(v_f) ≼ τ` by the field-wise reading of OEM on records (Lemma 4.1 / App A.4).
- **E-Let.** IH on `e₁` gives `typeof(v₁) ≼ τ₁`. Then `ρ[x↦v₁] ⊨ (Γ,x:τ₁)`, so IH on `e₂` gives the claim.
- **E-Assign / E-Seq / E-This.** Immediate from IH / `ρ ⊨ Γ`.
- **E-ThisExtend.** See Theorem T-this (specialised form of the same argument).
- **E-App.** `v₁ = ⟨λx.body, ρ₀⟩`, `v₂` the argument, body evaluates to `v`. Typing used T-App with successful `Σ; τ_v ⊢_proj e₁ ▹ τ_r` and `τ = τ_r`. By Theorem 4.4 (L1), the canonical projected parameter type covers `τ_v` and satisfies `requiredShape`, and the specialised return outline is `τ_r`. The body is typed under that specialised context at result `τ_r`; IH on the body evaluation yields `typeof(v) ≼ τ_r`.

QED.

---

## B.6 Theorem T-this (Runtime receiver retention)

**Theorem T-this.** If `Γ ⊢ this{fᵢ = eᵢ} : This(τ_recv ⊕ {fᵢ:σᵢ}, τ_def)` by T-ThisExtend, `ρ ⊨ Γ`, and `ρ ⊢ this{fᵢ = eᵢ} ⇓ v`, then `typeof(v) ≼ τ_recv`.

*Proof.*

1. E-ThisExtend gives `v = v_r ⊕ᵣ {fᵢ = vᵢ}` where `ρ ⊢ this ⇓ v_r` and `ρ ⊢ eᵢ ⇓ vᵢ`.
2. T-This and `ρ ⊨ Γ` give `typeof(v_r) ≼ τ_recv`.
3. Theorem T on each `eᵢ` gives `typeof(vᵢ) ≼ σᵢ`.
4. By agreement of `⊕` / `⊕ᵣ`,  
   `typeof(v) ≃ typeof(v_r) ⊕ {fᵢ:typeof(vᵢ)} ≼ τ_recv ⊕ {fᵢ:σᵢ}`  
   (monotonicity of `⊕` in field types under OEM; §5.4).
5. Theorem 5.1 (L1/static) gives `(τ_recv ⊕ {fᵢ:σᵢ}) ≼ τ_recv`.
6. Transitivity (Theorem 3.1) yields `typeof(v) ≼ τ_recv`.

QED.

**Corollary (runtime chain-wide).** Under repeated E-App of methods returning `this{…}`, Theorem T-this + Theorem 3.1 reproduce Corollary 5.2 at runtime: after `k` steps, `typeof(v_k) ≼ τ_recv`.

---

## B.7 Theorem C (Projection–evaluation coherence)

**Theorem C.** Suppose
1. `Σ` is a stable definition-time template for `e_f`,
2. `Σ; τ_v ⊢_proj e_f ▹ τ_r` (L1 success),
3. `Γ ⊢ e_f(a) : τ_r` by T-App with `Γ ⊢ a : τ_v`,
4. `ρ ⊨ Γ` and `ρ ⊢ e_f(a) ⇓ v_r`.

Then `typeof(v_r) ≼ τ_r`.

*Proof.* Immediate specialisation of Theorem T to the T-App / E-App case, using Theorem 4.4 to justify that the body’s specialised result outline is exactly `τ_r` and that `typeof(ρ(a))` (from `Γ ⊢ a : τ_v` + T on `a`, or directly from `ρ ⊨ Γ` when `a` is a value) meets the projected parameter obligation. No additional L1 machinery is required. QED.

---

## B.8 What this appendix does *not* claim

- L2 for modules, `async`, Poly overload selection, or Lazy inter-pass placeholders.
- Replacing Theorem 4.4: projection soundness remains an L1 theorem; C only *uses* it.
- Mechanized proofs.
