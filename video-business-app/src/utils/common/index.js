/**
 * 工具函数
 */

/**
 * 日期格式化
 * @param {Date | number | string} time 时间，如果未传，或者为假，则默认为当前时间
 * @param {string} pattern 格式化字符串，如果未传，或者为假，则默认为 yyyy-MM-dd HH:mm:ss
 * @returns 返回time时间下，相应pattern的字符串
 */
export function formatTime(time = new Date(), pattern = "yyyy-MM-dd HH:mm:ss") {
  // 兼容苹果系统，苹果系统对new Date('xxxx-xx-xx xx:xx:xx')报错
  if (typeof time === "string") time = time.replace(/-/g, "/");
  // 处理时间参数
  const dateTime = new Date(time || new Date());
  // 格式字符串
  const format = pattern || "yyyy-MM-dd HH:mm:ss";
  /**
   * 获取补0后的字符串
   * @param {number} arg 数字参数
   * @returns 返回存在真值，且最大长度为2，不足补0的字符串
   */
  const padStart = (arg) => {
    return String(arg).padStart(2, "0");
  };
  // 格式化内容
  const formatObj = {
    // 年
    yyyy: dateTime.getFullYear(),
    // 月
    MM: padStart(dateTime.getMonth() + 1),
    M: dateTime.getMonth() + 1,
    // 周
    WW: padStart(dateTime.getDay()),
    W: dateTime.getDay(),
    // 中文周
    w: ["日", "一", "二", "三", "四", "五", "六"][dateTime.getDay()],
    // 日
    dd: padStart(dateTime.getDate()),
    d: dateTime.getDate(),
    // 小时 24小时制
    HH: padStart(dateTime.getHours()),
    H: dateTime.getHours(),
    // 分钟
    mm: padStart(dateTime.getMinutes()),
    m: dateTime.getMinutes(),
    // 秒
    ss: padStart(dateTime.getSeconds()),
    s: dateTime.getSeconds(),
  };
  const keys = Object.keys(formatObj).join("|");
  return format.replace(new RegExp(keys, "g"), (result) => {
    return formatObj[result];
  });
}

/**
 * 深复制函数
 * @param {any} arg 需要克隆的参数
 * @returns {any} 返回克隆之后的变量
 */
export function deepClone(arg) {
  // null undefined '' false 0 NaN 和 排除非引用数据类型
  if (!arg || !(arg instanceof Object)) return arg;
  // 数组
  else if (Array.isArray(arg)) {
    return arg.map((_) => deepClone(_));
  }
  // Date
  else if (arg instanceof Date) {
    return new Date(arg);
  }
  // 特殊对象的处理 RegExp、DOM Node 等，用到了再补充
  // 普通对象
  else {
    return Object.keys(arg).reduce((pre, cur) => {
      pre[cur] = deepClone(arg[cur]);
      return pre;
    }, {});
  }
}

/**
 * 脱敏手机号
 * @param {string} phone 手机号
 */
export function maskPhone(phone) {
  return phone.replace(/(\d{3})\d{4}(\d{4})/, "$1****$2");
}

/**
 * 巡店 sessionId：正整数 Long 的十进制字符串
 * @returns {string}
 */
export function createInspectionSessionId() {
  const parts = new Uint32Array(2);
  let id;

  do {
    crypto.getRandomValues(parts);
    id = (BigInt(parts[0] & 0x7fffffff) << 32n) | BigInt(parts[1]);
  } while (id === 0n);

  return id.toString();
}

function operateRefresh(option) {
  // #ifdef APP-PLUS
  const pages = getCurrentPages();
  const page = pages[pages.length - 1];
  const currentWebview = page.$getAppWebview();
  currentWebview.setStyle({
    pullToRefresh: {
      ...option,
    },
  });
  // #endif
}

/**
 * 关闭下拉刷新
 */
export function closeRefresh() {
  operateRefresh({ support: false });
}

/**
 * 打开下拉刷新
 */
export function openRefresh() {
  operateRefresh({ support: true });
}

/**
 * 防抖函数
 * @param {Function} fn 需要防抖的函数
 * @param {number} wait 延迟时间（毫秒）
 * @returns {Function} 防抖后的函数
 */
export function debounce(fn, wait) {
  const delay = wait || 500;
  let timer = null;

  return function (...args) {
    const context = this;

    if (timer) {
      clearTimeout(timer);
    }

    timer = setTimeout(() => {
      timer = null;
      fn.apply(context, args);
    }, delay);
  };
}
