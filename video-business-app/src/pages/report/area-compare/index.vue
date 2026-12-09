<template>
  <view class="report-page">
    <vba-navbar text="经营报表 · 区域对比" />
    <view class="report-body">
      <view class="rp-card">
        <view class="rp-filter-row">
          <text class="rp-filter-label">门店</text>
          <report-store-picker v-model="storeId" />
        </view>
        <view class="rp-filter-row">
          <text class="rp-filter-label">日期</text>
          <picker
            class="rp-picker"
            mode="date"
            :value="date"
            :end="today"
            @change="onDateChange"
          >
            <view class="rp-picker-value">{{ date }}</view>
            <text class="rp-caret">▾</text>
          </picker>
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

      <template v-else>
        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">区域对比 · 即将上线</text>
            <text class="rp-card-note">{{ data.storeName || "" }}</text>
          </view>
          <view class="rp-lead">
            区域对比需要区域级客流与告警数据沉淀，本期暂不提供区域维度汇总。后续将基于门店入口数据，按区域维度输出客流与告警对比。
          </view>
          <view v-if="dependencies.length" class="rp-deps">
            <text v-for="item in dependencies" :key="item" class="rp-dep">{{ item }}</text>
          </view>
        </view>

        <view v-if="!data.hasData" class="rp-card">
          <vba-empty :text="data.emptyReason || '当日暂无入口分时数据'" />
        </view>

        <template v-else>
          <view class="rp-card">
            <view class="rp-card-head">
              <view class="rp-card-bar" />
              <text class="rp-card-title">门店入口分时参考</text>
              <text class="rp-card-note">{{ data.date }}</text>
            </view>
            <report-chart :option="chartOption" :height="440" />
          </view>
        </template>

        <view v-if="analysis.length" class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">经营分析</text>
            <text class="rp-card-note">智能解读即将上线</text>
          </view>
          <report-analysis :list="analysis" />
        </view>
      </template>
    </view>
  </view>
</template>

<script>
import { getReportAreaCompare } from "@/api/report";
import { formatDate, hourLabels } from "../utils";
import ReportStorePicker from "../components/report-store-picker.vue";
import ReportChart from "../components/report-chart.vue";
import ReportAnalysis from "../components/report-analysis.vue";

export default {
  name: "ReportAreaCompare",
  components: {
    ReportStorePicker,
    ReportChart,
    ReportAnalysis,
  },
  data() {
    return {
      storeId: "",
      date: formatDate(new Date()),
      loading: false,
      error: false,
      data: {},
    };
  },
  computed: {
    today() {
      return formatDate(new Date());
    },
    dependencies() {
      return (this.data && this.data.dependencies) || [];
    },
    analysis() {
      return (this.data && this.data.analysis) || [];
    },
    chartOption() {
      const axisColor = "#8a9099";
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
          splitLine: { lineStyle: { color: "#f0f2f5" } },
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
            data: this.data.entryHourlyInflow || [],
          },
          {
            name: "离开",
            type: "line",
            smooth: true,
            symbol: "none",
            connectNulls: true,
            lineStyle: { width: 2, color: "#0e9c8a" },
            itemStyle: { color: "#0e9c8a" },
            data: this.data.entryHourlyOutflow || [],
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
    onDateChange(event) {
      this.date = event.detail.value;
      this.load();
    },
    load() {
      if (!this.storeId) return;
      this.loading = true;
      this.error = false;
      getReportAreaCompare({ storeId: this.storeId, date: this.date })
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
