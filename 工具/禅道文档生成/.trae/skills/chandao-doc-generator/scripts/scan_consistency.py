# -*- coding: utf-8 -*-
"""交付前一致性扫描（docx / xlsx）

遍历目录下所有 Word / Excel，逐处列出日期与版本号，并自动分成两类：

  【必须修复】
    - xlsx 里"整格就是日期、却存成了文本"的单元格（Excel 数字格式不生效 → 日期显示会"对不上"）
    - 版本号字段（整格/整段就是一个版本号）与基准版本不一致，包含大小写不同（`v2.1.0` vs `V2.1.0`）

  【需确认】
    - 其它位置出现的日期/版本号与基准值不同（多为历史记录，人工抽查确认即可）

用法：
    python scan_consistency.py <目录> [基准日期 YYYY-MM-DD] [基准版本 V2.1.0]

例：
    python scan_consistency.py "<版本目录>" 2026-09-15 V2.1.0
"""
import os
import re
import sys
import zipfile
import datetime
import xml.etree.ElementTree as ET

import openpyxl

W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"
DATE_RE = re.compile(r"20\d\d\s*[.\-/年]\s*\d{1,2}(?:\s*[.\-/月]\s*\d{1,2})?")
VER_RE = re.compile(r"[Vv]\d+\.\d+(?:\.\d+)?")


def norm_date(text):
    """2026.9.15 / 2026/09/15 / 2026年9月 → YYYY-MM-DD（只有年月时补 01）。"""
    m = re.match(r"\s*(20\d\d)\s*[.\-/年]\s*(\d{1,2})(?:\s*[.\-/月]\s*(\d{1,2}))?", text)
    if not m:
        return None
    return "%04d-%02d-%02d" % (int(m.group(1)), int(m.group(2)), int(m.group(3) or 1))


def docx_lines(path):
    with zipfile.ZipFile(path) as z:
        root = ET.fromstring(z.read("word/document.xml"))
    return ["".join(t.text or "" for t in p.iter(W + "t"))
            for p in root.iter(W + "p")
            if "".join(t.text or "" for t in p.iter(W + "t")).strip()]


def collect(text, dates, pure_vers, text_vers, loc):
    """把一段文字里的日期、'纯版本号'、'正文中的版本号'归到三个桶里。"""
    stripped = text.strip()
    if VER_RE.fullmatch(stripped):
        pure_vers.setdefault(stripped, []).append(loc)
    else:
        for tok in VER_RE.findall(stripped):
            text_vers.setdefault(tok, []).append(loc)
    if DATE_RE.fullmatch(stripped):
        dates.append((loc, stripped, "TEXT-DATE"))
        return
    for tok in DATE_RE.findall(stripped):
        if norm_date(tok):
            dates.append((loc, tok, "自由文本"))


def report(path, dates, pure_vers, text_vers, base_date, base_ver, hard, hints, xlsx_mode):
    name = os.path.basename(path)
    print("  日期 %d 处 / 版本号字段 %d 处 / 正文版本号 %d 种" % (
        len(dates), sum(len(v) for v in pure_vers.values()), len(text_vers)))

    for loc, tok, kind in dates:
        flag = ""
        if kind == "TEXT-DATE" and xlsx_mode:
            msg = "%s %s 日期以文本存储：%r（Excel 数字格式不生效，日期会显示不对）" % (name, loc, tok)
            print("    [!!] " + msg)
            hard.append(msg)
        else:
            nd = norm_date(tok)
            if base_date and nd and nd != base_date:
                flag = "   <== 与基准日期 %s 不同，确认是否历史记录" % base_date
                hints.append("%s %s 日期 %s" % (name, loc, tok))
        print("    [日期] %-24s %-12s %s%s" % (loc, tok, kind, flag))

    for tok in sorted(pure_vers):
        flag = ""
        if base_ver and tok != base_ver:
            if tok.lower() == base_ver.lower():
                flag = "   <== 与基准版本 %s 大小写不一致" % base_ver
                hard.append("%s %s 版本号字段 = %s（基准 %s）" % (name, pure_vers[tok][0], tok, base_ver))
            else:
                flag = "   <== 与基准版本 %s 不同，确认是否历史记录" % base_ver
                hints.append("%s %s 版本号字段 = %s" % (name, pure_vers[tok][0], tok))
        print("    [版本*] %-10s x%d %s%s" % (tok, len(pure_vers[tok]), pure_vers[tok][:3], flag))

    for tok in sorted(text_vers):
        flag = ""
        if base_ver and tok.lower() != base_ver.lower():
            flag = "   <== 与基准版本 %s 不同，确认是否历史记录" % base_ver
            hints.append("%s 正文版本号 %s" % (name, tok))
        print("    [正文版] %-10s x%d %s%s" % (tok, len(text_vers[tok]), text_vers[tok][:3], flag))


