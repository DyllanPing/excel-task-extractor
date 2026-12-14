/**
 * 设备页通用工具
 */

/**
 * 按当前时段返回问候语
 */
export function getRespects() {
  const hours = new Date().getHours();
  switch (true) {
    case hours >= 5 && hours < 8:
      return '早上好！';
    case hours >= 8 && hours < 11:
      return '上午好！';
    case hours >= 11 && hours < 13:
      return '中午好！';
    case hours >= 13 && hours < 18:
      return '下午好！';
    case (hours >= 18 && hours < 24) || hours < 5:
      return '晚上好！';
    default:
      return '';
  }
}

/**
 * 设备在线状态文案
 * @param {number|string} online
 */
export function formatOnlineText(online) {
  const map = {
    0: '离线',
    1: '在线',
    2: '未注册',
    4: '注册中',
  };
  return map[online] || '未知状态';
}

/**
 * 截断设备名称
 * @param {string} name
 * @param {number} max
 */
export function truncateName(name, max) {
  const text = name || '';
  return text.length > max ? `${text.slice(0, max)}...` : text;
}
