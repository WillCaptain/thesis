#!/usr/bin/env python3
"""Map a deterministic, explicitly bounded fragment; never silently claim OWL fidelity."""
import hashlib
import json
from collections import Counter, defaultdict
from pathlib import Path
import rdflib
from rdflib import Graph, Namespace, RDF, RDFS, URIRef

ROOT = Path(__file__).resolve().parents[1]
dataset = ROOT / 'datasets/brick-1.4.4'
protocol = json.loads((ROOT / 'manifests/brick-smoke-v1.json').read_text())
for item in json.loads((dataset / 'sources.lock.json').read_text()):
    assert hashlib.sha256((ROOT / item['path']).read_bytes()).hexdigest() == item['sha256'], item['path']
brick = Namespace('https://brickschema.org/schema/Brick#')
ontology = Graph().parse(dataset / 'raw/Brick-1.4.4.ttl', format='turtle')
def beneath(child, parent):
    todo, seen = [child], set()
    while todo:
        current = todo.pop()
        if current == parent:
            return True
        if current in seen:
            continue
        seen.add(current)
        todo.extend(x for x in ontology.objects(current, RDFS.subClassOf) if isinstance(x, URIRef))
    return False

result = {'protocol': protocol, 'parser': {'rdflib': rdflib.__version__},
          'definitions': [
              {'class': 'Equipment', 'class type': 'entity', 'plural': 'Equipments', 'iri': 'String', 'kind': 'String', '<points': '[Point]'},
              {'class': 'Point', 'class type': 'entity', 'plural': 'Points', 'iri': 'String', 'kind': 'String', 'equipment': 'Equipment'}],
          'models': []}
for model in protocol['models']:
    graph = Graph().parse(dataset / f'raw/{model}.ttl', format='turtle')
    pairs = set(graph.subject_objects(brick.hasPoint)) | {(e, p) for p, e in graph.subject_objects(brick.isPointOf)}
    owners = defaultdict(set)
    for e, p in pairs:
        owners[p].add(e)
    types = {n: sorted(str(t) for t in graph.objects(n, RDF.type)) for pair in pairs for n in pair}
    eligible, excluded = [], Counter()
    kinds = {}
    for e, p in sorted(pairs):
        if not isinstance(e, URIRef) or not isinstance(p, URIRef):
            excluded['non_iri_endpoint'] += 1
            continue
        if len(owners[p]) != 1:
            excluded['multiple_owners'] += 1
            continue
        et = [t for t in types[e] if beneath(URIRef(t), brick.Equipment)]
        pt = [t for t in types[p] if beneath(URIRef(t), brick.Point)]
        if not et or not pt:
            excluded['outside_named_subclass_fragment'] += 1
            continue
        kinds[e], kinds[p] = et[0], pt[0]
        eligible.append((str(e), str(p)))
    def rank(pair):
        return hashlib.sha256(f"{protocol['seed']}|{model}|{pair[0]}|{pair[1]}".encode()).hexdigest()
    selected = sorted(eligible, key=rank)[:protocol['max_points_per_model']]
    assert selected, f'{model}: zero supported pairs (retain as unsupported, do not substitute another model)'
    equipments = [{'id': i, 'iri': iri, 'kind': kinds[URIRef(iri)], 'source_types': types[URIRef(iri)]}
                  for i, iri in enumerate(sorted({e for e, p in selected}), 1)]
    ids = {e['iri']: e['id'] for e in equipments}
    points = [{'id': i, 'iri': p, 'kind': kinds[URIRef(p)], 'equipment_id': ids[e], 'source_types': types[URIRef(p)]}
              for i, (e, p) in enumerate(sorted(selected, key=lambda x: x[1]), 1)]
    kind = sorted(p['kind'] for p in points)[0]
    queries = [
        ('equipment-count', 'equipments.count()', 'SELECT COUNT(*) FROM equipment', [], 'scalar'),
        ('point-count', 'points.count()', 'SELECT COUNT(*) FROM point', [], 'scalar'),
        ('point-kind-filter', f'points.filter(p -> p.kind == {json.dumps(kind)}).count()', 'SELECT COUNT(*) FROM point WHERE kind = ?', [kind], 'scalar'),
        ('point-projection', 'points.map(p -> p.iri).to_list()', 'SELECT iri FROM point', [], 'bag'),
        ('forward-navigation', 'points.map(p -> p.equipment().iri).to_list()', 'SELECT e.iri FROM point p JOIN equipment e ON p.equipment_id=e.id', [], 'bag'),
        ('reverse-navigation-count', 'equipments.map(e -> e.points().count()).sum(x -> x)', 'SELECT SUM(n) FROM (SELECT e.id, COUNT(p.id) AS n FROM equipment e LEFT JOIN point p ON e.id=p.equipment_id GROUP BY e.id)', [], 'scalar'),
        ('ordered-window', 'points.order_by(p -> p.iri).skip(1).take(3).map(p -> p.iri).to_list()', 'SELECT iri FROM point ORDER BY iri LIMIT 3 OFFSET 1', [], 'sequence'),
        ('empty-filter', 'points.filter(p -> p.id < 0).count()', 'SELECT COUNT(*) FROM point WHERE id < 0', [], 'scalar')]
    assert [q[0] for q in queries] == protocol['query_ids']
    result['models'].append({'id': model, 'equipments': equipments, 'points': points, 'filter_kind': kind,
       'mapping_report': {'input_triples': len(graph), 'input_predicates': dict(sorted(Counter(str(p) for s,p,o in graph).items())),
           'explicit_relation_pairs': len(pairs), 'eligible_pairs': len(eligible), 'exclusions': dict(excluded),
           'selected_pairs': len(selected), 'omitted_by_smoke_cap': len(eligible)-len(selected),
           'retained_iri_nodes': len(equipments)+len(points), 'multi_typed_selected_nodes': sum(len(n['source_types'])>1 for n in equipments+points),
           'type_projection': 'Lexicographically first supported type in kind; all original types retained as source_types provenance.',
           'unmapped': ['Other RDF predicates', 'blank nodes/literal values/external references', 'OWL equivalence/restrictions/import reasoning', 'SHACL', 'units/timeseries/actuation']},
       'queries': [{'id': qid, 'sample_id': f'brick-v1-{model}-{qid}', 'expression': expr,
                    'oracle_sql': sql, 'parameters': params, 'comparison': comparison}
                   for qid, expr, sql, params, comparison in queries]})
path = dataset / 'fixture.json'
data = (json.dumps(result, indent=2, ensure_ascii=False) + '\n').encode()
if path.exists() and path.read_bytes() != data:
    raise SystemExit('Fixture changed; revise protocol ID and retain the old fixture.')
path.write_bytes(data)
print(json.dumps([{ 'model': m['id'], **m['mapping_report']} for m in result['models']], indent=2))
