#!/usr/bin/env python3
"""Make a disposable build tree from recorded source bytes, not stale target/classes."""
import argparse
import json
import shutil
import subprocess
import tarfile
from pathlib import Path
from capture_readiness import ROOT, sha

ap = argparse.ArgumentParser()
ap.add_argument('workspace', type=Path)
ap.add_argument('audit', type=Path)
a = ap.parse_args()
a.workspace.mkdir(parents=True, exist_ok=False)
inputs = {}
modules = ['gcp', 'msll', 'outline/outline', 'outline/outline-runtime',
           'shared/llm-shared', 'shared/db-ops', 'shared/aipp-protocol',
           'shared/aipp-invocation-java', 'shared/aipp-protocol-spring',
           'shared/outline-editor',
           'entitir/ontology', 'entitir/aip', 'entitir/application',
           'entitir/entitir-persistence', 'entitir/entitir-client',
           'entitir/world-entitir', 'outline/outline-ai-plugin']
for module in modules:
    src = ROOT.parent / module
    paths = [src / 'pom.xml'] + sorted((src / 'src').rglob('*'))
    for p in paths:
        if not p.is_file() or p.is_symlink():
            continue
        rel = p.relative_to(ROOT.parent)
        target = a.workspace / rel
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(p, target)
        inputs[str(rel)] = sha(target)
# POM resources can live outside src; aipp-protocol packages this shared theme definition.
theme = Path('shared/theme/aipp-themes.json')
(a.workspace/theme).parent.mkdir(parents=True,exist_ok=True)
shutil.copyfile(ROOT.parent/theme,a.workspace/theme)
inputs[str(theme)] = sha(a.workspace/theme)
a.audit.mkdir(parents=True, exist_ok=True)
(a.audit / 'build-inputs.json').write_text(json.dumps(inputs, indent=2) + '\n')
with tarfile.open(a.audit / 'source-snapshot.tar.gz', 'w:gz') as tar:
    for rel in inputs:
        tar.add(a.workspace / rel, arcname=rel)
# Separate writable Maven cache: no writes to any sibling repository or ~/.m2.
subprocess.run(['cp', '-cR', str(Path.home() / '.m2/repository'), str(a.workspace / 'm2')], check=True)
(a.workspace / 'settings.xml').write_text('<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"/>\n')
print(json.dumps({'workspace': str(a.workspace), 'input_files': len(inputs)}))
