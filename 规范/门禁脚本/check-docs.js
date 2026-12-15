#!/usr/bin/env node
/**
 * check-docs.js — AI商企视界 机械规则校验
 * 覆盖：单源文件存在性 / 版本目录命名 / 分层结构 / 文档命名 / 功能清单唯一性 / 工具残留 / 附录行 / 技能双份一致性
 * 结构约定：产品/vX.Y.Z/{01-原型,02-需求,03-发版,04-交付}
 * 用法：node 规范/门禁脚本/check-docs.js
 * 退出码：0 = 无 ERROR；1 = 存在 ERROR
 */
const fs = require('fs');
const path = require('path');
const os = require('os');

const REPO_ROOT = path.resolve(__dirname, '..', '..');
const PRODUCT_ROOT = path.join(REPO_ROOT, '产品');
const PLUGINS_ROOT = path.join(REPO_ROOT, '插件');
const GLOBAL_SKILLS = path.join(os.homedir(), '.trae-cn', 'skills');
const LAYERS = ['01-原型', '02-需求', '03-发版', '04-交付'];
const NON_VERSION_DIRS = new Set(['.trae', '_归档', '研究', '_retro', 'node_modules']);
const TOOL_ARTIFACTS = ['node_modules', 'package.json', 'package-lock.json', '.uploads', '.iga', '.trae-html-share-packages'];

const errors = [];
const warns = [];
const err = (m) => errors.push(m);
const warn = (m) => warns.push(m);

function listDirs(p) {
  return fs.readdirSync(p, { withFileTypes: true }).filter((d) => d.isDirectory()).map((d) => d.name);
}
function listFiles(p) {
  return fs.readdirSync(p, { withFileTypes: true }).filter((d) => d.isFile()).map((d) => d.name);
}
function exists(p) {
  return fs.existsSync(p);
}

// 1. 单源文件存在性（仓库内单源，干净 clone 必须全在）
const SINGLE_SOURCES = [
  [path.join(PRODUCT_ROOT, 'CONTEXT.md'), '产品/CONTEXT.md'],
  [path.join(PRODUCT_ROOT, 'DATA-CONTRACT.md'), '产品/DATA-CONTRACT.md'],
  [path.join(REPO_ROOT, '规范', '工作流程.md'), '规范/工作流程.md'],
];
for (const [file, label] of SINGLE_SOURCES) {
  if (!exists(file)) err(`单源文件缺失: ${label}`);
}

// 2. 版本目录命名 + 分层 + 工具残留
const versionDirs = listDirs(PRODUCT_ROOT).filter(
  (d) => !NON_VERSION_DIRS.has(d) && /^v\d+\.\d+\.\d+$/.test(d)
);
for (const d of listDirs(PRODUCT_ROOT)) {
  if (NON_VERSION_DIRS.has(d) || /^v\d+\.\d+\.\d+$/.test(d)) continue;
  warn(`目录未归类（应为 vX.Y.Z 或归入 _归档）: ${d}`);
}
for (const d of versionDirs) {
  const dir = path.join(PRODUCT_ROOT, d);
  for (const layer of LAYERS) {
    if (!exists(path.join(dir, layer))) err(`版本缺少固定分层（空层需保留 README 标未完成）: ${d}/${layer}`);
  }
  if (!exists(path.join(dir, '00-版本说明.md'))) warn(`版本缺少入口说明: ${d}/00-版本说明.md`);
  for (const layer of listDirs(dir)) {
    if (!LAYERS.includes(layer) && !TOOL_ARTIFACTS.includes(layer)) {
      warn(`版本目录存在未分层内容: ${d}/${layer}`);
    }
  }
  for (const f of listFiles(dir)) {
    if (f === '00-版本说明.md') continue;
    warn(`版本根目录不应直接放文件（应放入 02-需求 等分层）: ${d}/${f}`);
  }
  for (const art of TOOL_ARTIFACTS) {
    if (exists(path.join(dir, '01-原型', art))) warn(`原型目录含工具残留: ${d}/01-原型/${art}`);
    if (exists(path.join(dir, art))) warn(`版本目录含工具残留: ${d}/${art}`);
  }
}

