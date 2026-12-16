/* AI商企视界 V2.3.0 —— 分析语句标准情况字典（AnalysisDict）
 *
 * 用途：当前版本无 AI 接入，所有"分析语句"均为基于数据统计的标准化输出。
 *       后端按「情况编码 code + 参数」返回结构化数据，前端只做模板填充，
 *       后续接入 AI 时仅需替换语句生成来源，code 与参数结构不变。
 *
 * 标准情况字段定义（每个 code 一条记录）：
 *   module  所属模块（overview / period_day / period_week / period_month / period_year /
 *           compare_store / holiday / area_compare）
 *   level   判定等级：good 良好 / ok 达标 / warn 需关注 / bad 需改善 / info 统计事实
 *   text    标准语句模板，{xxx} 为参数占位符（值由数据侧计算传入）
 *   basis   依据语句模板（引用统计字段，非结论）
 *   rule    参考规则（固定阈值说明，来自 RULES）
 *   trigger 触发条件（阈值表达式，供开发实现返回逻辑；仅 RULES 中定义）
 *
 * 取值方式：AnalysisDict.get(code, params) → { code, level, levelName, text, basis, rule }
 */
(function () {
  "use strict";

  /* ================= 等级定义 ================= */
  var LEVELS = { good: "良好", ok: "达标", warn: "需关注", bad: "需改善", info: "统计事实" };

  /* ================= 阈值规则表 =================
   * trigger：开发触发条件（实现返回逻辑用）
   * display：客户可读参考规则（页面 ref-line 展示用） */
  var RULES = {
    SCORE_CALC: {
      name: "综合评分计算",
      trigger: "综合评分 = 客流规模分 × 60% + 告警健康分 × 40%，四舍五入取整",
      display: "客流规模 60% + 告警健康 40% · 系统固定规则自动统计"
    },
    TRAFFIC_SCORE: {
      name: "客流规模分",
      trigger: "75 +（当日进入人次 ÷ 门店日常水平 − 1）× 30，取值 50–100；门店日常水平 = 近30天日均进入人次（滚动自算）",
      display: "客流规模分按当日进入人次对比近30天日均计算"
    },
    ALARM_SCORE: {
      name: "告警健康分",
      trigger: "100 −（告警总数 ÷ 10）× 50，取值 40–100",
      display: "告警健康分按当日告警数量计算，告警越少得分越高"
    },
    SCORE_GRADE: {
      name: "评分等级判定",
      trigger: "≥ 85 良好；75–84 达标；65–74 偏低；< 65 偏弱",
      display: "满分 100",
      ref: "满分 100"
    },
    ALARM_GRADE: {
      name: "告警分级（越少越好）",
      trigger: "= 0 良好；1–3 条 达标；4–6 条 偏多；> 6 条 偏多需关注（周期报表按日均判定）",
      display: "0 条良好 · 3 条以内达标 · 超过 6 条需关注"
    },
    FLOW_FLAP: {
      name: "日客流波动",
      trigger: "较上期（昨日 / 上周同日 / 上月同日）±10% 以内为正常波动",
      display: "每天客流上下浮动 10% 以内都算正常"
    },
    WEEKEND_VS_WORK: {
      name: "周末与工作日结构",
      trigger: "周末日均 − 工作日日均（人次差值），差值反映客流结构",
      display: "周末日均与工作日日均的差值反映客流结构"
    },
    SEG_FLAP: {
      name: "旬度平稳带",
      trigger: "上旬日均 vs 下旬日均，旬度日均波动 ±20% 以内为平稳",
      display: "旬度日均波动在 ±20% 以内属于平稳"
    },
    PEAK_RATIO: {
      name: "旺淡季差",
      trigger: "最旺月 ÷ 最淡月（倍数）",
      display: "旺淡季差值主要受节假日分布影响"
    },
    HOLI_VS_WORK: {
      name: "节假日较平日",
      trigger: "节假日日均 ÷ 平日日均 − 1（%）；告警同步对比日均口径",
      display: "客流规模 60% + 告警健康 40% · 系统固定规则自动统计"
    },
    KPI_GRADE: {
      name: "KPI 基准判定（偏高/偏低定义）",
      trigger: "实际值 ≥ 参考值+6 优于基准；≥ 参考值 达标；≥ 参考值−6 接近基准；< 参考值−6 需关注（评分类用分值；数量类参考值：客流对比近30天日均、高峰对比近90天历史高峰）",
      display: "优于基准 / 达标 / 接近基准 / 需关注"
    },
    PEAK_CAPACITY: {
      name: "高峰判定",
      trigger: "高峰小时值 > 近90天历史高峰 → 创近期新高（需关注）；≤ 近90天历史高峰 → 客流平稳（达标）",
      display: "高峰时段不超过近90天历史高峰"
    },
    MONTH_TARGET: {
      name: "月度目标达成",
      trigger: "当月累计进入 ÷ 月度目标 × 100%（达成率），≥100% 目标达成",
      display: "月度目标完成率 100%"
    }
  };

  /* 固定说明文案（非情况，公共常量） */
  var FIXED = {
    SCORE_RULE: "客流规模 60% + 告警健康 40% · 系统固定规则自动统计",
    ALARM_RULE: "0 条良好 · 3 条以内达标 · 超过 6 条需关注",
    DATA_NOTE: "数据统计 · 以实际对接为准"
  };

  /* ================= 标准情况枚举 =================
   * 模板中 <b> 标签为前端强调样式，占位符 {xxx} 由数据侧填入。 */
  var SITUATIONS = {
    /* ---------- 总览（overview） ---------- */
    OV_FLOW_TREND: {
      module: "overview", level: "info",
      text: "客流 <b>{pct}%</b> {trendWord}",
      basis: "较昨日 {diff} 人次",
      trigger: "较昨日进入人次环比（%），涨=表现良好、跌=有所回落"
    },
    OV_DIM_LOW: {
      module: "overview", level: "warn",
      text: "<b>{name} {v} 分偏低</b>——{reason}，{comment}",
      basis: "{name}低于参考值 {ref} 分",
      rule: "SCORE_GRADE"
    },
    OV_DIM_OK: {
      module: "overview", level: "good",
      text: "<b>{name} {v} 分达标</b>——{reason}，{comment}",
      basis: "{name}达到参考值 {ref} 分",
      rule: "SCORE_GRADE"
    },
    OV_COMMENT_MULTI: { module: "overview", level: "info", text: "有多个维度未达标" },
    OV_COMMENT_ONE:   { module: "overview", level: "info", text: "{name} 是唯一未达标项" },
    OV_COMMENT_ALL:   { module: "overview", level: "good", text: "各项均达标" },

    /* ---------- 日报表（period_day） ---------- */
    /* 综合分析卡条目（保留 2.3.0 模块化结构，内容为数据统计口径） */
    DAY_SUM_FLOW: {
      module: "period_day", level: "{kpiLevel}",
      text: "今日进入 <b>{inflow}</b> 人次，高峰 <b>{peakVal}</b> 人/时（{peakHour}）",
      basis: "较昨日 {pct}% · 近30天日均 {ref30} 人次/日",
      rule: "KPI_GRADE",
      trigger: "进入人次按 KPI_GRADE 对近30天日均判定"
    },
    DAY_SUM_PEAK: {
      module: "period_day", level: "{capLevel}",
      text: "最忙在 <b>{peakHour}</b>，进入 {peakVal} 人",
      basis: "这一小时占全天 {share}% · 近90天历史高峰 {histPeak} 人/时",
      rule: "PEAK_CAPACITY",
      trigger: "高峰小时值 vs 近90天历史高峰，按 PEAK_CAPACITY 判定"
    },
    DAY_SUM_ALARM: {
      module: "period_day", level: "{alarmLevel}",
      text: "今日告警 <b>{total}</b> 条（排队预警 {gather} · 重点区域防护 {invade}）",
      basis: "告警由摄像头算法自动识别统计，越少越好",
      rule: "ALARM_GRADE",
      trigger: "按 ALARM_GRADE 对当日告警总数分级"
    },
    DAY_SUM_SCORE: {
      module: "period_day", level: "{scoreLevel}",
      text: "综合评分 <b>{total}</b> 分，客流规模分 {traffic} · 告警健康分 {alarm}",
      basis: "客流规模 60% + 告警健康 40% 的固定规则计算",
      rule: "SCORE_CALC",
      trigger: "综合评分按 SCORE_GRADE 分级（≥85 良好 / ≥75 达标 / ≥65 偏低 / <65 偏弱）"
    },
    DAY_CMP_FLOW: {
      module: "period_day", level: "info",
      text: "进入 <b>{cur}</b> 人次，较{baseLabel}{upDown} <b>{diff}</b> 人次（{pct}%）",
      basis: "离开 {out} 人次 · 高峰 {peakHour} {peakVal} 人/时 · 告警 {alarm} 条",
      rule: "FLOW_FLAP",
      trigger: "较{baseLabel}进入人次环比 ±10% 以内=正常（level=ok），超出=info 提示"
    },
    DAY_ALARM: {
      module: "period_day", level: "{alarmLevel}",
      text: "今日告警 <b>{total}</b> 条，其中排队预警 <b>{gather}</b> 条、重点区域防护 <b>{invade}</b> 条",
      basis: "排队预警与重点区域防护由摄像头算法自动识别统计，告警越少说明现场秩序越稳定",
      rule: "ALARM_GRADE",
      trigger: "按 ALARM_GRADE 对当日告警总数分级"
    },
    RANGE_ALARM: {
      module: "period_week|period_month|period_year", level: "{alarmLevel}",
      text: "本期告警合计 <b>{total}</b> 条，日均 <b>{avg}</b> 条，其中排队预警 <b>{gather}</b> 条、重点区域防护 <b>{invade}</b> 条",
      basis: "排队预警与重点区域防护由摄像头算法自动识别统计，告警越少说明现场秩序越稳定",
      rule: "ALARM_GRADE",
      trigger: "按 ALARM_GRADE 对日均告警分级；total=累计口径，avg=日均口径"
    },

    /* ---------- 周报表（period_week） ---------- */
    WEEK_WORK_WEEKEND: {
      module: "period_week", level: "info",
      text: "周末日均 <b>{we}</b> 人，工作日日均 <b>{wd}</b> 人，{side} <b>{diff}</b> 人",
      basis: "本周高峰出现在 {peakDay}（{peak} 人次），高峰时段 {peakHour} 起",
      rule: "WEEKEND_VS_WORK"
    },

    WEEK_ALARM_TREND: {
      module: "period_week", level: "info",
      text: "本周告警总数 <b>{total}</b> 条（上周 {prev} 条），{trendWord} <b>{delta}</b> 条；工作日与周末客流比为 <b>{ratio} : 1</b>",
      basis: "周内客流分布{weekDir}",
      rule: "ALARM_GRADE",
      trigger: "本周告警 ≤ 上周 → 减少（trendWord=减少）；否则增加；ratio = 工作日日均 ÷ 周末日均"
    },

    /* ---------- 月报表（period_month） ---------- */
    MONTH_SEG: {
      module: "period_month", level: "info",
      text: "上旬日均 <b>{first}</b> 人、下旬日均 <b>{last}</b> 人",
      basis: "旬度客流{segDir}",
      rule: "SEG_FLAP",
      trigger: "下旬合计 > 上旬合计 → 旬度客流后段走强；否则前段更强"
    },
    MONTH_TARGET: {
      module: "period_month", level: "{targetLevel}",
      text: "本月累计 <b>{cur}</b> 人次，目标 {target} 人次，达成率 <b>{ach}%</b>",
      basis: "日均 {avg} 人次，较上月 {pct}% · 高峰日 {peakDay}",
      rule: "MONTH_TARGET",
      trigger: "达成率 ≥ 100% → 目标达成（level=ok）；< 100% → 差 {gap} 人次（level=warn）"
    },

    /* ---------- 年报表（period_year） ---------- */
    YEAR_PEAK: {
      module: "period_year", level: "info",
      text: "最旺月 <b>{peakM} 月（{peak} 人次）</b>，最淡月 {lowM} 月（{low} 人次）",
      basis: "全年日均 {avg} 人次 · 告警日均 {alarmAvg} 条",
      rule: "PEAK_RATIO"
    },

    /* ---------- 店铺对比（compare_store） ---------- */
    CMP_STORE_FLOW: {
      module: "compare_store", level: "info",
      text: "<b>{win}</b> 本期进入 <b>{winIn}</b> 人次，较 {lose} 多 <b>{diff}</b> 人次；综合评分 <b>{winScore}</b> 分，{cmp} {lose}（{loseScore} 分）",
      basis: "对比周期 {days} 天 · 客流规模分 {winTraffic} : {loseTraffic} · 告警健康分 {winAlarmScore} : {loseAlarmScore}",
      rule: "SCORE_CALC"
    },
    CMP_STORE_ALARM: {
      module: "compare_store", level: "info",
      text: "{best} 本期告警更少（{less} 条 vs {more} 条），告警越少说明现场秩序越稳定",
      basis: "本期告警累计口径",
      rule: "ALARM_GRADE"
    },

    /* ---------- 节假日报表（holiday） ---------- */
    HOLI_PEAK: {
      module: "holiday", level: "{peakLevel}",
      text: "节假日日均进入 <b>{holi}</b> 人次，较工作日{holiDir} <b>{holiDiff}%</b>，高峰时段在 <b>{peakHour}</b>",
      basis: "节假日 {holiDays} 天与工作日 {workDays} 天逐时均值对比",
      rule: "HOLI_VS_WORK",
      trigger: "差值 ≥ 15% → 节假日明显更旺（level=warn）；否则接近（level=ok）"
    },
    HOLI_EXTREME: {
      module: "holiday", level: "info",
      text: "最强节假日为 <b>{best}</b>，总进入 <b>{bestIn}</b> 人次（同比 {bestPct}%）；最弱为 {worst}，总进入 <b>{worstIn}</b> 人次，仅为最强节假日的 {ratio}%",
      basis: "{year} 年共 {holiDays} 个法定节假日逐项对比",
      rule: "HOLI_VS_WORK"
    },
    HOLI_VS_WORKDAY: {
      module: "holiday", level: "info",
      text: "节假日日均 <b>{holi}</b> 人次，较平日{holiDir} <b>{holiDiff}%</b>；节假日告警日均 <b>{holiAlarm}</b> 条，平日 <b>{workAlarm}</b> 条",
      basis: "节假日 {holiDays} 天 vs 平日 {workDays} 天",
      rule: "HOLI_VS_WORK"
    },

    /* ---------- 区域对比（area_compare · 功能规划中） ---------- */
    AREA_FUTURE: {
      module: "area_compare", level: "warn",
      text: "当前版本 <b>已支持入口摄像机的客流统计</b>，区域级客流数据需升级接入",
      basis: "完整区域对比将在后续版本提供",
      rule: "依赖设备：店内每路摄像头接入并配置区域划分；依赖算法：区域客流分块统计、排队超时统计（后续版本开放）"
    }
  };

  /* ================= 模板填充 ================= */
  function fill(tpl, params) {
    params = params || {};
    return String(tpl).replace(/\{(\w+)\}/g, function (m, k) {
      return params[k] != null ? params[k] : m;
    });
  }

  /* 模板占位符清单（供开发：每个 code 需要传的参数） */
  function paramsOf(it) {
    var keys = [], seen = {};
    ["text", "basis"].forEach(function (f) {
      String(it[f] || "").replace(/\{(\w+)\}/g, function (m, k) {
        if (!seen[k]) { seen[k] = 1; keys.push(k); }
        return m;
      });
    });
    return keys;
  }

  /* KPI 基准判定（KPI_GRADE 的分档实现，偏高/偏低统一定义）
   * 返回 { level, word }：优于基准 / 达标 / 接近基准 / 需关注 */
  function kpiGrade(v, ref) {
    if (v >= ref + 6) return { level: "good", word: "优于基准" };
    if (v >= ref) return { level: "good", word: "达标" };
    if (v >= ref - 6) return { level: "warn", word: "接近基准" };
    return { level: "bad", word: "需关注" };
  }

  /* 评分分级（SCORE_GRADE 的分档实现） */
  function scoreGrade(v) {
    return v >= 85 ? { level: "good", word: "良好" }
        : v >= 75 ? { level: "ok", word: "达标" }
        : v >= 65 ? { level: "warn", word: "偏低" }
        : { level: "bad", word: "偏弱" };
  }

  /* 告警分级（ALARM_GRADE 的分档实现，越少越好） */
  function alarmGrade(n) {
    return n <= 0 ? { level: "good", word: "良好" }
        : n <= 3 ? { level: "ok", word: "达标" }
        : n <= 6 ? { level: "warn", word: "偏多" }
        : { level: "bad", word: "偏多需关注" };
  }

  /* 取标准情况：返回结构化对象（前后端契约） */
  function get(code, params) {
    var it = SITUATIONS[code];
    if (!it) return { code: code, level: "info", levelName: LEVELS.info, text: "", basis: "", rule: "", ruleKey: "", trigger: "", params: [] };
    var level = fill(it.level, params);
    var ruleKey = it.rule || "";
    var ruleObj = RULES[ruleKey];
    return {
      code: code,
      module: it.module,
      level: level,
      levelName: LEVELS[level] || "统计事实",
      text: fill(it.text, params),
      basis: fill(it.basis || "", params),
      rule: ruleObj ? (ruleObj.display || ruleObj.trigger) : (FIXED[ruleKey] || ""),
      ruleKey: ruleKey,
      trigger: ruleObj ? ruleObj.trigger : "",
      params: paramsOf(it)
    };
  }

  window.AnalysisDict = {
    LEVELS: LEVELS,
    RULES: RULES,
    FIXED: FIXED,
    SITUATIONS: SITUATIONS,
    get: get,
    fill: fill,
    kpiGrade: kpiGrade,
    scoreGrade: scoreGrade,
    alarmGrade: alarmGrade
  };
})();
