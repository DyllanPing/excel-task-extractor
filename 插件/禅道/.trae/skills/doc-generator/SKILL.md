---
name: "doc-generator"
description: "根据排期计划表自动生成标准文档：用户操作手册（单文件，PC端+移动端合订）、产品需求规格说明书、评审报告。当用户说'禅道文档生成'、'生成标准文档'或提供排期表要求迭代文档时调用。核心约束是以上一版文件为基底增量继承，不得重新做一份。"
---

# 禅道文档生成 (Chandao Doc Generator)

根据项目排期计划表，自动生成/更新每版本的标准文档：
- 用户操作手册（**单文件**，PC 端与移动端合订）
- 产品需求规格说明书
- 评审报告

> 同一版本的**任务书**（`AI商企视界V<版本>任务书.xlsx`）由 `task-book` 技能产出，
> 属于本链路的交付物：功能清单 → 标准文档 → 任务书，共用一个基准日期与版本号。

## 基底继承铁律（最高优先级）

> 交付物是「在上一版基础上增量」，不是「按新内容重做一份」。

| 文档 | 正确做法 |
|---|---|
| 产品需求规格说明书 | 复制上一版 docx 作壳（保留封面布局、`styles.xml`、底图 media、页眉页脚、修订记录表头），只把正文整段换成本版内容，修订记录表**追加**本版行 |
| 用户操作手册 | 上一版**全量历史章节原样保留**，其后按分节符追加本版「PC端」「移动端」两段新增章节 |

**禁止项**：从空白新建 PRD / 手册；丢弃上一版历史章节；只改文件名不改内容；改动模板自带历史行（更早版本的修订记录、评审报告模板作者记录）。

**方法选型**（先探测再动手）：

```python
# 统计正文是否含图片，决定用哪种移植方式
import re, zipfile
xml = zipfile.ZipFile(path).read("word/document.xml").decode("utf-8", "ignore")
has_img = bool(re.search(r"<w:drawing\b|<w:pict\b", xml))
```

- `has_img == False` → `python-docx` + `lxml` 深拷贝元素（快、可控）
- `has_img == True` → Word COM `Range.Copy()` + `Selection.Paste()`（Word 自动重建 `r:embed` 图片关系）

> 带图文档**禁止**纯 XML 深拷贝：`w:drawing` 的 `r:embed` 指向 `word/_rels/document.xml.rels`，深拷贝 XML 不搬 rels，截图会全部断裂。

**继承结果机检（不过不得交付）**：

| 检查 | 判据 |
|---|---|
| PRD 模板未破 | `word/styles.xml` / `word/media/*` / `word/theme/theme1.xml` 与上一版逐字节一致 |
| PRD 无旧正文残留 | 上一版一级标题关键词不出现在新 PRD |
| 手册图片未丢 | `word/media/` 图片数 ≥ 两本源文件之和 |
| 手册历史未丢 | 上一版全部标题关键词命中 |
| 手册分段顺序 | PC 端段落位置 < 移动端段落位置 |

## 触发条件

当用户给出以下任一指令时调用：
- "禅道文档生成"
- "生成标准文档"
- "根据排期表生成文档"
- 提供排期计划表并要求按版本迭代文档

## 前置条件

1. **排期计划表**：必须存在 `烟花爆竹项目排期计划表.xlsx`，包含 `2.4.0`、`2.5.0` 等版本工作表
2. **上一版本模板文档**：必须存在上一版本的 4 个标准文档作为模板基础
3. **工作目录**：`E:\Desktop\禅道文档生成\`
4. **工具链**：需要 pandoc、openpyxl、docx skill 的 scripts（unpack.py / pack.py / sanitize.py）；
   本 skill 自带 `scripts/scan_consistency.py`（交付前日期/版本一致性扫描，见 §3.1.1）

## 排期计划表格式约定

排期计划表按版本分 Sheet，每行一个需求，关键列映射：

| 列索引 | 字段 | 说明 |
|--------|------|------|
| A/B/C | 一级/二级/三级模块 | 用于分类归属 |
| D/E | 迭代内容 / 需求描述 | 功能描述文本 |
| 原型评审时间 | 约第9列 | 评审会议日期依据 |
| 正式环境测试结束时间 | 约第25列 | 排期截止日期 |

## 工作流程

### Step 1: 读取排期计划表

1. 用 openpyxl 读取 `烟花爆竹项目排期计划表.xlsx`
2. 定位目标版本 Sheet（如 `2.4.0`）
3. 提取所有需求行，按 一级模块 分类归纳
4. 记录关键日期（原型评审时间、正式环境测试结束时间）

### Step 2: 读取模板文档

读取上一版本的 4 个文档作为模板：

```python
import openpyxl
from openpyxl.styles import Alignment

