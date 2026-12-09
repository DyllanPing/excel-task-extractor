# -*- coding: utf-8 -*-
import openpyxl, sys
from openpyxl.styles import Font, Alignment, Border, Side, PatternFill
from openpyxl.utils import get_column_letter
sys.stdout.reconfigure(encoding="utf-8")

SRC = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.1\02-需求\AI商企视界V2.2.1功能清单.xlsx"
DST = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.1\04-交付\AI商企视界V2.2.1功能清单.xlsx"

src = openpyxl.load_workbook(SRC, data_only=True).active
rows = []
cur = {"plat": "", "m1": "", "m2": ""}
for r in range(2, src.max_row + 1):
    plat = src.cell(r, 1).value
    m1 = src.cell(r, 2).value
    m2 = src.cell(r, 3).value
    fp = src.cell(r, 4).value
    ct = src.cell(r, 5).value
    rk = src.cell(r, 6).value
    if plat: cur["plat"] = str(plat).strip()
    if m1: cur["m1"] = str(m1).strip()
    if m2: cur["m2"] = str(m2).strip()
    if not fp:
        continue
    rows.append({
        "plat": cur["plat"], "m1": cur["m1"], "m2": cur["m2"],
        "fp": str(fp).strip(), "ct": (str(ct).strip() if ct else ""),
        "rk": (str(rk).strip() if rk else "")
    })

def proto_state(plat, ct):
    p = plat
    if "后端" in p and ("Web" in p or "移动" in p or "PC" in p):
        return "后端+前端"
    if "后端" in p:
        return "后端"
    if p == "Web":
        return "PC原型"
    if p in ("移动端", "APP"):
        return "APP原型"
    if "Web" in p or "移动" in p:
        return "APP/PC原型"
    if "PC" in p:
        return "PC原型"
    return "APP/PC原型"

wb = openpyxl.Workbook()
ws = wb.active
ws.title = "功能清单"

HEADERS = ["序号", "平台", "一级模块", "二级模块", "功能点", "迭代内容", "备注", "原型状态"]
WIDTHS = [6.0, 12.0, 14.0, 18.0, 28.0, 60.0, 34.0, 16.0]
for i, w in enumerate(WIDTHS, 1):
    ws.column_dimensions[get_column_letter(i)].width = w

thin = Side(style="thin", color="FFB4B4B4")
border = Border(left=thin, right=thin, top=thin, bottom=thin)
hdr_fill = PatternFill("solid", fgColor="FFD9E1F2")
hdr_font = Font(name="宋体", size=11, bold=True)
body_font = Font(name="宋体", size=10)

for c, h in enumerate(HEADERS, 1):
    cell = ws.cell(1, c, h)
    cell.fill = hdr_fill
    cell.font = hdr_font
    cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
    cell.border = border
ws.row_dimensions[1].height = 22

for idx, d in enumerate(rows, 1):
    vals = [idx, d["plat"], d["m1"], d["m2"], d["fp"], d["ct"], d["rk"], proto_state(d["plat"], d["ct"])]
    for c, v in enumerate(vals, 1):
        cell = ws.cell(idx + 1, c, v)
        cell.font = body_font
        cell.border = border
        if c == 1:
            cell.alignment = Alignment(horizontal="center", vertical="center")
        elif c in (2, 8):
            cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        else:
            cell.alignment = Alignment(horizontal="left", vertical="center", wrap_text=True)
    ws.row_dimensions[idx + 1].height = 36

ws.freeze_panes = "A2"
wb.save(DST)
print("saved", DST, "rows:", len(rows))
for d in rows:
    print(" ", d["plat"], "|", d["m1"], "|", d["m2"], "|", d["fp"][:30])
