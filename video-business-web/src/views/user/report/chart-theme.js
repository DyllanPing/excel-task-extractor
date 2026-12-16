/**
 * 经营报表折线图统一样式。
 *
 * 所有报表页面的 ECharts 折线图（日/周/月/年、节假日）统一走这里的配置，
 * 保证线条、数据点、面积渐变、坐标轴与提示框表现一致。
 */

const AXIS_COLOR = "#8a9099";

export const LINE_COLORS = {
  blue: "#2d68f6",
  orange: "#f59e0b",
  green: "#0e9c8a",
};

function hexToRgb(hex) {
  const value = hex.replace("#", "");
  const full = value.length === 3 ? value.split("").map((c) => c + c).join("") : value;
  const num = parseInt(full, 16);
  return `${(num >> 16) & 255},${(num >> 8) & 255},${num & 255}`;
}

/**
 * 面积渐变：顶部按透明度着色，底部完全透明，对应设计稿的柔和面积底色。
 */
export function areaGradient(color, topOpacity = 0.28) {
  return {
    type: "linear",
    x: 0,
    y: 0,
    x2: 0,
    y2: 1,
    colorStops: [
      { offset: 0, color: `rgba(${hexToRgb(color)},${topOpacity})` },
      { offset: 1, color: `rgba(${hexToRgb(color)},0)` },
    ],
  };
}

/**
 * 折线图坐标轴与提示框基础配置。
 */
export function baseLineOption({ categories, interval = 0, yName = "", legend, grid }) {
  return {
    grid: grid || { left: 8, right: 18, top: legend ? 36 : 18, bottom: 8, containLabel: true },
    tooltip: {
      trigger: "axis",
      backgroundColor: "#fff",
      borderColor: "#eef0f4",
      borderWidth: 1,
      padding: [8, 12],
      textStyle: { color: "#3a3f47", fontSize: 12 },
      extraCssText: "box-shadow:0 4px 16px rgba(16,24,40,.16);border-radius:10px;",
      axisPointer: {
        type: "line",
        lineStyle: { color: "#b9c6e6", type: "dashed", width: 1 },
      },
    },
    legend,
    xAxis: {
      type: "category",
      boundaryGap: false,
      data: categories,
      axisLine: { lineStyle: { color: "#e7eaef" } },
      axisTick: { show: false },
      axisLabel: { color: AXIS_COLOR, fontSize: 11, interval },
    },
    yAxis: {
      type: "value",
      name: yName,
      nameTextStyle: { color: AXIS_COLOR, fontSize: 12 },
      splitLine: { lineStyle: { color: "#f2f4f7" } },
      axisLabel: { color: AXIS_COLOR, fontSize: 11 },
    },
  };
}

/**
 * 折线序列统一样式：2px 实线、实心圆点 + 白色描边、柔和面积渐变。
 */
export function lineSeries({ name, data, color, areaTop = 0.28, area = true, extra }) {
  return {
    name,
    type: "line",
    smooth: false,
    symbol: "circle",
    symbolSize: 8,
    showSymbol: true,
    connectNulls: true,
    lineStyle: { width: 2, color },
    itemStyle: { color, borderColor: "#fff", borderWidth: 2 },
    areaStyle: area ? { color: areaGradient(color, areaTop) } : undefined,
    data,
    ...(extra || {}),
  };
}
