<!-- Live Ones/Entitir world pilot; not formal. Source: results/20261003-brick-live-world-pilot/ -->
| # | Expression | Observed | Fixture / expect |
|---|---|---|:---|
| 1 | `equipments.count()` | 24 | yes |
| 2 | `points.count()` | 63 | yes |
| 3 | Air_Flow_Sensor kind filter `.count()` | 1 | yes |
| 4 | `points.map(p -> p.iri).to_list()` | 63 | yes (cardinality) |
| 5 | `points.map(p -> p.equipment().iri).to_list()` | 63 | yes (cardinality) |
| 6 | reverse `equipments.map(...points().count()).sum` | 63 | yes |
| 7 | ordered `skip(1).take(3)` IRIs | 3 | yes (cardinality) |
| 8 | `points.filter(p -> p.id < 0).count()` | 0 | yes |
| 9 | `points.filter(p -> p.not_a_field == 1).count()` | HTTP 400 `not_a_field field not found` | reject |
| 10 | `points.map(p -> p.equipment().not_a_nav).count()` | HTTP 400 `not_a_nav field not found` | reject |