# 读取评审报告模板
wb = openpyxl.load_workbook(prev_review_path)
```

Word 文档使用 docx skill 的 unpack→edit→pack 工作流：

```bash
# 解包
python scripts/unpack.py template.docx unpacked/

# 编辑 unpacked/word/document.xml
# 修改版本号、日期，添加新内容

# 打包
python scripts/pack.py unpacked/ output.docx --original template.docx

# 清理
python scripts/sanitize.py output.docx
```

### Step 3: 文档生成规则

#### 3.1 版本号与日期

| 文档 | 版本号 | 更新日期 |
|------|--------|----------|
| 用户操作手册（单文件） | 排期表版本号 | 原型评审完成后 |
| 产品需求规格说明书 | 排期表版本号 | 原型评审完成后 |
| 评审报告 | 排期表版本号 | 评审会议当天 |

#### 3.1.1 跨文档日期与版本一致性（硬约束）

> ⚠️ **同一项目、同一版本的整套文档，必须共用「同一个基准日期」和「同一个版本号」。**
> 文档从上一版本复制而来，封面/首页里的日期与版本号**不会自动跟随文件名变化**；漏改会导致同一套文件内版本与日期自相矛盾。

**基准取值（🚫 禁止自行假设）**

1. 用户明确给了日期/版本 → 直接用（如"统一一下时间 2026/9/15"）。
2. 用户没给 → **停手，先问用户，拿到明确答复再继续**。提问时给出候选值 + 依据，例如
   "排期表 2.5.0 的【正式环境测试结束时间】是 2026-10-30、【原型评审时间】是 2026-10-16，
   评审报告用哪个作基准日期？"
3. 只有用户明确说"你来定"时，才可以用 排期表的评审时间 + 目标版本号 兜底。
4. 文档里已有的旧日期（如封面 `2026.07.22`）**不是**基准值，不得当默认值照抄。

例如商企视界 v2.1.0 的基准由用户指定为 日期 `2026-09-15`、版本 `V2.1.0`。

**必须同步修改的位置（全部位置均需同步）：**

| 文档 | 位置 | 是否随基准改 |
|---|---|---|
| 产品需求规格说明书 `.docx` | 封面顶部独立日期段 | ✅ 改为基准日期 |
| 产品需求规格说明书 `.docx` | 封面「当前版本：」右侧单元格 | ✅ 改为基准版本 |
| 产品需求规格说明书 `.docx` | 「版本修订记录」表**最后一行**：版本号列 + 版本日期列 + 修订内容开头的版本前缀 | ✅ 三处一起改 |
| 产品需求规格说明书 `.docx` | 修订记录中更早的历史行（如 `V1.9.0 / 2026.07.16`） | ❌ 保持不动 |
| 评审报告 `.xlsx` | `首页!E11` 修订日期 | ✅ 改值（必须 datetime） |
| 评审报告 `.xlsx` | `评审记录表!D5` / `F5` 评审起止时间 | ✅ 起止**同日**，均取版本制定日（时刻保留，如 09:00 / 11:30），不再跨到上线日 |
| 评审报告 `.xlsx` | `首页!B11` 版本号 | ✅ 与基准版本一致，**大小写沿用该表既有写法**（如 `v2.1.0`） |
| 功能清单 `.xlsx` | 备注列的条目级日期（如 `2026/09/02 新增`） | ❌ 属条目历史，不随文档日期统一（拿不准先问用户） |
| 任务书 `.xlsx` | `任务书审批表-临时!B6`（需求提出时间）/ `E6`（期待上线）/ `B8`（起始）/ `E8`（预计结束） | ✅ 与基准日期同口径，且任务明细的每个日期区间都落在 `B8~E8` 内 |

**只改值，不改格式**：docx 保留原 `<w:rPr>`；xlsx 保留原 `number_format`，不要顺手改日期格式。

**Word 封面三处替换（docx skill 的 unpack → SearchReplace → pack）：**

```xml
<!-- ① 封面日期：唯一锚点是它前面的 <w:b/> -->
<w:r><w:rPr><w:b/></w:rPr><w:t>2026.09.15</w:t></w:r>

<!-- ② 「当前版本：」右边的格子 -->
<w:t>当前版本：</w:t> … <w:t>V2.1.0</w:t>

