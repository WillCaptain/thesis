# A03 analysis

**Captured:** 2026-10-06T23:56:13Z  
**Entitir:** `0edef499792ca29d4833d5c723b808d2bd7fc60d`  
**ISSUE-003 remains OPEN.**

Ordinary and recovered resume paths are separated. With `withResumeRequiresPrincipal()` (or env), label-only resume is denied; Principal resume requires current WRITE before callback I/O; revoke blocks both paths; ADMIN approve after restart rebuild does not execute. Engine param/concurrent/audit regressions still pass.

Not formal RQ3. Cross-Host binding and default-on flag remain A04 / deployment. See `implementation.md` and `recovery-attack-matrix.json`.
