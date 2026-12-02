#!/usr/bin/env python3
"""Acquire public sources once, retaining exact bytes and provenance (never nightly)."""
import hashlib
import json
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
out = ROOT / 'datasets/brick-1.4.4/raw'
out.mkdir(parents=True, exist_ok=True)
sources = [(f'Brick-{v}.ttl', f'https://brickschema.org/schema/{v}/Brick.ttl', 'ontology', v, 'BSD-3-Clause')
           for v in ('1.4.4', '1.4.3', '1.4.2')]
sources += [(f'bldg{i}.ttl', f'https://brickschema.org/ttl/mortar/bldg{i}.ttl', 'instance',
             'official resource URL; content frozen by SHA-256', 'NOASSERTION: model-specific license not yet verified')
            for i in (1, 2, 3)]
sources += [('Brick-LICENSE', 'https://raw.githubusercontent.com/BrickSchema/Brick/v1.4.4/LICENSE',
             'license', 'v1.4.4', 'BSD-3-Clause')]
records = []
for name, url, role, version, license_id in sources:
    path = out / name
    if path.exists():
        raise SystemExit(f'Refusing to overwrite {path}; inspect or use the existing source lock.')
    with urllib.request.urlopen(url, timeout=60) as response:
        data = response.read()
        content_type = response.headers.get('Content-Type', '')
        if name.endswith('.ttl') and (b'@prefix' not in data[:5000] or 'html' in content_type):
            raise ValueError(f'Not a Turtle artifact: {url}')
        records.append({'path': str(path.relative_to(ROOT)), 'url': url, 'resolved_url': response.url,
                        'role': role, 'version': version, 'license': license_id,
                        'retrieved_at_utc': datetime.now(timezone.utc).isoformat(),
                        'sha256': hashlib.sha256(data).hexdigest(), 'bytes': len(data),
                        'etag': response.headers.get('ETag'), 'last_modified': response.headers.get('Last-Modified')})
    path.write_bytes(data)
    print(name, len(data), flush=True)
(out.parent / 'sources.lock.json').write_text(json.dumps(records, indent=2) + '\n')
