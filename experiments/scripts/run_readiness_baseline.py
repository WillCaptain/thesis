#!/usr/bin/env python3
"""Offline, disposable Maven build and full default suites; retain every failure/skip."""
import argparse
import json
import os
import subprocess
import shutil
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from capture_readiness import sha

ap = argparse.ArgumentParser()
ap.add_argument('workspace', type=Path)
ap.add_argument('output', type=Path)
ap.add_argument('--start-from', default='gcp')
a = ap.parse_args()
a.output.mkdir(parents=True, exist_ok=False)
# Only pass a minimal env: never inherit ENTITIR_*_TEST_URL / AIPP_REPLAY / LLM_API_KEY.
env = {k: os.environ[k] for k in ('PATH', 'HOME', 'TMPDIR', 'JAVA_HOME', 'LANG') if k in os.environ}
env.update({'SPIDER_DIR': str(a.workspace / 'absent-spider'), 'BIRD_DIR': str(a.workspace / 'absent-bird')})
records = []
# Build-only upstream + Entitir siblings required by world-entitir; full default
# suites only for the historical failure-cluster modules (ontology/aip/world-entitir).
stages = [(x, False) for x in ('gcp', 'msll', 'outline/outline', 'outline/outline-runtime',
          'shared/llm-shared', 'shared/db-ops', 'shared/aipp-protocol',
          'shared/aipp-invocation-java', 'shared/aipp-protocol-spring',
          'shared/outline-editor')]
stages += [('entitir/ontology', True), ('entitir/aip', True),
           ('entitir/application', False), ('entitir/entitir-persistence', False),
           ('entitir/entitir-client', False), ('entitir/world-entitir', True)]
stages = stages[[x for x, _ in stages].index(a.start_from):]
for module, test in stages:
    slug = module.replace('/', '-')
    command = ['mvn', '-o', '-B', '-ntp', '-s', str(a.workspace / 'settings.xml'),
               '-Dmaven.repo.local=' + str(a.workspace / 'm2'), 'clean', 'install']
    if not test:
        command += ['-Dmaven.test.skip=true']
    started = time.monotonic()
    print('START', module, flush=True)
    with (a.output / (slug + '.log')).open('w') as log:
        try:
            code = subprocess.run(command, cwd=a.workspace / module, env=env, stdout=log,
                                  stderr=subprocess.STDOUT, timeout=600).returncode
        except subprocess.TimeoutExpired:
            code = 124
    record = {'module': module, 'command': command, 'exit_code': code, 'seconds': time.monotonic()-started,
              'suite': 'full default Maven selection' if test else 'build only; tests not executed', 'tests': []}
    for path in sorted((a.workspace / module / 'target/surefire-reports').glob('TEST-*.xml')):
        xml = ET.parse(path).getroot()
        for case in xml.findall('testcase'):
            state = next((s for s in ('failure', 'error', 'skipped') if case.find(s) is not None), 'passed')
            message = '' if state == 'passed' else case.find(state).get('message', '')
            record['tests'].append({'class': case.get('classname'), 'name': case.get('name'),
                                    'state': state, 'seconds': case.get('time'), 'message': message})
    # Do not lose raw suite reports when a downstream bootstrap invokes clean.
    reports = a.workspace/module/'target/surefire-reports'
    if reports.exists(): shutil.copytree(reports,a.output/(slug+'-surefire'))
    records.append(record)
    (a.output / 'baseline.json').write_text(json.dumps(records, indent=2) + '\n')
    print('END', module, code, len(record['tests']), flush=True)
    if code:
        if not test or code == 124:
            print('Dependency chain stopped; failure retained.', flush=True)
            break
        # Failed tests remain failed. Install already-compilable production code solely to audit
        # downstream modules, explicitly recording that this is not a successful test baseline.
        bootstrap = command + ['-Dmaven.test.skip=true']
        with (a.output / (slug + '-bootstrap.log')).open('w') as log:
            bootcode = subprocess.run(bootstrap, cwd=a.workspace/module, env=env, stdout=log,
                                      stderr=subprocess.STDOUT, timeout=180).returncode
        record['downstream_bootstrap'] = {'command':bootstrap, 'exit_code':bootcode,
                                          'meaning':'build only after failed suite; tests remain failed'}
        (a.output/'baseline.json').write_text(json.dumps(records,indent=2)+'\n')
        if bootcode: break
jars = {str(p.relative_to(a.workspace / 'm2')): sha(p) for p in sorted((a.workspace / 'm2').rglob('*.jar'))}
(a.output / 'maven-cache-jars.json').write_text(json.dumps(jars, indent=2) + '\n')
