<template>
  <view class="report-page">
    <vba-navbar text="经营报表 · 店铺对比" />
    <view class="report-body">
      <view class="rp-card">
        <view class="rp-filter-row">
          <text class="rp-filter-label">门店 A</text>
          <picker
            class="rp-picker"
            mode="selector"
            :range="storeNames"
            :value="storeAIndex"
            :disabled="!stores.length"
            @change="onStoreAChange"
          >
            <view class="rp-picker-value">{{ storeAName }}</view>
            <text class="rp-caret">▾</text>
          </picker>
        </view>
        <view class="rp-filter-row">
          <text class="rp-filter-label">门店 B</text>
          <picker
            class="rp-picker"
            mode="selector"
            :range="storeNames"
            :value="storeBIndex"
            :disabled="!stores.length"
            @change="onStoreBChange"
          >
            <view class="rp-picker-value">{{ storeBName }}</view>
            <text class="rp-caret">▾</text>
          </picker>
        </view>
        <view class="rp-filter-row">
          <text class="rp-filter-label">区间</text>
          <view class="rp-seg">
            <view class="rp-seg-item" :class="{ on: range === '31d' }" @click="switchRange('31d')">近31天</view>
            <view class="rp-seg-item" :class="{ on: range === 'month' }" @click="switchRange('month')">本月</view>
          </view>
        </view>
        <view class="rp-filter-row">
          <text class="rp-filter-label">结束日期</text>
          <picker
            class="rp-picker"
            mode="date"
            :value="endDate"
            :end="today"
            @change="onEndDateChange"
          >
            <view class="rp-picker-value">{{ endDate }}</view>
            <text class="rp-caret">▾</text>
          </picker>
        </view>
        <view class="rp-actions">
          <view class="rp-btn primary" @click="load">查询</view>
          <view class="rp-btn" @click="reset">重置</view>
        </view>
        <view v-if="startDate" class="rp-range">{{ startDate }} ~ {{ endDate }}</view>
      </view>

      <view v-if="loading" class="rp-card rp-loading">加载中…</view>

      <view v-else-if="error" class="rp-card">
        <view class="rp-state">
          <view>报表加载失败，请稍后重试</view>
          <view class="rp-state-btn" @click="load">重试</view>
        </view>
      </view>

      <view v-else-if="forbidden" class="rp-card">
        <view class="rp-state">{{ data.emptyReason || "无权限查看所选门店的对比数据" }}</view>
      </view>

      <view v-else-if="sameStore" class="rp-card">
        <view class="rp-state">请选择两家不同的门店进行对比</view>
      </view>

      <view v-else-if="!storeA || !storeB" class="rp-card">
        <view class="rp-state">至少需要两家门店才能进行对比</view>
      </view>

      <view v-else-if="!storeA.hasData && !storeB.hasData" class="rp-card">
        <vba-empty :text="data.emptyReason || '所选区间内两家门店均暂无数据'" />
      </view>

      <template v-else>
        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">门店概览</text>
            <text class="rp-card-note">{{ data.startDate }} ~ {{ data.endDate }} · {{ fmtNum(data.days) }} 天</text>
          </view>
          <view class="rp-compare-stores">
            <view v-for="item in storeCards" :key="item.key" class="rp-compare-store">
              <view class="rp-cs-name">{{ item.data.storeName || "门店" + item.key }}</view>
              <view class="rp-cs-score">
                {{ fmtNum(item.data.totalScore) }}<text class="unit">分</text>
                <text class="rp-tag" :class="scoreTone(item.data.scoreGrade)">{{ item.data.scoreGrade || "暂无评分" }}</text>
              </view>
              <view class="rp-cs-metrics">
                <view class="row"><text>进入</text><text class="v">{{ fmtNum(item.data.inflowTotal) }}</text></view>
                <view class="row"><text>峰值</text><text class="v">{{ fmtNum(item.data.peakVal) }}</text></view>
                <view class="row"><text>告警</text><text class="v">{{ fmtNum(item.data.alarmTotal) }}</text></view>
                <view class="row"><text>较上年</text><text class="v" :class="trendClass(item.data.yoyPct)">{{ fmtPct(item.data.yoyPct) }}</text></view>
              </view>
              <view v-if="!item.data.hasData" class="rp-cs-empty">该门店区间内暂无数据</view>
            </view>
          </view>
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">指标对比</text>
          </view>
          <report-chart :option="chartOption" :height="chartHeight" />
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">明细对照</text>
          </view>
          <scroll-view scroll-x class="rp-table-scroll">
            <view class="rp-table" style="width: 900rpx">
              <view class="rp-tr head">
                <view class="rp-td">指标</view>
                <view class="rp-td">{{ storeA.storeName }}</view>
                <view class="rp-td">{{ storeB.storeName }}</view>
                <view class="rp-td">差值（A - B）</view>
                <view class="rp-td">占优</view>
              </view>
              <view v-for="row in rows" :key="row.name" class="rp-tr">
                <view class="rp-td">{{ row.name }}</view>
                <view class="rp-td">{{ fmtNum(valueA(row)) }} {{ row.unit }}</view>
                <view class="rp-td">{{ fmtNum(valueB(row)) }} {{ row.unit }}</view>
                <view class="rp-td" :class="diffClass(row)">{{ fmtDiff(rowDiff(row), row.unit) }}</view>
                <view class="rp-td">
                  <text v-if="betterOf(row)" class="rp-tag" :class="betterOf(row) === 'A' ? 'teal' : 'blue'">
                    {{ betterOf(row) === "A" ? storeA.storeName : storeB.storeName }}
                  </text>
                  <text v-else class="flat">持平</text>
                </view>
              </view>
            </view>
          </scroll-view>
        </view>

        <view class="rp-card">
          <view class="rp-card-head">
            <view class="rp-card-bar" />
            <text class="rp-card-title">对比分析</text>
            <text class="rp-card-note">智能解读即将上线</text>
          </view>
          <report-analysis :list="data.analysis" />
        </view>
      </template>
    </view>
  </view>
