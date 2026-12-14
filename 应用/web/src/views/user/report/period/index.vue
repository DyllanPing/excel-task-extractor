<template>
  <div class="rp-period">
    <div class="rp-head">
      <h2>{{ label }}</h2>
      <span class="rp-sub">{{ headSub }}</span>
    </div>

    <div class="rp-filters rp-filters--period">
      <div class="rp-field">
        <span class="rp-label">门店</span>
        <report-store-select v-model="storeId" @loaded="onStores" />
      </div>
      <div class="rp-field">
        <span class="rp-label">统计周期</span>
        <div class="rp-seg">
          <span
            v-for="item in periodOptions"
            :key="item.value"
            class="rp-seg-item"
            :class="{ on: period === item.value }"
            @click="switchPeriod(item.value)"
          >{{ item.label }}</span>
        </div>
      </div>
      <div class="rp-field">
        <span class="rp-label">日期</span>
        <report-date-picker v-model="date" @change="onDateChange" />
        <button class="rp-date-nav" @click="shift(-1)">‹</button>
        <button class="rp-date-nav" @click="shift(1)">›</button>
      </div>
      <span v-if="!isDay && data.startDate" class="rp-range">{{ data.startDate }} ~ {{ data.endDate }}</span>
      <div class="rp-filter-actions">
        <button class="rp-btn" @click="reset">重 置</button>
        <button class="rp-btn primary" @click="query">查 询</button>
      </div>
    </div>

    <div v-if="loading" class="rp-box rp-loading">加载中…</div>

    <div v-else-if="error" class="rp-box">
      <div class="rp-state">
        <i class="el-icon-warning-outline rp-state-icon" />
        <p>报表加载失败，请稍后重试</p>
        <button class="rp-btn mini" style="margin-top: 12px" @click="load">重试</button>
      </div>
    </div>

    <div v-else-if="!data.hasData" class="rp-box">
      <vbw-empty :label="data.emptyReason || '暂无数据'" />
    </div>

    <template v-else>
      <!-- ① 客流统计 / 本期经营 -->
      <section class="rp-box rp-card">
        <div class="rp-card-head">
          <span class="rp-card-dot" />
          <h3>{{ statTitle }}</h3>
          <span class="rp-card-note">{{ data.startDate }} · {{ data.storeName }} · 系统自动统计</span>
        </div>

        <div v-if="isDay" class="rp-hero">
          <div class="rp-hero-score">
            <div class="rp-hero-num">
              {{ fmtNum(data.totalScore) }}<span class="rp-unit">分</span>
              <span class="rp-grade" :class="scoreTone">{{ gradeText }}</span>
            </div>
            <div class="rp-stars" v-html="totalStars" />
          </div>
          <div class="rp-hero-main">
            <div class="rp-hero-num">{{ fmtNum(data.inflowTotal) }}<span class="rp-unit">人</span></div>
            <span class="rp-cmp" :class="compareTone">
              <i>{{ compareArrow }}</i>对比{{ compareWord }} {{ fmtDiff(compare && compare.inflowDiff, "人") }} · {{ fmtPct(compare && compare.inflowPct) }}
            </span>
          </div>
          <div class="rp-hero-side">
            <div class="rp-side-card">
              <span class="rp-side-ic" v-html="ICON.clock" />
              <div class="rp-side-body">
                <div class="rp-side-k">高峰时段</div>
                <div class="rp-side-v">{{ peakRange }} · <b>{{ fmtNum(data.peakVal) }}</b><span class="rp-side-unit">人</span></div>
              </div>
            </div>
            <div class="rp-side-card">
              <span class="rp-side-ic" v-html="ICON.net" />
              <div class="rp-side-body">
                <div class="rp-side-k">净客流</div>
                <div class="rp-side-v"><b>{{ fmtSigned(data.netFlow) }}</b><span class="rp-side-unit">人</span><em>（进 {{ fmtNum(data.inflowTotal) }} / 出 {{ fmtNum(data.outflowTotal) }}）</em></div>
              </div>
            </div>
          </div>
        </div>
        <div v-if="isDay" class="rp-hero-tip">客流规模 60% + 告警健康 40% · 系统固定规则统计</div>

        <div v-else>
          <div class="rp-hero-score rp-period-score">
            <div class="rp-hero-num">
              {{ fmtNum(data.totalScore) }}<span class="rp-unit">分</span>
              <span class="rp-grade" :class="scoreTone">{{ gradeText }}</span>
            </div>
            <div class="rp-stars" v-html="totalStars" />
          </div>
          <div class="rp-kpis">
            <div v-for="item in kpis" :key="item.name" class="rp-kpi">
              <div class="rp-kpi-body">
                <div class="rp-kpi-k">{{ item.name }}</div>
                <div class="rp-kpi-v">{{ item.value }}<span>{{ item.unit }}</span></div>
                <div class="rp-kpi-d" :class="item.tone">{{ item.note }}</div>
              </div>
              <span class="rp-kpi-ic" :class="item.iconTone" v-html="item.svg" />
            </div>
          </div>
        </div>

        <div class="rp-chart-head">
          <span class="rp-chart-title">{{ chartTitle }}</span>
          <span class="rp-legend"><i class="blue" />{{ isDay ? "蓝色进入" : "进入" }}</span>
          <span v-if="isDay" class="rp-legend"><i class="orange" />橙色离开</span>
          <span class="rp-chart-note">{{ chartNote }}</span>
        </div>
        <report-chart :option="chartOption" :height="300" />

        <div v-if="refText" class="rp-ref">
          <span class="rp-ref-tag">参考解读</span>
          <span class="rp-ref-text">{{ refText }}</span>
        </div>
      </section>

      <!-- ② 客流模块告警（日报专属模块） -->
      <section v-if="isDay" class="rp-box rp-card">
        <div class="rp-card-head">
          <span class="rp-card-dot" />
          <h3>客流模块告警</h3>
          <span class="rp-card-note">客流健康度分析 · 系统自动统计</span>
        </div>

        <div class="rp-alarm-top">
          <div class="rp-hero-score">
            <div class="rp-hero-num">
              {{ fmtNum(data.alarmHealthScore) }}<span class="rp-unit">分</span>
              <span class="rp-grade" :class="alarmTone">{{ alarmGradeText }}</span>
            </div>
            <div class="rp-stars" v-html="alarmStars" />
          </div>
          <div class="rp-ai">
            <div class="rp-ai-head">
              <span class="rp-ai-robot" v-html="ICON.robot" />
              <span class="rp-ai-tag">AI</span>客流分析 · {{ unitText }}经营统计
            </div>
            <div class="rp-ai-body">
              <p v-for="(line, index) in alarmLines" :key="index">{{ line }}</p>
            </div>
          </div>
        </div>
        <div class="rp-hero-tip">客流规模 60% + 告警健康 40% · 系统固定规则统计</div>

        <div class="rp-alarm-grid">
          <div class="rp-alarm-col">
            <div class="rp-mini-title">告警分布</div>
            <div class="rp-alarm-list">
              <div v-for="row in alarmRows" :key="row.name" class="rp-alarm-row">
                <span class="rp-algo" :class="row.tone">{{ row.tag }}</span>
                <span class="rp-alarm-name">{{ row.name }}</span>
                <span class="rp-alarm-num"><b>{{ fmtNum(row.count) }}</b> 条</span>
              </div>
            </div>
            <div class="rp-alarm-note">
              <span class="rp-tag" :class="alarmTone">告警{{ alarmGradeText }}</span>
              今日客流模块告警 <b>{{ fmtNum(data.alarmTotal) }}</b> 条（排队预警 {{ fmtNum(data.queueAlarmCount) }}、重点区域 {{ fmtNum(data.areaAlarmCount) }}）—— 依据：今日全部客流告警按类型汇总
            </div>
          </div>
          <div class="rp-alarm-col">
            <div class="rp-mini-title">更多智能能力 <em>（陆续开放）</em></div>
            <div class="rp-future-grid">
              <div v-for="group in abilities" :key="group.name" class="rp-future-card">
                <span class="rp-future-tag">{{ group.name }}</span>
                <ul>
                  <li v-for="item in group.items" :key="item">{{ item }}</li>
                </ul>
              </div>
            </div>
            <div class="rp-future-note">以上智能能力已在产品规划中，将陆续开放。</div>
          </div>
        </div>
      </section>

      <!-- ③ 综合评分（日报专属模块） -->
      <section v-if="isDay" class="rp-box rp-card">
        <div class="rp-card-head">
          <span class="rp-card-dot" />
          <h3>综合评分</h3>
          <span class="rp-card-note">系统自动统计</span>
        </div>
        <div class="rp-score-bars">
          <div v-for="row in scoreRows" :key="row.name" class="rp-score-row">
            <span class="rp-score-name">{{ row.name }}</span>
            <div class="rp-score-track">
              <i :style="{ width: `${row.pct}%` }" />
            </div>
            <span class="rp-score-val">{{ fmtNum(row.score) }} 分 × {{ row.weight }}%</span>
          </div>
        </div>
        <div class="rp-score-total">= <b>{{ fmtNum(data.totalScore) }}</b> 分</div>
        <p class="rp-score-src">评分逻辑：客流规模占 60%、告警健康占 40%，按门店日常客流水平与告警数量由系统固定规则自动统计。</p>
      </section>

      <!-- 月报：旬度节奏 -->
      <section v-if="period === 'month' && rhythmRows.length" class="rp-box rp-card">
        <div class="rp-card-head">
          <span class="rp-card-dot" />
          <h3>旬度节奏</h3>
          <span class="rp-card-note">按自然旬汇总 · 用于排班与活动节奏</span>
        </div>
        <table class="rp-table">
          <thead>
            <tr>
              <th>周期</th>
              <th>天数</th>
              <th>进入人次</th>
              <th>日均</th>
              <th>较上旬</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rhythmRows" :key="row.name">
              <td><b>{{ row.name }}</b></td>
              <td>{{ row.days }} 天</td>
              <td>{{ fmtNum(row.total) }}</td>
              <td>{{ fmtNum(row.avg) }}</td>
              <td :class="row.trendClass">{{ row.diffText }}</td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- 周报：工作日 / 周末对照 -->
      <section v-if="period === 'week' && workdayWeekend" class="rp-box rp-card">
        <div class="rp-card-head">
          <span class="rp-card-dot" />
          <h3>工作日 / 周末对照</h3>
          <span class="rp-card-note">按天汇总 · 与上周同期对照</span>
        </div>
        <table class="rp-table">
          <thead>
            <tr>
              <th>指标</th>
              <th>本周</th>
              <th>上周同期</th>
              <th>变化</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>工作日日均进入</td>
              <td>{{ fmtNum(workdayWeekend.workdayDailyAvg) }} 人次</td>
              <td>—</td>
              <td>—</td>
            </tr>
            <tr>
              <td>周末日均进入</td>
              <td>{{ fmtNum(workdayWeekend.weekendDailyAvg) }} 人次</td>
              <td>—</td>
              <td class="rp-trend-flat">—</td>
            </tr>
            <tr>
              <td>周末较工作日</td>
              <td>{{ fmtDiff(workdayWeekend.diff, "人次") }}</td>
              <td>—</td>
              <td :class="trendClass(workdayWeekend.diff)">{{ fmtPct(workdayWeekend.pct) }}</td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- 年报：季度对照 -->
      <section v-if="period === 'year' && quarterRows.length" class="rp-box rp-card">
        <div class="rp-card-head">
          <span class="rp-card-dot" />
          <h3>季度对照</h3>
          <span class="rp-card-note">按季度汇总 · 全年节奏</span>
        </div>
        <table class="rp-table">
          <thead>
            <tr>
              <th>季度</th>
              <th>天数</th>
              <th>进入人次</th>
              <th>离开人次</th>
              <th>日均</th>
              <th>综合评分</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in quarterRows" :key="item.quarter">
              <td><b>{{ item.quarter }}</b></td>
              <td>{{ fmtNum(item.dataDays) }}</td>
              <td>{{ fmtNum(item.inflowTotal) }}</td>
              <td>{{ fmtNum(item.outflowTotal) }}</td>
              <td>{{ fmtNum(item.dailyAvg) }}</td>
              <td>{{ fmtNum(item.totalScore) }}</td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- 周/月/年：统计事实 -->
      <div v-if="!isDay && periodFact" class="rp-ref">
        <span class="rp-ref-tag">{{ periodFact.levelName || "统计事实" }}</span>
        <span class="rp-ref-text">
          {{ periodFact.text }}
          <template v-if="periodFact.basis">（依据：{{ periodFact.basis }}）</template>
        </span>
      </div>
    </template>
  </div>
