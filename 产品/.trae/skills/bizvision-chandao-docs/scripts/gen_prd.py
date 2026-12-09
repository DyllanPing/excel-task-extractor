# -*- coding: utf-8 -*-
import docx, copy, sys
from docx.shared import Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
sys.stdout.reconfigure(encoding="utf-8")

SRC = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.0\04-交付\AI商企视界-v2.2.0-产品需求规格说明书.docx"
DST = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.1\04-交付\AI商企视界-v2.2.1-产品需求规格说明书.docx"
IMG = r"C:\Users\Dyllan\AppData\Local\Temp\shot\img"

doc = docx.Document(SRC)

def set_cell(cell, text):
    p = cell.paragraphs[0]
    if p.runs:
        p.runs[0].text = text
        for r in p.runs[1:]:
            r._element.getparent().remove(r._element)
    else:
        p.add_run(text)

# ---- 封面版本 ----
t0 = doc.tables[0]
for row in t0.rows:
    if row.cells[0].text.strip().startswith("当前版本"):
        set_cell(row.cells[1], "V2.2.1")
set_cell(doc.tables[0].rows[0].cells[1], "V2.2.1")
p0 = doc.paragraphs[0]
if p0.runs:
    p0.runs[0].text = "2026.11.05"
    for r in p0.runs[1:]:
        r._element.getparent().remove(r._element)
else:
    p0.add_run("2026.11.05")

# ---- 修订记录追加 V2.2.1 ----
t1 = doc.tables[1]
tr = copy.deepcopy(t1.rows[-1]._tr)
t1._tbl.append(tr)
row = t1.rows[-1]
vals = ["V2.2.1", "2026.11.05", "丁平洋", "A",
        "V2.2.1：视频设备三角色页面统一（同入口/组织树与设备树/筛选栏/14 列列表/宫格/单路播放）、摄像头算法配置抽屉、"
        "设备二维码、平台推送收敛下拉与推送市监局只读、经营许可证号禁空格、管理账号代绑资源包、散包过期处理、"
        "移动端登录记住密码、巡店管家一级导航、播放器叠加控件与工具栏优化"]
for i, v in enumerate(vals):
    set_cell(row.cells[i], v)

# ---- 构建 4.9 章节 ----
B = []  # (type, payload)
def h2(t): B.append(("h2", t))
def h3(t): B.append(("h3", t))
def p_(t): B.append(("p", t))
def img(f, w=14.4): B.append(("img", (f, w)))

h2("4.9. V2.2.1 迭代需求")

h3("4.9.1 视频设备页面统一")
p_("本版本将管理员、地市管理员、企业用户三类角色的设备入口收敛为同一「视频设备」顶栏一级入口，进入即达页面，不再保留左侧模块导航。三角色共用同一页面骨架：页面标题、按钮区位置、视图切换位置与字段口径统一；左侧载体按角色各自保留——管理员与地市管理员使用「组织列表」= 行政区划组织树，支持按组织名称搜索、懒加载、点击按组织过滤右侧设备；企业使用「设备树」= 分组 + 设备层级（分组显示设备数），支持拖拽到宫格播放。")
p_("筛选栏统一为设备编号、设备状态、资源包信息、宽带账号 / 接入号、通道编号、MAC 地址，按钮为重置、查询（管理员另设导出）。列表列结构与管理员完全一致，共 14 列（序号、设备编号、企业名称、设备名称、设备组织、用户账号、状态、资源包信息、宽带账号 / 接入号、通道编号、MAC 地址、推送状态、创建时间、操作），操作列统一为「播放 / 平台推送 ▾ / 更多 ▾」；企业默认进入宫格视图，支持 1/4/9 宫格切换与轮巡，四 / 九画面仅展示画面名称与在线状态，不提供悬停操作按钮。")
p_("列表行「播放」或点击宫格画面即在同一页内容区切换为单路播放，顶栏保持原样仅高亮「单画面」，不再单独提供返回链接；切回宫格或列表即退出单路。单画面播放时不支持轮巡，轮巡开关不可用并给出提示。")
p_("权限与数据范围：企业（普通用户）仅可查看、筛选、播放、轮巡，允许对单台设备开启 / 关闭算法与音频，不具备导出、编辑、删除、解绑权限，数据范围为本企业及分支门店；地市管理员沿用管理员版式，数据按属地市过滤，越权组织与设备不可见，仅支持列表查看，不提供列表 / 宫格切换，「播放」入口置灰并提示无权限，轮巡开关隐藏。")
img("pc-device-admin-list.png")
img("pc-device-ent-grid.png")
img("pc-device-ent-list.png")
img("pc-device-city-list.png")

