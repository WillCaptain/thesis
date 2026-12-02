# A04 implementation record

**Captured:** 2026-10-07T00:03:47Z  
**Live worlds / production keys:** not written / not provisioned.

## Observed common contract

| Layer | Location | Version / enable |
|---|---|---|
| Names | `AippInvocationIdentityContract` | `verified-request-v1`, header `X-Aipp-Invocation-Identity` |
| SDK | `shared/aipp-invocation-java` | RS256 compact JWS; ≤60s lifetime; Postgres replay claims |
| Host | `ones/world-one` `VerifiedInvocationAdapter` | `world-one.invocation.enabled` |
| App | `entitir/world-entitir` `EntitirInvocationIdentity` | `entitir.invocation.enabled` |
| Harness | `entitir/integration-tests/recovery-boundary` | source reactor; mock IdP/function clients |

## Verification run (this pack)

- Shared: InvocationEvidence + PostgresInvocationReplayStore (6/6 with `AIPP_REPLAY_TEST_URL`) + HTTP/transport senders.
- Ones: InvocationIdentityDispatchGate / VerifiedInvocationAdapter / LifecycleInvocationTransport.
- Entitir: RecoverySignedMvc / RecoveryApprovalIdentity.
- E2E local: HostRecoveryBoundaryTest — signed proxy, ADMIN revoke/regrant, approve does not execute, review token single-use (409), function deny blocks forward.

## Gaps left open

1. Real identity-provider and function-authority (harness uses mocks).
2. Production key files, trust rotation ops, deployed proxy byte fidelity.
3. Multi-replica review tokens (process-local; fail closed across replicas).
4. Formal RQ3 pilot scale → A06 after A05 baselines.

No new Entitir product code in this pack; A04 is cross-repo evidence against existing opt-in implementation.
