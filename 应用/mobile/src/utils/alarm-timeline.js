import { resolveAlgorithmName } from "@/utils/alarm-algorithm-color";

export const ALGORITHM_SHORT_NAME_MAP = {
  人员聚集预警: "人员聚集",
  岗位值守监测: "岗位值守",
  后厨着装规范检测: "后厨着装",
  垃圾处理规范监测: "垃圾处理",
  未戴口罩识别: "未戴口罩",
  违规吸烟检测: "违规吸烟",
  安全通道监管: "安全通道",
  消防器材识别: "消防器材",
  重点区域防护: "重点区域",
  厨师帽检测: "厨师帽",
  打电话识别: "打电话",
};

/**
 * 接口无数据时的告警时间轴 mock 数据
 */
export function getMockAlarmTimelineList(replayDate) {
  return [
    {
      id: "mock-1000",
      algorithmId: 22,
      algorithmName: "人流统计",
      alarmTime: `${replayDate} 03:20:00`,
      imageUrl: "/static/images/device/monitor/icon_picture.jpg",
    },
    {
      id: "mock-1001",
      algorithmId: 3,
      algorithmName: "人员聚集预警",
      alarmTime: `${replayDate} 09:15:30`,
      imageUrl: "/static/images/device/monitor/icon_picture.jpg",
    },
    {
      id: "mock-1002",
      algorithmId: 1,
      algorithmName: "烟火识别",
      alarmTime: `${replayDate} 11:42:00`,
      imageUrl: "/static/images/device/monitor/icon_picture.jpg",
    },
    {
      id: "mock-1003",
      algorithmId: 9,
      algorithmName: "未戴口罩识别",
      alarmTime: `${replayDate} 14:08:15`,
      imageUrl: "/static/images/device/monitor/icon_picture.jpg",
    },
    {
      id: "mock-1004",
      algorithmId: 23,
      algorithmName: "厨师帽检测",
      alarmTime: `${replayDate} 16:55:40`,
      imageUrl: "/static/images/device/monitor/icon_picture.jpg",
    },
  ];
}

/**
 * 获取录像文件时间范围展示文本
 */
export function getRecordTimeRange(startTime, endTime) {
  return startTime.split(" ")[1] + "-" + endTime.split(" ")[1];
}

/**
 * 获取录像文件时长
 */
export function getRecordDuration(startTime, endTime) {
  const startTimeStamp = new Date(startTime).getTime();
  const endTimeStamp = new Date(endTime).getTime();
  return formatRecordSeconds((endTimeStamp - startTimeStamp) / 1000);
}

/**
 * 根据秒数格式化为 HH:mm:ss
 */
export function formatRecordSeconds(value) {
  const hours = Math.floor(value / 3600);
  const minutes = Math.floor((value % 3600) / 60);
  const seconds = Math.floor(value % 60);
  return [hours, minutes, seconds]
    .map((item) => item.toString().padStart(2, "0"))
    .join(":");
}

/**
 * 获取告警标题
 */
export function getAlarmTitle(item) {
  return item.algorithmName || item.alarmTitle || item.deviceName || "告警记录";
}

/**
 * 获取告警副信息
 */
export function getAlarmSubInfo(item) {
  const parts = [];
  if (item.startTime && item.endTime) {
    parts.push(getRecordTimeRange(item.startTime, item.endTime));
  } else if (item.alarmTime) {
    const timeText = item.alarmTime.includes(" ")
      ? item.alarmTime.split(" ")[1]
      : item.alarmTime;
    parts.push(timeText);
  }
  const peopleCount = item.peopleNum ?? item.peopleCount ?? item.count;
  if (peopleCount !== undefined && peopleCount !== null && peopleCount !== "") {
    parts.push(`人数：${peopleCount}人`);
  }
  return parts.join(" ");
}

/**
 * 获取算法简称（用于右侧标签）
 */
export function getAlgorithmShortName(item) {
  const name = resolveAlgorithmName(item.algorithmId, item.algorithmName);
  if (!name) return "告警";
  if (ALGORITHM_SHORT_NAME_MAP[name]) {
    return ALGORITHM_SHORT_NAME_MAP[name];
  }
  return name;
}
