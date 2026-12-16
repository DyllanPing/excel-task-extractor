/* AI商企视界 2.3.0 —— 经营报表数据引擎
 * 静态原型数据：固定 seed 伪随机，同一门店 + 日期结果稳定。
 * 暴露 window.ReportData，页面只负责读参数、取数、写 DOM。
 */
(function () {
  "use strict";

  /* ================= 基础常量 ================= */
  var HOURS = ["09:00","10:00","11:00","12:00","13:00","14:00","15:00","16:00","17:00","18:00","19:00","20:00","21:00"];

  /* STORES.base 仅为伪随机生成的量级参数（非业务参考值）。
   * 业务参考值一律数据自算：门店日常水平 = 近30天日均进入（ref30Of）；
   * 高峰判定分母 = 近90天历史高峰小时值（histPeakOf）。 */
  var STORES = {
    wangjing:     {key:"wangjing",     name:"望京SOHO旗舰店", short:"望京",   desc:"朝阳区望京 · 办公 + 社区混合商圈", base:124},
    guomao:       {key:"guomao",       name:"国贸店",         short:"国贸",   desc:"朝阳区国贸 · 商务办公商圈",       base:114},
    zhongguancun: {key:"zhongguancun", name:"中关村店",       short:"中关村", desc:"海淀区中关村 · 科技办公商圈",     base:98}
  };
  var STORE_KEYS = ["wangjing","guomao","zhongguancun"];
  var DEFAULT_DATE = "2026-10-19";

  var REGION_DEFS = [
    {name:"入口区", key:"entry", share:0.37, stay:1.2, cam:"CAM-01"},
    {name:"主展区", key:"main",  share:0.30, stay:4.8, cam:"CAM-03"},
    {name:"试用区", key:"trial", share:0.18, stay:6.2, cam:"CAM-04"},
    {name:"收银区", key:"cash",  share:0.10, stay:3.5, cam:"CAM-02"},
    {name:"休息区", key:"rest",  share:0.05, stay:8.1, cam:"CAM-05"}
  ];

  /* ================= 通用工具 ================= */
  function pad2(n){ return (n < 10 ? "0" : "") + n; }
  function ymd(d){ return d.getFullYear() + "-" + pad2(d.getMonth() + 1) + "-" + pad2(d.getDate()); }
  function parseYMD(s){ var a = String(s).split("-"); return new Date(+a[0], +a[1] - 1, +a[2]); }
  function addDays(d, n){ var x = new Date(d.getTime()); x.setDate(x.getDate() + n); return x; }
  function addMonths(d, n){ var x = new Date(d.getTime()); x.setMonth(x.getMonth() + n); return x; }
  function fmtMD(s){ var a = s.split("-"); return a[1] + "-" + a[2]; }
  function weekdayCN(d){ return ["周日","周一","周二","周三","周四","周五","周六"][d.getDay()]; }
  function isWeekend(d){ return d.getDay() === 0 || d.getDay() === 6; }
  function hashStr(s){ var h = 2166136261; for (var i = 0; i < s.length; i++){ h ^= s.charCodeAt(i); h = Math.imul(h, 16777619); } return h >>> 0; }
  function rngOf(seed){ var t = seed >>> 0; return function(){ t += 0x6D2B79F5; var r = Math.imul(t ^ t >>> 15, 1 | t); r ^= r + Math.imul(r ^ r >>> 7, 61 | r); return ((r ^ r >>> 14) >>> 0) / 4294967296; }; }
  function clamp(v, a, b){ return Math.max(a, Math.min(b, v)); }
  function pctOf(cur, prev){ return prev ? ((cur - prev) / prev * 100) : 0; }
  function sumArr(a){ return a.reduce(function(x, y){ return x + y; }, 0); }
  function avgArr(a){ return a.length ? sumArr(a) / a.length : 0; }
  function shareOf(part, whole){ return whole ? part / whole * 100 : 0; }
  function allocate(total, weights){
    var sum = sumArr(weights), raw = weights.map(function(w){ return total * w / sum; });
    var out = raw.map(Math.floor), rest = total - sumArr(out);
    var order = raw.map(function(v, i){ return {i:i, f:v - Math.floor(v)}; }).sort(function(a, b){ return b.f - a.f; });
    for (var k = 0; k < rest; k++) out[order[k % order.length].i]++;
    return out;
  }
  function maxBy(arr, fn){ return arr.reduce(function(a, b){ return fn(a) >= fn(b) ? a : b; }); }

  /* 2024–2026 法定节假日（简化版） */
  var HOLIDAY_SET = {};
  (function(){
    var ranges = [
      ["2026-01-01","2026-01-03"],["2026-02-17","2026-02-23"],["2026-04-04","2026-04-06"],
      ["2026-05-01","2026-05-05"],["2026-06-19","2026-06-21"],["2026-09-25","2026-09-27"],["2026-10-01","2026-10-08"],
      ["2025-01-01","2025-01-01"],["2025-01-28","2025-02-04"],["2025-04-04","2025-04-06"],
      ["2025-05-01","2025-05-05"],["2025-05-31","2025-06-02"],["2025-10-01","2025-10-08"],
      ["2024-01-01","2024-01-01"],["2024-02-10","2024-02-17"],["2024-04-04","2024-04-06"],
      ["2024-05-01","2024-05-05"],["2024-06-08","2024-06-10"],["2024-09-15","2024-09-17"],["2024-10-01","2024-10-07"]
    ];
    ranges.forEach(function(r){
      var cur = parseYMD(r[0]), end = parseYMD(r[1]);
      while (cur <= end){ HOLIDAY_SET[ymd(cur)] = 1; cur = addDays(cur, 1); }
    });
  })();

  /* 各年份法定节假日区间（同节日在不同年份日期不同；节假日同比按各年份自身法定区间 + 日均对比） */
  var FESTIVALS = {
    2024:[["元旦","2024-01-01","2024-01-01"],["春节","2024-02-10","2024-02-17"],["清明","2024-04-04","2024-04-06"],["五一","2024-05-01","2024-05-05"],["端午","2024-06-08","2024-06-10"],["中秋","2024-09-15","2024-09-17"],["国庆","2024-10-01","2024-10-07"]],
    2025:[["元旦","2025-01-01","2025-01-01"],["春节","2025-01-28","2025-02-04"],["清明","2025-04-04","2025-04-06"],["五一","2025-05-01","2025-05-05"],["端午","2025-05-31","2025-06-02"],["国庆中秋","2025-10-01","2025-10-08"]],
    2026:[["元旦","2026-01-01","2026-01-03"],["春节","2026-02-17","2026-02-23"],["清明","2026-04-04","2026-04-06"],["五一","2026-05-01","2026-05-05"],["端午","2026-06-19","2026-06-21"],["中秋","2026-09-25","2026-09-27"],["国庆","2026-10-01","2026-10-08"]]
  };
  /* 同名节日跨年回退：合并放假年份（如 2025 中秋并入国庆）用「国庆中秋」区间 */
  function festRange(year, name){
    var list = FESTIVALS[year] || [];
    for (var i = 0; i < list.length; i++){ if (list[i][0] === name) return list[i]; }
    if (name === "中秋" || name === "国庆"){
      for (var j = 0; j < list.length; j++){ if (list[j][0] === "国庆中秋") return list[j]; }
    }
    return null;
  }

  /* ================= 原始日数据（纯生成，不含告警与评分；供参考值滚动计算复用） ================= */
  var rawCache = {};
  function dayRaw(storeKey, dateStr){
    var rck = "raw|" + storeKey + "|" + dateStr;
    if (rawCache[rck]) return rawCache[rck];
    var st = STORES[storeKey] || STORES.wangjing;
    var d = parseYMD(dateStr), r = rngOf(hashStr(storeKey + "|" + dateStr));
    var wd = d.getDay();
    var wf = [1.14,0.84,0.86,0.89,0.92,1.03,1.18][wd];
    var mf = [0.90,0.82,0.96,1.00,1.03,1.00,1.12,1.10,1.00,0.94,0.88,0.92][d.getMonth()];
    var isHol = !!HOLIDAY_SET[dateStr];
    var hol = isHol ? 1.32 : 1;
    var wk = Math.floor((d - new Date(d.getFullYear(), 0, 1)) / 604800000);
    var wave = 1 + 0.035 * Math.sin(wk * 1.7 + (storeKey === "guomao" ? 0.9 : storeKey === "zhongguancun" ? 1.8 : 0));

    /* 客流统计：模拟 SDC hourly 数据（每小时 inflow + outflow） */
    var inflowTotal = Math.max(38, Math.round(st.base * wf * mf * hol * wave * (0.91 + r() * 0.18)));
    var outflowTotal = Math.round(inflowTotal * (0.88 + r() * 0.18));

    var hourW = [0.045,0.085,0.115,0.085,0.07,0.075,0.085,0.09,0.095,0.105,0.09,0.055,0.03].map(function(v, i){
      var w = v;
      if (isHol && i >= 2 && i <= 6) w *= 1.35;
      if (!isHol && wd >= 1 && wd <= 5 && (i === 3 || i === 9)) w *= 1.18;
      if (wd === 0 || wd === 6) w *= (i >= 2 && i <= 7) ? 1.15 : 0.9;
      return w * (0.9 + r() * 0.2);
    });
    var inflowHours = allocate(inflowTotal, hourW);
    var outflowHours = allocate(outflowTotal, hourW);
    var peakVal = Math.max.apply(null, inflowHours), peakIdx = inflowHours.indexOf(peakVal);

    var obj = { inflowTotal:inflowTotal, outflowTotal:outflowTotal,
      inflowHours:inflowHours, outflowHours:outflowHours,
      peakVal:peakVal, peakIdx:peakIdx, peakHour:HOURS[peakIdx], isHoliday:isHol };
    rawCache[rck] = obj;
    return obj;
  }

  /* ================= 参考值（滚动自算，替代原写死的 base / cap） =================
   * ref30    = 近30天日均进入人次（不含当日） → 门店日常水平（客流规模 / 今日客流参考值）
   * histPeak = 近90天历史高峰小时值（不含当日） → 高峰判定分母 */
  var refCache = {};
  function ref30Of(storeKey, dateStr){
    var ck = "r30|" + storeKey + "|" + dateStr;
    if (refCache[ck]) return refCache[ck];
    var list = [], cur = parseYMD(dateStr);
    for (var i = 1; i <= 30; i++){ list.push(dayRaw(storeKey, ymd(addDays(cur, -i))).inflowTotal); }
    var v = Math.round(avgArr(list));
    refCache[ck] = v;
    return v;
  }
  function histPeakOf(storeKey, dateStr){
    var ck = "hp|" + storeKey + "|" + dateStr;
    if (refCache[ck]) return refCache[ck];
    var list = [], cur = parseYMD(dateStr);
    for (var i = 1; i <= 90; i++){ list.push(dayRaw(storeKey, ymd(addDays(cur, -i))).peakVal); }
    var v = Math.max.apply(null, list);
    refCache[ck] = v;
    return v;
  }

  /* ================= 单日数据（V2.4.0 · 仅客流模块 · 后端真实字段） =================
   * 后端真实来源：
   *   客流统计 ID=22 people_counting → SDC /ITGT/HumanCount → traffic_device_hourly → inflow/outflow per hour
   *   告警类（person_gather/invade）→ ai_alarm_info → GROUP BY algorithm_id → COUNT(*)
   *   其余 13 个算法后续版本开放，当前 alarmCounts 里置 0
   */
  var dayCache = {};
  function dayData(storeKey, dateStr){
    storeKey = STORES[storeKey] ? storeKey : "wangjing";
    dateStr = dateStr || DEFAULT_DATE;
    var ck = storeKey + "|" + dateStr;
    if (dayCache[ck]) return dayCache[ck];
    var d = parseYMD(dateStr), r = rngOf(hashStr(ck));
    var isHol = !!HOLIDAY_SET[dateStr];
    var raw = dayRaw(storeKey, dateStr);
    var inflowTotal = raw.inflowTotal, outflowTotal = raw.outflowTotal;
    var inflowHours = raw.inflowHours, outflowHours = raw.outflowHours;
    var peakVal = raw.peakVal, peakIdx = raw.peakIdx;

    /* 告警统计：模拟 ai_alarm_info COUNT(*) 按 algorithm_id 分组
     * V2.4.0 仅客流模块 2 个告警算法开放，其余 13 个后续版本 */
    var alarmPeopleGather = Math.round(r() * 8.5);           // ID=3 person_gather 排队预警
    var alarmInvade = Math.round(r() * 4.5);                 // ID=21 invade 重点区域防护
    var alarmFire = 0, alarmRoadBlocked = 0, alarmFireEquipment = 0; // 后续版本
    var alarmAll = alarmPeopleGather + alarmInvade + alarmFire + alarmRoadBlocked + alarmFireEquipment;

    /* 规则化评分（数据库固定规则，不是 AI 聊天） */
    var inflowRef = ref30Of(storeKey, dateStr);              // 参考值：近30天日均（滚动自算）
    /* 流量规模：ref30 附近=75 分；±30% 内浮动到 65-85 区间 */
    var trafficScore = clamp(Math.round(75 + (inflowTotal / inflowRef - 1) * 30), 50, 100);
    /* 告警健康：0 条=100 分，按比例扣；告警越少越好 */
    var alarmRefTotal = 10;                                    // 参考值：≤ 10 条/日
    var alarmScore = clamp(Math.round(100 - (alarmAll / alarmRefTotal) * 50), 40, 100);
    var totalScore = Math.round(trafficScore * 0.6 + alarmScore * 0.4);

    var obj = {
      store:storeKey, iso:dateStr, date:d, weekday:weekdayCN(d), isHoliday:isHol,
      /* 客流统计（后端真实字段） */
      inflowTotal:inflowTotal, outflowTotal:outflowTotal, netFlow:inflowTotal - outflowTotal,
      inflowHours:inflowHours, outflowHours:outflowHours,
      peakVal:peakVal, peakIdx:peakIdx, peakHour:HOURS[peakIdx],
      /* 告警统计（后端真实字段 · V2.4.0 仅客流模块 2 个算法） */
      alarmCounts:{
        person_gather: alarmPeopleGather,          // ID=3 排队预警（人员聚集）
        invade: alarmInvade,                       // ID=21 重点区域防护
        fire: alarmFire,                           // 后续版本
        road_blocked: alarmRoadBlocked,           // 后续版本
        fire_quipment: alarmFireEquipment         // 后续版本
      },
      alarmTotal: alarmAll,
      /* 规则化评分 */
      scores:{traffic:trafficScore, alarm:alarmScore, total:totalScore},
      /* 高峰判定分母：近90天历史高峰小时值（滚动自算） */
      histPeak:histPeakOf(storeKey, dateStr)
    };
    dayCache[ck] = obj;
    return obj;
  }

  /* ================= 区间数据 ================= */
  function rangeData(storeKey, startStr, endStr){
    var s = parseYMD(startStr), e = parseYMD(endStr), list = [], cur = new Date(s.getTime());
    while (cur <= e){ list.push(dayData(storeKey, ymd(cur))); cur = addDays(cur, 1); }
    if (!list.length) list.push(dayData(storeKey, startStr));
    return {
      list:list, days:list.length, start:startStr, end:endStr,
      inflowTotal:sumArr(list.map(function(x){ return x.inflowTotal; })),
      outflowTotal:sumArr(list.map(function(x){ return x.outflowTotal; })),
      netFlow:sumArr(list.map(function(x){ return x.netFlow; })),
      inflowHours:HOURS.map(function(_, i){ return Math.round(avgArr(list.map(function(x){ return x.inflowHours[i]; }))); }),
      peakVal:Math.max.apply(null, list.map(function(x){ return x.peakVal; })),
      alarmCounts:{
        person_gather: sumArr(list.map(function(x){ return x.alarmCounts.person_gather; })),
        invade: sumArr(list.map(function(x){ return x.alarmCounts.invade; })),
        fire: 0, road_blocked: 0, fire_quipment: 0
      },
      alarmTotal:sumArr(list.map(function(x){ return x.alarmTotal; })),
      scores:{
        traffic:Math.round(avgArr(list.map(function(x){ return x.scores.traffic; }))),
        alarm:Math.round(avgArr(list.map(function(x){ return x.scores.alarm; }))),
        total:Math.round(avgArr(list.map(function(x){ return x.scores.total; })))
      }
    };
  }

  function yearDays(storeKey, year){
    var out = [], cur = new Date(year, 0, 1);
    while (cur.getFullYear() === year){ out.push(dayData(storeKey, ymd(cur))); cur = addDays(cur, 1); }
    return out;
  }

  function weekRange(dateStr){
    var d = parseYMD(dateStr), off = (d.getDay() + 6) % 7;
    var start = addDays(d, -off), end = addDays(start, 6);
    return {start:ymd(start), end:ymd(end), date:ymd(d)};
  }
  function monthRange(dateStr){
    var d = parseYMD(dateStr);
    return {start:ymd(new Date(d.getFullYear(), d.getMonth(), 1)), end:ymd(new Date(d.getFullYear(), d.getMonth() + 1, 0))};
  }
  function rangeOf(endStr, mode){
    var d = parseYMD(endStr);
    if (mode === "month"){
      var first = ymd(new Date(d.getFullYear(), d.getMonth(), 1));
      return {start:first, end:endStr};
    }
    return {start:ymd(addDays(d, -30)), end:endStr};
  }
  function yoyRangeOf(startStr, endStr){
    var s = parseYMD(startStr), e = parseYMD(endStr);
    var sy = new Date(s.getTime()); sy.setFullYear(sy.getFullYear() - 1);
    var ey = new Date(e.getTime()); ey.setFullYear(ey.getFullYear() - 1);
    return {start:ymd(sy), end:ymd(ey)};
  }

  /* ================= 汇总口径 ================= */
  function aggregate(period, storeId, dateStr){
    storeId = STORES[storeId] ? storeId : "wangjing";
    dateStr = dateStr || DEFAULT_DATE;
    if (period === "day") return dayData(storeId, dateStr);
    if (period === "week"){
      var wr = weekRange(dateStr);
      return rangeData(storeId, wr.start, wr.end);
    }
    if (period === "month"){
      var mr = monthRange(dateStr);
      return rangeData(storeId, mr.start, mr.end);
    }
    var y = parseYMD(dateStr).getFullYear();
    var days = yearDays(storeId, y);
    var scoreSum = {traffic:0, alarm:0, total:0};
    var months = [];
    for (var m = 0; m < 12; m++){
      var list = days.filter(function(x){ return x.date.getMonth() === m; });
      months.push({
        m:m,
        inflowTotal:sumArr(list.map(function(x){ return x.inflowTotal; })),
        days:list.length,
        trafficScore:Math.round(avgArr(list.map(function(x){ return x.scores.traffic; }))),
        score:Math.round(avgArr(list.map(function(x){ return x.scores.total; })))
      });
      list.forEach(function(x){ for (var k in scoreSum) scoreSum[k] += x.scores[k]; });
    }
    for (var k in scoreSum) scoreSum[k] = Math.round(scoreSum[k] / Math.max(1, days.length));
    var prevDays = yearDays(storeId, y - 1);
    var total = sumArr(months.map(function(x){ return x.inflowTotal; }));
    var peak = months.reduce(function(a, b){ return a.inflowTotal >= b.inflowTotal ? a : b; });
    var low = months.reduce(function(a, b){ return a.inflowTotal <= b.inflowTotal ? a : b; });
    var peakDay = maxBy(days, function(x){ return x.inflowTotal; });
    /* 季度汇总（按自然季度 Q1=1-3, Q2=4-6, Q3=7-9, Q4=10-12） */
    var quarters = [
      {n:"Q1", cnt:0, sum:0}, {n:"Q2", cnt:0, sum:0}, {n:"Q3", cnt:0, sum:0}, {n:"Q4", cnt:0, sum:0}
    ];
    days.forEach(function(x){
      var qi = Math.floor(x.date.getMonth() / 3);
      quarters[qi].cnt++;
      quarters[qi].sum += x.inflowTotal;
    });
    return {
      period:"year", year:y, days:days, months:months, total:total,
      prevTotal:sumArr(prevDays.map(function(x){ return x.inflowTotal; })),
      peak:peak, low:low, peakDay:peakDay, scores:scoreSum,
      quarters:quarters
    };
  }

  /* ================= 总览摘要（静态实时 · V2.4.0 仅客流模块） ================= */
  /* 分析语句统一走 AnalysisDict 标准情况字典：按 code + 参数取模板（无 AI，纯数据统计） */
  function dictText(code, params) {
    return window.AnalysisDict ? window.AnalysisDict.get(code, params).text : "";
  }
  function dictGet(code, params) {
    return window.AnalysisDict ? window.AnalysisDict.get(code, params) : null;
  }
  function getSummary(storeId, dateStr){
    storeId = STORES[storeId] ? storeId : "wangjing";
    dateStr = dateStr || DEFAULT_DATE;
    var d = dayData(storeId, dateStr);
    var prev = dayData(storeId, ymd(addDays(parseYMD(dateStr), -1)));
    var s = d.scores;
    var ref30 = ref30Of(storeId, dateStr);                    // 门店日常水平：近30天日均
    var ag = d.alarmCounts;

    /* 维度：只用后端真实数据做规则化评分（不是 AI 聊天） */
    var dims = [
      {name:"客流规模", v:s.traffic, ref:75, reason:"今日进入 " + d.inflowTotal + " 人次、高峰 " + d.peakVal + " 人/小时（" + d.peakHour + "）", sug:"数据来自入口摄像机逐小时统计"},
      {name:"告警健康", v:s.alarm, ref:75, reason:"今日客流模块告警共 " + d.alarmTotal + " 条（排队预警 " + ag.person_gather + "、重点区域 " + ag.invade + "）", sug:"按告警类型汇总统计；更多告警类型陆续开放"},
      {name:"综合评分", v:s.total, ref:75, reason:"按客流规模 60% + 告警健康 40% 的固定规则计算", sug:"系统固定规则自动统计"}
    ];
    var worst = dims.slice().sort(function(a, b){ return a.v - b.v; })[0];
    var below = dims.filter(function(x){ return x.v < x.ref; });
    /* 标准情况：未达标维度条数 → 3 个标准情况之一 */
    var commentCode = below.length > 1 ? "OV_COMMENT_MULTI" : (below.length === 1 ? "OV_COMMENT_ONE" : "OV_COMMENT_ALL");
    var comment = dictText(commentCode, { name: worst.name });
    var tp = pctOf(d.inflowTotal, prev.inflowTotal), tup = tp >= 0;
    var better = clamp(Math.round(50 + (s.total - 75) * 2.5), 30, 96);

    /* 标准情况组合：趋势 + 最弱维度判定 */
    var trendCode = "OV_FLOW_TREND";
    var dimCode = worst.v < worst.ref ? "OV_DIM_LOW" : "OV_DIM_OK";
    var insight = dictText(trendCode, { pct: (tup ? "+" : "") + one(tp), trendWord: tup ? "表现良好" : "有所回落" }) +
      "；" + dictText(dimCode, { name: worst.name, v: worst.v, reason: worst.reason, comment: comment }) + "。";

    return {
      store:storeId, storeName:(STORES[storeId] || STORES.wangjing).name, date:dateStr, weekday:weekdayCN(d.date), isHoliday:d.isHoliday,
      total:s.total, stars:starsHTML(s.total), better:better,
      dims:dims, worst:worst, below:below.length, comment:comment,
      tp:tp, tup:tup,
      insight:insight,
      /* 标准情况编码链（供开发对照 AnalysisDict 返回结构） */
      insightCodes:[trendCode, dimCode, commentCode],
      /* kpis 判定口径（kg）：score=SCORE_GRADE 评分分级；kpi=KPI_GRADE 对近30天日均；cap=PEAK_CAPACITY 对近90天历史高峰 */
      kpis:[
        {n:"客流规模", v:s.traffic, u:"分", ref:75,      kg:"score", ic:"blue",   svg:ICONS.people},
        {n:"告警健康", v:s.alarm,   u:"分", ref:75,      kg:"score", ic:"orange", svg:ICONS.clock18},
        {n:"今日客流", v:d.inflowTotal, u:"人", ref:ref30, kg:"kpi", ic:"teal", svg:ICONS.trend18},
        {n:"高峰小时", v:d.peakVal,   u:"人/小时", ref:d.histPeak, kg:"cap", ic:"purple", svg:ICONS.star18}
      ],
      realtime:{
        inflow:d.inflowTotal, outflow:d.outflowTotal, net:d.netFlow,
        peakVal:d.peakVal, peakHour:d.peakHour,
        alarmTotal:d.alarmTotal, alarmPersonGather:ag.person_gather, alarmInvade:ag.invade,
        tp:tp, tup:tup,
        ref30:ref30, histPeak:d.histPeak
      },
      feed:[
        {dot:"blue",   time:"10:44", txt:"入口摄像机 客流统计 +3"},
        {dot:"orange", time:"10:43", txt:"收银区 排队预警 触发 1 条"},
        {dot:"gray",   time:"10:41", txt:"重点区域防护 无告警（今日已持续 3 小时）"}
      ]
    };
  }

  /* ================= 对比（V2.4.0 仅客流模块） ================= */
  function cmpRows(A, B){
    return [
      {name:"综合评分",   unit:"分",   a:A.scores.total,  b:B.scores.total,  better:"high"},
      {name:"客流规模分", unit:"分",   a:A.scores.traffic, b:B.scores.traffic, better:"high"},
      {name:"告警健康分", unit:"分",   a:A.scores.alarm,   b:B.scores.alarm,   better:"high"},
      {name:"总进入人次", unit:"人",   a:A.inflowTotal,    b:B.inflowTotal,    better:"high"},
      {name:"高峰小时值", unit:"人/时", a:A.peakVal,       b:B.peakVal,        better:"high"},
      {name:"告警总数",   unit:"条",   a:A.alarmTotal,     b:B.alarmTotal,     better:"low"}
    ];
  }

  function compare(kind, o){
    o = o || {};
    if (kind === "store"){
      var a = STORES[o.a] ? o.a : "wangjing";
      var b = STORES[o.b] ? o.b : "guomao";
      var date = o.date || DEFAULT_DATE;
      var mode = o.range || "31d";
      var rng = rangeOf(date, mode);
      var A = rangeData(a, rng.start, rng.end);
      var B = rangeData(b, rng.start, rng.end);
      var yrng = yoyRangeOf(rng.start, rng.end);
      return {
        kind:"store", a:a, b:b, range:mode, A:A, B:B,
        pA:rangeData(a, yrng.start, yrng.end),
        pB:rangeData(b, yrng.start, yrng.end),
        rows:cmpRows(A, B),
        start:rng.start, end:rng.end, days:A.days,
        yoyStart:yrng.start, yoyEnd:yrng.end,
        rngLabel:mode === "month" ? rng.start + " 整月（截至 " + rng.end + "）" : "最近 31 天"
      };
    }
    return {
      kind:"area", store:STORES[o.store] ? o.store : "wangjing", date:o.date || DEFAULT_DATE,
      data:dayData(STORES[o.store] ? o.store : "wangjing", o.date || DEFAULT_DATE)
    };
  }

  /* ================= 节假日 ================= */
  function aggList(list){
    if (!list.length) return {avgInflow:0, peakVal:0, inflowHours:HOURS.map(function(){ return 0; }), alarmTotal:0, days:0, scores:{total:0}};
    return {
      days:list.length,
      avgInflow:sumArr(list.map(function(x){ return x.inflowTotal; })) / list.length,
      peakVal:Math.max.apply(null, list.map(function(x){ return x.peakVal; })),
      inflowHours:HOURS.map(function(_, i){ return Math.round(avgArr(list.map(function(x){ return x.inflowHours[i]; }))); }),
      alarmTotal:Math.round(avgArr(list.map(function(x){ return x.alarmTotal; }))),
      scores:{
        total:Math.round(avgArr(list.map(function(x){ return x.scores.total; }))),
        traffic:Math.round(avgArr(list.map(function(x){ return x.scores.traffic; }))),
        alarm:Math.round(avgArr(list.map(function(x){ return x.scores.alarm; })))
      }
    };
  }

  function getHoliday(o){
    o = o || {};
    var store = STORES[o.store] ? o.store : "wangjing";
    var year = +o.year || 2026;
    var type = o.type === "workday" ? "workday" : "holiday";
    var days = yearDays(store, year);
    var hols = days.filter(function(x){ return x.isHoliday; });
    var works = days.filter(function(x){ return !x.isHoliday && x.date.getDay() >= 1 && x.date.getDay() <= 5; });
    var H = aggList(hols), W = aggList(works);
    var isHol = type !== "workday";
    var groups = (isHol ? hols : works).slice();
    if (!groups.length) groups = works.slice();
    var peak = groups.reduce(function(a, b){ return a.inflowTotal >= b.inflowTotal ? a : b; });

    /* 节假日同比：按各年份自身法定区间取数，按「日均进入人次」对比（各年假期天数不同，总量对比不可比） */
    var fest = FESTIVALS[year] || FESTIVALS[2026];
    var yoy = fest.map(function(r){
      var cur = rangeData(store, r[1], r[2]);
      var row = {
        name:r[0], start:r[1], end:r[2],
        cur:cur, curAvg:cur.inflowTotal / Math.max(1, cur.days),
        prev:null, prevStart:"", prevEnd:"", prevAvg:0, ch:null
      };
      var pr = festRange(year - 1, r[0]);
      if (pr){
        var prev = rangeData(store, pr[1], pr[2]);
        row.prevStart = pr[1]; row.prevEnd = pr[2];
        row.prev = prev;
        row.prevAvg = prev.inflowTotal / Math.max(1, prev.days);
        row.ch = pctOf(row.curAvg, row.prevAvg);
      }
      return row;
    });

    return {
      store:store, storeName:STORES[store].name, year:year, type:type, isHol:isHol,
      hols:hols, works:works, H:H, W:W, groups:groups, peak:peak,
      hourPeak:H.inflowHours.indexOf(Math.max.apply(null, H.inflowHours)),
      diffPct:pctOf(H.avgInflow, W.avgInflow),
      yoy:yoy
    };
  }

  /* ================= 格式化 ================= */
  function num(n){ return Math.round(n).toLocaleString("en-US"); }
  function one(n){ return (+n).toFixed(1); }
  function storeName(k){ return (STORES[k] || STORES.wangjing).name; }
  function storeShort(k){ return (STORES[k] || STORES.wangjing).short; }
  function starsHTML(score){
    var f = clamp(score, 0, 100) / 20, full = Math.floor(f), half = (f - full) >= 0.25;
    if (half && full < 5) return '<span class="on">' + "★".repeat(full) + '</span><i class="half">★</i><i>' + "★".repeat(4 - full) + '</i>';
    return '<span class="on">' + "★".repeat(full) + '</span><i>' + "★".repeat(5 - full) + '</i>';
  }
  /* KPI 基准判定：分档逻辑与判定词统一走字典 KPI_GRADE（ref±6），双端同源 */
  function gradeOf(v, ref){
    var g = window.AnalysisDict ? window.AnalysisDict.kpiGrade(v, ref) : null;
    if (g) {
      var map = { "优于基准": "g1", "达标": "g2", "接近基准": "g3", "需关注": "g4" };
      return { t: g.word, c: (g.level === "warn" || g.level === "bad") ? "bad" : "ok", lv: map[g.word] || "g2" };
    }
    if (v >= ref + 6) return {t:"优于基准", c:"ok", lv:"g1"};
    if (v >= ref) return {t:"达标", c:"ok", lv:"g2"};
    if (v >= ref - 6) return {t:"接近基准", c:"bad", lv:"g3"};
    return {t:"需关注", c:"bad", lv:"g4"};
  }
  function trendM(cur, prev, label){
    var p = pctOf(cur, prev), up = p >= 0;
    return '<div class="m-trend ' + (up ? 'up' : 'down') + '">' + (up ? '↑ ' : '↓ ') + Math.abs(p).toFixed(1) + '%<span class="cmp">' + label + '</span></div>';
  }
  function factM(text, sub){
    return '<div class="m-trend">' + text + (sub ? '<span class="cmp">' + sub + '</span>' : '') + '</div>';
  }
  /* 评分分级判定：统一走字典 SCORE_GRADE（≥85 良好 / ≥75 达标 / ≥65 偏低 / <65 需改善） */
  function scoreGradeOf(v){
    var g = (window.AnalysisDict && window.AnalysisDict.scoreGrade) ? window.AnalysisDict.scoreGrade(v) : null;
    if (!g){
      g = v >= 85 ? {level:"good", word:"良好"} : v >= 75 ? {level:"ok", word:"达标"} : v >= 65 ? {level:"warn", word:"偏低"} : {level:"bad", word:"需改善"};
    }
    var lv = {good:"g1", ok:"g2", warn:"g3", bad:"g4"}[g.level] || "g2";
    return { t:g.word, c:(g.level === "warn" || g.level === "bad") ? "bad" : "ok", lv:lv };
  }
  /* 高峰判定：统一走字典 PEAK_CAPACITY（> 近90天历史高峰 → 创近期新高；≤ → 客流平稳） */
  function capGrade(v, hp){
    return v > hp ? { t:"创近期新高", c:"bad", lv:"g4" } : { t:"客流平稳", c:"ok", lv:"g1" };
  }
  function scoreTitle(score, ref, unit){
    var g = scoreGradeOf(score);
    return '<span class="title-score ' + (g.c === 'bad' ? 'bad' : '') + '"><span class="ts-stars">' + starsHTML(score) + '</span><b>' + score + '</b><span class="ts-unit">' + (unit || "分") + ' · ' + g.t + '</span></span>';
  }
  function fmtVal(v, dec){ return dec ? one(v) : Math.round(v).toLocaleString("en-US"); }
  function rowVal(r, v){ return r.dec ? +(+v).toFixed(1) : Math.round(v); }

  /* ================= 图标 ================= */
  var ARU = '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M12 19V6"/><path d="M6 12l6-6 6 6"/></svg>';
  var ARD = '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v13"/><path d="M6 12l6 6 6-6"/></svg>';

  var ICONS = {
    people:'<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3.2"/><path d="M3 19c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16.5 5.6a3 3 0 0 1 0 5"/></svg>',
    clock:'<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"><circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3 2"/></svg>',
    target:'<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="8.5"/><circle cx="12" cy="12" r="4.5"/><circle cx="12" cy="12" r="1" fill="currentColor" stroke="none"/></svg>',
    clock18:'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"><circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3 2"/></svg>',
    star18:'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3.5l2.1 4.6 5 .7-3.6 3.5.9 5-4.4-2.4-4.4 2.4.9-5L4.9 8.8l5-.7z"/></svg>',
    trend18:'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 17l5-6 4 3 7-8"/><path d="M15 6h5v5"/></svg>',
    robot:'<svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4.5" y="8" width="15" height="11" rx="3.6"/><path d="M12 8V5.4"/><circle cx="12" cy="3.7" r="1.3"/><circle cx="9.2" cy="13" r="1.05" fill="currentColor" stroke="none"/><circle cx="14.8" cy="13" r="1.05" fill="currentColor" stroke="none"/><path d="M9.6 16.1h4.8"/><path d="M2.6 11.6v3.4M21.4 11.6v3.4"/></svg>',
    person:'<svg viewBox="0 0 24 26" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"><circle cx="12" cy="7" r="3.4"/><path d="M5 24c0-4.2 3.1-7.2 7-7.2s7 3 7 7.2"/></svg>',
    bag:'<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="4" y="7" width="12" height="9" rx="1"/><path d="M8 19h11a2 2 0 0 0 2-2v-6"/></svg>',
    move:'<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M13 4l-6 8h5l-1 8 6-9h-5z"/></svg>',
    wander:'<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M17 7a7 7 0 1 0 0 10"/><path d="M21 4v5h-5"/></svg>',
    star20:'<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l2.5 5 5.5.8-4 3.9 1 5.5L12 15l-5 3.2 1-5.5-4-3.9 5.5-.8z"/></svg>',
    ARU:ARU, ARD:ARD,
    rpChev:'<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M7 10l5 5 5-5"/></svg>',
    rpOrb:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4.5" y="8" width="15" height="11" rx="3.6"/><path d="M12 8V5.4"/><circle cx="12" cy="3.7" r="1.3"/><circle cx="9.2" cy="13" r="1.05" fill="currentColor" stroke="none"/><circle cx="14.8" cy="13" r="1.05" fill="currentColor" stroke="none"/><path d="M9.6 16.1h4.8"/><path d="M2.6 11.6v3.4M21.4 11.6v3.4"/></svg>'
  };

  /* ================= 导出 ================= */
  window.ReportData = {
    HOURS:HOURS,
    STORES:STORES,
    STORE_KEYS:STORE_KEYS,
    DEFAULT_DATE:DEFAULT_DATE,
    getStores:function(){
      return STORE_KEYS.map(function(k){
        var s = STORES[k];
        return {key:s.key, name:s.name, short:s.short, desc:s.desc};
      });
    },
    ref30:ref30Of, histPeak:histPeakOf,
    getDay:dayData,
    aggregate:aggregate,
    getRange:rangeData,
    getYearDays:yearDays,
    weekRange:weekRange,
    monthRange:monthRange,
    rangeOf:rangeOf,
    yoyRangeOf:yoyRangeOf,
    compare:compare,
    getHoliday:getHoliday,
    getSummary:getSummary,
    ICONS:ICONS,
    U:{
      pad2:pad2, ymd:ymd, parseYMD:parseYMD, addDays:addDays, addMonths:addMonths,
      fmtMD:fmtMD, weekdayCN:weekdayCN, isWeekend:isWeekend, clamp:clamp,
      pctOf:pctOf, sumArr:sumArr, avgArr:avgArr, shareOf:shareOf,
      num:num, one:one, storeName:storeName, storeShort:storeShort,
      starsHTML:starsHTML, gradeOf:gradeOf, scoreGradeOf:scoreGradeOf, capGrade:capGrade, scoreTitle:scoreTitle,
      trendM:trendM, factM:factM, fmtVal:fmtVal, rowVal:rowVal
    }
  };
})();
