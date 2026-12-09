#!/usr/bin/env node
/**
 * check-pipeline.js — 版本流水线门禁
 * 顺序固定：01-原型 → 02-需求 → 03-发版 → 04-交付，不得跳阶。
 * 用法：
 *   node 产品/.trae/scripts/check-pipeline.js            # 全部 vX.Y.Z
 *   node 产品/.trae/scripts/check-pipeline.js v2.4.0     # 指定版本
 *   node 产品/.trae/scripts/check-pipeline.js --next     # 只看最新版本的下一步
 * 退出码：0 = 未跳阶；1 = 存在跳阶或后阶先于前阶完成
 */
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..', '..');
const args = process.argv.slice(2);
const onlyNext = args.includes('--next');
const target = args.find((a) => !a.startsWith('--'));

const dirs = fs
  .readdirSync(ROOT, { withFileTypes: true })
  .filter((d) => d.isDirectory() && /^v\d+\.\d+\.\d+$/.test(d.name))
  .map((d) => d.name)
  .sort((a, b) => a.localeCompare(b, undefined, { numeric: true }));

const versions = target
  ? dirs.filter((d) => d === target || d === `v${target}`)
  : dirs;

if (!versions.length) {
  console.log(`未找到版本目录（参数：${target || '全部'}）`);
  process.exit(1);
}

const exists = (p) => fs.existsSync(p);
const files = (p) => (exists(p) ? fs.readdirSync(p).filter((f) => fs.statSync(path.join(p, f)).isFile()) : []);
const realFiles = (p) => files(p).filter((f) => f !== 'README.md');

const has = (p, test) => files(p).some((f) => test(f));

function stage1(dir) {
  const p = path.join(dir, '01-原型');
  const entries = ['prototype/browse.html', 'prototype/pc/index.html', 'prototype/app/index.html'];
  const hit = entries.filter((e) => exists(path.join(p, e)));
  return { ok: hit.length > 0, detail: hit.length ? `入口 ${hit.length} 个` : '缺 prototype 入口页' };
}

function stage2(dir, ver) {
  const p = path.join(dir, '02-需求');
  const v = ver.replace(/^v/, '');
  const need = [
    [`功能清单`, (f) => new RegExp(`^AI商企视界V${v.replace(/\./g, '\\.')}功能清单\\.xlsx$`).test(f)],
    [`产品需求文档PRD`, (f) => new RegExp(`^产品需求文档PRD_v${v.replace(/\./g, '\\.')}\\.md$`).test(f)],
    [`原型.md`, (f) => f === '原型.md'],
  ];
  const miss = need.filter(([, re]) => !has(p, re)).map(([n]) => n);
  return { ok: miss.length === 0, detail: miss.length ? `缺 ${miss.join(' / ')}` : '三件套齐全' };
}

function stage3(dir) {
  const p = path.join(dir, '03-发版');
  const ok = has(p, (f) => f === '发版公告.md');
  return { ok, detail: ok ? '发版公告已定稿' : '缺 发版公告.md' };
}

function stage4(dir, ver) {
  const p = path.join(dir, '04-交付');
  const v = ver.replace(/^v/, '');
  const need = [
    [`任务书`, (f) => /任务书.*\.xlsx$/.test(f) && f.includes(v)],
    [`产品需求规格说明书`, (f) => /产品需求规格说明书.*\.docx$/.test(f)],
    [`评审报告`, (f) => /评审报告.*\.xlsx$/.test(f)],
    [`功能清单正式版`, (f) => /功能清单.*\.xlsx$/.test(f)],
    [`用户操作手册`, (f) => /用户操作手册.*\.docx$/.test(f)],
  ];
  const miss = need.filter(([, re]) => !has(p, re)).map(([n]) => n);
  return { ok: miss.length === 0, detail: miss.length ? `缺 ${miss.length} 项` : '五件套齐全', miss };
}

const NEXT = {
  1: '先补齐 01-原型/prototype 入口页与页面清单',
  2: '运行 bizvision-version-docs 生成 02-需求 三件套',
  3: '运行 bizvision-release-notes 生成 03-发版/发版公告.md',
  4: '运行 bizvision-chandao-docs 生成 04-交付 五件套',
};

let violations = 0;
const lines = [];

for (const ver of versions) {
  const dir = path.join(ROOT, ver);
  const s = [stage1(dir), stage2(dir, ver), stage3(dir, ver), stage4(dir, ver)];
  const names = ['01-原型', '02-需求', '03-发版', '04-交付'];
  const firstBad = s.findIndex((x) => !x.ok);

  // 跳阶检测：前阶未通过，后阶已有真实产物
  for (let i = 0; i < 4; i++) {
    if (s[i].ok) continue;
    for (let j = i + 1; j < 4; j++) {
      const laterHas = realFiles(path.join(dir, names[j])).length > 0;
      if (laterHas && s[j].ok) {
        violations++;
        lines.push(`[跳阶] ${ver}: ${names[j]} 已完成，但 ${names[i]} 未通过（${s[i].detail}）`);
      }
    }
  }

  if (onlyNext) continue;

  lines.push(`\n=== ${ver} ===`);
  s.forEach((x, i) => lines.push(`[${i + 1}] ${names[i]}  ${x.ok ? '通过' : '未完成'}  ${x.detail}`));
  if (firstBad >= 0) lines.push(`下一步：${NEXT[firstBad + 1]}`);
  if (s[3].miss && s[3].miss.length) lines.push(`04-交付待补：${s[3].miss.join(' / ')}`);
}

if (onlyNext) {
  const ver = versions[versions.length - 1];
  const dir = path.join(ROOT, ver);
  const s = [stage1(dir), stage2(dir, ver), stage3(dir, ver), stage4(dir, ver)];
  const i = s.findIndex((x) => !x.ok);
  if (i < 0) console.log(`${ver}：四阶全部完成`);
  else console.log(`${ver}：当前 [${i + 1}] ${['01-原型', '02-需求', '03-发版', '04-交付'][i]} 未完成（${s[i].detail}）\n下一步：${NEXT[i + 1]}`);
} else {
  console.log(lines.join('\n'));
  console.log(`\n跳阶 ${violations} 处`);
}

process.exit(violations ? 1 : 0);