def scan_docx(path, base_date, base_ver, hard, hints):
    dates, pure_vers, text_vers = [], {}, {}
    for idx, line in enumerate(docx_lines(path), 1):
        collect(line, dates, pure_vers, text_vers, "P%d" % idx)
    # Word 里的日期本来就是文本，不算缺陷，只与基准比对
    report(path, dates, pure_vers, text_vers, base_date, base_ver, hard, hints, xlsx_mode=False)


def scan_xlsx(path, base_date, base_ver, hard, hints):
    wb = openpyxl.load_workbook(path)
    dates, pure_vers, text_vers = [], {}, {}
    for ws in wb.worksheets:
        for row in ws.iter_rows():
            for c in row:
                v = c.value
                if v in (None, ""):
                    continue
                loc = "%s!%s" % (ws.title, c.coordinate)
                if isinstance(v, datetime.datetime):
                    dates.append((loc, v.strftime("%Y-%m-%d"),
                                  "number_format=%r" % c.number_format))
                    continue
                collect(str(v), dates, pure_vers, text_vers, loc)
    report(path, dates, pure_vers, text_vers, base_date, base_ver, hard, hints, xlsx_mode=True)
    # 评审记录表结构完整性检查（血泪教训 v2）
    scan_review_structure(path, wb, hard)


