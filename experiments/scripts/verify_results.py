#!/usr/bin/env python3
"""Verify completeness, digests, raw-path linkage, independent oracles and denominators."""
import argparse
import csv
import json
import hashlib
import tempfile
from pathlib import Path
from brick_smoke import OUTCOMES, canonical, reference, sha, sql_reference, write_summary

def verify(run):
    required={'manifest.yaml','samples.jsonl','summary.csv','analysis.md','checksums.sha256',
              'inputs/fixture.json','inputs/protocol.json','inputs/runtime-artifacts.json'}
    actual={str(p.relative_to(run)) for p in run.rglob('*') if p.is_file()}
    assert required <= actual, f'Missing files: {required-actual}'
    indexed={}
    for line in (run/'checksums.sha256').read_text().splitlines():
        digest, rel=line.split('  ',1)
        assert rel not in indexed and not Path(rel).is_absolute() and '..' not in Path(rel).parts, 'Invalid checksum path'
        indexed[rel]=digest
        assert (run/rel).is_file() and sha(run/rel)==digest, f'Checksum mismatch: {rel}'
    assert set(indexed)==actual-{'checksums.sha256'}, 'Unindexed or absent file'
    manifest=json.loads((run/'manifest.yaml').read_text())
    fixture=json.loads((run/'inputs/fixture.json').read_text())
    protocol=json.loads((run/'inputs/protocol.json').read_text())
    assert fixture['protocol']==protocol, 'Protocol/fixture mismatch'
    assert manifest['stage']=='smoke' and manifest['formal_eligible'] is False
    assert manifest['status']=='completed' and manifest['protocol_id']==protocol['protocol_id']
    if 'runtime_snapshot_sha256' in manifest:
        artifacts=json.loads((run/'inputs/runtime-artifacts.json').read_text())
        assert hashlib.sha256(json.dumps(artifacts,sort_keys=True).encode()).hexdigest()==manifest['runtime_snapshot_sha256'], 'Runtime identity mismatch'
    cases={q['sample_id']:(m,q) for m in fixture['models'] for q in m['queries']}
    assert len(cases)==len(protocol['models'])*len(protocol['query_ids'])
    assert manifest['expected_sample_ids']==list(cases)
    rows=[json.loads(line) for line in (run/'samples.jsonl').read_text().splitlines()]
    ids=[r['sample_id'] for r in rows]
    assert len(ids)==len(set(ids)) and set(ids)==set(cases), 'Missing, duplicate or extra sample'
    for row in rows:
        model,query=cases[row['sample_id']]
        assert row['model']==model['id'] and row['query']==query
        assert row['outcome'] in OUTCOMES
        assert row['oracle_python']==reference(model,query)
        assert row['oracle_sql']==sql_reference(model,query)
        assert set(row['paths'])=={'normal','stream'}
        for mode,p in row['paths'].items():
            raw=run/'raw'/(row['sample_id']+'-'+mode+'.json')
            if p['state'] not in ('timeout','process_error'):
                assert raw.is_file(), 'Missing raw path result'
                assert json.loads(raw.read_text())=={k:v for k,v in p.items() if k!='process_seconds'}, 'Raw result/sample mismatch'
                assert p['sample_id']==row['sample_id'] and p['mode']==mode
        cmp=query['comparison']; expected=canonical(row['oracle_python'],cmp)
        if canonical(row['oracle_sql'],cmp)!=expected: outcome='fail'
        elif any(p['state']=='timeout' for p in row['paths'].values()): outcome='timeout'
        elif all(p['state']=='ok' and p.get('force_flag_restored') and canonical(p['result'],cmp)==expected for p in row['paths'].values()): outcome='pass'
        else: outcome='fail'
        assert row['outcome']==outcome, 'Incorrect outcome classification'
    with tempfile.TemporaryDirectory(prefix='thesis-verify-') as temp:
        target=Path(temp)/'summary.csv'; write_summary(target,rows)
        assert target.read_text()==(run/'summary.csv').read_text(), 'Summary/denominator mismatch'
    return {'run_id':manifest['run_id'],'samples':len(rows),'verified':True}

if __name__=='__main__':
    ap=argparse.ArgumentParser(); ap.add_argument('run',type=Path)
    print(json.dumps(verify(ap.parse_args().run)))
