#!/usr/bin/env node
/* AI商企视界 · 数据契约校验
 *
 * 用法：
 *   node check-data-contract.js <prototype 目录> [--contract <DATA-CONTRACT.md>] [--strict] [--json]
 *
 * 规则：
 *   - 硬失败：页面 / 脚本中出现 DATA-CONTRACT「禁止字段清单（D3）」中的字段
 *   - 告警  ：出现「待确认（DX）」字段，或出现契约许可集之外的字段访问
 *             （加 --strict 时告警同样按失败处理）
 *
 * 无第三方依赖；只做静态文本扫描，不执行被检代码。
 */
"use strict";

var fs = require("fs");
var path = require("path");

var args = process.argv.slice(2);
var target = null;
var contractPath = null;
var strict = false;
var asJson = false;

for (var i = 0; i < args.length; i++) {
  var a = args[i];
  if (a === "--strict") strict = true;
  else if (a === "--json") asJson = true;
  else if (a === "--contract") contractPath = args[++i];
  else if (a === "-h" || a === "--help") { usage(); process.exit(0); }
  else if (!target) target = a;
  else { console.error("未知参数: " + a); usage(); process.exit(2); }
}

if (!target) { usage(); process.exit(2); }
target = path.resolve(target);

function usage() {
  console.error("用法: node check-data-contract.js <prototype 目录> [--contract <DATA-CONTRACT.md>] [--strict] [--json]");
}

function findUp(start, name, maxDepth) {
  var dir = start;
  for (var d = 0; d < (maxDepth || 6); d++) {
    var p = path.join(dir, name);
    if (fs.existsSync(p)) return p;
    var parent = path.dirname(dir);
    if (parent === dir) break;
    dir = parent;
  }
  return null;
}

if (!contractPath) contractPath = findUp(target, "DATA-CONTRACT.md", 6);
if (!contractPath || !fs.existsSync(contractPath)) {
  console.error("未找到 DATA-CONTRACT.md，请用 --contract 指定");
  process.exit(2);
}
contractPath = path.resolve(contractPath);

/* ---------------- 解析契约 ---------------- */
var md = fs.readFileSync(contractPath, "utf8");
var lines = md.split(/\r?\n/);
var sections = [];
var cur = { title: "__head__", body: [] };
sections.push(cur);
for (var li = 0; li < lines.length; li++) {
  var line = lines[li];
  var m = /^##\s+(.+?)\s*$/.exec(line);
  if (m) { cur = { title: m[1], body: [] }; sections.push(cur); }
  else cur.body.push(line);
}

function tokensOf(text) {
  var out = [], re = /`([A-Za-z_][A-Za-z0-9_]*)`/g, mm;
  while ((mm = re.exec(text))) out.push(mm[1]);
  return out;
}

var allowed = Object.create(null);
var forbidden = Object.create(null);
var pending = Object.create(null);
var hasForbiddenSection = false;

sections.forEach(function (s) {
  var isForbidden = /禁止字段|D3/.test(s.title);
  var isPending = /待确认|DX/.test(s.title);
  if (isForbidden) hasForbiddenSection = true;
  var toks = tokensOf(s.body.join("\n"));
  toks.forEach(function (t) {
    if (isForbidden) forbidden[t] = true;
    else if (isPending) pending[t] = true;
    else allowed[t] = true;
  });
});

if (!hasForbiddenSection) {
  console.error("DATA-CONTRACT.md 缺少「禁止字段清单（D3）」章节，无法校验");
  process.exit(2);
}

/* DX 章节里的编号 / 文件路径类 token 不当作字段 */
Object.keys(pending).forEach(function (t) {
  if (/^(DX|INV|R|FL)\d+$/i.test(t)) delete pending[t];
  if (/\./.test(t)) delete pending[t];
});
/* 同时出现在 D3 的以 D3 为准 */
Object.keys(pending).forEach(function (t) { if (forbidden[t]) delete pending[t]; });

/* ---------------- 收集待扫描文件 ---------------- */
var files = [];
function walk(dir) {
  fs.readdirSync(dir).forEach(function (name) {
    if (name === "node_modules" || name === ".git" || name === "images") return;
    var p = path.join(dir, name);
    var st = fs.statSync(p);
    if (st.isDirectory()) walk(p);
    else if (/\.(html|js)$/i.test(name)) files.push(p);
  });
}
walk(target);

