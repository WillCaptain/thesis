# LUBM Univ-Bench + UBA 1.7

辅助规模基准，不是 Brick 主世界。官方站点：[LUBM](https://swat.cse.lehigh.edu/projects/lubm/)。

| 冻结项 | 值 |
|---|---|
| Generator | UBA **1.7** (`raw/uba1.7.zip`) |
| Linux 路径补丁 | `raw/GeneratorLinuxFix.zip`（必须；否则 POSIX 路径被写成反斜杠） |
| Ontology | `raw/univ-bench.owl` ← https://swat.cse.lehigh.edu/onto/univ-bench.owl |
| 查询 | `raw/queries-sparql.txt`（14 条 SPARQL 1.0） |
| LUBM(1,0) 参考答案 | `raw/answers.zip`（官方，UBA1.7） |
| 生成参数 | `-univ N -index 0 -seed 0` OWL；N ∈ {1,5,10,50,100} |
| D03 已核验 | N=1 连续两次 OWL SHA-256 一致（`lubm1-0.checksums.json`） |

**不要把生成的 `University*_*.owl` 提交进 git。** 许可 SPDX 为 NOASSERTION；公开再分发需作者/法务确认。引用 Guo, Pan, Heflin, *LUBM: A Benchmark for OWL Knowledge Base Systems*, JWS 2005.

离线核验 LUBM(1,0)：

```bash
python3 experiments/scripts/generate_lubm.py --univ 1 --verify
```

首次空目录获取（拒绝覆盖已有 raw）：`python3 experiments/scripts/fetch_lubm.py`
