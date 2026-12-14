/* AI商企视界 2.2.1 —— 全站版本文案配置源
 * 页面引用：<script src="../js/site.js"></script>（APP 页在业务脚本之前）
 */
(function () {
    "use strict";

    var VERSION = "2.2.1";

    window.Site = { VERSION: VERSION };

    /* 版本文案统一：<span data-site-version></span> → V2.2.1，data-site-version-raw → 2.2.1 */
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
