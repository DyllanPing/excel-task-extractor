// =============================================================================
// inline_runner.js —— 内置浏览器版单体 Runner（唯一执行通道）
//
// 由 read_excel.py 注入数据后生成 runtime/apply.js。
// Agent 把 apply.js 全文用 String.raw 包裹，作为 browser_evaluate({ script }) 参数执行一次。
//
// 重要约定：本文件（以及生成的 apply.js）不含任何反斜杠，
//          因此可以原样粘贴传输，不需要手工转义。
//
// 前提：当前页已是「批量创建需求」页（iframe 内存在 input[name^="title["]）
// 返回：report 对象，由 browser_evaluate 直接回传给 Agent
// =============================================================================

const JOB = /*__ZENTAO_JOB_JSON__*/ {"titles": [], "specs": [], "autoSave": false};

const report = {
  ok: false,
  need: JOB.titles.length,
  rows: 0,
  steps: [],
  errors: [],
  mismatches: [],
  submit: null
};

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

// 单行化：不用正则和转义序列，避免反斜杠
const CH_CR = String.fromCharCode(13);
const CH_LF = String.fromCharCode(10);
const CH_TAB = String.fromCharCode(9);
const collapse = (v) =>
  String(v == null ? '' : v)
    .split(CH_CR).join(' ')
    .split(CH_LF).join(' ')
    .split(CH_TAB).join(' ')
    .split(' ').filter(Boolean).join(' ');

// 表情/符号区段判定：用码点比较，不用 u 转义
const isEmojiCode = (cp) =>
  (cp >= 0x1F000 && cp <= 0x1FAFF) ||
  (cp >= 0x2600 && cp <= 0x27BF) ||
  (cp >= 0x2300 && cp <= 0x23FF) ||
  (cp >= 0xFE00 && cp <= 0xFE0F) ||
  (cp >= 0x1F1E6 && cp <= 0x1F1FF);

const stripEmoji = (v) => {
  let out = '';
  for (const ch of String(v == null ? '' : v)) {
    if (!isEmojiCode(ch.codePointAt(0))) out += ch;
  }
  return collapse(out);
};

const countEmoji = (v) => {
  let n = 0;
  for (const ch of String(v == null ? '' : v)) {
    if (isEmojiCode(ch.codePointAt(0))) n++;
  }
  return n;
};

// ---------- 0) 定位表单 iframe（内容探测，不依赖 id / URL） ----------
const findDoc = () => {
  for (const f of document.querySelectorAll('iframe')) {
    try {
      const d = f.contentDocument;
      if (d && d.querySelector('input[name^="title["]')) return d;
    } catch (e) { /* 跨域 iframe 跳过 */ }
  }
  return null;
};

let doc = findDoc();
if (!doc) {
  report.errors.push('未找到批量创建表单 iframe：请确认当前页是「批量创建需求」页');
  return report;
}

const rows = () => [...doc.querySelectorAll('tr')].filter((tr) => tr.querySelector('[name^="title["]'));
const countRows = () => rows().length;

// ---------- 1) 行数对齐 ----------
report.steps.push({ step: 'rows.initial', rows: countRows(), need: report.need });

if (countRows() < report.need) {
  const addBtn = doc.querySelector('button[data-type="add"]');
  if (!addBtn) { report.errors.push('未找到加行按钮 button[data-type="add"]'); return report; }
  let guard = 0;
  while (countRows() < report.need && guard < report.need + 10) {
    const before = countRows();
    addBtn.click();
    await sleep(200);
    if (countRows() <= before) { addBtn.click(); await sleep(350); }
    guard++;
  }
  report.steps.push({ step: 'rows.add', rows: countRows(), clicks: guard });
}

report.rows = countRows();
if (report.rows < report.need) {
  report.errors.push('行数不足：需要 ' + report.need + ' 行，实际 ' + report.rows + ' 行');
  return report;
}

// ---------- 2) 全字段 name 索引修正（按 [ 和 ] 手工切分，不用正则） ----------
const fixNames = () => {
  let fixed = 0;
  rows().forEach((tr, idx) => {
    const rowNo = idx + 1;
    tr.querySelectorAll('[name]').forEach((el) => {
      const name = el.getAttribute('name') || '';
      const lb = name.indexOf('[');
      if (lb < 0) return;
      const rb = name.indexOf(']', lb);
      if (rb < 0) return;
      const next = name.slice(0, lb + 1) + rowNo + name.slice(rb);
      if (next !== name) { el.setAttribute('name', next); fixed++; }
    });
  });
  return fixed;
};
report.steps.push({ step: 'fixNames', fixed: fixNames() });

