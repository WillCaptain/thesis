#!/usr/bin/env python3
"""Check repeatability and deliberately corrupt disposable copies of a completed run."""
import argparse
import json
import shutil
import tempfile
from pathlib import Path
from brick_smoke import seal
from verify_results import verify

ap=argparse.ArgumentParser()
ap.add_argument('first',type=Path); ap.add_argument('second',type=Path); ap.add_argument('output',type=Path)
a=ap.parse_args()
results={'runs':[verify(a.first),verify(a.second)],'corruption_tests':[]}
def semantic(run):
    return [(r['sample_id'],r['outcome'],r['oracle_sql'],r['oracle_python'],
             {k:{f:p.get(f) for f in ('state','result','completed_repository_reads','lowering_capture')}
              for k,p in r['paths'].items()}) for r in map(json.loads,(run/'samples.jsonl').read_text().splitlines())]
assert semantic(a.first)==semantic(a.second), 'Same-seed executions differ'
assert (a.first/'inputs/fixture.json').read_bytes()==(a.second/'inputs/fixture.json').read_bytes()
assert (a.first/'inputs/runtime-artifacts.json').read_bytes()==(a.second/'inputs/runtime-artifacts.json').read_bytes(), 'Runtime artifacts changed'
results['same_seed_same_samples_classification_denotation_paths']=True
def mutate(run,case):
    p=run/'samples.jsonl'
    if case=='changed_sample_checksum': p.write_text(p.read_text()+'\n'); return
    if case=='missing_manifest': (run/'manifest.yaml').unlink(); return
    if case=='missing_sample': p.write_text('\n'.join(p.read_text().splitlines()[1:])+'\n')
    elif case=='duplicate_sample': p.write_text(p.read_text()+p.read_text().splitlines()[0]+'\n')
    elif case=='wrong_denominator':
        s=run/'summary.csv';s.write_text(s.read_text().replace('ALL,24,','ALL,23,'))
    elif case=='fabricated_classification':
        rows=[json.loads(x) for x in p.read_text().splitlines()];rows[0]['outcome']='reject'
        p.write_text(''.join(json.dumps(r)+'\n' for r in rows))
    elif case=='raw_result_mismatch':
        path=next((run/'raw').glob('*-normal.json'));row=json.loads(path.read_text());row['result']='tampered'
        path.write_text(json.dumps(row))
    seal(run) # Recomputed hashes must not bypass denominator/semantic checks.
for case in ('changed_sample_checksum','missing_manifest','missing_sample','duplicate_sample',
             'wrong_denominator','fabricated_classification','raw_result_mismatch'):
    with tempfile.TemporaryDirectory(prefix='thesis-corruption-') as temp:
        run=Path(temp)/'copy';shutil.copytree(a.first,run);mutate(run,case)
        try: verify(run)
        except AssertionError as error:
            results['corruption_tests'].append({'case':case,'detected':True,'reason':str(error)})
        else: raise AssertionError('Undetected corruption: '+case)
with a.output.open('x') as f: json.dump(results,f,indent=2);f.write('\n')
print(json.dumps(results,indent=2))
