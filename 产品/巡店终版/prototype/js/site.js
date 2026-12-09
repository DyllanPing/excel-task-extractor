/* AI商企视界 2.3.1 —— 全站单一配置源
 * 版本号 / PC 顶栏与侧栏菜单 / PC 首页卡片 / APP 报表目录，均只在此维护。
 * 页面引用：<script src="../js/site.js"></script>（PC 页在 shell.js 之前，APP 页在业务脚本之前）
 */
(function () {
    "use strict";

    var VERSION = "2.3.1";

    var ICON = {
        report: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19V5"/><path d="M4 19h16"/><rect x="7" y="11" width="3" height="5" rx="1"/><rect x="12" y="8" width="3" height="8" rx="1"/><rect x="17" y="13" width="3" height="3" rx="1"/></svg>',
        inspection: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V3h6v1"/><path d="M9 12l2 2 4-4"/></svg>',
        stores: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9l1.8-4h14.4L21 9"/><path d="M4 9v11h16V9"/><path d="M9 20v-6h6v6"/></svg>',
        users: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3"/><path d="M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16 5.5a3 3 0 0 1 0 5"/><path d="M17 14c2.3.6 4 2.7 4 5"/></svg>',
        video: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="6" width="13" height="12" rx="2"/><path d="M16 10l5-3v10l-5-3"/></svg>'
    };

    /* PC 顶栏一级入口 */
    var PC_TOP = [
        { key: "home", text: "首页", href: "index.html" },
        { key: "video", text: "视频设备", href: "video-device.html" },
        { key: "warn", text: "智能预警", stub: "智能预警" },
        { key: "resource", text: "视频资源包", href: "resource-package.html" },
        { key: "analysis", text: "统计分析", stub: "统计分析" },
        { key: "patrol", text: "巡店管家", href: "report-overview.html" }
    ];

    /* PC 左侧二级菜单 */
    var PC_SIDE = {
        patrol: [
            {
                group: "经营报表",
                icon: ICON.report,
                items: [
                    { key: "overview", text: "报表总览", href: "report-overview.html" },
                    { key: "day", text: "日报表", href: "report-period.html?period=day" },
                    { key: "week", text: "周报表", href: "report-period.html?period=week" },
                    { key: "month", text: "月报表", href: "report-period.html?period=month" },
                    { key: "year", text: "年报表", href: "report-period.html?period=year" },
                    { key: "storecmp", text: "店铺对比", href: "report-store-compare.html" },
                    { key: "areacmp", text: "区域对比", href: "report-area-compare.html" },
                    { key: "holiday", text: "节假日报表", href: "report-holiday.html" }
                ]
            },
            { key: "inspection", text: "点检配置", href: "inspection-config.html", icon: ICON.inspection },
            { key: "storemgmt", text: "门店管理", href: "store-management.html", icon: ICON.stores },
            { key: "users", text: "用户列表", href: "roles.html", icon: ICON.users }
        ]
    };

    /* PC 首页常用功能卡片 */
    var PC_HOME_CARDS = [
        {
            n: "点检配置", d: "管理点检模板、分类与点检项<br>设置当前使用模板",
            href: "inspection-config.html", color: "#2d68f6", bg: "#edf2ff", ic: ICON.inspection
        },
        {
            n: "门店管理", d: "管理门店信息<br>关联摄像头设备",
            href: "store-management.html", color: "#0e9c8a", bg: "#e7f7f4", ic: ICON.stores
        },
        {
            n: "用户列表", d: "管理系统用户账号<br>分配所属角色",
            href: "roles.html", color: "#7c5cff", bg: "#f3efff", ic: ICON.users
        },
        {
            n: "经营报表", d: "日 / 周 / 月 / 年报表<br>店铺与区域对比",
            href: "report-overview.html", color: "#2d68f6", bg: "#e8f0ff", ic: ICON.report
        },
        {
            n: "视频设备", d: "设备列表 / 实时画面<br>摄像头算法配置",
            href: "video-device.html", color: "#0e9c8a", bg: "#e7f7f4", ic: ICON.video
        }
    ];

    /* APP 经营报表目录：周期报表分开列，其余合并 */
    var APP_REPORTS = {
        periods: [
            { n: "日报表", s: "小时客流 · 排队与环境", h: "report-period.html?period=day", ic: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>' },
            { n: "周报表", s: "7 天趋势 · 工作日/周末", h: "report-period.html?period=week", ic: '<rect x="3" y="5" width="18" height="15" rx="2"/><path d="M8 3v4M16 3v4M3 11h18"/>' },
            { n: "月报表", s: "整月汇总 · 旬度节奏", h: "report-period.html?period=month", ic: '<rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 10h18"/>' },
            { n: "年报表", s: "全年节奏 · 季度对照", h: "report-period.html?period=year", ic: '<path d="M4 19V9M10 19V5M16 19v-7M22 19V3"/>' }
        ],
        others: [
            { n: "店铺对比", s: "门店同周期横向对比", h: "report-store-compare.html", ic: '<rect x="3" y="8" width="7" height="12" rx="1"/><rect x="14" y="10" width="7" height="10" rx="1"/>' },
            { n: "区域对比", s: "区域客流与停留时长", h: "report-area-compare.html", ic: '<rect x="3" y="3" width="8" height="8" rx="1"/><rect x="13" y="3" width="8" height="8" rx="1"/><rect x="3" y="13" width="8" height="8" rx="1"/><rect x="13" y="13" width="8" height="8" rx="1"/>' },
            { n: "节假日报表", s: "节假日 vs 平日 · 同比", h: "report-holiday.html", ic: '<path d="M12 3l2 5 5 .7-3.7 3.5.9 5.1L12 15.5 7.8 17.3l.9-5.1L5 8.7 10 8z"/>' }
        ]
    };
    APP_REPORTS.quick = [{ n: "周期报表", s: "日 / 周 / 月 / 年 · 客流趋势", h: "report-period.html?period=day", ic: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>' }].concat(APP_REPORTS.others);
    APP_REPORTS.all = APP_REPORTS.periods.concat(APP_REPORTS.others);

    /* ============ AI 建议反馈：点赞 / 踩（仅 PC 端） ============ */
    function initAiFeedback() {
        if (!document.body.hasAttribute("data-top")) return;
        var UP = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M7 10v12"/><path d="M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z"/></svg>';
        var DOWN = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><g transform="rotate(180 12 12)"><path d="M7 10v12"/><path d="M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z"/></g></svg>';
        function fbHTML() {
            return '<span class="ai-fb" role="group" aria-label="AI 建议反馈">' +
                '<button type="button" data-v="up" data-tip="赞" aria-label="赞">' + UP + '</button>' +
                '<button type="button" data-v="down" data-tip="踩" aria-label="踩">' + DOWN + '</button>' +
                '</span>';
        }
        function attach() {
            Array.prototype.forEach.call(document.querySelectorAll(".concl,.rp-sub,p.adv,.ins-adv"), function (el) {
                var run = el.querySelector(".concl-run"), fb = el.querySelector(".ai-fb");
                if (!fb) {
                    if (run) run.insertAdjacentHTML("afterend", fbHTML());
                    else el.insertAdjacentHTML("beforeend", fbHTML());
                    return;
                }
                if (run && fb.previousElementSibling !== run) run.insertAdjacentElement("afterend", fb);
            });
        }
        var pending = false;
        function schedule() {
            if (pending) return;
            pending = true;
            requestAnimationFrame(function () { pending = false; attach(); });
        }
        document.addEventListener("click", function (e) {
            var b = e.target.closest(".ai-fb button");
            if (!b) return;
            var group = b.closest(".ai-fb"), was = b.classList.contains("on");
            Array.prototype.forEach.call(group.querySelectorAll("button"), function (x) { x.classList.remove("on"); });
            if (!was) b.classList.add("on");
            e.stopPropagation();
        }, true);
        attach();
        new MutationObserver(schedule).observe(document.body, { childList: true, subtree: true });
    }
    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", initAiFeedback);
    } else {
        initAiFeedback();
    }

    window.Site = {
        VERSION: VERSION,
        ICON: ICON,
        PC_TOP: PC_TOP,
        PC_SIDE: PC_SIDE,
        PC_HOME_CARDS: PC_HOME_CARDS,
        APP_REPORTS: APP_REPORTS
    };

    /* 版本文案统一：<span data-site-version></span> → V2.3.1，data-site-version-raw → 2.3.1 */
    function fillVersion() {
        Array.prototype.forEach.call(document.querySelectorAll("[data-site-version]"), function (el) {
            el.textContent = "V" + VERSION;
        });
        Array.prototype.forEach.call(document.querySelectorAll("[data-site-version-raw]"), function (el) {
            el.textContent = VERSION;
        });
    }
    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", fillVersion);
    } else {
        fillVersion();
    }
})();
