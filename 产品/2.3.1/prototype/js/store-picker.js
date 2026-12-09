/* APP 通用店铺选择器：底部弹出列表，替代「点击直接切下一个」的轮转逻辑 */
(function () {
    "use strict";

    var mask = null;

    function build() {
        mask = document.createElement("div");
        mask.className = "picker-mask";
        mask.innerHTML =
            '<div class="picker-sheet">' +
                '<div class="picker-head"><span class="picker-title">选择店铺</span>' +
                '<span class="picker-close">取消</span></div>' +
                '<div class="picker-list"></div>' +
            '</div>';
        mask.addEventListener("click", function (e) {
            if (e.target === mask || e.target.className === "picker-close") close();
        });
        document.body.appendChild(mask);
    }

    function close() {
        if (mask) mask.classList.remove("show");
    }

    function open(opts) {
        if (!window.ReportData) return;
        if (!mask) build();
        var stores = ReportData.getStores();
        var list = mask.querySelector(".picker-list");
        list.innerHTML = stores.map(function (s) {
            var on = s.key === opts.current ? " on" : "";
            return '<div class="picker-item' + on + '" data-key="' + s.key + '">' +
                '<div class="picker-item-main"><div class="picker-item-name">' + s.name + '</div>' +
                '<div class="picker-item-desc">' + s.desc + '</div></div>' +
                '<svg class="picker-item-check" width="18" height="18" viewBox="0 0 24 24" fill="none" ' +
                'stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">' +
                '<path d="M4 12.5l5 5L20 6.5"/></svg></div>';
        }).join("");
        list.querySelectorAll(".picker-item").forEach(function (item) {
            item.addEventListener("click", function () {
                var key = item.getAttribute("data-key");
                close();
                if (key !== opts.current && typeof opts.onPick === "function") opts.onPick(key);
            });
        });
        mask.classList.add("show");
    }

    window.StorePicker = { open: open, close: close };
})();
