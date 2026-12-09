/* AI商企视界 2.3.0 —— 报表 SVG 图表（无交互、返回字符串）
 * Charts.line({width,height,labels,series,...})
 * Charts.bar({width,height,labels,data,highlight} | {groups:[{label,a,b}]})
 * Charts.donut({size,top,sub,segs})
 * Charts.dumbbell({width,rows,aShort,bShort,aColor,bColor})
 */
(function () {
  "use strict";

  var uid = 0;

  function niceMax(v){
    if (v <= 0) return 1;
    var raw = v / 4, mag = Math.pow(10, Math.floor(Math.log10(raw)));
    var cands = [1,2,2.5,4,5,10].map(function(m){ return m * mag; });
    var step = cands.find(function(c){ return c >= raw; }) || 10 * mag;
    return step * 4;
  }

  function line(o){
    o = o || {};
    var w = o.width || 800, h = o.height || 260;
    var padL = 44, padR = 18, padT = 18, padB = 30;
    var labels = o.labels || [], series = o.series || [];
    var all = [];
    series.forEach(function(s){ all = all.concat(s.data); });
    var max = niceMax(all.length ? Math.max.apply(null, all) : 0);
    var plotW = w - padL - padR, plotH = h - padT - padB;
    var X = function(i){ return padL + plotW * (labels.length > 1 ? i / (labels.length - 1) : .5); };
    var Y = function(v){ return padT + plotH * (1 - v / max); };
    var gid = "lcg" + (++uid);
    var s = '<svg width="' + w + '" height="' + h + '" viewBox="0 0 ' + w + ' ' + h + '" xmlns="http://www.w3.org/2000/svg" style="display:block">';
    s += '<defs>';
    series.forEach(function(se, i){
      if (se.area){
        s += '<linearGradient id="' + gid + i + '" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="' + se.color + '" stop-opacity="0.16"/><stop offset="100%" stop-color="' + se.color + '" stop-opacity="0"/></linearGradient>';
      }
    });
    s += '</defs>';
    if (!o.minimal){
      for (var t = 0; t <= 4; t++){
        var v = max * t / 4, y = Y(v);
        s += '<line x1="' + padL + '" y1="' + y + '" x2="' + (w - padR) + '" y2="' + y + '" stroke="#f0f2f5"/>';
        s += '<text x="' + (padL - 8) + '" y="' + (y + 4) + '" text-anchor="end" font-size="11" fill="#a3a9b3">' + v + '</text>';
      }
    } else if (!o.annotate && series.length){
      s += '<text x="' + padL + '" y="' + (padT - 8) + '" font-size="11" fill="#a3a9b3">高峰 ' + Math.max.apply(null, series[0].data) + ' 人</text>';
    }
    series.forEach(function(se, si){
      var pts = se.data.map(function(v, i){ return [X(i), Y(v)]; });
      var path = "M" + pts.map(function(p){ return p[0].toFixed(1) + " " + p[1].toFixed(1); }).join(" L");
      if (se.area){
        s += '<path d="' + path + ' L' + X(labels.length - 1).toFixed(1) + ' ' + Y(0).toFixed(1) + ' L' + X(0).toFixed(1) + ' ' + Y(0).toFixed(1) + ' Z" fill="url(#' + gid + si + ')"/>';
      }
      s += '<path d="' + path + '" fill="none" stroke="' + se.color + '" stroke-width="2.2" stroke-linejoin="round" stroke-linecap="round"/>';
      if (!o.noPoints && !o.minimal){
        pts.forEach(function(p){ s += '<circle cx="' + p[0].toFixed(1) + '" cy="' + p[1].toFixed(1) + '" r="3" fill="#fff" stroke="' + se.color + '" stroke-width="1.8"/>'; });
      }
    });
    if (o.annotate && series[o.annotate.seriesIndex]){
      var a = o.annotate, sa = series[a.seriesIndex];
      var ys = a.indices.map(function(i){ return Y(sa.data[i]); });
      var xs = a.indices.map(function(i){ return X(i); });
      var cx = (xs[0] + xs[xs.length - 1]) / 2, top = Math.min.apply(null, ys);
      var bw = a.text.length * 13 + 24, bx = cx - bw / 2, by = top - 36;
      if (by < 2){ by = 2; }
      s += '<line x1="' + cx + '" y1="' + (by + 24) + '" x2="' + cx + '" y2="' + (top - 8) + '" stroke="' + sa.color + '" stroke-dasharray="3 3" stroke-opacity=".5"/>';
      s += '<rect x="' + bx + '" y="' + by + '" width="' + bw + '" height="24" rx="6" fill="#2d68f6"/>';
      s += '<text x="' + cx + '" y="' + (by + 16) + '" text-anchor="middle" font-size="12" fill="#fff">' + a.text + '</text>';
      a.indices.forEach(function(i, k){
        s += '<circle cx="' + xs[k] + '" cy="' + ys[k] + '" r="5" fill="#fff" stroke="' + sa.color + '" stroke-width="2.6"/>';
      });
    }
    labels.forEach(function(lb, i){
      if (!lb) return;
      s += '<text x="' + X(i) + '" y="' + (h - 8) + '" text-anchor="middle" font-size="11" fill="#a3a9b3">' + lb + '</text>';
    });
    s += '<line x1="' + padL + '" y1="' + Y(0) + '" x2="' + (w - padR) + '" y2="' + Y(0) + '" stroke="#e9ecf1"/>';
    s += '</svg>';
    return s;
  }

  function bar(o){
    o = o || {};
    var w = o.width || 800, h = o.height || 250;
    if (o.groups && o.groups.length) return groupBar(o, w, h);
    var padL = 52, padR = 14, padT = 22, padB = 34;
    var data = o.data || [], labels = o.labels || [];
    var max = niceMax(data.length ? Math.max.apply(null, data) : 0);
    var plotW = w - padL - padR, plotH = h - padT - padB;
    var Y = function(v){ return padT + plotH * (1 - v / max); };
    var gw = plotW / Math.max(1, data.length);
    var bw = Math.min(30, gw * 0.34);
    var s = '<svg width="' + w + '" height="' + h + '" viewBox="0 0 ' + w + ' ' + h + '" xmlns="http://www.w3.org/2000/svg" style="display:block">';
    for (var t = 0; t <= 4; t++){
      var v = max * t / 4, y = Y(v);
      s += '<line x1="' + padL + '" y1="' + y + '" x2="' + (w - padR) + '" y2="' + y + '" stroke="#f0f2f5"/>';
      s += '<text x="' + (padL - 8) + '" y="' + (y + 4) + '" text-anchor="end" font-size="11" fill="#a3a9b3">' + Math.round(v) + '</text>';
    }
    data.forEach(function(v, i){
      var cx = padL + gw * i + gw / 2, y = Y(v);
      var hi = o.highlight && o.highlight.indexOf(i) >= 0;
      s += '<rect x="' + (cx - bw / 2) + '" y="' + y + '" width="' + bw + '" height="' + (Y(0) - y) + '" rx="4" fill="' + (hi ? (o.hiColor || "#2d68f6") : (o.color || "#cbd8f7")) + '"/>';
      s += '<text x="' + cx + '" y="' + (y - 7) + '" text-anchor="middle" font-size="11" fill="' + (hi ? "#2d68f6" : "#5f6673") + '"' + (hi ? ' font-weight="600"' : '') + '>' + v + '</text>';
      s += '<text x="' + cx + '" y="' + (h - 10) + '" text-anchor="middle" font-size="12" fill="#5f6673">' + labels[i] + '</text>';
    });
    s += '<line x1="' + padL + '" y1="' + Y(0) + '" x2="' + (w - padR) + '" y2="' + Y(0) + '" stroke="#e9ecf1"/>';
    s += '</svg>';
    return s;
  }

  /* 双系列分组柱（兼容演示稿 barChart） */
  function groupBar(o, w, h){
    var padL = 44, padR = 12, padT = 26, padB = 54;
    var all = o.groups.reduce(function(acc, g){ return acc.concat([g.a, g.b]); }, []);
    var max = niceMax(all.length ? Math.max.apply(null, all) : 0);
    var plotW = w - padL - padR, plotH = h - padT - padB;
    var Y = function(v){ return padT + plotH * (1 - v / max); };
    var gw = plotW / o.groups.length;
    var s = '<svg width="' + w + '" height="' + h + '" viewBox="0 0 ' + w + ' ' + h + '" xmlns="http://www.w3.org/2000/svg" style="display:block">';
    for (var t = 0; t <= 4; t++){
      var v = max * t / 4, y = Y(v);
      s += '<line x1="' + padL + '" y1="' + y + '" x2="' + (w - padR) + '" y2="' + y + '" stroke="#f0f2f5"/>';
      s += '<text x="' + (padL - 8) + '" y="' + (y + 4) + '" text-anchor="end" font-size="11" fill="#a3a9b3">' + v + '</text>';
    }
    var bw = Math.min(34, gw / 3.4), gap = 8;
    o.groups.forEach(function(g, i){
      var center = padL + gw * i + gw / 2;
      var x1 = center - bw - gap / 2, x2 = center + gap / 2;
      var y1 = Y(g.a), y2 = Y(g.b);
      s += '<rect x="' + x1 + '" y="' + y1 + '" width="' + bw + '" height="' + (Y(0) - y1) + '" rx="4" fill="' + (o.colorA || "#5c8dff") + '"/>';
      s += '<rect x="' + x2 + '" y="' + y2 + '" width="' + bw + '" height="' + (Y(0) - y2) + '" rx="4" fill="' + (o.colorB || "#d5e1ff") + '"/>';
      var labelA = String(g.a), labelB = String(g.b);
      var collide = (labelA.length + labelB.length) * 6.3 > (bw + gap + 2);
      var yB = collide ? Math.min(y1, y2) - 17 : y2 - 6;
      s += '<text x="' + (x1 + bw / 2) + '" y="' + (y1 - 6) + '" text-anchor="middle" font-size="11" fill="' + (o.colorA ? "#3a3f47" : "#5f6673") + '">' + labelA + '</text>';
      s += '<text x="' + (x2 + bw / 2) + '" y="' + yB + '" text-anchor="middle" font-size="11" fill="' + (o.colorB ? "#9a6412" : "#a3a9b3") + '">' + labelB + '</text>';
      s += '<text x="' + center + '" y="' + (h - 38) + '" text-anchor="middle" font-size="12" fill="#5f6673">' + g.label + '</text>';
      var pct = g.b ? (g.a - g.b) / g.b * 100 : 0;
      var txt = (pct >= 0 ? "+" : "") + pct.toFixed(1) + "%";
      var up = pct >= 0;
      var tone = up ? "#c2413a" : "#15803d";
      if (gw >= 62) {
        var cw = Math.min(58, gw - 8), ch = 18, cx = center - cw / 2, cy = h - 32;
        s += '<rect x="' + cx + '" y="' + cy + '" width="' + cw + '" height="' + ch + '" rx="6" fill="' + (up ? "#fdeeec" : "#e9f8ef") + '"/>';
        s += '<path d="' + (up ? "M" + (cx + 8) + " " + (cy + 13) + "l3-5 3 5z" : "M" + (cx + 8) + " " + (cy + 6) + "h6l-3 5z") + '" fill="' + tone + '"/>';
        s += '<text x="' + (cx + 17) + '" y="' + (cy + 13) + '" font-size="10" fill="' + tone + '">' + txt + '</text>';
      } else {
        s += '<text x="' + center + '" y="' + (h - 18) + '" text-anchor="middle" font-size="9.5" fill="' + tone + '">' + txt + '</text>';
      }
    });
    s += '<line x1="' + padL + '" y1="' + Y(0) + '" x2="' + (w - padR) + '" y2="' + Y(0) + '" stroke="#e9ecf1"/>';
    s += '</svg>';
    return s;
  }

  function donut(o){
    o = o || {};
    var size = Math.min(o.size || 190, 190);
    var cxx = size / 2, r = size / 2 - 14, sw = 18;
    var circ = 2 * Math.PI * r;
    var segs = o.segs || [];
    var total = segs.reduce(function(a, s){ return a + s.value; }, 0) || 1;
    var off = 0;
    var s = '<svg width="' + size + '" height="' + size + '" viewBox="0 0 ' + size + ' ' + size + '" xmlns="http://www.w3.org/2000/svg">';
    s += '<circle cx="' + cxx + '" cy="' + cxx + '" r="' + r + '" fill="none" stroke="#f2f4f7" stroke-width="' + sw + '"/>';
    segs.forEach(function(sg){
      var len = circ * sg.value / total;
      s += '<circle cx="' + cxx + '" cy="' + cxx + '" r="' + r + '" fill="none" stroke="' + sg.color + '" stroke-width="' + sw + '" stroke-linecap="round" stroke-dasharray="' + Math.max(len - 2, 0).toFixed(2) + ' ' + (circ - len + 2).toFixed(2) + '" stroke-dashoffset="' + (-off).toFixed(2) + '" transform="rotate(-90 ' + cxx + ' ' + cxx + ')"/>';
      off += len;
    });
    s += '<text x="' + cxx + '" y="' + (cxx + 2) + '" text-anchor="middle" font-size="26" font-weight="600" fill="#1f2329">' + o.top + '</text>';
    s += '<text x="' + cxx + '" y="' + (cxx + 22) + '" text-anchor="middle" font-size="12" fill="#99a0ab">' + o.sub + '</text>';
    s += '</svg>';
    return s;
  }

  function dumbbell(o){
    o = o || {};
    var w = o.width || 800, rows = o.rows || [];
    var rowH = 54, headH = 26, padB = 8;
    var h = headH + rows.length * rowH + padB;
    var narrow = w < 720;
    var nameW = narrow ? 78 : 96, valW = narrow ? 62 : 86;
    var gapL = narrow ? 8 : 14, gapR = narrow ? 8 : 14, deltaW = narrow ? 132 : 168;
    var plotX = nameW + valW + gapL, plotW = w - plotX - valW - gapR - deltaW;
    if (plotW < 160){ deltaW = narrow ? 112 : 140; plotW = w - plotX - valW - gapR - deltaW; }
    if (plotW < 120){ deltaW = 0; plotW = w - plotX - valW - gapR; }
    var showDelta = deltaW > 0;
    var aColor = o.aColor || "#2d68f6", bColor = o.bColor || "#f59e0b";
    var s = '<svg width="' + w + '" height="' + h + '" viewBox="0 0 ' + w + ' ' + h + '" xmlns="http://www.w3.org/2000/svg" style="display:block">';
    s += '<text x="4" y="16" font-size="11.5" fill="#a3a9b3">指标</text>';
    s += '<text x="' + (plotX - 12) + '" y="16" text-anchor="end" font-size="11.5" fill="#a3a9b3">' + o.aShort + '</text>';
    s += '<text x="' + (plotX + plotW + 16) + '" y="16" font-size="11.5" fill="#a3a9b3">' + o.bShort + '</text>';
    if (showDelta) s += '<text x="' + (w - 4) + '" y="16" text-anchor="end" font-size="11.5" fill="#a3a9b3">领先方</text>';
    rows.forEach(function(r, i){
      var va = r.dec ? +(+r.a).toFixed(1) : Math.round(r.a);
      var vb = r.dec ? +(+r.b).toFixed(1) : Math.round(r.b);
      var y = headH + i * rowH, cy = y + rowH / 2, max = Math.max(va, vb) * 1.08 || 1;
      var xa = plotX + plotW * (va / max), xb = plotX + plotW * (vb / max);
      var lead = va === vb ? "tie" : (r.better === "low" ? (va < vb ? "a" : "b") : (va > vb ? "a" : "b"));
      var leadColor = lead === "a" ? aColor : (lead === "b" ? bColor : "#8a9099");
      var diff = Math.abs(va - vb);
      var dTxt;
      if (lead === "tie") dTxt = "持平";
      else if (r.better === "low") dTxt = (lead === "a" ? o.aShort : o.bShort) + "更优 少" + fmtVal(diff, r.dec) + r.unit;
      else dTxt = (lead === "a" ? o.aShort : o.bShort) + "领先 +" + fmtVal(diff, r.dec) + r.unit;
      s += '<rect x="0" y="' + y + '" width="' + w + '" height="' + (rowH - 6) + '" rx="8" fill="' + (i % 2 ? "#fbfcfe" : "#ffffff") + '"/>';
      s += '<text x="4" y="' + (cy + 4) + '" font-size="13" fill="#3a3f47">' + r.name + '</text>';
      s += '<text x="' + (plotX - 12) + '" y="' + (cy + 4) + '" text-anchor="end" font-size="13" font-weight="600" fill="#1f2329">' + fmtVal(va, r.dec) + '</text>';
      s += '<line x1="' + plotX + '" y1="' + cy + '" x2="' + (plotX + plotW) + '" y2="' + cy + '" stroke="#eef0f4" stroke-width="4" stroke-linecap="round"/>';
      if (lead !== "tie"){
        s += '<line x1="' + Math.min(xa, xb) + '" y1="' + cy + '" x2="' + Math.max(xa, xb) + '" y2="' + cy + '" stroke="' + leadColor + '" stroke-opacity=".24" stroke-width="4" stroke-linecap="round"/>';
      }
      s += '<circle cx="' + xa + '" cy="' + cy + '" r="5.5" fill="' + aColor + '" stroke="#fff" stroke-width="2"><title>' + o.aShort + ' ' + fmtVal(va, r.dec) + r.unit + '</title></circle>';
      s += '<text x="' + (plotX + plotW + 16) + '" y="' + (cy + 4) + '" font-size="13" font-weight="600" fill="#1f2329">' + fmtVal(vb, r.dec) + '</text>';
      if (showDelta) s += '<text x="' + (w - 4) + '" y="' + (cy + 4) + '" text-anchor="end" font-size="12" fill="' + leadColor + '">' + dTxt + '</text>';
    });
    s += '</svg>';
    return s;
  }

  function fmtVal(v, dec){ return dec ? (+v).toFixed(1) : Math.round(v).toLocaleString("en-US"); }

  window.Charts = {line:line, bar:bar, donut:donut, dumbbell:dumbbell};
})();