// 3. 需求层文档命名 + 功能清单唯一性
for (const d of versionDirs) {
  const reqDir = path.join(PRODUCT_ROOT, d, '02-需求');
  if (!exists(reqDir)) {
    warn(`缺少需求层: ${d}/02-需求`);
    continue;
  }
  const files = listFiles(reqDir);
  const ver = d.replace(/^v/, '');
  const xlsx = files.filter((f) => /功能清单.*\.xlsx$/.test(f));
  if (xlsx.length > 1) err(`功能清单同义文件不唯一: ${d} -> ${xlsx.join(' | ')}`);
  for (const f of xlsx) {
    if (f !== '功能清单.xlsx') warn(`功能清单命名不规范（应为 功能清单.xlsx）: ${d}/02-需求/${f}`);
  }
  for (const f of files.filter((x) => /^产品需求文档PRD.*\.md$/.test(x))) {
    if (f !== '产品需求文档PRD.md') warn(`PRD 命名不规范（应为 产品需求文档PRD.md）: ${d}/02-需求/${f}`);
  }
}

// 4. 附录独立行（md 表格最后单元格出现「附录」）
function scanTables(file) {
  const text = fs.readFileSync(file, 'utf8');
  text.split(/\r?\n/).forEach((line, i) => {
    if (!line.trim().startsWith('|')) return;
    const cells = line.split('|').slice(1, -1).map((s) => s.trim());
    if (cells.length >= 2 && /附录/.test(cells[cells.length - 1]) && !/^附录/.test(cells[1] || '')) {
      warn(`附录疑似嵌入功能描述: ${path.relative(PRODUCT_ROOT, file)}:${i + 1}`);
    }
  });
}
for (const d of versionDirs) {
  for (const layer of LAYERS) {
    const dir = path.join(PRODUCT_ROOT, d, layer);
    if (!exists(dir)) continue;
    for (const f of listFiles(dir).filter((x) => x.endsWith('.md'))) scanTables(path.join(dir, f));
  }
}

// 5. 技能双份一致性（插件内 vs 全局）
const skillEntries = [];
if (exists(PLUGINS_ROOT)) {
  for (const p of listDirs(PLUGINS_ROOT)) {
    const skillsDir = path.join(PLUGINS_ROOT, p, '.trae', 'skills');
    if (!exists(skillsDir)) continue;
    for (const s of listDirs(skillsDir)) skillEntries.push([s, path.join(skillsDir, s, 'SKILL.md')]);
  }
}
for (const [s, a] of skillEntries) {
  const b = path.join(GLOBAL_SKILLS, s, 'SKILL.md');
  if (exists(a) && exists(b)) {
    if (fs.readFileSync(a, 'utf8') !== fs.readFileSync(b, 'utf8')) err(`技能双份不一致（需同步）: ${s}`);
  }
}

// 6. 文字卫生关键词（仅 WARN，人工裁决）
const HYGIENE_RE = /血泪教训|实测教训|已实际发生|曾被用户|已被用户|整轮返工|已废弃口径/;
const HYGIENE_SKIP_FILES = new Set(['发版公告.md', '版本取舍清单.md', '需求确认与影响范围.md']);
function walkMd(dir, out = []) {
  for (const d of fs.readdirSync(dir, { withFileTypes: true })) {
    if (d.name === 'node_modules' || d.name === '_归档' || d.name === '.git') continue;
    const p = path.join(dir, d.name);
    if (d.isDirectory()) walkMd(p, out);
    else if (d.name.endsWith('.md') && !HYGIENE_SKIP_FILES.has(d.name)) out.push(p);
  }
  return out;
}
for (const file of walkMd(PRODUCT_ROOT)) {
  fs.readFileSync(file, 'utf8').split(/\r?\n/).forEach((line, i) => {
    if (HYGIENE_RE.test(line)) {
      warn(`文字卫生：疑似改错过程叙述（按 规范/工作流程.md §6.6 判定）: ${path.relative(PRODUCT_ROOT, file)}:${i + 1}`);
    }
  });
}

// 7. 输出
const rel = (p) => p.replace(PRODUCT_ROOT + path.sep, '');
console.log(`\n=== check-docs @ ${rel(PRODUCT_ROOT)} ===`);
if (errors.length) errors.forEach((m) => console.log(`[ERROR] ${m}`));
if (warns.length) warns.forEach((m) => console.log(`[WARN ] ${m}`));
if (!errors.length && !warns.length) console.log('全部通过');
console.log(`\nERROR ${errors.length} / WARN ${warns.length}`);
process.exit(errors.length ? 1 : 0);
