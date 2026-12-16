# -*- coding: utf-8 -*-
"""
zentao-fill / 数据准备脚本
把 Excel 需求数据转换成内置浏览器可直接执行的 apply.js。

用法
----
    python read_excel.py --file "<功能清单>.xlsx" --version 2.3.0

查看页签：
    python read_excel.py --file "xxx.xlsx" --list-sheets

干跑（只打印识别结果，不写文件）：
    python read_excel.py --file "xxx.xlsx" --version 2.3.0 --dry-run

输出
----
    <workspace>/.trae/zentao-fill/runtime/job.json   纯数据，便于人工核对
    <workspace>/.trae/zentao-fill/runtime/apply.js   全文作为 browser_evaluate 的 script 参数

设计原则
--------
1. 表头动态识别，不硬编码列名。表头变化时本脚本自适应。
2. --version 按「版本」列过滤，多版本混表不需要先手工切分。
3. 按「平台 + 一级模块 + 二级模块」分组成一条需求，功能点明细合并进描述。
4. 标题动作前缀按源表标记判定：🔴=新增，🟡=调整；组内出现新增即判为新增。
5. emoji 在数据源头剔除（禅道库非 utf8mb4，存不了 4 字节字符）。
6. 评审人从 config.json 读取，默认「黎璞 / lipu」。
"""

import argparse
import datetime
import json
import os
import re
import sys
from pathlib import Path

try:
    import pandas as pd
except ImportError:
    sys.stderr.write("缺少 pandas，请先执行：pip install pandas openpyxl\n")
    sys.exit(2)

SKILL_DIR = Path(__file__).resolve().parents[1]


def _resolve_workspace_root():
    # 技能装在 <workspace>/.trae/skills 下：workspace = .trae 的父目录；
    # 技能装在 <workspace>/插件/<插件>/.trae/skills 下：workspace = 插件 的父目录。
    for parent in Path(__file__).resolve().parents:
        if parent.name == ".trae":
            candidate = parent.parent
            if candidate.parent.name == "插件":
                return candidate.parent.parent
            return candidate
    return Path.cwd()


WORKSPACE_ROOT = _resolve_workspace_root()
CONFIG_PATH = SKILL_DIR / "config.json"

MULTI_NEWLINE = re.compile(r"\s*\r?\n\s*")


# --------------------------------------------------------------------------- #
# 配置
# --------------------------------------------------------------------------- #
def load_config():
    if CONFIG_PATH.exists():
        with open(CONFIG_PATH, "r", encoding="utf-8") as f:
            return json.load(f)
    return {}


def cell_text(value):
    """把单元格转成干净的单行字符串。"""
    if value is None:
        return ""
    try:
        if pd.isna(value):
            return ""
    except (TypeError, ValueError):
        pass
    text = str(value)
    return MULTI_NEWLINE.sub(" ", text).strip()


# 禅道库 collation 非 utf8mb4，存不了 4 字节 emoji。
# 内置浏览器通道没有第二层兜底，所以在数据源头就清掉。
EMOJI_RE = re.compile(
    "[\U0001F000-\U0001FAFF\u2600-\u27BF\u2300-\u23FF\uFE00-\uFE0F\U0001F1E6-\U0001F1FF]"
)


def strip_emoji(text):
    return re.sub(r"\s+", " ", EMOJI_RE.sub("", text)).strip()


def detect_action(spec, default_action="新增"):
    """按源表标记判定需求动作：🔴 V2.3.0 新增 / 🟡 V2.3.0 调整。

    只在「标记 + 版本号 + 动作」出现在开头时判定，避免正文里出现「调整」二字被误判
    （例如附录里的「阈值调整需产品确认」）。
    """
    head = spec[:32]
    m = re.match(r"^\s*(?:🔴|🟡)?\s*[Vv]?[\d.]*\s*(新增|调整)", head)
    if m:
        return m.group(1)
    if "🔴" in head[:6]:
        return "新增"
    if "🟡" in head[:6]:
        return "调整"
    return default_action