var BUILTINS = ("length name value data index key item items list map filter forEach reduce sort slice splice " +
  "push pop shift unshift join concat split replace replaceAll repeat trim toLowerCase toUpperCase substring substr " +
  "indexOf lastIndexOf includes startsWith endsWith match test exec toString toFixed toLocaleString padStart padEnd " +
  "round floor ceil abs min max pow sqrt random log exp sin cos tan atan PI E LN2 LN10 " +
  "get set has delete add clear size keys values entries find findIndex some every flat flatMap " +
  "textContent innerHTML innerText className classList style dataset children childNodes parentNode parentElement " +
  "nextSibling previousSibling firstChild lastChild nodeType nodeValue tagName id title href src alt value checked " +
  "querySelector querySelectorAll getElementById getElementsByClassName getElementsByTagName appendChild removeChild " +
  "addEventListener removeEventListener preventDefault stopPropagation dispatchEvent setAttribute getAttribute " +
  "removeAttribute classList contains toggle focus blur click submit scrollTop scrollLeft scrollHeight clientHeight " +
  "offsetHeight offsetWidth offsetTop offsetLeft getBoundingClientRect getContext save restore translate rotate scale " +
  "beginPath moveTo lineTo arc closePath fill stroke fillRect clearRect fillText strokeText measureText " +
  "setLineDash createElement createElementNS createTextNode append prepend insertBefore replaceChild " +
  "requestAnimationFrame cancelAnimationFrame setTimeout clearTimeout setInterval clearInterval " +
  "then catch finally resolve reject " +
  "location history localStorage sessionStorage navigator screen document window console JSON Math Date Array Object " +
  "String Number Boolean RegExp Function Promise Map Set Symbol Error " +
  "currentTarget target type preventDefault key code which button deltaY clientX clientY pageX pageY " +
  "top left right bottom width height x y " +
  "getFullYear getMonth getDate getDay getHours getMinutes getSeconds getTime setDate setMonth setFullYear " +
  "reload assign open close alert confirm prompt print").split(/\s+/).reduce(function (o, k) { o[k] = 1; return o; }, Object.create(null));

/* ---------------- 扫描 ---------------- */
var violations = [];   // D3 命中（硬失败）
var pendingHits = [];  // DX 命中（告警 / strict 失败）
var unknownHits = [];  // 契约外字段访问（告警 / strict 失败）

function stripNoise(code) {
  var out = "", state = null, quote = "";
  for (var i = 0; i < code.length; i++) {
    var c = code[i], n = code[i + 1];
    if (state === "line") { if (c === "\n") { state = null; out += c; } else out += " "; continue; }
    if (state === "block") { if (c === "*" && n === "/") { state = null; out += "  "; i++; } else out += (c === "\n" ? c : " "); continue; }
    if (state === "str") {
      if (c === "\\") { out += "  "; i++; continue; }
      if (c === quote) { state = null; out += " "; continue; }
      out += (c === "\n" ? c : " ");
      continue;
    }
    if (c === "/" && n === "/") { state = "line"; out += "  "; i++; continue; }
    if (c === "/" && n === "*") { state = "block"; out += "  "; i++; continue; }
    if (c === "'" || c === "\"" || c === "`") { state = "str"; quote = c; out += " "; continue; }
    out += c;
  }
  return out;
}

function lineOf(text, idx) {
  var n = 1;
  for (var i = 0; i < idx; i++) if (text.charCodeAt(i) === 10) n++;
  return n;
}

