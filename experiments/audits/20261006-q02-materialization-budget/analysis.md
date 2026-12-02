# Q02 analysis

Client `input_scan` now shares `STREAM_SAFETY_LIMIT` on interpreter `group_by`, `to_list`, `each`, `reduce`, `evalFilter` LazySet loads, and chains with explicit `take()`. Overflow is `STREAMING_OVERFLOW` with no partial list.

ISSUE-002 **remains OPEN**: the implemented cap is still a single `input_scan` COUNT, not the Q01 triple `(B_in, B_ret, B_out)`; COUNT is not a snapshot under concurrent insert; cancel/timeout is untested; Brick scale coverage is Q03.

This is engine regression + contract tests, not a formal RQ2 result.
