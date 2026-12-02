#!/usr/bin/env python3
"""Acquire WatDiv v0.6 tarball once. Refuses to overwrite."""
import hashlib, json, urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
out = ROOT / 'datasets/watdiv-0.6/raw'
out.mkdir(parents=True, exist_ok=True)
path = out / 'watdiv_v06.tar'
if path.exists():
    raise SystemExit(f'Refusing to overwrite {path}')
url = 'https://dsg.uwaterloo.ca/watdiv/watdiv_v06.tar'
req = urllib.request.Request(url, headers={'User-Agent': 'thesis-fetch-watdiv/1.0'})
with urllib.request.urlopen(req, timeout=180) as response:
    data = response.read()
    rec = {
        'path': str(path.relative_to(ROOT)), 'url': url, 'resolved_url': response.url,
        'role': 'generator', 'note': 'WatDiv v0.6 source tarball',
        'license': 'NOASSERTION: citation required; software as-is; SPDX not stated',
        'advertised_md5': '9eac247dfdec044d7fa0141ea3ad361f',
        'retrieved_at_utc': datetime.now(timezone.utc).isoformat(),
        'sha256': hashlib.sha256(data).hexdigest(), 'md5': hashlib.md5(data).hexdigest(),
        'bytes': len(data), 'etag': response.headers.get('ETag'),
        'last_modified': response.headers.get('Last-Modified'),
    }
path.write_bytes(data)
if rec['md5'] != rec['advertised_md5']:
    raise SystemExit(f'MD5 mismatch: got {rec["md5"]}')
print('watdiv_v06.tar', rec['bytes'], rec['md5'], flush=True)
(out.parent / 'sources.lock.json').write_text(json.dumps([rec], indent=2) + '\n')