function scanCode(code, file, offsetLine) {
  var clean = stripNoise(code);
  var re = /(^|[^A-Za-z0-9_$])\.([A-Za-z_$][A-Za-z0-9_$]*)/g, m;
  while ((m = re.exec(clean))) {
    var name = m[2];
    var at = m.index + m[0].length - name.length - 1;
    var ln = lineOf(code, at) + (offsetLine || 0);
    var after = clean.slice(re.lastIndex);
    var isCall = /^\s*\(/.test(after);
    if (BUILTINS[name] && (!forbidden[name] || isCall)) continue;
    if (forbidden[name]) violations.push({ file: file, line: ln, field: name, kind: "D3" });
    else if (pending[name]) pendingHits.push({ file: file, line: ln, field: name, kind: "DX" });
    else if (!allowed[name] && !BUILTINS[name]) unknownHits.push({ file: file, line: ln, field: name, kind: "unknown" });
  }
  /* 对象字面量中的 D3 键：{ enter: ... } */
  var kre = /(^|[^A-Za-z0-9_$.])([A-Za-z_$][A-Za-z0-9_$]*)\s*:/g;
  while ((m = kre.exec(clean))) {
    var kname = m[2];
    if (!forbidden[kname] && !pending[kname]) continue;
    var kat = m.index + m[0].indexOf(kname);
    var kln = lineOf(code, kat) + (offsetLine || 0);
    if (forbidden[kname]) violations.push({ file: file, line: kln, field: kname, kind: "D3(key)" });
    else pendingHits.push({ file: file, line: kln, field: kname, kind: "DX(key)" });
  }
}

files.forEach(function (f) {
  var raw = fs.readFileSync(f, "utf8");
  if (/\.js$/i.test(f)) {
    scanCode(raw, f, 0);
    return;
  }
  var re = /<script\b[^>]*>([\s\S]*?)<\/script>/gi, m;
  while ((m = re.exec(raw))) {
    var inner = m[1];
    var start = m.index + m[0].indexOf(inner);
    var offset = lineOf(raw, start) - 1;
    scanCode(inner, f, offset);
  }
});

/* ---------------- 输出 ---------------- */
var failed = violations.length > 0 || (strict && (pendingHits.length > 0 || unknownHits.length > 0));

function rel(p) { return path.relative(process.cwd(), p).replace(/\\/g, "/"); }

function group(list) {
  var map = Object.create(null);
  list.forEach(function (h) { (map[h.field] = map[h.field] || []).push(h); });
  return Object.keys(map).sort().map(function (k) { return { field: k, hits: map[k] }; });
}

if (asJson) {
  console.log(JSON.stringify({
    contract: rel(contractPath),
    target: rel(target),
    scannedFiles: files.length,
    failed: failed,
    d3: violations,
    dx: pendingHits,
    unknown: unknownHits
  }, null, 2));
} else {
  console.log("数据契约校验");
  console.log("  契约：" + rel(contractPath));
  console.log("  目标：" + rel(target) + "（扫描 " + files.length + " 个文件）");
  console.log("");

  if (violations.length) {
    console.log("✗ D3 禁止字段命中（硬失败）：");
    group(violations).forEach(function (g) {
      console.log("  - " + g.field + " × " + g.hits.length);
      g.hits.slice(0, 10).forEach(function (h) { console.log("      " + rel(h.file) + ":" + h.line); });
      if (g.hits.length > 10) console.log("      … 另有 " + (g.hits.length - 10) + " 处");
    });
    console.log("");
  } else {
    console.log("✓ 未出现 D3 禁止字段");
  }

  if (pendingHits.length) {
    console.log((strict ? "✗" : "⚠") + " DX 待确认字段命中（" + pendingHits.length + " 处）：");
    group(pendingHits).slice(0, 20).forEach(function (g) {
      var h = g.hits[0];
      console.log("  - " + g.field + " × " + g.hits.length + "（首处 " + rel(h.file) + ":" + h.line + "）");
    });
    console.log("");
  }

  if (unknownHits.length) {
    console.log((strict ? "✗" : "⚠") + " 契约许可集之外的字段访问（" + unknownHits.length + " 处）：");
    group(unknownHits).slice(0, 30).forEach(function (g) {
      var h = g.hits[0];
      console.log("  - " + g.field + " × " + g.hits.length + "（首处 " + rel(h.file) + ":" + h.line + "）");
    });
    if (group(unknownHits).length > 30) console.log("  … 其余省略");
    console.log("");
  }

  console.log(failed ? "结果：不合格" + (strict ? "（strict）" : "") : "结果：通过");
}

process.exit(failed ? 1 : 0);