// ---------- 3) 写入标题 / 描述（React 受控输入必须走原生 setter） ----------
const setVal = (el, v) => {
  const win = el.ownerDocument.defaultView;
  const proto = el.tagName === 'TEXTAREA' ? win.HTMLTextAreaElement.prototype : win.HTMLInputElement.prototype;
  Object.getOwnPropertyDescriptor(proto, 'value').set.call(el, v);
  el.dispatchEvent(new Event('input', { bubbles: true }));
  el.dispatchEvent(new Event('change', { bubbles: true }));
};

const payload = {
  titles: JOB.titles.map(stripEmoji),
  specs: JOB.specs.map(stripEmoji)
};
const emojiLeft = JOB.titles.concat(JOB.specs).reduce((n, s) => n + countEmoji(s), 0);

const missing = [];
rows().forEach((tr, idx) => {
  if (idx >= payload.titles.length) return;
  const rowNo = idx + 1;
  const ti = tr.querySelector('input[name="title[' + rowNo + ']"]');
  const si = tr.querySelector('[name="spec[' + rowNo + ']"]');
  if (ti) setVal(ti, payload.titles[idx]); else missing.push('title[' + rowNo + ']');
  if (si) setVal(si, payload.specs[idx]); else missing.push('spec[' + rowNo + ']');
});
report.steps.push({ step: 'fill', missing, emojiLeft });

// ---------- 4) 评审人：bootstrap 首行 → clone 到其余行 ----------
// 根因：加行后新行的 .picker-box 只有配置属性、没有 Picker 实例，
//      ZUI setValue 对第 11 行以后永远拿不到实例，只能 DOM 克隆。
const reviewerValues = (Array.isArray(JOB.reviewerValues) && JOB.reviewerValues.length)
  ? JOB.reviewerValues
  : (JOB.reviewerValue ? [JOB.reviewerValue] : []);

const reviewerLog = { boot: 'skip', cloned: 0, skipped: 0, noBox: 0 };

if (reviewerValues.length) {
  const label = JOB.reviewerText || reviewerValues[0];
  const findBox = (tr) =>
    tr.querySelector('.picker-box[id^="reviewer_"]') ||
    (tr.querySelector('select[name^="reviewer"]') && tr.querySelector('select[name^="reviewer"]').closest('.picker-box')) ||
    null;

  const first = rows()[0];
  const b1 = first ? findBox(first) : null;
  if (b1) {
    const ts = Date.now();
    const selections = reviewerValues.map((v) =>
      '<div class="picker-multi-selection" title="' + label + '"><span class="text">' + label + '</span>' +
      '<div class="picker-deselect-btn btn size-xs ghost" data-value="' + v + '"><span class="close"></span></div></div>'
    ).join('');
    const options = reviewerValues.map((v) => '<option value="' + v + '" selected>' + v + '</option>').join('');
    b1.innerHTML =
      '<div id="pick-' + ts + '" class="pick picker picker-select picker-select-multi form-control" tabindex="-1">' +
      '<div class="picker-multi-selections">' + selections + '</div><span class="caret"></span>' +
      '<select id="pick-sel-' + ts + '" multiple class="pick-value" name="reviewer[1][]" style="display: none;">' +
      options + '</select></div>';
    b1.setAttribute('z-use', 'Picker');
    b1.setAttribute('z-use-picker', '');
    b1.setAttribute('data-name', 'reviewer');
    reviewerLog.boot = 'ok';
  } else {
    reviewerLog.boot = 'no-box';
  }

  const srcPick = b1 && b1.querySelector('.pick');
  rows().forEach((tr, i) => {
    const rowNo = i + 1;
    const box = findBox(tr);
    if (!box) { reviewerLog.noBox++; return; }
    const sel = tr.querySelector('select[name^="reviewer"]');
    const pick = box.querySelector('.pick');
    if (pick && sel && reviewerValues.every((v) => [...sel.selectedOptions].some((o) => o.value === v))) {
      reviewerLog.skipped++;
      return;
    }
    if (!srcPick) return;
    const clone = srcPick.cloneNode(true);
    const ts = Date.now() + i + 1;
    clone.id = 'pick-' + ts;
    clone.querySelectorAll('[id]').forEach((el) => { el.id = 'pick-' + ts + '-' + el.id; });
    const cloneSel = clone.querySelector('select.pick-value');
    if (cloneSel) {
      cloneSel.name = 'reviewer[' + rowNo + '][]';
      cloneSel.id = 'sel-' + ts;
      cloneSel.innerHTML = '';
      reviewerValues.forEach((v) => {
        const opt = document.createElement('option');
        opt.value = v; opt.textContent = v; opt.selected = true;
        cloneSel.appendChild(opt);
      });
    }
    box.innerHTML = '';
    box.appendChild(clone);
    box.setAttribute('z-use', 'Picker');
    box.setAttribute('z-use-picker', '');
    box.setAttribute('data-name', 'reviewer');
    reviewerLog.cloned++;
  });
}
report.steps.push({ step: 'reviewer', detail: reviewerLog });

