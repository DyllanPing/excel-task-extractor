<template>
  <view class="report-page">
    <vba-navbar :text="navTitle" />
    <view class="report-body">
      <view class="rp-card">
        <view class="rp-filter-row">
          <text class="rp-filter-label">门店</text>
          <report-store-picker v-model="storeId" />
        </view>
        <view class="rp-filter-row">
          <text class="rp-filter-label">周期</text>
          <view class="rp-seg">
            <view
              v-for="item in periodOptions"
              :key="item.value"
              class="rp-seg-item"
              :class="{ on: period === item.value }"
              @click="switchPeriod(item.value)"
            >{{ item.label }}</view>
          </view>
        </view>
        <view class="rp-filter-row">
          <text class="rp-filter-label">日期</text>
          <view class="rp-nav-btn" @click="shift(-1)">上一{{ unitText }}</view>
          <picker
            class="rp-picker"
            mode="date"
            :value="date"
            :end="today"
            style="margin: 0 16rpx"
            @change="onDateChange"
          >
            <view class="rp-picker-value">{{ date }}</view>
            <text class="rp-caret">▾</text>
          </picker>
          <view class="rp-nav-btn" @click="shift(1)">下一{{ unitText }}</view>
        </view>
        <view class="rp-actions">
          <view class="rp-btn primary" @click="load">查询</view>
          <view class="rp-btn" @click="reset">重置</view>
        </view>
      </view>

      <view v-if="loading" class="rp-card rp-loading">加载中…</view>

      <view v-else-if="error" class="rp-card">
        <view class="rp-state">
          <view>报表加载失败，请稍后重试</view>
          <view class="rp-state-btn" @click="load">重试</view>
        </view>
      </view>

      <view v-else-if="!data.hasData" class="rp-card">
        <vba-empty :text="data.emptyReason || '暂无数据'" />
      </view>

      <template v-else>
        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">{{ data.storeName || "门店" }}</text>
            <text class="rp-card-note">{{ data.startDate }} ~ {{ data.endDate }}</text>
          </view>
          <view class="rp-lead">
            本{{ unitText }}累计进入<text class="strong"> {{ fmtNum(data.inflowTotal) }} </text>人次，日均
            <text class="strong"> {{ fmtNum(data.inflowDailyAvg) }} </text>人次；峰值
            <text class="strong"> {{ fmtNum(data.peakVal) }} </text>人次/时<text v-if="data.peakHour">（{{ data.peakHour }}）</text>。
            {{ compareText }}
          </view>
          <view class="rp-lead">
            综合评分
            <text class="rp-tag" :class="scoreTone">{{ data.scoreGrade || "暂无评分" }}</text>
            <text class="rp-score-pct" style="margin-left: 12rpx">{{ fmtNum(data.totalScore) }} 分 · 客流健康 {{ fmtNum(data.flowScore) }} · 告警健康 {{ fmtNum(data.alarmHealthScore) }}</text>
          </view>
          <view class="rp-kpi-grid">
            <view class="rp-kpi">
              <view class="rp-kpi-label">累计进入</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.inflowTotal) }}</text>
                <text class="rp-kpi-unit">人次</text>
              </view>
              <view class="rp-kpi-note">离开 {{ fmtNum(data.outflowTotal) }} 人次</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">日均进入</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.inflowDailyAvg) }}</text>
                <text class="rp-kpi-unit">人次/天</text>
              </view>
              <view class="rp-kpi-note">有效 {{ fmtNum(data.dataDays) }} 天</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">峰值客流</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.peakVal) }}</text>
                <text class="rp-kpi-unit">人次/时</text>
              </view>
              <view class="rp-kpi-note">{{ data.peakHour ? "峰值时刻 " + data.peakHour : "—" }}</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">告警总数</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.alarmTotal) }}</text>
                <text class="rp-kpi-unit">条</text>
              </view>
              <view class="rp-kpi-note">日均 {{ fmtNum(data.alarmPeriodDailyAvg) }} 条 · 排队 {{ fmtNum(data.queueAlarmCount) }} · 区域 {{ fmtNum(data.areaAlarmCount) }}</view>
            </view>
          </view>
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">{{ chartTitle }}</text>
            <text class="rp-card-note">{{ chartNote }}</text>
          </view>
          <report-chart :option="chartOption" :height="460" />
        </view>

        <view v-if="compare" class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">周期比对</text>
            <text class="rp-card-note">{{ compare.startDate }} ~ {{ compare.endDate }}</text>
          </view>
          <scroll-view scroll-x class="rp-table-scroll">
            <view class="rp-table" style="width: 760rpx">
              <view class="rp-tr head">
                <view class="rp-td">对比周期</view>
                <view class="rp-td">进入人次</view>
                <view class="rp-td">客流变化</view>
                <view class="rp-td">告警变化</view>
              </view>
              <view class="rp-tr">
                <view class="rp-td">{{ compareTypeText }}</view>
                <view class="rp-td">{{ fmtNum(compare.inflowTotal) }}</view>
                <view class="rp-td" :class="trendClass(compare.inflowDiff)">{{ fmtDiff(compare.inflowDiff, "人次") }}（{{ fmtPct(compare.inflowPct) }}）</view>
                <view class="rp-td" :class="trendClass(compare.alarmDiff)">{{ fmtDiff(compare.alarmDiff, "条") }}</view>
              </view>
            </view>
          </scroll-view>
          <view v-if="!compare.hasData" class="rp-state" style="padding: 24rpx 0">对照周期暂无数据</view>
        </view>

        <view v-if="period === 'week' && workdayWeekend" class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">工作日 / 周末结构</text>
          </view>
          <view class="rp-kpi-grid">
            <view class="rp-kpi">
              <view class="rp-kpi-label">工作日日均</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(workdayWeekend.workdayDailyAvg) }}</text>
                <text class="rp-kpi-unit">人次/天</text>
              </view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">周末日均</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(workdayWeekend.weekendDailyAvg) }}</text>
                <text class="rp-kpi-unit">人次/天</text>
              </view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">周末较工作日</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value" :class="trendClass(workdayWeekend.diff)">{{ fmtDiff(workdayWeekend.diff) }}</text>
              </view>
              <view class="rp-kpi-note">{{ fmtPct(workdayWeekend.pct) }}</view>
            </view>
          </view>
        </view>

        <view v-if="period === 'month' && segmentRhythm" class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">旬度节奏</text>
          </view>
          <view class="rp-kpi-grid">
            <view class="rp-kpi">
              <view class="rp-kpi-label">上旬日均</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(segmentRhythm.firstDecadeDailyAvg) }}</text>
                <text class="rp-kpi-unit">人次/天</text>
              </view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">下旬日均</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(segmentRhythm.lastDecadeDailyAvg) }}</text>
                <text class="rp-kpi-unit">人次/天</text>
              </view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">节奏变化</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value" :class="trendClass(segmentRhythm.pct)">{{ fmtPct(segmentRhythm.pct) }}</text>
              </view>
              <view class="rp-kpi-note">{{ segmentRhythm.direction || "—" }}</view>
            </view>
          </view>
        </view>

        <view v-if="period === 'year' && quarterList.length" class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">季度对比</text>
          </view>
          <scroll-view scroll-x class="rp-table-scroll">
            <view class="rp-table" style="width: 760rpx">
              <view class="rp-tr head">
                <view class="rp-td">季度</view>
                <view class="rp-td">进入人次</view>
                <view class="rp-td">离开人次</view>
                <view class="rp-td">有效天数</view>
                <view class="rp-td">综合评分</view>
              </view>
              <view v-for="item in quarterList" :key="item.quarter" class="rp-tr">
                <view class="rp-td">{{ item.quarter }}</view>
                <view class="rp-td">{{ fmtNum(item.inflowTotal) }}</view>
                <view class="rp-td">{{ fmtNum(item.outflowTotal) }}</view>
                <view class="rp-td">{{ fmtNum(item.dataDays) }}</view>
                <view class="rp-td">{{ fmtNum(item.totalScore) }}</view>
              </view>
            </view>
          </scroll-view>
        </view>

        <view v-if="detailRows.length" class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">{{ period === "year" ? "月度明细" : "每日明细" }}</text>
          </view>
          <scroll-view scroll-x class="rp-table-scroll">
            <view class="rp-table" style="width: 980rpx">
              <view class="rp-tr head">
                <view class="rp-td">{{ period === "year" ? "月份" : "日期" }}</view>
                <view class="rp-td">进入</view>
                <view class="rp-td">离开</view>
                <view class="rp-td">净客流</view>
                <view class="rp-td">峰值</view>
                <view class="rp-td">告警</view>
                <view class="rp-td">评分</view>
              </view>
              <view v-for="(item, index) in detailRows" :key="index" class="rp-tr">
                <view class="rp-td">{{ labelText(item) }}</view>
                <view class="rp-td">{{ fmtNum(item.inflowTotal) }}</view>
                <view class="rp-td">{{ fmtNum(item.outflowTotal) }}</view>
                <view class="rp-td" :class="trendClass(item.netFlow)">{{ fmtSigned(item.netFlow) }}</view>
                <view class="rp-td">{{ fmtNum(item.peakVal) }}</view>
                <view class="rp-td">{{ fmtNum(item.alarmTotal) }}</view>
                <view class="rp-td">{{ fmtNum(item.totalScore) }}</view>
              </view>
            </view>
          </scroll-view>
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">经营分析</text>
            <text class="rp-card-note">智能解读即将上线</text>
          </view>
          <report-analysis :list="data.analysis" />
        </view>
      </template>
    </view>
  </view>
