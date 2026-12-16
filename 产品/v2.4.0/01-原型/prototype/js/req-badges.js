/* AI商企视界 V2.4.0 —— 页面需求徽章
 * 在原型页面中为「本版新增需求」对应区域挂上编号徽章（#N），
 * 点击徽章后展开左侧需求面板，并高亮同编号的需求卡。
 * 数据：js/req-badges.js 内 REQ_BADGES（页面文件 → 锚点配置）
 * 依赖：js/req-panel.js 暴露的 ReqPanel.focusReq（PC 同窗口 / APP iframe 取父窗口）
 */
(function () {
    "use strict";

    /* 巡店管家页面通用：顶部页签 + 左侧菜单 */
    var PATROL_NAV = [
        { no: 15, sel: ".topnav", roles: ["city", "supervisor"] },
        { no: 16, sel: ".sidebar .menu", roles: ["city", "supervisor"] }
    ];

    function reportBadges() {
        return PATROL_NAV.concat([
            { no: 17, sel: ".page-head", roles: ["supervisor"] }
        ]);
    }

    window.REQ_BADGES = {
        "index.html": [
            { no: 4, sel: ".page-head", roles: ["platform", "supervisor"] },
            { no: 8, sel: ".home-grid", roles: ["supervisor"] },
            { no: 15, sel: ".topnav", roles: ["city", "supervisor"] }
        ],
        "account-management.html": [
            { no: 5, sel: ".acct-right .box-flush", roles: ["platform"] },
            { no: 6, sel: ["#listBody tr:first-child .row-act", ".acct-right .box-flush"], roles: ["platform"] },
            { no: 7, sel: '.topnav .top-item[data-key="account"]', roles: ["platform"] }
        ],
        "video-device.html": [
            { no: 10, sel: "#supTree", roles: ["supervisor"] },
            { no: 11, sel: "#supGrid", roles: ["supervisor"] },
            { no: 12, sel: "#supPollGroup", roles: ["supervisor"] },
            { no: 13, sel: "#supViewSeg", roles: ["supervisor"] },
            { no: 14, sel: "#supView .pe-ro", roles: ["supervisor"] },
            { no: 15, sel: ".topnav", roles: ["city", "supervisor"] },
            { no: 25, sel: ["#adminListBody tr:first-child .row-act", "#adminView .ent-bar"], roles: ["platform", "city"] },
            { no: 25, sel: ["#entListBody tr:first-child .row-act", "#entView .ent-bar"], roles: ["enterprise"] },
            { no: 26, sel: "#algoMask .ai-pkg-field", roles: ["platform", "city", "enterprise"] }
        ],
        "resource-package.html": [
            { no: 15, sel: ".topnav", roles: ["city", "supervisor"] },
            { no: 21, sel: ".page-head", roles: ["supervisor"] }
        ],
        "report-overview.html": reportBadges(),
        "report-period.html": reportBadges(),
        "report-store-compare.html": reportBadges(),
        "report-area-compare.html": reportBadges(),
        "report-holiday.html": reportBadges(),
        "inspection-config.html": PATROL_NAV.concat([
            { no: 19, sel: ".page-head", roles: ["supervisor"] }
        ]),
        "store-management.html": PATROL_NAV.concat([
            { no: 18, sel: ".page-head", roles: ["supervisor"] }
        ]),
        "roles.html": PATROL_NAV.concat([
            { no: 20, sel: ".page-head", roles: ["supervisor"] }
        ])
    };

    var CSS = [
        ".reqb-layer{position:fixed;inset:0;z-index:360;pointer-events:none;}",
        ".reqb-badge{position:absolute;width:22px;height:22px;padding:0;border:2px solid #fff;border-radius:50%;",
        "background:#2d68f6;color:#fff;font:700 10px/1 -apple-system,BlinkMacSystemFont,'PingFang SC','Microsoft YaHei',sans-serif;",
        "display:inline-flex;align-items:center;justify-content:center;cursor:pointer;pointer-events:auto;",
        "box-shadow:0 2px 8px rgba(45,104,246,.35);transform:translate(-50%,-50%);",
        "transition:transform .15s ease,background .15s ease,box-shadow .15s ease;}",
        ".reqb-badge:hover{transform:translate(-50%,-50%) scale(1.15);background:#1f57d6;}",
        ".reqb-badge.is-on{background:#0f3fae;box-shadow:0 0 0 4px rgba(45,104,246,.22);}"
    ].join("");

    var layer = null;
    var entries = [];
    var pending = false;
    var activeNo = null;
    var lastAutoHref = "";

    function pageKey() {
        return (location.pathname.split("/").pop() || "").toLowerCase();
    }

    function currentRole() {
        var q = "";
        try { q = new URLSearchParams(location.search).get("role") || ""; } catch (e) {}
        if (!q && window.parent && window.parent !== window) {
            try { q = new URLSearchParams(window.parent.location.search).get("role") || ""; } catch (e) {}
        }
        q = q === "county" ? "city" : q;
        if (q) return q;
        try {
            var saved = localStorage.getItem("vbw-proto-role") || "";
            if (saved === "county") saved = "city";
            if (saved) return saved;
        } catch (e) {}
        return "enterprise";
    }

    function ensureStyle() {
        if (document.getElementById("reqbCss")) return;
        var st = document.createElement("style");
        st.id = "reqbCss";
        st.textContent = CSS;
        (document.head || document.documentElement).appendChild(st);
    }

    function ensureLayer() {
        if (layer && layer.parentNode) return layer;
        layer = document.createElement("div");
        layer.id = "reqbLayer";
        layer.className = "reqb-layer";
        document.body.appendChild(layer);
        return layer;
    }

    function isShown(el) {
        if (!el) return false;
        if (!el.getClientRects().length) return false;
        var r = el.getBoundingClientRect();
        return r.width > 0 && r.height > 0;
    }

    function pick(sel) {
        var list = Object.prototype.toString.call(sel) === "[object Array]" ? sel : [sel];
        for (var i = 0; i < list.length; i++) {
            var el = document.querySelector(list[i]);
            if (isShown(el)) return el;
        }
        return null;
    }

    function titleOf(no) {
        var reqs = (window.REQUIREMENTS_MAP && window.REQUIREMENTS_MAP.reqs) || [];
        for (var i = 0; i < reqs.length; i++) {
            if (String(reqs[i].no) === String(no)) {
                return "需求 #" + no + " " + (reqs[i].point || "") + "（点击定位需求卡）";
            }
        }
        return "需求 #" + no + "（点击定位需求卡）";
    }

    function focusPanel(no) {
        var api = null;
        try {
            if (window.parent && window.parent !== window) api = window.parent.ReqPanel;
        } catch (e) {}
        if (!api) api = window.ReqPanel;
        if (api && api.focusReq) api.focusReq(no);
    }

    /* 需求面板卡片跳转时携带 __req；目标页加载后自动高亮对应徽章 */
    function targetReqNo() {
        var no = "";
        try { no = new URLSearchParams(location.search).get("__req") || ""; } catch (e) {}
        if (!no && window.parent && window.parent !== window) {
            try { no = new URLSearchParams(window.parent.location.search).get("__req") || ""; } catch (e) {}
        }
        return no;
    }

    function findByNo(no) {
        for (var i = 0; i < entries.length; i++) {
            if (String(entries[i].btn.getAttribute("data-no")) === String(no)) return entries[i];
        }
        return null;
    }

    function activate(entry) {
        activeNo = entry.btn.getAttribute("data-no");
        entries.forEach(function (x) { x.btn.classList.toggle("is-on", x === entry); });
        try {
            entry.el.scrollIntoView({ behavior: "smooth", block: "center" });
        } catch (e) {
            try { entry.el.scrollIntoView(); } catch (e2) {}
        }
    }

    function focus(no) {
        if (no == null || no === "") return false;
        var entry = findByNo(no);
        if (!entry) return false;
        activate(entry);
        return true;
    }

    /* 同一地址只自动定位一次，避免动态重建时反复滚动 */
    function maybeFocusTarget() {
        var no = targetReqNo();
        if (!no) { lastAutoHref = ""; return; }
        if (lastAutoHref === location.href) return;
        if (!focus(no)) return;
        lastAutoHref = location.href;
        focusPanel(no);
    }

    function build() {
        if (!document.body) return;
        ensureLayer();
        var cfg = (window.REQ_BADGES && window.REQ_BADGES[pageKey()]) || [];
        var role = currentRole();
        layer.innerHTML = "";
        entries = [];
        cfg.forEach(function (item) {
            if (item.roles && item.roles.length && item.roles.indexOf(role) === -1) return;
            var el = pick(item.sel);
            if (!el) return;
            var btn = document.createElement("button");
            btn.type = "button";
            btn.className = "reqb-badge" + (String(activeNo) === String(item.no) ? " is-on" : "");
            btn.setAttribute("data-no", String(item.no));
            btn.textContent = "#" + item.no;
            btn.title = titleOf(item.no);
            btn.setAttribute("aria-label", btn.title);
            btn.addEventListener("click", function (ev) {
                ev.preventDefault();
                ev.stopPropagation();
                activeNo = item.no;
                entries.forEach(function (x) { x.btn.classList.toggle("is-on", x.btn === btn); });
                focusPanel(item.no);
            });
            layer.appendChild(btn);
            entries.push({ el: el, btn: btn });
        });
        position();
        maybeFocusTarget();
    }

    function position() {
        if (!entries.length) return;
        var vw = window.innerWidth;
        var vh = window.innerHeight;
        entries.forEach(function (e) {
            var r = e.el.getBoundingClientRect();
            var inside = r.width > 0 && r.height > 0 && r.bottom > 0 && r.top < vh && r.right > 0 && r.left < vw;
            if (!inside) {
                e.btn.style.display = "none";
                return;
            }
            e.btn.style.display = "";
            e.btn.style.left = Math.max(14, Math.min(vw - 14, r.right - 2)) + "px";
            e.btn.style.top = Math.max(14, Math.min(vh - 14, r.top + 2)) + "px";
        });
    }

    /* 页面 DOM 变化后重建锚点（防抖）；徽章自身增删不触发 */
    function schedule() {
        if (pending) return;
        pending = true;
        setTimeout(function () {
            pending = false;
            build();
        }, 80);
    }

    function observe() {
        if (!document.body || observe._done) return;
        observe._done = true;
        var mo = new MutationObserver(function (muts) {
            for (var i = 0; i < muts.length; i++) {
                var t = muts[i].target;
                if (layer && (t === layer || (t.nodeType === 1 && layer.contains(t)))) continue;
                schedule();
                return;
            }
        });
        mo.observe(document.body, { childList: true, subtree: true });
    }

    function boot() {
        ensureStyle();
        observe();
        schedule();
        window.setTimeout(schedule, 300);
        window.setTimeout(schedule, 1200);
        document.addEventListener("scroll", position, true);
        window.addEventListener("resize", position);
        window.addEventListener("reqp:layout", position);
        /* 动态内容（表格 / 宫格）尺寸变化后持续校正位置 */
        window.setInterval(function () { if (entries.length) position(); }, 400);
    }

    window.ReqBadges = { refresh: schedule, rebuild: build, focus: focus };

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", boot);
    } else {
        boot();
    }
})();
