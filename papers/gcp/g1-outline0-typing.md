# G1 Draft: Outline₀ Typing Judgement System

> **Status**: DRAFT — extraction notes (2026-07-17)  
> **Canonical neat face**: [`FORMAL-CORE.md`](FORMAL-CORE.md) — use that for numbering and claim sentences.  
> **Role**: Code↔rule audit trail only; strip class names before TOPLAS main text.  
> **Code oracle**: `github/gcp` — `OutlineInferencer` + `*Inference`; `outline/projectable/`.

---

## 0. Judgement forms

We work with three cooperating judgements (definition-time / call-time split matches GCP):

```
Γ ⊢ e : τ                         expression typing (after template stabilisation, or for closed terms)
Γ ⊢_def e ▹ Σ                     definition-time constraint construction (produces Genericable env Σ)
Σ; τ_v ⊢_proj f ▹ τ_r | ERROR     call-time projection of a stable function template
```

Here `Σ` maps parameters (and dependent locals) to Genericable templates `C(x) = ⟨τ_e, τ_d, τ_h, τ_f⟩` as in Definition 4.1. Ordinary calls use `⊢_proj` on a *fresh copy* of `Σ`; they do not rewrite definition-time `Σ`.

**Environments.** `Γ` binds identifiers to outlines (concrete `τ` or Genericable ids). `This(τ_recv, τ_def)` is introduced only under T-MethodEntry.

---

## 1. Core syntax of Outline₀

```
e ::=
    c                            -- literal
  | x                            -- identifier
  | x -> e                       -- lambda (single formal; currying = nested λ)
  | e₁(e₂)                       -- application
  | let x = e₁; e₂               -- immutable bind (sugar for block)
  | var x = e₁; e₂               -- mutable local
  | x := e                       -- assignment to mutable slot
  | { fᵢ = eᵢ }                  -- record / entity literal
  | e.f                          -- field access
  | this                         -- receiver
  | this{ fᵢ = eᵢ }              -- copy-with-extension
  | { eᵢ ; e }                   -- block (result = last expr)

τ ::=  (as §2.2, restricted)
    ANY | NOTHING | prim | Tuple([fᵢ:τᵢ]) | Entity(n,[fᵢ:τᵢ])
  | Array(τ) | Option(τᵢ) | τ₁ → τ₂ | G[C] | This(τ_recv, τ_def)
```

**Excluded from Outline₀ (engine may implement; not in formal claim):**
`import`/`export`, `async`/`await`, `for`/`for-in`, full Poly overload selection, match exhaustiveness beyond Option elimination needed for OEM examples.

---

## 2. Definition-time rules (realise paper R0–R4)

These rules update `Σ`. They are the declarative reading of the Inferencer visitors named in remarks.

### T-Decl (R0)

```
──────────────────────────────────────────── (T-Decl)
Γ ⊢_def (x : τ) ▹ Σ[x ↦ ⟨NOTHING, τ, ANY, ANY⟩]
```

*Code:* annotation path on `Argument` / Genericable declaration fence (`declaredToBe`).

### T-Lam-Init (R1)

```
Σ₀ = Σ[x ↦ ⟨NOTHING, ε, ANY, ANY⟩]
Γ, x:G[Σ₀(x)] ⊢_def e ▹ Σ₁
──────────────────────────────────────────── (T-Lam-Init)
Γ ⊢_def (x -> e) ▹ Σ₁
```

*Code:* `FunctionInference`, `ArgumentInference`.

### T-Assign-Extend (R2)

```
Γ ⊢_def e ▹ Σ    τ = typeOf(e)
Σ' = Σ[x ↦ addExtend(Σ(x), τ)]
──────────────────────────────────────────── (T-Assign-Extend)
Γ ⊢_def (x := e) ▹ Σ'          (x a mutable parameter slot)
```

*Code:* `AssignmentInference` + `Genericable.addExtend` / join on `extendToBe`.  
*Carrier note:* Python name-rebinding is modelled as a fresh local (paper §4.6 R2), not this rule.

### T-Context (R3)

```
Γ ⊢_def e ▹ Σ    context expects τ
Σ' = Σ[x ↦ addContext(Σ(x), τ)]
──────────────────────────────────────────── (T-Context)
Γ ⊢_def (… x used where τ expected …) ▹ Σ'
```

*Code:* assignment-into-annotated / expected-type paths calling `addHasToBe`.

### T-Field-Struct (R4)

```
Γ ⊢_def e.f ▹ Σ
Σ' = Σ[root(e) ↦ addStructure(Σ(root(e)), {f : ANY})]
──────────────────────────────────────────── (T-Field-Struct)
Γ ⊢_def e.f ▹ Σ'
```

