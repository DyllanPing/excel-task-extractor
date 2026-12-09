#!/usr/bin/env node
/**
 * check-memory.js — 全局记忆资产校验
 * 覆盖：重复 project_memory / 孤儿目录 / 超期目录 / 明文密码 / 索引覆盖
 * 用法：node 产品/.trae/scripts/check-memory.js [--days=60]
 * 退出码：0 = 无 ERROR；1 = 存在 ERROR
 */
const fs = require('fs');
const path = require('path');
const os = require('os');
const crypto = require('crypto');

const MEM_ROOT = path.join(os.homedir(), '.trae-cn', 'memory');
const PROJECTS = path.join(MEM_ROOT, 'projects');
const USER_PROFILE = path.join(MEM_ROOT, 'user_profile.md');
const INDEX_FILE = path.join(MEM_ROOT, 'MEMORY.md');
const STALE_DAYS = Number(
  (process.argv.find((a) => a.startsWith('--days=')) || '--days=60').split('=')[1]
);

const errors = [];
const warns = [];
const err = (m) => errors.push(m);
const warn = (m) => warns.push(m);

function walkFiles(dir) {
  const out = [];
  const stack = [dir];
  while (stack.length) {
    const cur = stack.pop();
    let entries;
    try {
      entries = fs.readdirSync(cur, { withFileTypes: true });
    } catch (e) {
      continue;
    }
    for (const ent of entries) {
      const p = path.join(cur, ent.name);
      if (ent.isDirectory()) stack.push(p);
      else if (ent.isFile()) out.push(p);
    }
  }
  return out;
}

function md5(file) {
  return crypto.createHash('md5').update(fs.readFileSync(file)).digest('hex');
}

if (!fs.existsSync(PROJECTS)) {
  console.log(`[ERROR] 记忆项目目录不存在: ${PROJECTS}`);
  process.exit(1);
}

const dirs = fs
  .readdirSync(PROJECTS, { withFileTypes: true })
  .filter((d) => d.isDirectory())
  .map((d) => d.name);

const pmHashes = new Map();
const indexText = fs.existsSync(INDEX_FILE) ? fs.readFileSync(INDEX_FILE, 'utf8') : '';
let totalFiles = 0;
let totalBytes = 0;
let pmCount = 0;
const now = Date.now();

for (const name of dirs) {
  const dir = path.join(PROJECTS, name);
  const files = walkFiles(dir);
  totalFiles += files.length;

  let latest = 0;
  let pm = null;
  let hasTopics = false;
  for (const f of files) {
    try {
      const st = fs.statSync(f);
      totalBytes += st.size;
      if (st.mtimeMs > latest) latest = st.mtimeMs;
    } catch (e) {
      // 忽略无法读取的文件
    }
    const base = path.basename(f);
    if (base === 'project_memory.md') pm = f;
    if (base === 'topics.md') hasTopics = true;
  }

  // 1. 孤儿目录
  if (!pm && !hasTopics) warn(`孤儿目录（无 project_memory 且无 topics）: ${name}`);

  // 2. 重复 project_memory
  if (pm) {
    pmCount++;
    const h = md5(pm);
    if (!pmHashes.has(h)) pmHashes.set(h, []);
    pmHashes.get(h).push(name);
  }

  // 3. 超期目录
  if (latest && now - latest > STALE_DAYS * 86400000) {
    const d = new Date(latest).toISOString().slice(0, 10);
    warn(`超过 ${STALE_DAYS} 天未更新: ${name} (${d})`);
  }

  // 4. 索引覆盖
  if (indexText && !indexText.includes(name)) warn(`MEMORY.md 未收录: ${name}`);
}

for (const [h, names] of pmHashes) {
  if (names.length > 1) err(`重复 project_memory（字节相同）: ${names.join(' | ')} (${h.slice(0, 8)})`);
}

// 5. 明文密码扫描（只扫活跃记忆，不扫 .archive）
const PWD_RE = /(密码|password|passwd|pwd)\s*[:：=]\s*([^\s，。；;]{4,})/gi;
function scanPasswords(file) {
  let text;
  try {
    text = fs.readFileSync(file, 'utf8');
  } catch (e) {
    return;
  }
  text.split(/\r?\n/).forEach((line, i) => {
    PWD_RE.lastIndex = 0;
    let m;
    while ((m = PWD_RE.exec(line))) {
      const value = m[2];
      if (/待确认|见|无|空|xxx|\*{3}/i.test(value)) continue;
      err(`疑似明文密码: ${path.relative(MEM_ROOT, file)}:${i + 1}`);
    }
  });
}
if (fs.existsSync(USER_PROFILE)) scanPasswords(USER_PROFILE);
for (const name of dirs) {
  for (const f of walkFiles(path.join(PROJECTS, name))) {
    if (/\.(md|jsonl|json)$/i.test(f)) scanPasswords(f);
  }
}

// 6. 索引文件存在性
if (!fs.existsSync(INDEX_FILE)) warn(`索引文件缺失: MEMORY.md`);

// 7. 输出
console.log(`\n=== check-memory @ ${MEM_ROOT} ===`);
if (errors.length) errors.forEach((m) => console.log(`[ERROR] ${m}`));
if (warns.length) warns.forEach((m) => console.log(`[WARN ] ${m}`));
if (!errors.length && !warns.length) console.log('全部通过');
console.log(
  `\n统计：${dirs.length} 个目录 / ${pmCount} 份 PM / ${totalFiles} 个文件 / ${(
    totalBytes / 1024
  ).toFixed(1)}KB`
);
console.log(`\nERROR ${errors.length} / WARN ${warns.length}`);
process.exit(errors.length ? 1 : 0);
