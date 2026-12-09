/* AI商企视界 PC 原型公共外壳（顶栏 + 左侧二级菜单）
 * 用法：页面 <body data-top="home|video|patrol" data-side="inspection|stores|users">
 * 结构必须包含 #appTopbar 与 #appSidebar 占位元素。
 */
(function () {
    var SIDE_MENUS = {
        patrol: [
            {
                key: 'inspection', text: '点检配置', href: 'inspection-config.html',
                icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V3h6v1"/><path d="M9 12l2 2 4-4"/></svg>'
            },
            {
                key: 'stores', text: '门店管理', href: 'store-management.html',
                icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9l1.8-4h14.4L21 9"/><path d="M4 9v11h16V9"/><path d="M9 20v-6h6v6"/></svg>'
            },
            {
                key: 'users', text: '用户列表', href: 'roles.html',
                icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3"/><path d="M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16 5.5a3 3 0 0 1 0 5"/><path d="M17 14c2.3.6 4 2.7 4 5"/></svg>'
            }
        ]
    };

    var TOP = document.body.getAttribute('data-top') || 'home';
    var SIDE = document.body.getAttribute('data-side') || '';

    var topHtml = [
        '<header class="topbar">',
        '  <div class="menu-header">',
        '    <div class="header-left">',
        '      <div class="vbw-logo">',
        '        <img class="vbw-logo__logo" src="../images/logo.png" alt="AI商企视界"/>',
        '        <span class="vbw-logo__title">AI商企视界</span>',
        '      </div>',
        '      <nav class="topnav">',
        '        <div class="top-item' + (TOP === 'home' ? ' active' : '') + '" onclick="location.href=\'index.html\'">首页</div>',
        '        <div class="top-item' + (TOP === 'video' ? ' active' : '') + '" onclick="location.href=\'video-device.html\'">视频设备</div>',
        '        <div class="top-item" data-stub="智能预警">智能预警</div>',
        '        <div class="top-item' + (TOP === 'resource' ? ' active' : '') + '" onclick="location.href=\'resource-package.html\'">视频资源包</div>',
        '        <div class="top-item" data-stub="统计分析">统计分析</div>',
        '        <div class="top-item' + (TOP === 'patrol' ? ' active' : '') + '" onclick="location.href=\'inspection-config.html\'">巡店管家</div>',
        '      </nav>',
        '    </div>',
        '    <div class="user-info">',
        '      <img class="user-guide" src="../images/guide.png" alt="用户指南"/>',
        '      <img class="avatar" src="../images/avatar.png" alt="头像"/>',
        '      <div class="info"><span class="name" id="userName">138****2668</span><i class="el-icon-caret-bottom"></i></div>',
        '    </div>',
        '  </div>',
        '</header>'
    ].join('\n');

    var topbar = document.getElementById('appTopbar');
    if (topbar) topbar.outerHTML = topHtml;

    var items = SIDE_MENUS[TOP] || [];
    var sidebar = document.getElementById('appSidebar');
    if (sidebar) {
        if (!items.length) {
            sidebar.outerHTML = '';
        } else {
            var menuHtml = items.map(function (it) {
                return '<div class="menu-item sub' + (it.key === SIDE ? ' active' : '') + '" onclick="location.href=\'' + it.href + '\'">' +
                    '<span class="m-ic">' + it.icon + '</span><span>' + it.text + '</span></div>';
            }).join('');
            sidebar.outerHTML =
                '<aside class="sidebar">' +
                '  <nav class="menu"><div class="subnav on">' + menuHtml + '</div></nav>' +
                '  <div class="sidebar-foot">V2.2.1 演示环境</div>' +
                '</aside>';
        }
    }

    /* ============ 公共反馈组件（Element 风格消息 / 二次确认） ============ */
    function ensureToast() {
        var el = document.getElementById('pcToast');
        if (!el) {
            el = document.createElement('div');
            el.id = 'pcToast';
            el.className = 'msg info';
            el.innerHTML = '<span class="m-ic" id="pcToastIc">i</span><span id="pcToastText"></span>';
            document.body.appendChild(el);
        }
        return el;
    }
    window.__pcToast = function (text, type) {
        var el = ensureToast();
        el.className = 'msg ' + (type || 'success') + ' show';
        document.getElementById('pcToastIc').textContent = type === 'warn' ? '!' : type === 'info' ? 'i' : '✓';
        document.getElementById('pcToastText').textContent = text;
        clearTimeout(el._t);
        el._t = setTimeout(function () { el.classList.remove('show'); }, 2400);
    };

    function ensureConfirm() {
        var el = document.getElementById('pcMb');
        if (!el) {
            el = document.createElement('div');
            el.id = 'pcMb';
            el.className = 'mb-mask';
            el.innerHTML =
                '<div class="mb">' +
                '  <div class="mb-title"><span id="pcMbTitle">提示</span><span class="mb-close" id="pcMbClose">×</span></div>' +
                '  <div class="mb-body"><span class="mb-ic">⚠</span><span id="pcMbMsg"></span></div>' +
                '  <div class="mb-foot"><button class="btn" id="pcMbCancel">取 消</button><button class="btn primary" id="pcMbOk">确 定</button></div>' +
                '</div>';
            document.body.appendChild(el);
            var close = function () { el.classList.remove('show'); };
            document.getElementById('pcMbClose').onclick = close;
            document.getElementById('pcMbCancel').onclick = close;
            el.addEventListener('click', function (e) { if (e.target === el) close(); });
        }
        return el;
    }
    window.__pcConfirm = function (title, message, onOk) {
        var el = ensureConfirm();
        document.getElementById('pcMbTitle').textContent = title;
        document.getElementById('pcMbMsg').innerHTML = message;
        var ok = document.getElementById('pcMbOk');
        ok.onclick = function () { el.classList.remove('show'); onOk && onOk(); };
        el.classList.add('show');
    };

    window.PCUI = {
        toast: window.__pcToast,
        confirm: window.__pcConfirm,
        // 角色切换：管理员 / 企业（演示用）
        role: 'admin'
    };

    // 本版未覆盖的模块：点击给出提示
    document.addEventListener('click', function (e) {
        var el = e.target.closest ? e.target.closest('[data-stub]') : null;
        if (!el) return;
        e.stopPropagation();
        window.__pcToast('「' + el.getAttribute('data-stub') + '」不在 V2.2.1 原型范围内', 'info');
    });
})();