*Code:* `MemberAccessorInference` → `addDefinedToBe`.

### T-Lit / T-Var (closed)

```
──────────────────── (T-Lit)          ──────────────────── (T-Var)
Γ ⊢ c : T(c)                          Γ ⊢ x : Γ(x)
```

---

## 3. Call-time projection (realise paper R5 / Def. 4.2)

### T-App-Proj

```
Γ ⊢ f : (x -> e) with stable Σ_f
Γ ⊢ a : τ_v
Σ_f; τ_v ⊢_proj f ▹ τ_r
──────────────────────────────────────────── (T-App-Proj)
Γ ⊢ f(a) : τ_r
```

### Proj-Success

```
C = Σ(x) = ⟨τ_e, τ_d, τ_h, τ_f⟩
τ_x' = norm(τ_e ⊔ τ_v)
τ_e ≼ τ_x' ≼ τ_d ≼ (τ_h ⊓ τ_f)     (τ_d = ε ⇒ skip τ_d)
──────────────────────────────────────────── (Proj-Success)
Σ; τ_v ⊢_proj (x -> e) ▹ σ(R)       (σ = [x ↦ τ_x'], R = return template)
```

Fresh session: `Σ` is copied; definition-time `Σ` unchanged.

*Code:* `FunctionCallInference` + `ProjectSession` + `Genericable.project` / `doProject`.

### Proj-Fail

```
join undefined or validity chain fails
──────────────────────────────────────────── (Proj-Fail)
Σ; τ_v ⊢_proj f ▹ ERROR
```

### Proj-Residual (currying)

```
partial args project; unsaturated formals remain
──────────────────────────────────────────── (Proj-Residual)
Σ; τ_vs ⊢_proj f ▹ (residual function with copied unsaturated Genericables)
```

*Code:* higher-order / curried path in `Function` / `HigherOrderFunction`.

---

## 4. Receiver / receiver-preserving `this` (connects §5)

### T-MethodEntry

```
method m defined on τ_def, body e
──────────────────────────────────────────────────────── (T-MethodEntry)
Γ, this:This(τ_recv, τ_def) ⊢ e : τ
```

*Code:* method binding before `ThisInference`; decorator `org.twelve.gcp.outline.decorators.This`.

### T-This

```
Γ(this) = This(τ_recv, τ_def)
──────────────────────────────────────────── (T-This)
Γ ⊢ this : This(τ_recv, τ_def)
```

*Code:* `ThisInference`.

### T-ThisExtend (paper §5.3)

```
Γ ⊢ this : This(τ_recv, τ_def)
Γ ⊢ vᵢ : σᵢ
────────────────────────────────────────────────────────────────── (T-ThisExtend)
Γ ⊢ this{fᵢ = vᵢ} : This(τ_recv ⊕ {fᵢ:σᵢ}, τ_def)
```

---

## 5. Algorithm–judgement adequacy (to prove)

**Lemma G1.1 (Inferencer adequacy, statement only).**  
On `Outline₀` programs that stay in the success-state fragment, a terminating run of `OutlineInferencer` produces Genericable templates and call results that are instances of some derivation using the rules above (up to `norm` / OEM equivalence `≃`).

**Lemma G1.2 (Projection non-mutation).**  
If `Σ; τ_v ⊢_proj f ▹ τ_r`, then the definition-time `Σ` before and after the call are identical. (*Matches paper Theorem 4.4 session locality; code paths that write back are out of calculus — SOURCES.md.*)

---

## 6. Integration checklist (into main manuscript)

- [ ] Replace §4.6 descriptive R0–R5 with T-*/Proj-* rules (keep Algorithm 1 as operational reading)
- [ ] Add T-MethodEntry before T-ThisExtend in §5
- [ ] Soften §1.3 fifth bullet: claim classical safety **for Outline₀** after G2–G3 land
- [ ] Point Appendix B to the same expression grammar
- [ ] Keep code class names out of submission text (move to artefact README)

---

## 7. Open formal issues (track while drafting proofs)

1. Exact statement of `typeOf(e)` during incomplete fixed-point rounds (Algorithm 1 uses snapshots).
2. Higher-order backward flow (§4.5): may need an auxiliary judgement `⊢_flow` inside one `ProjectSession`.
3. Option/Poly: OEM R8 is in; runtime match elimination may wait for G2.

---

## Decision log

| Date | Note |
|---|---|
| 2026-07-17 | Initial extraction from Inferencer visitor set + paper §4/§5. |
