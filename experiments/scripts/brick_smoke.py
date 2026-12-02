#!/usr/bin/env python3
"""Run each real Entitir path in a fresh JVM with two independent denotation oracles."""
import argparse
import csv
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
from capture_readiness import ROOT, sha

EXP = ROOT / 'experiments'
OUTCOMES = ('pass', 'reject', 'fail', 'timeout', 'unsupported')
def dump(path, value):
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + '\n')
def canonical(v, comparison):
    return sorted(v) if comparison == 'bag' and isinstance(v, list) else v
def reference(m, q):
    ps, es = m['points'], m['equipments']
    names = {e['id']: e['iri'] for e in es}
    # Independent operations over mapped source facts; no Outline/SQL parsing.
    return {
        'equipment-count': lambda: len(es),
        'point-count': lambda: len(ps),
        'point-kind-filter': lambda: sum(p['kind'] == m['filter_kind'] for p in ps),
        'point-projection': lambda: [p['iri'] for p in ps],
        'forward-navigation': lambda: [names[p['equipment_id']] for p in ps],
        'reverse-navigation-count': lambda: sum(sum(p['equipment_id'] == e['id'] for p in ps) for e in es),
        'ordered-window': lambda: sorted(p['iri'] for p in ps)[1:4],
        'empty-filter': lambda: sum(p['id'] < 0 for p in ps)
    }[q['id']]()
def sql_reference(m, q):
    with sqlite3.connect(':memory:') as db:
        db.executescript('CREATE TABLE equipment(id INTEGER PRIMARY KEY,iri TEXT,kind TEXT);'
                         'CREATE TABLE point(id INTEGER PRIMARY KEY,iri TEXT,kind TEXT,equipment_id INTEGER);')
        db.executemany('INSERT INTO equipment VALUES(?,?,?)', [(e['id'], e['iri'], e['kind']) for e in m['equipments']])
        db.executemany('INSERT INTO point VALUES(?,?,?,?)', [(p['id'], p['iri'], p['kind'], p['equipment_id']) for p in m['points']])
        rows = db.execute(q['oracle_sql'], q['parameters']).fetchall()
        return rows[0][0] if q['comparison'] == 'scalar' else [r[0] for r in rows]

def write_summary(path, samples):
    with path.open('w', newline='') as f:
        writer = csv.DictWriter(f, fieldnames=['model', 'total', *OUTCOMES])
        writer.writeheader()
        for model in sorted({s['model'] for s in samples}) + ['ALL']:
            group = [s for s in samples if s['model'] == model or model == 'ALL']
            counts = Counter(s['outcome'] for s in group)
            writer.writerow({'model': model, 'total': len(group), **{o: counts[o] for o in OUTCOMES}})