# --------------------------------------------------------------------------- #
# 方案A：排期计划表
# --------------------------------------------------------------------------- #
def detect_plan_columns(df):
    """动态识别排期计划表的列。返回 dict。"""
    cols = {}
    platform_cols = []

    for col in df.columns:
        name = str(col).strip()
        compact = name.replace(" ", "")

        if "模块" in compact:
            if any(k in compact for k in ("一级", "1级", "1")):
                cols["module1"] = col
            elif any(k in compact for k in ("二级", "2级", "2")):
                cols["module2"] = col
            elif any(k in compact for k in ("三级", "3级", "3")):
                cols["module3"] = col
            else:
                cols.setdefault("module_other", []).append(col)
        elif "功能点" in compact:
            cols["module3"] = col
        elif "迭代" in compact:
            cols["spec"] = col
        elif "需求" in compact and ("名称" in compact or "标题" in compact):
            cols["title"] = col
        else:
            platform_cols.append(col)

    # 兜底：如果没识别到 module3，用最后一个未识别的列
    if "module3" not in cols:
        candidates = [c for c in df.columns if c not in cols.values() and c not in platform_cols]
        if candidates:
            cols["module3"] = candidates[-1]

    # 兜底：spec 用「迭代内容」；再兜底用 module3 右边的列
    if "spec" not in cols:
        for col in df.columns:
            if "内容" in str(col) or "描述" in str(col):
                cols["spec"] = col
                break

    cols["_platform_cols"] = platform_cols
    return cols


def fill_merged_column(df, file_path, sheet_name, col, require_cols=()):
    """把合并单元格的值填充到该合并区域中真正是需求的行（require_cols 任一非空）。"""
    try:
        from openpyxl import load_workbook
        wb = load_workbook(file_path, data_only=True)
    except Exception:
        return df
    ws = wb[sheet_name]
    col_idx = list(df.columns).index(col) + 1
    for rng in ws.merged_cells.ranges:
        # 表头占第 1 行；跨入表头的合并区域（如 A1:A2）不是数据，不能向下填
        if rng.min_row < 2:
            continue
        if rng.min_col <= col_idx <= rng.max_col:
            value = ws.cell(row=rng.min_row, column=rng.min_col).value
            # 日期行（如排期时间）不是需求描述，跳过
            if isinstance(value, (datetime.datetime, datetime.date)):
                continue
            text = cell_text(value)
            if text == "":
                continue
            for excel_row in range(rng.min_row, rng.max_row + 1):
                row_idx = excel_row - 2  # 表头占第 1 行
                if not (0 <= row_idx < len(df)):
                    continue
                if require_cols and not any(cell_text(df.iloc[row_idx][c]) for c in require_cols):
                    continue
                df.iat[row_idx, col_idx - 1] = text
    return df


def filter_by_version(df, version):
    """按「版本」列过滤行。找不到版本列时返回原表并在 stderr 提示。"""
    if not version:
        return df
    target = str(version).strip()
    for col in df.columns:
        if "版本" in str(col):
            kept = df[df[col].astype(str).str.strip() == target]
            if len(kept) == 0:
                raise SystemExit(
                    "版本列中没有「%s」。可选值：%s"
                    % (target, "、".join(sorted(set(df[col].astype(str).str.strip()))))
                )
            return kept
    sys.stderr.write("警告：表中没有「版本」列，--version=%s 未生效\n" % target)
    return df


