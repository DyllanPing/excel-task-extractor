/* APP 原型手机框：桌面端访问 app 页面时自动切换到带机身的预览壳 */
(function () {
    "use strict";

    /* 顶部状态栏占位：桌面端（含手机壳内、嵌入式预览）统一注入，真机交给系统状态栏 */
    function injectStatusBar() {
        if (screen.width > 0 && screen.width < 640) return;
        var app = document.getElementById("app");
        if (!app || app.querySelector(".app-statusbar")) return;
        var bar = document.createElement("div");
        bar.className = "app-statusbar";
        bar.innerHTML = '<span>9:41</span><span class="sb-right">' +
            '<svg width="16" height="11" viewBox="0 0 16 11" fill="#0d0d0d"><rect x="0" y="7" width="3" height="4" rx="1"/><rect x="4.3" y="5" width="3" height="6" rx="1"/><rect x="8.6" y="2.5" width="3" height="8.5" rx="1"/><rect x="12.9" y="0" width="3" height="11" rx="1"/></svg>' +
            '<svg width="15" height="11" viewBox="0 0 15 11" fill="none" stroke="#0d0d0d" stroke-width="1.4" stroke-linecap="round"><path d="M1 4.2C3 2.4 5.1 1.5 7.5 1.5S12 2.4 14 4.2"/><path d="M3.6 6.9c1.2-1.1 2.5-1.6 3.9-1.6s2.7.5 3.9 1.6"/><circle cx="7.5" cy="9.4" r="1.1" fill="#0d0d0d" stroke="none"/></svg>' +
            '<svg width="24" height="11" viewBox="0 0 24 11" fill="none"><rect x="0.6" y="0.6" width="20" height="9.8" rx="2.6" stroke="#0d0d0d" stroke-opacity=".5"/><rect x="2.2" y="2.2" width="15" height="6.6" rx="1.4" fill="#0d0d0d"/><path d="M22.2 4v3c1-.3 1.4-.9 1.4-1.5S23.2 4.3 22.2 4z" fill="#0d0d0d" fill-opacity=".5"/></svg>' +
            '</span>';
        app.insertBefore(bar, app.firstChild);
    }
    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", injectStatusBar);
    } else {
        injectStatusBar();
    }

    if (window.top !== window.self) return;                 // 已在手机框内
    if (new URLSearchParams(location.search).get("__frame") === "1") return;
    if (screen.width > 0 && screen.width < 640) return;     // 真机/手机模拟器直接用原页面

    var file = (location.pathname.split("/").pop() || "index.html") + location.search;
    location.replace("phone.html?src=" + encodeURIComponent(file));
})();
