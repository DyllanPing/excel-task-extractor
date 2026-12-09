<template>
  <view class="report-page">
    <vba-navbar text="经营报表 · 节假日" />
    <view class="report-body">
      <view class="rp-card">
        <view class="rp-filter-row">
          <text class="rp-filter-label">门店</text>
          <report-store-picker v-model="storeId" />
        </view>
        <view class="rp-filter-row">
          <text class="rp-filter-label">年份</text>
          <view class="rp-seg">
            <view
              v-for="item in yearOptions"
              :key="item"
              class="rp-seg-item"
              :class="{ on: year === item }"
              @click="switchYear(item)"
            >{{ item }}年</view>
          </view>
        </view>
        <view class="rp-filter-row">
          <text class="rp-filter-label">口径</text>
          <view class="rp-seg">
            <view class="rp-seg-item" :class="{ on: view === 'holiday' }" @click="switchView('holiday')">节假日</view>
            <view class="rp-seg-item" :class="{ on: view === 'workday' }" @click="switchView('workday')">工作日</view>
          </view>
        </view>
        <view class="rp-actions">
          <view class="rp-btn primary" @click="load">查询</view>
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
            <text class="rp-card-title">{{ data.storeName || "门店" }} · {{ data.year }}年</text>
            <text class="rp-card-note">{{ view === "holiday" ? "节假日" : "工作日" }}口径</text>
          </view>
          <view class="rp-lead">
            节假日共<text class="strong"> {{ fmtNum(data.holidayDays) }} </text>天，日均进入
            <text class="strong"> {{ fmtNum(data.holidayDailyAvgInflow) }} </text>人次；工作日共
            <text class="strong"> {{ fmtNum(data.workDays) }} </text>天，日均进入
            <text class="strong"> {{ fmtNum(data.workdayDailyAvgInflow) }} </text>人次，差异
            <text class="strong"> {{ fmtPct(data.diffRate) }}</text>。
          </view>
          <view class="rp-kpi-grid">
            <view class="rp-kpi">
              <view class="rp-kpi-label">节假日日均</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.holidayDailyAvgInflow) }}</text>
                <text class="rp-kpi-unit">人次/天</text>
              </view>
              <view class="rp-kpi-note">{{ fmtNum(data.holidayDays) }} 天</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">工作日日均</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.workdayDailyAvgInflow) }}</text>
                <text class="rp-kpi-unit">人次/天</text>
              </view>
              <view class="rp-kpi-note">{{ fmtNum(data.workDays) }} 天</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">节假日峰值</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.holidayPeakVal) }}</text>
                <text class="rp-kpi-unit">人次/时</text>
              </view>
              <view class="rp-kpi-note">{{ data.holidayPeakHour || "—" }}</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">节假日告警</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.holidayAlarmTotal) }}</text>
                <text class="rp-kpi-unit">条</text>
              </view>
              <view class="rp-kpi-note">节假日日均 {{ fmtNum(data.holidayAlarmDailyAvg) }} · 工作日日均 {{ fmtNum(data.workdayAlarmDailyAvg) }}</view>
            </view>
          </view>
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">分时客流对比</text>
            <text class="rp-card-note">节假日 vs 工作日</text>
          </view>
          <report-chart :option="chartOption" :height="460" />
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">节假日明细</text>
            <text class="rp-card-note">较上年同节日日均 {{ fmtPct(data.compareYoY) }}</text>
          </view>
          <scroll-view v-if="festivals.length" scroll-x class="rp-table-scroll">
            <view class="rp-table" style="width: 980rpx">
              <view class="rp-tr head">
                <view class="rp-td">节日</view>
                <view class="rp-td">日期</view>
                <view class="rp-td">天数</view>
                <view class="rp-td">进入</view>
                <view class="rp-td">日均</view>
                <view class="rp-td">告警</view>
                <view class="rp-td">同比</view>
              </view>
              <view v-for="item in festivals" :key="item.name" class="rp-tr">
                <view class="rp-td">{{ item.name }}</view>
                <view class="rp-td">{{ dateRange(item) }}</view>
                <view class="rp-td">{{ fmtNum(item.days) }}</view>
                <view class="rp-td">{{ fmtNum(item.inflowTotal) }}</view>
                <view class="rp-td">{{ fmtNum(item.dailyAvgInflow) }}</view>
                <view class="rp-td">{{ fmtNum(item.alarmTotal) }}</view>
                <view class="rp-td" :class="trendClass(item.yoyPct)">{{ fmtPct(item.yoyPct) }}</view>
              </view>
            </view>
          </scroll-view>
          <view v-else class="rp-state">所选年份暂无节假日数据</view>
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
import { getReportHoliday } from "@/api/report";
import {
  fmtNum,
  fmtPct,
  hourLabels,
  trendClass,
} from "../utils";
import ReportStorePicker from "../components/report-store-picker.vue";
import ReportChart from "../components/report-chart.vue";
import ReportAnalysis from "../components/report-analysis.vue";

export default {
  name: "ReportHoliday",
  components: {
    ReportStorePicker,
    ReportChart,
    ReportAnalysis,
  },
  data() {
    const currentYear = new Date().getFullYear();
    return {
      storeId: "",
      year: currentYear,
      view: "holiday",
      yearOptions: [currentYear, currentYear - 1, currentYear - 2],
      loading: false,
      error: false,
      data: {},
    };
  },
  computed: {
    festivals() {
      return (this.data && this.data.festivals) || [];
    },
    chartOption() {
      const axisColor = "#8a9099";
      return {
        grid: { left: 10, right: 16, top: 44, bottom: 10, containLabel: true },
        tooltip: { trigger: "axis" },
        legend: { data: ["节假日", "工作日"], right: 0, top: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: axisColor, fontSize: 11 } },
        xAxis: {
          type: "category",
          data: hourLabels(),
          axisLine: { lineStyle: { color: "#e7eaef" } },
          axisTick: { show: false },
          axisLabel: { color: axisColor, interval: 2, fontSize: 10 },
        },
        yAxis: {
          type: "value",
          splitLine: { lineStyle: { color: "#f0f2f5" } },
          axisLabel: { color: axisColor, fontSize: 10 },
        },
        series: [
          {
            name: "节假日",
            type: "line",
            smooth: true,
            symbol: "none",
            connectNulls: true,
            lineStyle: { width: 2, color: "#f59e0b" },
            itemStyle: { color: "#f59e0b" },
            areaStyle: { color: "rgba(245,158,11,0.08)" },
            data: this.data.holidayHourlyInflow || [],
          },
          {
            name: "工作日",
            type: "line",
            smooth: true,
            symbol: "none",
            connectNulls: true,
            lineStyle: { width: 2, color: "#4c72f7" },
            itemStyle: { color: "#4c72f7" },
            data: this.data.workdayHourlyInflow || [],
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
    fmtPct,
    trendClass,
    dateRange(item) {
      if (!item.startDate) return "—";
      if (!item.endDate || item.endDate === item.startDate) return item.startDate;
      return `${item.startDate} ~ ${item.endDate}`;
    },
    switchYear(year) {
      if (year === this.year) return;
      this.year = year;
      this.load();
    },
    switchView(view) {
      if (view === this.view) return;
      this.view = view;
      this.load();
    },
    load() {
      if (!this.storeId) return;
      this.loading = true;
      this.error = false;
      getReportHoliday({ storeId: this.storeId, year: this.year, view: this.view })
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
</style>
