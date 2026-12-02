#!/usr/bin/env python3
"""Acquire LUBM UBA 1.7 inputs once. Refuses to overwrite existing raw files."""
import hashlib, json, urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
out = ROOT / 'datasets/lubm-uba-1.7/raw'
out.mkdir(parents=True, exist_ok=True)
UA = {'User-Agent': 'thesis-fetch-lubm/1.0'}
SOURCES = [
    ('univ-bench.owl', 'https://swat.cse.lehigh.edu/onto/univ-bench.owl', 'ontology', 'Univ-Bench OWL'),
    ('uba1.7.zip', 'https://swat.cse.lehigh.edu/projects/lubm/uba1.7.zip', 'generator', 'UBA 1.7'),
    ('ubt1.1.zip', 'https://swat.cse.lehigh.edu/projects/lubm/ubt1.1.zip', 'tester', 'UBT 1.1'),
    ('GeneratorLinuxFix.zip', 'https://swat.cse.lehigh.edu/projects/lubm/GeneratorLinuxFix.zip', 'patch', 'Linux path fix'),
    ('queries-sparql.txt', 'https://swat.cse.lehigh.edu/projects/lubm/queries-sparql.txt', 'queries', '14 SPARQL queries'),
    ('answers.zip', 'https://swat.cse.lehigh.edu/projects/lubm/answers.zip', 'oracle', 'LUBM(1,0) answers'),
    ('answers.htm', 'https://swat.cse.lehigh.edu/projects/lubm/answers.htm', 'oracle-index', 'answers index'),
    ('build.xml', 'https://swat.cse.lehigh.edu/projects/lubm/build.xml', 'build', 'Ant build file'),
]
records = []
for name, url, role, note in SOURCES:
    path = out / name
    if path.exists():
        raise SystemExit(f'Refusing to overwrite {path}')
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=120) as response:
        data = response.read()
        rec = {
            'path': str(path.relative_to(ROOT)), 'url': url, 'resolved_url': response.url,
            'role': role, 'note': note, 'license': 'NOASSERTION',
            'retrieved_at_utc': datetime.now(timezone.utc).isoformat(),
            'sha256': hashlib.sha256(data).hexdigest(), 'md5': hashlib.md5(data).hexdigest(),
            'bytes': len(data), 'etag': response.headers.get('ETag'),
            'last_modified': response.headers.get('Last-Modified'),
        }
    path.write_bytes(data)
    records.append(rec)
    print(name, rec['bytes'], flush=True)
(out.parent / 'sources.lock.json').write_text(json.dumps(records, indent=2) + '\n')
