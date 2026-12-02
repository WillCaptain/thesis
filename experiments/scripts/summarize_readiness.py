#!/usr/bin/env python3
"""Mechanical full-suite counts and per-test inventory, preserving attempts separately."""
import csv
import json
from collections import Counter
from pathlib import Path

audit=Path(__file__).resolve().parents[1]/'audits/20260914-readiness'
rows=[]
summaries=[]
for path in sorted(audit.glob('baseline-attempt-*/baseline.json')):
    for module in json.loads(path.read_text()):
        if not module['tests']:continue
        counts=Counter(t['state'] for t in module['tests'])
        summaries.append({'attempt':path.parent.name,'module':module['module'],'exit_code':module['exit_code'],
                          'total':len(module['tests']),**{k:counts[k] for k in ('passed','failure','error','skipped')}})
        for test in module['tests']: rows.append({'attempt':path.parent.name,'module':module['module'],**test})
with (audit/'test-inventory.csv').open('w',newline='') as f:
    writer=csv.DictWriter(f,fieldnames=['attempt','module','class','name','state','seconds','message'])
    writer.writeheader();writer.writerows(rows)
(audit/'suite-summary.json').write_text(json.dumps(summaries,indent=2)+'\n')
lines=['# 全量默认 suite 回归清单','',
       '| attempt | module | exit | total | passed | failure | error | skipped |',
       '|---|---|---:|---:|---:|---:|---:|---:|']
for s in summaries:lines.append('| '+' | '.join(str(v) for v in s.values())+' |')
lines+=['','计数来自每次实际 Surefire testcase；重跑分表保留，不能相加为独立样本或任务准确率。',
        '', '## 原因与适用范围', '',
        '- ontology：63 项非通过中有 1 项 OutlineHttpActionTest 受本地 socket 沙箱限制；其余 62 项涉及推导、夹具/断言或业务链回归，尚未修复与独立归因。七个指定查询/权限/行动/编译锚点均未跳过并通过。',
        '- aip：13 项 error 是隔离副本未挂载 Spider 语料；28 项 skipped 保留原 suite 的外部实验条件。不把未挂载语料说成宿主机必然没有数据，也不把本轮当作已发表查询基准重跑。',
        '- world-entitir 初次：4 项 error 来自审计副本漏带 Maven 声明的 shared/theme/aipp-themes.json，19 项来自本地 socket 限制；不是 23 个生产缺陷。',
        '- world-entitir attempt-03：补全外部主题资源，允许本机测试 HTTP server 后重新运行全量默认 suite；457 passed、17 skipped、0 failure/error。17 跳过为 16 PostgreSQL 测试及 1 真实 LLM 测试。',
        '- 存储 PostgreSQL 测试当前部分硬编码 localhost:5432 及专用数据库命名。虽然宿主机有 PostgreSQL 工具，本轮没有把这些测试连向任何已有服务；隔离数据库与端口可配置性仍待处理。',
        '- 基线只运行默认 Maven suite；源目录中不匹配默认选择规则的外部实验、IT 和 main runners 不属于本次数量。构建阶段跳过测试的 GCP/MSLL/Outline/shared 不计作测试通过。',
        '- 为审计下游模块，ontology/aip 失败后分别执行 build-only install；这些操作不会撤销已记录失败，也不产生全绿依赖链。',
        '', '## 查询及治理锚点（ontology attempt-01）','',
        '| 测试类 | passed | failure | error | skipped |','|---|---:|---:|---:|---:|']
for name in ('SoundnessParityTest','ProjectionLoweringParityTest','PermissionControlTest','OntologyPermissionTest',
             'ActionDispatchTest','OutlineResilientActionTest','WorldCompileServiceTest'):
    ts=[r for r in rows if r['attempt']=='baseline-attempt-01' and r['class'].endswith(name)]
    counts=Counter(t['state'] for t in ts)
    lines.append('| '+name+' | '+' | '.join(str(counts[x]) for x in ('passed','failure','error','skipped'))+' |')
(audit/'REGRESSION-REPORT.md').write_text('\n'.join(lines)+'\n')
print(json.dumps(summaries,indent=2))
