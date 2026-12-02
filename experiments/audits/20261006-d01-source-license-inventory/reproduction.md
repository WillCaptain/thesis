# D01 reproduction (read-only)

Do **not** re-download over locked files. Verify identity:

```bash
python3 - <<'PY'
import json, hashlib
from pathlib import Path
root = Path("experiments/datasets/brick-1.4.4")
lock = json.loads((root/"sources.lock.json").read_text())
for rec in lock:
    p = Path("experiments")/rec["path"]
    data = p.read_bytes()
    assert hashlib.sha256(data).hexdigest() == rec["sha256"], rec["path"]
    assert len(data) == rec["bytes"], rec["path"]
print("all lock checksums match")
PY
```

Optional: HTTP HEAD the official URLs and compare `ETag` to `sources.lock.json`. A matching ETag confirms the origin still serves the frozen bytes; a mismatch is an origin drift signal, **not** permission to replace the lock.

Spider/BIRD remain outside the thesis git tree. Point Entitir tests at local dirs only when those profiles are explicitly enabled.
