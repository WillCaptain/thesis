# WatDiv v0.6

辅助查询形状压力基准，不是 Brick 主世界。官方站点：[WatDiv](https://dsg.uwaterloo.ca/watdiv/)。

| 冻结项 | 值 |
|---|---|
| Generator | WatDiv **v0.6** (`raw/watdiv_v06.tar`) |
| 官方 MD5 | `9eac247dfdec044d7fa0141ea3ad361f`（已核对） |
| 数据模型 | tarball 内 `watdiv/model/wsdbm-data-model.txt` |
| Basic Test | 20 templates：L1–L5, S1–S7, F1–F5, C1–C3（`basic-templates.checksums.json`） |
| D03 规模 | scale factor **1**（官方约 105k triples；本机生成 115060 行 NT） |
| Seed | **官方 CLI 无 seed**。`srand(time(NULL))`，间隔数秒的两次生成 **SHA 不同** |

因此 WatDiv **实例图不能**像 LUBM(1,0) 那样用 seed 复现。后续 RQ2/RQ5 run 必须在该次 manifest 记录所生成 NT 的 SHA-256；不得把某次随机快照冒充官方数据集。Incremental/Mixed linear 套件不在本冻结范围。

**不要把生成的 NT 提交进 git。** 使用条件：引用 Aluç, Hartig, Özsu, Daudjee, ISWC 2014；软件 as-is。

本机编译备忘（不写入锁定 tarball）：Boost 1.92 需 `-std=c++17`；`statistics.cpp` 的 `random_shuffle` 在 C++17 中已移除。必须在 `bin/Release` 目录运行，以便 `../../files/firstnames.txt` 解析。

```bash
python3 experiments/scripts/fetch_watdiv.py
python3 experiments/scripts/generate_watdiv.py --scale 1
```
