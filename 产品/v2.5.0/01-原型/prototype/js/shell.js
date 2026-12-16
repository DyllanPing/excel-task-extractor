/* AI商企视界 2.4.0 —— PC 外壳（顶栏 + 左侧二级菜单 + SPA 无刷新导航）
 * 依赖 js/site.js（菜单与版本文案单一配置源），需在 shell.js 之前引入。
 * 用法：<body data-top="video|patrol" data-side="overview|inspection|…">
 * 页面需保留 #appTopbar 与 #appSidebar 占位。
 * 菜单切换默认无刷新导航（fetch 拉取目标页 → 整体替换 .main），失败自动回退整页跳转。
 */
(function () {
    "use strict";

    var S = window.Site;
    var VERSION = S.VERSION;
    var SELF_SRC = (document.currentScript && document.currentScript.src) || "";
    /* file:// 双击打开时的无刷新换页桥接模式（本页被父页面用隐藏 iframe 加载） */
    var SPA_BRIDGE = /[?&]__spabridge=1(?:&|$)/.test(location.search);

    function $all(sel, root) { return Array.prototype.slice.call((root || document).querySelectorAll(sel)); }

    /* ============ 页面需求面板：按页面路径挂载，SPA 换页后刷新 ============ */
    function loadReqPanelAssets() {
        if (window.ReqPanel) { window.ReqPanel.refresh(); return; }
        function abs(rel) {
            try { return new URL(rel, SELF_SRC).href; } catch (e) { return rel; }
        }
        if (!document.getElementById("reqpCss")) {
            var link = document.createElement("link");
            link.id = "reqpCss";
            link.rel = "stylesheet";
            link.href = abs("../css/req-panel.css");
            (document.head || document.documentElement).appendChild(link);
        }
        if (document.getElementById("reqpMap")) return;
        var mapScript = document.createElement("script");
        mapScript.id = "reqpMap";
        mapScript.src = abs("requirements-map.js");
        mapScript.onload = function () {
            if (window.ReqPanel) { window.ReqPanel.refresh(); return; }
            if (document.getElementById("reqpRuntime")) return;
            var run = document.createElement("script");
            run.id = "reqpRuntime";
            run.src = abs("req-panel.js");
            (document.head || document.documentElement).appendChild(run);
        };
        (document.head || document.documentElement).appendChild(mapScript);
    }

    /* ============ 页面需求徽章：与需求面板同页加载，SPA 换页后重建 ============ */
    function loadBadgeAssets() {
        if (window.ReqBadges) { window.ReqBadges.refresh(); return; }
        if (document.getElementById("reqbJs")) return;
        var s = document.createElement("script");
        s.id = "reqbJs";
        try { s.src = new URL("req-badges.js", SELF_SRC).href; } catch (e) { s.src = "req-badges.js"; }
        s.onload = function () { if (window.ReqBadges) window.ReqBadges.refresh(); };
        (document.head || document.documentElement).appendChild(s);
    }

    /* ============ 巡店管家企业切换器（仅平台 / 总部账号） ============ */
    function loadPatrolEnt() {
        if (window.PatrolEnt) { window.PatrolEnt.refresh(); return; }
        if (document.getElementById("patrolEntJs")) return;
        var s = document.createElement("script");
        s.id = "patrolEntJs";
        try { s.src = new URL("patrol-ent.js", SELF_SRC).href; } catch (e) { s.src = "patrol-ent.js"; }
        s.onload = function () { if (window.PatrolEnt) window.PatrolEnt.refresh(); };
        (document.head || document.documentElement).appendChild(s);
    }

    /* ============ 角色预览（原型可切换平台/地市/总部/企业） ============ */
    var ROLE_KEY = 'vbw-proto-role';

    /* 地市与区县已统一为「地市管理员」，旧 county 值做兼容映射 */
    function normRole(r) { return r === 'county' ? 'city' : r; }

    function currentRole() {
        var q = '';
        try { q = new URLSearchParams(location.search).get('role') || ''; } catch (e) {}
        q = normRole(q);
        if (q && S.PC_ROLES[q]) {
            try { localStorage.setItem(ROLE_KEY, q); } catch (e) {}
            return q;
        }
        try {
            var saved = normRole(localStorage.getItem(ROLE_KEY));
            if (saved && S.PC_ROLES[saved]) return saved;
        } catch (e) {}
        return 'enterprise';
    }
    S.currentRole = currentRole;

    function roleTops(role) {
        var cfg = S.PC_ROLES[role] || S.PC_ROLES.enterprise;
        return cfg.tops.map(function (key) {
            var t = S.PC_TOPS[key];
            if (!t) return null;
            var href = (cfg.overrides && cfg.overrides[key]) || t.href;
            return { key: key, text: t.text, href: href, stub: t.stub };
        }).filter(Boolean);
    }

    /* 存在角色专属页面的入口：切换角色后需切到该角色对应的页面（其余页面保持当前路径） */
    var ROLE_SCOPED_TOPS = { home: 1, account: 1 };

    function rolePageFor(role, top) {
        var cfg = S.PC_ROLES[role] || S.PC_ROLES.enterprise;
        /* 目标角色没有该入口时不跳转：保留当前页，由正文无权限空态兜底 */
        if (top && cfg.tops.indexOf(top) === -1) return '';
        if (!ROLE_SCOPED_TOPS[top]) return '';
        return (cfg.overrides && cfg.overrides[top]) || (S.PC_TOPS[top] && S.PC_TOPS[top].href) || '';
    }

    /* 角色与当前页面不匹配时整页切到该角色对应页，返回 true 表示已触发跳转 */
    function enforceRolePage(role) {
        var top = document.body.getAttribute('data-top') || '';
        var want = rolePageFor(role, top);
        if (!want) return false;
        var file = (location.pathname.split('/').pop() || '').toLowerCase();
        var wantFile = (want.split('?')[0].split('/').pop() || '').toLowerCase();
        if (!wantFile || file === wantFile) return false;
        location.replace(want + (location.search || ''));
        return true;
    }
    S.rolePageFor = rolePageFor;

    /* ============ 外壳渲染（幂等：首屏占位与 SPA 导航共用同一套） ============ */
    function resolveSide(side, search) {
        if (side === 'period') {
            var m = (search || location.search).match(/period=(day|week|month|year)/);
            side = m ? m[1] : 'day';
        }
        return side;
    }

    /* ============ 顶栏演示角色：切换入口放在平台内部 ============ */
    function roleLabel(role) {
        var cfg = S.PC_ROLES[role];
        return cfg ? cfg.name : role;
    }

    function roleMenuHtml(role) {
        return Object.keys(S.PC_ROLES).map(function (key) {
            var on = key === role;
            return '<button type="button" class="role-opt' + (on ? ' is-on' : '') + '" data-role="' + key +
                '" role="menuitemradio" aria-checked="' + (on ? 'true' : 'false') + '">' +
                S.PC_ROLES[key].name + '<i>✓</i></button>';
        }).join('');
    }

    /* 切换角色不做权限拦截：目标角色没有当前模块时，保留当前页并展示无权限空态 */
    function switchRole(role) {
        if (!S.PC_ROLES[role]) return;
        try { localStorage.setItem(ROLE_KEY, role); } catch (e) {}
        var top = document.body.getAttribute('data-top') || '';
        var want = rolePageFor(role, top);
        var url;
        try { url = want ? new URL(want, location.href) : new URL(location.href); }
        catch (e) { location.reload(); return; }
        url.searchParams.set('role', role);
        location.replace(url.href);
    }

    function bindUserRoleMenu() {
        var ui = document.getElementById('userInfo');
        if (!ui || ui.getAttribute('data-role-bound')) return;
        ui.setAttribute('data-role-bound', '1');
        var btn = ui.querySelector('.user-btn');
        if (btn) {
            btn.addEventListener('click', function (e) {
                e.stopPropagation();
                var open = ui.classList.toggle('open');
                btn.setAttribute('aria-expanded', open ? 'true' : 'false');
            });
        }
        ui.addEventListener('click', function (e) {
            var opt = e.target.closest ? e.target.closest('.role-opt') : null;
            if (!opt) return;
            e.stopPropagation();
            switchRole(opt.getAttribute('data-role'));
        });
        document.addEventListener('click', function () {
            ui.classList.remove('open');
            var b = ui.querySelector('.user-btn');
            if (b) b.setAttribute('aria-expanded', 'false');
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape') ui.classList.remove('open');
        });
    }

    function syncUserRole(role) {
        var ui = document.getElementById('userInfo');
        if (!ui) return;
        var name = ui.querySelector('.user-btn .name');
        if (name) name.textContent = roleLabel(role);
        Array.prototype.forEach.call(ui.querySelectorAll('.role-opt'), function (o) {
            var on = o.getAttribute('data-role') === role;
            o.classList.toggle('is-on', on);
            o.setAttribute('aria-checked', on ? 'true' : 'false');
        });
    }

    /* 当前角色无权访问当前模块：正文区盖一层空态，顶栏 / 目录仍按角色展示 */
    function applyRoleGate(role, top) {
        var cfg = S.PC_ROLES[role] || S.PC_ROLES.enterprise;
        var denied = !!top && cfg.tops.indexOf(top) === -1;
        document.body.classList.toggle('role-denied', denied);
        var old = document.querySelector('.role-denied-box');
        if (old) old.parentNode.removeChild(old);
        if (!denied) return;
        var main = document.querySelector('.main');
        if (!main) return;
        var label = (S.PC_TOPS[top] && S.PC_TOPS[top].text) || top;
        var box = document.createElement('div');
        box.className = 'role-denied-box';
        box.innerHTML =
            '<div class="role-denied-card">' +
            '<div class="role-denied-ic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="10" width="16" height="10" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/></svg></div>' +
            '<h3>当前角色无此模块权限</h3>' +
            '<p>' + cfg.name + ' 不包含「' + label + '」模块，可从顶栏进入该角色开放的其他模块，或在右上角切换角色。</p>' +
            '</div>';
        main.appendChild(box);
    }

    function buildTopHtml(role, top) {
        var items = roleTops(role);
        return [
            '<header class="topbar" data-top="' + top + '">',
            '  <div class="menu-header">',
            '    <div class="header-left">',
            '      <div class="vbw-logo">',
            '        <img class="vbw-logo__logo" src="../images/logo.png" alt="AI商企视界"/>',
            '        <span class="vbw-logo__title">AI商企视界</span>',
            '      </div>',
            '      <nav class="topnav">',
            items.map(function (t) {
                var cls = 'top-item' + (t.key === top ? ' active' : '');
                if (t.href) return '        <div class="' + cls + '" data-key="' + t.key + '" onclick="location.href=\'' + t.href + '\'">' + t.text + '</div>';
                return '        <div class="' + cls + '" data-key="' + t.key + '" data-stub="' + t.stub + '">' + t.text + '</div>';
            }).join('\n'),
            '      </nav>',
            '    </div>',
            '    <div class="user-info" id="userInfo">',
            '      <img class="user-guide" src="../images/guide.png" alt="用户指南"/>',
            '      <button class="user-btn" type="button" aria-haspopup="menu" aria-expanded="false" title="切换演示角色">',
            '        <img class="avatar" src="../images/avatar.png" alt="头像"/>',
            '        <span class="info"><span class="name">' + roleLabel(role) + '</span><svg class="caret" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="#000" stroke-opacity=".45" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg></span>',
            '      </button>',
            '      <div class="role-menu" role="menu" aria-label="切换演示角色">',
            '        <div class="role-menu-h">演示角色</div>',
            '        ' + roleMenuHtml(role),
            '      </div>',
            '    </div>',
            '  </div>',
            '</header>'
        ].join('\n');
    }

    function badgeHtml(it) {
        var b = typeof it.badge === 'function' ? it.badge() : it.badge;
        return b ? '<span class="menu-badge">' + b + '</span>' : '';
    }

    /* 巡店管家：仅本次会话首次进入时分组全部收起，之后自动展开当前选中项所在分组 */
    function patrolMenuFirstVisit() {
        try {
            if (sessionStorage.getItem('vbw-patrol-menu-seen')) return false;
            sessionStorage.setItem('vbw-patrol-menu-seen', '1');
            return true;
        } catch (e) { return false; }
    }

    function buildSideHtml(role, top, side) {
        var cfg = S.PC_ROLES[role] || S.PC_ROLES.enterprise;
        if (cfg.tops.indexOf(top) === -1) return '';
        var patrolTop = top === 'patrol';
        var patrolFirst = patrolTop ? patrolMenuFirstVisit() : false;
        var items = S.PC_SIDE[top] || [];
        var allow = cfg.sides && cfg.sides[top];
        if (allow) {
            items = items.map(function (it) {
                if (it.group) {
                    var leaf = (it.items || []).filter(function (l) { return allow.indexOf(l.key) !== -1; });
                    if (!leaf.length) return null;
                    var g = {};
                    for (var k in it) { if (Object.prototype.hasOwnProperty.call(it, k)) g[k] = it[k]; }
                    g.items = leaf;
                    return g;
                }
                return allow.indexOf(it.key) !== -1 ? it : null;
            }).filter(Boolean);
        }
        if (!items.length) return '';
        var menuHtml = items.map(function (it) {
            if (it.group) {
                /* 首次进入全部收起；再次进入时选中项所在分组展开 */
                var hasActive = it.items.some(function (l) { return l.key === side; });
                var folded = patrolTop && (patrolFirst || !hasActive);
                var leaf = it.items.map(function (l) {
                    return '<div class="menu-item leaf' + (l.key === side ? ' active' : '') + '" data-key="' + l.key + '" onclick="location.href=\'' + l.href + '\'">' + l.text + badgeHtml(l) + '</div>';
                }).join('');
                return '<div class="menu-item group-title' + (folded ? ' closed' : '') + '" onclick="this.classList.toggle(\'closed\');this.nextElementSibling.classList.toggle(\'closed\')">' +
                    '<span class="m-ic">' + it.icon + '</span><span>' + it.group + '</span><span class="arrow">›</span></div>' +
                    '<div class="lvl3' + (folded ? ' closed' : '') + '">' + leaf + '</div>';
            }
            var cls = 'menu-item sub' + (it.sep ? ' menu-sep' : '') + (it.key === side ? ' active' : '');
            return '<div class="' + cls + '" data-key="' + it.key + '" onclick="location.href=\'' + it.href + '\'">' +
                '<span class="m-ic">' + it.icon + '</span><span>' + it.text + '</span>' + badgeHtml(it) + '</div>';
        }).join('');
        return '<aside class="sidebar" data-top="' + top + '">' +
            '  <nav class="menu"><div class="subnav on">' + menuHtml + '</div></nav>' +
            '  <div class="sidebar-foot">V' + VERSION + '</div>' +
            '</aside>';
    }

    /* 总部账号只读：只隐藏写操作入口，查询 / 筛选 / 导出 / 查看详情保持可用
     * 视频设备算法配置同样只读，不开放任何写操作 */
    function applyRoleReadonly(role, top) {
        document.body.classList.toggle('role-readonly', role === 'supervisor');
        if (document.getElementById('vbwRoCss')) return;
        var st = document.createElement('style');
        st.id = 'vbwRoCss';
        st.textContent = [
            '.vbw-ro-tag{display:inline-flex;align-items:center;height:24px;padding:0 9px;border-radius:6px;background:#f2f3f5;color:var(--text-3);font-size:12px;white-space:nowrap;align-self:center}',
            'body.role-readonly .page-head .btn.primary{display:none!important}',
            'body.role-readonly [data-ro-hide]{display:none!important}',
            'body.role-readonly #storeListContainer .btn.sm{display:none!important}',
            'body.role-readonly .op-col{display:none!important}',
            'body.role-readonly .camera-tag .remove{display:none!important}',
            '.ro-only{display:none!important}',
            'body.role-readonly .ro-only{display:revert!important}'
        ].join('');
        (document.head || document.documentElement).appendChild(st);
    }

    /* 总部账号未绑定企业：报表页整模块空态（保留页头，隐藏图表与指标） */
    function applySupEmptyReport(role) {
        if (role !== 'supervisor' || !window.Site || !Site.supNoBinding || !Site.supNoBinding()) return;
        var file = (location.pathname.split('/').pop() || '').toLowerCase();
        if (!/^report-(overview|period|store-compare|area-compare|holiday)\.html$/.test(file)) return;
        var main = document.querySelector('.main');
        if (!main) return;
        var content = main.querySelector('.content') || main;
        var page = content.querySelector('.page') || content;
        if (page.querySelector('.sup-report-empty')) return;
        var head = page.querySelector('.page-head');
        Array.prototype.forEach.call(Array.prototype.slice.call(page.children), function (el) {
            if (el !== head) el.style.display = 'none';
        });
        var box = document.createElement('div');
        box.className = 'sup-report-empty';
        box.style.cssText = 'margin:16px 0;padding:80px 20px;text-align:center;color:#99a0ab;font-size:14px;background:#fff;border-radius:12px;border:1px solid #eef0f4;';
        box.textContent = '当前总部账号未绑定企业，暂无报表数据';
        page.appendChild(box);
    }

    function mountShell(role, top, side) {
        /* 顶栏：首屏从占位生成；此后同壳复用，仅切换高亮（模块内导航顶栏零重建、零闪烁） */
        var tb = document.querySelector('.topbar');
        if (!tb) {
            var w1 = document.createElement('div');
            w1.innerHTML = buildTopHtml(role, top);
            var ph = document.getElementById('appTopbar');
            if (ph) ph.parentNode.replaceChild(w1.firstChild, ph);
            else document.body.insertBefore(w1.firstChild, document.body.firstChild);
        } else {
            $all('.top-item', tb).forEach(function (el) {
                el.classList.toggle('active', el.getAttribute('data-key') === top);
            });
            tb.setAttribute('data-top', top);
        }
        syncUserRole(role);
        bindUserRoleMenu();
        applyRoleGate(role, top);
        applyRoleReadonly(role, top);
        applySupEmptyReport(role);
        if (role === 'supervisor') {
            var head = document.querySelector('.main .page-head');
            if (head && !head.querySelector('.vbw-ro-tag')) {
                var tag = document.createElement('span');
                tag.className = 'vbw-ro-tag';
                tag.textContent = '总部账号 · 数据范围：已绑定企业';
                head.appendChild(tag);
            }
        }
        if (top === "patrol" && (role === "platform" || role === "supervisor")) loadPatrolEnt();
        /* 侧栏：同模块仅切换高亮；跨模块或首次才重建/增删 */
        var sb = document.querySelector('.sidebar');
        var sideHtml = buildSideHtml(role, top, side);
        if (!sideHtml) {
            if (sb) sb.parentNode.removeChild(sb);
            else { var oldPh = document.getElementById('appSidebar'); if (oldPh) oldPh.parentNode.removeChild(oldPh); }
            return;
        }
        if (sb && sb.getAttribute('data-top') === top) {
            $all('.menu-item.sub, .menu-item.leaf', sb).forEach(function (el) {
                el.classList.toggle('active', el.getAttribute('data-key') === side);
            });
            return;
        }
        var w2 = document.createElement('div');
        w2.innerHTML = sideHtml;
        var fresh = w2.firstChild;
        if (sb) { sb.parentNode.replaceChild(fresh, sb); return; }
        var ph2 = document.getElementById('appSidebar');
        if (ph2) { ph2.parentNode.replaceChild(fresh, ph2); return; }
        /* 从无侧栏页（如视频设备）切回时侧栏与占位均已移除，把新侧栏插回 .main 之前 */
        var mainEl = document.querySelector('.main');
        (mainEl ? mainEl.parentNode : document.body).insertBefore(fresh, mainEl);
    }

    var bootRole = currentRole();
    if (enforceRolePage(bootRole)) return;
    mountShell(bootRole, document.body.getAttribute('data-top') || 'home',
        resolveSide(document.body.getAttribute('data-side') || ''));

    /* 作为隐藏 iframe 被父页面加载时：把渲染完成的 .main 回传，由父页面无刷新替换 */
    if (SPA_BRIDGE) {
        var postBridge = function () {
            try {
                var main = document.querySelector(".main");
                if (!main) return;
                var token = "";
                try { token = new URLSearchParams(location.search).get("__spatoken") || ""; } catch (e) {}
                window.parent.postMessage({
                    __vbwSpa: token,
                    payload: {
                        top: document.body.getAttribute("data-top") || "home",
                        side: document.body.getAttribute("data-side") || "",
                        title: document.title,
                        main: main.outerHTML,
                        styles: $all("style[data-page-style]").map(function (s) { return s.textContent; }),
                        floats: $all("[data-page-float]").map(function (el) { return el.outerHTML; }),
                        inline: $all("script:not([src])").map(function (s) { return s.textContent; }).filter(function (t) { return t.trim(); }),
                        ext: $all("script[src]").map(function (s) { return s.getAttribute("src"); })
                    }
                }, "*");
            } catch (e) {}
        };
        if (document.readyState === "complete") setTimeout(postBridge, 0);
        else window.addEventListener("load", function () { setTimeout(postBridge, 0); });
        return;
    }

    loadReqPanelAssets();
    loadBadgeAssets();

    /* ============ SPA 无刷新导航 v2（换页单帧完成：消除骨架闪现 / 整页回退 / 定时器残留） ============ */
    var navLock = false, pendingHref = null, navEpoch = 0;
    /* 当前已渲染页面文件：file:// 下地址栏不会随 SPA 变化，需据此判断“是否已在该页” */
    var currentPagePath = (location.pathname.split('/').pop() || '').toLowerCase();

    /* 页面定时器登记：换页时清理上一页遗留的 setInterval（如经营报表每 4 秒实时推送循环），
       防止旧页定时器对新页面同 ID 元素重复触发造成闪跳 */
    var _setInterval = window.setInterval;
    var pageIntervals = [];
    window.setInterval = function (fn, t) {
        var id = _setInterval.apply(window, arguments);
        pageIntervals.push({ epoch: navEpoch, id: id });
        return id;
    };
    function clearStaleIntervals() {
        pageIntervals = pageIntervals.filter(function (r) {
            if (r.epoch < navEpoch) { try { clearInterval(r.id); } catch (e) {} return false; }
            return true;
        });
    }

    /* fetch + 失败重试一次：本地静态服务器偶发抖动不再直接触发整页跳转 */
    function fetchText(href, retry) {
        return fetch(href, { cache: 'no-cache' }).then(function (res) {
            if (!res.ok) throw new Error('HTTP ' + res.status);
            return res.text();
        }, function () {
            if (retry > 0) return fetchText(href, retry - 1);
            throw new Error('fetch failed');
        });
    }

    function scriptAbs(src, base) {
        try { return new URL(src, base); } catch (e) { return null; }
    }

    /* 补载目标页引用而当前页缺失的外链脚本（按文档顺序串行，按 pathname 去重避免重复执行） */
    function loadMissingScripts(doc, baseUrl) {
        var loaded = {};
        $all('script[src]').forEach(function (s) {
            var u = scriptAbs(s.getAttribute('src'), location.href);
            if (u) loaded[u.pathname] = 1;
        });
        var chain = Promise.resolve();
        $all('script[src]', doc).forEach(function (s) {
            var u = scriptAbs(s.getAttribute('src'), baseUrl);
            if (!u || loaded[u.pathname]) return;
            loaded[u.pathname] = 1;
            chain = chain.then(function () {
                return new Promise(function (resolve) {
                    var el = document.createElement('script');
                    el.src = u.href;
                    el.onload = resolve;
                    el.onerror = resolve;
                    (document.head || document.documentElement).appendChild(el);
                });
            });
        });
        return chain;
    }

    /* 按文档顺序执行目标页内联脚本（业务 IIFE，appendChild 同步执行） */
    function runInlineScripts(doc) {
        $all('script:not([src])', doc).forEach(function (s) {
            var code = s.textContent || '';
            if (!code.trim()) return;
            var el = document.createElement('script');
            el.textContent = code;
            (document.body || document.head).appendChild(el);
            el.parentNode.removeChild(el);
        });
    }

    /* 同步页面级资产：内嵌样式 + .main 外的浮层 DOM（SPA 只替换 .main，这些需手动搬运） */
    function syncPageAssets(doc) {
        $all('style[data-page-style]').forEach(function (s) { s.parentNode.removeChild(s); });
        $all('[data-page-float]').forEach(function (el) { el.parentNode.removeChild(el); });
        $all('style[data-page-style]', doc).forEach(function (s) {
            var el = document.createElement('style');
            el.setAttribute('data-page-style', '');
            el.textContent = s.textContent;
            (document.head || document.documentElement).appendChild(el);
        });
        $all('[data-page-float]', doc).forEach(function (el) {
            document.body.appendChild(el);
        });
    }

    /* file:// 直接双击打开时浏览器禁止 fetch 本地页面：用隐藏 iframe 加载目标页，
       目标页把渲染完成的 .main 通过 postMessage 回传，实现无刷新换页（本地服务仍走 fetch） */
    function loadDocViaBridge(href) {
        return new Promise(function (resolve, reject) {
            var token = "b" + Date.now().toString(36) + Math.random().toString(36).slice(2);
            var frame = document.createElement("iframe");
            frame.setAttribute("aria-hidden", "true");
            frame.tabIndex = -1;
            frame.style.cssText = "position:fixed;left:-10000px;top:0;width:1280px;height:900px;border:0;visibility:hidden;pointer-events:none";
            function done(err, payload) {
                clearTimeout(timer);
                window.removeEventListener("message", onMessage);
                if (frame.parentNode) frame.parentNode.removeChild(frame);
                if (err) reject(err); else resolve(payload);
            }
            function onMessage(ev) {
                var d = ev.data;
                if (!d || d.__vbwSpa !== token || ev.source !== frame.contentWindow || !d.payload) return;
                done(null, d.payload);
            }
            var timer = setTimeout(function () { done(new Error("bridge timeout")); }, 10000);
            window.addEventListener("message", onMessage);
            frame.src = href + (href.indexOf("?") >= 0 ? "&" : "?") +
                "__spabridge=1&__spatoken=" + encodeURIComponent(token);
            document.body.appendChild(frame);
        });
    }

    /* 把 iframe 回传的数据还原成与 DOMParser 等价的文档结构，复用后续换页流程 */
    function docFromBridge(p) {
        var doc = document.implementation.createHTMLDocument(p.title || "");
        doc.body.setAttribute("data-top", p.top || "home");
        doc.body.setAttribute("data-side", p.side || "");
        (p.floats || []).forEach(function (html) {
            var w = doc.createElement("div");
            w.innerHTML = html;
            while (w.firstChild) doc.body.appendChild(w.firstChild);
        });
        var wrap = doc.createElement("div");
        wrap.innerHTML = p.main || "";
        if (wrap.firstElementChild) doc.body.appendChild(wrap.firstElementChild);
        (p.ext || []).forEach(function (src) {
            var s = doc.createElement("script");
            s.src = src;
            doc.body.appendChild(s);
        });
        (p.inline || []).forEach(function (code) {
            var s = doc.createElement("script");
            s.textContent = code;
            doc.body.appendChild(s);
        });
        (p.styles || []).forEach(function (css) {
            var st = doc.createElement("style");
            st.setAttribute("data-page-style", "");
            st.textContent = css;
            doc.head.appendChild(st);
        });
        doc.title = p.title || "";
        return doc;
    }

    function navigate(href, push) {
        var url;
        try { url = new URL(href, location.href); } catch (e) { location.href = href; return; }
        /* SPA 换页保留当前角色，避免刷新或分享链接后角色丢失 */
        try {
            if (!url.searchParams.get('role')) url.searchParams.set('role', currentRole());
        } catch (e) {}
        var isLocal = url.origin === location.origin && /\.html?$/i.test(url.pathname);
        if (!isLocal) { location.href = url.href; return; }
        var sameFile = currentPagePath === (url.pathname.split('/').pop() || '').toLowerCase();
        if (push !== false && url.href === location.href && sameFile) return;  /* 点击当前页菜单：无动作，不重放 */
        if (navLock) { pendingHref = url.href; return; }           /* 飞行中点击排队，结束后接续最后一次 */

        navLock = true;
        navEpoch++;
        clearStaleIntervals();

        var loadDoc = location.protocol === 'file:'
            ? loadDocViaBridge(url.href).then(docFromBridge)
            : fetchText(url.href, 1).then(function (text) {
                return new DOMParser().parseFromString(text, 'text/html');
            });
        loadDoc
            .then(function (doc) {
                var newMain = doc.querySelector('.main');
                var curMain = document.querySelector('.main');
                if (!newMain || !curMain) throw new Error('missing .main');

                if (doc.title) document.title = doc.title;
                var top = doc.body.getAttribute('data-top') || 'home';
                var side = resolveSide(doc.body.getAttribute('data-side') || '', url.search);
                document.body.setAttribute('data-top', top);
                document.body.setAttribute('data-side', doc.body.getAttribute('data-side') || '');

                /* 核心时序：先在旧页面仍可见时补载缺失脚本，脚本就绪后在同一帧内完成
                   「清旧页 → 换内容 → 挂外壳 → 落地址 → 执行页面脚本」，
                   浏览器只绘制一次，消除「空白骨架闪现」 */
                return loadMissingScripts(doc, url.href).then(function () {
                    var oldContent = curMain.querySelector('.content');
                    if (oldContent && oldContent._mo) oldContent._mo.disconnect();
                    syncPageAssets(doc);
                    curMain.parentNode.replaceChild(newMain, curMain);
                    currentPagePath = (url.pathname.split('/').pop() || '').toLowerCase();
                    mountShell(currentRole(), top, side);
                    if (push !== false) { try { history.pushState({}, '', url.href); } catch (e) {} }

                    try {
                        runInlineScripts(doc);
                        initShellExtras();
                        if (window.AppShell) window.AppShell.syncDates();
                        if (window.ReqPanel) window.ReqPanel.refresh();
                        if (window.ReqBadges) window.ReqBadges.refresh();
                        applySupEmptyReport(currentRole());
                    } catch (err) {
                        /* 页面脚本异常只记录不回退：骨架已换上，整页跳转反而放大闪烁 */
                        console.error('[SPA] 页面脚本执行异常：', err);
                    }

                    window.scrollTo(0, 0);
                    var c = document.querySelector('.content');
                    if (c) c.scrollTop = 0;
                });
            })
            .then(function () {
                navLock = false;
                if (pendingHref) { var next = pendingHref; pendingHref = null; navigate(next, true); }
            })
            .catch(function (err) {
                console.error('[SPA] 无刷新导航失败，回退整页跳转：', err);
                navLock = false;
                pendingHref = null;
                location.href = url.href;
            });
    }

    /* 菜单/链接点击 → 无刷新导航（capture 阶段拦下原生 location.href 跳转） */
    document.addEventListener('click', function (e) {
        if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
        var el = e.target.closest ? e.target.closest('[onclick],a[href]') : null;
        if (!el) return;
        var href = null;
        if (el.tagName === 'A' && el.getAttribute('href')) {
            href = el.getAttribute('href');
        } else {
            var m = (el.getAttribute('onclick') || '').match(/location\.href\s*=\s*['"]([^'"]+)['"]/);
            if (m) href = m[1];
        }
        if (!href || href === '#' || /^(javascript:|#)/i.test(href)) return;
        e.preventDefault();
        e.stopPropagation();
        navigate(href, true);
    }, true);

    // 本版未覆盖的模块：统一进入「功能说明」空态页（无刷新）
    document.addEventListener('click', function (e) {
        var el = e.target.closest ? e.target.closest('[data-stub]') : null;
        if (!el) return;
        e.stopPropagation();
        navigate('coming-soon.html?name=' + encodeURIComponent(el.getAttribute('data-stub')), true);
    });

    window.addEventListener('popstate', function () {
        navigate(location.href, false);
    });

    /* ============ 日期选择器（对齐 2.3.0 演示稿统一组件） ============ */
    function pad2(n) { return (n < 10 ? '0' : '') + n; }
    function ymd(d) { return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate()); }
    function parseYMD(s) { var a = String(s).split('-'); return new Date(+a[0], +a[1] - 1, +a[2]); }
    function addDays(d, n) { var x = new Date(d.getTime()); x.setDate(x.getDate() + n); return x; }

    var DP_ICON = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="5" width="18" height="16" rx="2.5"/><path d="M3 10h18M8 3v4M16 3v4"/></svg>';
    var DP_WEEK = ['一', '二', '三', '四', '五', '六', '日'];
    var DP_FULL = ['日', '一', '二', '三', '四', '五', '六'];

    function dpMin(inp) { return inp.getAttribute('min') || '2025-01-01'; }
    function dpMax(inp) { return inp.getAttribute('max') || '2026-12-31'; }
    function dpWeekday(iso) { return (parseYMD(iso).getDay() + 6) % 7; }

    function closeDatePickers() { $all('.dp.open').forEach(function (p) { p.classList.remove('open'); }); }

    function syncDpText(p) {
        var v = p._inp.value;
        p.querySelector('.dp-txt').textContent = v || '选择日期';
        p.querySelector('.dp-wd').textContent = v ? '周' + DP_FULL[dpWeekday(v)] : '';
        p.querySelector('.dp-hint').textContent = v ? v + ' · 周' + DP_FULL[dpWeekday(v)] : '请选择日期';
    }

    function renderDP(p) {
        var inp = p._inp, y = p._y, mo = p._m;
        var first = new Date(y, mo, 1);
        var start = addDays(first, -(first.getDay() + 6) % 7);
        var min = dpMin(inp), max = dpMax(inp);
        var todayIso = ymd(new Date());
        var grid = '';
        for (var i = 0; i < 42; i++) {
            var d = addDays(start, i);
            var iso = ymd(d);
            var dis = iso < min || iso > max;
            var cls = 'dp-day' + (d.getMonth() !== mo ? ' out' : '') + (iso === inp.value ? ' sel' : '') + (iso === todayIso ? ' today' : '');
            grid += '<button type="button" class="' + cls + '" data-d="' + iso + '"' + (dis ? ' disabled' : '') + '>' + d.getDate() + '</button>';
        }
        p.querySelector('.dp-title').textContent = y + ' 年 ' + (mo + 1) + ' 月';
        p.querySelector('.dp-grid').innerHTML = grid;
        p.querySelector('.dp-prev').disabled = ymd(new Date(y, mo, 0)) < min;
        p.querySelector('.dp-next').disabled = ymd(new Date(y, mo + 1, 1)) > max;
        syncDpText(p);
    }

    function dpCommit(inp, v) {
        inp.value = v;
        renderDP(inp._dp);
        inp.dispatchEvent(new Event('change', { bubbles: true }));
        closeDatePickers();
    }

    function enhanceDatePickers() {
        $all('input.date-inp').forEach(function (inp) {
            if (inp._dp) return;
            var p = document.createElement('span');
            p.className = 'dp';
            p.innerHTML =
                '<button type="button" class="dp-ctrl"><span class="dp-ico">' + DP_ICON + '</span><span class="dp-txt">' + (inp.value || '选择日期') + '</span><span class="dp-wd"></span><span class="dp-chev">▼</span></button>' +
                '<span class="dp-pop' + (inp.getAttribute('data-right') != null ? ' dp-right' : '') + '">' +
                '<div class="dp-head"><button type="button" class="dp-nav dp-prev">‹</button><span class="dp-title"></span><button type="button" class="dp-nav dp-next">›</button></div>' +
                '<div class="dp-week">' + DP_WEEK.map(function (w) { return '<span>' + w + '</span>'; }).join('') + '</div>' +
                '<div class="dp-grid"></div>' +
                '<div class="dp-foot"><button type="button" class="dp-quick" data-q="today">今天</button><button type="button" class="dp-quick" data-q="yesterday">昨天</button><span class="dp-hint"></span></div>' +
                '</span>';
            inp.parentNode.insertBefore(p, inp.nextSibling);
            p._inp = inp; inp._dp = p;
            var init = inp.value ? parseYMD(inp.value) : new Date();
            p._y = init.getFullYear(); p._m = init.getMonth();
            renderDP(p);
            p.querySelector('.dp-ctrl').addEventListener('click', function (e) {
                e.stopPropagation();
                var was = p.classList.contains('open');
                closeDatePickers();
                if (!was) p.classList.add('open');
            });
            p.querySelector('.dp-prev').addEventListener('click', function (e) {
                e.stopPropagation();
                var d = new Date(p._y, p._m - 1, 1);
                p._y = d.getFullYear(); p._m = d.getMonth(); renderDP(p);
            });
            p.querySelector('.dp-next').addEventListener('click', function (e) {
                e.stopPropagation();
                var d = new Date(p._y, p._m + 1, 1);
                p._y = d.getFullYear(); p._m = d.getMonth(); renderDP(p);
            });
            p.querySelector('.dp-grid').addEventListener('click', function (e) {
                var b = e.target.closest ? e.target.closest('.dp-day') : null;
                if (!b || b.disabled) return;
                e.stopPropagation();
                dpCommit(inp, b.getAttribute('data-d'));
            });
            p.querySelector('.dp-foot').addEventListener('click', function (e) {
                var b = e.target.closest ? e.target.closest('.dp-quick') : null;
                if (!b) return;
                e.stopPropagation();
                var v = ymd(b.getAttribute('data-q') === 'today' ? new Date() : addDays(new Date(), -1));
                if (v < dpMin(inp) || v > dpMax(inp)) return;
                var d = parseYMD(v);
                p._y = d.getFullYear(); p._m = d.getMonth();
                dpCommit(inp, v);
            });
        });
        if (!enhanceDatePickers._bound) {
            enhanceDatePickers._bound = true;
            document.addEventListener('click', function (e) {
                if (!(e.target.closest && e.target.closest('.dp'))) closeDatePickers();
            });
            document.addEventListener('keydown', function (e) { if (e.key === 'Escape') closeDatePickers(); });
        }
    }

    // 供页面在代码中改值后同步日期控件显示（如报表前后周期箭头）
    window.AppShell = {
        syncDates: function () {
            $all('.dp').forEach(function (p) {
                if (p._inp && p._inp.value) {
                    var d = parseYMD(p._inp.value);
                    p._y = d.getFullYear(); p._m = d.getMonth();
                    renderDP(p);
                }
            });
        }
    };

    /* ============ 侧栏页内锚点：选中后次级展开 + 滚动对应位置高亮 ============ */
    function cleanLabel(el) {
        var t = el.cloneNode(true);
        $all('.title-note,.title-score,.live-badge,.tag,button,label', t).forEach(function (x) { x.remove(); });
        return (t.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 14);
    }
    var olLock = null, olLockTimer = null;
    function olItem(label, idx) {
        return '<div class="ol-item" data-idx="' + idx + '"><span class="ol-dot"></span><span>' + label + '</span></div>';
    }
    /* 页内参与锚点的 box：含标题且标题去重（与 buildOutline/syncOutline 共用，动态重查以兼容页面重建内容） */
    function outlineBoxes() {
        var page = document.querySelector('.page.active');
        if (!page) return [];
        var used = {}, out = [];
        $all('.box', page).forEach(function (box) {
            var title = box.querySelector('.box-title');
            if (!title) return;
            var label = cleanLabel(title);
            if (!label || used[label]) return;
            used[label] = 1;
            out.push(box);
        });
        return out;
    }
    function buildOutline() {
        $all('.outline').forEach(function (o) { o.remove(); });
        var act = document.querySelector('.menu-item.leaf.active') || document.querySelector('.menu-item.sub.active');
        if (!act) return;
        var page = document.querySelector('.page.active');
        if (!page) return;
        var boxes = outlineBoxes();
        if (boxes.length < 2) return;
        var html = boxes.map(function (box, i) {
            return olItem(cleanLabel(box.querySelector('.box-title')), i);
        }).join('');
        var ol = document.createElement('div');
        ol.className = 'outline';
        ol.innerHTML = html;
        act.parentNode.insertBefore(ol, act.nextSibling);
        syncOutline();
    }
    function syncOutline() {
        if (olLock) return;
        var c = document.querySelector('.content');
        if (!c) return;
        var items = $all('.ol-item');
        if (!items.length) return;
        var boxes = outlineBoxes();
        var cr = c.getBoundingClientRect(), best = null;
        items.forEach(function (it, i) {
            var el = boxes[i];
            if (!el) return;
            var rel = el.getBoundingClientRect().top - cr.top;
            if (rel <= 80 && rel > -el.offsetHeight) best = it;
        });
        if (c.scrollTop + c.clientHeight >= c.scrollHeight - 4) best = items[items.length - 1];
        if (!best) best = items[0];
        items.forEach(function (x) { x.classList.toggle('on', x === best); });
    }
    /* 点击锚点：平滑滚动到对应模块，期间锁定 scrollspy 防止高亮闪烁 */
    document.addEventListener('click', function (e) {
        var it = e.target.closest ? e.target.closest('.ol-item') : null;
        if (!it) return;
        var el = outlineBoxes()[+it.getAttribute('data-idx')];
        if (!el) return;
        $all('.ol-item').forEach(function (x) { x.classList.toggle('on', x === it); });
        olLock = true;
        if (olLockTimer) clearTimeout(olLockTimer);
        olLockTimer = setTimeout(function () { olLock = null; }, 700);
        el.scrollIntoView({ behavior: 'smooth', block: 'start' });
    });

    function initShellExtras() {
        enhanceDatePickers();
        buildOutline();
        var c = document.querySelector('.content');
        if (c && !c._olBound) {
            c._olBound = true;
            var tick = false;
            c.addEventListener('scroll', function () {
                if (tick) return;
                tick = true;
                requestAnimationFrame(function () { syncOutline(); tick = false; });
            });
            /* 页面脚本 innerHTML 重建 .box 后自动重挂锚点（如日报表切换日/周/月/年） */
            var moTimer = null;
            var mo = new MutationObserver(function () {
                if (moTimer) return;
                moTimer = setTimeout(function () { moTimer = null; buildOutline(); }, 120);
            });
            mo.observe(c, { childList: true, subtree: true });
            c._mo = mo;
        }
        if (window.PatrolEnt) window.PatrolEnt.refresh();
    }
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initShellExtras);
    } else {
        initShellExtras();
    }
})();
