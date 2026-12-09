/* AI商企视界 2.2.1 —— APP 页头统一外壳
 * 页面只保留 <header class="app-header"></header>，页头内容由 body 上的 data-* 生成：
 *   data-title        标题文案
 *   data-title-id     标题元素 id（页面脚本需要动态改标题时使用）
 *   data-back         返回目标页（app/ 内相对路径），"history" 表示浏览器返回
 *   data-back-call    返回按钮调用的全局函数（优先于 data-back，如 confirmExit）
 *   data-center       中部自定义节点 id（两行标题等场景，节点会被移入页头）
 *   data-right        右侧自定义节点 id（节点移入页头，保留其 id 与事件）
 *   data-right-avatar 右侧头像文字（生成 .user-avatar）
 *   data-right-text   右侧文字；配合 data-right-call 绑定点击
 *   data-right-call   右侧文字点击调用的全局函数
 *   data-right-style  右侧文字额外行内样式
 *   data-header-style 页头额外行内样式（如提交成功页的透明浮层）
 * 规则：返回 + 标题 + 右侧槽；没有右侧内容时保留等宽占位，保证标题居中。
 */
(function () {
    "use strict";

    var body = document.body;
    var header = document.querySelector("header.app-header");
    if (!header || body.getAttribute("data-title") === null) return;

    var title = body.getAttribute("data-title") || "";
    var titleId = body.getAttribute("data-title-id") || "";
    var back = body.getAttribute("data-back") || "";
    var backCall = body.getAttribute("data-back-call") || "";
    var backFallback = body.getAttribute("data-back-fallback") || "";
    var backId = body.getAttribute("data-back-id") || "";
    var centerId = body.getAttribute("data-center") || "";
    var rightId = body.getAttribute("data-right") || "";
    var rightAvatar = body.getAttribute("data-right-avatar") || "";
    var rightText = body.getAttribute("data-right-text") || "";
    var rightCall = body.getAttribute("data-right-call") || "";
    var rightStyle = body.getAttribute("data-right-style") || "";
    var headerStyle = body.getAttribute("data-header-style") || "";

    if (headerStyle) header.setAttribute("style", headerStyle);

    /* 先摘出页面内的自定义节点，避免重建页头时被清空 */
    var centerNode = centerId ? document.getElementById(centerId) : null;
    var centerHolder = centerNode ? centerNode.parentNode : null;
    if (centerNode && centerHolder) centerHolder.removeChild(centerNode);
    var rightNode = rightId ? document.getElementById(rightId) : null;
    var rightHolder = rightNode ? rightNode.parentNode : null;
    if (rightNode && rightHolder) rightHolder.removeChild(rightNode);

    /* 页面里用于暂存右侧节点的空壳容器，节点移走后一并清掉 */
    [centerHolder, rightHolder].forEach(function (holder) {
        if (holder && holder !== header && holder !== document.body && !holder.children.length && !holder.textContent.trim()) holder.remove();
    });

    header.innerHTML = "";

    /* 左：返回 */
    if (backCall) {
        var b1 = document.createElement("div");
        b1.className = "back-btn";
        b1.textContent = "←";
        b1.onclick = function () { window[backCall] && window[backCall](); };
        header.appendChild(b1);
    } else if (back === "history") {
        var b2 = document.createElement("div");
        b2.className = "back-btn";
        b2.textContent = "←";
        b2.onclick = function () { window.AppShell.goBack(backFallback); };
        header.appendChild(b2);
    } else if (back) {
        var b3 = document.createElement("div");
        b3.className = "back-btn";
        b3.textContent = "←";
        if (backId) b3.id = backId;
        b3.onclick = function () { location.href = back; };
        header.appendChild(b3);
    }

    /* 中：自定义中部节点优先，其次标题 */
    if (centerNode) {
        header.appendChild(centerNode);
    } else {
        var t = document.createElement("div");
        t.className = "header-title";
        if (titleId) t.id = titleId;
        t.textContent = title;
        header.appendChild(t);
    }

    /* 右：节点 > 头像 > 文字 > 占位 */
    if (rightNode) {
        header.appendChild(rightNode);
    } else if (rightAvatar) {
        var rw = document.createElement("div");
        rw.className = "header-right";
        var av = document.createElement("div");
        av.className = "user-avatar";
        av.textContent = rightAvatar;
        rw.appendChild(av);
        header.appendChild(rw);
    } else if (rightText) {
        var rt = document.createElement("div");
        rt.className = "header-right";
        rt.textContent = rightText;
        if (rightStyle) rt.setAttribute("style", rightStyle);
        if (rightCall) rt.onclick = function () { window[rightCall] && window[rightCall](); };
        header.appendChild(rt);
    } else {
        var rp = document.createElement("div");
        rp.className = "header-right";
        header.appendChild(rp);
    }

    window.AppShell = {
        goBack: function (fallback) {
            if (history.length > 1) history.back();
            else if (fallback) location.href = fallback;
        }
    };
})();

