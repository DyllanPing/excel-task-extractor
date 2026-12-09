/* AI商企视界 —— 需求面板运行时（PC / APP 共用，按需求表目录展开树）
 * 数据源：js/requirements-map.js（window.REQUIREMENTS_MAP）
 * 目录层级：平台(PC/APP) → 一级模块 → 二级模块 → 页面 → 该页需求条目
 * 页面文件与角色可见性来自 map.pageFiles（file / period / top / side / roles）
 * 接入：PC 由 shell.js 自动加载；APP 由 app/phone.html 加载并在 iframe 切换后刷新
 */
(function () {
    "use strict";

    var ROLE_KEY = "vbw-proto-role";
    var COLLAPSE_KEY = "vbw-reqp-collapsed";
    var TREE_KEY_PREFIX = "vbw-reqp-tree-";
    var ROLE_LABEL = {
        platform: "平台管理员",
        city: "地市管理员",
        supervisor: "总部账号",
        enterprise: "企业账号"
    };

    var rootEl = null;
    var pageEl = null;
    var roleSelEl = null;
    var rolesEl = null;
    var tabNEl = null;
    var treeEl = null;
    var detailEl = null;
    var footEl = null;

    var roleFilter = "all";
    var currentMap = null;
    var treeRoot = null;
    var selectedKey = "";
    var lastCurrentKey = "";
    var expanded = {};
    var expandedKey = "";

    var ROLE_FILTERS = [
        { key: "all", label: "全部" },
        { key: "platform", label: "平台" },
        { key: "region", label: "地市", roles: ["city"] },
        { key: "supervisor", label: "总部" },
        { key: "enterprise", label: "企业" }
    ];

    var ICONS = {
        root: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8M12 16v4"/></svg>',
        folder: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/></svg>',
        page: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h9l4 4v14H6z"/><path d="M14 3v5h5"/></svg>',
        backend: '<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="7" rx="1.5"/><rect x="3" y="13" width="18" height="7" rx="1.5"/><path d="M7 7.5h.01M7 16.5h.01"/></svg>'
    };
    var CARET = '<svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></svg>';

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

    function currentTop() {
        return (document.body && document.body.getAttribute("data-top")) || "";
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

    function buildTree(map, platform) {
        var reqs = platformReqsOf(map, platform);
        var root = {
            type: "root", name: platform === "pc" ? "PC 端" : "APP 端", key: platform,
            children: [], reqs: [], parent: null
        };
        var modIndex = {};
        var pageIndex = {};

        function ensureModule(l1, l2) {
            var k1 = platform + "/" + l1;
            var n = modIndex[k1];
            if (!n) {
                n = { type: "l1", name: l1, key: k1, children: [], reqs: [], parent: root };
                modIndex[k1] = n;
                root.children.push(n);
            }
            var k2 = k1 + "/" + l2;
            var m = modIndex[k2];
            if (!m) {
                m = { type: "l2", name: l2, key: k2, children: [], reqs: [], parent: n };
                modIndex[k2] = m;
                n.children.push(m);
            }
            return m;
        }

        reqs.forEach(function (r) {
            var l1 = (r.l1 && r.l1[0]) || "未分类";
            var l2 = r.l2 || "未分类";
            var pages = r.pages || [];
            if (!pages.length) {
                var mod = ensureModule(l1, l2);
                var np = mod.noproto;
                if (!np) {
                    np = mod.noproto = {
                        type: "noproto", name: "后端 / 无原型需求", key: mod.key + "/__noproto",
                        children: [], reqs: [], parent: mod
                    };
                    mod.children.push(np);
                }
                np.reqs.push(r);
                return;
            }
            pages.forEach(function (name) {
                var meta = pageMeta(map, name);
                var pl1 = meta.l1 || l1;
                var pl2 = meta.l2 || l2;
                var mod2 = ensureModule(pl1, pl2);
                var pKey = mod2.key + "/p:" + name;
                var pn = pageIndex[pKey];
                if (!pn) {
                    pn = {
                        type: "page", name: name, key: pKey, children: [], reqs: [],
                        parent: mod2, meta: meta
                    };
                    pageIndex[pKey] = pn;
                    mod2.children.push(pn);
                }
                if (pn.reqs.indexOf(r) === -1) pn.reqs.push(r);
            });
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
        (function walk(n) {
            if (found) return;
            if (n.key === key) { found = n; return; }
            n.children.forEach(walk);
        })(treeRoot);
        return found;
    }

    function nodeCount(node) {
        var set = {};
        (function walk(n) {
            (n.reqs || []).forEach(function (r) { set[r.no] = 1; });
            n.children.forEach(walk);
        })(node);
        return Object.keys(set).length;
    }

    function firstPageKey(node) {
        var key = "";
        (function walk(n) {
            if (key) return;
            if (n.type === "page") { key = n.key; return; }
            n.children.forEach(walk);
        })(node);
        return key;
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

    /* 当前实际打开的页面 → 对应树节点（同名文件取需求更多的一个） */
    function findCurrentPageNode(root, platform) {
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

    function navigateToPage(meta) {
        if (!meta || !meta.file) return;
        var href = hrefOf(meta);
        if (getPlatform() === "app") {
            var frame = document.getElementById("appFrame");
            if (frame) {
                var src = href + (href.indexOf("?") >= 0 ? "&" : "?") + "__frame=1";
                frame.src = src;
                try {
                    var u = new URL(location.href);
                    u.searchParams.set("src", href);
                    history.replaceState(null, "", u.href);
                } catch (e) {}
                return;
            }
            location.href = href;
            return;
        }
        /* PC：交给 shell.js 的 SPA 导航（捕获 a[href] 点击） */
        var a = document.createElement("a");
        a.href = href;
        a.style.display = "none";
        document.body.appendChild(a);
        try {
            a.dispatchEvent(new MouseEvent("click", { bubbles: true, cancelable: true, view: window }));
        } catch (e) {
            location.href = href;
        }
        if (a.parentNode) a.parentNode.removeChild(a);
    }

    /* ============ 渲染 ============ */
    function rowHtml(node, depth, expandable, selected, disabled) {
        var pad = 6 + depth * 13;
        var caret = expandable
            ? '<span class="reqp-caret' + (isExpanded(node) ? " open" : "") + '">' + CARET + "</span>"
            : '<span class="reqp-caret is-leaf"></span>';
        var icon = node.type === "noproto" ? ICONS.backend
            : node.type === "page" ? ICONS.page
                : node.type === "root" ? ICONS.root : ICONS.folder;
        var n = (node.type === "page" || node.type === "noproto") ? (node.reqs || []).length : nodeCount(node);
        var badge = n ? '<span class="reqp-count">' + n + "</span>" : "";
        var off = disabled ? '<span class="reqp-off">不可见</span>' : "";
        var cls = "reqp-node-row" + (selected ? " is-active" : "") + (disabled ? " is-disabled" : "") +
            (node.type === "noproto" ? " is-noproto" : "");
        return '<div class="' + cls + '" data-key="' + esc(node.key) + '" data-type="' + node.type + '"' +
            ' style="padding-left:' + pad + 'px" title="' + esc(node.name + (disabled ? "（当前角色不可见）" : "")) + '">' +
            caret +
            '<span class="reqp-ic">' + icon + "</span>" +
            '<span class="reqp-label">' + esc(node.name) + "</span>" +
            off + badge +
            "</div>";
    }

    function walkNode(node, depth, role, platform, out) {
        var expandable = node.type !== "page" && node.type !== "noproto" && node.children.length > 0;
        var selected = node.key === selectedKey;
        var disabled = node.type === "page" ? !pageVisible(node.meta, role, platform) : false;
        out.push(rowHtml(node, depth, expandable, selected, disabled));
        if (expandable && isExpanded(node)) {
            node.children.forEach(function (c) {
                walkNode(c, depth + 1, role, platform, out);
            });
        }
    }

    function crumbHtml(req) {
        var parts = [(req.l1 || []).join(" / "), req.l2, req.l3].filter(function (p) { return p; });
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

    function itemHtml(req, role, roleLabels) {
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
            crumbHtml(req) +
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

    function selectedNode() {
        return findNode(selectedKey);
    }

    function renderDetail(role, roleLabels) {
        if (!detailEl) return;
        var node = selectedNode();
        if (!node) {
            detailEl.innerHTML = '<div class="reqp-detail-empty">从上方目录选择页面，查看该页关联需求。</div>';
            return;
        }
        var reqs = node.reqs || [];
        var shown = reqs.filter(function (r) { return reqMatchRole(r, roleFilter); });
        var icon = node.type === "noproto" ? ICONS.backend : ICONS.page;
        var head =
            '<div class="reqp-detail-h">' +
            '  <span class="reqp-detail-ic">' + icon + "</span>" +
            '  <span class="reqp-detail-t">' + esc(node.name) + "</span>" +
            "  <em>" + shown.length + (shown.length !== reqs.length ? " / " + reqs.length : "") + " 条</em>" +
            "</div>" +
            '<div class="reqp-detail-crumb">' + esc(breadcrumbOf(node)) + "</div>";
        if (!shown.length) {
            detailEl.innerHTML = head + '<div class="reqp-detail-empty">' +
                (reqs.length ? "当前筛选下暂无需求，切回「全部」查看。" : "该页面在功能清单中没有关联条目。") +
                "</div>";
            return;
        }
        detailEl.innerHTML = head + shown.map(function (r) {
            return itemHtml(r, role, roleLabels);
        }).join("");
    }

    function updateHeader(platform, role) {
        if (!pageEl) return;
        var node = selectedNode();
        var prefix = platform === "pc" ? "PC" : "APP";
        if (node) {
            pageEl.textContent = prefix + " · " + breadcrumbOf(node) + " · " + (node.reqs || []).length + " 条需求";
            pageEl.title = node.key;
        } else {
            pageEl.textContent = prefix + " · 需求目录";
            pageEl.title = "";
        }
    }

    function renderAll() {
        var map = currentMap || {};
        var platform = getPlatform();
        var role = currentRole();
        var roleLabels = map.roleLabels || ROLE_LABEL;
        var reqs = platformReqsOf(map, platform);
        if (treeEl && treeRoot) {
            var out = [];
            walkNode(treeRoot, 0, role, platform, out);
            treeEl.innerHTML = out.join("");
        }
        renderRoles(reqs);
        renderDetail(role, roleLabels);
        updateHeader(platform, role);
        if (roleSelEl) roleSelEl.value = role;
        syncRoleOptions();
        if (tabNEl) tabNEl.textContent = String(reqs.length);
        var verEl = document.getElementById("reqpVer");
        if (verEl) verEl.textContent = map.version ? "V" + map.version : "V—";
        if (footEl) {
            footEl.textContent = "需求来源：功能清单 V" + (map.version || "—") + "；按需求表目录展开，含前端与后端条目";
        }
    }

    function onTreeClick(e) {
        var row = e.target.closest ? e.target.closest(".reqp-node-row") : null;
        if (!row || !treeEl.contains(row)) return;
        var node = findNode(row.getAttribute("data-key"));
        if (!node) return;
        if (node.type === "root" || node.type === "l1" || node.type === "l2") {
            expanded[node.key] = !isExpanded(node);
            persistExpanded();
            renderAll();
            return;
        }
        selectedKey = node.key;
        if (node.type === "page" && node.meta && pageVisible(node.meta, currentRole(), getPlatform())) {
            navigateToPage(node.meta);
        }
        renderAll();
    }

    function mount() {
        if (rootEl) return;
        rootEl = document.createElement("aside");
        rootEl.className = "reqp" + (getPlatform() === "pc" ? " reqp--pc" : "");
        rootEl.setAttribute("aria-label", "需求目录");
        /* PC 用左上角「AI商企视界需求」标题开关，不再渲染竖排把手；APP 保留把手 */
        var tabHtml = getPlatform() === "pc" ? "" :
            '<button class="reqp-tab" type="button" title="展开需求目录">' +
            '  <span class="reqp-tab-dot"></span>' +
            '  <span class="reqp-tab-txt">需求目录</span>' +
            '  <span class="reqp-tab-n" id="reqpTabN">0</span>' +
            "</button>";
        rootEl.innerHTML = tabHtml +
            '<div class="reqp-panel">' +
            '  <div class="reqp-head">' +
            '    <div class="reqp-head-main">' +
            '      <div class="reqp-title">需求目录<span class="reqp-title-tag" id="reqpVer">V—</span></div>' +
            '      <div class="reqp-page" id="reqpPage">—</div>' +
            '      <label class="reqp-role" title="切换角色（停留在当前页）"><i></i><span>当前角色：</span><select id="reqpRoleSel" aria-label="切换角色"></select></label>' +
            '      <div class="reqp-roles" id="reqpRoles" aria-label="当前视图各角色需求数量"></div>' +
            "    </div>" +
            '    <button class="reqp-fold" id="reqpFold" type="button" title="收起面板">‹</button>' +
            "  </div>" +
            '  <div class="reqp-body" id="reqpBody">' +
            '    <div class="reqp-tree" id="reqpTree" aria-label="需求目录树"></div>' +
            '    <div class="reqp-detail" id="reqpDetail" aria-label="当前页需求"></div>' +
            "  </div>" +
            '  <div class="reqp-foot" id="reqpFoot">需求来源：功能清单</div>' +
            "</div>";
        document.body.appendChild(rootEl);
        document.body.classList.add(getPlatform() === "pc" ? "reqp-pc" : "reqp-app");

        pageEl = document.getElementById("reqpPage");
        roleSelEl = document.getElementById("reqpRoleSel");
        rolesEl = document.getElementById("reqpRoles");
        treeEl = document.getElementById("reqpTree");
        detailEl = document.getElementById("reqpDetail");
        footEl = document.getElementById("reqpFoot");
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
                renderAll();
                return;
            }
            onTreeClick(e);
        });

        rootEl.addEventListener("change", function (e) {
            var sel = e.target;
            if (sel && sel.id === "reqpRoleSel") switchRole(sel.value);
        });

        var saved = null;
        try { saved = localStorage.getItem(COLLAPSE_KEY); } catch (e) {}
        setCollapsed(saved === "1", false);
    }

    function refresh() {
        if (!document.body) return;
        mount();
        var map = window.REQUIREMENTS_MAP || { reqs: [] };
        currentMap = map;
        var platform = getPlatform();
        var role = currentRole();

        treeRoot = buildTree(map, platform);

        var vk = treeStorageKey(map);
        if (vk !== expandedKey) {
            expanded = loadExpanded(map);
            expandedKey = vk;
        }

        var cur = findCurrentPageNode(treeRoot, platform);
        if (cur) {
            expandAncestors(cur);
            if (cur.key !== lastCurrentKey) {
                selectedKey = cur.key;
                lastCurrentKey = cur.key;
            }
        } else {
            lastCurrentKey = "";
        }
        if (!findNode(selectedKey)) {
            selectedKey = firstPageKey(treeRoot) || "";
        }

        renderAll();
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
