#!/usr/bin/env python3
"""Validate the thesis task DAG and render its reviewable Markdown view."""

import argparse
import json
from collections import Counter
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
BOARD = Path(__file__).with_name("THESIS-WORKBOARD.json")
OUTPUT = BOARD.with_suffix(".md")


def validate(board):
    tasks = board["tasks"]
    by_id = {task["id"]: task for task in tasks}
    if len(by_id) != len(tasks):
        raise ValueError("Duplicate task ID")
    permitted = set(board["status_contract"])
    ancestors = {}
    visiting = set()

    def visit(task_id):
        if task_id not in by_id:
            raise ValueError(f"Unknown dependency: {task_id}")
        if task_id in visiting:
            raise ValueError(f"Dependency cycle at {task_id}")
        if task_id in ancestors:
            return ancestors[task_id]
        visiting.add(task_id)
        found = set()
        for dep in by_id[task_id]["depends_on"]:
            found.add(dep)
            found.update(visit(dep))
        visiting.remove(task_id)
        ancestors[task_id] = found
        return found

    for task in tasks:
        task_id = task["id"]
        visit(task_id)
        if task["status"] not in permitted or not task["acceptance"]:
            raise ValueError(f"Invalid status or missing acceptance: {task_id}")
        if len(task["depends_on"]) != len(set(task["depends_on"])):
            raise ValueError(f"Duplicate dependency: {task_id}")
        if task["status"] == "done":
            if not task["evidence"]:
                raise ValueError(f"Completed task lacks evidence: {task_id}")
            if any(by_id[dep]["status"] != "done" for dep in task["depends_on"]):
                raise ValueError(f"Completed task has unfinished dependency: {task_id}")
        for path in task["evidence"] + task["chapters"]:
            target = (ROOT / path).resolve()
            if not target.is_relative_to(ROOT) or not target.exists():
                raise ValueError(f"Missing or external reference: {task_id}: {path}")
        if task["stage"] == "S7 最后":
            if not {"G05", "H04", "P04"}.issubset(ancestors[task_id]):
                raise ValueError(f"Unknown-event task bypasses prior audits: {task_id}")
    for path in [board["source_of_truth"], board["verification_plan"]]:
        if not (ROOT / path).is_file():
            raise ValueError(f"Missing plan: {path}")
    return by_id


def readiness(task, by_id):
    if task["status"] == "done":
        return "已完成"
    if task["status"] == "in_progress":
        return "进行中"
    blocked = [dep for dep in task["depends_on"] if by_id[dep]["status"] != "done"]
    if task["status"] == "deferred_last" and blocked:
        return "最后阶段，尚未解锁"
    if blocked:
        return "等待前置任务"
    if task["human_input_required"]:
        return "可准备；需人工输入验收"
    return "可开始"


def cell(text):
    return text.replace("|", "\\|").replace("\n", " ")


def render(board, by_id):
    tasks = board["tasks"]
    counts = Counter(task["status"] for task in tasks)
    ready = [task["id"] for task in tasks if readiness(task, by_id).startswith("可")]
    lines = [
        "# 博士论文完成工作板", "",
        f"更新：{board['updated_on']}。共 {len(tasks)} 项；已完成 {counts['done']} 项。完成数只描述任务交付，不代表论文完成比例或主张已获支持。", "",
        "[总计划](THESIS-COMPLETION-PLAN.md) · [Entitir 验证计划](../../experiments/ENTITIR-VERIFICATION-PLAN.md) · [可编辑 JSON](THESIS-WORKBOARD.json)", "",
        "本视图从 JSON 生成；更新任务后，在仓库根运行 `python3 internal/management/render_thesis_workboard.py`。使用 `--check` 校验依赖、证据路径与视图一致性。", "",
        "- `done`：交付已验收并附实际证据。实验得到有效反例也可完成任务，但必须同步收窄主张或保留问题开放。",
        "- `todo`：尚未完成，依赖关闭后可开始；需人工输入的事项可先准备材料。",
        "- `in_progress`：正在执行，保留当前运行和问题记录。",
        "- `deferred_last`：未知事件阶段，前序主实验审计全部完成后才解锁。", "",
        "当前可开始或准备：" + "、".join(ready)
        + "。S0、D01–D04、T01–T03、T05、Q01–Q03、R01、R03、A01–A04、H01 已记录。下一主线 A05/R02；T04/W03 含审阅或作者材料。", "",
        "活跃工作量初估为 63–99 日，日历截止日期待作者给出；F09/Q03 后重估。任务板没有创建定时任务或自动执行工程修改。", "",
        "关闭工作项时填写实际 evidence，必要时增加新任务/依赖；不修改已接受的历史 run。计划产物一栏列的是待交付内容，不表示文件或功能已经存在。", "",
    ]
    for stage in dict.fromkeys(task["stage"] for task in tasks):
        lines += [f"## {stage}", "", "| 任务 | 状态与依赖 | 交付及验收 |", "|---|---|---|"]
        for task in tasks:
            if task["stage"] != stage:
                continue
            ids = task["claims"] + task["research_questions"] + task["issues"]
            title = f"**{task['id']} {cell(task['title'])}**<br>{cell(task['owner'])}"
            if ids:
                title += "<br>" + " / ".join(ids)
            status = readiness(task, by_id) + "<br>前置：" + (", ".join(task["depends_on"]) or "无")
            details = "；".join(cell(item) for item in task["acceptance"])
            if task["planned_artifacts"]:
                details += "<br>产物：" + "；".join(cell(item) for item in task["planned_artifacts"])
            if task["evidence"]:
                details += "<br>已有证据：" + "、".join(
                    f"[{Path(path).name}](../../{path})" for path in task["evidence"]
                )
            if task["chapters"]:
                details += "<br>回填：" + "、".join(
                    f"[{Path(path).name}](../../{path})" for path in task["chapters"]
                )
            lines.append(f"| {title} | {status} | {details} |")
        lines.append("")
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Validate without changing the Markdown view")
    args = parser.parse_args()
    board = json.loads(BOARD.read_text())
    by_id = validate(board)
    content = render(board, by_id)
    if args.check:
        if not OUTPUT.is_file() or OUTPUT.read_text() != content:
            raise SystemExit("Workboard view is stale; run without --check")
    else:
        OUTPUT.write_text(content)
    print(f"Validated {len(by_id)} tasks: acyclic dependencies, existing evidence/references, unknown-event gates, synchronized Markdown.")


if __name__ == "__main__":
    main()
