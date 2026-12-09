import { formatDate, parseDate } from "./utils";

const STORAGE_KEY = "bizvision:report-filters";
const STORE_LIST_KEY = "bizvision:report-stores";

const DEFAULTS = {
  storeId: "",
  storeAId: "",
  storeBId: "",
  endDate: "",
  range: "31d",
  year: "",
};

function read() {
  try {
    const raw = window.sessionStorage.getItem(STORAGE_KEY);
    if (!raw) return { ...DEFAULTS };
    const parsed = JSON.parse(raw);
    return { ...DEFAULTS, ...(parsed && typeof parsed === "object" ? parsed : {}) };
  } catch (e) {
    return { ...DEFAULTS };
  }
}

let cache = read();

function persist() {
  try {
    window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(cache));
  } catch (e) {
    // 忽略隐私模式下 sessionStorage 不可用的场景
  }
}

/**
 * 读取报表筛选缓存（门店、日期、对比条件）
 */
export function getReportFilters() {
  return { ...cache };
}

/**
 * 写入报表筛选缓存，切换报表页面后自动继承
 */
export function saveReportFilters(patch) {
  if (!patch) return;
  cache = { ...cache, ...patch };
  persist();
}

/**
 * 按周期单位归一化日期，解决日/周/月/年切换时锚点不一致的问题。
 * 周取周一，月取 1 号，年取 1 月 1 日。
 */
export function normalizeReportDate(date, unit) {
  const value = parseDate(date || formatDate(new Date()));
  if (unit === "week") {
    const weekday = value.getDay() || 7;
    value.setDate(value.getDate() - weekday + 1);
  } else if (unit === "month") {
    value.setDate(1);
  } else if (unit === "year") {
    value.setMonth(0, 1);
  }
  return formatDate(value);
}

/**
 * 解析进入某个周期页面时应展示的日期：
 * 优先沿用最近一次选择的日期锚点，再按当前周期单位归一化。
 */
export function resolveReportDate(unit) {
  return normalizeReportDate(cache.date || formatDate(new Date()), unit);
}

/**
 * 记录最近一次选择的日期锚点（保留原始粒度，跨周期返回时不丢失具体日期）
 */
export function rememberReportDate(date) {
  if (!date) return;
  cache = { ...cache, date };
  persist();
}

/**
 * 校验缓存门店是否仍在当前账号可选门店内，失效时回退到默认门店
 */
export function pickAvailableStore(cachedId, list, fallbackIndex = 0) {
  const stores = Array.isArray(list) ? list : [];
  if (cachedId && stores.some((item) => item.id === cachedId)) return cachedId;
  const fallback = stores[fallbackIndex] || stores[0];
  return fallback ? fallback.id : "";
}

let storeList = null;

/**
 * 读取上一次拉取到的门店下拉列表，用于页面切换时立即回显选中门店
 */
export function getCachedStoreList() {
  if (storeList) return storeList;
  try {
    const raw = window.sessionStorage.getItem(STORE_LIST_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    storeList = Array.isArray(parsed) ? parsed : [];
  } catch (e) {
    storeList = [];
  }
  return storeList;
}

/**
 * 缓存门店下拉列表
 */
export function setCachedStoreList(list) {
  storeList = Array.isArray(list) ? list : [];
  try {
    window.sessionStorage.setItem(STORE_LIST_KEY, JSON.stringify(storeList));
  } catch (e) {
    // 忽略隐私模式下 sessionStorage 不可用的场景
  }
}

