#!/usr/bin/env node
/**
 * check-status.js — 版本状态单源校验（禁止状态复述）
 * 规则：版本状态只允许写在 vX.Y.Z/00-版本说明.md，其它文件一律只引用、不复述。
 * 允许存在的状态词（更宽松的历史叙述）不在本脚本范围，本脚本只拦下面这些「版本状态复述词」。
 * 用法：node 规范/门禁脚本/check-status.js
 * 退出码：0 = 无复述；1 = 存在复述
 */
const fs = require('fs');
const path = require('path');

const PRODUCT_ROOT = path.join(path.resolve(__dirname, '..', '..'), '产品');

// 版本状态复述词：只有这些词会被判为「复述版本状态」
// 注意：刻意不含「评审通过 / 测试中」——它们在 SKILL 正文与里程碑表格（如「DDL 评审通过」）中大量合法出现，会误报。
const STATUS_WORDS = ['已上线', '未上线', '开发中', '未开始', '设计阶段', '测试中'];

// 豁免：状态单源文件本身、以及不属于版本状态叙述的目录
// 说明：调研/ 是需求输入的取证材料，文中「未上线」等词描述的是某个模块/功能，不是版本状态
const SKIP_DIRS = new Set(['_归档', '_retro', '调研', 'node_modules', '.git', '.trae', '研究']);
const SKIP_FILES = new Set(['00-版本说明.md']);

function walk(dir, out = []) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    if (e.name.startsWith('.') && e.name !== '.trae') continue;
    const full = path.join(dir, e.name);
    if (e.isDirectory()) {
      if (!SKIP_DIRS.has(e.name)) walk(full, out);
    } else if (e.name.endsWith('.md') && !SKIP_FILES.has(e.name)) {
      out.push(full);
    }
  }
  return out;
}

const re = new RegExp(STATUS_WORDS.join('|'));
const files = walk(PRODUCT_ROOT);
const hits = [];

for (const f of files) {
  const rel = path.relative(PRODUCT_ROOT, f);
  fs.readFileSync(f, 'utf8').split(/\r?\n/).forEach((line, i) => {
    const m = line.match(re);
    if (m) hits.push(`${rel}:${i + 1} 复述状态「${m[0]}」→ ${line.trim().slice(0, 80)}`);
  });
}

console.log(`\n=== check-status @ ${PRODUCT_ROOT} ===`);
if (!hits.length) {
  console.log('全部通过：未发现状态复述（状态只写在 00-版本说明.md）');
} else {
  hits.forEach((h) => console.log(`[FAIL ] ${h}`));
}
console.log(`\n状态复述 ${hits.length} 处`);
process.exit(hits.length ? 1 : 0);
