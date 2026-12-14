#!/usr/bin/env node
/**
 * check-pipeline.js — 结构门禁（形状对不对）
 * 只回答「文件/分层/状态-产物一致 / 是否跳阶」，不回答「内容够不够格」（那是 check-quality / 质量门禁）。
 * 状态单源：只读 vX.Y.Z/00-版本说明.md 的 YAML front-matter。
 * 用法：
 *   node 规范/门禁脚本/check-pipeline.js            # 全部 vX.Y.Z
 *   node 规范/门禁脚本/check-pipeline.js v2.4.0     # 指定版本
 *   node 规范/门禁脚本/check-pipeline.js --next     # 只看最新版本的当前位置与下一步
 * 退出码：0 = 结构门禁全 PASS 且质量门禁 PASS；1 = 任一未通过
 */
const fs = require('fs');
const path = require('path');
const { runQuality } = require('./check-quality.js');

const ROOT = path.join(path.resolve(__dirname, '..', '..'), '产品');
const args = process.argv.slice(2);
const onlyNext = args.includes('--next');
const target = args.find((a) => !a.startsWith('--'));

const ALLOWED_STATUS = ['draft', 'designed', 'reviewed', 'frozen', 'testing', 'released', 'rolled_back'];
const LAYERS = ['01-原型', '02-需求', '03-发版', '04-交付'];
const LAYER_STAGE = { '01-原型': 1, '02-需求': 2, '03-发版': 3, '04-交付': 4 };
// 03/04 的产物只有在「冻结 / 测试 / 已发布」后才允许存在（设计阶段出现即为「公告早于评审、交付物早于冻结」）
// testing 期间 04-交付 的内容口径是「送审稿」，不是正式版；是否标「完成」由 04-交付/README 自证，门禁只看存在性
const ARTIFACT_OK_STATUS = new Set(['frozen', 'testing', 'released']);

const exists = (p) => fs.existsSync(p);
const files = (p) => (exists(p) ? fs.readdirSync(p).filter((f) => fs.statSync(path.join(p, f)).isFile()) : []);
const realFiles = (p) => files(p).filter((f) => f !== 'README.md');

function readFrontMatter(dir) {
  const f = path.join(dir, '00-版本说明.md');
  if (!exists(f)) return null;
  const txt = fs.readFileSync(f, 'utf8');
  const m = txt.match(/^---\r?\n([\s\S]*?)\r?\n---/);
  if (!m) return null;
  const obj = {};
  for (const line of m[1].split(/\r?\n/)) {
    const mm = line.match(/^([A-Za-z_][\w-]*):\s*(.*)$/);
    if (mm) obj[mm[1]] = mm[2].trim();
  }
  return obj;
}

const dirs = fs
  .readdirSync(ROOT, { withFileTypes: true })
  .filter((d) => d.isDirectory() && /^v\d+\.\d+\.\d+$/.test(d.name))
  .map((d) => d.name)
  .sort((a, b) => a.localeCompare(b, undefined, { numeric: true }));
const versions = target ? dirs.filter((d) => d === target || d === `v${target}`) : dirs;

if (!versions.length) {
  console.log(`未找到版本目录（参数：${target || '全部'}）`);
  process.exit(1);
}

