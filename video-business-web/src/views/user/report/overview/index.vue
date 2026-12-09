<template>
  <div class="rp-page">
    <div class="page-head">
      <h2>经营报表</h2>
      <span class="page-sub">{{ headSub }}</span>
    </div>

    <div class="rp-filters">
      <div class="rp-field">
        <span class="rp-label">门店</span>
        <report-store-select v-model="storeId" @loaded="onStores" />
      </div>
    </div>

    <div v-if="loading" class="box rp-loading">加载中…</div>

    <div v-else-if="error" class="box">
      <div class="rp-state">
        <p>报表加载失败，请稍后重试</p>
        <button class="btn" style="margin-top: 12px" @click="load">重试</button>
      </div>
    </div>

    <div v-else-if="!data.hasData" class="box">
      <vbw-empty :label="data.emptyReason || '暂无数据'" />
    </div>

    <template v-else>
      <!-- 客流经营评分 -->
      <div class="box">
        <div class="box-title">
          客流经营评分
          <span class="title-note">{{ data.date }} · {{ data.storeName }} · 系统自动统计</span>
        </div>
        <div class="score-top">
          <div class="score-hero">
            <div class="score-num">{{ fmtNum(data.totalScore) }}<span class="score-unit">分</span></div>
            <div class="stars" v-html="starsHTML" />
            <div class="score-pct">客流规模 60% + 告警健康 40% · 系统固定规则统计</div>
          </div>
          <div class="ins-bubble">
            <div class="ins-avatar" v-html="ICON.robot" />
            <div class="ins-body">
              <div class="ins-name"><span class="ai-tag">AI</span>数据解读 · 当日经营统计</div>
              <div class="ins-msg">
                <p v-for="(line, index) in insightLines" :key="index">{{ line }}</p>
              </div>
            </div>
          </div>
        </div>
        <div class="score-cards">
          <div v-for="item in kpis" :key="item.name" class="kpi">
            <div class="kpi-top">
              <span class="kpi-name">{{ item.name }}</span>
              <span v-if="item.grade" class="st" :class="item.grade.lv">{{ item.grade.text }}</span>
            </div>
            <div class="kpi-line">
              <span class="kpi-val">{{ item.value }}<span class="kpi-unit">{{ item.unit }}</span></span>
              <span v-if="item.refText" class="kpi-ref">/ {{ item.refText }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 实时动态 -->
      <div class="box">
        <div class="box-title">
          实时动态
          <span class="title-note">{{ data.date }} · {{ data.storeName }} · 系统自动统计</span>
        </div>
        <div class="rt-live">
          <div class="rt-live-cards">
            <div class="rt-card2">
              <div class="rtc-head">今日进入</div>
              <div class="rtc-num">{{ fmtNum(data.todayInflow) }}<span>人次</span></div>
              <div class="rtc-sub" :class="compareTone">{{ compareText }}</div>
              <div v-if="sparkPoints" class="rtc-viz">
                <div class="rtc-spark">
                  <svg viewBox="0 0 100 30" preserveAspectRatio="none">
                    <defs>
                      <linearGradient id="rpSparkGreen" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stop-color="#22c55e" stop-opacity="0.26" />
                        <stop offset="100%" stop-color="#22c55e" stop-opacity="0" />
                      </linearGradient>
                    </defs>
                    <polygon :points="`0,30 ${sparkPoints} 100,30`" fill="url(#rpSparkGreen)" />
                    <polyline :points="sparkPoints" fill="none" stroke="#22c55e" stroke-width="1.6" vector-effect="non-scaling-stroke" />
                  </svg>
                </div>
              </div>
              <div class="rtc-foot">门店日常水平 {{ fmtNum(data.ref30) }} 人次/日</div>
            </div>
            <div class="rt-card2">
              <div class="rtc-head">今日客流告警</div>
              <div class="rtc-num">{{ fmtNum(data.todayAlarmTotal) }}<span>条</span></div>
              <div class="rtc-sub warn">
                <i class="rtc-dot" />排队预警 {{ fmtNum(data.queueAlarmCount) }} · 重点区域 {{ fmtNum(data.areaAlarmCount) }}
              </div>
              <div class="rtc-foot" :class="{ warn: alarmWarn }">{{ alarmFoot }}</div>
            </div>
            <div class="rt-card2">
              <div class="rtc-head">近 1 小时进入</div>
              <div class="rtc-num">{{ fmtNum(data.lastHourInflow) }}<span>人次</span></div>
              <div class="rtc-sub">今日累计 <b class="rt-b">{{ fmtNum(data.todayInflow) }}</b> 人次</div>
              <div v-if="sparkPoints" class="rtc-viz">
                <div class="rtc-spark">
                  <svg viewBox="0 0 100 30" preserveAspectRatio="none">
                    <defs>
                      <linearGradient id="rpSparkBlue" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stop-color="#2d68f6" stop-opacity="0.24" />
                        <stop offset="100%" stop-color="#2d68f6" stop-opacity="0" />
                      </linearGradient>
                    </defs>
                    <polygon :points="`0,30 ${sparkPoints} 100,30`" fill="url(#rpSparkBlue)" />
                    <polyline :points="sparkPoints" fill="none" stroke="#2d68f6" stroke-width="1.6" vector-effect="non-scaling-stroke" />
                  </svg>
                </div>
              </div>
              <div class="rtc-foot">{{ peakFoot }}</div>
            </div>
          </div>
          <div class="rt-feed">
            <div class="rt-feed-head">最新动态<span class="rt-feed-live">今日</span></div>
            <div class="rt-feed-list">
              <div v-for="(item, index) in feed" :key="index" class="rt-fe">
                <i class="dot" :class="item.dot" />
                <span class="t">{{ item.time }}</span>
                <span>{{ item.text }}</span>
              </div>
              <div v-if="!feed.length" class="rt-fe">
                <i class="dot gray" />
                <span>今日暂无动态</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 报表入口 -->
      <div class="box">
        <div class="box-title">
          报表入口
          <span class="title-note">共 7 类报表，点击进入报表详情</span>
        </div>
        <div class="report-grid">
          <div v-for="item in entries" :key="item.path" class="report-card" @click="$router.push(item.path)">
            <div class="report-icon" v-html="item.svg" />
            <div style="min-width: 0">
              <div class="report-name">{{ item.name }}</div>
              <div class="report-sub">{{ item.sub }}</div>
            </div>
            <span class="report-arrow">›</span>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script>
import { getReportOverview } from "@/api/user/report";
import { fmtNum, fmtPct } from "../utils";
import ReportStoreSelect from "../components/store-select.vue";
import {
  getReportFilters,
  saveReportFilters,
  resolveReportDate,
  pickAvailableStore,
} from "../filter-cache";

const ROBOT = '<svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4.5" y="8" width="15" height="11" rx="3.6"/><path d="M12 8V5.4"/><circle cx="12" cy="3.7" r="1.3"/><circle cx="9.2" cy="13" r="1.05" fill="currentColor" stroke="none"/><circle cx="14.8" cy="13" r="1.05" fill="currentColor" stroke="none"/><path d="M9.6 16.1h4.8"/><path d="M2.6 11.6v3.4M21.4 11.6v3.4"/></svg>';
const ICONS = {
  robot: ROBOT,
  people: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3.2"/><path d="M3 19c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16.5 5.6a3 3 0 0 1 0 5"/></svg>',
  clock18: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"><circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3 2"/></svg>',
  trend18: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 17l5-6 4 3 7-8"/><path d="M15 6h5v5"/></svg>',
  star18: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3.5l2.1 4.6 5 .7-3.6 3.5.9 5-4.4-2.4-4.4 2.4.9-5L4.9 8.8l5-.7z"/></svg>',
  alarm: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M10.3 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>',
  trend: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 17l5-6 4 3 7-8"/><path d="M15 6h5v5"/></svg>',
};

const ENTRIES = [
  {
    name: "日报表",
    sub: "单店单日 · 按小时看客流",
    path: "/report/day",
    svg: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2d68f6" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><rect x="3.5" y="5" width="17" height="15.5" rx="2.5"/><path d="M3.5 9.5h17M8 3.5v3M16 3.5v3"/><rect x="7" y="12.4" width="4.8" height="4.8" rx="1.2" fill="#c7d8ff" stroke="none"/><path d="M14.6 13h3M14.6 16.2h3"/></svg>',
  },
  {
    name: "周报表",
    sub: "单店单周 · 7 天走势与规律",
    path: "/report/week",
    svg: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2d68f6" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><rect x="3.5" y="5" width="17" height="15.5" rx="2.5"/><path d="M3.5 9.5h17M8 3.5v3M16 3.5v3"/><rect x="6.4" y="12.2" width="2.7" height="3.1" rx="1" fill="#c7d8ff" stroke="none"/><rect x="10.7" y="12.2" width="2.7" height="3.1" rx="1" fill="#c7d8ff" stroke="none"/><rect x="15" y="12.2" width="2.7" height="3.1" rx="1" fill="#c7d8ff" stroke="none"/><path d="M7.8 17.6h8.4"/></svg>',
  },
  {
    name: "月报表",
    sub: "单店单月 · 日趋势与目标达成",
    path: "/report/month",
    svg: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2d68f6" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><rect x="3.5" y="5" width="17" height="15.5" rx="2.5"/><path d="M3.5 9.5h17M8 3.5v3M16 3.5v3"/><rect x="6.8" y="12" width="3.2" height="2.8" rx=".9" fill="#c7d8ff" stroke="none"/><rect x="13.2" y="12" width="3.2" height="2.8" rx=".9" fill="#c7d8ff" stroke="none"/><path d="M7 17.6h4M13 17.6h4"/></svg>',
  },
  {
    name: "年报表",
    sub: "单店全年 · 12 个月淡旺季",
    path: "/report/year",
    svg: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2d68f6" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><path d="M4 4v16.5"/><rect x="7" y="12.6" width="3.1" height="5.4" rx="1"/><rect x="12.4" y="9" width="3.1" height="9" rx="1" fill="#c7d8ff" stroke="none"/><rect x="17.8" y="6.2" width="3.1" height="11.8" rx="1"/><path d="M3 20.5h18"/></svg>',
  },
  {
    name: "店铺对比报表",
    sub: "2 家店同周期横向对比",
    path: "/report/store-compare",
    svg: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2d68f6" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><path d="M3 8.4 4.4 5h6.3L12 8.4"/><path d="M3 8.4V20h9V8.4"/><path d="M13.4 11 14.7 8h5.8L21.8 11"/><path d="M13.4 11v9h8.4v-9"/><rect x="5.3" y="12" width="4.4" height="8" rx=".8" fill="#c7d8ff" stroke="none"/></svg>',
  },
  {
    name: "区域对比报表",
    sub: "同店不同摄像头 / 区域",
    path: "/report/area-compare",
    svg: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2d68f6" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><rect x="3.5" y="4.5" width="17" height="15" rx="2"/><path d="M12 4.5v15M3.5 12h17"/><rect x="5" y="6.1" width="5" height="4.1" rx="1" fill="#c7d8ff" stroke="none"/><circle cx="8" cy="15.6" r="1.3" fill="currentColor" stroke="none"/></svg>',
  },
  {
    name: "节假日 / 非节假日报表",
    sub: "节假日与工作日经营差异",
    path: "/report/holiday",
    svg: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2d68f6" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><path d="M6.5 21V4"/><path d="M6.5 4.5h10.8l-2.3 3.4 2.3 3.4H6.5z" fill="#c7d8ff" stroke="none"/><path d="M6.5 4.5h10.8l-2.3 3.4 2.3 3.4H6.5"/></svg>',
  },
];

export default {
  name: "ReportOverview",
  components: { ReportStoreSelect },
  data() {
    const filters = getReportFilters();
    return {
      storeId: filters.storeId || "",
      date: resolveReportDate("day"),
      loading: false,
      error: false,
      data: {},
      ICON: ICONS,
    };
  },
  computed: {
    // 报表路由前缀（随「巡店管家」二级菜单挂载位置变化）
    reportBase() {
      const path = this.$route.path;
      const index = path.indexOf("/report/");
      return index >= 0 ? `${path.slice(0, index)}/report` : "/report";
    },
    entries() {
      return ENTRIES.map((item) => ({
        ...item,
        path: `${this.reportBase}${item.path.replace("/report", "")}`,
      }));
    },
    headSub() {
      if (!this.data.storeName) return "总览 · 统计范围：全店汇总，数据来自店内摄像头";
      return `总览 · ${this.data.storeName} · 统计范围：全店汇总，数据来自店内摄像头`;
    },
    starsHTML() {
      const score = Number(this.data.totalScore);
      if (!isFinite(score)) return "";
      const f = Math.max(0, Math.min(100, score)) / 20;
      const full = Math.floor(f);
      const half = f - full >= 0.25;
      let html = `<span class="on">${"★".repeat(full)}</span>`;
      if (half && full < 5) {
        html += `<i class="half">★</i><i>${"★".repeat(4 - full)}</i>`;
      } else {
        html += `<i>${"★".repeat(5 - full)}</i>`;
      }
      return html;
    },
    kpis() {
      const d = this.data;
      return [
        {
          name: "客流规模",
          value: fmtNum(d.flowScore),
          unit: "分",
          grade: this.scoreGrade(d.flowScore),
          refText: "参考值：≥ 75 分",
          svg: ICONS.people,
          tone: "blue",
        },
        {
          name: "告警健康",
          value: fmtNum(d.alarmHealthScore),
          unit: "分",
          grade: this.scoreGrade(d.alarmHealthScore),
          refText: "参考值：≥ 75 分",
          svg: ICONS.clock18,
          tone: "orange",
        },
        {
          name: "今日客流",
          value: fmtNum(d.todayInflow),
          unit: "人",
          grade: this.kpiGrade(d.todayInflow, d.ref30),
          svg: ICONS.trend18,
          tone: "teal",
        },
        {
          name: "高峰小时",
          value: fmtNum(d.peakVal),
          unit: "人/小时",
          grade: this.peakGrade(d.peakVal, d.histPeak),
          refText: `参考值：近90天高峰 ${fmtNum(d.histPeak)} 人/时`,
          svg: ICONS.star18,
          tone: "purple",
        },
      ];
    },
    compareText() {
      const diff = this.data.compareInflowDiff;
      const pct = this.data.compareInflowPct;
      if (diff === null || diff === undefined || pct === null || pct === undefined) return "昨日数据不足";
      const sign = Number(diff) > 0 ? "+" : "";
      return `对比昨日 ${sign}${diff} 人次（${fmtPct(pct)}）`;
    },
    alarmFoot() {
      const n = Number(this.data.todayAlarmTotal);
      if (!isFinite(n)) return "—";
      if (n === 0) return "今日无客流告警 · 状态良好";
      return n <= 3 ? "告警较少 · 达标" : "告警偏多 · 需关注";
    },
    compareTone() {
      const pct = Number(this.data.compareInflowPct);
      if (!isFinite(pct)) return "";
      return pct < 0 ? "green" : pct > 0 ? "warn" : "";
    },
    alarmWarn() {
      const n = Number(this.data.todayAlarmTotal);
      return isFinite(n) && n > 3;
    },
    peakFoot() {
      if (!this.data.peakHour) return "今日暂无峰值数据";
      return `高峰 ${this.data.peakHour} · ${fmtNum(this.data.peakVal)} 人`;
    },
    insightLines() {
      const list = (this.data.analysis || []).map((item) => item.text).filter(Boolean);
      if (list.length) return list;
      const d = this.data;
      if (!d.hasData) return ["今日暂无可用数据。"];
      const parts = [`今日进入 ${fmtNum(d.todayInflow)} 人次，高峰 ${fmtNum(d.peakVal)} 人次/时`];
      if (d.peakHour) parts[0] += `（${d.peakHour}）`;
      parts[0] += `，客流规模 ${fmtNum(d.flowScore)} 分。`;
      parts.push(`告警健康 ${fmtNum(d.alarmHealthScore)} 分，今日共 ${fmtNum(d.todayAlarmTotal)} 条客流告警。`);
      return parts;
    },
    feed() {
      const list = this.data.realtimeDynamics || [];
      return list.slice(0, 5).map((item) => {
        const inflow = fmtNum(item.inflow);
        const outflow = fmtNum(item.outflow);
        return {
          time: item.time,
          text: `进入 ${inflow} · 离开 ${outflow}`,
          dot: Number(item.netFlow) >= 0 ? "blue" : "gray",
        };
      });
    },
    sparkPoints() {
      const list = (this.data.realtimeDynamics || []).map((item) => Number(item.inflow)).filter((n) => isFinite(n));
      if (list.length < 2) return "";
      const max = Math.max.apply(null, list);
      const min = Math.min.apply(null, list);
      const span = max - min || 1;
      return list
        .map((v, i) => {
          const x = (i / (list.length - 1)) * 100;
          const y = 28 - ((v - min) / span) * 24;
          return `${x.toFixed(2)},${y.toFixed(2)}`;
        })
        .join(" ");
    },
  },
  watch: {
    storeId(val) {
      saveReportFilters({ storeId: val });
      this.load();
    },
  },
  mounted() {
    // 切换页面时直接沿用选中门店发起请求，不再等待门店列表回填默认门店
    if (this.storeId) this.load();
  },
  methods: {
    fmtNum,
    onStores(list) {
      const next = pickAvailableStore(this.storeId, list);
      if (next !== this.storeId) {
        this.storeId = next;
      }
    },
    scoreGrade(value) {
      const num = Number(value);
      if (!isFinite(num)) return null;
      if (num >= 75) return { text: "达标", lv: "g2" };
      if (num >= 65) return { text: "偏低", lv: "g3" };
      return { text: "未达标", lv: "g4" };
    },
    kpiGrade(value, ref) {
      const num = Number(value);
      const base = Number(ref);
      if (!isFinite(num) || !isFinite(base)) return null;
      if (num >= base) return { text: "达标", lv: "g2" };
      if (num >= base - 6) return { text: "偏低", lv: "g3" };
      return { text: "未达标", lv: "g4" };
    },
    peakGrade(value, peak) {
      const num = Number(value);
      const base = Number(peak);
      if (!isFinite(num) || !isFinite(base)) return null;
      return num >= base ? { text: "达标", lv: "g2" } : { text: "偏低", lv: "g3" };
    },
    load() {
      if (!this.storeId) return;
      this.loading = true;
      this.error = false;
      getReportOverview({ storeId: this.storeId, date: this.date })
        .then((res) => {
          this.data = (res && res.data) || {};
        })
        .catch(() => {
          this.error = true;
          this.data = {};
        })
        .finally(() => {
          this.loading = false;
        });
    },
  },
};
</script>

<style lang="scss" src="../report-ui.scss"></style>
