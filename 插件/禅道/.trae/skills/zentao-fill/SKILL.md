---
name: "zentao-fill"
description: "自动把 Excel 需求数据批量填入禅道『批量创建需求』页面并自动提交（Trae 内置浏览器）。评审人默认黎璞。Excel 格式与版本自动识别。当用户说'帮我填禅道'、'录入需求'、'zentao fill'、'批量创建需求'时调用。"
---

# ZenTao 批量需求录入 v3（内置浏览器通道）

把 Excel 里的需求批量填进禅道批量创建页并自动提交。**Agent 只做 4 次浏览器往返**，其余全部由脚本完成。

## 通道与前提

| 项 | 约定 |
| --- | --- |
| 执行通道 | Trae **内置浏览器**：`browser_navigate` + `browser_evaluate` |
| 已废弃 | 外置 Chrome / playwright-core 通道、`browser_run_code_unsafe`（本环境不存在） |
| 凭据 | `.trae/config/zentao.json`（`username` / `password`） |
| 登录 | 登录页有验证码，必须人工输入一次；会话过期只需重登 |

## 一键流程（0-4 共 5 步，其中 4 次浏览器往返）

```
① 数据准备（纯脚本，0 次浏览器）
   python 插件/禅道/.trae/skills/zentao-fill/scripts/read_excel.py --file "<xlsx>" --version 2.3.0
   → .trae/zentao-fill/runtime/job.json + .trae/zentao-fill/runtime/apply.js

② 登录预检（1 次往返）
   browser_navigate /zentao/my.html
   browser_evaluate: 若存在 input[name="account"] → 填账号密码 → 人工验证码 → 重试

③ 定位执行 + 产品（2 次往返）
   3a navigate /zentao/execution-all-all-rawID_desc-0--9999-20-1.html
      evaluate 读 iframe 内 a[href*="execution-task-"] → 按执行名称取 execId
   3b navigate /zentao/execution-story-{execId}.html
      evaluate 读 a[href*="story-create-"] → 取 productId

④ 录入（1 次往返）
   navigate /zentao/story-batchCreate-{productId}-0-0-0-{execId}-0-story.html
   evaluate(script = apply.js 全文)   ← 加行/索引/注入/评审人/校验/提交/回读一次完成
   粘贴方式：String.raw`（apply.js 全文）` —— 文件内不含任何反斜杠，可原样粘贴，无需转义

⑤ 核对（1 次往返）
   navigate /zentao/execution-story-{execId}-story_order_desc-all.html
   evaluate 读「全部 N」与首行标题 → N 必须等于 job 条数
```

## 常用脚本片段（Agent 直接用，不要现场改写）

**③ 定位 execId**
```js
const d = document.querySelector('iframe').contentDocument;
const rows = [...d.querySelectorAll('a[href*="execution-task-"]')]
  .map(a => ({ id: (a.getAttribute('href')||'').match(/execution-task-(\d+)/)?.[1],
               t: (a.textContent||'').replace(/\s+/g,' ').trim() }));
return { hit: rows.filter(r => r.t === 'AI商企视界V2.3.0'), first5: rows.slice(0,5) };
```

**③ 定位 productId**
```js
const d = document.querySelector('iframe').contentDocument;
const a = [...d.querySelectorAll('a')].find(x => /story-create-\d+-0-0-0-\d+/.test(x.getAttribute('href')||''));
const m = (a?.getAttribute('href')||'').match(/story-create-(\d+)-0-0-0-(\d+)/);
return { productId: m?.[1], execId: m?.[2] };
```

**⑤ 核对条数**
```js
const d = document.querySelector('iframe').contentDocument;
const t = (d.body.innerText||'').replace(/\s+/g,' ');
return { total: (t.match(/全部\s*(\d+)/)||[])[1],
         firstTitle: [...d.querySelectorAll('a')].find(a=>/【新增】|【调整】/.test(a.textContent||''))?.textContent.trim() };
```

## 分层原则

