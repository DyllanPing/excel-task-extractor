import { getAlgorithmColor } from "@/utils/alarm-algorithm-color";

function buildAreaStyle(color) {
  return {
    color: {
      type: "linear",
      x: 0,
      y: 0,
      x2: 0,
      y2: 1,
      colorStops: [
        { offset: 0, color: color || "#0080FF" },
        { offset: 1, color: "#ffffff" },
      ],
    },
  };
}

export function buildLegendSelected(seriesVisibility = {}, seriesNames = []) {
  const selected = {};
  const names = seriesNames.length
    ? seriesNames
    : Object.keys(seriesVisibility);

  names.forEach((name) => {
    selected[name] = seriesVisibility[name] !== false;
  });
  return selected;
}

/**
 * 合并算法颜色与图例选中状态，供 ECharts 渲染
 */
export function applyTrendChartOption(option, seriesVisibility = {}) {
  if (!option || !option.series) return option || {};

  const seriesNames = option.series.map((item) => item.name);

  return {
    ...option,
    legend: {
      ...(option.legend || {}),
      show: false,
      selected: buildLegendSelected(seriesVisibility, seriesNames),
    },
    series: option.series.map((item) => {
      const color = getAlgorithmColor(item.algorithmId, item.name);
      return {
        ...item,
        itemStyle: { ...(item.itemStyle || {}), color },
        lineStyle: { ...(item.lineStyle || {}), color, width: 2 },
        areaStyle: buildAreaStyle(color),
      };
    }),
  };
}
