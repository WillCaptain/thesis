# A03 implementation record

**Captured:** 2026-10-06T23:56:13Z  
**Entitir:** `0edef499792ca29d4833d5c723b808d2bd7fc60d`  
**Live worlds:** not written.

## Added / changed

| Type | Path |
|---|---|
| Flag | `ENTITIR_RESUME_REQUIRE_PRINCIPAL` / `OntologyWorld.withResumeRequiresPrincipal()` |
| Entry | `resumeAction(id, params, Principal)` — WRITE + action hook + `EntitirAuthContext.runAs` |
| Label deny | `resumeAction(id, params, String)` → `AuthorizationDeniedException(label_only_resume)` when flag |
| Decision guard | ordinary suspension `beforeResume` prefers AuthContext principal over suspending `by` |
| Recovered guard | approve-time `beforeResume` skips missing resume principal; resume-time rechecks WRITE when AuthContext bound |
| Test | `ResumeReauthContractTest` (ordinary + recovered handoff) |

## Tests (this pack)

| Suite | Result |
|---|---|
| ResumeReauthContractTest | 2 / 0 fail |
| RecoveredActionApprovalTest | 4 / 0 fail |
| RecoveryAuditTest | 3 / 0 fail |
| ResumptionParameterContractTest | 5 / 0 fail |

## Remaining gaps (ISSUE-003)

1. Default still allows label-only resume (`ENTITIR_RESUME_REQUIRE_PRINCIPAL` unset).
2. Cross-Host signed identity / replay / release bind → A04.
3. Host/AIP resume routes may still call the label API unless they opt into the Principal overload.
4. Formal RQ3 attack scale → A06 / G03.

Approve remains zero side effects; concurrent claim and param contract stay engine-owned.