def read_plan_sheet(file_path, sheet_name, cfg, version=None):
    df = pd.read_excel(file_path, sheet_name=sheet_name)

    cols = detect_plan_columns(df)
    excel_cfg = cfg.get("excel", {})
    skip_values = set(excel_cfg.get("planSheetSkipPlatformValues", []))
    default_action = excel_cfg.get("defaultAction", "新增")
    tpl_with = excel_cfg.get("planSheetTitleTemplate", "【{action}】【{platform}】{module2}")
    tpl_without = excel_cfg.get("planSheetTitleTemplateNoPlatform", "【{action}】{module2}")

    module1_col = cols.get("module1")
    module2_col = cols.get("module2")
    module3_col = cols.get("module3")
    spec_col = cols.get("spec")
    title_col = cols.get("title")
    platform_cols = cols.get("_platform_cols", [])

    if module3_col is None and title_col is None:
        raise SystemExit("未能识别排期计划表的需求列。实际列名：" + " | ".join(str(c) for c in df.columns))
    if spec_col is None:
        raise SystemExit("未能识别排期计划表的『迭代内容/描述』列。实际列名：" + " | ".join(str(c) for c in df.columns))

    # 平台/模块/描述常是合并单元格，需向下填到每个功能点行。
    # 必须在版本过滤之前做：fill_merged_column 的行号映射依赖原始 Excel 行。
    require_cols = [c for c in (module3_col, module1_col, module2_col) if c is not None]
    fill_cols = [c for c in (spec_col, module1_col, module2_col, title_col) if c is not None] + platform_cols
    for col in fill_cols:
        df = fill_merged_column(df, file_path, sheet_name, col, require_cols)

    df = filter_by_version(df, version)
    df = df.dropna(how="all")

    # 优先只认名称含「平台」的列，避免工时/人员等列的数字被当成平台
    named_platform = [c for c in platform_cols if "平台" in str(c)]
    if named_platform:
        platform_cols = named_platform

    module3_header = str(module3_col).strip() if module3_col is not None else ""
    spec_header = str(spec_col).strip()

    records = []
    last_platform = ""
    for _, row in df.iterrows():
        module3 = cell_text(row.get(module3_col)) if module3_col is not None else ""
        spec = cell_text(row.get(spec_col))
        # 多行表头被读成数据行时跳过（列值等于列名）
        if module3_col is not None and module3 == module3_header and spec == spec_header:
            continue
        if not spec:
            continue
        if module3_col is not None and not module3:
            continue

        platform = ""
        for col in platform_cols:
            val = cell_text(row.get(col))
            if val and val not in skip_values:
                platform = val
                break
        if platform:
            last_platform = platform

        module1 = cell_text(row.get(module1_col)) if module1_col is not None else ""
        module2 = cell_text(row.get(module2_col)) if module2_col is not None else ""
        # 没有二级模块时向上兜底，保证需求行不丢失
        module_label = module2 or module1 or module3

        records.append({
            "platform": platform or last_platform,
            "module1": module1,
            "module2": module_label,
            "module3": module3,
            "spec": spec,
            "title": cell_text(row.get(title_col)) if title_col is not None else "",
            "action": detect_action(spec, default_action),
        })

    # 二级模块级录入：平台 + 一级模块 + 二级模块 相同的功能点合并为一条需求
    groups, grouped = [], {}
    for rec in records:
        key = (rec["platform"], rec["module1"], rec["module2"])
        if key not in grouped:
            grouped[key] = []
            groups.append(key)
        grouped[key].append(rec)

    titles, specs, meta = [], [], []
    for key in groups:
        items = grouped[key]
        module_label = items[0]["module2"]
        platform = items[0]["platform"]
        # 组内首个功能点通常是该二级模块的主变更，动作前缀沿用它的判定
        action = items[0]["action"]

        if len(items) == 1 and items[0]["title"]:
            title = items[0]["title"]
        elif platform:
            title = tpl_with.format(action=action, platform=platform,
                                    module2=module_label, module3=module_label)
        else:
            title = tpl_without.format(action=action, module2=module_label, module3=module_label)

        if len(items) == 1:
            spec = items[0]["spec"]
        else:
            parts = []
            for r in items:
                part = strip_emoji(r["spec"])
                # 用功能点名当前缀，保住二级模块下的明细可追溯
                if r["module3"] and not part.startswith(r["module3"]):
                    part = r["module3"] + "：" + part
                parts.append(part)
            spec = re.sub(r"\s*；\s*", "；", "；".join(parts))

        title = strip_emoji(title)
        spec = strip_emoji(spec)
        if not title or not spec:
            continue

        titles.append(title)
        specs.append(spec)
        meta.append({
            "module2": module_label,
            "module1": items[0]["module1"],
            "platform": platform,
            "action": action,
            "points": len(items),
        })

    header_used = {
        "module2": str(module2_col) if module2_col is not None else "(未识别，按一级模块/功能点兜底)",
        "module3": module3_header if module3_col is not None else "(未识别)",
        "spec": spec_header,
        "title": str(title_col) if title_col is not None else "(由 平台+二级模块 拼接)",
        "platform_cols": [str(c) for c in platform_cols],
        "groupBy": "平台 + 一级模块 + 二级模块",
    }
    return titles, specs, meta, header_used


