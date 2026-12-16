const RANGE_LABEL = {
  today: "今日巡店汇总",
  week: "本周巡店汇总",
  month: "本月巡店汇总",
  all: "全部巡店汇总",
};

export function rangeSummaryText(region, dateRange) {
  const label = RANGE_LABEL[dateRange] || "巡店汇总";
  const area = region ? String(region).trim() : "";
  return area ? `${area} · ${label}` : label;
}

function formatCount(val, fallback = "0") {
  if (val === null || val === undefined || val === "") return fallback;
  const n = Number(val);
  if (!Number.isFinite(n)) return fallback;
  return String(Math.round(n));
}

function formatPercent(val) {
  if (val === null || val === undefined || val === "") return "—";
  const n = Number(val);
  if (!Number.isFinite(n)) return "—";
  return `${Math.round(n)}%`;
}

function formatComposite(val) {
  if (val === null || val === undefined || val === "") return "—";
  const n = Number(val);
  if (!Number.isFinite(n)) return "—";
  return String(Math.round(n));
}

function formatScorePart(val) {
  const n = Number(val);
  if (!Number.isFinite(n)) return "0";
  return String(Math.round(n));
}

/**
 * 月评分卡片指标。百分比只做四舍五入，综合分直接用返回值，不按已舍入比例重算。
 */
export function buildMonthMetrics(row = {}) {
  const scoreSumText = `${formatScorePart(row.scoreSum)}/${formatScorePart(row.totalScoreSum)}`;
  return [
    {
      key: "recordCount",
      value: formatCount(row.recordCount),
      label: "巡店次数",
      tone: "default",
    },
    {
      key: "targetCount",
      value: formatCount(row.targetCount, "—"),
      label: "规定次数",
      tone: "default",
    },
    {
      key: "coverageRate",
      value: formatPercent(row.coverageRate),
      label: "巡店覆盖率",
      tone: "primary",
    },
    {
      key: "scoreRate",
      value: formatPercent(row.scoreRate),
      label: "得分率",
      tone: "success",
    },
    {
      key: "scoreSum",
      value: scoreSumText,
      label: "累计得分",
      tone: "primary",
      compact: true,
    },
    {
      key: "compositeScore",
      value: formatComposite(row.compositeScore),
      label: "综合评分",
      tone: "primary",
    },
    {
      key: "problemCount",
      value: formatCount(row.problemCount),
      label: "问题项数",
      tone: "danger",
    },
    {
      key: "qualifiedRate",
      value: formatPercent(row.qualifiedRate),
      label: "合格率",
      tone: "success",
    },
  ];
}
