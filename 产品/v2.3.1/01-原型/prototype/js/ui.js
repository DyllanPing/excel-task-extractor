/* AI商企视界 2.3.0 —— 轻提示 / 二次确认（PC 与 APP 共用）
 * 用法：UI.toast('已保存')  UI.toast('提示', 'warn')  UI.confirm('标题', '内容', fn)
 */
(function () {
    function ensureToast() {
        var el = document.getElementById('uiToast');
        if (!el) {
            el = document.createElement('div');
            el.id = 'uiToast';
            el.className = 'msg info';
            el.innerHTML = '<span class="m-ic" id="uiToastIc">i</span><span id="uiToastText"></span>';
            document.body.appendChild(el);
        }
        return el;
    }
    function toast(text, type) {
        var el = ensureToast();
        el.className = 'msg ' + (type || 'success') + ' show';
        document.getElementById('uiToastIc').textContent = type === 'warn' ? '!' : type === 'info' ? 'i' : '✓';
        document.getElementById('uiToastText').textContent = text;
        clearTimeout(el._t);
        el._t = setTimeout(function () { el.classList.remove('show'); }, 2400);
    }

    function ensureConfirm() {
        var el = document.getElementById('uiMb');
        if (!el) {
            el = document.createElement('div');
            el.id = 'uiMb';
            el.className = 'mb-mask';
            el.innerHTML =
                '<div class="mb">' +
                '  <div class="mb-title"><span id="uiMbTitle">提示</span><span class="mb-close" id="uiMbClose">×</span></div>' +
                '  <div class="mb-body"><span class="mb-ic">⚠</span><span id="uiMbMsg"></span></div>' +
                '  <div class="mb-foot"><button class="btn" id="uiMbCancel">取 消</button><button class="btn primary" id="uiMbOk">确 定</button></div>' +
                '</div>';
            document.body.appendChild(el);
            var close = function () { el.classList.remove('show'); };
            document.getElementById('uiMbClose').onclick = close;
            document.getElementById('uiMbCancel').onclick = close;
            el.addEventListener('click', function (e) { if (e.target === el) close(); });
        }
        return el;
    }
    function confirmBox(title, message, onOk) {
        var el = ensureConfirm();
        document.getElementById('uiMbTitle').textContent = title;
        document.getElementById('uiMbMsg').innerHTML = message;
        document.getElementById('uiMbOk').onclick = function () { el.classList.remove('show'); onOk && onOk(); };
        el.classList.add('show');
    }

    /* ---------- AI 结论气泡：重新分析 / 今日总结逐项核对（仅 PC） ---------- */
    var SUMMARY_DONE = {};
    var RUN_IC = '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M20 11a8 8 0 1 0-2.3 5.7"/><path d="M20 5v6h-6"/></svg>';

    function decorateConcl() {
        Array.prototype.forEach.call(document.querySelectorAll('.concl,.ins-msg'), function (c) {
            var isConcl = c.classList.contains('concl');
            if (isConcl) {
                if (c.classList.contains('busy')) return;
                if (!c.classList.contains('bubble')) c.classList.add('bubble');
            }
            if (c.querySelector('.concl-run')) return;
            var b = document.createElement('button');
            b.type = 'button';
            b.className = 'concl-run';
            b.innerHTML = RUN_IC + '<span class="concl-run-t">重新分析</span>';
            b.setAttribute('aria-label', '重新分析');
            c.appendChild(b);
        });
    }

    function runConclAnalysis(c) {
        if (!c || c.classList.contains('busy')) return;
        var orig = c.innerHTML, h = c.offsetHeight;
        c.style.minHeight = h + 'px';
        c.classList.add('busy');
        c.innerHTML = '<div class="ai-think"><span class="ai-spin"></span><span class="ai-think-t">正在读取本页指标</span><span class="ai-dots"><i></i><i></i><i></i></span></div>' +
            '<div class="ins-skel"><span class="sk" style="width:92%"></span><span class="sk" style="width:74%"></span></div>';
        var t = c.querySelector('.ai-think-t');
        var steps = ['正在读取本页指标', '正在对比参考值', '正在重新统计'];
        var i = 0;
        var tm = setInterval(function () { i++; if (i < steps.length) t.textContent = steps[i]; }, 450);
        setTimeout(function () {
            clearInterval(tm);
            c.innerHTML = orig;
            c.classList.remove('busy');
            c.style.minHeight = '';
            c.classList.add('flash');
            setTimeout(function () { c.classList.remove('flash'); }, 650);
        }, 1600);
    }

    function runSummaryScan(rp) {
        if (!rp || rp.getAttribute('data-done') === '1' || rp.classList.contains('scanning')) return;
        rp.classList.add('scanning', 'flash');
        setTimeout(function () { rp.classList.remove('flash'); }, 650);
        var btn = rp.querySelector('.rp-run'), btnT = btn.querySelector('.rp-btn-t');
        var waitT = rp.querySelector('.rp-count-t');
        var rows = Array.prototype.slice.call(rp.querySelectorAll('.rp-item'));
        var i = 0;
        btn.disabled = true;
        btnT.textContent = '分析中…';
        function finish() {
            rp.classList.remove('scanning');
            rp.classList.add('done');
            rp.setAttribute('data-done', '1');
            var key = rp.getAttribute('data-key');
            if (key) SUMMARY_DONE[key] = true;
            btn.disabled = false;
            btnT.textContent = '生成简报';
            waitT.textContent = '已完成 ' + rows.length + ' 项核对';
            rows.forEach(function (r) { r.classList.remove('checked'); });
            var first = rp.querySelector('.rp-item:not(.ok)') || rp.querySelector('.rp-item');
            if (first) first.classList.add('open');
        }
        function next() {
            if (i >= rows.length) { finish(); return; }
            var it = rows[i];
            it.classList.add('scanning');
            var nm = it.querySelector('.rp-name').textContent;
            waitT.textContent = '正在核对第 ' + (i + 1) + ' 项：' + nm;
            setTimeout(function () {
                it.classList.remove('scanning');
                it.classList.add('checked');
                i++;
                next();
            }, 560);
        }
        next();
    }

    /* ---------- PC：左下角悬浮「返回原型首页」 ---------- */
    function ensureHomeFab() {
        if (document.getElementById('homeFab')) return;
        var st = document.createElement('style');
        st.textContent = '#homeFab{position:fixed;left:22px;bottom:22px;z-index:99999;display:inline-flex;align-items:center;gap:7px;height:40px;padding:0 15px;border-radius:20px;background:linear-gradient(135deg,#2d68f6,#1e4fd8);color:#fff;font-size:13px;font-weight:500;text-decoration:none;box-shadow:0 6px 18px rgba(45,104,246,.35);transition:transform .2s,box-shadow .2s;font-family:inherit}#homeFab:hover{transform:translateY(-2px);box-shadow:0 10px 26px rgba(45,104,246,.45)}';
        document.head.appendChild(st);
        var a = document.createElement('a');
        a.id = 'homeFab';
        a.href = '../browse.html';
        a.title = '返回原型首页';
        a.innerHTML = '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.7V20a1 1 0 0 0 1 1h4.5v-5.5h3V21H18a1 1 0 0 0 1-1V9.7"/></svg><span>返回原型首页</span>';
        document.body.appendChild(a);
    }

    function ready(fn) {
        if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', fn);
        else fn();
    }

    /* 仅 PC（pc.css）页面挂载「重新分析」；APP（app.css）页面按需求不挂载按钮与头像 */
    if (document.querySelector('link[href*="pc.css"]')) {
        ready(function () {
            decorateConcl();
            ensureHomeFab();
            var root = document.querySelector('.content') || document.querySelector('.app-content') || document.body;
            var pending = false;
            new MutationObserver(function () {
                if (pending) return;
                pending = true;
                setTimeout(function () { pending = false; decorateConcl(); }, 0);
            }).observe(root, { childList: true, subtree: true });

            document.addEventListener('click', function (e) {
                var run = e.target.closest && e.target.closest('.concl-run');
                if (run) { runConclAnalysis(run.parentElement); return; }
                var rpRun = e.target.closest && e.target.closest('.rp-run');
                if (rpRun) {
                    var rp = rpRun.closest('.rp');
                    if (rp && rp.getAttribute('data-done') === '1') toast('简报已生成，可直接发给店长（演示）', 'success');
                    else runSummaryScan(rp);
                    return;
                }
                var row = e.target.closest && e.target.closest('.rp-row');
                if (row) {
                    var card = row.closest('.rp');
                    if (card && card.getAttribute('data-done') !== '1') return;
                    row.parentElement.classList.toggle('open');
                    return;
                }
                var link = e.target.closest && e.target.closest('.rp-link');
                if (link) toast(link.textContent.indexOf('保持') === 0 ? '已记录为保持标准（演示）' : '已加入今日待办（演示）', 'success');
            });
        });
    }

    window.UI = {
        toast: toast, confirm: confirmBox,
        decorateAI: decorateConcl,
        summaryDone: function (key) { return !!SUMMARY_DONE[key]; }
    };
    // 兼容既有页面的调用名
    window.__pcToast = toast;
    window.__pcConfirm = confirmBox;
    window.PCUI = { toast: toast, confirm: confirmBox };
})();
