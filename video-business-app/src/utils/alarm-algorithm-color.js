/** 算法 ID 与名称映射 */
export const ALGORITHM_ID_NAME_MAP = {
  1: "烟火识别",
  3: "人员聚集预警",
  4: "岗位值守监测",
  5: "抽烟检测",
  6: "后厨着装规范检测",
  7: "老鼠识别",
  8: "垃圾处理规范监测",
  9: "未戴口罩识别",
  17: "违规吸烟检测",
  18: "安全通道监管",
  19: "消防器材识别",
  20: "玩手机检测",
  21: "重点区域防护",
  22: "人流统计",
  23: "厨师帽检测",
  24: "打电话识别",
};

/** 告警算法类型与颜色映射 */
export const ALGORITHM_COLOR_MAP = {
  烟火识别: "#FF8000",
  人员聚集预警: "#FFCC00",
  岗位值守监测: "#FFFF00",
  抽烟检测: "#CCFF00",
  后厨着装规范检测: "#00FF00",
  老鼠识别: "#00FFCC",
  垃圾处理规范监测: "#00FFFF",
  未戴口罩识别: "#0000FF",
  违规吸烟检测: "#996600",
  安全通道监管: "#8000FF",
  消防器材识别: "#FF00FF",
  玩手机检测: "#FF0080",
  重点区域防护: "#FF0040",
  人流统计: "#0080FF",
  厨师帽检测: "#FF0000",
  打电话识别: "#800000",
};

const SORTED_ALGORITHM_KEYS = Object.keys(ALGORITHM_COLOR_MAP).sort(
  (a, b) => b.length - a.length
);

const DEFAULT_COLOR = "#0080FF";

/** 图例默认最多同时激活数量 */
export const MAX_ACTIVE_LEGEND_COUNT = 5;

/** 未激活图例颜色 */
export const LEGEND_INACTIVE_COLOR = "#CCCCCC";

/**
 * 从告警记录中提取算法 ID
 */
export function getAlarmAlgorithmId(item) {
  if (!item) return null;
  const id = Number(item.algorithmId ?? item.algorithmTypeId ?? item.algorithmType);
  return id || null;
}

/**
 * 解析算法名称（优先使用 ID 映射）
 */
export function resolveAlgorithmName(algorithmId, algorithmName) {
  const id = Number(algorithmId);
  if (ALGORITHM_ID_NAME_MAP[id]) {
    return ALGORITHM_ID_NAME_MAP[id];
  }
  return algorithmName || "";
}

/**
 * 根据算法 ID / 名称获取对应颜色
 */
export function getAlgorithmColor(algorithmId, algorithmName) {
  const name = resolveAlgorithmName(algorithmId, algorithmName);
  if (!name) return DEFAULT_COLOR;
  if (ALGORITHM_COLOR_MAP[name]) return ALGORITHM_COLOR_MAP[name];
  const matched = SORTED_ALGORITHM_KEYS.find((key) => name.includes(key));
  return matched ? ALGORITHM_COLOR_MAP[matched] : DEFAULT_COLOR;
}

/**
 * 获取告警标签样式（浅色背景 + 文字色）
 */
export function getAlgorithmTagStyle(algorithmId, algorithmName) {
  const color = getAlgorithmColor(algorithmId, algorithmName);
  const r = parseInt(color.slice(1, 3), 16);
  const g = parseInt(color.slice(3, 5), 16);
  const b = parseInt(color.slice(5, 7), 16);
  return {
    color,
    backgroundColor: `rgba(${r}, ${g}, ${b}, 0.12)`,
  };
}

/**
 * 从告警列表中提取图例（仅包含已知算法 ID，按出现顺序去重）
 */
export function buildLegendListFromAlarms(alarmList) {
  const seen = new Set();
  const result = [];

  (alarmList || []).forEach((item) => {
    const id = getAlarmAlgorithmId(item);
    if (!id || seen.has(id) || !ALGORITHM_ID_NAME_MAP[id]) return;
    seen.add(id);
    result.push({
      key: id,
      algorithmId: id,
      label: resolveAlgorithmName(id, item.algorithmName),
    });
  });

  return result.sort((a, b) => a.algorithmId - b.algorithmId);
}

/**
 * 从告警列表中提取默认激活的算法 ID（按图例顺序取前 N 个）
 */
export function buildDefaultActiveAlgorithmIds(
  alarmList,
  maxCount = MAX_ACTIVE_LEGEND_COUNT
) {
  return buildLegendListFromAlarms(alarmList)
    .slice(0, maxCount)
    .map((item) => item.algorithmId);
}

/**
 * 判断算法是否在激活列表中
 */
export function isAlgorithmActive(algorithmId, activeAlgorithmIds) {
  const id = Number(algorithmId);
  return (activeAlgorithmIds || []).some((item) => Number(item) === id);
}

function buildTrendAreaStyle(color) {
  return {
    color: {
      type: "linear",
      x: 0,
      y: 0,
      x2: 0,
      y2: 1,
      colorStops: [
        { offset: 0, color: color || DEFAULT_COLOR },
        { offset: 1, color: "#ffffff" },
      ],
    },
  };
}

/**
 * 构建趋势图 legend.selected（控制 series 显隐）
 */
export function buildTrendLegendSelected(seriesVisibility = {}) {
  const selected = {};
  Object.keys(seriesVisibility).forEach((name) => {
    selected[name] = seriesVisibility[name] !== false;
  });
  return selected;
}

/**
 * 为趋势图 option 注入算法颜色与 legend 选中状态
 */
export function applyTrendChartOption(option, seriesVisibility = {}) {
  if (!option || !option.series?.length) return option || {};

  return {
    ...option,
    legend: {
      ...(option.legend || {}),
      show: false,
      selected: buildTrendLegendSelected(seriesVisibility),
    },
    series: option.series.map((item) => {
      const color = getAlgorithmColor(item.algorithmId, item.name);
      return {
        ...item,
        itemStyle: { ...(item.itemStyle || {}), color },
        lineStyle: { ...(item.lineStyle || {}), color, width: 2 },
        areaStyle: buildTrendAreaStyle(color),
      };
    }),
  };
}