<!-- ③ 修订记录末行：版本号 + 版本日期 + 修订内容前缀 -->
<w:t>V2.1.0</w:t> … <w:t>2026.09.15</w:t> … <w:t>V2.1.0 版本：…</w:t>
```

> `V2.0.0`、`2026.07.22` 在封面会出现多次，SearchReplace 必须带上足够上下文
> （如表格列宽 `<w:tcW w:type="dxa" w:w="4680"/>` / `<w:tcW w:type="dxa" w:w="1872"/>`）
> 才不会改错位置。

**自检脚本（改完必跑）：**

```python
import datetime, subprocess, openpyxl

BASE_DATE = "2026-09-15"                    # 基准日期（xlsx 用）
DOCX_DATE = BASE_DATE.replace("-", ".")     # docx 沿用其既有分隔符，如 2026.09.15
BASE_VER  = "V2.1.0"                        # 基准版本号
OLD_VER, OLD_DATE = "V2.0.0", "2026.07.22"  # 应被替换掉的旧值

# 1) Word 封面：转纯文本后断言
txt = subprocess.run(["pandoc", DOCX, "-t", "plain", "--wrap=none"],
                     capture_output=True, text=True, encoding="utf-8").stdout
head = "".join(txt[:600].split())           # 去空格/换行再匹配，避开排版断行
assert BASE_VER in head, "封面「当前版本」未改为基准版本"
assert DOCX_DATE in head, "封面日期未改为基准日期"
assert OLD_VER not in head and OLD_DATE not in head, "封面仍残留旧版本号/旧日期"

# 2) 评审报告：三处日期必须是 datetime 且等于基准日期
wb = openpyxl.load_workbook(XLSX)
w0, w1 = wb["首页 "], wb["评审记录表"]
d = datetime.date.fromisoformat(BASE_DATE)
for ws, coord in [(w0, "E11"), (w1, "D5"), (w1, "F5")]:
    v = ws[coord].value
    assert isinstance(v, datetime.datetime), f"{coord} 不是 datetime"
    assert v.date() == d, f"{coord} 日期未统一到 {BASE_DATE}"
```

**交付前全量扫描（直接跑脚本，别靠肉眼）：**

```bash
python scripts/scan_consistency.py "<版本目录>" 2026-09-15 V2.1.0
```

脚本遍历目录下所有 docx / xlsx，逐处列出日期与版本号，并自动区分：

- 【必须修复】xlsx 中"整格是日期却存成文本"的单元格；同一份文件里版本号**大小写混用**
- 【提示】与基准日期/版本不一致的项（多为历史记录，人工抽查确认即可）

退出码 `0` = 干净，`2` = 存在必须修复项。

#### 3.2 文档内容映射

**用户操作手册（单文件，PC 端 + 移动端合订）**：

结构固定三段，段间用分页符分隔：

```
上一版手册全量历史章节（原样保留）
    ↓ 分页符
V<版本> 新增功能（PC端）
    ↓ 分页符
