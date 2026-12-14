/**
 * 经营报表公共格式化与常量。
 *
 * 口径：后端无数据返回 null，前端统一渲染「—」；不得用 0 冒充。
 */

export const PERIOD_LABEL = {
  day: "日报表",
  week: "周报表",
  month: "月报表",
  year: "年报表",
};

export const PERIOD_NOTE = {
  day: "按小时统计",
  week: "按天统计 · 周一为一周第一天",
  month: "按天统计",
  year: "按月统计",
};

/** 数字格式化：null → 「—」，整数千分位，小数保留 1 位 */
export function fmtNum(value) {
  if (value === null || value === undefined || value === "") return "—";
  const num = Number(value);
  if (!isFinite(num)) return String(value);
  return Number.isInteger(num) ? num.toLocaleString("en-US") : num.toFixed(1);
}

/** 百分比格式化：null → 「—」，默认带正负号 */
export function fmtPct(value, withSign = true) {
  if (value === null || value === undefined || value === "") return "—";
  const num = Number(value);
  if (!isFinite(num)) return "—";
  return `${withSign && num > 0 ? "+" : ""}${num.toFixed(1)}%`;
}

/** 带符号整数：先取符号再拼数值，禁止出现「+-2」 */
export function fmtSigned(value) {
  if (value === null || value === undefined || value === "") return "—";
  const num = Number(value);
  if (!isFinite(num)) return "—";
  return num > 0 ? `+${num}` : String(num);
}

/** 差值文案：+12 / -3 / 0 */
export function fmtDiff(value, unit = "") {
  if (value === null || value === undefined || value === "") return "—";
  const num = Number(value);
  if (!isFinite(num)) return "—";
  const text = num > 0 ? `+${num}` : String(num);
  return unit ? `${text} ${unit}` : text;
}

/** 后端分析等级 → 标签色 */
export function levelTagClass(level) {
  const map = {
    good: "teal",
    ok: "blue",
    warn: "orange",
    bad: "alert",
    info: "blue",
  };
  return map[level] || "blue";
}

/** 评分等级 → 标签色（高分为好） */
export function scoreTagClass(levelName) {
  if (!levelName) return "blue";
  if (levelName.indexOf("优秀") >= 0 || levelName.indexOf("良好") >= 0) return "teal";
  if (levelName.indexOf("偏弱") >= 0) return "orange";
  return "blue";
}

/** 数值趋势色：正为绿、负为红、零/空为灰 */
export function trendClass(value) {
  if (value === null || value === undefined || value === "") return "flat";
  const num = Number(value);
  if (!isFinite(num) || num === 0) return "flat";
  return num > 0 ? "up" : "down";
}

/** 格式化日期 yyyy-MM-dd */
export function formatDate(date) {
  const y = date.getFullYear();
  const m = `${date.getMonth() + 1}`.padStart(2, "0");
  const d = `${date.getDate()}`.padStart(2, "0");
  return `${y}-${m}-${d}`;
}

/** 解析 yyyy-MM-dd 为本地日期（避免 UTC 偏移） */
export function parseDate(text) {
  if (!text) return new Date();
  const parts = String(text).split("-").map(Number);
  return new Date(parts[0], (parts[1] || 1) - 1, parts[2] || 1);
}

/** 按周期偏移锚点日期 */
export function shiftDate(dateText, period, step) {
  const date = parseDate(dateText);
  if (period === "week") {
    date.setDate(date.getDate() + 7 * step);
  } else if (period === "month") {
    date.setDate(1);
    date.setMonth(date.getMonth() + step);
  } else if (period === "year") {
    date.setDate(1);
    date.setFullYear(date.getFullYear() + step);
  } else {
    date.setDate(date.getDate() + step);
  }
  return formatDate(date);
}

/** 小时坐标轴文案 */
export function hourLabels() {
  return Array.from({ length: 24 }, (_, i) => `${i}:00`);
}