def seal(run):
    paths = sorted(p for p in run.rglob('*') if p.is_file() and p.name != 'checksums.sha256')
    (run / 'checksums.sha256').write_text(''.join(f'{sha(p)}  {p.relative_to(run)}\n' for p in paths))

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--workspace', type=Path, required=True)
    ap.add_argument('--run-id', required=True)
    ap.add_argument('--audit-dir',type=Path,default=EXP/'audits/20260914-readiness')
    a = ap.parse_args()
    audit=a.audit_dir.resolve()
    build_inputs=json.loads((audit/'build-inputs.json').read_text())
    supplement=audit/'supplement/build-inputs.json'
    if supplement.exists(): build_inputs.update(json.loads(supplement.read_text()))
    for rel,digest in build_inputs.items():
        path=a.workspace/rel
        if not path.is_file() or sha(path)!=digest:
            raise ValueError('Workspace does not match recorded source snapshot: '+rel)
    if not a.run_id or any(c not in 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_' for c in a.run_id):
        ap.error('run-id must be a simple identifier')
    run = EXP / 'results' / a.run_id
    run.mkdir(parents=True, exist_ok=False)
    for folder in ('inputs', 'raw', 'classes'):
        (run / folder).mkdir()
    fixture_path = EXP / 'datasets/brick-1.4.4/fixture.json'
    fixture = json.loads(fixture_path.read_text())
    for source, name in [(fixture_path,'fixture.json'), (EXP/'manifests/brick-smoke-v1.json','protocol.json'),
                         (EXP/'datasets/brick-1.4.4/sources.lock.json','sources.lock.json'),
                         (EXP/'java/BrickSmoke.java','BrickSmoke.java'),
                         (Path(__file__),'brick_smoke.py'), (EXP/'scripts/verify_results.py','verify_results.py')]:
        shutil.copyfile(source, run / 'inputs' / name)
    for name in ('repositories-before.json','build-inputs.json'):
        shutil.copyfile(audit/name, run/'inputs'/name)
    if supplement.exists(): shutil.copyfile(supplement,run/'inputs/supplement-build-inputs.json')
    # Resolve the actual classpath used by the freshly built ontology suite; omit test classes.
    report = next((a.workspace/'entitir/ontology/target/surefire-reports').glob('TEST-*.xml'))
    props = {p.get('name'):p.get('value') for p in ET.parse(report).getroot().find('properties')}
    # Surefire may append a trailing separator; an empty entry must never become Path('.')
    # and recursively copy the thesis workspace into its own runtime cache.
    cp = [Path(p) for p in props['java.class.path'].split(os.pathsep) if p and not p.endswith('/test-classes')]
    if any(not p.is_absolute() for p in cp): raise ValueError('Classpath must contain absolute artifact paths')
    artifacts = {}
    for p in cp:
        if p.is_file(): artifacts[str(p)] = sha(p)
        elif p.is_dir():
            artifacts[str(p)] = {str(q.relative_to(p)):sha(q) for q in sorted(p.rglob('*')) if q.is_file()}
        else: raise FileNotFoundError(p)
    dump(run/'inputs/runtime-artifacts.json',artifacts)
    # Maven may replace SNAPSHOT jars during another build. Execute copied, content-addressed
    # artifacts, never the mutable Maven cache. Hash both source and copy during capture.
    runtime_id=hashlib.sha256(json.dumps(artifacts,sort_keys=True).encode()).hexdigest()
    runtime=EXP/'.cache/runtime'/runtime_id
    runtime.mkdir(parents=True,exist_ok=True)
    frozen=[]
    for index,p in enumerate(cp):
        target=runtime/(f'{index:03d}'+('.jar' if p.is_file() else '-classes'))
        if not target.exists():
            if p.is_file(): shutil.copyfile(p,target)
            else: shutil.copytree(p,target)
        expected=artifacts[str(p)]
        actual=sha(target) if target.is_file() else {str(q.relative_to(target)):sha(q) for q in sorted(target.rglob('*')) if q.is_file()}
        if actual!=expected: raise RuntimeError('Runtime changed during snapshot: '+str(p))
        frozen.append(target)
    classpath = os.pathsep.join(map(str,frozen))
    env = {k:os.environ[k] for k in ('PATH','HOME','TMPDIR','JAVA_HOME','LANG') if k in os.environ}
    compiled = subprocess.run(['javac','-cp',classpath,'-d',str(run/'classes'),str(run/'inputs/BrickSmoke.java')],
                              capture_output=True,text=True,env=env)
    (run/'compile.log').write_text(compiled.stdout+compiled.stderr)
    if compiled.returncode: raise SystemExit('Harness compile failed: '+str(run/'compile.log'))
    manifest = {'run_id':a.run_id,'stage':'smoke','status':'running','protocol_id':fixture['protocol']['protocol_id'],
        'seed':fixture['protocol']['seed'],'created_at_utc':datetime.now(timezone.utc).isoformat(),
        'formal_eligible':False,'source_state':'dirty source snapshot, rebuilt in disposable workspace',
        'runtime_snapshot_sha256':runtime_id,
        'runtime_execution':'content-addressed copies; checksums revalidated after execution',
        'source_archive':os.path.relpath(audit/'source-snapshot.tar.gz',run),
        'source_archive_sha256':sha(audit/'source-snapshot.tar.gz'),
        'expected_sample_ids':[q['sample_id'] for m in fixture['models'] for q in m['queries']],
        'environment':{'platform':platform.platform(),'python':platform.python_version(),'oracle_sqlite':sqlite3.sqlite_version,
                       'java':subprocess.run(['java','-version'],capture_output=True,text=True).stderr.strip()},
        'model':None,'deployment':None,'auth_action_overlay':None,
        'trace_scope':'SQLCapture is lowering text; completed_repository_reads records real JDBC repository method returns, not a complete JDBC statement trace.'}
    dump(run/'manifest.yaml',manifest) # JSON is a strict YAML 1.2 subset; stdlib-only verification.
    samples=[]
    for model in fixture['models']:
        for query in model['queries']:
            row={'sample_id':query['sample_id'],'model':model['id'],'query':query,
                 'oracle_python':reference(model,query),'oracle_sql':sql_reference(model,query),'paths':{}}
            for mode in ('normal','stream'):
                stem=query['sample_id']+'-'+mode
                command=['java','-cp',str(run/'classes')+os.pathsep+classpath,'BrickSmoke',str(run/'inputs/fixture.json'),
                         model['id'],query['id'],mode,str(run/'raw'/(stem+'.json'))]
                start=time.monotonic()
                with (run/'raw'/(stem+'.log')).open('w') as log:
                    try:
                        proc=subprocess.run(command,env=env,stdout=log,stderr=subprocess.STDOUT,
                                            timeout=fixture['protocol']['timeout_seconds_per_path'])
                        data=run/'raw'/(stem+'.json')
                        result=json.loads(data.read_text()) if data.exists() else {'state':'process_error','exit_code':proc.returncode}
                    except subprocess.TimeoutExpired:
                        result={'state':'timeout'}
                result['process_seconds']=time.monotonic()-start
                row['paths'][mode]=result
            comp=query['comparison']
            expected=canonical(row['oracle_python'],comp)
            if canonical(row['oracle_sql'],comp) != expected:
                row['outcome']='fail'; row['reason']='oracle_disagreement'
            elif any(p['state']=='timeout' for p in row['paths'].values()):
                row['outcome']='timeout'; row['reason']='path_timeout'
            elif all(p['state']=='ok' and p.get('force_flag_restored') and canonical(p['result'],comp)==expected for p in row['paths'].values()):
                row['outcome']='pass'; row['reason']='four_way_denotation_agreement'
            else:
                row['outcome']='fail'; row['reason']='path_error_or_denotation_mismatch'
            samples.append(row)
            with (run/'samples.jsonl').open('a') as f: f.write(json.dumps(row,ensure_ascii=False)+'\n')
            print(row['sample_id'],row['outcome'],flush=True)
    write_summary(run/'summary.csv',samples)
    for original,target in zip(cp,frozen):
        actual=sha(target) if target.is_file() else {str(q.relative_to(target)):sha(q) for q in sorted(target.rglob('*')) if q.is_file()}
        if actual!=artifacts[str(original)]: raise RuntimeError('Runtime mutated during execution')
    manifest['status']='completed'; dump(run/'manifest.yaml',manifest)
    counts=Counter(s['outcome'] for s in samples)
    (run/'analysis.md').write_text('# Brick SQL/Stream smoke\n\n'
        +f'{len(samples)} preregistered samples: {dict(counts)}. All outcomes remain in the denominator.\n\n'
        +'Normal pushdown (with possible fallback) and forced in-memory execution use the real Entitir runtime. '
        +'Independent SQL and Python reference operations consume the frozen mapped facts. '
        +'This tests the mapped fragment, not full RDF/OWL semantic equivalence.\n\n'
        +'Source mapping loss is recorded per building in inputs/fixture.json. Timings include un-warmed evaluation '
        +'and process startup; they are diagnostic only. No formal result, policy validation, resource-bound proof, '
        +'live-world verification, or unknown-event self-evolution experiment is claimed.\n')
    seal(run)
    print(run)
    return int(any(s['outcome']!='pass' for s in samples))
if __name__=='__main__': sys.exit(main())
