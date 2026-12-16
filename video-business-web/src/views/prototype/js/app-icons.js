/* APP 线性图标库：对齐 V2.2.1 演示稿（24 网格 / 圆头描边 / 单色继承 currentColor） */
(function () {
    "use strict";

    var P = {
        /* 底部 Tab */
        ai: '<path d="M12 3.5l1.9 5.1 5.1 1.9-5.1 1.9L12 17.5l-1.9-5.1L5 10.5l5.1-1.9z"/><path d="M18.4 15.6l.7 1.9 1.9.7-1.9.7-.7 1.9-.7-1.9-1.9-.7 1.9-.7z"/>',
        service: '<path d="M4.2 14v-1.8a7.8 7.8 0 0 1 15.6 0V14"/><rect x="2.4" y="13.2" width="4.2" height="6.2" rx="2.1"/><rect x="17.4" y="13.2" width="4.2" height="6.2" rx="2.1"/><path d="M19.5 19.4v.4a2.2 2.2 0 0 1-2.2 2.2H14"/>',
        user: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 4-7 8-7s8 3 8 7"/>',

        /* 巡店 / 报表入口 */
        video: '<rect x="2.6" y="6.5" width="12.6" height="11" rx="3"/><path d="M15.2 10.8l6.2-3.4v9.2l-6.2-3.4z"/>',
        pin: '<circle cx="12" cy="11" r="3"/><path d="M12 21s-7-6-7-11a7 7 0 0 1 14 0c0 5-7 11-7 11z"/>',
        clipboard: '<rect x="5" y="4.6" width="14" height="16.8" rx="2.6"/><path d="M9.2 4.6V3.2h5.6v1.4"/><path d="M9 10.4h6M9 14.2h6M9 18h4"/>',
        file: '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5"/><path d="M9 13h6M9 17h5"/>',
        image: '<rect x="3" y="4" width="18" height="16" rx="3"/><circle cx="8.6" cy="9.6" r="1.5"/><path d="M20.6 15.8l-4.8-4.8L6 21"/>',
        calendar: '<rect x="3" y="5" width="18" height="16" rx="3"/><path d="M8 3v4M16 3v4M3 10h18"/>',
        calendarDay: '<rect x="3" y="5" width="18" height="16" rx="3"/><path d="M8 3v4M16 3v4M3 10h18"/><circle cx="12" cy="15.2" r="1.7" fill="currentColor" stroke="none"/>',
        calendarWeek: '<rect x="3" y="5" width="18" height="16" rx="3"/><path d="M8 3v4M16 3v4M3 10h18"/><path d="M7.5 14h9M7.5 17.6h9"/>',
        trend: '<path d="M3 17l6-6 4 4 8-8"/><path d="M15 7h6v6"/>',
        store: '<path d="M3.4 9.2l1.7-5h13.8l1.7 5"/><path d="M4.8 9.2V21h14.4V9.2"/><path d="M9.6 21v-6h4.8v6"/>',
        map: '<path d="M9 4.2L3.2 6.6v13.2L9 17.4l6 2.4 5.8-2.4V4.2L15 6.6z"/><path d="M9 4.2v13.2M15 6.6v13.2"/>',
        gift: '<rect x="3.2" y="8.2" width="17.6" height="4" rx="1.2"/><path d="M5 12.2V21h14v-8.8"/><path d="M12 8.2V21"/><path d="M12 8.2S10.6 3 8.2 3a2.6 2.6 0 0 0 0 5.2zM12 8.2S13.4 3 15.8 3a2.6 2.6 0 0 1 0 5.2z"/>',

        /* 我的 / 通用 */
        box: '<path d="M12 3l8 4.4v9.2L12 21l-8-4.4V7.4z"/><path d="M4 7.4l8 4.4 8-4.4M12 11.8V21"/>',
        chart: '<path d="M4 4v16h16"/><path d="M8.4 16.4v-4.2M12 16.4V8.6M15.6 16.4v-6.6"/>',
        compass: '<circle cx="12" cy="12" r="9"/><path d="M15.6 8.4l-2 5.2-5.2 2 2-5.2z"/>',
        users: '<circle cx="9.2" cy="8" r="3.2"/><path d="M2.6 20c0-3.6 2.9-6 6.6-6s6.6 2.4 6.6 6"/><path d="M16.2 5.2a3.2 3.2 0 0 1 0 5.8"/><path d="M17.8 14.6c2.3.8 3.8 2.8 3.8 5.4"/>',
        logout: '<path d="M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3"/><path d="M10 8l-4 4 4 4"/><path d="M6 12h9"/>',
        phone: '<rect x="6" y="2.6" width="12" height="18.8" rx="3"/><path d="M10.4 18.4h3.2"/>',
        lock: '<rect x="4.4" y="10" width="15.2" height="11" rx="3"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
        search: '<circle cx="11" cy="11" r="6.6"/><path d="M15.8 15.8l4.6 4.6"/>',
        camera: '<path d="M4 8.2h2.8l1.8-2.8h6.8l1.8 2.8H20a1.6 1.6 0 0 1 1.6 1.6v8.4A1.6 1.6 0 0 1 20 20.2H4a1.6 1.6 0 0 1-1.6-1.6V9.8A1.6 1.6 0 0 1 4 8.2z"/><circle cx="12" cy="13.8" r="3.4"/>',
        cctv: '<rect x="2.6" y="6.6" width="12.8" height="10.8" rx="2.8"/><path d="M15.4 10.6l6-3.2v9.2l-6-3.2"/><circle cx="9" cy="12" r="2.2"/>',
        refresh: '<path d="M20 12a8 8 0 1 1-2.4-5.7"/><path d="M20.2 4.2v5h-5"/>',
        inbox: '<path d="M4 13.4l2.6-8.2h10.8L20 13.4V19a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z"/><path d="M4 13.4h4.2l1.4 2.2h4.8l1.4-2.2H20"/>',
        shuffle: '<path d="M3.4 7h3.4l9.8 10h4"/><path d="M3.4 17h3.4l9.8-10h4"/><path d="M17.8 4.2L20.6 7l-2.8 2.8M17.8 14.2l2.8 2.8-2.8 2.8"/>',
        speaker: '<path d="M4 9.4h3.6L12 5.6v12.8L7.6 14.6H4z"/><path d="M15.6 9a4.6 4.6 0 0 1 0 6"/><path d="M18.2 6.4a8.4 8.4 0 0 1 0 11.2"/>',
        mute: '<path d="M4 9.4h3.6L12 5.6v12.8L7.6 14.6H4z"/><path d="M16.4 9.6l5 4.8M21.4 9.6l-5 4.8"/>',
        link: '<path d="M10.2 13.8a4.6 4.6 0 0 0 6.5 0l1.9-1.9a4.6 4.6 0 0 0-6.5-6.5l-1 1"/><path d="M13.8 10.2a4.6 4.6 0 0 0-6.5 0l-1.9 1.9a4.6 4.6 0 0 0 6.5 6.5l1-1"/>',
        eye: '<path d="M2.6 12S6.2 5.6 12 5.6 21.4 12 21.4 12 17.8 18.4 12 18.4 2.6 12 2.6 12z"/><circle cx="12" cy="12" r="3"/>',
        shield: '<path d="M12 3l8 3v6c0 5-3.5 8.1-8 9-4.5-.9-8-4-8-9V6z"/><path d="M9 12.2l2.2 2.2 4-4.2"/>',
        home: '<path d="M3 11l9-8 9 8"/><path d="M5 10v10h14V10"/>',
        bell: '<path d="M6.4 9.6a5.6 5.6 0 0 1 11.2 0c0 4 1.4 5.4 1.4 5.4H5s1.4-1.4 1.4-5.4z"/><path d="M10 18.4a2 2 0 0 0 4 0"/>',
        check: '<circle cx="12" cy="12" r="9"/><path d="M8.2 12.2l2.6 2.6 5-5"/>',
        play: '<path d="M8.5 5.6l10 6.4-10 6.4z"/>',
        pause: '<path d="M9.2 5.6v12.8M14.8 5.6v12.8"/>',
        alert: '<path d="M12 4.2l8.4 15H3.6z"/><path d="M12 9.8v4.2M12 16.8h.01"/>',
        pen: '<path d="M4 20l4.2-1 10-10a2.1 2.1 0 0 0-3-3l-10 10z"/><path d="M14.6 6.4l3 3"/>',
        broom: '<path d="M13.8 3.8l6.4 6.4"/><path d="M16.2 6.2l-7 7"/><path d="M9 12.8l-4.6 4.6v3h3l4.6-4.6z"/><path d="M9.2 13l3.8 3.8"/>',
        plus: '<path d="M12 5v14"/><path d="M5 12h14"/>'
    };

    function icon(name, size, stroke) {
        var body = P[name] || P.check;
        var s = size || 22;
        var sw = stroke || 2;
        return '<svg width="' + s + '" height="' + s + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="' + sw + '" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + body + '</svg>';
    }

    function hydrate(root) {
        var scope = root || document;
        var nodes = scope.querySelectorAll('[data-ic]');
        for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            el.innerHTML = icon(
                el.getAttribute('data-ic'),
                parseInt(el.getAttribute('data-sz') || '22', 10),
                parseFloat(el.getAttribute('data-sw') || '2')
            );
        }
    }

    window.Icon = icon;
    window.hydrateIcons = hydrate;

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', function () { hydrate(); });
    } else {
        hydrate();
    }
})();