// ---------- 5) clone 后再跑一次索引修正（reviewer select 也走同一套逻辑） ----------
report.steps.push({ step: 'reFixNames', fixed: fixNames() });

// ---------- 6) 回读校验 ----------
const bad = [];
const trs = rows();
for (let i = 0; i < payload.titles.length; i++) {
  const tr = trs[i];
  const rowNo = i + 1;
  if (!tr) { bad.push({ row: rowNo, field: 'row', actual: 'missing' }); continue; }
  const ti = tr.querySelector('input[name="title[' + rowNo + ']"]');
  const si = tr.querySelector('[name="spec[' + rowNo + ']"]');
  const sel = tr.querySelector('select[name^="reviewer"]');
  if (!ti || collapse(ti.value) !== collapse(payload.titles[i])) {
    bad.push({ row: rowNo, field: 'title', actual: ti ? String(ti.value).slice(0, 30) : null });
  }
  if (!si || collapse(si.value) !== collapse(payload.specs[i])) {
    bad.push({ row: rowNo, field: 'spec', actual: si ? String(si.value).slice(0, 30) : null });
  }
  const selVals = sel ? [...sel.selectedOptions].map((o) => o.value) : [];
  if (!reviewerValues.every((v) => selVals.includes(v))) {
    bad.push({ row: rowNo, field: 'reviewer', actual: selVals.join(','), selectName: sel ? sel.name : null });
  }
}
const selNames = [...doc.querySelectorAll('select[name^="reviewer"]')].map((s) => s.name);
report.steps.push({
  step: 'validate',
  reviewerSelects: selNames.length,
  duplicateIndex: selNames.length !== new Set(selNames).size
});
report.mismatches = bad.slice(0, 10);
report.ok = bad.length === 0;
if (!report.ok) report.errors.push('回读校验失败：' + bad.length + ' 处不一致，已跳过提交');

// ---------- 7) 原生提交（绕过 ZUI JS 校验器） ----------
const findError = (body) => {
  const keys = ['SQLSTATE', 'Incorrect string value', '不能为空'];
  for (const k of keys) {
    const i = body.indexOf(k);
    if (i > -1) return body.slice(i, i + 160);
  }
  return '';
};

if (JOB.autoSave && report.ok) {
  const titleInput = doc.querySelector('input[name^="title["]');
  const form = titleInput ? titleInput.closest('form') : null;
  if (!form) {
    report.errors.push('未找到包含需求标题的表单');
  } else {
    try {
      form.submit();
      report.steps.push({ step: 'submit.triggered', action: form.action });
    } catch (e) {
      report.errors.push('form.submit() 异常：' + e.message);
    }
    if (!report.errors.length) {
      await sleep(3500);
      const after = findDoc();
      if (!after) {
        report.submit = { success: true, evidence: 'iframe 已跳转，表单不存在' };
      } else {
        const body = collapse(after.body.innerText || '');
        const errText = findError(body);
        const left = [...after.querySelectorAll('input[name^="title["]')].filter((i) => i.value.trim()).length;
        if (errText) {
          report.submit = { success: false, evidence: '后端错误：' + errText };
          report.errors.push(report.submit.evidence);
        } else if (left === 0) {
          report.submit = { success: true, evidence: '提交后表单已清空' };
        } else {
          // 禅道提交成功后可能保留已填行（继续录入语义），此时无法靠 DOM 判定成败，
          // 交给阶段 ⑤ 的需求列表条数做权威核对，不能报失败。
          report.submit = {
            success: null,
            evidence: '提交后表单仍保留 ' + left + ' 行，需以需求列表条数核对',
            needsListCheck: true
          };
        }
      }
      report.steps.push({ step: 'submit.done', success: report.submit.success });
    }
  }
} else if (!JOB.autoSave) {
  report.submit = { success: null, evidence: 'autoSave 关闭，未提交' };
}

report.ok = report.errors.length === 0;
return report;