</template>

<script>
import { getReportPeriod } from "@/api/report";
import {
  PERIOD_LABEL,
  fmtNum,
  fmtPct,
  fmtSigned,
  fmtDiff,
  formatDate,
  shiftDate,
  hourLabels,
  scoreTagClass,
  trendClass,
} from "../utils";
import ReportStorePicker from "../components/report-store-picker.vue";
import ReportChart from "../components/report-chart.vue";
import ReportAnalysis from "../components/report-analysis.vue";

const UNIT_TEXT = { day: "日", week: "周", month: "月", year: "年" };

export default {
  name: "ReportPeriod",
  components: {
    ReportStorePicker,
    ReportChart,
    ReportAnalysis,
  },
  data() {
    return {
      storeId: "",
      date: formatDate(new Date()),
      period: "day",
      loading: false,
      error: false,
      data: {},
      periodOptions: [
        { value: "day", label: "日" },
        { value: "week", label: "周" },
        { value: "month", label: "月" },
        { value: "year", label: "年" },
      ],
    };
  },
  onLoad(options) {
    if (options && PERIOD_LABEL[options.period]) {
      this.period = options.period;
    }
  },
  computed: {
    today() {
      return formatDate(new Date());
    },
    navTitle() {
      return `经营报表 · ${PERIOD_LABEL[this.period]}`;
    },
    unitText() {
      return UNIT_TEXT[this.period];
    },
    compare() {
      return this.data.compare || null;
    },
    compareTypeText() {
      const map = {
        day: "较昨日",
        week: "较上周",
        month: "较上月",
        year: "较上年同期",
        yoy: "较上年同期",
      };
      return map[(this.compare && this.compare.type) || this.period] || "对比周期";
    },
    compareText() {
      if (!this.compare || !this.compare.hasData) return "对照周期数据不足，暂不做同比说明。";
      return `${this.compareTypeText}进入 ${fmtNum(this.compare.inflowTotal)} 人次（${fmtDiff(
        this.compare.inflowDiff,
        "人次"
      )}，${fmtPct(this.compare.inflowPct)}）。`;
    },
    scoreTone() {
      return scoreTagClass(this.data.scoreGrade);
    },
    chartTitle() {
      if (this.period === "day") return "分时客流趋势";
      if (this.period === "year") return "月度客流趋势";
      return "每日客流趋势";
    },
    chartNote() {
      if (this.period === "day") return "按小时进入 / 离开人次";
      if (this.period === "year") return "按月进入人次与告警数";
      return "按日进入人次与告警数";
    },
    workdayWeekend() {
      return this.data.workdayWeekend || null;
    },
    segmentRhythm() {
      return this.data.segmentRhythm || null;
    },
    quarterList() {
      return this.data.quarterCompare || [];
    },
    detailRows() {
      if (this.period === "year") {
        return (this.data.monthlySeries || []).map((item) => ({
          label: `${item.month}月`,
          weekday: "",
          inflowTotal: item.inflowTotal,
          outflowTotal: item.outflowTotal,
          netFlow:
            item.inflowTotal === null || item.outflowTotal === null
              ? null
              : item.inflowTotal - item.outflowTotal,
          peakVal: item.peakVal,
          alarmTotal: item.alarmTotal,
          totalScore: item.totalScore,
        }));
      }
      return (this.data.dailySeries || []).map((item) => ({
        label: item.date,
        weekday: item.weekday,
        inflowTotal: item.inflowTotal,
        outflowTotal: item.outflowTotal,
        netFlow: item.netFlow,
        peakVal: item.peakVal,
        alarmTotal: item.alarmTotal,
        totalScore: item.totalScore,
      }));
    },
    chartOption() {
      const axisColor = "#8a9099";
      const splitColor = "#f0f2f5";
      if (this.period === "day") {
        return {
          grid: { left: 10, right: 16, top: 44, bottom: 10, containLabel: true },
          tooltip: { trigger: "axis" },
          legend: { data: ["进入", "离开"], right: 0, top: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: axisColor, fontSize: 11 } },
          xAxis: {
            type: "category",
            data: hourLabels(),
            axisLine: { lineStyle: { color: "#e7eaef" } },
            axisTick: { show: false },
            axisLabel: { color: axisColor, interval: 2, fontSize: 10 },
          },
          yAxis: {
            type: "value",
            splitLine: { lineStyle: { color: splitColor } },
            axisLabel: { color: axisColor, fontSize: 10 },
          },
          series: [
            {
              name: "进入",
              type: "line",
              smooth: true,
              symbol: "none",
              connectNulls: true,
              lineStyle: { width: 2, color: "#4c72f7" },
              itemStyle: { color: "#4c72f7" },
              areaStyle: { color: "rgba(76,114,247,0.08)" },
              data: this.data.hourlyInflow || [],
            },
            {
              name: "离开",
              type: "line",
              smooth: true,
              symbol: "none",
              connectNulls: true,
              lineStyle: { width: 2, color: "#0e9c8a" },
              itemStyle: { color: "#0e9c8a" },
              data: this.data.hourlyOutflow || [],
            },
          ],
        };
      }

      if (this.period === "year") {
        const rows = this.data.monthlySeries || [];
        return {
          grid: { left: 10, right: 16, top: 48, bottom: 10, containLabel: true },
          tooltip: { trigger: "axis" },
          legend: { data: ["进入", "告警"], right: 0, top: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: axisColor, fontSize: 11 } },
          xAxis: {
            type: "category",
            data: rows.map((item) => `${item.month}月`),
            axisLine: { lineStyle: { color: "#e7eaef" } },
            axisTick: { show: false },
            axisLabel: { color: axisColor, fontSize: 10 },
          },
          yAxis: [
            {
              type: "value",
              splitLine: { lineStyle: { color: splitColor } },
              axisLabel: { color: axisColor, fontSize: 10 },
            },
            {
              type: "value",
              splitLine: { show: false },
              axisLabel: { color: axisColor, fontSize: 10 },
            },
          ],
          series: [
            {
              name: "进入",
              type: "bar",
              barMaxWidth: 16,
              itemStyle: { color: "#4c72f7", borderRadius: [4, 4, 0, 0] },
              data: rows.map((item) => item.inflowTotal),
            },
            {
              name: "告警",
              type: "line",
              yAxisIndex: 1,
              smooth: true,
              symbol: "circle",
              symbolSize: 4,
              connectNulls: true,
              lineStyle: { width: 2, color: "#f59e0b" },
              itemStyle: { color: "#f59e0b" },
              data: rows.map((item) => item.alarmTotal),
            },
          ],
        };
      }

      const rows = this.data.dailySeries || [];
      return {
        grid: { left: 10, right: 16, top: 48, bottom: 10, containLabel: true },
        tooltip: { trigger: "axis" },
        legend: { data: ["进入", "告警"], right: 0, top: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: axisColor, fontSize: 11 } },
        xAxis: {
          type: "category",
          data: rows.map((item) => (this.period === "week" ? item.weekday : item.date)),
          axisLine: { lineStyle: { color: "#e7eaef" } },
          axisTick: { show: false },
          axisLabel: { color: axisColor, interval: this.period === "week" ? 0 : "auto", fontSize: 10 },
        },
        yAxis: [
          {
            type: "value",
            splitLine: { lineStyle: { color: splitColor } },
            axisLabel: { color: axisColor, fontSize: 10 },
          },
          {
            type: "value",
            splitLine: { show: false },
            axisLabel: { color: axisColor, fontSize: 10 },
          },
        ],
        series: [
          {
            name: "进入",
            type: "bar",
            barMaxWidth: 18,
            itemStyle: { color: "#4c72f7", borderRadius: [4, 4, 0, 0] },
            data: rows.map((item) => item.inflowTotal),
          },
          {
            name: "告警",
            type: "line",
            yAxisIndex: 1,
            smooth: true,
            symbol: "circle",
            symbolSize: 4,
            connectNulls: true,
            lineStyle: { width: 2, color: "#f59e0b" },
            itemStyle: { color: "#f59e0b" },
            data: rows.map((item) => item.alarmTotal),
          },
        ],
      };
    },
  },
  watch: {
    storeId() {
      this.load();
    },
  },
  methods: {
    fmtNum,
    fmtSigned,
    fmtPct,
    fmtDiff,
    trendClass,
    labelText(item) {
      return item.weekday ? `${item.label} ${item.weekday}` : item.label;
    },
    onDateChange(event) {
      this.date = event.detail.value;
      this.load();
    },
    shift(step) {
      this.date = shiftDate(this.date, this.period, step);
      this.load();
    },
    switchPeriod(period) {
      if (period === this.period) return;
      this.period = period;
      this.load();
    },
    reset() {
      this.period = "day";
      this.date = formatDate(new Date());
      this.load();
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

<style scoped lang="scss">
@import "../report.scss";

.rp-picker {
  flex: 1;
}
</style>