V<版本> 新增功能（移动端）
```

- 新增功能 → 追加到对应端的分段内，不得插进历史章节中间
- 功能修改 → 在对应端分段内说明，不改写历史章节原文
- 历史章节一律原样保留，不重编号、不合并、不删减
- 封面标题版本号改为本版

**产品需求规格说明书**：
- 以上一版 docx 作壳，保留封面布局 / `styles.xml` / 底图 / 页眉页脚 / 修订记录表头
- 更新修订历史记录表（追加本版行，历史行不动）
- 正文整段换成本版内容（含本版截图）

**评审报告**：
- 更新首页文件名和版本修订记录
- 评审记录表：删除上一版本旧记录，仅保留当前版本新记录
- 每个需求生成一条评审记录，包含：
  - 发现人（按模块分配：产品经理/开发组长/测试组长）
  - 所属模块（对应一级模块）
  - 分类（错误E / 建议D）
  - 等级（严重B / 一般C / 轻微D）
  - 描述（评审发现问题）
  - 备注说明（确认结论）
- 生成分类说明行在数据末尾
- 更新缺陷统计及评审结论

#### 3.2.1 评审报告单元格写入规则（硬约束）

> ⚠️ **模板中所有填充色为灰色 `FFC0C0C0` 的单元格都是「标签/表头」，禁止写入数据。**
> 数据必须写到标签的**右侧相邻格**或**下方格**；把值写进灰色格会覆盖标签。

**首页 表坐标映射：**

| 标签格（灰色，禁止覆盖） | 标签内容 | 值格（写这里） |
|---|---|---|
| `B8` | 文件名 | `C8` = 报告文件名 |
| `D8` | 文件编号 | `E8` = `CSI-DEV-TR-TP-02` |
| `B10`/`C10`/`D10`/`E10` | 版本号/修订内容/修订人/修订日期 | 第 11 行起逐行填值 |
| `B28`~`E28` | 版本号/修订内容/修订人/修订日期 | 第 29 行起（**模板自身历史，只读不可改**） |

**评审记录表坐标映射：**

| 标签格（灰色，禁止覆盖） | 标签内容 | 值格（写这里） |
|---|---|---|
| `B3` | 评审工作产品 | `C3`（合并 C3:G3） |
| `H3` | 当前项目阶段 | `I3`（合并 I3:K3） |
| `C4` | 评审主持人 | `D4` |
| `E4` | 评审员 | `F4`（合并 F4:G4） |
| `H4` | 评审人数 | `I4`（合并 I4:K4） |
| `C5` | 开始时间 | `D5` |
| `E5` | 结束时间 | `F5`（合并 F5:G5） |
| `H5` | 评审会时长（小时） | `I5`（合并 I5:K5） |
| `B8`~`K8` | 表头行 | 数据从第 9 行起 |
| `B{n}` | 图例 | 放在**最后一行数据 +1**，全局**只能有一份** |

**数据行列映射（第 9 行起）：** `B`=编号、`C`=发现人、`D`=所属模块、`E`=分类(E/D)、
`F`=缺陷等级(A/B/C/D)、`G`=状态、`H:I`=描述（合并）、`J`=跟进人、`K`=备注说明。

**固定人员与日期口径（长期，勿逐版变动）：**

> ⚠️ **标签格只放字段名，人名一律写进右侧值格**。`C4` 是灰色标签格，内容必须是「评审主持人」；
> 姓名写进标签列会覆盖字段名。

| 位置 | 固定值 |
|---|---|
| `评审记录表!C4` | 标签格，还原母版字段名「评审主持人」，**禁止写人名** |
| `评审记录表!D4` | 值格，固定 **丁平洋**（说明/记录人） |
| `评审记录表!F4:G4` 评审员 | **与任务书 `任务书审批表-临时!B7` 人员基线完全一致**（当前：黎璞、丁平洋、赵朴、贺妍杰、贺新安、聂洋、黎书启） |
| `评审记录表!I4` 评审人数 | **默认等于 `F4` 评审员名单人数**（当前 7 人），不写死；名单增删时同步更新 |
| `首页!E11` 修订日期、`评审记录表!D5`/`F5` 起止时间 | **取版本制定日同一天**（如 2026-11-05）；起止时刻保留模板既有 09:00 / 11:30，结束日期不跨到上线日 |

**模板自身历史禁止替换：** 首页 `B29:E32`（版本 0.0.1 / 1.0.0 / 1.1.0 / 1.2.0，
修订人 路琳 / 刘保青 / 杨泉玉 / 杨泉玉）是模板作者记录，**任何情况下都不得改写**。
只更新 `B11` 起的「版本修订记录（项目）」区块。

**自检方法（每次生成后必跑）：**

```python
# 以原始空白模板为基准，逐格比对灰色单元格
import openpyxl
GRAY = "FFC0C0C0"

def grays(path):
    wb = openpyxl.load_workbook(path)
    out = {}
    for ws in wb.worksheets:
        for row in ws.iter_rows():
            for c in row:
                f = c.fill
                if f is not None and f.fill_type == "solid" and str(f.start_color.rgb) == GRAY:
                    out[(ws.title, c.coordinate)] = c.value
    return out

tpl, gen = grays(TEMPLATE), grays(OUTPUT)
diff = [(k, tpl.get(k), gen.get(k)) for k in set(tpl) | set(gen) if tpl.get(k) != gen.get(k)]
assert not diff, f"灰色标签被污染：{diff}"
```

#### 3.2.2 日期与字体一致性（硬约束）

**（1）日期单元格必须写入 `datetime` 对象，绝不能写字符串。**
模板的日期格依赖 Excel 数字格式（`number_format`）渲染，字符串会绕过格式化，表现为「日期对不上」。

| 单元格 | 写入类型 | 必须保留的 number_format |
|---|---|---|
| `首页 !E11` | `datetime(年,月,日)` | `yyyy-mm-dd` |
| `评审记录表!D5` | `datetime(年,月,日,时,分)` | `m/d/yy h:mm` |
| `评审记录表!F5` | `datetime(年,月,日,时,分)` | `yyyy/mm/dd hh` |

> 写入 `datetime` 后**不要**改动 `number_format`，直接沿用模板即可。

**（2）评审记录表数据行（第 9 行起）的字体/填充/边框必须与标准数据行完全一致。**
标准 = 模板第 9 行：

- `B`~`H`、`J`、`K`：`微软雅黑 / 9 / FF0066CC` + 填充 solid `FFFFFFFF` + 四边细边框
- `I` 列：`Noto Sans SC Regular / 12 / FF000000`，无填充（`H:I` 合并从属格）

⚠️ **图例行样式不会自动消失。** 若「图例行」由第 22 行下移到数据末尾，第 22 行的
`C~I` 会**残留图例样式**（`Noto Sans SC Regular / 12 / 黑`、无填充、无边框），必须用
标准数据行样式显式覆盖整段数据区。

**自检方法（每次生成后必跑）：**

```python
import datetime, openpyxl
tpl = openpyxl.load_workbook(TEMPLATE); tw = tpl["评审记录表"]
wb  = openpyxl.load_workbook(OUTPUT)
w0, w1 = wb["首页 "], wb["评审记录表"]

