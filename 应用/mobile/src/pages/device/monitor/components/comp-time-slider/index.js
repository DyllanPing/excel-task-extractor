import { formatTime } from "@/utils/common";

/**
 * 返回24小时内时间数组，默认30分钟分隔
 * @param startDate 开始时间
 * @param endDate 结束时间
 * @param space 时间间隔
 */
export function getDateArray(startDate, endDate, space = 30) {
  // 判断结束时间是否存在
  if (!endDate) {
    endDate = new Date();
  }
  // 判断开始时间是否存在
  if (!startDate) {
    startDate = new Date(new Date().getTime() - 60 * 60 * 1000);
  }
  // 判断时间间隔是否存在
  space = space * 60 * 1000;
  // 开始时间时间戳
  let endTime = endDate.getTime();
  // 结束时间时间戳
  let startTime = startDate.getTime();
  // 时间间隔
  let mod = endTime - startTime;
  if (mod <= space) {
    return;
  }
  // 时间数组
  let dateArray = [];
  // 循环新增时间点
  while (mod >= space) {
    let d = new Date();
    d.setTime(startTime + space);
    let newD = formatTime(d, "HH:mm");
    dateArray.push(newD);
    mod = mod - space;
    startTime = startTime + space;
  }
  // 新增结束时间
  let newEnd = formatTime(endDate, "HH:mm");
  dateArray.push(newEnd);
  // 返回时间数组并排序
  return dateArray.sort(function (a, b) {
    return Date.parse(a) - Date.parse(b);
  });
}
/**
 * 生成时间数组
 * @param n 时间数组长度
 * @param m 时间间隔
 * @returns 时间数组
 */
export function generateTimes(n, m) {
  const times = [];
  for (let i = 0; i < n; i++) {
      const totalMinutes = i * m;
      // 处理负数分钟情况（时间倒流）
      const normalizedMinutes = ((totalMinutes % 1440) + 1440) % 1440;
      const hours = Math.floor(normalizedMinutes / 60) % 24;
      const minutes = normalizedMinutes % 60;
      // 格式化为 HH:MM
      const timeStr = `${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}`;
      times.push(timeStr);
  }
  return times;
}


/**
 * 秒格式化为 {时:分:秒} 格式
 * @param startTime 开始时间
 * @param seconds 秒数
 */
export function secondToDate(startTime, seconds) {
  // 开始时间时间戳
  const startTimeStamp = new Date(startTime).getTime();
  // 当前时间时间戳
  const currentTimeStamp = startTimeStamp + Math.floor(seconds * 1000);
  // 当前时间
  const currentTime = new Date(currentTimeStamp);
  // 当前时间格式化
  return formatTime(currentTime, "yyyy-MM-dd HH:mm:ss");
}


/**
 * 当前时间距离 00:00:00 的分钟数 
 * @param replayDate 回放日期
 * @param currentTime 当前时间
 * @returns {exact: 精确分钟数, floor: 向下取整分钟数, ceil: 向上取整分钟数}
 */
export function getMinutesWithRoundings( replayDate ,currentTime) {
  console.log("replayDate, currentTime" , replayDate, currentTime);

  // 开始时间时间
  let date = new Date(currentTime);
  const currentMidnight = new Date(replayDate);
  currentMidnight.setHours(0, 0, 0, 0);
  const nextMidnight = new Date(replayDate);
  nextMidnight.setHours(23, 59, 59, 999);


  if(date > nextMidnight) {
    date = nextMidnight;
  }

  if(date < currentMidnight) {
    date = currentMidnight;
  }

  const diffMs = date - currentMidnight;
  const diffMinutes = diffMs / 60000;
  return {
    exact: diffMinutes,
    floor: Math.floor(diffMinutes),
    ceil: Math.ceil(diffMinutes),
  };
}

/**
 * 时间转刻度位置
 * @param startTime 开始时间
 * @param currentTime 当前时间
 * @param max 最大值
 * @param totalDuration 总时长
 */
export function dateToGrid(startTime, currentTime, max, totalDuration) {
  // 开始时间时间戳
  const startTimeStamp = new Date(startTime).getTime();
  // 当前时间时间戳
  const currentTimeStamp = new Date(currentTime).getTime();
  // 时间间隔
  const interval = (currentTimeStamp - startTimeStamp) / 1000;
  return (interval / totalDuration) * max;
}

/**
 * 比较两个时间大小
 * @param beforeTime 时间
 * @param afterTime 时间
 */
export function compareTime(beforeTime, afterTime) {
  return beforeTime > afterTime;
}

/**
 * 时间向下取整,例子：2024-08-01 00:05:45 => 2024-08-01 00:00:00
 * @param dateTimeString
 * @returns {string}
 */
export function truncateTimeToHour(dateTimeString) {
  // 将日期时间字符串转换为Date对象
  const date = new Date(dateTimeString);
  // 将新的Date对象转换回日期时间字符串
  return formatTime(date, "yyyy-MM-dd HH:00:00");
}

/**
 * 时间向上取整，例子：2024-08-01 00:05:42 => 2024-08-01 01:00:00
 * @param dateTimeString
 * @returns {string}
 */
export function roundTimeToNextHour(dateTimeString) {
  // 将日期时间字符串转换为Date对象
  const date = new Date(dateTimeString);
  // 如果是，则增加一天，因为我们要跳到下一个小时的第一天
  date.setHours(date.getHours() + 1);
  // 确保日期没有溢出到下一天
  date.setDate(date.getDate());
  // 将新的Date对象转换回日期时间字符串
  return formatTime(date, "yyyy-MM-dd HH:00:00");
}

/**
 * 拖拽时间（单位：秒）
 * @param startTime 开始时间
 * @param currentTime 当前时间
 */
export function dropTime(startTime, currentTime) {
  const startTimeStamp = new Date(startTime).getTime();
  const currentTimeStamp = new Date(currentTime).getTime();
  return (currentTimeStamp - startTimeStamp) / 1000;
}

/**
 * 秒转换为时间（单位：秒）
 * @param seconds 开始时间
 */
export function formatSeconds(seconds) {
  // 创建一个当天的 0 点时间
  const date = new Date();
  date.setHours(0, 0, 0, 0);

  // 在当天 0 点基础上加上秒数
  date.setSeconds(seconds);

  // 格式化输出时分秒
  const h = String(date.getHours()).padStart(2, '0');
  const m = String(date.getMinutes()).padStart(2, '0');
  const s = String(date.getSeconds()).padStart(2, '0');

  return `${h}:${m}:${s}`;
}


/**
 * 将时间约束在回放当天 00:00:00 ~ 24:00:00 范围内
 * @param dateTime 时间字符串 "YYYY-MM-DD HH:mm:ss"
 * @param replayDate 回放日期 "YYYY-MM-DD"
 * @returns 时分秒字符串
 */
export function clampTimeToDay(dateTime, replayDate) {
  const timePart = dateTime ? dateTime.split(' ')[1] : '';
  if (!dateTime || !replayDate) {
    return timePart;
  }
  const dayStart = new Date(`${replayDate} 00:00:00`).getTime();
  const dayEnd = new Date(`${replayDate} 00:00:00`);
  dayEnd.setDate(dayEnd.getDate() + 1); // 24:00:00 等于次日 00:00:00
  const target = new Date(dateTime).getTime();
  if (target <= dayStart) {
    return '00:00:00';
  }
  if (target >= dayEnd.getTime()) {
    return '24:00:00';
  }
  return timePart;
}