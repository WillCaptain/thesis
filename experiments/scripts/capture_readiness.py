#!/usr/bin/env python3
"""Read-only repository inventory; never copies secrets or changes source repositories."""
import argparse
import hashlib
import json
import platform
import subprocess
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def command(args, cwd=ROOT):
    p = subprocess.run(args, cwd=cwd, capture_output=True, text=True)
    return (p.stdout + p.stderr).strip()

def capture():
    repos = {}
    for name in ('thesis', 'entitir', 'ones', 'shared', 'gcp', 'outline', 'msll'):
        root = ROOT.parent / name
        if not (root / '.git').exists():
            repos[name] = {'available': False}
            continue
        status = command(['git', 'status', '--porcelain=v1'], root)
        files = subprocess.check_output(['git', 'ls-files', '-z', '--cached', '--others', '--exclude-standard'], cwd=root).split(b'\0')
        entries = {}
        for raw in sorted(set(files)):
            if not raw:
                continue
            rel = raw.decode()
            # Hash all source/build inputs; inventory metadata only, no file contents.
            if rel.startswith(('papers/', 'paper/', 'experiments/results/', 'experiments/audits/')):
                continue
            path = root / rel
            if path.is_file() and not path.is_symlink():
                entries[rel] = sha(path)
            elif not path.exists():
                entries[rel] = 'DELETED'
        repos[name] = {'available': True, 'commit': command(['git', 'rev-parse', 'HEAD'], root),
                       'branch': command(['git', 'branch', '--show-current'], root),
                       'dirty': bool(status), 'status': status.splitlines(), 'files': entries}
    protected = {str(p.relative_to(ROOT)): sha(p) for d in ('papers', 'paper')
                 for p in sorted((ROOT / d).rglob('*')) if p.is_file()}
    return {'captured_at_utc': datetime.now(timezone.utc).isoformat(), 'repositories': repos,
            'protected_files': protected, 'environment': {'platform': platform.platform(),
            'python': platform.python_version(), 'java': command(['java', '-version']),
            'maven': command(['mvn', '-version']), 'cpu': command(['sysctl', '-n', 'machdep.cpu.brand_string']),
            'memory_bytes': command(['sysctl', '-n', 'hw.memsize'])}}

if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('output', type=Path)
    args = ap.parse_args()
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open('x') as f:
        json.dump(capture(), f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(args.output)