</template>

<script>
import { getReportPeriod } from "@/api/user/report";
import {
  PERIOD_LABEL,
  fmtNum,
  fmtPct,
  fmtSigned,
  fmtDiff,
  formatDate,
  shiftDate,
  hourLabels,
  parseDate,
  scoreTagClass,
} from "../utils";
import ReportStoreSelect from "../components/store-select.vue";
import ReportDatePicker from "../components/report-date-picker.vue";
import ReportChart from "../components/report-chart.vue";
import { LINE_COLORS, baseLineOption, lineSeries } from "../chart-theme";
import {
  getReportFilters,
  saveReportFilters,
  resolveReportDate,
  rememberReportDate,
  pickAvailableStore,
} from "../filter-cache";

const UNIT_TEXT = { day: "日", week: "周", month: "月", year: "年" };
const COMPARE_WORD = { day: "昨日", week: "上周", month: "上月", year: "上年" };
const STAT_TITLE = { day: "客流统计", week: "本周经营", month: "本月经营", year: "全年经营" };

const ICON = {
  clock: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"><circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3 2"/></svg>',
  net: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 17l5-6 4 3 7-8"/><path d="M15 6h5v5"/></svg>',
  people: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3.2"/><path d="M3 19c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16.5 5.6a3 3 0 0 1 0 5"/></svg>',
  trend: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 17l5-6 4 3 7-8"/><path d="M15 6h5v5"/></svg>',
  star: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3.5l2.1 4.6 5 .7-3.6 3.5.9 5-4.4-2.4-4.4 2.4.9-5L4.9 8.8l5-.7z"/></svg>',
  target: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="8.5"/><circle cx="12" cy="12" r="4.5"/><circle cx="12" cy="12" r="1" fill="currentColor" stroke="none"/></svg>',
  robot: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4.5" y="8" width="15" height="11" rx="3.6"/><path d="M12 8V5.4"/><circle cx="12" cy="3.7" r="1.3"/><circle cx="9.2" cy="13" r="1.05" fill="currentColor" stroke="none"/><circle cx="14.8" cy="13" r="1.05" fill="currentColor" stroke="none"/><path d="M9.6 16.1h4.8"/><path d="M2.6 11.6v3.4M21.4 11.6v3.4"/></svg>',
};

