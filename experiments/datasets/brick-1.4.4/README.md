# Brick smoke 输入

本目录保存官方原始文件和作者映射，来源 URL、获取时间、版本、HTTP 元数据、license 状态与 SHA-256 见 `sources.lock.json`。1.4.4 为当前实验本体；1.4.3、1.4.2 仅归档作将来演化实验输入，本轮没有运行版本差异实验。

官方索引：[Brick resources](https://brickschema.org/resources/)。`bldg1/bldg2/bldg3` 是该页 Mortar reference models 的固定选择。它们通过校验和冻结，不依赖后续下载 URL 的可变内容。本体分发许可证保留在 `raw/Brick-LICENSE`；模型专门的再分发许可证尚未确认，不把本体 BSD-3-Clause 自动套用到实例数据。

`fixture.json` 是 **作者提供的 Entitir 映射**，并非 Brick 官方运行时：Equipment/Point 各保留 IRI、一个类型标签及有向归属关系；所有原始类型作为 provenance 另存。仅对命名类计算 `rdfs:subClassOf` 可达性，不运行 OWL 等价类/限制、import、SHACL 或单位推理。没有授权策略或 action overlay。

| 模型 | 源 triples | 显式关系 | 支持关系 | 实际抽取 | 片段外排除 | 抽样未选 |
|---|---:|---:|---:|---:|---:|---:|
| bldg1 | 532 | 93 | 93 | 32 | 0 | 61 |
| bldg2 | 604 | 76 | 23 | 23 | 53 | 0 |
| bldg3 | 64 | 11 | 8 | 8 | 3 | 0 |

受支持关系指显式 `hasPoint`/`isPointOf` 去重后，点只有一个 owner 且两端具备上述命名类继承证据的关系。按 `SHA256(seed|model|equipmentIRI|pointIRI)` 排序取至多 32 对；设备/点的数字 ID 按 IRI 顺序分配。原始 `feeds`、`hasPart`、时序、blank nodes 等未进入该片段，fixture 的 mapping_report 列出谓词计数与损失类别。结果只对这 63 个点和 24 个设备的映射片段有效。

每栋八个固定查询，分别为设备计数、点计数、类型过滤、投影、正向关系、反向关系聚合、排序窗口和空结果。SQL oracle 是手写的参数化语句，Python oracle 直接对映射事实执行列表/字典运算；它们不调用 Entitir，也不从 Entitir 输出构造正确答案。

已有原始文件时离线重建：

```bash
python3 -m venv /tmp/thesis-brick-python
/tmp/thesis-brick-python/bin/python -m pip install -r experiments/requirements.txt
/tmp/thesis-brick-python/bin/python experiments/scripts/prepare_brick.py
```

脚本先核对全部源文件 SHA-256。同协议生成不同 fixture 时拒绝覆盖，必须另建协议版本。当前已有原始文件无需调用下载脚本；`fetch_brick.py` 面向空目录初始化，拒绝覆盖已有输入。
