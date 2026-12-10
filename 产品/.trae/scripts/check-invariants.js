#!/usr/bin/env node
/**
 * check-invariants.js — 不变量断言执行器（可复用模块）
 * 断言集：产品/.trae/scripts/invariants.json
 * 导出：runInvariants({ log }) => { failed, lines }
 * 用法：node 产品/.trae/scripts/check-invariants.js
 * 退出码：0 = 无 error 级失败；1 = 存在 error 级失败
 */
const fs = require('fs');
const path = require('path');

const PRODUCT_ROOT = path.resolve(__dirname, '..', '..');
const RULES_FILE = path.join(__dirname, 'invariants.json');
const SKIP_DIRS = new Set(['_archive', 'node_modules', '.git', '.screenshots']);

function walk(dir, out = []) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    if (e.name.startsWith('.') && e.name !== '.trae') continue;
    const full = path.join(dir, e.name);
    if (e.isDirectory()) {
      if (!SKIP_DIRS.has(e.name)) walk(full, out);
    } else if (/\.(html|htm|md|js|json)$/.test(e.name)) {
      out.push(full);
    }
  }
  return out;
}

const posix = (p) => p.replace(/\\/g, '/').replace(PRODUCT_ROOT.replace(/\\/g, '/') + '/', '');

// 最新版本目录：latestOnly 规则只约束当前版本，历史版本不追溯
const cmpVer = (a, b) => {
  const pa = a.split('.').map(Number);
  const pb = b.split('.').map(Number);
  for (let i = 0; i < 3; i++) if (pa[i] !== pb[i]) return pa[i] - pb[i];
  return 0;
};

function runInvariants(opts = {}) {
  const log = opts.log || (() => {});
  const lines = [];
  const out = (s) => { lines.push(s); log(s); };

  const rules = JSON.parse(fs.readFileSync(RULES_FILE, 'utf8')).rules || [];
  const files = walk(PRODUCT_ROOT);
  const versions = fs.readdirSync(PRODUCT_ROOT, { withFileTypes: true })
    .filter((d) => d.isDirectory() && /^\d+\.\d+\.\d+$/.test(d.name))
    .map((d) => d.name)
    .sort(cmpVer);
  const latest = versions[versions.length - 1] || '';

  let failed = 0;
  for (const rule of rules) {
    const pathRe = new RegExp(rule.pathRegex);
    const excludeRe = rule.excludePathRegex ? new RegExp(rule.excludePathRegex) : null;
    const targets = files.filter((f) => {
      const rel = posix(f);
      if (rule.latestOnly && latest && !rel.startsWith(latest + '/')) return false;
      return pathRe.test(rel) && !(excludeRe && excludeRe.test(rel));
    });
    const hits = [];
    for (const f of targets) {
      const text = fs.readFileSync(f, 'utf8');
      for (const p of rule.absent || []) {
        if (new RegExp(p).test(text)) hits.push(`${posix(f)} 命中禁止项 /${p}/`);
      }
      for (const p of rule.present || []) {
        if (!new RegExp(p).test(text)) hits.push(`${posix(f)} 缺少必需项 /${p}/`);
      }
    }
    const label = `${rule.id} [${rule.severity}] ${rule.desc}`;
    if (!targets.length) {
      out(`[SKIP ] ${label}（无匹配文件）`);
    } else if (!hits.length) {
      out(`[PASS ] ${label}（${targets.length} 文件）`);
    } else {
      out(`[FAIL ] ${label}`);
      hits.slice(0, 20).forEach((h) => out(`        - ${h}`));
      if (rule.severity === 'error') failed++;
    }
  }
  return { failed, lines };
}

if (require.main === module) {
  console.log(`\n=== check-invariants @ ${PRODUCT_ROOT} ===`);
  const res = runInvariants({ log: (s) => console.log(s) });
  console.log(`\n失败 ${res.failed} 项`);
  process.exit(res.failed ? 1 : 0);
}

module.exports = { runInvariants, PRODUCT_ROOT };
