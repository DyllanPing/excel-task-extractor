#!/usr/bin/env node
/**
 * check-quality.js — 质量门禁（内容够不够格）
 * 只回答「内容对不对」，不回答「文件齐不齐」（那是 check-pipeline / 结构门禁）。
 * 覆盖：不变量全跑 + 结构变更绑 CONTEXT + 增量 PRD 基线差异 + 评审留痕（软提示）。
 * 导出：runQuality({ log }) => { ok, failed, lines }
 * 用法：node 规范/门禁脚本/check-quality.js
 * 退出码：0 = 质量门禁 PASS（warn 不阻断）；1 = FAIL
 */
const fs = require('fs');
const path = require('path');
const { runInvariants } = require('./check-invariants.js');

const REPO_ROOT = path.resolve(__dirname, '..', '..');
const ROOT = path.join(REPO_ROOT, '产品');
const TRACE_STATUS = ['reviewed', 'frozen', 'testing', 'released'];

function listVersions() {
  return fs
    .readdirSync(ROOT, { withFileTypes: true })
    .filter((d) => d.isDirectory() && /^v\d+\.\d+\.\d+$/.test(d.name))
    .map((d) => d.name)
    .sort((a, b) => a.localeCompare(b, undefined, { numeric: true }));
}

function readStatus(dir) {
  const f = path.join(dir, '00-版本说明.md');
  if (!fs.existsSync(f)) return null;
  const m = fs.readFileSync(f, 'utf8').match(/^---\r?\n([\s\S]*?)\r?\n---/);
  if (!m) return null;
  const o = {};
  m[1].split(/\r?\n/).forEach((l) => {
    const mm = l.match(/^([A-Za-z_][\w-]*):\s*(.*)$/);
    if (mm) o[mm[1]] = mm[2].trim();
  });
  return o;
}

// 结构变更绑 CONTEXT：变更记录里出现「结构类」表述的行，必须附 CONTEXT 变更号
function checkContextBinding(ver) {
  const p = path.join(REPO_ROOT, '交付', ver, '评审记录', '变更记录.md');
  if (!fs.existsSync(p)) return [];
  const issues = [];
  fs.readFileSync(p, 'utf8').split(/\r?\n/).forEach((line, i) => {
    if (!/^\|/.test(line)) return;
    if (/^\|\s*-{2,}/.test(line)) return;
    if (!/(入口|状态机|权限|归属|计次|数据模型)/.test(line)) return;
    if (!/(是（|是\(|→\s*是)/.test(line)) return;
    if (/CHG-/i.test(line)) return;
    issues.push(`变更记录.md:${i + 1} 结构类改动未绑 CONTEXT 变更号 → ${line.trim().slice(0, 60)}`);
  });
  return issues;
}

// 增量 PRD 基线差异：首个基线版本之外，PRD 必须含「基线差异」；不得残留旧版本号
function checkBaselineDiff(ver, versions) {
  const prd = path.join(ROOT, ver, '02-需求', '产品需求文档PRD.md');
  if (!fs.existsSync(prd)) return [];
  const t = fs.readFileSync(prd, 'utf8');
  const issues = [];
  const isBaseline = versions[0] === ver;
  if (!isBaseline && !/基线差异/.test(t)) {
    issues.push('产品需求文档PRD.md 缺「基线差异清单」章节（增量版 PRD 必须给出与基线的差异）');
  }
  if (/本次\s*V2\.0\s*版本|不在本次\s*V2\.0/.test(t)) {
    issues.push('产品需求文档PRD.md 残留旧版本「V2.0」表述（应为当前版本号）');
  }
  return issues;
}

// 评审留痕（软提示）：reviewed/frozen/released 状态应有 02-需求/评审记录/变更记录.md
function checkReviewTrace(versions) {
  const warns = [];
  for (const v of versions) {
    const fm = readStatus(path.join(ROOT, v));
    const st = fm && fm.status;
    if (!TRACE_STATUS.includes(st)) continue;
    const rec = path.join(REPO_ROOT, '交付', v, '评审记录', '变更记录.md');
    if (!fs.existsSync(rec)) warns.push(`[WARN ] ${v} 状态=${st}，但缺 交付/${v}/评审记录/变更记录.md（评审留痕缺失，非阻断）`);
  }
  return warns;
}

function runQuality(opts = {}) {
  const log = opts.log || (() => {});
  const lines = [];
  const out = (s) => { lines.push(s); log(s); };

  // 1) 不变量断言全跑
  const inv = runInvariants({ log: out });
  let failed = inv.failed;

  // 2) 结构类内容检查（只对最新版本）
  const versions = listVersions();
  const latest = versions[versions.length - 1];
  if (latest) {
    const groups = [
      ['结构变更绑 CONTEXT', checkContextBinding(latest)],
      ['增量 PRD 基线差异', checkBaselineDiff(latest, versions)],
    ];
    for (const [name, issues] of groups) {
      if (!issues.length) {
        out(`[PASS ] ${name}（${latest}）`);
      } else {
        out(`[FAIL ] ${name}（${latest}）`);
        issues.forEach((i) => out(`        - ${i}`));
        failed++;
      }
    }
  }

  // 3) 评审留痕（软提示，不阻断）
  const warns = checkReviewTrace(versions);
  if (warns.length) warns.forEach((w) => out(w));
  else out('[PASS ] 评审留痕（reviewed/frozen/released 版本均有变更记录）');

  return { ok: failed === 0, failed, lines };
}

if (require.main === module) {
  console.log('\n=== check-quality ===');
  const res = runQuality({ log: (s) => console.log(s) });
  console.log(`\n质量门禁: ${res.ok ? 'PASS' : `FAIL（${res.failed} 项未通过，见上）`}`);
  process.exit(res.ok ? 0 : 1);
}

module.exports = { runQuality };
