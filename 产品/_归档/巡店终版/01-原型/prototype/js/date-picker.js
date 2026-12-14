/* APP 通用日期选择器：底部弹出日历，替代「只能点左右箭头」的只读日期 */
(function () {
    "use strict";

    var mask = null;
    var opts = null;
    var view = null; // {y, m}

    function pad(n) { return (n < 10 ? "0" : "") + n; }
    function ymd(d) { return d.getFullYear() + "-" + pad(d.getMonth() + 1) + "-" + pad(d.getDate()); }
    function parse(s) {
        var p = String(s || "").split("-");
        return new Date(+p[0], (+p[1] || 1) - 1, +p[2] || 1);
    }

    function build() {
        mask = document.createElement("div");
        mask.className = "picker-mask";
        mask.innerHTML =
            '<div class="picker-sheet">' +
                '<div class="cal-head"><span class="cal-cancel">取消</span>' +
                    '<span class="cal-title"></span>' +
                    '<span class="cal-nav"><span class="cal-prev">‹</span><span class="cal-next">›</span></span>' +
                '</div>' +
                '<div class="cal-week">' + ["日", "一", "二", "三", "四", "五", "六"].map(function (w) {
                    return '<span>' + w + '</span>';
                }).join("") + '</div>' +
                '<div class="cal-grid"></div>' +
            '</div>';
        mask.addEventListener("click", function (e) {
            if (e.target === mask || e.target.className === "cal-cancel") close();
        });
        mask.querySelector(".cal-prev").addEventListener("click", function () { shift(-1); });
        mask.querySelector(".cal-next").addEventListener("click", function () { shift(1); });
        document.body.appendChild(mask);
    }

    function shift(n) {
        var d = new Date(view.y, view.m + n, 1);
        view = { y: d.getFullYear(), m: d.getMonth() };
        paint();
    }

    function paint() {
        var grid = mask.querySelector(".cal-grid");
        mask.querySelector(".cal-title").textContent = view.y + " 年 " + (view.m + 1) + " 月";

        var first = new Date(view.y, view.m, 1);
        var days = new Date(view.y, view.m + 1, 0).getDate();
        var todayStr = ymd(new Date());
        var html = "";
        for (var i = 0; i < first.getDay(); i++) html += '<div class="cal-cell empty"></div>';
        for (var d = 1; d <= days; d++) {
            var str = view.y + "-" + pad(view.m + 1) + "-" + pad(d);
            var cls = "cal-cell";
            if (str === todayStr) cls += " today";
            if (str === opts.value) cls += " on";
            html += '<div class="' + cls + '" data-date="' + str + '">' + d + '</div>';
        }
        grid.innerHTML = html;
        grid.querySelectorAll(".cal-cell[data-date]").forEach(function (cell) {
            cell.addEventListener("click", function () {
                var v = cell.getAttribute("data-date");
                close();
                if (typeof opts.onPick === "function") opts.onPick(v);
            });
        });
    }

    function close() {
        if (mask) mask.classList.remove("show");
    }

    function open(o) {
        opts = o || {};
        if (!mask) build();
        var base = parse(opts.value || ymd(new Date()));
        view = { y: base.getFullYear(), m: base.getMonth() };
        paint();
        mask.classList.add("show");
    }

    window.DatePicker = { open: open, close: close };
})();