# 1) 日期必须是 datetime
for coord, ws in [("E11", w0), ("D5", w1), ("F5", w1)]:
    assert isinstance(ws[coord].value, datetime.datetime), f"{coord} 不是 datetime"

# 2) 数据行样式必须与模板第 9 行一致（B..K）
def sig(c):
    f = c.font
    return (f.name, f.size, str(f.color.rgb) if f.color and f.color.rgb else None,
            c.fill.fill_type, str(c.fill.start_color.rgb) if c.fill.start_color else None)
base = {c: sig(tw.cell(row=9, column=c)) for c in range(2, 12)}
for r in range(9, 9 + N_DATA_ROWS):        # N_DATA_ROWS = 评审记录条数
    for c in range(2, 12):
        assert sig(w1.cell(row=r, column=c)) == base[c], \
            f"样式不一致 {w1.cell(row=r, column=c).coordinate}"
```

#### 3.2.3 评审记录表数据区改造铁律（硬约束）

> ⚠️ **openpyxl 的 `delete_rows` + 手工 `merge_cells` 会破坏行列对齐。**
> 手工解除旧合并后按单元格拼合，无法保证每条数据行的 `H:I` 描述列在物理列位置上对齐。

**铁律一：生成评审记录表一律以母版文件为基底，禁止从零拼装单元格**

1. 先复制母版文件（`shutil.copy2(MASTER, DST)`），保留母版所有：
   - 行列结构、列宽、行高
   - 合并区域（`H9:I9` ~ `H23:I23` 数据行、`B24:I24` 图例）
   - 边框/填充/字体/number_format
   - 图例位置与内容
2. **数据行不够时必须用 Excel COM 插入**（自动继承上行的格式和合并），禁止 openpyxl 手拼：

```python
import pythoncom, win32com.client
pythoncom.CoInitialize()
excel = win32com.client.Dispatch("Excel.Application")
excel.Visible = False
excel.DisplayAlerts = False
wb = excel.Workbooks.Open(DST)
ws = wb.Sheets("评审记录表")

# 母版：R9~R23 = 15 条数据行，R24 = 图例
# 需要 N 条数据时，在图例位置之前插入 (N - 15) 行
legend_row = 24
rows_to_add = N - 15
if rows_to_add > 0:
    ws.Rows(f"{legend_row}:{legend_row + rows_to_add - 1}").Insert()
# 图例自动下移到 R{24 + rows_to_add}

# 清数据（只 ClearContents 不删行，保留格式）
ws.Range(f"B9:K{8 + N}").ClearContents()
# 解除旧合并 → 重新合并
ws.Range(f"B8:K{9 + N}").UnMerge()
for r in range(9, 9 + N):
    ws.Range(f"H{r}:I{r}").Merge()
ws.Range(f"B{9 + N}:I{9 + N}").Merge()  # 图例

# 写入值（逐条写，不破坏格式）
for i, rec in enumerate(records):
    ws.Cells(9 + i, 2).Value2 = i + 1    # B 编号
    ws.Cells(9 + i, 3).Value2 = rec[0]   # C 发现人
    # ...其余列
