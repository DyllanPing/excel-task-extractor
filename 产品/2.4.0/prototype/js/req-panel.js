/* AI商企视界 V2.4.0 —— 需求面板运行时
 * 职责：按当前顶部模块读取 js/requirements-map.js，在最外层左侧渲染需求抽屉。
 * 规则：PC 跟随顶部模块（首页=全部需求）；APP 展示全部 APP 需求；条目展示一级/二级目录与功能点。
 * 接入：PC 端由 shell.js 自动加载；APP 端由 app/phone.html 加载并在 iframe 切换后刷新。
 */
(function () {
    "use strict";

    var ROLE_KEY = "vbw-proto-role";
    var COLLAPSE_KEY = "vbw-reqp-collapsed";
    var ROLE_LABEL = {
        platform: "平台管理员",
        city: "地市管理员",
        supervisor: "总部账号",
        enterprise: "企业账号"
    };

    var rootEl = null;
    var bodyEl = null;
    var pageEl = null;
    var roleSelEl = null;
    var rolesEl = null;
    var tabNEl = null;

    /* 面板内角色筛选：默认全部，保证进页即可看到所有角色需求 */
    var roleFilter = "all";
    var lastKey = "";
    var ROLE_FILTERS = [
        { key: "all", label: "全部" },
        { key: "platform", label: "平台" },
        { key: "region", label: "地市", roles: ["city"] },
        { key: "supervisor", label: "总部" },
        { key: "enterprise", label: "企业" }
    ];

    function reqMatchRole(req, filterKey) {
        if (filterKey === "all") return true;
        var roles = req.roles || [];
        /* 未标注角色的需求（如 DDL）视为全角色可见 */
        if (!roles.length) return true;
        var need = null;
        for (var i = 0; i < ROLE_FILTERS.length; i++) {
            if (ROLE_FILTERS[i].key === filterKey) { need = ROLE_FILTERS[i].roles; break; }
        }
        if (need) {
            for (var j = 0; j < need.length; j++) {
                if (roles.indexOf(need[j]) !== -1) return true;
            }
            return false;
        }
        return roles.indexOf(filterKey) !== -1;
    }

    function esc(v) {
        return String(v == null ? "" : v).replace(/[&<>"']/g, function (c) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
        });
    }

    function getPlatform() {
        if (window.REQP_CFG && window.REQP_CFG.platform) return window.REQP_CFG.platform;
        return /\/pc\//.test(location.pathname) ? "pc" : "app";
    }

    function currentRole() {
        var q = "";
        try { q = new URLSearchParams(location.search).get("role") || ""; } catch (e) {}
        q = q === "county" ? "city" : q;
        if (q && ROLE_LABEL[q]) return q;
        try {
            var saved = localStorage.getItem(ROLE_KEY);
            if (saved === "county") saved = "city";
            if (saved && ROLE_LABEL[saved]) return saved;
        } catch (e) {}
        return "enterprise";
    }

    /* 当前顶部模块缺失的角色在下拉中禁用，避免切换后没有对应模块 */
    function syncRoleOptions() {
        if (!roleSelEl || getPlatform() !== "pc") return;
        var top = currentTop();
        var pcRoles = (window.Site && window.Site.PC_ROLES) || null;
        if (!pcRoles || !top) return;
        Array.prototype.forEach.call(roleSelEl.options, function (opt) {
            var cfg = pcRoles[opt.value];
            var lack = !!(cfg && (cfg.tops || []).indexOf(top) === -1);
            opt.disabled = lack;
            var name = opt.getAttribute("data-name") || opt.textContent;
            opt.textContent = name + (lack ? "（无此模块）" : "");
        });
    }

    /* 切换角色：默认只替换 URL 的 role 参数并停留在当前页；
       若当前入口存在角色专属页面（如账号管理 / 首页），直接切到该角色对应页 */
    function switchRole(role) {
        if (!ROLE_LABEL[role]) return;
        var pcRoles = (window.Site && window.Site.PC_ROLES) || null;
        var top = currentTop();
        if (pcRoles && pcRoles[role] && top && (pcRoles[role].tops || []).indexOf(top) === -1) return;
        try { localStorage.setItem(ROLE_KEY, role); } catch (e) {}
        var next, want = "";
        try {
            if (window.Site && window.Site.rolePageFor) want = window.Site.rolePageFor(role, currentTop());
        } catch (e) {}
        try {
            var u = new URL(location.href);
            if (want) u = new URL(want, location.href);
            u.searchParams.set("role", role);
            next = u.href;
        } catch (e) {
            next = want || location.pathname;
            next += (next.indexOf("?") === -1 ? "?" : "&") + "role=" + encodeURIComponent(role);
        }
        location.replace(next);
    }

    /* APP 手机壳：以 iframe 当前页为准；仅用于筛选重置，不影响需求范围 */
    function appKeyFromFrame() {
        if (window.REQP_CFG && typeof window.REQP_CFG.getKey === "function") {
            var custom = window.REQP_CFG.getKey();
            if (custom) return custom;
        }
        var f = document.getElementById("appFrame");
        if (!f) return "app/phone.html";
        try {
            var p = f.contentWindow.location.pathname || "";
            var m = p.match(/\/([^\/]+\.html)$/);
            if (m) return "app/" + m[1];
        } catch (e) {}
        var raw = f.getAttribute("src") || f.src || "";
        var m2 = String(raw).split("?")[0].match(/([^\/]+\.html)$/);
        return m2 ? "app/" + m2[1] : "app/phone.html";
    }

    function currentTop() {
        return (document.body && document.body.getAttribute("data-top")) || "";
    }

    function stubName() {
        var n = "";
        try { n = new URLSearchParams(location.search).get("name") || ""; } catch (e) {}
        return n ? decodeURIComponent(n) : "本模块";
    }

    function setCollapsed(collapsed, persist) {
        if (!rootEl) return;
        rootEl.classList.toggle("collapsed", !!collapsed);
        if (persist) {
            try { localStorage.setItem(COLLAPSE_KEY, collapsed ? "1" : "0"); } catch (e) {}
        }
        applyLayout();
    }

    function panelWidth() {
        var v = parseFloat(getComputedStyle(document.documentElement).getPropertyValue("--reqp-w"));
        return isFinite(v) && v > 0 ? v : 344;
    }

    /* 展开时面板独占左侧，原型整体等比缩放；折叠时恢复原尺寸 */
    function applyLayout() {
        if (!rootEl || !document.body) return;
        var open = !rootEl.classList.contains("collapsed");
        document.body.classList.toggle("reqp-open", open);
        if (getPlatform() !== "pc") {
            /* APP 手机壳：让 phone.html 的 fit() 按剩余宽度重新计算缩放 */
            window.dispatchEvent(new Event("resize"));
            return;
        }
        var app = document.querySelector(".app");
        if (!app) return;
        if (!open) {
            app.style.transform = "";
            app.style.transformOrigin = "";
            app.style.height = "";
            return;
        }
        var w = window.innerWidth;
        var h = window.innerHeight;
        var pw = panelWidth();
        var scale = Math.max(0.3, Math.min(1, (w - pw) / w));
        app.style.transformOrigin = "top left";
        app.style.transform = "translateX(" + pw + "px) scale(" + scale + ")";
        app.style.height = h + "px";
    }

    function mount() {
        if (rootEl) return;
        rootEl = document.createElement("aside");
        rootEl.className = "reqp" + (getPlatform() === "pc" ? " reqp--pc" : "");
        rootEl.setAttribute("aria-label", "当前模块需求");
        /* PC 用左上角「AI商企视界需求」标题开关，不再渲染竖排把手；APP 保留把手 */
        var tabHtml = getPlatform() === "pc" ? "" :
            '<button class="reqp-tab" type="button" title="展开页面需求">' +
            '  <span class="reqp-tab-dot"></span>' +
            '  <span class="reqp-tab-txt">页面需求</span>' +
            '  <span class="reqp-tab-n" id="reqpTabN">0</span>' +
            '</button>';
        rootEl.innerHTML = tabHtml +
            '<div class="reqp-panel">' +
            '  <div class="reqp-head">' +
            '    <div class="reqp-head-main">' +
            '      <div class="reqp-title">页面需求<span class="reqp-title-tag" id="reqpVer">V2.4.0</span></div>' +
            '      <div class="reqp-page" id="reqpPage">—</div>' +
            '      <label class="reqp-role" title="切换角色（停留在当前页）"><i></i><span>当前角色：</span><select id="reqpRoleSel" aria-label="切换角色"></select></label>' +
            '      <div class="reqp-roles" id="reqpRoles" aria-label="当前视图各角色需求数量"></div>' +
            '    </div>' +
            '    <button class="reqp-fold" id="reqpFold" type="button" title="收起面板">‹</button>' +
            '  </div>' +
            '  <div class="reqp-body" id="reqpBody"></div>' +
            '  <div class="reqp-foot">需求来源：功能清单 V2.4.0；按模块汇总，含前端与后端条目</div>' +
            '</div>';
        document.body.appendChild(rootEl);
        document.body.classList.add(getPlatform() === "pc" ? "reqp-pc" : "reqp-app");

        bodyEl = document.getElementById("reqpBody");
        pageEl = document.getElementById("reqpPage");
        roleSelEl = document.getElementById("reqpRoleSel");
        rolesEl = document.getElementById("reqpRoles");
        if (roleSelEl) {
            var pcRoles = (window.Site && window.Site.PC_ROLES) || null;
            roleSelEl.innerHTML = Object.keys(ROLE_LABEL).map(function (key) {
                var name = (pcRoles && pcRoles[key] && pcRoles[key].name) || ROLE_LABEL[key];
                return '<option value="' + key + '" data-name="' + esc(name) + '">' + esc(name) + "</option>";
            }).join("");
        }
        tabNEl = document.getElementById("reqpTabN");

        rootEl.addEventListener("click", function (e) {
            var t = e.target;
            if (t.closest && t.closest(".reqp-fold")) { setCollapsed(true, true); return; }
            if (t.closest && t.closest(".reqp-tab")) { setCollapsed(false, true); return; }
            var chip = t.closest && t.closest(".reqp-role-chip");
            if (chip) {
                roleFilter = chip.getAttribute("data-rf") || "all";
                refresh();
            }
        });

        rootEl.addEventListener("change", function (e) {
            var sel = e.target;
            if (sel && sel.id === "reqpRoleSel") switchRole(sel.value);
        });

        var saved = null;
        try { saved = localStorage.getItem(COLLAPSE_KEY); } catch (e) {}
        setCollapsed(saved === "1", false);
    }

    /* 当前视图：all=首页全部；module=跟随顶部模块；app=APP 全部；stub=占位模块 */
    function buildView(map) {
        var reqs = (map && map.reqs) || [];
        var topLabels = (map && map.topLabels) || {};
        if (getPlatform() === "app") {
            return {
                mode: "app", title: "APP 全部需求", items: reqs.filter(function (r) { return r.platform === "APP"; }),
                key: "app", empty: false
            };
        }
        var top = currentTop();
        if (top === "home") {
            return { mode: "all", title: "全部需求", items: reqs, key: "pc:all", empty: false };
        }
        if (top === "stub" || !top) {
            return { mode: "stub", title: stubName(), items: [], key: "pc:stub:" + stubName(), empty: true };
        }
        var name = topLabels[top] || "当前模块";
        return {
            mode: "module", title: name,
            items: reqs.filter(function (r) {
                return r.platform !== "APP" && (r.tops || []).indexOf(top) !== -1;
            }),
            key: "pc:" + top, empty: false
        };
    }

    function crumbHtml(req, mode) {
        var parts = [];
        if (mode === "all") {
            parts = [(req.l1 || []).join(" / "), req.l2, req.l3];
        } else if (mode === "app") {
            parts = [req.l2, req.l3];
        } else {
            parts = [(req.l1 || []).join(" / "), req.l2, req.l3];
        }
        parts = parts.filter(function (p) { return p; });
        return parts.length ? '<div class="reqp-crumb">' + esc(parts.join(" › ")) + "</div>" : "";
    }

    function protoShort(p) {
        if (!p) return "";
        if (/无原型/.test(p)) return "无原型";
        if (/后端\+前端/.test(p)) return "后端 + 前端";
        if (/PC原型/.test(p)) return "PC 原型";
        if (/APP原型/.test(p)) return "APP 原型";
        return p.replace(/（.*?）/g, "");
    }

    function itemHtml(req, role, roleLabels, mode) {
        var isCur = req.roles && req.roles.indexOf(role) !== -1;
        var tags = [];
        if (req.platform) tags.push('<span class="reqp-tag tag-plat">' + esc(req.platform) + "</span>");
        if (req.kind) tags.push('<span class="reqp-tag ' + (req.kind === "新增" ? "tag-new" : "tag-mod") + '">' + esc(req.kind) + "</span>");
        if (req.proto) tags.push('<span class="reqp-tag tag-proto">' + esc(protoShort(req.proto)) + "</span>");
        if (req.roles && req.roles.length) {
            var seen = {};
            var names = req.roles.map(function (r) { return roleLabels[r] || r; }).filter(function (name) {
                if (seen[name]) return false;
                seen[name] = 1;
                return true;
            });
            tags.push('<span class="reqp-tag tag-role">适用：' + esc(names.join(" / ")) + "</span>");
        }
        var pages = req.pages || [];
        var pagesLine = pages.length
            ? "涉及页面：" + pages.map(esc).join(" / ")
            : "涉及页面：无（纯后端 / 接口）";
        return '<div class="reqp-item' + (isCur ? " is-cur" : "") + '">' +
            '<div class="reqp-item-h">' +
            '  <span class="reqp-id">#' + esc(req.no) + "</span>" +
            '  <span class="reqp-item-t">' + esc(req.point) + "</span>" +
            (isCur ? '<span class="reqp-cur">含当前角色</span>' : "") +
            "</div>" +
            crumbHtml(req, mode) +
            '<div class="reqp-desc">' + esc(req.desc) + "</div>" +
            (req.note ? '<div class="reqp-note">备注：' + esc(req.note) + "</div>" : "") +
            '<div class="reqp-pages">' + pagesLine + "</div>" +
            '<div class="reqp-meta">' + tags.join("") + "</div>" +
            "</div>";
    }

    function renderRoles(reqs) {
        if (!rolesEl) return;
        if (!reqs.length) { rolesEl.innerHTML = ""; return; }
        rolesEl.innerHTML = ROLE_FILTERS.map(function (f) {
            var n = 0;
            reqs.forEach(function (r) { if (reqMatchRole(r, f.key)) n++; });
            var cls = "reqp-role-chip" + (n ? " has" : " empty") + (roleFilter === f.key ? " on" : "");
            return '<button type="button" class="' + cls + '" data-rf="' + f.key + '" title="' +
                esc(f.label + "：" + n + " 条需求") + '">' + esc(f.label) + "<em>" + n + "</em></button>";
        }).join("");
    }

    function renderEmpty(title, desc) {
        bodyEl.innerHTML =
            '<div class="reqp-empty">' +
            '  <div class="reqp-empty-ic">' +
            '    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h9l4 4v14H6z"/><path d="M14 3v5h5"/><path d="M9 13h6M9 17h4"/></svg>' +
            "  </div>" +
            '  <div class="reqp-empty-t">' + esc(title) + "</div>" +
            '  <div class="reqp-empty-d">' + desc + "</div>" +
            "</div>";
    }

    function refresh() {
        if (!document.body) return;
        mount();
        var map = window.REQUIREMENTS_MAP;
        var role = currentRole();
        var roleLabels = (map && map.roleLabels) || ROLE_LABEL;
        var view = buildView(map);
        var reqs = view.items;

        /* 切换模块后回到「全部角色」，避免把上一模块的筛选带过来 */
        if (view.key !== lastKey) { roleFilter = "all"; lastKey = view.key; }

        if (pageEl) {
            var suffix = view.mode === "stub" ? " · 暂无需求"
                : view.mode === "module" ? " · 本模块 " + reqs.length + " 条需求"
                    : " · 共 " + reqs.length + " 条需求";
            pageEl.textContent = (getPlatform() === "pc" ? "PC" : "APP") + " · " + view.title + suffix;
            pageEl.title = view.key || "";
        }
        if (roleSelEl) roleSelEl.value = role;
        syncRoleOptions();
        if (tabNEl) tabNEl.textContent = String(reqs.length);
        var verEl = document.getElementById("reqpVer");
        if (verEl && map && map.version) verEl.textContent = "V" + map.version;

        renderRoles(reqs);

        if (!reqs.length) {
            if (view.mode === "stub") {
                renderEmpty("本模块暂无 V2.4.0 需求", "该入口本次版本无功能改动，后续版本再补充。");
            } else {
                renderEmpty("本模块暂无 V2.4.0 需求", "当前模块在功能清单中没有关联条目；<br>可切到「首页」查看全部 " +
                    (((map && map.reqs) || []).length) + " 条需求。");
            }
            return;
        }

        var shown = reqs.filter(function (r) { return reqMatchRole(r, roleFilter); });
        if (!shown.length) {
            var fname = "当前角色";
            for (var i = 0; i < ROLE_FILTERS.length; i++) {
                if (ROLE_FILTERS[i].key === roleFilter) { fname = ROLE_FILTERS[i].label; break; }
            }
            renderEmpty("「" + fname + "」在本模块暂无需求",
                "切回「全部」可查看本模块其他角色的需求。");
            return;
        }

        var groups = [];
        var groupMap = {};
        function take(name) {
            if (!groupMap[name]) {
                groupMap[name] = true;
                groups.push({ name: name, items: [] });
            }
            for (var i = 0; i < groups.length; i++) {
                if (groups[i].name === name) return groups[i];
            }
            return groups[0];
        }
        shown.forEach(function (r) {
            var name;
            if (view.mode === "all") name = (r.l1 && r.l1[0]) || "其他";
            else name = r.l2 || (r.l1 && r.l1[0]) || "其他";
            take(name).items.push(r);
        });

        bodyEl.innerHTML = groups.map(function (g) {
            return '<div class="reqp-group">' +
                '<div class="reqp-group-h"><span class="bar"></span><span>' + esc(g.name) + "</span><em>" + g.items.length + " 条</em></div>" +
                g.items.map(function (r) { return itemHtml(r, role, roleLabels, view.mode); }).join("") +
                "</div>";
        }).join("");
    }

    function init(opts) {
        if (opts) {
            window.REQP_CFG = window.REQP_CFG || {};
            for (var k in opts) {
                if (Object.prototype.hasOwnProperty.call(opts, k)) window.REQP_CFG[k] = opts[k];
            }
        }
        refresh();
    }

    /* 供左上角标题调用：展开 / 收起面板 */
    function toggle() {
        if (!rootEl) mount();
        if (!rootEl) return;
        setCollapsed(!rootEl.classList.contains("collapsed"), true);
    }

    window.ReqPanel = { init: init, refresh: refresh, toggle: toggle };

    window.addEventListener("resize", function () {
        if (getPlatform() === "pc") applyLayout();
    });

    function boot() {
        /* 只在原型 PC 页与 APP 手机壳外层挂载，入口页/汇报演示稿不挂 */
        if (!/\/pc\//.test(location.pathname) && !/\/app\/phone\.html$/i.test(location.pathname)) return;
        init();
    }
    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", boot);
    } else {
        boot();
    }
})();
