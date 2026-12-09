/* AI商企视界 · 原型数据来源标记（DataSource）
 *
 * 目的：让原型里每个字段都能说清「后端有没有」，并提供评审用的「仅真实数据」模式。
 * 契约：字段许可集与 D3 禁止字段见 产品/DATA-CONTRACT.md；
 *       校验脚本：产品/.trae/skills/bizvision-data-contract/scripts/check-data-contract.js
 *
 * 用法：
 *   - 页面在 report-data.js 之前引入本文件
 *   - 开启仅真实数据模式：URL 追加 ?ds=real（或页面内 window.DS_MODE = "real"）
 *   - 取数：DS.feed(list) / DS.visible("feed")
 */
(function () {
  "use strict";

  /* 字段 → 可得性。只登记报表页实际使用的字段，新增字段必须先在 DATA-CONTRACT.md 登记。 */
  var MANIFEST = {
    /* D1：后端真实存在（traffic_device_hourly / ai_alarm_info） */
    inflowTotal: "D1", outflowTotal: "D1", netFlow: "D1",
    inflowHours: "D1", outflowHours: "D1",
    peakVal: "D1", peakIdx: "D1", peakHour: "D1",
    alarmCounts: "D1", person_gather: "D1", invade: "D1", alarmTotal: "D1",
    /* D2：由 D1 派生（口径见 DATA-CONTRACT §4） */
    ref30: "D2", histPeak: "D2", scores: "D2",
    trafficScore: "D2", alarmScore: "D2", totalScore: "D2",
    avgInflow: "D2", diffPct: "D2", days: "D2", months: "D2", quarters: "D2", yoy: "D2",
    /* D3：原型演示内容，后端无对应数据源 */
    feed: "D3"
  };

  var mode = (function () {
    try {
      var q = String(window.location.search || "");
      if (/[?&]ds=real\b/.test(q)) return "real";
    } catch (e) {}
    if (window.DS_MODE === "real") return "real";
    return "demo";
  })();

  function isRealOnly() { return mode === "real"; }

  function levelOf(field) { return MANIFEST[field] || "D2"; }

  /* D3 字段在「仅真实数据」模式下不展示；其余照常 */
  function visible(field) { return !(isRealOnly() && levelOf(field) === "D3"); }

  /* 列表类演示数据：仅真实数据模式下返回空数组，调用方自然不渲染 */
  function feed(list) { return visible("feed") ? (list || []) : []; }

  function banner() {
    if (!isRealOnly() || typeof document === "undefined") return;
    var el = document.createElement("div");
    el.setAttribute("data-ds-banner", "1");
    el.style.cssText = "position:fixed;right:16px;bottom:16px;z-index:9999;padding:8px 12px;" +
      "border-radius:8px;background:#1f2329;color:#fff;font-size:12px;line-height:1.5;opacity:.9";
    el.textContent = "仅真实数据模式 · 已隐藏无后端数据来源的演示内容";
    document.body.appendChild(el);
  }

  /* 供校验脚本 / 联调导出：全部字段与等级 */
  function fields() {
    return Object.keys(MANIFEST).map(function (k) { return { field: k, level: MANIFEST[k] }; });
  }

  window.DataSource = {
    mode: mode,
    isRealOnly: isRealOnly,
    levelOf: levelOf,
    visible: visible,
    feed: feed,
    banner: banner,
    fields: fields
  };

  if (typeof document !== "undefined") {
    if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", banner);
    else banner();
  }
})();