# --------------------------------------------------------------------------- #
# 方案B：禅道需求录入表
# --------------------------------------------------------------------------- #
def detect_record_columns(df):
    title_col, spec_col = None, None

    for col in df.columns:
        name = str(col).strip()
        if "需求" in name and ("名称" in name or "标题" in name):
            title_col = col
        elif "需求" in name and ("描述" in name or "内容" in name or "说明" in name):
            spec_col = col

    if title_col is None:
        for col in df.columns:
            name = str(col).strip()
            if "名称" in name or "标题" in name or "需求" in name:
                title_col = col
                break
    if spec_col is None:
        for col in df.columns:
            name = str(col).strip()
            if col == title_col:
                continue
            if "描述" in name or "内容" in name or "说明" in name:
                spec_col = col
                break

    return title_col, spec_col


def read_record_sheet(file_path, sheet_name, cfg):
    df = pd.read_excel(file_path, sheet_name=sheet_name) if sheet_name else pd.read_excel(file_path)
    df = df.dropna(how="all")

    title_col, spec_col = detect_record_columns(df)
    if title_col is None:
        raise SystemExit("未能识别『需求名称』列。实际列名：" + " | ".join(str(c) for c in df.columns))
    if spec_col is None:
        raise SystemExit("未能识别『需求描述』列。实际列名：" + " | ".join(str(c) for c in df.columns))

    titles, specs, meta = [], [], []
    for _, row in df.iterrows():
        title = cell_text(row.get(title_col))
        spec = cell_text(row.get(spec_col))
        if not title and not spec:
            continue
        titles.append(strip_emoji(title))
        specs.append(strip_emoji(spec))
        meta.append({})

    header_used = {"title": str(title_col), "spec": str(spec_col)}
    return titles, specs, meta, header_used


# --------------------------------------------------------------------------- #
# 自动探测 Excel 结构（Task 3：Agent 不感知 Excel 格式，Python 内部识别）
# --------------------------------------------------------------------------- #
def detect_sheet_structure(file_path):
    """遍历所有 sheet，识别列结构，返回最佳匹配 sheet + mode。"""
    xls = pd.ExcelFile(file_path)
    candidates = []  # [(sheet_name, mode, score, col_signature)]

    for sheet_name in xls.sheet_names:
        try:
            # 只读前 5 行判断列名，性能好
            df_head = pd.read_excel(file_path, sheet_name=sheet_name, nrows=5)
            cols = [str(c).strip() for c in df_head.columns]
            all_cols_joined = " ".join(cols)

            # 判断 plan 模式（含「迭代」列 或 「迭代内容」）
            if any("迭代" in c for c in cols):
                candidates.append((sheet_name, "plan", 10, "plan"))
                continue

            # 判断 record 模式（同时含「需求名称」/「标题」 + 「需求描述」/「内容」）
            has_title = any(("需求" in c or "名称" in c or "标题" in c) and ("需求" in c or "名称" in c or "标题" in c) for c in cols)
            has_spec = any(("描述" in c or "内容" in c or "说明" in c) and ("需求" in c or "描述" in c or "内容" in c) for c in cols)
            # 更精确的 record 判断：标题和描述列名同时出现
            has_req_title = any("需求" in c and ("名称" in c or "标题" in c) for c in cols)
            has_req_spec = any("需求" in c and ("描述" in c or "内容" in c or "说明" in c) for c in cols)
            if has_req_title and has_req_spec:
                candidates.append((sheet_name, "record", 9, "record"))
                continue

            # fallback：只看列数最多的 sheet
            candidates.append((sheet_name, "fallback", len(cols), "fallback"))
        except Exception:
            continue

    if not candidates:
        return None, None, "no_valid_sheet"

    # 优先取 score 最高的，同分时取 sheet 名里带版本号的
    candidates.sort(key=lambda x: (-x[2], 0 if re.search(r"\d+\.\d+\.\d+", x[0] or "") else 1))
    best_sheet, best_mode, best_score, _ = candidates[0]

    # 如果有多个同 score 的候选，列出来让上层决定
    ties = [c for c in candidates if c[2] == best_score]
    if len(ties) > 1 and best_mode != "fallback":
        # 多个同优先级 sheet，返回第一个（通常是排序优先的），但记录所有候选
        all_modes = {c[1] for c in ties}
        if "plan" in all_modes:
            # 优先 plan 模式（排期计划表通常更完整）
            plan_ties = [c for c in ties if c[1] == "plan"]
            best_sheet, best_mode, best_score, _ = plan_ties[0]
        elif "record" in all_modes:
            record_ties = [c for c in ties if c[1] == "record"]
            best_sheet, best_mode, best_score, _ = record_ties[0]

    return best_sheet, best_mode, {"all_candidates": [(c[0], c[1], c[2]) for c in candidates]}