```

**铁律二：COM 写入 datetime 后必须用 openpyxl 修正时区**

Python `datetime(2026, 9, 21, 9, 0)` 通过 COM `Cells.Value2` 写入后，Excel 存的 serial number
会带时区偏移（+8h 时区写入后可能变成 01:00 而非 09:00）。修正方法：

```python
# COM 写完后，用 openpyxl 重新写正确的 datetime 对象
from openpyxl import load_workbook
wb2 = load_workbook(DST)
wb2["评审记录表"]["D5"].value = datetime(2026, 9, 21, 9, 0)
wb2["评审记录表"]["F5"].value = datetime(2026, 9, 21, 11, 30)
wb2["首页 "]["E11"].value = datetime(2026, 9, 21)
wb2.save(DST)
```

**铁律三：固定区（图例、模板历史、表头）位置和文字不得移动、不得被数据覆盖**

- 图例：`B{9+N}:I{9+N}`（N = 评审记录条数），唯一一份
- 模板自身历史：`首页!B28:E32`（或母版对应的模板修订记录区），只读
- 表头行：`评审记录表!B8:K8`，只读
- 灰色标签：所有 `FFC0C0C0` 填充单元格，只读

**自检方法（每次生成后必跑）：**

```python
import openpyxl
wb = openpyxl.load_workbook(DST)
ws = wb["评审记录表"]
merges = sorted(ws.merged_cells.ranges, key=lambda m: (m.min_row, m.min_col))

# 1) 序号连续
seqs = [ws.cell(r, 2).value for r in range(9, ws.max_row + 1)
        if isinstance(ws.cell(r, 2).value, int)]
assert seqs == list(range(1, len(seqs) + 1)), f"序号断档：{seqs[:5]}...{seqs[-3:]}"

# 2) H:I 描述列合并完整且位置正确
data_merges = [m for m in merges
               if m.min_col == 8 and m.max_col == 9
               and m.min_row >= 9 and m.max_row == m.min_row]
assert len(data_merges) == len(seqs), f"H:I 合并数 {len(data_merges)} ≠ 数据行数 {len(seqs)}"

# 3) 图例唯一且在最后一行
legend_merges = [m for m in merges if m.min_col == 2 and m.max_col >= 9]
assert len(legend_merges) == 1, f"图例合并数 = {len(legend_merges)}，应为 1"
legend_row = legend_merges[0].min_row
assert legend_row == 9 + len(seqs), f"图例位置 R{legend_row} ≠ R{9 + len(seqs)}"

# 4) 灰色标签未被污染
GRAY = "FFC0C0C0"
for ws_name in ["首页 ", "评审记录表"]:
    ws = wb[ws_name]
    for row in ws.iter_rows():
        for c in row:
            f = c.fill
            if f.fill_type == "solid" and str(f.start_color.rgb) == GRAY:
                assert c.value in (None, ""), f"灰色标签 {ws_name}!{c.coordinate} 被写为 {c.value!r}"
```

#### 3.2.4 任务书约定与人员基线（长期，勿逐版变动）

任务书由 `task-book` 技能产出，生成/复核时强制遵守：

| 项 | 约定 |
|---|---|
| `原子功能点需求评估!D/E` 列 | **不加任何图标前缀**（🟡/🔴 等彩色圆点一律去掉），只保留「V2.2.1 新增：」「V2.2.1 调整：」这类文字前缀 |
| `原子功能点需求评估!F` 人天 | **全部留空**（含合计行），禁止填 `/`、0 或估算值，该列预留给业务方人工填写 |
| `任务书审批表-临时!B7` 人员基线 | 固定 **黎璞、丁平洋、赵朴、贺妍杰、贺新安、聂洋、黎书启**；评审报告评审员必须与之一致 |
| 日期 | 起始/制定日与整套文档同一基准日；**正文不额外标注"推定/预计/假设"类说明** |
| 封面/审批表版本号 | 与整套文档同一版本号（大写 `V2.2.1`） |

#### 3.3 评审记录生成规则

每个需求建议生成 1-2 条评审记录，覆盖关键问题：

```
(发现人, 所属模块, 分类, 等级, 描述, 备注说明)
```

- **分类**：`E`（错误/问题）或 `D`（建议）
- **等级**：`B`（严重）/ `C`（一般）/ `D`（轻微）
- 每条记录的发现人应与模块相关
- 描述应包含：功能名称 + 需确认的问题
- 备注说明应为确认后的结论

### Step 4: 生成文件

输出目录结构（按项目、按版本分层）：

```
{工作目录}/
├── 烟花爆竹/
│   ├── v2.3.0/   # 基线模板版本
│   ├── v2.4.0/
│   │   ├── 烟花爆竹风险预警与防控系统-用户操作手册V2.4.0.docx
│   │   ├── 烟花爆竹系统产品需求规格说明书V2.4.0.docx
│   │   └── 烟花爆竹系统-v2.4.0-评审报告.xlsx
│   └── v2.5.0/
└── 产品/
    └── v2.1.0/
        ├── 02-需求/功能清单.xlsx
        └── 04-交付/
            ├── 产品需求规格说明书.docx
            ├── 评审报告.xlsx
            ├── 功能清单-禅道.xlsx
            ├── 用户操作手册.docx      # 单文件，PC 端 + 移动端合订
            └── 任务书.xlsx            # task-book 技能产出