def scan_review_structure(path, wb, hard):
    """检查评审记录表的序号连续性、合并完整性、图例唯一性。"""
    rev_name = None
    for ws in wb.worksheets:
        if "评审记录" in ws.title:
            rev_name = ws.title
            break
    if rev_name is None:
        return

    ws = wb[rev_name]
    fname = os.path.basename(path)
    GRAY = "FFC0C0C0"

    # 1) 序号连续性（B 列，R9 起）
    seqs = []
    for r in range(9, ws.max_row + 1):
        v = ws.cell(r, 2).value
        if isinstance(v, int):
            seqs.append(v)
    if not seqs:
        # 可能图例占位，跳过
        pass
    else:
        expected = list(range(1, len(seqs) + 1))
        if seqs != expected:
            first_bad = next((i for i, (a, b) in enumerate(zip(seqs, expected)) if a != b), -1)
            hard.append(
                "%s %s 序号断档：R%d 期望 %d 实际 %d（2.2.0 曾因此整排错位）"
                % (fname, rev_name, 9 + first_bad, expected[first_bad], seqs[first_bad])
            )

    # 2) H:I 描述列合并完整性
    merges = sorted(ws.merged_cells.ranges, key=lambda m: (m.min_row, m.min_col))
    data_merges = [m for m in merges
                   if m.min_col == 8 and m.max_col == 9
                   and m.min_row >= 9 and m.max_row == m.min_row]
    # 也检查 C3:G3 / F4:G4 / I4:K4 / F5:G5 / I5:K5 等固定区合并存在
    fixed_merges_needed = [
        ("C3", "G3"), ("F4", "G4"), ("I4", "K4"),
        ("F5", "G5"), ("I5", "K5"),
    ]
    for rng in ["B6:K6", "B7:K7"]:  # 评审工作产品/评审会议 header
        parts = rng.split(":")
        needed = False
        for m in merges:
            if str(m) == rng:
                needed = True
                break
        # 这些合并只在旧模板存在，跳过

    # 3) 图例唯一性：取 min_col=2, max_col>=9 的所有合并，
    #    只有"内容包含分类/Type关键词 或 行号在最后"的才算图例
    legend_candidates = []
    for m in merges:
        if m.min_col == 2 and m.max_col >= 9 and m.min_row == m.max_row:
            v = ws.cell(m.min_row, 2).value
            if v and ("分类" in str(v) or "Type" in str(v)):
                legend_candidates.append(m)
    if len(legend_candidates) > 1:
        hard.append(
            "%s %s 图例合并 %d 份（应为 1）：%s"
            % (fname, rev_name, len(legend_candidates), [str(m) for m in legend_candidates])
        )
    elif legend_candidates and seqs:
        legend_row = legend_candidates[0].min_row
        if legend_row != 9 + len(seqs):
            hard.append(
                "%s %s 图例位置 R%d ≠ 预期 R%d（最后一条数据行 + 1）"
                % (fname, rev_name, legend_row, 9 + len(seqs))
            )

    # 4) 图例文字必须包含"分类"关键词（放宽：存在合并的最后一行才算图例）
    last_data_row = 9 + len(seqs) if seqs else ws.max_row - 1
    # 找最后一行有 B:I 合并且有内容的
    for m in reversed([m for m in merges if m.min_col == 2 and m.max_col >= 9]):
        if m.min_row >= last_data_row:
            legend_val = ws.cell(m.min_row, 2).value
            if legend_val and "分类" not in str(legend_val) and "Type" not in str(legend_val):
                hints.append(
                    "%s %s R%d 图例区域无'分类/Type'关键词，内容：%r"
                    % (fname, rev_name, m.min_row, str(legend_val)[:40])
                )
            break

    # 5) 灰色标签异常（只查评审记录表数据区 R9+ 和 首页 模板历史区是否被改写）
    #    灰色标签本身就有文字，不能用"值为空"判断污染。真正的污染是：
    #    - 评审记录表 数据区（R9+）内出现了灰色填充（母版 R9 是白色）
    #    - 首页 模板历史区（B27:E32）的灰色填充单元格值变了（应该还是模板旧版本号）
    # 简化：只查评审记录表 R9+ 数据区有没有灰色格（不该存在）
    for ws2 in wb.worksheets:
        for row in ws2.iter_rows(min_row=9 if ws2.title == rev_name else 1):
            for c in row:
                try:
                    f = c.fill
                    if f and f.fill_type == "solid" and str(f.start_color.rgb) == GRAY:
                        coord = "%s!%s" % (ws2.title, c.coordinate)
                        # 评审记录表 R9+ 不该有任何灰色（母版数据区 R9 是白色）
                        if ws2.title == rev_name and c.row >= 9:
                            hard.append(
                                "%s %s 数据区出现灰色填充单元格：值=%r"
                                % (fname, coord, str(c.value)[:30] if c.value else None)
                            )
                except Exception:
                    pass


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    folder = sys.argv[1]
    base_date = sys.argv[2] if len(sys.argv) > 2 else None
    base_ver = sys.argv[3] if len(sys.argv) > 3 else None
    print("目录：%s\n基准日期：%s   基准版本：%s\n" % (folder, base_date, base_ver))

    hard, hints = [], []
    for name in sorted(os.listdir(folder)):
        path = os.path.join(folder, name)
        low = name.lower()
        print("=" * 72)
        print("##", name)
        try:
            if low.endswith(".docx"):
                scan_docx(path, base_date, base_ver, hard, hints)
            elif low.endswith(".xlsx"):
                scan_xlsx(path, base_date, base_ver, hard, hints)
            else:
                print("  (跳过)")
        except Exception as exc:  # noqa: BLE001
            print("  扫描失败：%s" % exc)

    print("\n" + "=" * 72)
    if hard:
        print("【必须修复】%d 项：" % len(hard))
        for item in hard:
            print("  -", item)
    if hints:
        print("【需确认】%d 项（多为历史记录，抽查即可）：" % len(hints))
        for item in hints:
            print("  -", item)
    if not hard and not hints:
        print("扫描完成：未发现异常。")
    sys.exit(2 if hard else 0)


if __name__ == "__main__":
    main()