| 层 | 职责 | 谁做 |
| --- | --- | --- |
| 决策层 | 收文件+版本、导航、读 report 下结论 | Agent |
| 脚本层 | 版本过滤、列识别、动作前缀、emoji 剔除、加行、索引、评审人、校验、提交 | `read_excel.py` + `apply.js` |
| 配置层 | 评审人、URL 模板、标题模板 | `config.json` |

**Agent 绝对不做**：不点「保存」按钮、不改 picker DOM、不在流程中途补丁式 `browser_evaluate`（apply.js 一次跑完）、不手工拼 execId。

## 已知坑（已固化，禁止重新探索）

| # | 现象 | 根因 | 固化位置 |
| --- | --- | --- | --- |
| 1 | 评审人显示正确但后端判空 | clone 后 `select.name` 索引错位 | runner 步骤 5 reFixNames |
| 2 | `SQLSTATE[22007] Incorrect string value '\xF0\x9F...'` | MySQL utf8 存不了 emoji | 数据源头剔除 + runner 二次兜底 |
| 3 | 第 11 行起评审人为空 | 加行不给新行实例化 Picker | runner 步骤 4 bootstrap + clone |
| 4 | 点保存报「评审人不能为空」 | ZUI JS 校验器重建 FormData | runner 步骤 6 原生 `form.submit()` |
| 5 | 找到两个同名批量创建 iframe | 产品/执行模块上下文不同 | runner 步骤 0 内容探测 |
| 6 | 加行按钮点击超时 | 按钮有 transition 动画 | runner 用 DOM `btn.click()` |
| 7 | 提交成功但表单仍保留已填行 | 禅道保存后回到批量创建页「继续录入」，不复位 DOM | runner 判为 `success:null`，以 ⑤ 列表条数为准 |

## 失败处理

| report 现象 | 结论 | 动作 |
| --- | --- | --- |
| `errors` 含「未找到批量创建表单 iframe」 | 不在批量创建页 | 回步骤 ④ 重新导航 |
| `mismatches` 非空 | 注入错位 | 直接报错，**不要**手工补；回步骤 ④ 重跑 |
| `submit.evidence` 含 `SQLSTATE` | 编码问题 | 报告用户，检查 emoji 新字符 |
| `submit.evidence` 含「不能为空」 | 字段校验 | 看具体字段，回步骤 ④ |
| `submit.success=true` 但 ⑤ 计数不符 | 部分失败 | 报告实际 N 与期望值，人工核对 |
| `submit.success=null`（`needsListCheck`） | 保存后表单保留了已填行，DOM 无法判成败 | 以 ⑤ 的需求列表条数为准，不要当失败 |

## 输出

- `.trae/zentao-fill/runtime/job.json`：纯数据，便于人工核对
- `.trae/zentao-fill/runtime/apply.js`：交给 `browser_evaluate` 的完整脚本（含数据）
- report（`apply.js` 的返回值）：`{ ok, need, rows, steps, errors, mismatches, submit }`

首次验证新版本 runner 时，可加 `--no-submit` 只填充不提交（结果为 `submit.success=null`）。

脚本体积：`applyJsBytes` 实测 37 条约 27KB，单次传入正常；超过 60KB 时用 `--limit` 分两批录入。

## 数据规则

- `--version`：按「版本」列过滤，多版本混表不需要先切分
- 分组：按「平台 + 一级模块 + 二级模块」合并，**每个二级模块一条需求**，不再按功能点逐条录入
- 标题：`【{action}】【{platform}】{module2}`，`action` 取组内首个功能点的 🔴/🟡 判定
- 描述：组内各功能点的「迭代内容」按顺序合并，格式 `功能点：迭代内容；功能点：迭代内容`，单行化
- 无二级模块列时逐级向上兜底（一级模块 → 功能点），保证需求行不丢
- emoji：在 Python 侧剔除（数据源头），runner 侧保留兜底
- 评审人：`config.json` → `lipu`，多人在 `values` 里追加
