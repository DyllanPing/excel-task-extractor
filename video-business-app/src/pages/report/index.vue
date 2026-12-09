<template>
  <view class="report-page">
    <vba-navbar text="经营报表" />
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

      <view v-else-if="!data.hasData" class="rp-card">
        <vba-empty :text="data.emptyReason || '暂无数据'" />
      </view>

      <template v-else>
        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">{{ data.storeName || "门店" }}</text>
            <text class="rp-card-note">{{ data.date }} {{ data.weekday }}{{ data.isHoliday ? " · 节假日" : "" }}</text>
          </view>
          <view class="rp-score-wrap">
            <view>
              <view class="rp-score-num">{{ fmtNum(data.totalScore) }}<text class="rp-score-unit">分</text></view>
              <view class="rp-score-grade">
                <text class="rp-tag" :class="scoreTone">{{ data.scoreGrade || "暂无评分" }}</text>
              </view>
              <view class="rp-score-pct">客流健康 60% · 告警健康 40%</view>
            </view>
            <view class="rp-score-bars">
              <view class="rp-bar-row">
                <view class="rp-bar-label">
                  <text>客流健康</text>
                  <text>{{ fmtNum(data.flowScore) }} / 100</text>
                </view>
                <view class="rp-bar">
                  <view class="rp-bar-inner blue" :style="{ width: safePercent(data.flowScore) + '%' }" />
                </view>
              </view>
              <view class="rp-bar-row">
                <view class="rp-bar-label">
                  <text>告警健康</text>
                  <text>{{ fmtNum(data.alarmHealthScore) }} / 100</text>
                </view>
                <view class="rp-bar">
                  <view class="rp-bar-inner teal" :style="{ width: safePercent(data.alarmHealthScore) + '%' }" />
                </view>
              </view>
            </view>
          </view>
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">今日核心指标</text>
          </view>
          <view class="rp-kpi-grid">
            <view class="rp-kpi">
              <view class="rp-kpi-label">今日进入</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.todayInflow) }}</text>
                <text class="rp-kpi-unit">人次</text>
              </view>
              <view class="rp-kpi-note">{{ inflowNote }}</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">今日净客流</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtSigned(data.netFlow) }}</text>
                <text class="rp-kpi-unit">人次</text>
              </view>
              <view class="rp-kpi-note">进入 {{ fmtNum(data.todayInflow) }} · 离开 {{ fmtNum(data.todayOutflow) }}</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">今日峰值</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.peakVal) }}</text>
                <text class="rp-kpi-unit">人次/时</text>
              </view>
              <view class="rp-kpi-note">{{ peakNote }}</view>
            </view>
            <view class="rp-kpi">
              <view class="rp-kpi-label">今日告警</view>
              <view class="rp-kpi-value-row">
                <text class="rp-kpi-value">{{ fmtNum(data.todayAlarmTotal) }}</text>
                <text class="rp-kpi-unit">条</text>
              </view>
              <view class="rp-kpi-note">排队 {{ fmtNum(data.queueAlarmCount) }} · 区域 {{ fmtNum(data.areaAlarmCount) }}</view>
            </view>
          </view>
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">实时动态</text>
            <text class="rp-card-note">按小时更新</text>
          </view>
          <scroll-view v-if="dynamics.length" scroll-x class="rp-table-scroll">
            <view class="rp-table">
              <view class="rp-tr head">
                <view class="rp-td">时间</view>
                <view class="rp-td">进入</view>
                <view class="rp-td">离开</view>
                <view class="rp-td">净客流</view>
              </view>
              <view v-for="item in dynamics" :key="item.time" class="rp-tr">
                <view class="rp-td">{{ item.time }}</view>
                <view class="rp-td">{{ fmtNum(item.inflow) }}</view>
                <view class="rp-td">{{ fmtNum(item.outflow) }}</view>
                <view class="rp-td" :class="trendClass(item.netFlow)">{{ fmtSigned(item.netFlow) }}</view>
              </view>
            </view>
          </scroll-view>
          <view v-else class="rp-state">今日暂无实时数据</view>
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">更多报表</text>
            <text class="rp-card-note">点击进入</text>
          </view>
          <view class="rp-entry-grid">
            <view
              v-for="item in entries"
              :key="item.path"
              class="rp-entry"
              @click="go(item.path)"
            >
              <view class="rp-entry-icon">{{ item.icon }}</view>
              <view>
                <view class="rp-entry-name">{{ item.name }}</view>
                <view class="rp-entry-sub">{{ item.sub }}</view>
              </view>
            </view>
          </view>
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
import { getReportOverview } from "@/api/report";
import {
  fmtNum,
  fmtSigned,
  fmtPct,
  fmtDiff,
  formatDate,
  scoreTagClass,
  trendClass,
} from "./utils";
import ReportStorePicker from "./components/report-store-picker.vue";
import ReportAnalysis from "./components/report-analysis.vue";

export default {
  name: "ReportOverview",
  components: {
    ReportStorePicker,
    ReportAnalysis,
  },
  data() {
    return {
      storeId: "",
      date: formatDate(new Date()),
      loading: false,
      error: false,
      data: {},
      entries: [
        { name: "日报表", sub: "按小时查看", icon: "日", path: "/pages/report/period/index?period=day" },
        { name: "周报表", sub: "工作日 / 周末", icon: "周", path: "/pages/report/period/index?period=week" },
        { name: "月报表", sub: "分时节奏", icon: "月", path: "/pages/report/period/index?period=month" },
        { name: "年报表", sub: "季度对比", icon: "年", path: "/pages/report/period/index?period=year" },
        { name: "店铺对比", sub: "A / B 门店", icon: "店", path: "/pages/report/store-compare/index" },
        { name: "区域对比", sub: "规划中", icon: "区", path: "/pages/report/area-compare/index" },
        { name: "节假日", sub: "节假日 vs 工作日", icon: "节", path: "/pages/report/holiday/index" },
      ],
    };
  },
  computed: {
    today() {
      return formatDate(new Date());
    },
    dynamics() {
      return (this.data && this.data.realtimeDynamics) || [];
    },
    inflowNote() {
      const diff = fmtDiff(this.data.compareInflowDiff, "人次");
      const pct = fmtPct(this.data.compareInflowPct);
      if (diff === "—" && pct === "—") return "昨日数据不足";
      return `较昨日 ${diff}（${pct}）`;
    },
    peakNote() {
      if (!this.data.peakHour) return `近30日均值 ${fmtNum(this.data.ref30)}`;
      return `峰值时刻 ${this.data.peakHour} · 近30日均值 ${fmtNum(this.data.ref30)}`;
    },
    scoreTone() {
      return scoreTagClass(this.data.scoreGrade);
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
    trendClass,
    safePercent(value) {
      const num = Number(value);
      if (!isFinite(num)) return 0;
      return Math.max(0, Math.min(100, num));
    },
    onDateChange(event) {
      this.date = event.detail.value;
      this.load();
    },
    go(path) {
      this.$tab.navigateTo(path);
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

<style scoped lang="scss">
@import "./report.scss";
</style>