# --------------------------------------------------------------------------- #
# 生成 job 文件
# --------------------------------------------------------------------------- #
def build_inline_file(cfg, titles, specs, runtime_dir, emit="inline", no_submit=False):
    """生成 job.json，并（默认）生成可直接交给 browser_evaluate 的 runtime/apply.js。"""
    runner_cfg = cfg.get("runner", {})
    runtime_dir.mkdir(parents=True, exist_ok=True)

    reviewer = cfg.get("reviewer", {})
    reviewer_values = reviewer.get("values")
    if not isinstance(reviewer_values, list) or not reviewer_values:
        reviewer_values = [reviewer.get("value", "lipu")]
    job = {
        "titles": titles,
        "specs": specs,
        "reviewerText": reviewer.get("text", "黎璞"),
        "reviewerValue": reviewer.get("value", "lipu"),
        "reviewerValues": reviewer_values,
        "autoSave": False if no_submit else bool(runner_cfg.get("autoSave", True)),
    }

    job_json_path = runtime_dir / "job.json"
    with open(job_json_path, "w", encoding="utf-8") as f:
        json.dump(job, f, ensure_ascii=False, indent=2)

    if emit != "inline":
        return job_json_path, None

    template_path = SKILL_DIR / runner_cfg.get("inlineTemplate", "scripts/inline_runner.js")
    if not template_path.exists():
        raise SystemExit("缺少内置浏览器 Runner 模板：" + str(template_path))

    with open(template_path, "r", encoding="utf-8") as f:
        template = f.read()

    marker = "/*__ZENTAO_JOB_JSON__*/"
    if marker not in template:
        raise SystemExit("Runner 模板缺少数据注入标记 " + marker)

    job_json = json.dumps(job, ensure_ascii=False, separators=(", ", ": "))
    built = re.sub(
        r"/\*__ZENTAO_JOB_JSON__\*/.*",
        marker + " " + job_json + ";",
        template,
        count=1,
    )

    apply_path = runtime_dir / "apply.js"
    with open(apply_path, "w", encoding="utf-8") as f:
        f.write(built)

    return job_json_path, apply_path


