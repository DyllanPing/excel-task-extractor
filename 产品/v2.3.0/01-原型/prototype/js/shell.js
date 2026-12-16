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

    function $all(sel, root) { return Array.prototype.slice.call((root || document).querySelectorAll(sel)); }

    /* ============ 外壳渲染（幂等：首屏占位与 SPA 导航共用同一套） ============ */
    function resolveSide(side, search) {
        if (side === 'period') {
            var m = (search || location.search).match(/period=(day|week|month|year)/);
            side = m ? m[1] : 'day';
        }
        return side;
    }

    function buildTopHtml(top) {
        return [
            '<header class="topbar" data-top="' + top + '">',
            '  <div class="menu-header">',
            '    <div class="header-left">',
            '      <div class="vbw-logo">',
            '        <img class="vbw-logo__logo" src="../images/logo.png" alt="AI商企视界"/>',
            '        <span class="vbw-logo__title">AI商企视界</span>',
            '      </div>',
            '      <nav class="topnav">',
            S.PC_TOP.map(function (t) {
                var cls = 'top-item' + (t.key === top ? ' active' : '');
                if (t.href) return '        <div class="' + cls + '" data-key="' + t.key + '" onclick="location.href=\'' + t.href + '\'">' + t.text + '</div>';
                return '        <div class="' + cls + '" data-key="' + t.key + '" data-stub="' + t.stub + '">' + t.text + '</div>';
            }).join('\n'),
            '      </nav>',
            '    </div>',
            '    <div class="user-info">',
            '      <img class="user-guide" src="../images/guide.png" alt="用户指南"/>',
            '      <img class="avatar" src="../images/avatar.png" alt="头像"/>',
            '      <div class="info"><span class="name" id="userName">138****2668</span><svg class="caret" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="#000" stroke-opacity=".45" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg></div>',
            '    </div>',
            '  </div>',
            '</header>'
        ].join('\n');
    }

    function buildSideHtml(top, side) {
        var items = S.PC_SIDE[top] || [];
        if (!items.length) return '';
        var menuHtml = items.map(function (it) {
            if (it.group) {
                var leaf = it.items.map(function (l) {
                    return '<div class="menu-item leaf' + (l.key === side ? ' active' : '') + '" data-key="' + l.key + '" onclick="location.href=\'' + l.href + '\'">' + l.text + '</div>';
                }).join('');
                return '<div class="menu-item group-title" onclick="this.classList.toggle(\'closed\');this.nextElementSibling.classList.toggle(\'closed\')">' +
                    '<span class="m-ic">' + it.icon + '</span><span>' + it.group + '</span><span class="arrow">›</span></div>' +
                    '<div class="lvl3">' + leaf + '</div>';
            }
            return '<div class="menu-item sub' + (it.key === side ? ' active' : '') + '" data-key="' + it.key + '" onclick="location.href=\'' + it.href + '\'">' +
                '<span class="m-ic">' + it.icon + '</span><span>' + it.text + '</span></div>';
        }).join('');
        return '<aside class="sidebar" data-top="' + top + '">' +
            '  <nav class="menu"><div class="subnav on">' + menuHtml + '</div></nav>' +
            '  <div class="sidebar-foot">V' + VERSION + '</div>' +
            '</aside>';
    }

    function mountShell(top, side) {
        /* 顶栏：首屏从占位生成；此后同壳复用，仅切换高亮（模块内导航顶栏零重建、零闪烁） */
        var tb = document.querySelector('.topbar');
        if (!tb) {
            var w1 = document.createElement('div');
            w1.innerHTML = buildTopHtml(top);
            var ph = document.getElementById('appTopbar');
            if (ph) ph.parentNode.replaceChild(w1.firstChild, ph);
            else document.body.insertBefore(w1.firstChild, document.body.firstChild);
        } else {
            $all('.top-item', tb).forEach(function (el) {
                el.classList.toggle('active', el.getAttribute('data-key') === top);
            });
            tb.setAttribute('data-top', top);
        }
        /* 侧栏：同模块仅切换高亮；跨模块或首次才重建/增删 */
        var sb = document.querySelector('.sidebar');
        var sideHtml = buildSideHtml(top, side);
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

    mountShell(document.body.getAttribute('data-top') || 'home',
        resolveSide(document.body.getAttribute('data-side') || ''));

    /* ============ SPA 无刷新导航 v2（换页单帧完成：消除骨架闪现 / 整页回退 / 定时器残留） ============ */
    var navLock = false, pendingHref = null, navEpoch = 0;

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

    function navigate(href, push) {
        var url;
        try { url = new URL(href, location.href); } catch (e) { location.href = href; return; }
        var isLocal = url.origin === location.origin && /\.html?$/i.test(url.pathname);
        if (!isLocal) { location.href = url.href; return; }
        if (push !== false && url.href === location.href) return;  /* 点击当前页菜单：无动作，不重放 */
        if (navLock) { pendingHref = url.href; return; }           /* 飞行中点击排队，结束后接续最后一次 */

        navLock = true;
        navEpoch++;
        clearStaleIntervals();

        fetchText(url.href, 1)
            .then(function (text) {
                var doc = new DOMParser().parseFromString(text, 'text/html');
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
                    mountShell(top, side);
                    if (push !== false) { try { history.pushState({}, '', url.href); } catch (e) {} }

                    try {
                        runInlineScripts(doc);
                        initShellExtras();
                        if (window.AppShell) window.AppShell.syncDates();
                    } catch (err) {
                        /* 页面脚本异常只记录不回退：骨架已换上，整页跳转反而放大闪烁 */
                        console.error('[SPA] 页面脚本执行异常：', err);
                    }

                    var main = document.querySelector('.main');
                    if (main) {
                        main.classList.remove('nav-in');
                        void main.offsetWidth;
                        main.classList.add('nav-in');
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
    }
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initShellExtras);
    } else {
        initShellExtras();
    }
})();