h3("4.9.2 摄像头算法配置")
p_("在设备列表操作列「更多 ▾」菜单中提供「算法配置」入口，按单台摄像头打开右侧抽屉，一机一配；管理员与企业用户均可用，企业另可在宫格「更多 ▾」与单路播放操作区进入。抽屉结构复用既有设计，本版仅开放算法总开关（分析智能：排队超时、区域统计；环境事件：遗留检测、移动侦测、徘徊检测、整洁检测），不开放单人处理时长、超时阈值、检测区域、生效时间等参数。")
p_("交互规则：抽屉内开关仅本地切换，点击「保存」后统一下发并提示本次变更项数，点击「取消」放弃修改；下发结果即时反馈，失败回滚前端状态。平台开关变更后由后端下发至华为侧并回读算法实际启停状态，失败返回明确错误。")
img("pc-device-more-menu.png", 13.0)
img("pc-device-algo-drawer.png")

h3("4.9.3 设备二维码")
p_("支持为指定设备生成二维码，入口在设备详情抽屉内，生成后可打印或分享给用户，便于设备与用户侧的快速关联；能力复用明厨已有实现。")
img("pc-device-qr.png", 13.0)

h3("4.9.4 商户推送市监局")
p_("平台推送入口收敛为「平台推送 ▾」下拉，提供上美团、推送市监局、上淘宝闪购 3 项，已绑定时文案自动切换为解绑美团、推送详情、解绑淘宝；管理员与企业用户操作列结构一致，三种视图共用同一菜单与绑定状态。")
p_("推送市监局成功后按钮置为「已推送」只读态，禁止取消推送，二次确认后执行。推送市监局、上美团、上淘宝弹窗中的「经营许可证号」输入框禁止输入空格（含首尾空格与中间空格），粘贴内容自动去除空格后再提交；仅前端输入校验，不改动弹窗结构与后端接口。")
img("pc-device-market-dialog.png", 13.0)

h3("4.9.5 视频资源包")
p_("管理账号可选择目标用户，代替用户完成资源包绑定，绑定结果与用户自行绑定一致，并记录操作留痕，属于既有功能的功能权限范围扩展，无新增链路。")
p_("散包到期后自动失效并释放占用，到期前按现有通知能力提醒；本项为纯后端能力，无原型。")

h3("4.9.6 移动端登录")
p_("移动端登录页增加「记住密码」勾选项，勾选后下次登录自动回填账号与密码；不改变现有验证码 / 账号密码登录方式。")
img("app-login.png", 6.2)

h3("4.9.7 巡店管家模块导航")
p_("PC 顶部导航新增「巡店管家」一级入口，作为点检配置、门店管理、用户列表的统一入口；上述三项由原顶部并列一级入口收为巡店管家下的二级导航，页面结构与既有功能不变，面包屑与返回路径指向巡店管家。")
p_("首页保留「点检配置」「门店管理」「用户列表」快捷卡片，点击后进入巡店管家下对应二级页面，不新增重复入口。")
img("pc-home.png")
img("pc-inspection-config.png")

h3("4.9.8 视频设备页面交互优化")
p_("播放器叠加控件（宫格快捷按钮、时间戳、上一台 / 下一台、抓图 / 录制等图标）统一改为深色半透明底 + 亮色描边 + 投影，黑色或白色视频底图下均保持清晰可辨；单路播放操作区按「平台推送」主按钮 + 分隔线 + 关闭音频、设备信息、算法配置归置；工具栏按轮巡开关、宫格与视图切换、保存配置分组并加分隔线，「轮巡设置」仅在轮巡开启后出现，关闭轮巡时自动隐藏。")
img("pc-device-admin-player.png")

# ---- 插入到 4.6 排除范围之前（倒序插入） ----
anchor = None
for par in doc.paragraphs:
    if par.text.strip().startswith("4.6. 排除范围"):
        anchor = par
        break
if anchor is None:
    raise SystemExit("anchor 4.6 排除范围 not found")

for typ, payload in B:
    if typ == "h2":
        anchor.insert_paragraph_before(payload, style="Heading 2")
    elif typ == "h3":
        anchor.insert_paragraph_before(payload, style="Heading 3")
    elif typ == "p":
        anchor.insert_paragraph_before(payload, style="Normal")
    else:
        fn, w = payload
        par = anchor.insert_paragraph_before("")
        par.alignment = WD_ALIGN_PARAGRAPH.CENTER
        par.add_run().add_picture(IMG + "\\" + fn, width=Cm(w))

doc.save(DST)

# 回读校验
d2 = docx.Document(DST)
print("saved", DST)
print("paragraphs:", len(d2.paragraphs), "tables:", len(d2.tables))
heads = [p.text.strip() for p in d2.paragraphs if p.style.name in ("Heading 2", "Heading 3") and p.text.strip()]
print("last headings:", heads[-12:])