# --------------------------------------------------------------------------- #
# main
# --------------------------------------------------------------------------- #
def main():
    parser = argparse.ArgumentParser(description="Excel -> 禅道批量录入 job / apply 脚本")
    parser.add_argument("--file", required=True, help="Excel 文件绝对路径")
    parser.add_argument("--sheet", default=None, help="页签名称，默认自动识别")
    parser.add_argument("--version", default=None, help="只取「版本」列等于该值的行，如 2.3.0")
    parser.add_argument("--mode", choices=["auto", "plan", "record"], default="auto",
                        help="auto（默认）：自动识别列结构")
    parser.add_argument("--list-sheets", action="store_true", help="只列出页签")
    parser.add_argument("--limit", type=int, default=None, help="只取前 N 条（用于小批量验证）")
    parser.add_argument("--emit", choices=["inline", "job", "none"], default="inline",
                        help="inline（默认）生成 apply.js；job 只生成 job.json；none 不写文件")
    parser.add_argument("--no-submit", action="store_true",
                        help="只填充不提交（用于首次验证新版本 runner）")
    parser.add_argument("--dry-run", action="store_true", help="只打印识别结果，不写文件")
    args = parser.parse_args()


    file_path = Path(args.file)
    if not file_path.exists():
        raise SystemExit("文件不存在：" + str(file_path))

    cfg = load_config()

    if args.list_sheets:
        xls = pd.ExcelFile(file_path)
        print(json.dumps({"sheets": xls.sheet_names}, ensure_ascii=False, indent=2))
        return

    # Task 3: auto 模式 —— Python 内部自动识别 Excel 结构，不依赖 --sheet
    mode = args.mode
    sheet = args.sheet

    if mode == "auto":
        if sheet:
            # 用户显式指定了 sheet + mode，尊重
            # 但仍先探测 sheet 内部结构决定 plan/record
            df_head = pd.read_excel(file_path, sheet_name=sheet, nrows=5)
            cols = [str(c).strip() for c in df_head.columns]
            if any("迭代" in c for c in cols):
                mode = "plan"
            elif any("需求" in c and ("名称" in c or "标题" in c) for c in cols) and \
                 any("需求" in c and ("描述" in c or "内容" in c) for c in cols):
                mode = "record"
            else:
                mode = "fallback"
        else:
            # 纯 auto：探测所有 sheet，选最佳
            detected_sheet, detected_mode, meta = detect_sheet_structure(file_path)
            if detected_sheet is None:
                raise SystemExit("无法识别 Excel 结构，没有可用的 sheet。meta: " + str(meta))
            sheet = detected_sheet
            mode = detected_mode
            print(f"[auto] 识别为 {mode} 模式，选用 sheet='{sheet}'。候选列表：{meta.get('all_candidates', [])}")

    if mode == "plan":
        if not sheet:
            xls = pd.ExcelFile(file_path)
            raise SystemExit("方案A 需要 --sheet 参数或让 auto 探测。可用页签：" + " | ".join(xls.sheet_names))
        titles, specs, meta, header_used = read_plan_sheet(file_path, sheet, cfg, args.version)
        source = {"file": str(file_path), "mode": "plan", "sheet": sheet, "version": args.version}
    elif mode == "record":
        titles, specs, meta, header_used = read_record_sheet(file_path, sheet, cfg)
        source = {"file": str(file_path), "mode": "record", "sheet": sheet, "version": args.version}
    else:  # fallback
        # 宽松兜底：读第一个 sheet，找最像的标题列和描述列
        xls = pd.ExcelFile(file_path)
        sheet = sheet or xls.sheet_names[0]
        df = pd.read_excel(file_path, sheet_name=sheet)
        df = filter_by_version(df, args.version)
        df = df.dropna(how="all")
        title_col, spec_col = detect_record_columns(df)
        if title_col is None:
            # 真的没找到，用第一个非空列
            title_col = df.columns[0] if len(df.columns) > 0 else None
        if spec_col is None:
            # 用 title_col 右边的列
            cols = list(df.columns)
            idx = cols.index(title_col) if title_col and title_col in cols else 0
            spec_col = cols[idx + 1] if idx + 1 < len(cols) else None
        titles, specs = [], []
        for _, row in df.iterrows():
            t = cell_text(row.get(title_col)) if title_col else ""
            s = cell_text(row.get(spec_col)) if spec_col else ""
            if not t and not s: continue
            titles.append(strip_emoji(t or "(无标题)"))
            specs.append(strip_emoji(s or "(无描述)"))
        header_used = {"title_fallback": str(title_col), "spec_fallback": str(spec_col)}
        source = {"file": str(file_path), "mode": "fallback", "sheet": sheet, "version": args.version}

    if not titles:
        raise SystemExit("没有解析到任何需求行，请检查文件内容。")

    total = len(titles)
    if args.limit is not None and args.limit > 0:
        titles = titles[:args.limit]
        specs = specs[:args.limit]
        meta = meta[:args.limit]

    actions = {}
    for m in meta:
        key = m.get("action", "新增")
        actions[key] = actions.get(key, 0) + 1

    result = {
        "count": len(titles),
        "totalRows": total,
        "actions": actions,
        "source": source,
        "columnMapping": header_used,
        "reviewer": cfg.get("reviewer", {}),
        "preview": [{"title": t, "spec": s} for t, s in list(zip(titles, specs))[:3]],
    }

    if args.dry_run:
        print(json.dumps(result, ensure_ascii=False, indent=2))
        return

    runtime_cfg = cfg.get("runner", {})
    runtime_dir = WORKSPACE_ROOT / runtime_cfg.get("runtimeDir", ".trae/zentao-fill/runtime")
    job_json_path, apply_path = build_inline_file(cfg, titles, specs, runtime_dir, args.emit, args.no_submit)

    result["jobJson"] = str(job_json_path)
    if apply_path:
        result["applyJs"] = str(apply_path)
        result["applyJsRelative"] = str(apply_path.relative_to(WORKSPACE_ROOT)).replace(os.sep, "/")
        result["applyJsBytes"] = apply_path.stat().st_size
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
