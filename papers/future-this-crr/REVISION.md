# Revision backlog

**Paper:** `latex/` · **Date:** 2026-08-01

## Our judgment (not rubber-stamp the review)

| Ask | Do? | Why |
|-----|-----|-----|
| 1–2 pp Outline manual | **~1 page nutshell, not 2** | Carrier must be readable; full language ref is out of scope |
| Appendix with real snippets | **Yes** | Makes LOC table honest |
| Full performance study | **No** — short discussion only | Claim is extensibility; allocation class = wrap/`map` |
| Re-prove GCP | **No** | Companion owns metatheory; show negative diagnostics |

## Done in this pass

- [x] §3.3 Outline in a nutshell (~1 page)  
- [x] Appendix A: Path A / Path B / JS artifacts + LOC protocol + Θ(N)  
- [x] Negative-test diagnostics quoted in §Eval  
- [x] Path B scaling argument in §Eval  
- [x] §Discussion: allocation/performance + operator FAQ  
- [x] Deepen Scala Factory; complementary algebras sentence  
- [x] Sharpen intro: static self types fail because `map` allocates  

## Still optional (wait for other reviews)

- Live JDK Gatherers demo  
- Broader negative corpus  
- Head-to-head throughput vs Reactor  
