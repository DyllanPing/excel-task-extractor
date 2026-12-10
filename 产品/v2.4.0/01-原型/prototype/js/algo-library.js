/* AI商企视界 2.4.0 —— 统一算法库
 * 视频监控算法配置与巡检管家告警列表共用同一份算法字典，避免两处算法名称 / ID / 能力口径不一致。
 * 使用：<script src="../js/algo-library.js"></script>（须在页面业务脚本之前）
 */
(function () {
    "use strict";

    /* 算法分组：视频监控抽屉按分组展示，告警列表按同一字典生成筛选项 */
    var GROUPS = [
        { key: "biz", name: "经营分析智能", cap: "客流与排队数据进入经营报表", algos: ["queue", "zone"] },
        { key: "env", name: "环境事件智能", cap: "物品遗留 / 人员走动 / 长时间徘徊 / 整洁检查 · 店内环境分析", algos: ["left", "move", "wander", "clean"] },
        { key: "compliance", name: "门店合规智能", cap: "口罩 / 垃圾满溢 / 人员离岗 / 地面湿滑 · 门店合规检查", algos: ["mask", "trash", "leave", "wet"] }
    ];

    var ALGOS = {
        queue: {
            name: "排队超时", cap: "排队长度统计 · 人员分析报表", group: "biz", alarm: false,
            shape: "polygon", dur: 5, durLabel: "持续时长",
            bg: "#edf2ff", color: "#2d68f6",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="9" cy="8" r="3.2"/><path d="M3 19c0-3.3 2.7-6 6-6s6 2.7 6 6"/><circle cx="17.5" cy="9.5" r="2.5"/><path d="M15 19c.3-2.6 1.8-4.5 4.5-4.9"/></svg>'
        },
        zone: {
            name: "区域统计", cap: "客流统计（检测线） · 客流分析报表", group: "biz", alarm: false,
            shape: "line", dur: 0, mustDraw: true,
            bg: "#e7f7f4", color: "#0e9c8a",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 6l5-2 6 2 5-2v14l-5 2-6-2-5 2z"/><path d="M9 4v14M15 6v14"/></svg>'
        },
        left: {
            name: "遗留检测", cap: "物品滞留上报 · 店内环境分析", group: "env", alarm: true,
            shape: "polygon", dur: 10, durLabel: "滞留时长",
            bg: "#fff4e6", color: "#b45309",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="4" y="7" width="16" height="12" rx="2"/><path d="M9 7a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2"/><path d="M4 12h16"/></svg>'
        },
        move: {
            name: "移动侦测", cap: "非营业时段移动 · 店内环境分析", group: "env", alarm: true,
            shape: "polygon", dur: 0, fullOnly: true,
            bg: "#f3efff", color: "#7c5cff",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="13" cy="5" r="2"/><path d="M12 9l-3 3 3 3 1 5"/><path d="M9 12l-4 1M13 12l4 2"/></svg>'
        },
        wander: {
            name: "徘徊检测", cap: "区域内长时间停留 · 店内环境分析", group: "env", alarm: true,
            shape: "polygon", dur: 3, durLabel: "停留时长",
            bg: "#e9f8ef", color: "#15803d",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="12" r="8"/><path d="M12 7v5l3 2"/></svg>'
        },
        clean: {
            name: "整洁检测", cap: "桌面/地面整洁度 · 店内环境分析", group: "env", alarm: true,
            shape: "polygon", dur: 0,
            bg: "#fdeeec", color: "#c2413a",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 3l1.8 4.2L18 9l-4.2 1.8L12 15l-1.8-4.2L6 9l4.2-1.8z"/><path d="M18 15l.9 2.1 2.1.9-2.1.9-.9 2.1-.9-2.1-2.1-.9 2.1-.9z"/></svg>'
        },
        mask: {
            name: "未佩戴口罩识别", cap: "员工/顾客口罩佩戴检测 · 门店合规", group: "compliance", alarm: true,
            shape: "polygon", dur: 0,
            bg: "#eaf4ff", color: "#1f6fd1",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 9c3-2 5-2 8-2s5 0 8 2v3c0 4-3.6 7-8 7s-8-3-8-7z"/><path d="M4 12h16"/></svg>'
        },
        trash: {
            name: "垃圾桶满溢识别", cap: "垃圾桶容量检测 · 门店合规", group: "compliance", alarm: true,
            shape: "polygon", dur: 5, durLabel: "持续时长",
            bg: "#fff1e8", color: "#c2570c",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M6 8h12l-1.2 12H7.2z"/><path d="M9 8V6h6v2"/><path d="M10 12v5M14 12v5"/></svg>'
        },
        leave: {
            name: "人员离岗识别", cap: "岗位区域人员检测 · 门店合规", group: "compliance", alarm: true,
            shape: "polygon", dur: 10, durLabel: "离岗时长",
            bg: "#f2f0ff", color: "#6d4ee0",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="7" r="3"/><path d="M6 20c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M17 4l4 4M21 4l-4 4"/></svg>'
        },
        wet: {
            name: "地面湿滑识别", cap: "地面水渍检测 · 门店合规", group: "compliance", alarm: true,
            shape: "polygon", dur: 0,
            bg: "#e8f6fb", color: "#0b7ea8",
            icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 3c3 4 5 6.5 5 9a5 5 0 0 1-10 0c0-2.5 2-5 5-9z"/></svg>'
        }
    };

    function allKeys() {
        return GROUPS.reduce(function (arr, g) { return arr.concat(g.algos); }, []);
    }
    function names() {
        var out = {};
        allKeys().forEach(function (k) { out[k] = ALGOS[k].name; });
        return out;
    }
    function alarmKeys() {
        return allKeys().filter(function (k) { return ALGOS[k].alarm; });
    }

    window.ALGO_LIB = {
        version: "2.4.0",
        groups: GROUPS,
        algos: ALGOS,
        allKeys: allKeys,
        alarmKeys: alarmKeys,
        names: names,
        byKey: function (k) { return ALGOS[k] || null; }
    };
})();
