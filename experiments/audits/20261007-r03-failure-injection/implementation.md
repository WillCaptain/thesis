# R03 implementation record

**Captured:** 2026-10-07T00:12:31Z  
**Entitir:** `a49b6feb4c0afa838e16253a4e16b1519e799163`  
**Live worlds:** not written.

## Added

| Type | Path |
|---|---|
| Runner | `application/.../ReleaseFailureInjectionTest.java` |
| Phases | PARSE, INFER, PUBLISHED_BUILD, DDL, POLICY, STAGING_TEST, PROMOTION, EVENT, ROLLBACK |
| Extras | revoke bypass check; pinned production / promote interleave |

## Oracle (per failed phase)

After v1 live + inject on second publish/promote:

1. `productionVersion == 1` and same `productionWorld` instance  
2. Schema key set unchanged (no Location)  
3. Inserted Equipment row still countable  
4. Decision template count unchanged  
5. `markWentLive` count unchanged; EVENT fails before wire increment  

## Gaps

- Default promote still shares repository (R01 fact).  
- POLICY/PARSE/INFER harness approximations — see matrix notes.  
- R04 formal pilot waits on R02 human labels.
