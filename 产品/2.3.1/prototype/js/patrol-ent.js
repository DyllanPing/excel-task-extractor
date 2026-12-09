/* AI商企视界 V2.3.1 —— 巡店管家企业切换器（平台 / 总部账号只读）
 * 职责：在巡店管家页头注入企业切换器，维护当前企业上下文。
 * 页面：报表总览、日/周/月/年报表、店铺对比、区域对比、节假日报表、门店管理。
 * 规则：平台可选全部企业；总部账号仅可选已绑定企业；报表始终落到单一企业。
 */
(function () {
    "use strict";

    var STORE_PREFIX = "vbw-patrol-ent-";
    var ALL = "all";

    var REPORT_PAGES = {
        "report-overview.html": 1,
        "report-period.html": 1,
        "report-store-compare.html": 1,
        "report-area-compare.html": 1,
        "report-holiday.html": 1,
        "store-management.html": 1
    };
    var LIST_PAGE = "__none__";

    function ensureCss() {
        if (document.getElementById("patrolEntCss")) return;
        var st = document.createElement("style");
        st.id = "patrolEntCss";
        st.textContent = [
            ".patrol-ent{position:relative;margin-left:auto;align-self:center;display:flex;align-items:center;gap:8px;font-size:12px;color:var(--text-3)}",
            ".patrol-ent .pe-label{white-space:nowrap}",
            ".patrol-ent .pe-btn{height:30px;min-width:196px;max-width:280px;padding:0 10px;border:1px solid var(--line);border-radius:8px;background:#fff;color:var(--text);font:inherit;display:flex;align-items:center;gap:8px;cursor:pointer;text-align:left}",
            ".patrol-ent .pe-btn:hover{border-color:#c6dcff}",
            ".patrol-ent .pe-txt{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}",
            ".patrol-ent .pe-chev{font-size:11px;color:var(--text-3);transform:translateY(-1px)}",
            ".patrol-ent .pe-ro{height:20px;line-height:20px;padding:0 7px;border-radius:5px;background:#f2f3f5;color:var(--text-3);font-size:11px;white-space:nowrap}",
            ".patrol-ent .pe-pop{display:none;position:absolute;top:36px;right:0;width:320px;background:#fff;border:1px solid var(--line);border-radius:10px;box-shadow:0 12px 32px rgba(16,24,40,.14);z-index:80;overflow:hidden}",
            ".patrol-ent.open .pe-pop{display:block}",
            ".patrol-ent .pe-search{width:100%;height:34px;border:0;border-bottom:1px solid var(--line);padding:0 12px;font:inherit;font-size:12px;outline:none;box-sizing:border-box}",
            ".patrol-ent .pe-list{max-height:240px;overflow:auto;padding:4px}",
            ".patrol-ent .pe-opt{padding:8px 10px;border-radius:7px;cursor:pointer;display:flex;align-items:center;gap:8px;color:var(--text)}",
            ".patrol-ent .pe-opt:hover{background:var(--brand-soft,#f0f5ff)}",
            ".patrol-ent .pe-opt.on{background:var(--brand-soft,#f0f5ff);color:var(--blue,#2d68f6)}",
            ".patrol-ent .pe-opt .pe-nm{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}",
            ".patrol-ent .pe-opt .pe-id{font-size:11px;color:var(--text-3);white-space:nowrap}",
            ".patrol-ent .pe-empty{padding:14px 10px;color:var(--text-3);text-align:center}"
        ].join("");
        (document.head || document.documentElement).appendChild(st);
    }

    function role() {
        try {
            if (window.Site && typeof window.Site.currentRole === "function") return window.Site.currentRole();
        } catch (e) {}
        try { return new URLSearchParams(location.search).get("role") || "enterprise"; } catch (e) { return "enterprise"; }
    }

    function file() {
        return (location.pathname.split("/").pop() || "").toLowerCase();
    }

    function isList() { return file() === LIST_PAGE; }

    function eligible() {
        var r = role();
        if (r !== "platform" && r !== "supervisor") return false;
        var f = file();
        return !!(REPORT_PAGES[f] || f === LIST_PAGE);
    }

    function ents() {
        var cat = (window.Site && window.Site.SUP_ENT_CATALOG) || [];
        var all = cat.map(function (e) { return { id: e.id, name: e.name }; });
        if (window.Site && Site.isSupervisor && Site.isSupervisor()) {
            return all.filter(function (e) { return Site.entVisible(e.id); });
        }
        return all;
    }

    function storeKey() { return STORE_PREFIX + role(); }

    function readStore() {
        try { return sessionStorage.getItem(storeKey()) || ""; } catch (e) { return ""; }
    }

    function writeStore(v) {
        try { sessionStorage.setItem(storeKey(), v); } catch (e) {}
    }

    function queryEnt() {
        try { return new URLSearchParams(location.search).get("ent") || ""; } catch (e) { return ""; }
    }

    function byId(id) {
        var list = ents();
        for (var i = 0; i < list.length; i++) if (list[i].id === id) return list[i];
        return null;
    }

    function label(id) {
        if (id === ALL) return "全部企业";
        if (!id) return "未绑定企业";
        var e = byId(id);
        return e ? e.name : "全部企业";
    }

    function setUrl(id) {
        try {
            var u = new URL(location.href);
            if (!id || id === ALL) u.searchParams.delete("ent");
            else u.searchParams.set("ent", id);
            history.replaceState({}, "", u.href);
        } catch (e) {}
    }

    function toast(msg) {
        if (window.UI && window.UI.toast) { window.UI.toast(msg, "success"); return; }
        if (window.PCUI && window.PCUI.toast) window.PCUI.toast(msg, "success");
    }

    /* 解析当前企业：URL > 会话；报表页不允许“全部企业”，自动落到第一家 */
    function resolveEnt() {
        var list = ents();
        if (!list.length) return { id: "", auto: false };
        var id = queryEnt() || readStore();
        var changedFromAll = false;
        if (isList()) {
            if (id !== ALL && !byId(id)) id = ALL;
        } else {
            if (id === ALL || !byId(id)) { id = list[0].id; changedFromAll = true; }
        }
        writeStore(id);
        if (id !== queryEnt()) setUrl(id);
        return { id: id, auto: changedFromAll };
    }

    /* 通知当前报表页切换数据域（挂在页头元素上，SPA 换页后旧页回调随旧 DOM 一起丢弃） */
    function notify(id) {
        var head = document.querySelector(".main .page-head");
        if (head && typeof head.__patrolEntChange === "function") head.__patrolEntChange(id);
    }

    function apply(id) {
        writeStore(id);
        setUrl(id);
        window.__woEnt = id === ALL ? ALL : id;
        window.__woEntName = id === ALL ? "" : label(id);
        if (isList() && typeof window.renderTable === "function") window.renderTable();
        notify(id);
        toast("已切换到 " + label(id));
    }

    function build() {
        var wrap = document.createElement("div");
        wrap.className = "patrol-ent";
        wrap.innerHTML =
            '<span class="pe-label">企业</span>' +
            '<button class="pe-btn" type="button" aria-haspopup="listbox">' +
            '  <span class="pe-txt"></span><span class="pe-chev">▾</span>' +
            '</button>' +
            '<span class="pe-ro">只读</span>' +
            '<div class="pe-pop">' +
            '  <input class="pe-search" type="text" placeholder="搜索企业名称 / 编号">' +
            '  <div class="pe-list" role="listbox"></div>' +
            '</div>';
        var btn = wrap.querySelector(".pe-btn");
        var search = wrap.querySelector(".pe-search");
        var list = wrap.querySelector(".pe-list");

        btn.addEventListener("click", function (e) {
            e.stopPropagation();
            wrap.classList.toggle("open");
            if (wrap.classList.contains("open")) {
                search.value = "";
                renderList("");
                setTimeout(function () { search.focus(); }, 0);
            }
        });
        search.addEventListener("input", function () { renderList(search.value); });
        search.addEventListener("keydown", function (e) {
            if (e.key === "Escape") wrap.classList.remove("open");
            if (e.key === "Enter") {
                var first = list.querySelector(".pe-opt");
                if (first) first.click();
            }
        });
        list.addEventListener("click", function (e) {
            var opt = e.target.closest && e.target.closest(".pe-opt");
            if (!opt) return;
            var id = opt.getAttribute("data-id");
            wrap.classList.remove("open");
            syncText(wrap, id);
            apply(id);
        });

        function renderList(kw) {
            kw = String(kw || "").trim().toLowerCase();
            var listData = ents();
            var html = "";
            if (isList()) {
                if (!kw || "全部企业".indexOf(kw) !== -1 || "all".indexOf(kw) !== -1) {
                    html += optHtml(ALL, "全部企业", "跨企业", currentId(wrap) === ALL);
                }
            }
            listData.forEach(function (en) {
                if (kw && (en.name + en.id).toLowerCase().indexOf(kw) === -1) return;
                html += optHtml(en.id, en.name, en.id, currentId(wrap) === en.id);
            });
            list.innerHTML = html || '<div class="pe-empty">' + (listData.length ? '未找到匹配企业' : '当前账号未绑定企业') + '</div>';
        }

        wrap._renderList = renderList;
        return wrap;
    }

    function optHtml(id, name, sub, on) {
        return '<div class="pe-opt' + (on ? ' on' : '') + '" data-id="' + id + '" role="option">' +
            '<span class="pe-nm">' + name + '</span><span class="pe-id">' + sub + '</span></div>';
    }

    function currentId(wrap) {
        return wrap.getAttribute("data-ent") || ALL;
    }

    function syncText(wrap, id) {
        wrap.setAttribute("data-ent", id);
        var txt = wrap.querySelector(".pe-txt");
        if (txt) txt.textContent = label(id) + (id === ALL ? "" : "（" + id + "）");
        var opts = wrap.querySelectorAll(".pe-opt");
        Array.prototype.forEach.call(opts, function (o) {
            o.classList.toggle("on", o.getAttribute("data-id") === id);
        });
    }

    function mount() {
        /* 告警相关页面并入巡店菜单，但不挂企业切换器（页面自带筛选与只读态） */
        var side = document.body.getAttribute("data-side") || "";
        if (side === "alarmlist" || side === "autoconfig") { cleanup(); return; }
        var head = document.querySelector(".main .page-head");
        if (!head) return;
        var wrap = head.querySelector(".patrol-ent");
        if (!wrap) {
            wrap = build();
            head.appendChild(wrap);
        }
        var resolved = resolveEnt();
        var id = typeof resolved === "string" ? resolved : resolved.id;
        syncText(wrap, id);
        window.__woEnt = id === ALL ? ALL : id;
        window.__woEntName = id === ALL ? "" : label(id);
        /* 总部账号的“全部企业”仅限已绑定企业，工单列表按该范围过滤 */
        window.__woScope = role() === "supervisor" ? ents().map(function (e) { return e.name; }) : null;
        if (resolved && resolved.auto) {
            toast("已切换到 " + label(id));
        }
        if (wrap._renderList) wrap._renderList("");
        if (isList() && typeof window.renderTable === "function") window.renderTable();
        notify(id);
    }

    function cleanup() {
        var wraps = document.querySelectorAll(".patrol-ent");
        Array.prototype.forEach.call(wraps, function (el) { el.parentNode.removeChild(el); });
    }

    document.addEventListener("click", function (e) {
        var wraps = document.querySelectorAll(".patrol-ent.open");
        Array.prototype.forEach.call(wraps, function (w) {
            if (!w.contains(e.target)) w.classList.remove("open");
        });
    });

    window.PatrolEnt = {
        refresh: function () {
            if (!eligible()) { cleanup(); return; }
            ensureCss();
            mount();
        }
    };

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", function () { window.PatrolEnt.refresh(); });
    } else {
        window.PatrolEnt.refresh();
    }
})();
