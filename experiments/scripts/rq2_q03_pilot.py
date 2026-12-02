#!/usr/bin/env python3
"""Q03 RQ2 pilot: four-way Brick denotation on the current Entitir tree (not F09 sealed jars).

Does not mutate live worlds. Does not freeze a formal sample list.
Skips the S0 snapshot hash gate because Q02 changed the runtime after F09.
"""
import argparse
import hashlib
import json
import os
import platform
import shutil
import sqlite3
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from capture_readiness import ROOT, sha
from brick_smoke import (
    EXP, canonical, dump, reference, seal, sql_reference, write_summary,
)

def lowering_is_fallback(capture):
    text = ' '.join(capture or [])
    return '/* materialize */' in text or '/* reduce fold */' in text

def git_head(repo):
    p = subprocess.run(['git', 'rev-parse', 'HEAD'], cwd=repo, capture_output=True, text=True)
    return p.stdout.strip()

def git_dirty(repo):
    p = subprocess.run(['git', 'status', '--porcelain=v1'], cwd=repo, capture_output=True, text=True)
    return bool(p.stdout.strip())

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--entitir', type=Path, required=True)
    ap.add_argument('--run-id', required=True)
    a = ap.parse_args()
    entitir = a.entitir.resolve()
    if not a.run_id or any(c not in 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_' for c in a.run_id):
        ap.error('run-id must be a simple identifier')
    run = EXP / 'results' / a.run_id
    run.mkdir(parents=True, exist_ok=False)
    for folder in ('inputs', 'raw', 'classes'):
        (run / folder).mkdir()
    fixture_path = EXP / 'datasets/brick-1.4.4/fixture.json'
    fixture = json.loads(fixture_path.read_text())
    for source, name in [
        (fixture_path, 'fixture.json'),
        (EXP / 'manifests/brick-smoke-v1.json', 'protocol.json'),
        (EXP / 'datasets/brick-1.4.4/sources.lock.json', 'sources.lock.json'),
        (EXP / 'java/BrickSmoke.java', 'BrickSmoke.java'),
        (Path(__file__), 'rq2_q03_pilot.py'),
        (EXP / 'scripts/brick_smoke.py', 'brick_smoke.py'),
        (EXP / 'scripts/verify_results.py', 'verify_results.py'),
    ]:
        shutil.copyfile(source, run / 'inputs' / name)
    report = next((entitir / 'ontology/target/surefire-reports').glob('TEST-*.xml'))
    props = {p.get('name'): p.get('value') for p in ET.parse(report).getroot().find('properties')}
    cp = [Path(p) for p in props['java.class.path'].split(os.pathsep) if p and not p.endswith('/test-classes')]
    if any(not p.is_absolute() for p in cp):
        raise ValueError('Classpath must contain absolute artifact paths')
    artifacts = {}
    for p in cp:
        if p.is_file():
            artifacts[str(p)] = sha(p)
        elif p.is_dir():
            artifacts[str(p)] = {str(q.relative_to(p)): sha(q) for q in sorted(p.rglob('*')) if q.is_file()}
        else:
            raise FileNotFoundError(p)
    dump(run / 'inputs/runtime-artifacts.json', artifacts)
    runtime_id = hashlib.sha256(json.dumps(artifacts, sort_keys=True).encode()).hexdigest()
    runtime = EXP / '.cache/runtime' / runtime_id
    runtime.mkdir(parents=True, exist_ok=True)
    frozen = []
    for index, p in enumerate(cp):
        target = runtime / (f'{index:03d}' + ('.jar' if p.is_file() else '-classes'))
        if not target.exists():
            if p.is_file():
                shutil.copyfile(p, target)
            else:
                shutil.copytree(p, target)
        expected = artifacts[str(p)]
        actual = sha(target) if target.is_file() else {str(q.relative_to(target)): sha(q) for q in sorted(target.rglob('*')) if q.is_file()}
        if actual != expected:
            raise RuntimeError('Runtime changed during snapshot: ' + str(p))
        frozen.append(target)
    classpath = os.pathsep.join(map(str, frozen))
    env = {k: os.environ[k] for k in ('PATH', 'HOME', 'TMPDIR', 'JAVA_HOME', 'LANG') if k in os.environ}
    compiled = subprocess.run(
        ['javac', '-cp', classpath, '-d', str(run / 'classes'), str(run / 'inputs/BrickSmoke.java')],
        capture_output=True, text=True, env=env)
    (run / 'compile.log').write_text(compiled.stdout + compiled.stderr)
    if compiled.returncode:
        raise SystemExit('Harness compile failed: ' + str(run / 'compile.log'))
    entitir_head = git_head(entitir)
    manifest = {
        'run_id': a.run_id,
        'stage': 'smoke',
        'status': 'running',
        'q03': True,
        'formal_eligible': False,
        'protocol_id': fixture['protocol']['protocol_id'],
        'seed': fixture['protocol']['seed'],
        'created_at_utc': datetime.now(timezone.utc).isoformat(),
        'source_state': 'current entitir tree after Q02; not F09 sealed candidate jars',
        'entitir_commit': entitir_head,
        'entitir_dirty': git_dirty(entitir),
        'f09_candidate': '20261006-s0-pilot-candidate',
        'f09_entitir_at_seal': '812cdce1364a2582460686743783bfdb4a4a994a',
        'runtime_snapshot_sha256': runtime_id,
        'runtime_execution': 'content-addressed copies; checksums revalidated after execution',
        'expected_sample_ids': [q['sample_id'] for m in fixture['models'] for q in m['queries']],
        'environment': {
            'platform': platform.platform(),
            'python': platform.python_version(),
            'oracle_sqlite': sqlite3.sqlite_version,
            'java': subprocess.run(['java', '-version'], capture_output=True, text=True).stderr.strip(),
        },
        'model': None,
        'deployment': None,
        'auth_action_overlay': None,
        'live_world_writes': False,
        'trace_scope': 'SQLCapture is lowering text; completed_repository_reads records real JDBC repository method returns.',
    }
    dump(run / 'manifest.yaml', manifest)
    samples = []
    for model in fixture['models']:
        for query in model['queries']:
            row = {
                'sample_id': query['sample_id'],
                'model': model['id'],
                'query': query,
                'oracle_python': reference(model, query),
                'oracle_sql': sql_reference(model, query),
                'paths': {},
            }
            for mode in ('normal', 'stream'):
                stem = query['sample_id'] + '-' + mode
                command = [
                    'java', '-cp', str(run / 'classes') + os.pathsep + classpath, 'BrickSmoke',
                    str(run / 'inputs/fixture.json'), model['id'], query['id'], mode,
                    str(run / 'raw' / (stem + '.json')),
                ]
                start = time.monotonic()
                with (run / 'raw' / (stem + '.log')).open('w') as log:
                    try:
                        proc = subprocess.run(
                            command, env=env, stdout=log, stderr=subprocess.STDOUT,
                            timeout=fixture['protocol']['timeout_seconds_per_path'])
                        data = run / 'raw' / (stem + '.json')
                        result = json.loads(data.read_text()) if data.exists() else {
                            'state': 'process_error', 'exit_code': proc.returncode}
                    except subprocess.TimeoutExpired:
                        result = {'state': 'timeout'}
                result['process_seconds'] = time.monotonic() - start
                row['paths'][mode] = result
            comp = query['comparison']
            expected = canonical(row['oracle_python'], comp)
            row['normal_fallback'] = lowering_is_fallback(row['paths']['normal'].get('lowering_capture'))
            row['stream_materialize'] = lowering_is_fallback(row['paths']['stream'].get('lowering_capture'))
            if canonical(row['oracle_sql'], comp) != expected:
                row['outcome'] = 'fail'
                row['reason'] = 'oracle_disagreement'
            elif any(p['state'] == 'timeout' for p in row['paths'].values()):
                row['outcome'] = 'timeout'
                row['reason'] = 'path_timeout'
            elif all(
                p['state'] == 'ok' and p.get('force_flag_restored') and canonical(p.get('result'), comp) == expected
                for p in row['paths'].values()
            ):
                row['outcome'] = 'pass'
                row['reason'] = 'four_way_denotation_agreement'
            else:
                row['outcome'] = 'fail'
                row['reason'] = 'path_error_or_denotation_mismatch'
            samples.append(row)
            with (run / 'samples.jsonl').open('a') as f:
                f.write(json.dumps(row, ensure_ascii=False) + '\n')
            print(row['sample_id'], row['outcome'], 'fallback=' + str(row['normal_fallback']), flush=True)
    write_summary(run / 'summary.csv', samples)
    for original, target in zip(cp, frozen):
        actual = sha(target) if target.is_file() else {str(q.relative_to(target)): sha(q) for q in sorted(target.rglob('*')) if q.is_file()}
        if actual != artifacts[str(original)]:
            raise RuntimeError('Runtime mutated during execution')
    manifest['status'] = 'completed'
    dump(run / 'manifest.yaml', manifest)
    counts = Counter(s['outcome'] for s in samples)
    fallbacks = [s['sample_id'] for s in samples if s['normal_fallback']]
    (run / 'analysis.md').write_text(
        '# Q03 Brick four-way denotation (pilot)\n\n'
        + f'{len(samples)} preregistered legal samples: {dict(counts)}. All remain in the denominator.\n\n'
        + 'Normal and forced-Stream use current Entitir after Q02. Independent SQL and Python oracles '
        + 'use mapped fixture facts only. Not F09 sealed jars; not live Ones; not formal.\n\n'
        + f'Normal-path Stream fallback (materialize capture): {len(fallbacks)} / {len(samples)}.\n'
        + ('Ids: ' + ', '.join(fallbacks) + '\n' if fallbacks else 'None.\n')
        + '\nSource mapping loss is in inputs/fixture.json. No formal RQ2 claim.\n'
    )
    seal(run)
    print(run)
    return int(any(s['outcome'] != 'pass' for s in samples))

if __name__ == '__main__':
    sys.exit(main())
