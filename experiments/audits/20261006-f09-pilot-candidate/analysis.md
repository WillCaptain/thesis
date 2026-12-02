# F09 — seal S0 pilot candidate (not S4 formal freeze)

**Candidate:** `candidate-manifest.json` (`20261006-s0-pilot-candidate`)  
**Depends on:** F08 PASS (`experiments/audits/20261006-f08-full-regression/`)

## What is sealed

- Repository HEADs at seal time (see manifest)
- Disposable rebuild path from `20261006-f08-full-regression-inputs` + entitir ExperiencePlan infer-lock fix
- Default-offline regression verdict PASS with classified externals
- Optional `postgres-local` evidence from F07

## Explicit non-claims

- **Not** S4 joint formal freeze for RQ2/RQ4 denominators
- Spider/BIRD / live-LLM / online Host not accepted as green by omission
- Live Brick world identity is separate from this candidate

## Rebuild

Follow `candidate-manifest.json` → `rebuild.steps`.
