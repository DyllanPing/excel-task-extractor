/* AI商企视界 2.3.0 —— 经营报表数据引擎
 * 静态原型数据：固定 seed 伪随机，同一门店 + 日期结果稳定。
 * 暴露 window.ReportData，页面只负责读参数、取数、写 DOM。
 */
(function () {
  "use strict";

  /* ================= 基础常量 ================= */
  var HOURS = ["09:00","10:00","11:00","12:00","13:00","14:00","15:00","16:00","17:00","18:00","19:00","20:00","21:00"];

  var BASE_STORES = {
    wangjing:     {key:"wangjing",     name:"望京SOHO旗舰店", short:"望京",   desc:"朝阳区望京 · 办公 + 社区混合商圈", base:124, cap:32},
    guomao:       {key:"guomao",       name:"国贸店",         short:"国贸",   desc:"朝阳区国贸 · 商务办公商圈",       base:114, cap:26},
    zhongguancun: {key:"zhongguancun", name:"中关村店",       short:"中关村", desc:"海淀区中关村 · 科技办公商圈",     base:98,  cap:22}
  };
  var BASE_KEYS = ["wangjing","guomao","zhongguancun"];

  /* 平台 / 总部跨企业只读：每个企业一套独立门店与客流基线，切换企业后指标随之变化 */
  var ENT_SCOPES = {
    E1001: [
      {key:"cs-wuyi",      name:"长沙果多美（五一广场店）", short:"五一广场", desc:"长沙芙蓉 · 核心商圈",   base:136, cap:31, perf:3},
      {key:"cs-meixi",     name:"长沙果多美（梅溪湖店）",   short:"梅溪湖",   desc:"长沙岳麓 · 社区商圈",   base:108, cap:24, perf:1},
      {key:"cs-hongxing",  name:"长沙果多美（红星店）",     short:"红星",     desc:"长沙雨花 · 批发商圈",   base:92,  cap:20, perf:-2}
    ],
    E1002: [
      {key:"wh-guanggu",   name:"武汉好又多（光谷店）",     short:"光谷",     desc:"武汉洪山 · 科技商圈",   base:158, cap:36, perf:5},
      {key:"wh-jiefang",   name:"武汉好又多（解放路店）",   short:"解放路",   desc:"武汉江汉 · 老城商圈",   base:126, cap:28, perf:0},
      {key:"wh-wangjiawan",name:"武汉好又多（王家湾店）",   short:"王家湾",   desc:"武汉汉阳 · 社区商圈",   base:101, cap:22, perf:-3}
    ],
    E1003: [
      {key:"nc-honggutan", name:"南昌旺旺（红谷滩店）",     short:"红谷滩",   desc:"南昌红谷滩 · 新城商圈", base:86,  cap:20, perf:-4},
      {key:"nc-bayi",      name:"南昌旺旺（八一广场店）",   short:"八一广场", desc:"南昌东湖 · 核心商圈",   base:74,  cap:18, perf:-6}
    ],
    E1004: [
      {key:"zz-jinshui",   name:"郑州家园（金水店）",       short:"金水",     desc:"郑州金水 · 生活商圈",   base:78,  cap:18, perf:-2},
      {key:"zz-erqi",      name:"郑州家园（二七店）",       short:"二七",     desc:"郑州二七 · 老城商圈",   base:66,  cap:15, perf:-5}
    ],
    E1005: [
      {key:"kx-yuelu",     name:"开心每一天（岳麓店）",     short:"岳麓",     desc:"长沙岳麓 · 大学城商圈", base:71,  cap:17, perf:-1},
      {key:"kx-furong",    name:"开心每一天（芙蓉店）",     short:"芙蓉",     desc:"长沙芙蓉 · 社区商圈",   base:60,  cap:14, perf:-4}
    ],
    E1006: [
      {key:"hf-shushan",   name:"合肥鲜丰（蜀山店）",       short:"蜀山",     desc:"合肥蜀山 · 科技商圈",   base:96,  cap:22, perf:2},
      {key:"hf-baohe",     name:"合肥鲜丰（包河店）",       short:"包河",     desc:"合肥包河 · 社区商圈",   base:83,  cap:19, perf:-1}
    ]
  };

  /* 保持对象 / 数组引用稳定，页面里缓存的 RD.STORES、RD.STORE_KEYS 始终指向最新数据域 */
  var STORES = {};
  var STORE_KEYS = [];
  var scopeEntId = "";
  var DEFAULT_DATE = "2026-10-19";

  function baseList(){
    return BASE_KEYS.map(function(k){ return BASE_STORES[k]; });
  }
  function fillScope(list){
    Object.keys(STORES).forEach(function(k){ delete STORES[k]; });
    STORE_KEYS.length = 0;
    list.forEach(function(s){ STORES[s.key] = s; STORE_KEYS.push(s.key); });
  }

  /* 切换企业数据域：报表页在初始化与切换企业时调用 */
  function setScope(entId){
    var list = ENT_SCOPES[entId];
    fillScope(list || baseList());
    scopeEntId = list ? entId : "";
    return STORE_KEYS[0];
  }
  fillScope(baseList());

  /* 从 URL / 会话推断当前企业；仅平台、总部账号会落到企业数据域 */
  function detectEnt(){
    try {
      var q = new URLSearchParams(location.search);
      var role = q.get("role") || localStorage.getItem("vbw-proto-role") || "enterprise";
      if (role === "county") role = "city";
      if (role !== "platform" && role !== "supervisor") return "";
      var id = q.get("ent");
      if (!id){ try { id = sessionStorage.getItem("vbw-patrol-ent-" + role); } catch (e) {} }
      if (!id || id === "all") return "E1001";
      return ENT_SCOPES[id] ? id : "E1001";
    } catch (e){ return ""; }
  }

  /* 报表页店铺下拉按当前企业数据域重建 */
  function buildStoreMenu(wrap){
    var menu = wrap && wrap.querySelector(".sel-menu");
    if (!menu) return;
    menu.innerHTML = STORE_KEYS.map(function(k){
      var s = STORES[k];
      return '<div class="sel-opt" data-store="' + s.key + '">' + s.name + '</div>';
    }).join("");
  }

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

  /* 2025 / 2026 法定节假日（简化版） */
  var HOLIDAY_SET = {};
  (function(){
    var ranges = [
      ["2026-01-01","2026-01-03"],["2026-02-17","2026-02-23"],["2026-04-04","2026-04-06"],
      ["2026-05-01","2026-05-05"],["2026-06-19","2026-06-21"],["2026-09-25","2026-09-27"],["2026-10-01","2026-10-08"],
      ["2025-01-01","2025-01-01"],["2025-01-28","2025-02-04"],["2025-04-04","2025-04-06"],
      ["2025-05-01","2025-05-05"],["2025-05-31","2025-06-02"],["2025-10-01","2025-10-08"]
    ];
    ranges.forEach(function(r){
      var cur = parseYMD(r[0]), end = parseYMD(r[1]);
      while (cur <= end){ HOLIDAY_SET[ymd(cur)] = 1; cur = addDays(cur, 1); }
    });
  })();

  /* ================= 单日数据 ================= */
  var dayCache = {};
  function dayData(storeKey, dateStr){
    storeKey = STORES[storeKey] ? storeKey : STORE_KEYS[0];
    dateStr = dateStr || DEFAULT_DATE;
    var ck = storeKey + "|" + dateStr;
    if (dayCache[ck]) return dayCache[ck];
    var st = STORES[storeKey];
    var d = parseYMD(dateStr), r = rngOf(hashStr(ck));
    var wd = d.getDay();
    var wf = [1.14,0.84,0.86,0.89,0.92,1.03,1.18][wd];
    var mf = [0.90,0.82,0.96,1.00,1.03,1.00,1.12,1.10,1.00,0.94,0.88,0.92][d.getMonth()];
    var isHol = !!HOLIDAY_SET[dateStr];
    var hol = isHol ? 1.32 : 1;
    var wk = Math.floor((d - new Date(d.getFullYear(), 0, 1)) / 604800000);
    var wave = 1 + 0.035 * Math.sin(wk * 1.7 + (storeKey === "guomao" ? 0.9 : storeKey === "zhongguancun" ? 1.8 : 0));
    var enter = Math.max(38, Math.round(st.base * wf * mf * hol * wave * (0.91 + r() * 0.18)));
    var rate = clamp(0.795 + (r() - 0.5) * 0.07 + (isHol ? 0.045 : 0), 0.74, 0.91);
    var pass = Math.round(enter / rate);
    rate = enter / pass;
    var dedup = Math.round(enter * clamp(0.735 + (r() - 0.5) * 0.05, 0.70, 0.78));
    var repeat = Math.round(dedup * (0.19 + r() * 0.08));

    var hourW = [0.045,0.085,0.115,0.085,0.07,0.075,0.085,0.09,0.095,0.105,0.09,0.055,0.03].map(function(v, i){
      var w = v;
      if (isHol && i >= 2 && i <= 6) w *= 1.35;
      if (!isHol && wd >= 1 && wd <= 5 && (i === 3 || i === 9)) w *= 1.18;
      if (wd === 0 || wd === 6) w *= (i >= 2 && i <= 7) ? 1.15 : 0.9;
      return w * (0.9 + r() * 0.2);
    });
    var hours = allocate(enter, hourW);
    var peakVal = Math.max.apply(null, hours), peakIdx = hours.indexOf(peakVal);

    var shares = REGION_DEFS.map(function(x){ return x.share * (0.94 + r() * 0.12); });
    var regionCounts = allocate(dedup, shares);
    var regions = REGION_DEFS.map(function(x, i){
      var stay = +(x.stay * (0.9 + r() * 0.18)).toFixed(1);
      return {name:x.name, key:x.key, cam:x.cam, count:regionCounts[i], share:shareOf(regionCounts[i], dedup), stay:stay,
        tag:stay < 2 ? "short" : (stay > 7 ? "long" : "ok")};
    });
    var stayAvg = sumArr(regions.map(function(x){ return x.count * x.stay; })) / Math.max(1, dedup);

    var male = Math.round(dedup * (0.48 + (r() - 0.5) * 0.08));
    var female = dedup - male;
    var ageW = [0.24,0.38,0.21,0.11,0.06].map(function(v){ return v * (0.9 + r() * 0.2); });
    var ageC = allocate(dedup, ageW);
    var ages = [
      {k:"26–35 岁", n:ageC[1]}, {k:"18–25 岁", n:ageC[0]}, {k:"36–45 岁", n:ageC[2]},
      {k:"46 岁以上", n:ageC[3]}, {k:"18 岁以下", n:ageC[4]}
    ];
    var newC = Math.round(dedup * (0.55 + r() * 0.14));

    var queuePeak = clamp(Math.round(enter / 17 + (r() - 0.5) * 2.4), 2, 10);
    var waitMin = +(1.2 + queuePeak * 0.4 + r() * 0.5).toFixed(1);
    var timeout = Math.max(0, Math.round((waitMin - 3) * 1.6 + (queuePeak - 5) * 0.5));
    var qScore = clamp(Math.round(100 - timeout * 5 - Math.max(0, queuePeak - 5) * 3.5 - Math.max(0, waitMin - 3) * 4), 45, 98);

    var envN = 2 + Math.round(r() * 5);
    var envNames = {yiwu:"物品遗留", yidong:"人员走动", paihuai:"长时间徘徊", zhengjie:"整洁检查"};
    var envTypes = ["yiwu","yidong","paihuai","zhengjie"];
    var envEvents = [];
    for (var e = 0; e < envN; e++){
      var t = Math.round(8.5 * 60 + r() * 11.5 * 60);
      var ty = envTypes[Math.floor(r() * 4)];
      envEvents.push({min:t, time:pad2(Math.floor(t / 60)) + ":" + pad2(t % 60), type:ty, typeName:envNames[ty],
        region:["入口区","主展区","试用区","收银区"][Math.floor(r() * 4)], done:e < envN - 1 || r() > 0.45});
    }
    envEvents.sort(function(a, b){ return a.min - b.min; });
    var envCounts = {yiwu:0, yidong:0, paihuai:0, zhengjie:0};
    envEvents.forEach(function(x){ envCounts[x.type]++; });
    var perf = st.perf || 0;
    var clean = clamp(84 + Math.round(r() * 12) + perf, 70, 98);

    var traffic = clamp(Math.round(86 + (enter / (st.base * mf) - 1) * 35) + perf, 45, 99);
    var conv = clamp(Math.round(60 + rate * 30) + perf, 45, 99);
    var total = Math.round(traffic * 0.3 + qScore * 0.25 + clean * 0.2 + conv * 0.25);

    var obj = {
      store:storeKey, iso:dateStr, date:d, weekday:weekdayCN(d), isHoliday:isHol,
      enter:enter, dedup:dedup, repeat:repeat, pass:pass, rate:rate * 100, stayAvg:stayAvg,
      male:male, female:female, newC:newC, oldC:dedup - newC, ages:ages,
      hours:hours, peakVal:peakVal, peakIdx:peakIdx,
      regions:regions, queuePeak:queuePeak, waitMin:waitMin, timeout:timeout, capacity:st.cap,
      envEvents:envEvents, envCounts:envCounts, clean:clean,
      scores:{traffic:traffic, queue:qScore, clean:clean, conv:conv, total:total}
    };
    dayCache[ck] = obj;
    return obj;
  }

  /* ================= 区间数据 ================= */
  function rangeData(storeKey, startStr, endStr){
    var s = parseYMD(startStr), e = parseYMD(endStr), list = [], cur = new Date(s.getTime());
    while (cur <= e){ list.push(dayData(storeKey, ymd(cur))); cur = addDays(cur, 1); }
    if (!list.length) list.push(dayData(storeKey, startStr));
    var enter = sumArr(list.map(function(x){ return x.enter; }));
    var dedup = sumArr(list.map(function(x){ return x.dedup; }));
    var repeat = sumArr(list.map(function(x){ return x.repeat; }));
    var pass = sumArr(list.map(function(x){ return x.pass; }));
    var ages = [0,0,0,0,0];
    list.forEach(function(x){ x.ages.forEach(function(a, i){ ages[i] += a.n; }); });
    var regions = REGION_DEFS.map(function(def, i){
      var cnt = 0, stw = 0;
      list.forEach(function(x){ cnt += x.regions[i].count; stw += x.regions[i].count * x.regions[i].stay; });
      var stay = cnt ? +(stw / cnt).toFixed(1) : def.stay;
      return {name:def.name, key:def.key, cam:def.cam, count:cnt, share:shareOf(cnt, dedup), stay:stay,
        tag:stay < 2 ? "short" : (stay > 7 ? "long" : "ok")};
    });
    var hours = HOURS.map(function(_, i){ return Math.round(avgArr(list.map(function(x){ return x.hours[i]; }))); });
    var envEvents = [];
    list.forEach(function(x){ envEvents = envEvents.concat(x.envEvents); });
    var envCounts = {yiwu:0, yidong:0, paihuai:0, zhengjie:0};
    envEvents.forEach(function(x){ envCounts[x.type]++; });
    return {
      list:list, days:list.length, start:startStr, end:endStr,
      enter:enter, dedup:dedup, repeat:repeat, pass:pass, rate:shareOf(enter, pass),
      stayAvg:sumArr(regions.map(function(x){ return x.count * x.stay; })) / Math.max(1, dedup),
      male:sumArr(list.map(function(x){ return x.male; })),
      female:sumArr(list.map(function(x){ return x.female; })),
      newC:sumArr(list.map(function(x){ return x.newC; })),
      ages:ages, regions:regions, hours:hours,
      queuePeak:Math.max.apply(null, list.map(function(x){ return x.queuePeak; })),
      waitMin:+avgArr(list.map(function(x){ return x.waitMin; })).toFixed(1),
      timeout:sumArr(list.map(function(x){ return x.timeout; })),
      clean:Math.round(avgArr(list.map(function(x){ return x.clean; }))),
      envEvents:envEvents, envCounts:envCounts,
      scores:{
        traffic:Math.round(avgArr(list.map(function(x){ return x.scores.traffic; }))),
        queue:Math.round(avgArr(list.map(function(x){ return x.scores.queue; }))),
        clean:Math.round(avgArr(list.map(function(x){ return x.scores.clean; }))),
        conv:Math.round(avgArr(list.map(function(x){ return x.scores.conv; }))),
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
    storeId = STORES[storeId] ? storeId : STORE_KEYS[0];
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
    var scoreSum = {traffic:0, queue:0, clean:0, conv:0, total:0};
    var months = [];
    for (var m = 0; m < 12; m++){
      var list = days.filter(function(x){ return x.date.getMonth() === m; });
      months.push({
        m:m,
        enter:sumArr(list.map(function(x){ return x.enter; })),
        days:list.length,
        clean:Math.round(avgArr(list.map(function(x){ return x.clean; }))),
        score:Math.round(avgArr(list.map(function(x){ return x.scores.total; })))
      });
      list.forEach(function(x){ for (var k in scoreSum) scoreSum[k] += x.scores[k]; });
    }
    for (var k in scoreSum) scoreSum[k] = Math.round(scoreSum[k] / Math.max(1, days.length));
    var prevDays = yearDays(storeId, y - 1);
    var total = sumArr(months.map(function(x){ return x.enter; }));
    var peak = months.reduce(function(a, b){ return a.enter >= b.enter ? a : b; });
    var low = months.reduce(function(a, b){ return a.enter <= b.enter ? a : b; });
    var peakDay = maxBy(days, function(x){ return x.enter; });
    var quarters = [0,1,2,3].map(function(q){
      var sum = 0, cnt = 0;
      months.forEach(function(x){ if (Math.floor(x.m / 3) === q){ sum += x.enter; cnt += x.days; } });
      return {n:"Q" + (q + 1), sum:sum, cnt:cnt};
    });
    return {
      period:"year", year:y, days:days, months:months, total:total,
      prevTotal:sumArr(prevDays.map(function(x){ return x.enter; })),
      peak:peak, low:low, peakDay:peakDay, quarters:quarters, scores:scoreSum
    };
  }

  /* ================= 总览摘要（静态实时） ================= */
  function getSummary(storeId, dateStr){
    storeId = STORES[storeId] ? storeId : STORE_KEYS[0];
    dateStr = dateStr || DEFAULT_DATE;
    var d = dayData(storeId, dateStr);
    var prev = dayData(storeId, ymd(addDays(parseYMD(dateStr), -1)));
    var st = STORES[storeId], s = d.scores;

    var dims = [
      {name:"客流健康", v:s.traffic, ref:80, reason:"全天 " + d.enter + " 人次、高峰 " + d.peakVal + " 人/小时", sug:"门口多摆指引和促销，把路过的客人请进店"},
      {name:"排队体验", v:s.queue, ref:75, reason:"高峰排队 " + d.queuePeak + " 人、平均等待 " + one(d.waitMin) + " 分钟、等待超 3 分钟 " + d.timeout + " 次", sug:"11:30–12:30 多安排 1 名收银，引导顾客自助结账"},
      {name:"环境整洁", v:s.clean, ref:85, reason:"异常提醒 " + d.envEvents.length + " 条、整洁度 " + d.clean + " 分", sug:"闭店前多检查一遍主展区和收银区"},
      {name:"进店率", v:+one(d.rate), ref:80, reason:"进店率 " + one(d.rate) + "%（" + d.enter + "/" + d.pass + "）", sug:"门口增加爆款陈列和到店礼，提高进店率"}
    ];
    var worst = dims.slice().sort(function(a, b){ return a.v - b.v; })[0];
    var below = dims.filter(function(x){ return x.v < x.ref; });
    var comment = below.length ? (below.length > 1 ? "是主要短板" : "是唯一未达标项") : "各项均达标";
    var advice = below.length
      ? "<b>建议</b> " + worst.sug + "，预计" + worst.name + "分回升至 " + Math.min(99, Math.max(worst.ref + 3, worst.v + 10)) + "，综合分同步回到 " + Math.min(99, s.total + 3) + " 分。"
      : "<b>建议</b> 保持当前排班与陈列节奏，把高峰时段的动作固化为标准。";
    var tp = pctOf(d.enter, prev.enter), tup = tp >= 0;
    var better = clamp(Math.round(50 + (s.total - 75) * 2.5), 30, 96);

    return {
      store:storeId, storeName:st.name, date:dateStr, weekday:weekdayCN(d.date), isHoliday:d.isHoliday,
      total:s.total, stars:starsHTML(s.total), better:better,
      dims:dims, worst:worst, below:below.length, comment:comment, advice:advice,
      tp:tp, tup:tup,
      insight:"客流 <b>" + (tup ? "+" : "") + one(tp) + "%</b> " + (tup ? "表现良好" : "有所回落") +
        "；<b>" + worst.name + " " + worst.v + " 分" + (worst.v < worst.ref ? "偏低" : "达标") + "</b>——" +
        worst.reason + "，" + comment + "。",
      kpis:[
        {n:"客流健康", v:s.traffic, u:"分", ref:80, ic:"blue",   svg:ICONS.people},
        {n:"排队体验", v:s.queue,   u:"分", ref:75, ic:"orange", svg:ICONS.clock18},
        {n:"环境整洁", v:s.clean,   u:"分", ref:85, ic:"teal",   svg:ICONS.star18},
        {n:"进店率",   v:one(d.rate), u:"%", ref:80, ic:"purple", svg:ICONS.trend18}
      ],
      realtime:{
        inStore:Math.round(d.capacity * 0.7),
        queue:Math.min(5, d.queuePeak),
        hour:d.hours[Math.min(11, d.hours.length - 1)],
        total:d.dedup, capacity:d.capacity,
        waitMin:d.waitMin, rate:d.rate,
        diff:Math.round((d.enter - prev.enter) / 6),
        up:(d.enter - prev.enter) >= 0
      },
      feed:[
        {dot:"blue",   time:"10:44", txt:"入口区进入 1 人"},
        {dot:"orange", time:"10:43", txt:"收银区排队 +1"},
        {dot:"gray",   time:"10:41", txt:"主展区离开 1 人"}
      ]
    };
  }

  /* ================= 对比 ================= */
  function cmpRows(A, B){
    return [
      {name:"综合评分", unit:"分",   a:A.scores.total, b:B.scores.total, better:"high"},
      {name:"总人次",   unit:"人",   a:A.enter,        b:B.enter,        better:"high"},
      {name:"实际到店", unit:"人",   a:A.dedup,        b:B.dedup,        better:"high"},
      {name:"进店率",   unit:"%",    a:A.rate,         b:B.rate,         dec:1, better:"high"},
      {name:"平均停留", unit:"分钟", a:A.stayAvg,      b:B.stayAvg,      dec:1, better:"high"},
      {name:"高峰排队", unit:"人",   a:A.queuePeak,    b:B.queuePeak,    better:"low"},
      {name:"环境整洁", unit:"分",   a:A.clean,        b:B.clean,        better:"high"}
    ];
  }

  function compare(kind, o){
    o = o || {};
    if (kind === "store"){
      var a = STORES[o.a] ? o.a : STORE_KEYS[0];
      var b = STORES[o.b] ? o.b : (STORE_KEYS[1] || STORE_KEYS[0]);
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
    var store = STORES[o.store] ? o.store : STORE_KEYS[0];
    var areaDate = o.date || DEFAULT_DATE;
    var scope = o.scope || "all";
    var d = dayData(store, areaDate);
    var rows = d.regions.filter(function(r){
      if (scope === "main" || scope === "front") return r.key === "entry" || r.key === "main";
      if (scope === "cash" || scope === "cashier") return r.key === "cash" || r.key === "rest";
      if (scope === "main_only") return r.key === "main";
      if (scope === "cash_only") return r.key === "cash";
      return true;
    });
    return {
      kind:"area", store:store, date:areaDate, scope:scope, data:d, rows:rows,
      hot:rows.reduce(function(x, y){ return x.count >= y.count ? x : y; }),
      cold:rows.reduce(function(x, y){ return x.count <= y.count ? x : y; }),
      longStay:rows.reduce(function(x, y){ return x.stay >= y.stay ? x : y; }),
      maxR:Math.max.apply(null, rows.map(function(r){ return r.count; })),
      total:sumArr(rows.map(function(r){ return r.count; }))
    };
  }

  /* ================= 节假日 ================= */
  function aggList(list){
    if (!list.length) return {avgEnter:0, rate:0, hours:HOURS.map(function(){ return 0; }), clean:0, days:0, scores:{total:0}};
    return {
      days:list.length,
      avgEnter:sumArr(list.map(function(x){ return x.enter; })) / list.length,
      rate:avgArr(list.map(function(x){ return x.rate; })),
      hours:HOURS.map(function(_, i){ return Math.round(avgArr(list.map(function(x){ return x.hours[i]; }))); }),
      clean:Math.round(avgArr(list.map(function(x){ return x.clean; }))),
      scores:{
        total:Math.round(avgArr(list.map(function(x){ return x.scores.total; }))),
        queue:Math.round(avgArr(list.map(function(x){ return x.scores.queue; })))
      }
    };
  }

  function getHoliday(o){
    o = o || {};
    var store = STORES[o.store] ? o.store : STORE_KEYS[0];
    var year = +o.year || 2026;
    var type = o.type === "workday" ? "workday" : "holiday";
    var days = yearDays(store, year);
    var hols = days.filter(function(x){ return x.isHoliday; });
    var works = days.filter(function(x){ return !x.isHoliday && x.date.getDay() >= 1 && x.date.getDay() <= 5; });
    var H = aggList(hols), W = aggList(works);
    var isHol = type !== "workday";
    var groups = (isHol ? hols : works).slice();
    if (!groups.length) groups = works.slice();
    var peak = groups.reduce(function(a, b){ return a.enter >= b.enter ? a : b; });

    var ranges = [["元旦","01-01","01-03"],["春节","02-17","02-23"],["清明","04-04","04-06"],["五一","05-01","05-05"],["端午","06-19","06-21"],["十一","10-01","10-08"]];
    var yoy = ranges.map(function(r){
      var s = year + "-" + r[1], e = year + "-" + r[2];
      var ps = (year - 1) + "-" + r[1], pe = (year - 1) + "-" + r[2];
      var cur = rangeData(store, s, e), prev = rangeData(store, ps, pe);
      return {name:r[0], start:s, end:e, prevStart:ps, prevEnd:pe, cur:cur, prev:prev, ch:pctOf(cur.enter, prev.enter)};
    });

    return {
      store:store, storeName:STORES[store].name, year:year, type:type, isHol:isHol,
      hols:hols, works:works, H:H, W:W, groups:groups, peak:peak,
      hourPeak:H.hours.indexOf(Math.max.apply(null, H.hours)),
      diffPct:pctOf(H.avgEnter, W.avgEnter),
      yoy:yoy
    };
  }

  /* ================= 格式化 ================= */
  function num(n){ return Math.round(n).toLocaleString("en-US"); }
  function one(n){ return (+n).toFixed(1); }
  function storeName(k){ return (STORES[k] || STORES[STORE_KEYS[0]]).name; }
  function storeShort(k){ return (STORES[k] || STORES[STORE_KEYS[0]]).short; }
  function starsHTML(score){
    var f = clamp(score, 0, 100) / 20, full = Math.floor(f), half = (f - full) >= 0.25;
    if (half && full < 5) return '<span class="on">' + "★".repeat(full) + '</span><i class="half">★</i><i>' + "★".repeat(4 - full) + '</i>';
    return '<span class="on">' + "★".repeat(full) + '</span><i>' + "★".repeat(5 - full) + '</i>';
  }
  function gradeOf(v, ref){
    if (v >= ref + 6) return {t:"良好", c:"ok", lv:"g1"};
    if (v >= ref) return {t:"达标", c:"ok", lv:"g2"};
    if (v >= ref - 6) return {t:"偏低", c:"bad", lv:"g3"};
    return {t:"偏弱", c:"bad", lv:"g4"};
  }
  function trendM(cur, prev, label){
    var p = pctOf(cur, prev), up = p >= 0;
    return '<div class="m-trend ' + (up ? 'up' : 'down') + '">' + (up ? '↑ ' : '↓ ') + Math.abs(p).toFixed(1) + '%<span class="cmp">' + label + '</span></div>';
  }
  function factM(text, sub){
    return '<div class="m-trend">' + text + (sub ? '<span class="cmp">' + sub + '</span>' : '') + '</div>';
  }
  function scoreTitle(score, ref, unit){
    var g = gradeOf(score, ref);
    return '<span class="title-score ' + (g.c === 'bad' ? 'bad' : '') + '"><span class="ts-stars">' + starsHTML(score) + '</span><b>' + score + '</b><span class="ts-unit">' + (unit || "分") + ' · ' + g.t + '</span></span>';
  }
  function fmtVal(v, dec){ return dec ? one(v) : Math.round(v).toLocaleString("en-US"); }
  function rowVal(r, v){ return r.dec ? +(+v).toFixed(1) : Math.round(v); }

  /* ================= 图标 ================= */
  var ARU = '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M12 19V6"/><path d="M6 12l6-6 6 6"/></svg>';
  var ARD = '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v13"/><path d="M6 12l6 6 6-6"/></svg>';

  var ICONS = {
    people:'<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3.2"/><path d="M3 19c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16.5 5.6a3 3 0 0 1 0 5"/></svg>',
    repeat:'<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 10a8 8 0 0 1 13.6-4.6L20 8"/><path d="M20 4v4h-4"/><path d="M20 14a8 8 0 0 1-13.6 4.6L4 16"/><path d="M4 20v-4h4"/></svg>',
    pass:'<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="7" cy="5" r="1.6"/><path d="M7 8v6l3 3"/><path d="M7 10h4"/><path d="M15 8h5M17.5 5.5 20 8l-2.5 2.5"/></svg>',
    rate:'<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="8.5"/><path d="M8.5 15.5 15.5 8.5"/><circle cx="9.5" cy="9.5" r="1.4"/><circle cx="14.5" cy="14.5" r="1.4"/></svg>',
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
    rpChev:'<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M7 10l5 5 5-5"/></svg>'
  };

  /* ================= 导出 ================= */
  window.ReportData = {
    HOURS:HOURS,
    STORES:STORES,
    STORE_KEYS:STORE_KEYS,
    DEFAULT_DATE:DEFAULT_DATE,
    ENT_SCOPES:ENT_SCOPES,
    setScope:setScope,
    detectEnt:detectEnt,
    buildStoreMenu:buildStoreMenu,
    scope:function(){ return scopeEntId; },
    getStores:function(){
      return STORE_KEYS.map(function(k){
        var s = STORES[k];
        return {key:s.key, name:s.name, short:s.short, desc:s.desc, base:s.base, cap:s.cap};
      });
    },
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
      starsHTML:starsHTML, gradeOf:gradeOf, scoreTitle:scoreTitle,
      trendM:trendM, factM:factM, fmtVal:fmtVal, rowVal:rowVal
    }
  };
})();