const ABILITIES = [
  { name: "经营分析智能", items: ["排队超时", "区域统计"] },
  { name: "环境事件智能", items: ["遗留检测", "移动侦测", "徘徊检测", "整洁检测"] },
];

export default {
  name: "ReportPeriod",
  components: {
    ReportStoreSelect,
    ReportDatePicker,
    ReportChart,
  },
  data() {
    const filters = getReportFilters();
    const period = (this.$route && this.$route.meta && this.$route.meta.period) || "day";
    return {
      storeId: filters.storeId || "",
      stores: [],
      date: resolveReportDate(period),
      loading: false,
      error: false,
      data: {},
      // 周期切换时程序化改写日期，避免把归一化后的日期写回缓存
      suppressDateCache: false,
      ICON,
      abilities: ABILITIES,
      periodOptions: [
        { value: "day", label: "日" },
        { value: "week", label: "周" },
        { value: "month", label: "月" },
        { value: "year", label: "年" },
      ],
    };
  },
  computed: {
    period() {
      return this.$route.meta.period || "day";
    },
    isDay() {
      return this.period === "day";
    },
    // 报表路由前缀（随「巡店管家」二级菜单挂载位置变化）
    reportBase() {
      const path = this.$route.path;
      const index = path.indexOf("/report/");
      return index >= 0 ? `${path.slice(0, index)}/report` : "/report";
    },
    label() {
      return PERIOD_LABEL[this.period];
    },
    unitText() {
      return UNIT_TEXT[this.period];
    },
    statTitle() {
      return STAT_TITLE[this.period];
    },
    flowHours() {
      return (this.data.hourlyInflow || []).filter((v) => v !== null && v !== undefined).length;
    },
    headSub() {
      const d = this.data;
      if (!d.startDate && !d.storeName) return "";
      if (this.isDay) {
        return `${d.startDate || this.date} · ${d.storeName || ""} · 统计周期：${this.flowHours} 个时段`;
      }
      return `${d.startDate} ~ ${d.endDate} · ${d.storeName || ""} · 共 ${fmtNum(d.dataDays)} 天有效数据`;
    },
    compare() {
      return this.data.compare || null;
    },
    compareWord() {
      return COMPARE_WORD[this.period] || "上一周期";
    },
    compareTone() {
      const diff = this.compare && this.compare.inflowDiff;
      if (diff === null || diff === undefined) return "flat";
      if (Number(diff) > 0) return "up";
      if (Number(diff) < 0) return "down";
      return "flat";
    },
    compareArrow() {
      return this.compareTone === "up" ? "↑" : this.compareTone === "down" ? "↓" : "";
    },
    // 告警健康 KPI：告警增多视为变差（橙色），减少视为改善（绿色）
    alarmCompareTone() {
      const diff = this.compare && this.compare.alarmDiff;
      if (diff === null || diff === undefined) return "flat";
      return Number(diff) > 0 ? "down" : "up";
    },
    alarmCompareNote() {
      const diff = this.compare && this.compare.alarmDiff;
      return diff === null || diff === undefined
        ? "暂无对比数据"
        : `对比${this.compareWord} ${fmtDiff(diff, "人次")}`;
    },
    gradeText() {
      return this.data.scoreGrade || this.gradeOf(this.data.totalScore);
    },
    scoreTone() {
      return this.gradeTone(this.gradeText);
    },
    alarmGradeText() {
      return this.data.alarmGrade || this.alarmGradeOf(this.data.alarmTotal);
    },
    alarmTone() {
      return this.gradeTone(this.alarmGradeText);
    },
    totalStars() {
      return this.starsHTML(this.data.totalScore);
    },
    alarmStars() {
      return this.starsHTML(this.data.alarmHealthScore);
    },
    peakIndex() {
      if (this.data.peakHour) {
        const hour = parseInt(this.data.peakHour, 10);
        if (isFinite(hour)) return Math.max(0, Math.min(23, hour));
      }
      const list = this.data.hourlyInflow || [];
      let index = -1;
      let max = -Infinity;
      list.forEach((value, i) => {
        if (value !== null && value !== undefined && value > max) {
          max = value;
          index = i;
        }
      });
      return index;
    },
    peakRange() {
      if (!this.data.peakHour) return "—";
      const hour = parseInt(this.data.peakHour, 10);
      if (!isFinite(hour)) return this.data.peakHour;
      const end = hour + 1 >= 24 ? "24:00" : `${`${hour + 1}`.padStart(2, "0")}:00`;
      return `${this.data.peakHour}-${end}`;
    },
    scoreRows() {
      const clamp = (v) => Math.max(0, Math.min(100, Number(v) || 0));
      return [
        { name: "客流规模", score: this.data.flowScore, weight: 60, pct: clamp(this.data.flowScore) },
        { name: "告警健康", score: this.data.alarmHealthScore, weight: 40, pct: clamp(this.data.alarmHealthScore) },
      ];
    },
    analysisList() {
      return this.data.analysis || [];
    },
    periodFact() {
      if (this.isDay) return null;
      const list = this.analysisList.filter((item) => item && item.text);
      return list.length > 1 ? list[1] : null;
    },
    refText() {
      const first = this.analysisList.find((item) => item && item.text);
      if (first) {
        return first.basis ? `${first.text}（依据：${first.basis}）` : first.text;
      }
      if (!this.data.hasData) return "";
      const total = Number(this.data.inflowTotal) || 0;
      const peak = Number(this.data.peakVal) || 0;
      const share = total > 0 ? ((peak / total) * 100).toFixed(1) : "—";
      return `高峰出现在 ${this.peakRange}，进入 ${fmtNum(this.data.peakVal)} 人次/时，占全期进入 ${share}%。`;
    },
    alarmLines() {
      const lines = this.analysisList
        .filter((item) => item && item.text && /ALARM/i.test(item.code || ""))
        .map((item) => item.text);
      if (lines.length) return lines.slice(0, 3);
      if (!this.data.hasData) return [];
      const list = [
        `客流 ${fmtNum(this.data.flowScore)} 分，告警健康 ${fmtNum(this.data.alarmHealthScore)} 分。`,
        `今日进入 ${fmtNum(this.data.inflowTotal)} 人次，高峰 ${this.peakRange} 共 ${fmtNum(this.data.peakVal)} 人/小时。`,
        `今日共 ${fmtNum(this.data.alarmTotal)} 条客流告警（排队 ${fmtNum(this.data.queueAlarmCount)}、重点区域 ${fmtNum(this.data.areaAlarmCount)}）。`,
      ];
      return list;
    },
    alarmRows() {
      return [
        { tag: "排队预警", name: "排队报警（人员聚集）", count: this.data.queueAlarmCount, tone: "warn" },
        { tag: "重点区域守护", name: "重点区域防护（异常入侵）", count: this.data.areaAlarmCount, tone: "danger" },
        { tag: "客流预警", name: "今日客流告警汇总", count: this.data.alarmTotal, tone: "info" },
      ];
    },
    kpis() {
      const d = this.data;
      if (this.period === "week") {
        const points = (d.dailySeries || []).filter((x) => x.inflowTotal !== null && x.inflowTotal !== undefined);
        const peak = this.maxPoint(points);
        const low = this.minPoint(points);
        return [
          this.kpi("周总进入人次", d.inflowTotal, "人次", this.compareNote(d), this.compareTone, "blue", ICON.people),
          this.kpi("告警健康", d.alarmPeriodDailyAvg, "人次/天", this.alarmCompareNote, this.alarmCompareTone, "teal", ICON.star),
          this.kpi("高峰日", peak ? peak.inflowTotal : null, "人次", peak ? `${peak.date} ${peak.weekday || ""}` : "—", "flat", "orange", ICON.trend),
          this.kpi("最低日", low ? low.inflowTotal : null, "人次", low ? `${low.date} ${low.weekday || ""}` : "—", "flat", "purple", ICON.star),
        ];
      }
      if (this.period === "month") {
        const points = (d.dailySeries || []).filter((x) => x.inflowTotal !== null && x.inflowTotal !== undefined);
        const peak = this.maxPoint(points);
        const targetGap = Number(d.monthTarget) - Number(d.inflowTotal);
        const targetNote = d.monthTarget === null || d.monthTarget === undefined
          ? "—"
          : `目标 ${fmtNum(d.monthTarget)} 人次${targetGap > 0 ? ` · 差 ${fmtNum(targetGap)} 人次` : " · 已达成"}`;
        return [
          this.kpi("月总进入人次", d.inflowTotal, "人次", this.compareNote(d), this.compareTone, "blue", ICON.people),
          this.kpi("告警健康", d.alarmPeriodDailyAvg, "人次/天", this.alarmCompareNote, this.alarmCompareTone, "teal", ICON.star),
          this.kpi("目标达成", d.monthAchieveRate, "%", targetNote, "flat", "orange", ICON.target),
          this.kpi("高峰日", peak ? peak.inflowTotal : null, "人次", peak ? `${peak.date} ${peak.weekday || ""}` : "—", "flat", "purple", ICON.star),
        ];
      }
      const months = (d.monthlySeries || []).filter((x) => x.inflowTotal !== null && x.inflowTotal !== undefined);
      const peak = this.maxMonth(months);
      const low = this.minMonth(months);
      return [
        this.kpi("年总进入人次", d.inflowTotal, "人次", this.compareNote(d), this.compareTone, "blue", ICON.people),
        this.kpi("告警健康", d.alarmPeriodDailyAvg, "人次/天", this.alarmCompareNote, this.alarmCompareTone, "teal", ICON.star),
        this.kpi("最旺月", peak ? peak.inflowTotal : null, "人次", peak ? `${peak.month} 月` : "—", "flat", "orange", ICON.trend),
        this.kpi("最淡月", low ? low.inflowTotal : null, "人次", low ? `${low.month} 月` : "—", "flat", "purple", ICON.star),
      ];
    },
    rhythmRows() {
      if (this.period !== "month") return [];
      const groups = [
        { name: "上旬", start: 1, end: 10 },
        { name: "中旬", start: 11, end: 20 },
        { name: "下旬", start: 21, end: 31 },
      ];
      let prevTotal = null;
      return groups.map((group) => {
        const list = (this.data.dailySeries || []).filter((item) => {
          const day = parseDate(item.date).getDate();
          return day >= group.start && day <= group.end && item.inflowTotal !== null && item.inflowTotal !== undefined;
        });
        const total = list.reduce((sum, item) => sum + Number(item.inflowTotal || 0), 0);
        const avg = list.length ? Math.round(total / list.length) : null;
        let diffText = "—";
        let trendClass = "rp-trend-flat";
        if (prevTotal !== null && prevTotal > 0) {
          const pct = ((total - prevTotal) * 100) / prevTotal;
          diffText = fmtPct(pct);
          trendClass = pct > 0 ? "rp-trend-up" : pct < 0 ? "rp-trend-down" : "rp-trend-flat";
        }
        prevTotal = total;
        return { name: group.name, days: list.length, total, avg, diffText, trendClass };
      });
    },
    quarterRows() {
      return (this.data.quarterCompare || []).map((item) => ({
        ...item,
        dailyAvg: item.dataDays ? Math.round((Number(item.inflowTotal) || 0) / item.dataDays) : null,
      }));
    },
    workdayWeekend() {
      return this.data.workdayWeekend && this.data.workdayWeekend.hasData ? this.data.workdayWeekend : null;
    },
    chartTitle() {
      if (this.period === "day") return "分时趋势";
      return this.period === "year" ? "月度趋势" : "每日趋势";
    },
    chartNote() {
      if (this.isDay) return `${this.peakRange} 最忙`;
      const peak = this.trendPeak;
      return peak.index >= 0 ? `高峰 ${peak.label} · ${fmtNum(peak.value)} 人` : "—";
    },
    // 周/月/年趋势峰值（用于高亮柱与峰值标注）
    trendPeak() {
      const list = this.trendSeries.inflow || [];
      let index = -1;
      let value = null;
      list.forEach((item, i) => {
        if (item === null || item === undefined) return;
        if (value === null || Number(item) > value) {
          value = Number(item);
          index = i;
        }
      });
      return {
        index,
        value,
        label: index >= 0 ? this.trendSeries.categories[index] : "",
      };
    },
    // 趋势横轴跟随统计周期：日=时段，周/月=日期，年=月份
    trendSeries() {
      if (this.period === "day") {
        return {
          categories: hourLabels(),
          inflow: this.data.hourlyInflow || [],
          outflow: this.data.hourlyOutflow || [],
          interval: 0,
        };
      }
      if (this.period === "year") {
        const list = this.data.monthlySeries || [];
        return {
          categories: list.map((item) => `${item.month}月`),
          inflow: list.map((item) => item.inflowTotal),
          outflow: list.map((item) => item.outflowTotal),
          interval: 0,
        };
      }
      const list = this.data.dailySeries || [];
      return {
        categories: list.map((item) =>
          this.period === "week"
            ? item.weekday
            : String(Number((item.date || "").slice(-2)))
        ),
        inflow: list.map((item) => item.inflowTotal),
        outflow: list.map((item) => item.outflowTotal),
        interval: this.period === "month" ? "auto" : 0,
      };
    },
    chartOption() {
      const trend = this.trendSeries;
      const base = baseLineOption({ categories: trend.categories, interval: trend.interval });
      // 周/年=按天、按月柱状，仅展示进入并高亮峰值
      if (this.period === "week" || this.period === "year") {
        const peak = this.trendPeak;
        const barWidth = 26;
        return {
          ...base,
          xAxis: { ...base.xAxis, boundaryGap: true },
          series: [
            {
              name: "进入",
              type: "bar",
              data: trend.inflow,
              barMaxWidth: barWidth,
              itemStyle: {
                color: (params) =>
                  params.dataIndex === peak.index ? LINE_COLORS.blue : "#a9c2ff",
                borderRadius: [4, 4, 0, 0],
              },
              markLine: peak.index >= 0
                ? {
                    symbol: "none",
                    silent: true,
                    lineStyle: { color: "#b9c6e6", type: "dashed", width: 1 },
                    label: {
                      show: true,
                      position: "insideEndTop",
                      formatter: `高峰 ${peak.label} · ${fmtNum(peak.value)} 人`,
                      color: "#8a9099",
                      fontSize: 12,
                    },
                    data: [{ xAxis: peak.index }],
                  }
                : undefined,
            },
          ],
        };
      }
      // 日=分时折线（进入+离开）；月=每日折线（仅进入，照原型）
      const isMonth = this.period === "month";
      const peak = isMonth ? this.trendPeak : null;
      const peakIndex = isMonth ? peak.index : this.peakIndex;
      const peakLabel = isMonth ? peak.label : this.peakRange;
      const peakValue = isMonth ? peak.value : this.data.peakVal;
      const series = [];
      if (!isMonth) {
        series.push(lineSeries({
          name: "离开",
          color: LINE_COLORS.orange,
          areaTop: 0.18,
          data: trend.outflow,
        }));
      }
      series.push(lineSeries({
        name: "进入",
        color: LINE_COLORS.blue,
        areaTop: isMonth ? 0.24 : 0.1,
        data: trend.inflow,
        extra: {
          markLine: peakIndex >= 0
            ? {
                symbol: "none",
                silent: true,
                lineStyle: { color: "#b9c6e6", type: "dashed", width: 1 },
                label: {
                  show: true,
                  position: "insideEndTop",
                  formatter: `高峰 ${peakLabel} · ${fmtNum(peakValue)} 人`,
                  color: "#8a9099",
                  fontSize: 12,
                },
                data: [{ xAxis: peakIndex }],
              }
            : undefined,
        },
      }));
      return { ...base, series };
    },
  },
  watch: {
    storeId(val) {
      saveReportFilters({ storeId: val });
      this.load();
    },
    date(val) {
      if (this.suppressDateCache || !val) return;
      rememberReportDate(val);
    },
    // 日/周/月/年切换时按当前单位归一化日期，避免月、年页面的 1 号/1 月覆盖日粒度选择
    period(val) {
      this.suppressDateCache = true;
      this.date = resolveReportDate(val);
      this.$nextTick(() => {
        this.suppressDateCache = false;
      });
      this.load();
    },
  },
  mounted() {
    // 切换页面时直接沿用选中门店发起请求，不再等待门店列表回填默认门店
    if (this.storeId) this.load();
  },
  methods: {
    fmtNum,
    fmtPct,
    fmtSigned,
    fmtDiff,
    onStores(list) {
      this.stores = list || [];
      const next = pickAvailableStore(this.storeId, list);
      if (next !== this.storeId) {
        this.storeId = next;
      }
    },
    onDateChange() {
      this.load();
    },
    query() {
      rememberReportDate(this.date);
      this.load();
    },
    trendClass(value) {
      if (value === null || value === undefined) return "";
      if (Number(value) > 0) return "rp-trend-up";
      if (Number(value) < 0) return "rp-trend-down";
      return "rp-trend-flat";
    },
    switchPeriod(period) {
      if (period !== this.period) this.$router.push(`${this.reportBase}/${period}`);
    },
    shift(step) {
      this.date = shiftDate(this.date, this.period, step);
      rememberReportDate(this.date);
      this.load();
    },
    reset() {
      this.date = formatDate(new Date());
      rememberReportDate(this.date);
      this.load();
    },
    gradeOf(score) {
      const num = Number(score);
      if (!isFinite(num)) return "";
      if (num >= 85) return "良好";
      if (num >= 75) return "达标";
      if (num >= 65) return "偏低";
      return "需改善";
    },
    alarmGradeOf(total) {
      const num = Number(total);
      if (!isFinite(num)) return "";
      if (num === 0) return "良好";
      if (num <= 3) return "达标";
      if (num <= 6) return "偏多";
      return "偏多需关注";
    },
    gradeTone(text) {
      if (!text) return "ok";
      if (text.indexOf("良好") >= 0 || text.indexOf("达标") >= 0) return "ok";
      if (text.indexOf("偏低") >= 0 || text.indexOf("偏多") >= 0 || text.indexOf("改善") >= 0) return "warn";
      return "ok";
    },
    starsHTML(score) {
      const num = Number(score);
      if (!isFinite(num)) return "";
      const f = Math.max(0, Math.min(100, num)) / 20;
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
    scoreTagClass(level) {
      return scoreTagClass(level);
    },
    compareNote(d) {
      if (!d.compare) return "暂无对比数据";
      return `对比${this.compareWord} ${fmtPct(d.compare.inflowPct)}`;
    },
    kpi(name, value, unit, note, tone, iconTone, svg) {
      return { name, value: fmtNum(value), unit, note, tone, iconTone, svg };
    },
    maxPoint(list) {
      return list.reduce((a, b) => (a && Number(a.inflowTotal) >= Number(b.inflowTotal) ? a : b), null);
    },
    minPoint(list) {
      return list.reduce((a, b) => (a && Number(a.inflowTotal) <= Number(b.inflowTotal) ? a : b), null);
    },
    maxMonth(list) {
      return list.reduce((a, b) => (a && Number(a.inflowTotal) >= Number(b.inflowTotal) ? a : b), null);
    },
    minMonth(list) {
      return list.reduce((a, b) => (a && Number(a.inflowTotal) <= Number(b.inflowTotal) ? a : b), null);
    },
    load() {
      if (!this.storeId) return;
      this.loading = true;
      this.error = false;
      getReportPeriod({ storeId: this.storeId, period: this.period, date: this.date })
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
