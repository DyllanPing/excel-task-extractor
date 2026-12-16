/* AI商企视界 —— 需求面板运行时（PC / APP 共用，按需求表目录展开树）
 * 数据源：js/requirements-map.js（window.REQUIREMENTS_MAP）
 * 目录层级：平台(PC/APP) → 一级模块 → 二级模块 → 页面 → 该页需求条目
 * 页面文件与角色可见性来自 map.pageFiles（file / period / top / side / roles）
 * 接入：PC 由 shell.js 自动加载；APP 由 app/phone.html 加载并在 iframe 切换后刷新
 *
 * 数字口径（全站唯一）：只有页面节点显示「关联需求 N 条」；模块节点不显示数字。
 * 页面状态：有需求 / 无需求 / 纯后端 / 当前角色无权限。
 */
(function () {
    "use strict";

    var ROLE_KEY = "vbw-proto-role";
    var COLLAPSE_KEY = "vbw-reqp-collapsed";
    var TREE_KEY_PREFIX = "vbw-reqp-tree-";
    var TREE_W_KEY = "vbw-reqp-tree-w";
    var SCROLL_KEY_PREFIX = "vbw-reqp-scroll-";
    var DEFAULT_TREE_W = 210;
    var MIN_TREE_W = 160;
    var MIN_DETAIL_W = 260;

    var ROLE_LABEL = {
        platform: "平台管理员",
        city: "地市管理员",
        supervisor: "总部账号",
        enterprise: "企业账号"
    };

    var rootEl = null;
    var pageEl = null;
    var treeEl = null;
    var detailEl = null;

    var roleFilter = "all";
    var currentMap = null;
    var treeRoot = null;
    var selectedKey = "";
    var lastCurrentKey = "";
    var expanded = {};
    var expandedKey = "";
    var treeSig = "";
    var detailSig = "";
    var lastTreeScroll = 0;

    var ROLE_FILTERS = [
        { key: "all", label: "全部" },
        { key: "platform", label: "平台" },
        { key: "region", label: "地市", roles: ["city"] },
        { key: "supervisor", label: "总部" },
        { key: "enterprise", label: "企业" }
    ];
    var ALL_ROLES = ["platform", "city", "supervisor", "enterprise"];

    var ICONS = {
        root: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8M12 16v4"/></svg>',
        layer: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l9 5-9 5-9-5 9-5z"/><path d="M3 12.5l9 5 9-5"/><path d="M3 17l9 5 9-5"/></svg>',
        grid: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="4" width="7" height="7" rx="1.5"/><rect x="13" y="4" width="7" height="7" rx="1.5"/><rect x="4" y="13" width="7" height="7" rx="1.5"/><rect x="13" y="13" width="7" height="7" rx="1.5"/></svg>',
        page: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h9l4 4v14H6z"/><path d="M14 3v5h5"/></svg>',
        backend: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="7" rx="1.5"/><rect x="3" y="13" width="18" height="7" rx="1.5"/><path d="M7 7.5h.01M7 16.5h.01"/></svg>'
    };
    var CARET = '<svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></svg>';

    /* 目录图标：平台=显示器，一级模块=层叠，二级模块=宫格，页面=文件，纯后端=服务端 */
    function iconOf(node) {
        if (node.type === "noproto") return ICONS.backend;
        if (node.type === "page") return ICONS.page;
        if (node.type === "root") return ICONS.root;
        return node.type === "l1" ? ICONS.layer : ICONS.grid;
    }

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

    function roleName(key) {
        var pcRoles = (window.Site && window.Site.PC_ROLES) || null;
        return (pcRoles && pcRoles[key] && pcRoles[key].name) || ROLE_LABEL[key] || key;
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
        return isFinite(v) && v > 0 ? v : 520;
    }

    /* 展开时面板独占左侧，原型整体等比缩放；折叠时恢复原尺寸 */
    function applyLayout() {
        if (!rootEl || !document.body) return;
        var open = !rootEl.classList.contains("collapsed");
        document.body.classList.toggle("reqp-open", open);
        if (getPlatform() !== "pc") {
            /* APP 手机壳：让 phone.html 的 fit() 按剩余宽度重新计算缩放 */
            window.dispatchEvent(new Event("resize"));
            notifyLayout();
            return;
        }
        var app = document.querySelector(".app");
        if (!app) return;
        var w = window.innerWidth;
        var h = window.innerHeight;
        if (!open) {
            /* 折叠态：左侧保留 38px 竖排把手，原型同步右移并等比缩放，避免遮挡 */
            var tw = 38;
            var closedScale = Math.max(0.3, Math.min(1, (w - tw) / w));
            app.style.transformOrigin = "top left";
            app.style.transform = "translateX(" + tw + "px) scale(" + closedScale + ")";
            app.style.height = h + "px";
            notifyLayout();
            return;
        }
        var pw = panelWidth();
        var scale = Math.max(0.3, Math.min(1, (w - pw) / w));
        app.style.transformOrigin = "top left";
        app.style.transform = "translateX(" + pw + "px) scale(" + scale + ")";
        app.style.height = h + "px";
        notifyLayout();
    }

    /* 布局变化（面板展开 / 折叠）后通知页面徽章重新定位 */
    function notifyLayout() {
        try { window.dispatchEvent(new Event("reqp:layout")); } catch (e) {}
    }

    /* ============ 目录树构建 ============ */
    function platformReqsOf(map, platform) {
        return ((map && map.reqs) || []).filter(function (r) {
            return platform === "app" ? r.platform === "APP" : r.platform !== "APP";
        });
    }

    function pageMeta(map, name) {
        return (map && map.pageFiles && map.pageFiles[name]) || {};
    }

    var TYPE_RANK = { root: 0, l1: 0, l2: 0, page: 1, noproto: 2 };

    /* 两棵平台树一起展示在左侧目录，页面跳转按所属平台走 */
    function buildTree(map) {
        return [buildPlatformTree(map, "pc"), buildPlatformTree(map, "app")];
    }

    function buildPlatformTree(map, platform) {
        var reqs = platformReqsOf(map, platform);
        var root = {
            type: "root", name: platform === "pc" ? "PC 端" : "APP 端", key: platform,
            platform: platform, children: [], reqs: [], parent: null
        };
        var modIndex = {};
        var pageIndex = {};
        var pageNames = {};

        function ensureModule(l1, l2) {
            var k1 = platform + "/" + l1;
            var n = modIndex[k1];
            if (!n) {
                n = { type: "l1", name: l1, key: k1, platform: platform, children: [], reqs: [], parent: root };
                modIndex[k1] = n;
                root.children.push(n);
            }
            var k2 = k1 + "/" + l2;
            var m = modIndex[k2];
            if (!m) {
                m = { type: "l2", name: l2, key: k2, platform: platform, children: [], reqs: [], parent: n };
                modIndex[k2] = m;
                n.children.push(m);
            }
            return m;
        }

        function ensurePage(meta, l1, l2) {
            var mod2 = ensureModule(l1, l2);
            var k2 = mod2.key;
            var name = meta.__name;
            var pKey = k2 + "/p:" + name;
            var pn = pageIndex[pKey];
            if (!pn) {
                pn = {
                    type: "page", name: name, key: pKey, platform: platform, children: [], reqs: [],
                    parent: mod2, meta: meta
                };
                pageIndex[pKey] = pn;
                pageNames[name] = pn;
                mod2.children.push(pn);
            }
            return pn;
        }

        reqs.forEach(function (r) {
            var l1 = (r.l1 && r.l1[0]) || "未分类";
            var l2 = r.l2 || "未分类";
            var pages = r.pages || [];
            if (!pages.length) {
                var mod = ensureModule(l1, l2);
                var np = mod.noproto;
                if (!np) {
                    var npName = (r.platform === "后端" || r.platform === "数据库") ? "后端需求" : "无原型需求";
                    np = mod.noproto = {
                        type: "noproto", name: npName, key: mod.key + "/__noproto",
                        platform: platform, children: [], reqs: [], parent: mod
                    };
                    mod.children.push(np);
                }
                np.reqs.push(r);
                return;
            }
            pages.forEach(function (name) {
                var raw = pageMeta(map, name);
                var meta = {};
                for (var k in raw) { if (Object.prototype.hasOwnProperty.call(raw, k)) meta[k] = raw[k]; }
                meta.__name = name;
                var pn = ensurePage(meta, meta.l1 || l1, meta.l2 || l2);
                if (pn.reqs.indexOf(r) === -1) pn.reqs.push(r);
            });
        });

        /* pageFiles 中已登记但本平台尚无需求的页面也进树，标为「无需求」；演示专用页不进需求树 */
        Object.keys((map && map.pageFiles) || {}).forEach(function (name) {
            if (pageNames[name]) return;
            var raw = map.pageFiles[name];
            if (raw.demoOnly) return;
            var pf = raw.platform === "app" ? "app" : "pc";
            if (pf !== platform) return;
            var meta = {};
            for (var k in raw) { if (Object.prototype.hasOwnProperty.call(raw, k)) meta[k] = raw[k]; }
            meta.__name = name;
            ensurePage(meta, meta.l1 || "未分类", meta.l2 || "未分类");
        });

        sortTree(root);
        return root;
    }

    function sortTree(node) {
        if (node.children.length > 1) {
            node.children.sort(function (a, b) {
                return (TYPE_RANK[a.type] || 0) - (TYPE_RANK[b.type] || 0);
            });
        }
        node.children.forEach(sortTree);
    }

    function findNode(key) {
        if (!treeRoot || !key) return null;
        var found = null;
        function walk(n) {
            if (found) return;
            if (n.key === key) { found = n; return; }
            n.children.forEach(walk);
        }
        treeRoot.forEach(function (root) { if (!found) walk(root); });
        return found;
    }

    function breadcrumbOf(node) {
        var arr = [];
        var p = node;
        while (p && p.type !== "root") {
            arr.unshift(p.name);
            p = p.parent;
        }
        return arr.join(" › ");
    }

    /* 页面可见性：APP 用 roles 声明；PC 用角色顶栏 + 二级菜单判断 */
    function pageVisible(meta, role, platform) {
        if (!meta) return true;
        if (meta.roles && meta.roles.length) return meta.roles.indexOf(role) !== -1;
        if (platform === "app") return role === "enterprise";
        var pcRoles = (window.Site && window.Site.PC_ROLES) || null;
        if (!pcRoles || !pcRoles[role]) return true;
        var cfg = pcRoles[role];
        if (meta.top) {
            if ((cfg.tops || []).indexOf(meta.top) === -1) return false;
            if (meta.side) {
                var sides = cfg.sides && cfg.sides[meta.top];
                if (sides && sides.indexOf(meta.side) === -1) return false;
            }
        }
        return true;
    }

    /* 页面主状态：有需求 / 无需求 / 纯后端 / 当前角色无权限 */
    function pageState(node, role, platform) {
        if (!pageVisible(node.meta, role, platform)) return "hidden";
        var reqs = node.reqs || [];
        if (!reqs.length) return "empty";
        var backendOnly = reqs.every(function (r) {
            return r.platform === "后端" || r.platform === "数据库";
        });
        return backendOnly ? "backend" : "req";
    }

    function stateLabel(state, short) {
        if (state === "hidden") return short ? "无权限" : "当前角色无权限";
        if (state === "backend") return "纯后端";
        if (state === "empty") return "无需求";
        return "有需求";
    }

    function stateChip(state, short) {
        return '<span class="reqp-state is-' + state + '">' + stateLabel(state, short) + "</span>";
    }

    /* 当前实际打开的页面 → 对应树节点（同名文件取需求更多的一个） */
    function findCurrentPageNode(platform) {
        var root = null;
        (treeRoot || []).forEach(function (r) { if (r.platform === platform) root = r; });
        if (!root) return null;
        var file = "";
        var period = "";
        if (platform === "app") {
            var f = document.getElementById("appFrame");
            var src = f ? (f.getAttribute("src") || f.src || "") : "";
            src = String(src).split("#")[0];
            var qi = src.indexOf("?");
            file = (qi >= 0 ? src.slice(0, qi) : src).split("/").pop();
            try { period = new URLSearchParams(qi >= 0 ? src.slice(qi + 1) : "").get("period") || ""; } catch (e) {}
        } else {
            file = location.pathname.split("/").pop() || "";
            try { period = new URLSearchParams(location.search).get("period") || ""; } catch (e) {}
        }
        file = String(file).toLowerCase();
        var best = null;
        (function walk(n) {
            if (n.type === "page" && n.meta && n.meta.file) {
                var mf = String(n.meta.file).split("?")[0].split("/").pop().toLowerCase();
                var ok = mf === file;
                if (ok && n.meta.period) ok = String(n.meta.period) === String(period);
                if (ok && (!best || n.reqs.length > best.reqs.length)) best = n;
            }
            n.children.forEach(walk);
        })(root);
        return best;
    }

    /* ============ 展开状态 ============ */
    function treeStorageKey(map) {
        return TREE_KEY_PREFIX + ((map && map.version) || "0");
    }

    function loadExpanded(map) {
        try {
            var raw = localStorage.getItem(treeStorageKey(map));
            if (raw) {
                var obj = JSON.parse(raw);
                if (obj && typeof obj === "object") return obj;
            }
        } catch (e) {}
        return {};
    }

    function persistExpanded() {
        try { localStorage.setItem(treeStorageKey(currentMap), JSON.stringify(expanded)); } catch (e) {}
    }

    function isExpanded(node) {
        if (Object.prototype.hasOwnProperty.call(expanded, node.key)) return !!expanded[node.key];
        return node.type === "root" || node.type === "l1";
    }

    function expandAncestors(node) {
        var p = node && node.parent;
        while (p) {
            expanded[p.key] = true;
            p = p.parent;
        }
    }

    /* ============ 页面跳转 ============ */
    function hrefOf(meta) {
        var href = meta.file || "";
        if (meta.period) href += (href.indexOf("?") >= 0 ? "&" : "?") + "period=" + encodeURIComponent(meta.period);
        return href;
    }

    function paramHref(href, params) {
        var qs = [];
        for (var k in params) {
            if (!Object.prototype.hasOwnProperty.call(params, k)) continue;
            if (params[k] == null || params[k] === "") continue;
            qs.push(encodeURIComponent(k) + "=" + encodeURIComponent(params[k]));
        }
        if (!qs.length) return href;
        return href + (href.indexOf("?") >= 0 ? "&" : "?") + qs.join("&");
    }

    /* opts.role：目标角色；opts.req：需要在目标页高亮的需求编号 */
    function navigateToPage(meta, targetPlatform, opts) {
        if (!meta || !meta.file) return;
        opts = opts || {};
        var href = hrefOf(meta);
        var shell = getPlatform();
        var role = opts.role || currentRole();
        var reqNo = opts.req;
        /* 跨平台：PC 页与 APP 页都能从同一棵目录树进入 */
        if (targetPlatform && targetPlatform !== shell) {
            var url;
            if (targetPlatform === "app") {
                url = new URL("../app/phone.html", location.href);
                url.searchParams.set("src", href);
            } else {
                url = new URL("../pc/" + href, location.href);
            }
            url.searchParams.set("role", role);
            if (reqNo != null) url.searchParams.set("__req", String(reqNo));
            location.href = url.href;
            return;
        }
        if (shell === "app") {
            var frame = document.getElementById("appFrame");
            if (frame) {
                var u2;
                try { u2 = new URL(location.href); } catch (e2) {}
                /* 角色变化时整页重载，保证手机壳角色切换与面板一致 */
                if (u2 && role !== currentRole()) {
                    u2.searchParams.set("src", href);
                    u2.searchParams.set("role", role);
                    if (reqNo != null) u2.searchParams.set("__req", String(reqNo));
                    location.href = u2.href;
                    return;
                }
                if (u2) {
                    u2.searchParams.set("src", href);
                    u2.searchParams.set("role", role);
                    if (reqNo != null) u2.searchParams.set("__req", String(reqNo));
                    history.replaceState(null, "", u2.href);
                }
                frame.src = paramHref(href, { __frame: 1, role: role, __req: reqNo });
                return;
            }
            location.href = paramHref(href, { role: role, __req: reqNo });
            return;
        }
        /* PC：目标角色不同则整页跳转，确保外壳 / 页面脚本按新角色初始化 */
        if (role !== currentRole()) {
            location.href = paramHref(href, { role: role, __req: reqNo });
            return;
        }
        /* PC：交给 shell.js 的 SPA 导航（捕获 a[href] 点击） */
        var a = document.createElement("a");
        a.href = paramHref(href, { role: role, __req: reqNo });
        a.style.display = "none";
        document.body.appendChild(a);
        try {
            a.dispatchEvent(new MouseEvent("click", { bubbles: true, cancelable: true, view: window }));
        } catch (e) {
            location.href = a.href;
        }
        if (a.parentNode) a.parentNode.removeChild(a);
    }

    /* ============ 渲染 ============ */
    function rowHtml(node, depth, expandable, selected, role, platform) {
        var pad = 6 + depth * 13;
        var caret = expandable
            ? '<span class="reqp-caret' + (isExpanded(node) ? " open" : "") + '">' + CARET + "</span>"
            : '<span class="reqp-caret is-leaf"></span>';
        var icon = iconOf(node);
        var isPage = node.type === "page";
        var n = (node.reqs || []).length;
        var state = isPage ? pageState(node, role, platform) : "";
        var disabled = state === "hidden";

        /* 数字只出现在页面节点：关联需求 N 条；模块节点不显示数字 */
        var tail = "";
        if (isPage) {
            if (state === "req") tail = '<span class="reqp-count" title="关联需求 ' + n + ' 条">' + n + "</span>";
            else if (state === "backend") tail = stateChip("backend", true) +
                (n ? '<span class="reqp-count" title="关联需求 ' + n + ' 条">' + n + "</span>" : "");
            else tail = stateChip(state, true);
        } else if (node.type === "noproto") {
            tail = n ? '<span class="reqp-count" title="关联需求 ' + n + ' 条">' + n + "</span>" : "";
        }

        var cls = "reqp-node-row" + (selected ? " is-active" : "") + (disabled ? " is-disabled" : "") +
            (node.type === "noproto" ? " is-noproto" : "");
        var title = node.name + (disabled ? "（当前角色无权限）" : "");
        return '<div class="' + cls + '" data-key="' + esc(node.key) + '" data-type="' + node.type + '"' +
            ' style="padding-left:' + pad + 'px" title="' + esc(title) + '">' +
            caret +
            '<span class="reqp-ic">' + icon + "</span>" +
            '<span class="reqp-label">' + esc(node.name) + "</span>" +
            tail +
            "</div>";
    }

    function walkNode(node, depth, role, platform, out) {
        var expandable = node.type !== "page" && node.type !== "noproto" && node.children.length > 0;
        var selected = node.key === selectedKey;
        out.push(rowHtml(node, depth, expandable, selected, role, platform));
        if (expandable && isExpanded(node)) {
            node.children.forEach(function (c) {
                walkNode(c, depth + 1, role, platform, out);
            });
        }
    }

    /* 需求卡片：编号 + 标题 + 说明 + 备注 + 一行灰色元信息
     * 平台/模块/当前页由左侧树表达；角色只在「非全角色」时标注，不再重复徽标与面包屑 */
    function itemHtml(req, currentPageName, roleLabels) {
        var roles = (req.roles || []).map(function (r) { return r === "county" ? "city" : r; });
        /* 角色按固定顺序展示，避免同一类需求换个顺序看起来不一致 */
        var roleNames = [];
        ALL_ROLES.forEach(function (k) {
            if (roles.indexOf(k) !== -1) roleNames.push(roleLabels[k] || ROLE_LABEL[k] || k);
        });
        var coversAll = roles.length >= ALL_ROLES.length && ALL_ROLES.every(function (k) {
            return roles.indexOf(k) !== -1;
        });

        var meta = [];
        if (req.kind) meta.push(esc(req.kind));
        if (roles.length && !coversAll) meta.push("适用角色：" + esc(roleNames.join(" / ")));
        var pages = req.pages || [];
        if (currentPageName == null) {
            /* 模块聚合视图：标注所属页面，便于定位 */
            if (pages.length) meta.push("所属页面：" + esc(pages.join(" / ")));
        } else {
            var others = pages.filter(function (p) { return p !== currentPageName; });
            if (others.length) meta.push("同时涉及：" + esc(others.join(" / ")));
        }

        var clickable = (req.pages || []).length > 0;

        return '<div class="reqp-item' + (clickable ? " is-link" : "") + '" data-no="' + esc(req.no) + '"' +
            (clickable ? ' title="点击进入对应页面并定位需求点"' : "") + ">" +
            '<div class="reqp-item-h">' +
            '  <span class="reqp-id">#' + esc(req.no) + "</span>" +
            '  <span class="reqp-item-t">' + esc(req.point) + "</span>" +
            "</div>" +
            '<div class="reqp-desc">' + esc(req.desc) + "</div>" +
            (req.note ? '<div class="reqp-note">备注：' + esc(req.note) + "</div>" : "") +
            (meta.length ? '<div class="reqp-item-meta">' + meta.join('<span class="sep">·</span>') + "</div>" : "") +
            "</div>";
    }

    /* 角色 chips 只做筛选，不显示数字 */
    function selectedNode() {
        return findNode(selectedKey);
    }

    /* 角色筛选紧跟详情区：只筛当前页需求，不显示数字，保持安静 */
    function chipsHtml(reqs) {
        return '<div class="reqp-roles" role="group" aria-label="按角色筛选当前页需求">' +
            '<span class="reqp-roles-label">只看</span>' +
            ROLE_FILTERS.map(function (f) {
                var hit = reqs.some(function (r) { return reqMatchRole(r, f.key); });
                var cls = "reqp-role-chip" + (hit ? " has" : " empty") + (roleFilter === f.key ? " on" : "");
                return '<button type="button" class="' + cls + '" data-rf="' + f.key + '">' + esc(f.label) + "</button>";
            }).join("") +
            "</div>";
    }

    /* 当前角色无权限时：仍展示角色筛选条，用深浅标出能查看该页面的角色 */
    function pageRoleChips(node, platform) {
        return '<div class="reqp-roles" role="group" aria-label="可查看该页面的角色">' +
            '<span class="reqp-roles-label">只看</span>' +
            ROLE_FILTERS.map(function (f) {
                var hit = true;
                if (f.key !== "all") {
                    var keys = f.roles || [f.key];
                    hit = keys.some(function (r) {
                        return pageVisible(node.meta, r === "county" ? "city" : r, platform);
                    });
                }
                var cls = "reqp-role-chip is-static" + (hit ? " has" : " empty");
                return '<span class="' + cls + '">' + esc(f.label) + "</span>";
            }).join("") +
            "</div>";
    }

    /* 模块聚合：递归收集下属页面需求，按编号去重
     * bypassRole=true 时忽略页面权限，仅用于判断「是否有需求被角色挡住」 */
    function collectModuleReqs(node, role, bypassRole) {
        var out = [];
        var seen = {};
        (function walk(n) {
            if (!bypassRole && n.type === "page" && !pageVisible(n.meta, role, n.platform)) return;
            (n.reqs || []).forEach(function (r) {
                var k = String(r.no);
                if (seen[k]) return;
                seen[k] = 1;
                out.push(r);
            });
            n.children.forEach(walk);
        })(node);
        return out;
    }

    /* 该模块下有需求、但当前角色看不到时，列出实际可查看的角色 */
    function moduleRoles(node) {
        var roles = [];
        ALL_ROLES.forEach(function (r) {
            if (collectModuleReqs(node, r).length) roles.push(roleName(r));
        });
        return roles;
    }

    function renderDetail(role, roleLabels) {
        if (!detailEl) return;
        var node = selectedNode();
        var platform = (node && node.platform) || getPlatform();
        var sig = [selectedKey, roleFilter, role, platform, (currentMap && currentMap.updated) || ""].join("|");
        if (sig === detailSig) return;
        detailSig = sig;

        if (!node) {
            detailEl.innerHTML = '<div class="reqp-detail-empty">当前页面未纳入本期需求目录；可从左侧目录选择其他页面查看关联需求。</div>';
            detailEl.scrollTop = 0;
            return;
        }
        var isPage = node.type === "page";
        var reqs = isPage ? (node.reqs || []) : collectModuleReqs(node, role);
        var shown = reqs.filter(function (r) { return reqMatchRole(r, roleFilter); });
        shown.sort(function (a, b) { return (Number(a.no) || 0) - (Number(b.no) || 0); });
        var state = "";
        if (isPage) state = pageState(node, role, platform);
        else if (node.type === "noproto") {
            state = (node.reqs || []).every(function (r) {
                return r.platform === "后端" || r.platform === "数据库";
            }) ? "backend" : "";
        }

        var head =
            '<div class="reqp-detail-h">' +
            '  <span class="reqp-detail-ic">' + iconOf(node) + "</span>" +
            '  <span class="reqp-detail-t">' + esc(node.name) + "</span>" +
            (state && state !== "req" ? stateChip(state, true) : "") +
            "</div>";

        var pageHidden = isPage && state === "hidden";
        if (pageHidden) {
            var pageRoles = ALL_ROLES.filter(function (r) {
                return pageVisible(node.meta, r, platform);
            }).map(function (r) { return esc(roleName(r)); });
            head += pageRoleChips(node, platform);
            head += '<div class="reqp-detail-stats">' +
                (pageRoles.length ? "该页面仅对 " + pageRoles.join(" / ") + " 开放" : "当前角色无权限访问此页面") +
                "</div>";
            detailEl.innerHTML = head + '<div class="reqp-detail-empty">当前角色无此页面权限，切换角色后可查看。</div>';
            detailEl.scrollTop = 0;
            return;
        }

        if (reqs.length) head += chipsHtml(reqs);

        /* 数字与下方卡片一致：只统计本次展示的条目；筛选时补充筛选条件 */
        var filterLabel = "";
        ROLE_FILTERS.forEach(function (f) { if (f.key === roleFilter) filterLabel = f.label; });
        var stats = "共 <b>" + shown.length + "</b> 条";
        if (roleFilter !== "all") stats += " · 筛选：" + esc(filterLabel);
        head += '<div class="reqp-detail-stats">' + stats + "</div>";

        if (!reqs.length) {
            var emptyMsg = isPage ? "该页面在功能清单中没有关联条目。" : "该模块下暂无关联需求。";
            if (!isPage) {
                /* 模块有需求但全部被角色挡住：说明谁能看，避免看起来像数据丢失 */
                var allReqs = collectModuleReqs(node, role, true);
                if (allReqs.length) {
                    var roles = moduleRoles(node);
                    var where = node.type === "root" ? "「" + esc(node.name) + "」" : "该模块";
                    emptyMsg = roles.length
                        ? where + "下的需求仅对 " + esc(roles.join(" / ")) + " 开放，当前角色（" + esc(roleName(role)) + "）没有可查看的条目。"
                        : "当前角色没有可查看的需求。";
                }
            }
            detailEl.innerHTML = head + '<div class="reqp-detail-empty">' + emptyMsg + "</div>";
            detailEl.scrollTop = 0;
            return;
        }
        if (!shown.length) {
            detailEl.innerHTML = head + '<div class="reqp-detail-empty">当前筛选下暂无需求，切回「全部」查看。</div>';
            detailEl.scrollTop = 0;
            return;
        }
        /* 页面视图不重复标注当前页；模块视图用 null 让卡片补上「所属页面」 */
        detailEl.innerHTML = head + shown.map(function (r) {
            return itemHtml(r, isPage ? node.name : null, roleLabels);
        }).join("");
        detailEl.scrollTop = 0;
    }

    function updateHeader() {
        if (!pageEl) return;
        var node = selectedNode();
        if (node) {
            var prefix = node.platform === "app" ? "APP" : "PC";
            /* 根节点直接用平台名，避免出现「PC · PC 端」 */
            pageEl.textContent = node.type === "root" ? node.name : prefix + " · " + breadcrumbOf(node);
            pageEl.title = node.key;
        } else {
            pageEl.textContent = "PC + APP · 需求目录";
            pageEl.title = "";
        }
    }

    function scrollKey() {
        return SCROLL_KEY_PREFIX + ((currentMap && currentMap.version) || "0") + "-" + getPlatform();
    }

    /* 树按签名增量刷新：内容未变不重写 DOM，重写时恢复滚动位置 */
    function renderTree(role, platform, force) {
        if (!treeEl || !treeRoot) return;
        var sig = [
            (currentMap && currentMap.version) || "",
            (currentMap && currentMap.updated) || "",
            platform, role, selectedKey, expandedKey,
            JSON.stringify(expanded)
        ].join("|");
        if (!force && sig === treeSig) return;
        treeSig = sig;
        var out = [];
        treeRoot.forEach(function (root) {
            walkNode(root, 0, role, root.platform, out);
        });
        treeEl.innerHTML = out.join("");
        treeEl.scrollTop = lastTreeScroll;
    }

    function renderAll(forceTree) {
        var map = currentMap || {};
        var platform = getPlatform();
        var role = currentRole();
        var roleLabels = map.roleLabels || ROLE_LABEL;
        renderTree(role, platform, forceTree);
        renderDetail(role, roleLabels);
        updateHeader();
        var verEl = document.getElementById("reqpVer");
        if (verEl) verEl.textContent = map.version ? "V" + map.version : "V—";
    }

    function onTreeClick(e) {
        var row = e.target.closest ? e.target.closest(".reqp-node-row") : null;
        if (!row || !treeEl.contains(row)) return;
        var node = findNode(row.getAttribute("data-key"));
        if (!node) return;

        /* 箭头只负责展开 / 折叠；点击行本身选中节点 */
        var caret = e.target.closest ? e.target.closest(".reqp-caret") : null;
        var isModule = node.type === "root" || node.type === "l1" || node.type === "l2";
        if (caret && isModule && node.children.length) {
            expanded[node.key] = !isExpanded(node);
            persistExpanded();
            renderAll(true);
            return;
        }

        selectedKey = node.key;
        if (node.type === "root") {
            /* 点击「PC 端 / APP 端」根节点：直接跳到对应平台首页 */
            navigateToPage({ file: "index.html" }, node.platform);
            renderAll(false);
            return;
        }
        if (node.type === "page") {
            if (node.meta && pageVisible(node.meta, currentRole(), node.platform)) {
                navigateToPage(node.meta, node.platform);
            }
            renderAll(false);
            return;
        }
        /* 选中模块：折叠状态下顺手展开，便于看到下属页面 */
        if (isModule && !isExpanded(node) && node.children.length) {
            expanded[node.key] = true;
            persistExpanded();
        }
        renderAll(true);
    }

    function mount() {
        if (rootEl) return;
        rootEl = document.createElement("aside");
        rootEl.className = "reqp" + (getPlatform() === "pc" ? " reqp--pc" : "");
        rootEl.setAttribute("aria-label", "需求目录");
        /* 折叠后保留左侧竖排把手（PC / APP 一致），点击把手展开 */
        var tabHtml =
            '<button class="reqp-tab" type="button" title="展开需求目录">' +
            '  <span class="reqp-tab-dot"></span>' +
            '  <span class="reqp-tab-txt">需求目录</span>' +
            "</button>";
        rootEl.innerHTML = tabHtml +
            '<div class="reqp-panel">' +
            '  <div class="reqp-head">' +
            '    <div class="reqp-head-main">' +
            '      <div class="reqp-title">需求目录<span class="reqp-title-tag" id="reqpVer">V—</span></div>' +
            '      <div class="reqp-page" id="reqpPage">—</div>' +
            "    </div>" +
            '    <button class="reqp-fold" id="reqpFold" type="button" title="收起面板">‹</button>' +
            "  </div>" +
            '  <div class="reqp-body" id="reqpBody">' +
            '    <div class="reqp-tree" id="reqpTree" aria-label="需求目录树"></div>' +
            '    <div class="reqp-gutter" id="reqpGutter" role="separator" aria-orientation="vertical" title="拖拽调整目录宽度（双击恢复默认）"></div>' +
            '    <div class="reqp-detail" id="reqpDetail" aria-label="当前页需求"></div>' +
            "  </div>" +
            "</div>";
        document.body.appendChild(rootEl);
        document.body.classList.add(getPlatform() === "pc" ? "reqp-pc" : "reqp-app");

        pageEl = document.getElementById("reqpPage");
        treeEl = document.getElementById("reqpTree");
        detailEl = document.getElementById("reqpDetail");

        /* 目录宽度：记忆上次拖拽结果 */
        try {
            var tw = parseFloat(localStorage.getItem(TREE_W_KEY));
            if (isFinite(tw) && tw >= MIN_TREE_W) rootEl.style.setProperty("--reqp-tree-w", Math.round(tw) + "px");
        } catch (e) {}

        /* 树滚动位置：同一版本 + 平台内保留 */
        try { lastTreeScroll = parseFloat(sessionStorage.getItem(scrollKey())) || 0; } catch (e) { lastTreeScroll = 0; }
        treeEl.addEventListener("scroll", function () {
            lastTreeScroll = treeEl.scrollTop;
            try { sessionStorage.setItem(scrollKey(), String(Math.round(lastTreeScroll))); } catch (e) {}
        }, { passive: true });

        bindGutter();

        rootEl.addEventListener("click", function (e) {
            var t = e.target;
            if (t.closest && t.closest(".reqp-fold")) { setCollapsed(true, true); return; }
            if (t.closest && t.closest(".reqp-tab")) { setCollapsed(false, true); return; }
            var chip = t.closest && t.closest(".reqp-role-chip[data-rf]");
            if (chip) {
                roleFilter = chip.getAttribute("data-rf") || "all";
                renderAll(false);
                return;
            }
            var item = t.closest && t.closest(".reqp-item[data-no]");
            if (item && detailEl && detailEl.contains(item)) {
                openReq(findReqByNo(item.getAttribute("data-no")));
                return;
            }
            onTreeClick(e);
        });

        var saved = null;
        try { saved = localStorage.getItem(COLLAPSE_KEY); } catch (e) {}
        setCollapsed(saved === "1", false);
    }

    /* 目录 / 需求两栏之间的分隔条：拖拽改宽并记忆 */
    function bindGutter() {
        var gutterEl = document.getElementById("reqpGutter");
        var bodyEl = document.getElementById("reqpBody");
        if (!gutterEl || !bodyEl) return;
        var dragging = false;
        var startX = 0;
        var startW = 0;

        function onMove(e) {
            if (!dragging) return;
            var max = Math.max(MIN_TREE_W + 40, bodyEl.clientWidth - 6 - MIN_DETAIL_W);
            var w = Math.min(max, Math.max(MIN_TREE_W, startW + e.clientX - startX));
            rootEl.style.setProperty("--reqp-tree-w", Math.round(w) + "px");
        }
        function onUp() {
            if (!dragging) return;
            dragging = false;
            document.body.classList.remove("reqp-dragging");
            document.removeEventListener("mousemove", onMove);
            document.removeEventListener("mouseup", onUp);
            try { localStorage.setItem(TREE_W_KEY, String(Math.round(treeEl.getBoundingClientRect().width))); } catch (e) {}
        }
        gutterEl.addEventListener("mousedown", function (e) {
            e.preventDefault();
            dragging = true;
            startX = e.clientX;
            startW = treeEl.getBoundingClientRect().width;
            document.body.classList.add("reqp-dragging");
            document.addEventListener("mousemove", onMove);
            document.addEventListener("mouseup", onUp);
        });
        gutterEl.addEventListener("dblclick", function () {
            rootEl.style.removeProperty("--reqp-tree-w");
            try { localStorage.removeItem(TREE_W_KEY); } catch (e) {}
        });
    }

    function refresh() {
        if (!document.body) return;
        currentMap = window.REQUIREMENTS_MAP || { reqs: [] };
        mount();
        var platform = getPlatform();
        var role = currentRole();

        treeRoot = buildTree(currentMap);

        var vk = treeStorageKey(currentMap);
        if (vk !== expandedKey) {
            expanded = loadExpanded(currentMap);
            expandedKey = vk;
        }

        var cur = findCurrentPageNode(platform);
        if (cur) {
            expandAncestors(cur);
            if (cur.key !== lastCurrentKey) {
                selectedKey = cur.key;
                lastCurrentKey = cur.key;
            }
        } else {
            /* 当前页面未纳入本期需求目录：不拿别的页面冒充当前页；手动选中的模块保留 */
            lastCurrentKey = "";
            var curSel = findNode(selectedKey);
            if (!curSel || curSel.type === "page") selectedKey = "";
        }
        var sel = findNode(selectedKey);
        if (sel) expandAncestors(sel);

        renderAll(false);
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

    function reqNoMatch(r, no) {
        return String(r && r.no) === String(no);
    }

    /* 需求可能挂在同文件的其他页面节点上（如报表总览 / 巡店管家），优先同平台页面节点 */
    function findNodeWithReq(no, platform) {
        var best = null;
        (treeRoot || []).forEach(function (root) {
            (function walk(n) {
                var has = (n.reqs || []).some(function (r) { return reqNoMatch(r, no); });
                if (has) {
                    var score = 0;
                    if (n.platform === platform) score += 4;
                    if (n.type === "page") score += 2;
                    if (!best || score > best.score) best = { node: n, score: score };
                }
                n.children.forEach(walk);
            })(root);
        });
        return best ? best.node : null;
    }

    function findReqByNo(no) {
        var reqs = (currentMap && currentMap.reqs) || [];
        for (var i = 0; i < reqs.length; i++) {
            if (reqNoMatch(reqs[i], no)) return reqs[i];
        }
        return null;
    }

    /* 需求卡点击：先挑「能访问该页面的角色」，再跳转并由页面徽章高亮对应需求点 */
    function roleForPage(meta, platform, req) {
        var roles = (req.roles || []).map(function (r) { return r === "county" ? "city" : r; });
        var cur = currentRole();
        if ((!roles.length || roles.indexOf(cur) !== -1) && pageVisible(meta, cur, platform)) return cur;
        for (var i = 0; i < roles.length; i++) {
            if (pageVisible(meta, roles[i], platform)) return roles[i];
        }
        for (var j = 0; j < ALL_ROLES.length; j++) {
            if (pageVisible(meta, ALL_ROLES[j], platform)) return ALL_ROLES[j];
        }
        return "";
    }

    function pageNodesOf(req) {
        var out = [];
        (treeRoot || []).forEach(function (root) {
            (function walk(n) {
                if (n.type === "page" && (n.reqs || []).indexOf(req) !== -1) out.push(n);
                n.children.forEach(walk);
            })(root);
        });
        return out;
    }

    function resolveReqTarget(req) {
        var nodes = pageNodesOf(req);
        if (!nodes.length) return null;
        var cur = selectedNode();
        var curPlatform = getPlatform();
        var best = null;
        nodes.forEach(function (n) {
            var role = roleForPage(n.meta, n.platform, req);
            if (!role) return;
            var score = (cur && n.key === cur.key ? 100 : 0) + (n.platform === curPlatform ? 10 : 0);
            if (!best || score > best.score) best = { node: n, role: role, score: score };
        });
        return best;
    }

    function focusPageBadge(no) {
        if (window.ReqBadges && window.ReqBadges.focus) {
            window.ReqBadges.focus(no);
            return true;
        }
        /* APP：徽章运行在手机壳 iframe 内 */
        var frame = document.getElementById("appFrame");
        try {
            if (frame && frame.contentWindow && frame.contentWindow.ReqBadges && frame.contentWindow.ReqBadges.focus) {
                frame.contentWindow.ReqBadges.focus(no);
                return true;
            }
        } catch (e) {}
        return false;
    }

    function openReq(req) {
        if (!req) return;
        var target = resolveReqTarget(req);
        if (!target) {
            /* 纯后端需求：没有可跳转页面，定位到所属模块并保持当前页 */
            var node = findNodeWithReq(req.no, getPlatform());
            if (node) {
                selectedKey = node.key;
                expandAncestors(node);
                persistExpanded();
                detailSig = "";
                renderAll(true);
            }
            return;
        }
        var cur = selectedNode();
        /* 已在目标页：不重复刷新，直接高亮页面徽章与需求卡 */
        if (cur && cur.type === "page" && cur.key === target.node.key &&
            target.role === currentRole() && target.node.platform === getPlatform()) {
            focusPageBadge(req.no);
            if (detailEl) {
                var cards = detailEl.querySelectorAll(".reqp-item");
                for (var i = 0; i < cards.length; i++) {
                    cards[i].classList.toggle("is-focus", cards[i].getAttribute("data-no") === String(req.no));
                }
            }
            return;
        }
        navigateToPage(target.node.meta, target.node.platform, { role: target.role, req: req.no });
    }

    /* 页面上的需求徽章点击后：展开面板 → 选中当前页 → 高亮对应需求卡 */
    function focusReq(no) {
        if (!rootEl) mount();
        if (!rootEl) return false;
        setCollapsed(false, true);
        roleFilter = "all";
        var platform = getPlatform();
        var node = findCurrentPageNode(platform);
        var has = node && (node.reqs || []).some(function (r) { return reqNoMatch(r, no); });
        if (!has) {
            var alt = findNodeWithReq(no, platform);
            if (alt) node = alt;
        }
        if (node) {
            selectedKey = node.key;
            expandAncestors(node);
            persistExpanded();
        }
        detailSig = "";
        renderAll(true);
        if (!detailEl) return false;
        var cards = detailEl.querySelectorAll(".reqp-item");
        var card = null;
        for (var i = 0; i < cards.length; i++) {
            if (String(cards[i].getAttribute("data-no")) === String(no)) { card = cards[i]; break; }
        }
        if (!card) return false;
        for (i = 0; i < cards.length; i++) cards[i].classList.remove("is-focus");
        card.classList.add("is-focus");
        try {
            card.scrollIntoView({ block: "nearest", inline: "nearest" });
        } catch (e) {
            card.scrollIntoView();
        }
        return true;
    }

    window.ReqPanel = { init: init, refresh: refresh, toggle: toggle, focusReq: focusReq };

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