</template>

<script>
import { getReportStoreCompare } from "@/api/report";
import { getStoreList } from "@/api/patrol";
import {
  fmtNum,
  fmtPct,
  fmtDiff,
  formatDate,
  scoreTagClass,
  trendClass,
} from "../utils";
import ReportChart from "../components/report-chart.vue";
import ReportAnalysis from "../components/report-analysis.vue";

export default {
  name: "ReportStoreCompare",
  components: {
    ReportChart,
    ReportAnalysis,
  },
  data() {
    return {
      stores: [],
      storeAId: "",
      storeBId: "",
      range: "31d",
      endDate: formatDate(new Date()),
      loading: false,
      error: false,
      data: {},
    };
  },
  onLoad() {
    this.fetchStores();
  },
  computed: {
    today() {
      return formatDate(new Date());
    },
    storeNames() {
      return this.stores.map((item) => item.name);
    },
    storeAIndex() {
      const index = this.stores.findIndex((item) => String(item.id) === String(this.storeAId));
      return index >= 0 ? index : 0;
    },
    storeBIndex() {
      const index = this.stores.findIndex((item) => String(item.id) === String(this.storeBId));
      return index >= 0 ? index : 0;
    },
    storeAName() {
      return this.stores[this.storeAIndex] ? this.stores[this.storeAIndex].name : "暂无门店";
    },
    storeBName() {
      return this.stores[this.storeBIndex] ? this.stores[this.storeBIndex].name : "暂无门店";
    },
    storeA() {
      return this.data.storeA || null;
    },
    storeB() {
      return this.data.storeB || null;
    },
    forbidden() {
      return !!this.data.forbidden;
    },
    sameStore() {
      return !!this.storeAId && String(this.storeAId) === String(this.storeBId);
    },
    rows() {
      return (this.data && this.data.rows) || [];
    },
    storeCards() {
      return [
        { key: "A", data: this.storeA || {} },
        { key: "B", data: this.storeB || {} },
      ];
    },
    startDate() {
      if (this.data.startDate) return this.data.startDate;
      return this.calcStartDate();
    },
    chartHeight() {
      return Math.max(440, this.rows.length * 70 + 140);
    },
    chartOption() {
      const axisColor = "#8a9099";
      const names = this.rows.map((item) => item.name);
      return {
        grid: { left: 10, right: 16, top: 44, bottom: 10, containLabel: true },
        tooltip: { trigger: "axis", axisPointer: { type: "shadow" } },
        legend: { right: 0, top: 0, itemWidth: 12, itemHeight: 8, textStyle: { color: axisColor, fontSize: 11 } },
        xAxis: {
          type: "value",
          splitLine: { lineStyle: { color: "#f0f2f5" } },
          axisLabel: { color: axisColor, fontSize: 10 },
        },
        yAxis: {
          type: "category",
          data: names,
          axisLine: { lineStyle: { color: "#e7eaef" } },
          axisTick: { show: false },
          axisLabel: { color: axisColor, fontSize: 10 },
        },
        series: [
          {
            name: (this.storeA && this.storeA.storeName) || "门店 A",
            type: "bar",
            barMaxWidth: 12,
            itemStyle: { color: "#4c72f7", borderRadius: [0, 4, 4, 0] },
            data: this.rows.map((item) => this.valueA(item)),
          },
          {
            name: (this.storeB && this.storeB.storeName) || "门店 B",
            type: "bar",
            barMaxWidth: 12,
            itemStyle: { color: "#0e9c8a", borderRadius: [0, 4, 4, 0] },
            data: this.rows.map((item) => this.valueB(item)),
          },
        ],
      };
    },
  },
  methods: {
    fmtNum,
    fmtPct,
    fmtDiff,
    trendClass,
    scoreTone(grade) {
      return scoreTagClass(grade);
    },
    fetchStores() {
      getStoreList()
        .then((res) => {
          const list = Array.isArray(res && res.data) ? res.data : [];
          this.stores = list.map((item) => ({
            id: String(item.id || item.storeId || ""),
            name: item.name || item.storeName || "未命名门店",
          }));
          if (this.stores[0]) this.storeAId = this.stores[0].id;
          if (this.stores[1]) this.storeBId = this.stores[1].id;
          this.load();
        })
        .catch(() => {
          this.stores = [];
          this.error = true;
        });
    },
    calcStartDate() {
      const date = new Date(this.endDate);
      if (this.range === "month") {
        return formatDate(new Date(date.getFullYear(), date.getMonth(), 1));
      }
      date.setDate(date.getDate() - 30);
      return formatDate(date);
    },
    onStoreAChange(event) {
      const store = this.stores[Number(event.detail.value)];
      if (!store) return;
      this.storeAId = store.id;
      this.load();
    },
    onStoreBChange(event) {
      const store = this.stores[Number(event.detail.value)];
      if (!store) return;
      this.storeBId = store.id;
      this.load();
    },
    onEndDateChange(event) {
      this.endDate = event.detail.value;
      this.load();
    },
    switchRange(range) {
      if (range === this.range) return;
      this.range = range;
      this.load();
    },
    reset() {
      this.range = "31d";
      this.endDate = formatDate(new Date());
      if (this.stores[0]) this.storeAId = this.stores[0].id;
      if (this.stores[1]) this.storeBId = this.stores[1].id;
      this.load();
    },
    valueA(row) {
      if (row.aValue !== undefined) return row.aValue;
      return row.avalue;
    },
    valueB(row) {
      if (row.bValue !== undefined) return row.bValue;
      return row.bvalue;
    },
    rowDiff(row) {
      const aValue = this.valueA(row);
      const bValue = this.valueB(row);
      if (aValue === null || aValue === undefined) return null;
      if (bValue === null || bValue === undefined) return null;
      return aValue - bValue;
    },
    diffClass(row) {
      if (row.better !== "high" && row.better !== "low") return "";
      const diff = this.rowDiff(row);
      if (diff === null || diff === 0) return "flat";
      const isBetter = row.better === "high" ? diff > 0 : diff < 0;
      return isBetter ? "up" : "down";
    },
    betterOf(row) {
      const diff = this.rowDiff(row);
      if (diff === null || diff === 0) return "";
      if (row.better !== "high" && row.better !== "low") return "";
      const aBetter = row.better === "high" ? diff > 0 : diff < 0;
      return aBetter ? "A" : "B";
    },
    load() {
      if (!this.storeAId || !this.storeBId) return;
      if (String(this.storeAId) === String(this.storeBId)) {
        this.data = {};
        return;
      }
      this.loading = true;
      this.error = false;
      getReportStoreCompare({
        storeAId: this.storeAId,
        storeBId: this.storeBId,
        startDate: this.calcStartDate(),
        endDate: this.endDate,
      })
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
