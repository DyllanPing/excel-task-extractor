# -*- coding: utf-8 -*-
"""
商企视界任务书生成脚本（bizvision-task-book）

用法：
    python gen_task_book.py <config.json>

config.json 契约见 SKILL.md「配置契约」；输出 xlsx 路径由 config["输出路径"] 指定。
脚本负责：套用 assets/模板/任务书模板.xlsx 的版式与样式，写入 Sheet1 审批表字段与 Sheet2 原子功能点明细。
"""
import datetime
import json
import math
import os
import shutil
import sys

import openpyxl
from openpyxl.styles import Alignment, Border, Font, Side

HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_TEMPLATE = os.path.join(HERE, "..", "..", "..", "..", "assets", "模板", "任务书模板.xlsx")

SHEET1 = "任务书审批表-临时"
SHEET2 = "原子功能点需求评估"


def est_lines(text, chars_per_line):
    """按换行符与每行字数估算占行数，用于设置行高。"""
    n = 0
    for seg in str(text).split("\n"):
        n += max(1, math.ceil(len(seg) / chars_per_line))
    return n


def _dt(value):
    if value in (None, ""):
        return None
    if isinstance(value, datetime.datetime):
        return value
    return datetime.datetime.strptime(str(value).strip(), "%Y-%m-%d")


def build(cfg):
    out = cfg["输出路径"]
    template = cfg.get("模板", DEFAULT_TEMPLATE)
    os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
    shutil.copyfile(template, out)

    wb = openpyxl.load_workbook(out)
    ws1 = wb[SHEET1]
    ws2 = wb[SHEET2]

    # ---------- Sheet1 任务书审批表 ----------
    ws1["B2"] = cfg["任务名称"]
    ws1["B3"] = cfg.get("所属领域", "商企楼园")
    ws1["E3"] = cfg.get("预计签约时间", "/")
    ws1["B4"] = cfg.get("项目金额", "/")
    ws1["E4"] = cfg.get("工作量", "/")
    ws1["B5"] = cfg.get("需求提出人", "省商企BU")
    ws1["E5"] = cfg.get("需求提出部门", "省商企BU")
    ws1["B6"] = _dt(cfg["需求提出时间"])
    ws1["E6"] = _dt(cfg["期待上线时间"])
    ws1["B7"] = cfg["团队人员名单"]
    ws1["B8"] = _dt(cfg["起始时间"])
    ws1["E8"] = _dt(cfg["预计结束时间"])

    biz = cfg["业务需求明细"]
    ws1["B9"] = biz
    ws1["B10"] = cfg["任务明细"]
    # B9:E9 合并区宽约 86 字符 → 中文约 40 字/行
    ws1.row_dimensions[9].height = est_lines(biz, 40) * 15 + 10

    # ---------- Sheet2 原子功能点需求评估 ----------
    ws2["A1"] = cfg.get("工作量标题", "工作量")
    rows = cfg["原子功能点"]
    if ws2.max_row >= 3:
        ws2.delete_rows(3, ws2.max_row - 2)

    font = Font(name="等线", size=12, color="FF000000")
    border = Border(left=Side(style="thin"), right=Side(style="thin"),
                    top=Side(style="thin"), bottom=Side(style="thin"))
    al_c = Alignment(horizontal="center", vertical="center", wrap_text=True)
    al_l = Alignment(horizontal="left", vertical="center", wrap_text=True)

    r = 3
    for row in rows:
        for c, val in enumerate(row, start=1):
            cell = ws2.cell(row=r, column=c)
            cell.value = val
            cell.font = font
            cell.border = border
            cell.alignment = al_l if c in (4, 5) else al_c
        # C≈17 字/行、D≈34 字/行、E≈26 字/行
        lines = max(est_lines(row[2], 17), est_lines(row[3], 34), est_lines(row[4], 26))
        ws2.row_dimensions[r].height = max(18, lines * 15 + 4)
        r += 1

    total = 0
    numeric = True
    for x in rows:
        try:
            total += int(x[5])
        except (TypeError, ValueError):
            numeric = False        # 任一行为「/」等非数值 → 人天待技术架构组评估
    ws2.cell(row=r, column=1).value = "合计"
    # 人天列（含合计行）一律留空，由业务方人工填写
    ws2.cell(row=r, column=6).value = None
    for c in range(1, 7):
        cell = ws2.cell(row=r, column=c)
        cell.font = Font(name="等线", size=12, bold=True, color="FF000000")
        cell.border = border
        cell.alignment = al_l if c == 1 else al_c
    ws2.row_dimensions[r].height = 20

    wb.save(out)
    return out, len(rows), (total if numeric else "/")


def main():
    if len(sys.argv) < 2:
        print("用法: python gen_task_book.py <config.json>")
        return 1
    with open(sys.argv[1], "r", encoding="utf-8-sig") as f:
        cfg = json.load(f)
    out, n, total = build(cfg)
    print("输出:", out)
    print("原子功能点行数:", n, "合计人天:", total)
    return 0


if __name__ == "__main__":
    sys.exit(main())
