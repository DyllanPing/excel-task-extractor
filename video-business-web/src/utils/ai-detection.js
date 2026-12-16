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

export const FALLBACK_ALGORITHM_COLORS = [
  "#436FFF",
  "#FFB547",
  "#9B50EE",
  "#2EBABB",
  "#00D68F",
  "#FF6B6B",
  "#00C0F5",
  "#F72A11",
  "#731EFA",
  "#27EC1E",
];

export function getAlgorithmName(item = {}) {
  const algorithmId = item.algorithmId ?? item.algorithmType ?? item.algoId ?? item.id;
  return ALGORITHM_ID_NAME_MAP[algorithmId] || item.algorithmName || "-";
}

export function getAlgorithmColor(item = {}, index = 0) {
  const algorithmName = typeof item === "string" ? item : getAlgorithmName(item);
  return (
    ALGORITHM_COLOR_MAP[algorithmName] ||
    FALLBACK_ALGORITHM_COLORS[index % FALLBACK_ALGORITHM_COLORS.length] ||
    "#000000a6"
  );
}
