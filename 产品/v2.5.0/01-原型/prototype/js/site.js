/* AI商企视界 2.5.0 —— 全站单一配置源
 * 版本号 / PC 顶栏与侧栏菜单 / PC 首页卡片 / APP 报表目录，均只在此维护。
 * 页面引用：<script src="../js/site.js"></script>（PC 页在 shell.js 之前，APP 页在业务脚本之前）
 */
(function () {
    "use strict";

    var VERSION = "2.5.0";

    var ICON = {
        report: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19V5"/><path d="M4 19h16"/><rect x="7" y="11" width="3" height="5" rx="1"/><rect x="12" y="8" width="3" height="8" rx="1"/><rect x="17" y="13" width="3" height="3" rx="1"/></svg>',
        inspection: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V3h6v1"/><path d="M9 12l2 2 4-4"/></svg>',
        stores: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9l1.8-4h14.4L21 9"/><path d="M4 9v11h16V9"/><path d="M9 20v-6h6v6"/></svg>',
        users: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3"/><path d="M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16 5.5a3 3 0 0 1 0 5"/><path d="M17 14c2.3.6 4 2.7 4 5"/></svg>',
        video: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="6" width="13" height="12" rx="2"/><path d="M16 10l5-3v10l-5-3"/></svg>',
        alarm: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/></svg>'
    };

    /* PC 顶栏一级入口（按角色组合，见 PC_ROLES） */
    var PC_TOPS = {
        home: { text: "首页", href: "index.html" },
        video: { text: "视频设备", href: "video-device.html" },
        warn: { text: "智能预警", href: "alarm-list.html", stub: "智能预警" },
        resource: { text: "视频资源包", href: "resource-package.html" },
        analysis: { text: "统计分析", stub: "统计分析" },
        patrol: { text: "巡店管家", href: "report-overview.html" },
        account: { text: "账号管理", href: "account-management.html" },
        ai: { text: "AI检测", stub: "AI检测" }
    };

    /* PC 角色：决定顶栏可见入口；overrides 用于同一入口在不同角色下指向不同页面 */
    var PC_ROLES = {
        platform: {
            name: "平台管理员",
            home: "index.html",
            tops: ["home", "video", "resource", "account", "ai", "patrol"],
            /* 巡店管家：只开放报表、告警与工单，点检配置 / 门店管理 / 用户列表不开放 */
            sides: {
                patrol: ["overview", "day", "week", "month", "year", "storecmp", "areacmp", "holiday", "alarmlist", "workorders", "autoconfig"],
                account: []
            },
            overrides: { patrol: "work-orders.html" }
        },
        city: {
            name: "地市管理员",
            home: "index.html",
            tops: ["home", "video", "resource", "account", "ai"],
            sides: { account: [] }
        },
        supervisor: {
            name: "总部账号",
            home: "index.html",
            /* 总部账号：与地市管理员一致的 6 个页签；写操作只读
             * 2.4.0 已交付的总部账号创建/绑定不在本版重复，账号管理入口不开放 */
            tops: ["home", "video", "warn", "resource", "analysis", "patrol"],
            sides: {
                patrol: ["overview", "day", "week", "month", "year", "storecmp", "areacmp", "holiday", "alarmlist", "inspection", "storemgmt", "users", "workorders", "autoconfig"]
            },
            overrides: { patrol: "work-orders.html" }
        },
        enterprise: {
            name: "企业账号",
            home: "index.html",
            tops: ["home", "video", "resource", "analysis", "patrol"],
            sides: {
                patrol: ["overview", "day", "week", "month", "year", "storecmp", "areacmp", "holiday", "alarmlist", "inspection", "storemgmt", "users", "workorders", "autoconfig"]
            }
        }
    };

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
            {
                group: "告警与工单",
                icon: ICON.alarm,
                items: [
                    { key: "alarmlist", text: "AI 告警列表", href: "alarm-list.html" },
                    { key: "workorders", text: "工单列表", href: "work-orders.html" },
                    { key: "autoconfig", text: "AI 自动建单", href: "alarm-work-order-config.html" }
                ]
            },
            {
                group: "巡店配置",
                icon: ICON.inspection,
                items: [
                    { key: "inspection", text: "点检配置", href: "inspection-config.html" },
                    { key: "storemgmt", text: "门店管理", href: "store-management.html" },
                    { key: "users", text: "用户列表", href: "roles.html" }
                ]
            }
        ],
        /* 账号管理由 2.4.0 交付，本版不新增子菜单 */
        account: []
    };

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

    /* ============ 总部账号数据范围（唯一企业目录 + 绑定/停用演示状态） ============
     * 与 2.4.0 共用同一套 localStorage 键，账号管理页写入后各业务页读取。
     */
    var SUP_STATE_VERSION = "v231";
    var SUP_ACCOUNTS_KEY = "bizvision.sup.accounts";
    var SUP_CURRENT_KEY = "bizvision.sup.currentId";

    var SUP_ENT_CATALOG = [
        { id: "E1001", name: "邵阳果多美商贸有限公司", short: "邵阳果多美", tag: "果多美" },
        { id: "E1002", name: "邵阳好又多连锁超市", short: "邵阳好又多", tag: "好又多" },
        { id: "E1003", name: "邵阳旺旺食品有限公司", short: "邵阳旺旺", tag: "旺旺" },
        { id: "E1004", name: "邵阳家园便利连锁", short: "邵阳家园", tag: "家园" },
        { id: "E1005", name: "邵阳开心每一天商业管理", short: "邵阳开心每一天", tag: "开心每一天" },
        { id: "E1006", name: "邵阳鲜丰水果有限公司", short: "邵阳鲜丰", tag: "鲜丰" },
        { id: "E1007", name: "邵阳乐尔乐百货", short: "邵阳乐尔乐", tag: "乐尔乐" },
        { id: "E1008", name: "邵阳步步高超市", short: "邵阳步步高", tag: "步步高" },
        { id: "E1009", name: "邵阳大润发商业", short: "邵阳大润发", tag: "大润发" },
        { id: "E1010", name: "邵阳美宜佳便利店", short: "邵阳美宜佳", tag: "美宜佳" }
    ];

    function supCatalogById(id) {
        for (var i = 0; i < SUP_ENT_CATALOG.length; i++) if (SUP_ENT_CATALOG[i].id === id) return SUP_ENT_CATALOG[i];
        return null;
    }

    function supState() {
        var all = SUP_ENT_CATALOG.map(function (e) { return e.id; });
        var accs = null;
        try { accs = JSON.parse(localStorage.getItem(SUP_ACCOUNTS_KEY) || "null"); } catch (e) {}
        if (!accs || !accs.length) return { status: "正常", ents: all, name: "" };
        var cur = "";
        try { cur = localStorage.getItem(SUP_CURRENT_KEY) || ""; } catch (e) {}
        var a = null;
        for (var i = 0; i < accs.length; i++) if (String(accs[i].id) === String(cur)) a = accs[i];
        if (!a) a = accs[0];
        return { status: a.status || "正常", ents: (a.ents || []).slice(), name: a.name || "" };
    }

    function supBindings() {
        var s = supState();
        return s.status === "正常" ? s.ents : [];
    }

    function isSupervisor() {
        try { return !!(window.Site && window.Site.currentRole && window.Site.currentRole() === "supervisor"); } catch (e) { return false; }
    }

    function entVisible(id) {
        if (!isSupervisor()) return true;
        return supBindings().indexOf(id) !== -1;
    }

    function entIndexVisible(i) {
        var e = SUP_ENT_CATALOG[i];
        return !!e && entVisible(e.id);
    }

    function supNoBinding() {
        return isSupervisor() && supBindings().length === 0;
    }

    window.Site = {
        VERSION: VERSION,
        ICON: ICON,
        PC_TOPS: PC_TOPS,
        PC_ROLES: PC_ROLES,
        PC_SIDE: PC_SIDE,
        APP_REPORTS: APP_REPORTS,
        SUP_ENT_CATALOG: SUP_ENT_CATALOG,
        supState: supState,
        supBindings: supBindings,
        isSupervisor: isSupervisor,
        entVisible: entVisible,
        entIndexVisible: entIndexVisible,
        supNoBinding: supNoBinding,
        entShort: function (id) { var e = supCatalogById(id); return e ? e.short : id; },
        entTag: function (id) { var e = supCatalogById(id); return e ? e.tag : id; }
    };

    /* 版本文案统一：<span data-site-version></span> → V2.4.0，data-site-version-raw → 2.4.0 */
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
