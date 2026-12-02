#!/usr/bin/env python3
"""F01: diff the new source capture against the previous audit baseline, attribute
every added/removed/changed input to a commit or to the uncommitted work tree, and
show that the capture itself is stable across a second read.

Read-only: classification only calls `git log` / `git status`; nothing is written
into any source repository."""
import argparse
import json
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from capture_readiness import ROOT  # noqa: E402


def git(repo, *args):
    p = subprocess.run(['git', *args], cwd=repo, capture_output=True, text=True)
    return p.stdout


def repo_maps(name):
    """One pass per repository: last commit touching each path, and dirty paths."""
    root = ROOT.parent / name
    if not (root / '.git').exists():
        return {}, set()
    log = git(root, 'log', '--format=C|%h|%ad|%s', '--date=short', '--name-only', '-n', '600')
    last, current = {}, None
    for line in log.splitlines():
        if line.startswith('C|'):
            current = line[2:]
        elif line.strip():
            last.setdefault(line.strip(), current)
    dirty = set()
    for line in git(root, 'status', '--porcelain=v1').splitlines():
        if len(line) > 3:
            dirty.add(line[3:].strip().strip('"'))
    return last, dirty


def stability(recorded, recaptured, out):
    result = {'captured_at_utc': recaptured['captured_at_utc'], 'repositories': {}}
    for name, after in recaptured['repositories'].items():
        before = recorded['repositories'].get(name, {})
        if not after.get('available') or not before.get('available'):
            result['repositories'][name] = {'comparable': False}
            continue
        fb, fa = before['files'], after['files']
        entry = {'comparable': True, 'head_unchanged': before['commit'] == after['commit'],
                 'added': sorted(set(fa) - set(fb)), 'removed': sorted(set(fb) - set(fa)),
                 'changed': sorted(k for k in set(fb) & set(fa) if fb[k] != fa[k])}
        entry['unexplained_changes'] = len(entry['added']) + len(entry['removed']) + len(entry['changed'])
        result['repositories'][name] = entry
    result['unexplained_changes_total'] = sum(v.get('unexplained_changes', 0)
                                              for v in result['repositories'].values())
    result['protected_files_changed'] = sorted(k for k, v in recorded['protected_files'].items()
                                               if recaptured['protected_files'].get(k) != v)
    result['note'] = ('Two consecutive read-only inventories of the same work tree. A '
                      'non-zero total means a repository changed between them, so the recorded '
                      'manifest is not a single frozen state.')
    out.write_text(json.dumps(result, indent=2, ensure_ascii=False) + '\n')
    return result


ap = argparse.ArgumentParser()
ap.add_argument('audit', type=Path)
ap.add_argument('baseline', type=Path)
ap.add_argument('--stability-copy', type=Path, required=True)
a = ap.parse_args()

recorded = json.loads((a.audit / 'repositories.json').read_text())
baseline = json.loads(a.baseline.read_text())
recaptured = json.loads(a.stability_copy.read_text())
st = stability(recorded, recaptured, a.audit / 'stability-check.json')

diff = {'baseline': str(a.baseline), 'baseline_captured_at_utc': baseline['captured_at_utc'],
        'recorded_at_utc': recorded['captured_at_utc'], 'repositories': {}}
added_all, removed_all, changed_all = [], [], []
for name, now in recorded['repositories'].items():
    old = baseline['repositories'].get(name, {})
    if not now.get('available') or not old.get('available'):
        diff['repositories'][name] = {'comparable': False}
        continue
    fo, fn = old['files'], now['files']
    added = sorted(set(fn) - set(fo))
    removed = sorted(set(fo) - set(fn))
    changed = sorted(k for k in set(fo) & set(fn) if fo[k] != fn[k])
    last, dirty = repo_maps(name)
    def attr(path):
        return {'last_commit': last.get(path), 'work_tree_modified': path in dirty}
    diff['repositories'][name] = {
        'commit_before': old['commit'], 'commit_after': now['commit'],
        'branch_before': old['branch'], 'branch_after': now['branch'],
        'head_moved': old['commit'] != now['commit'],
        'branch_moved': old['branch'] != now['branch'],
        'commits_between': [ln for ln in git(ROOT.parent / name, 'log', '--oneline', '--no-decorate',
                                             f"{old['commit']}..{now['commit']}").splitlines()],
        'counts': {'files_before': len(fo), 'files_after': len(fn), 'added': len(added),
                   'removed': len(removed), 'changed': len(changed)},
        'added': {k: {'sha256': fn[k], **attr(k)} for k in added},
        'removed': {k: {'sha256_before': fo[k], **attr(k)} for k in removed},
        'changed': {k: {'sha256_before': fo[k], 'sha256_after': fn[k], **attr(k)} for k in changed}}
    added_all += [f'{name}/{k}' for k in added]
    removed_all += [f'{name}/{k}' for k in removed]
    changed_all += [f'{name}/{k}' for k in changed]
for name, now in recorded['repositories'].items():
    if name in diff['repositories']:
        continue
    old = baseline['repositories'].get(name, {})
    diff['repositories'][name] = {'comparable': False, 'available_before': old.get('available'),
                                  'available_after': now.get('available')}

diff['totals'] = {'repos_compared': sum(1 for v in diff['repositories'].values() if v.get('comparable')),
                  'added': len(added_all), 'removed': len(removed_all), 'changed': len(changed_all),
                  'heads_moved': sum(1 for v in diff['repositories'].values()
                                     if v.get('comparable') and v['head_moved']),
                  'branches_moved': sum(1 for v in diff['repositories'].values()
                                        if v.get('comparable') and v['branch_moved'])}
diff['protected_files'] = {
    'scope': 'thesis/papers and thesis/paper: hashed for mutation detection, never copied or rewritten',
    'changed': sorted(k for k, v in baseline['protected_files'].items()
                      if recorded['protected_files'].get(k) != v),
    'added': sorted(set(recorded['protected_files']) - set(baseline['protected_files'])),
    'removed': sorted(set(baseline['protected_files']) - set(recorded['protected_files']))}
diff['file_lists'] = {'added': added_all, 'removed': removed_all, 'changed': changed_all}
(a.audit / 'source-diff.json').write_text(json.dumps(diff, indent=2, ensure_ascii=False) + '\n')

d = a.audit / 'diffs'
d.mkdir(exist_ok=True)
for label, items in (('added', added_all), ('removed', removed_all), ('changed', changed_all)):
    (d / f'{label}.txt').write_text(''.join(f'{p}\n' for p in items))
print(json.dumps({'stability_unexplained': st['unexplained_changes_total'],
                  'protected_changed': len(st['protected_files_changed']), **diff['totals']}))
