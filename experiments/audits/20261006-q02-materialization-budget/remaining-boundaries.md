# Q02 remaining boundaries

1. **Triple vs single cap.** Only `input_scan` is enforced. `retained_peak` and `output_count` are not separately metered.
2. **COUNT ≠ snapshot.** A concurrent insert between COUNT and `findAll` can still load more rows than B. Not tested.
3. **`cancel_timeout`.** Not in this matrix.
4. **SQL GROUP BY / SQL aggregates.** Never call the client checkpoint; do not claim the database cannot be large.
5. **Small `take` vs unbounded source.** SQL `COUNT` of a limited spec can be ≤ B even when the unlimited table is > B. Forced in-memory (`runInMemory`) still counts the unbounded source before `take`, matching `EvalFilterSelectionTest`.
6. **Scale.** Fixture N=8 and Brick 63 Point are below the default 10000. Q03 owns the RQ2 pilot; this pack does not close ISSUE-002.
7. **`each`/`reduce`.** Share the checkpoint; no dedicated B−1/B/B+1 rows in `MaterializationBudgetContractTest`.