```

### Step 5: 验证

1. 所有文件存在且非空
2. Word 文档可用 pandoc 解析
3. 评审报告可打开、评审记录数正确、编号连续
4. **基底继承自检**（见文首「基底继承铁律」）：PRD 的 `styles.xml` / `media/*` / `theme1.xml`
   与上一版逐字节一致；手册 `word/media/` 图片数 ≥ 两本源文件之和；上一版标题关键词全部命中
5. **版本号、日期跨文档一致**（跑 §3.1.1 自检脚本：封面日期/当前版本/修订记录末行、
   评审报告 `E11`/`D5`/`F5` 全部等于基准值）
6. **格式自检**：跑 §3.2.1 灰色单元格自检 + §3.2.2 数据行样式自检，必须全部为 0 差异
7. **全量一致性扫描**：`python scripts/scan_consistency.py "<版本目录>" <基准日期> <基准版本>`，
   「必须修复」项为 0（含日期文本化、版本号大小写混用）才可交付
8. **视觉校验门禁（与脚本扫描并列，缺一不可）**：
   必须用 Excel COM 把评审记录表导出为 PDF（`ws.ExportAsFixedFormat(0, path)`），
   然后人工（模型）读 PDF 文字或关键区域截图，确认：
   - 序号从 1 连续无断档、无重复
   - 每列内容落在物理列位置（编号在 B、发现人在 C、所属模块在 D…描述 H:I 合并内…）
   - 图例文字在表格末尾、位置唯一、未溢出到空白行
   - 无内容溢出到表格外边界
   - 灰色标签格仍为空（未被数据污染）
   自检通过才算完成，PDF 路径必须附在交付汇报里
9. 无重复内容；交付目录只留正式件 + `README.md`，`~$` 锁文件必须清零
10. **任务书**（`AI商企视界V<版本>任务书.xlsx`，由 `task-book` 技能生成）存在且两 Sheet 完整：
    `任务书审批表-临时` 的 B2/B6/E6/B8/E8 与基准日期/版本一致，`原子功能点需求评估` 末行「合计」
    等于明细人天求和，任务明细全部落在起始~结束区间内

## 常用操作示例

### 读取排期表需求

```python
import openpyxl
wb = openpyxl.load_workbook('烟花爆竹项目排期计划表.xlsx')
ws = wb[version]
for row in ws.iter_rows(min_row=2, values_only=True):
    if row[4]:  # 三级模块
        print(f'{row[2]} | {row[3]} | {row[4]} | {row[5]}')
```

### 解包 & 编辑 Word 文档

```bash
# 解包
python scripts/unpack.py source.docx unpacked/

# 编辑后打包
python scripts/pack.py unpacked/ output.docx --original source.docx
```

### 修改 XML 中的版本标签

```python
with open('unpacked/word/document.xml', 'r', encoding='utf-8') as f:
    content = f.read()
content = content.replace('V2.3.0', 'V2.4.0')
content = content.replace('2026年9月', '2026年10月')
with open('unpacked/word/document.xml', 'w', encoding='utf-8') as f:
    f.write(content)
```

### 重建评审报告

```python
# 删除旧评审记录（保留表头行1-8行）
ws.delete_rows(9, ws.max_row - 8)

# 写入新评审记录
for i, item in enumerate(review_items, 1):
    ws.cell(row=8+i, column=1, value=i)
    ws.cell(row=8+i, column=2, value=item[0])  # 发现人
    ws.cell(row=8+i, column=3, value=item[1])  # 模块
    ws.cell(row=8+i, column=4, value=item[2])  # 分类
    ws.cell(row=8+i, column=5, value=item[3])  # 等级
    ws.cell(row=8+i, column=6, value='关闭')   # 状态
    ws.cell(row=8+i, column=7, value=item[4])  # 描述
    ws.cell(row=8+i, column=9, value=item[0])  # 跟进人
    ws.cell(row=8+i, column=10, value=item[5]) # 备注
```

## 注意事项

1. **🚫 绝对禁止覆盖灰色单元格**：填充色 `FFC0C0C0` 的格子是模板标签/表头，只能读不能写；
   所有数据必须写到标签右侧或下方的「值格」。生成后必须跑 §3.2.1 的灰色单元格自检脚本，
   不一致数为 0 才算通过
2. **模板自身历史只读**：首页「版本修订记录（模板）」区块（`B29:E32`）属于模板作者记录，
   禁止替换成人名或当前项目信息
3. **XML 格式敏感**：编辑 Word 文档 XML 时务必保持格式正确，标签必须成对出现
4. **版本标签**：3.3~3.8 节（厂区列表/详情/人员详情/车辆详情/企业简介/预警回放）是基础功能，版本标签沿用上一版本号，不要标为新版本
5. **评审报告**：必须删除上一版本的旧评审记录，只保留当前版本的新记录
6. **图例唯一**：分类/等级说明图例只允许存在一份，位置在「最后一行数据 +1」，不得重复堆叠
7. **缺陷统计自洽**：评审结论文字中的缺陷数量必须与评审记录表实际条目数一致
   （E 类按 `F` 列等级统计：A 致命 / B 严重 / C 一般 / D 轻微）
8. **日期**：评审会议日期应参考排期计划表中的正式环境测试结束时间设定；且**必须写入
   `datetime` 对象**（不是文本字符串），否则 Excel 数字格式不生效，显示会"对不上"
9. **备份**：修改前备份原始文件
10. **section命名冲突**：注意 2.4.0 PC端 存在"五、厂区视图"（V2.3.0）和"五、云智眼对接/AI视界"（V2.4.0）的编号冲突，生成时需统一编号
11. **人员姓名**：只使用项目中真实存在的人员（如 杨泉玉、黎璞、丁平洋、路琳、刘保青），
    不得出现不存在的人名
12. **数据行样式统一**：评审记录表数据区（第 9 行起，`B`~`K`）的字体/填充/边框必须与标准
    数据行（模板第 9 行）完全一致。图例行下移后，原图例所在行的 `C~I` 会残留图例样式，
    必须显式覆盖；生成后跑 §3.2.2 的样式自检脚本
13. **跨文档日期/版本必须统一**：同一版本的整套文档（用户操作手册 / 需求规格说明书 /
    功能清单 / 评审报告 / 任务书）共用**同一个基准日期与版本号**。文档由上一版复制而来，封面日期、
    封面「当前版本」、修订记录末行的版本号+日期+内容前缀、评审报告 `E11`/`D5`/`F5` 都要一起改，
    更早的历史行不动；`只改值、不改格式`。改完必须跑 §3.1.1 的自检脚本
14. **日期/版本不确定必须先问用户**：基准日期、基准版本**不许自行假设、更不许编造**。用户没说就
    停下来确认，并给出候选值 + 依据（如"排期表里哪个时间作评审日期？"），确认后再动手；
    文档里已有的旧日期不是基准值，不能当默认值照抄
15. **版本号大小写统一**：同一份文件里不得 `V2.1.0` 与 `v2.1.0` 混用，统一用**大写 `V`**
    （与文件名、需求说明书、操作手册保持一致）。评审报告 `首页!B11` 最容易写成小写，
    交付前交给 `scripts/scan_consistency.py` 扫一遍
16. **手册只出一份**：`用户操作手册.docx` 是单文件，PC 端与移动端合订，禁止再拆成
    「（PC端）」「（移动端）」两个文件；历史章节原样保留，新增章节按端分段追加
17. **PRD 与手册禁止从零重做**：必须复制上一版文件作壳再替换内容，否则会丢封面版式、
    样式集、底图和全部历史章节。生成后必须跑文首「基底继承铁律」的机检项
18. **带图文档拼接走 Word COM**：正文含 `w:drawing` / `w:pict` 时禁止纯 XML 深拷贝，
    否则 `r:embed` 图片关系断裂；纯文本正文才用 python-docx + lxml
19. **上传前清锁文件**：交付目录里的 `~$` 开头文件是 Office 残留锁，不属于交付物，必须删除

## 文档模板参考

### 修订历史格式

| 版本 | 修订内容 | 修订人 | 修订日期 |
|------|----------|--------|----------|
| V2.3.0 | 移动端V2.3.0版本 | 丁平洋 | 2026.09 |
| V2.4.0 | 云智眼对接/企业端/预警及全链条监管 | 丁平洋 | 2026.10 |

### 功能清单表结构

| 模块 | 一级功能 | 二级功能 | 功能描述 |
|------|----------|----------|----------|
| 首页 | 区域态势 | 监控统计概要 | 展示门禁/摄像头统计等 |

### 评审记录表结构

| 编号 | 发现人 | 所属模块 | 分类 | 等级 | 状态 | 描述 | 跟进人 | 备注说明 |
|------|--------|----------|------|------|------|------|--------|----------|
| 1 | 产品经理 | 模块名 | E | C | 关闭 | 需确认... | 产品经理 | 已确认... |