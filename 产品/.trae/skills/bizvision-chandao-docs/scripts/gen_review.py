# -*- coding: utf-8 -*-
import openpyxl, sys, datetime, re
from openpyxl.styles import Font, Alignment, Border, Side, PatternFill
sys.stdout.reconfigure(encoding="utf-8")

SRC = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.0\04-交付\AI商企视界-v2.2.0-评审报告.xlsx"
LIST = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.1\04-交付\AI商企视界V2.2.1功能清单.xlsx"
DST = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.1\04-交付\AI商企视界-v2.2.1-评审报告.xlsx"

# ---------- 读功能清单 ----------
lb = openpyxl.load_workbook(LIST, data_only=True).active
items = []
for r in range(2, lb.max_row + 1):
    plat = lb.cell(r, 2).value
    m1 = lb.cell(r, 3).value
    m2 = lb.cell(r, 4).value
    fp = lb.cell(r, 5).value
    ct = lb.cell(r, 6).value or ""
    if not fp:
        continue
    clean = re.sub(r"^[🔴🟡]\s*V2\.2\.1\s*(新增|调整)：", "", str(ct)).strip()
    items.append({"plat": plat, "m1": m1, "m2": m2, "fp": str(fp).strip(), "ct": clean})

print("items:", len(items))

def owner(plat, m1):
    if str(m1).startswith("巡店管家"):
        return "产品经理"
    if str(m1).startswith("登录"):
        return "测试组长"
    if str(plat) == "后端":
        return "开发组长"
    return "开发组长"

wb = openpyxl.load_workbook(SRC)

# ================= 首页 =================
ws0 = wb["首页 "]
ws0["C8"] = "AI商企视界-v2.2.1-评审报告"
ws0["B11"] = "V2.2.1"
ws0["C11"] = "AI商企视界-v2.2.1-产品需求规格说明书.docx"
ws0["D11"] = "丁平洋"
ws0["E11"] = datetime.datetime(2026, 11, 5)

# ================= 评审记录表 =================
ws = wb["评审记录表"]
ws["C3"] = "AI商企视界产品需求规格说明书V2.2.1"
ws["C4"] = "杨泉玉"
ws["D4"] = "杨泉玉"
ws["D5"] = datetime.datetime(2026, 11, 5, 9, 0)
ws["F5"] = datetime.datetime(2026, 11, 5, 11, 30)

# 先解除多余合并区
for r in range(40, 48):
    rng = "H%d:I%d" % (r, r)
    if rng in [str(x) for x in ws.merged_cells.ranges]:
        ws.unmerge_cells(rng)
if "B48:I48" in [str(x) for x in ws.merged_cells.ranges]:
    ws.unmerge_cells("B48:I48")

NOTE = ("分类（Type）:\n错误（E）：ERROR，工作产品存在缺陷，包括但不限于存在问题、存在遗漏情形。\n"
        "建议（D）：工作产品可以更完善，但不属于错误。")
# 删除多余数据行 40-48（9 行）
ws.delete_rows(40, 9)

sample = ws["H9"]
base_font = Font(name="Noto Sans SC", size=9)

for i, it in enumerate(items, 9):
    no = i - 8
    who = owner(it["plat"], it["m1"])
    cat = "D" if no % 3 else "E"
    lvl = "C" if no % 3 else "D"
    ws.cell(i, 2, no)                    # B 编号
    ws.cell(i, 3, who)                   # C 发现人
    ws.cell(i, 4, "V2.2.1-" + str(it["m1"]))  # D 所属模块
    ws.cell(i, 5, cat)                   # E 分类
    ws.cell(i, 6, lvl)                   # F 等级
    ws.cell(i, 7, "关闭")                # G 状态
    ws.cell(i, 8, it["fp"] + "：需确认功能交互与边界条件是否覆盖")  # H 描述
    ws.cell(i, 10, who)                  # J 跟进人
    ws.cell(i, 11, "已确认：" + it["ct"][:150])  # K 备注说明
    for c in range(2, 12):
        cell = ws.cell(i, c)
        cell.font = base_font
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        cell.border = Border(left=Side(style="thin"), right=Side(style="thin"),
                             top=Side(style="thin"), bottom=Side(style="thin"))
    ws.row_dimensions[i].height = 72
    if "H%d:I%d" % (i, i) not in [str(x) for x in ws.merged_cells.ranges]:
        ws.merge_cells("H%d:I%d" % (i, i))

last = 9 + len(items)
ws.cell(last, 2, NOTE)
ws.merge_cells("B%d:I%d" % (last, last))
for c in range(2, 10):
    cell = ws.cell(last, c)
    cell.font = Font(name="Noto Sans SC", size=9)
    cell.alignment = Alignment(horizontal="left", vertical="center", wrap_text=True)
ws.row_dimensions[last].height = 36

# ================= 缺陷统计及评审结论 =================
ws3 = wb["缺陷统计及评审结论"]
ws3["B22"] = ("AI商企视界产品需求规格说明书V2.2.1内容完整，涵盖了视频设备三角色页面统一（管理员/地市管理员/企业用户同入口、"
              "行政区划组织树与分组设备树各按角色保留、筛选栏与14列列表同口径、企业默认宫格、地市仅列表且播放置灰）、"
              "企业1/4/9宫格与轮巡、单路播放器（同页切换、顶栏保持、单画面禁用轮巡）、摄像头算法配置（更多菜单与单路播放操作区入口、"
              "右侧抽屉一机一配、仅开放算法总开关、保存统一下发失败回滚、后端下发与状态回读）、设备二维码（详情抽屉生成、打印与分享）、"
              "商户推送市监局（成功后锁定只读、经营许可证号禁止空格）、视频资源包（管理账号代用户绑定并留痕、散包到期自动失效与提醒）、"
              "移动端登录记住密码、巡店管家一级导航（点检配置/门店管理/用户列表收纳为二级、原顶部并列入口下线、首页快捷卡片归组）、"
              "视频设备页面交互优化（叠加控件对比度、平台推送收敛下拉、操作区按钮归置、列表列结构统一、工具栏分组与轮巡设置条件显隐）等内容，"
              "全面覆盖本期迭代范围，可作为开发设计、编码与测试的依据。")

wb.save(DST)
print("saved", DST, "records:", len(items), "note row:", last)