// 单个版本的结构检查：返回 { status, issues:[{stage,msg}] }
function checkStructure(dir) {
  const fm = readFrontMatter(dir);
  const status = fm && fm.status;
  const issues = [];
  const add = (stage, msg) => issues.push({ stage, msg });

  if (!fm) add(2, '缺 00-版本说明.md 或 YAML front-matter（无法确定状态）');
  else if (!status) add(2, 'front-matter 缺少 status 字段');
  else if (!ALLOWED_STATUS.includes(status)) add(2, `status「${status}」不在允许集合：${ALLOWED_STATUS.join(' / ')}`);

  for (const layer of LAYERS) {
    if (!exists(path.join(dir, layer))) add(LAYER_STAGE[layer], `缺少固定分层 ${layer}`);
  }

  // 01 入口页（三选一）
  const p1 = path.join(dir, '01-原型');
  const entries = ['prototype/browse.html', 'prototype/pc/index.html', 'prototype/app/index.html'];
  if (!entries.some((e) => exists(path.join(p1, e)))) add(1, '01-原型 缺入口页（browse / pc / app 任一）');

  // 02 三件套
  const p2 = path.join(dir, '02-需求');
  for (const f of ['功能清单.xlsx', '产品需求文档PRD.md', '原型.md']) {
    if (!exists(path.join(p2, f))) add(2, `02-需求 缺 ${f}`);
  }

  const allow = ARTIFACT_OK_STATUS.has(status);

  // 03 发版公告：非 冻结/已发布 状态出现正式公告 = 公告早于评审/上线
  const p3real = realFiles(path.join(dir, '03-发版')).filter((f) => f.endsWith('.md'));
  if (!allow && p3real.length) {
    add(2, `03-发版 存在正式公告（${p3real.join(' / ')}），但状态=${status || '?'}（发版公告早于评审/上线）`);
  }

  // 04 交付物：非 冻结/已发布 状态出现交付物 = 提前交付
  const p4real = realFiles(path.join(dir, '04-交付'));
  if (!allow && p4real.length) {
    add(2, `04-交付 存在交付物（${p4real.join(' / ')}），但状态=${status || '?'}（冻结前不得生成交付物）`);
  }

  // 跳阶：后阶已有产物而前阶未完成
  const s1ok = entries.some((e) => exists(path.join(p1, e)));
  const s2ok = ['功能清单.xlsx', '产品需求文档PRD.md', '原型.md'].every((f) => exists(path.join(p2, f)));
  if (!s1ok && (s2ok || realFiles(path.join(dir, '03-发版')).length || realFiles(path.join(dir, '04-交付')).length)) {
    add(1, '跳阶：01-原型 未完成但存在后阶产物');
  }
  if (!s2ok && realFiles(path.join(dir, '04-交付')).length) {
    add(2, '跳阶：02-需求 未完成但存在 04-交付 产物');
  }

  return { status, issues };
}

function retreatLabel(issues) {
  if (!issues.length) return '';
  const earliest = Math.min(...issues.map((i) => i.stage));
  const name = LAYERS[earliest - 1];
  return `退 ${name}`;
}

let structureFail = 0;
const summary = [];

for (const ver of versions) {
  const dir = path.join(ROOT, ver);
  const { status, issues } = checkStructure(dir);

  if (onlyNext) continue;

  console.log(`\n=== ${ver} ===`);
  console.log(`状态: ${status || '（未知）'}`);
  if (issues.length) {
    structureFail++;
    console.log(`结构门禁: FAIL（${retreatLabel(issues)}）`);
    issues.forEach((i) => console.log(`  - ${i.msg}`));
  } else {
    console.log('结构门禁: PASS（四层齐、入口与三件套齐全、状态-产物一致、无跳阶）');
  }
  summary.push(`${ver}  结构门禁 ${issues.length ? `FAIL（${retreatLabel(issues)}）` : 'PASS'}`);
}

if (onlyNext) {
  const ver = versions[versions.length - 1];
  const dir = path.join(ROOT, ver);
  const { status, issues } = checkStructure(dir);
  const NAMES = ['01-原型', '02-需求', '03-发版', '04-交付'];
  console.log(`\n${ver} 当前状态：${status || '（未知）'}`);
  if (issues.length) {
    const earliest = Math.min(...issues.map((i) => i.stage));
    console.log(`结构门禁：FAIL（退 ${NAMES[earliest - 1]}）`);
    issues.forEach((i) => console.log(`  - ${i.msg}`));
    console.log(`下一步：处理 ${NAMES[earliest - 1]} 的问题`);
  } else {
    console.log('结构门禁：PASS');
    console.log('下一步：运行 check-quality 检查内容，或进入下一阶');
  }
  process.exit(issues.length ? 1 : 0);
}

// 质量门禁（全局）
console.log('\n=== 质量门禁（全局） ===');
const q = runQuality({ log: (s) => console.log(s) });
const qualityLine = q.ok ? 'PASS' : `FAIL（${q.failed} 项质量检查未通过，详见上方质量门禁）`;

console.log('\n—— 结论 ——');
summary.forEach((s) => console.log(s));
console.log(`质量门禁（全局）  ${qualityLine}`);

process.exit(structureFail || !q.ok ? 1 : 0);
