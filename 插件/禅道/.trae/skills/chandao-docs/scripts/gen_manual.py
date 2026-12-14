# -*- coding: utf-8 -*-
import docx, sys
sys.stdout.reconfigure(encoding="utf-8")

SRC = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.0\04-交付\AI商企视界V2.2.0用户操作手册.docx"
DST = r"e:\Desktop\项目代码\AI商企视界\产品\_archive\v2.2.1\04-交付\AI商企视界V2.2.1用户操作手册.docx"

doc = docx.Document(SRC)

# 版本号
for p in doc.paragraphs:
    if p.text.strip().startswith("版本号：V2.2.0"):
        p.runs[0].text = "版本号：V2.2.1（APP 移动端 + PC 管理端）"
        for r in p.runs[1:]:
            r._element.getparent().remove(r._element)
        break

def find_para(prefix):
    for p in doc.paragraphs:
        if p.text.strip().startswith(prefix):
            return p
    return None

# APP 登录页补充记住密码
p11 = find_para("1.1 登录页")
if p11 is not None:
    # 找到 1.1 与 1.2 之间的最后一条 bullet
    nxt = find_para("1.2 巡店首页")
    target = nxt if nxt is not None else None
    if target is not None:
        target.insert_paragraph_before(
            "勾选「记住密码」后，下次进入登录页自动回填账号与密码；不改变验证码 / 账号密码两种登录方式。",
            style="List Bullet")

# PC 端新增三节（插在 2.1 通知公告之前）
SEC = [
    ("2.1 视频设备", [
        "统一入口：PC 顶部「视频设备」直达页面。管理员、地市管理员、企业用户三类角色共用页面框架；左侧载体按角色区分——管理员与地市管理员为「组织列表」（行政区划组织树，支持搜索与懒加载），企业为「设备树」（分组 + 设备，显示分组设备数，可拖拽到宫格）。",
        "筛选与列表：筛选栏为设备编号、设备状态、资源包信息、宽带账号 / 接入号、通道编号、MAC 地址，按钮为重置 / 查询（管理员另有导出）；列表 14 列，操作列统一为「播放 / 平台推送 ▾ / 更多 ▾」，超出宽度横向滚动。",
        "视图切换：企业默认宫格视图，支持 1/4/9 宫格与轮巡，四 / 九画面不提供悬停按钮；管理员默认列表视图，可切换宫格查看。",
        "单路播放：点击列表「播放」或宫格画面，在同页切换为单画面，顶栏保持不变；切回宫格或列表即退出，单画面播放时不支持轮巡。",
        "摄像头算法配置：列表「更多 ▾」→「算法配置」，或单画面操作区「算法配置」，打开右侧抽屉按单台设备配置；本版仅提供算法总开关，点击「保存」统一下发并提示变更项数，失败自动回滚。",
        "设备二维码：设备详情抽屉内生成二维码，可打印或分享。",
        "平台推送：统一为「平台推送 ▾」，下拉包含上美团、推送市监局、上淘宝闪购，已绑定时自动显示为解绑 / 详情；推送市监局成功后按钮锁定为「已推送」，不可取消；推送类弹窗中「经营许可证号」不能输入空格，粘贴内容自动去除空格。",
        "关闭音频：列表或单画面「更多 ▾」→「关闭音频」，需二次确认。",
        "权限差异：企业用户只读，可播放、轮巡、开关单台设备算法与音频，无导出 / 编辑 / 解绑；地市管理员仅支持列表查看，播放入口置灰提示无权限，轮巡开关隐藏。",
    ]),
    ("2.2 视频资源包", [
        "管理账号可选择目标用户，代替用户完成资源包绑定，绑定结果与用户自行绑定一致，操作留痕。",
        "散包到期自动失效并释放占用，到期前按现有通知能力提醒。",
    ]),
    ("2.3 巡店管家导航", [
        "PC 顶部「巡店管家」为点检配置、门店管理、用户列表的统一入口，三项已由原顶部并列入口收为巡店管家下的二级导航。",
        "首页「点检配置」「门店管理」「用户列表」快捷卡片保留，点击进入巡店管家下对应二级页面。",
        "面包屑与返回路径均指向巡店管家。",
    ]),
]

anchor = find_para("2.1 通知公告")
if anchor is None:
    raise SystemExit("anchor 2.1 通知公告 not found")
for title, bullets in SEC:
    anchor.insert_paragraph_before(title, style="Heading 2")
    for b in bullets:
        anchor.insert_paragraph_before(b, style="List Bullet")

# 原 PC 章节重新编号
rename = {"2.1 通知公告": "2.7 通知公告", "2.2 点检配置": "2.4 点检配置",
          "2.3 用户列表": "2.5 用户列表", "2.4 门店管理": "2.6 门店管理"}
for p in doc.paragraphs:
    t = p.text.strip()
    if t in rename and p.style.name == "Heading 2":
        p.runs[0].text = rename[t]
        for r in p.runs[1:]:
            r._element.getparent().remove(r._element)

# 把「2.7 通知公告」整节移到 PC 部分末尾
paras = list(doc.paragraphs)
start = None
for i, p in enumerate(paras):
    if p.text.strip() == "2.7 通知公告" and p.style.name == "Heading 2":
        start = i
        break
if start is None:
    raise SystemExit("2.7 通知公告 not found")
end = len(paras)
for j in range(start + 1, len(paras)):
    if paras[j].style.name.startswith("Heading"):
        end = j
        break
moving = [p._p for p in paras[start:end]]
body = doc.element.body
for el in moving:
    body.remove(el)
sectPr = body.find('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}sectPr')
for el in moving:
    if sectPr is not None:
        sectPr.addprevious(el)
    else:
        body.append(el)

doc.save(DST)

d2 = docx.Document(DST)
print("saved", DST, "paragraphs:", len(d2.paragraphs))
for p in d2.paragraphs:
    if p.style.name.startswith("Heading"):
        print(" ", p.style.name, "|", p.text.strip())
