<template>
  <view class="ai-report-content">
    <view class="report-main">
      <view class="top-toolbar">
        <view class="dimension-bar">
          <view
            v-for="item in dimensions"
            :key="item.value"
            :class="['dim-item', { active: trendDimension === item.value }]"
            @click="onTrendDimensionChange(item.value)"
          >
            {{ item.label }}
          </view>
        </view>
        <view class="toolbar-filter-btn" @click="onFilter">
          <view class="toolbar-filter-icon"></view>
          <text>筛选</text>
        </view>
      </view>

      <scroll-view scroll-y class="report-scroll" refresher-enabled   :refresher-triggered="refresherTriggered" @refresherrefresh="onRefresh" >
        <view class="summary-card">
          <image
            class="summary-card-bg"
            src="/static/images/ai-warning/count-bg.png"
            mode="scaleToFill"
          />
          <view class="summary-card-header">
            <view class="section-header">
              <view class="title-bar"></view>
              <text class="section-title">告警统计</text>
            </view>
            <!-- <image
            src="/static/images/ai-warning/red-warning.png"
            class="summary-warning-icon"
            mode="aspectFit"
          /> -->
          </view>
          <view class="summary-stats">
            <view
              v-for="item in summaryCards"
              :key="item.key"
              class="summary-stat-item"
            >
              <text class="summary-value">{{ item.value }}</text>
              <text class="summary-label">{{ item.label }}</text>
            </view>
          </view>
        </view>

        <alarm-trend-chart
          :option="chartOption"
          :legendItems="chartLegendItems"
          :isEmpty="chartEmpty"
        />

        <view class="detail-section">
          <view class="detail-header">
            <view class="section-header">
              <view class="title-bar"></view>
              <text class="section-title">报警明细</text>
            </view>
            <view class="export-btn" @click="onExport">
              <view class="action-icon"></view>
              <text>导出</text>
            </view>
          </view>

          <view
            v-for="(item, index) in detailList"
            :key="index"
            class="detail-card"
          >
            <view class="detail-card-header">
              <text class="detail-date">{{ item.dateLabel }}</text>
              <view :class="['mom-badge', item.momTrend]" v-if="item.momRate">
                <text
                  >环比: {{  item.momRate
                  }}{{ item.momTrend === "up" ? "↑" : "↓" }}</text
                >
              </view>
            </view>

            <view class="metrics-box">
              <view class="metric-item">
                <text class="metric-label">预警总量</text>
                <text class="metric-value primary">{{
                  item.totalWarnings
                }}</text>
              </view>
              <view class="metric-item">
                <text class="metric-label">设备总数</text>
                <text class="metric-value">{{ item.deviceCount }}</text>
              </view>
              <view class="metric-item">
                <text class="metric-label">误报数</text>
                <text class="metric-value">{{ item.falseAlarmCount }}</text>
              </view>
              <view class="metric-item">
                <text class="metric-label">误报密度</text>
                <text class="metric-value">{{ item.falseAlarmRate }}</text>
              </view>
            </view>

            <view class="algo-grid">
              <view
                v-for="(algo, algoIndex) in item.algorithms"
                :key="algoIndex"
                :class="[
                  'algo-item',
                  {
                    'algo-item-full':
                      algoIndex === item.algorithms.length - 1 &&
                      item.algorithms.length % 2 === 1,
                  },
                ]"
              >
                <text class="algo-name">{{ algo.name }}</text>
                <text class="algo-count">{{ algo.count }}</text>
              </view>
            </view>
          </view>

          <view
            class="empty-state"
            v-if="!detailLoading && detailList.length === 0"
          >
            <view class="empty-icon"></view>
            <text class="empty-text">暂无报警明细</text>
          </view>
          <view v-else style="height: 60px"></view>
        </view>
      </scroll-view>
    </view>

    <view class="overlay-slot">
      <u-popup
        :show="showFilterPopup"
        mode="right"
        :closeOnClickOverlay="true"
        @close="closeFilterPopup"
      >
        <view class="filter-popup" @click.stop>
          <view class="filter-header">
            <text class="filter-title">筛选</text>
            <text class="reset-text" @click="onResetFilter">重置</text>
          </view>

          <scroll-view scroll-y class="filter-body">
            <view class="filter-section">
              <text class="section-title">算法类型</text>
              <view class="tag-group">
                <view
                  v-for="item in algorithmOptions"
                  :key="item.value"
                  :class="[
                    'filter-tag',
                    { active: filterForm.algorithmId === item.value },
                  ]"
                  @click="onSelectFilter('algorithmId', item.value)"
                >
                  {{ item.label }}
                </view>
              </view>
            </view>

            <view class="filter-section">
              <text class="section-title">预警日期</text>
              <view class="date-row">
                <view class="date-input" @click="onSelectDate('startDate')">
                  <text
                    :class="[
                      'date-text',
                      { placeholder: !filterForm.startDate },
                    ]"
                  >
                    {{ filterForm.startDate || "开始日期" }}
                  </text>
                  <u-icon name="calendar" size="16" color="#9aa0aa"></u-icon>
                </view>
                <text class="date-split">至</text>
                <view class="date-input" @click="onSelectDate('endDate')">
                  <text
                    :class="['date-text', { placeholder: !filterForm.endDate }]"
                  >
                    {{ filterForm.endDate || "结束日期" }}
                  </text>
                  <u-icon name="calendar" size="16" color="#9aa0aa"></u-icon>
                </view>
              </view>
            </view>
          </scroll-view>

          <view class="filter-footer">
            <view class="footer-btn cancel-btn" @click="closeFilterPopup"
              >取消</view
            >
            <view class="footer-btn confirm-btn" @click="onConfirmFilter"
              >确定</view
            >
          </view>
        </view>
        <comp-calendar
          ref="startCalendar"
          :startDate="pickerMinDate"
          :endDate="pickerMaxDate"
          @confirm="onConfirmStartDate"
        />
        <comp-calendar
          ref="endCalendar"
          :startDate="pickerMinDate"
          :endDate="pickerMaxDate"
          @confirm="onConfirmEndDate"
        />
      </u-popup>
    </view>
  </view>
</template>

<script>
import AlarmTrendChart from "./alarm-trend-chart.vue";
import CompCalendar from "@/pages/device/monitor/components/comp-calendar/index.vue";
import {
  getAiReportStatistic,
  getAiDataChangeTrend,
  getAlgorithmAlarmDetail,
  buildAiReportExportRequest,
  exportAiReport,
  getWarnTypeList,
} from "@/api/ai-warning";
import { formatTime } from "@/utils/common";
import { toast } from "@/plugins/message";

const DIMENSIONS = [
  { label: "日", value: "day" },
  { label: "周", value: "week" },
  { label: "月", value: "month" },
  { label: "年", value: "year" },
];

const EMPTY_SUMMARY = {
  todayCount: 0,
  weekCount: 0,
  monthCount: 0,
  yearCount: 0,
};

export default {
  name: "AiAlgorithmReportContent",
  components: {
    AlarmTrendChart,
    CompCalendar,
  },
  data() {
    return {
      dimensions: DIMENSIONS,
      summary: { ...EMPTY_SUMMARY },
      trendDimension: "day",
      chartOption: {},
      chartLegendItems: [],
      chartEmpty: true,
      detailList: [],
      detailLoading: false,
      detailPage: {
        pageNum: 1,
        pageSize: 10,
        total: 0,
      },
      showFilterPopup: false,
      filterForm: {
        algorithmId: "",
        startDate: "",
        endDate: "",
      },
      searchFilter: {},
      algorithmOptions: [{ label: "全部", value: "" }],
      exportLoading: false,
      refresherTriggered: false,
    };
  },
  computed: {
    summaryCards() {
      return [
        {
          key: "today",
          label: "今日报警数",
          value: this.summary.todayCount ?? 0,
        },
        {
          key: "week",
          label: "本周报警数",
          value: this.summary.weekCount ?? 0,
        },
        {
          key: "month",
          label: "本月报警数",
          value: this.summary.monthCount ?? 0,
        },
        {
          key: "year",
          label: "本年报警数",
          value: this.summary.yearCount ?? 0,
        },
      ];
    },
    pickerMinDate() {
      const minDate = new Date();
      minDate.setMonth(minDate.getMonth() - 6);
      return formatTime(minDate, "yyyy-MM-dd");
    },
    pickerMaxDate() {
      return formatTime(new Date(), "yyyy-MM-dd");
    },
  },
  created() {
    this.getAlgorithmOptions();
    this.fetchSummary();
    this.fetchTrend();
    this.fetchDetailList();
  },
  methods: {
     onRefresh(){
      this.refresherTriggered = true;
      this.getAlgorithmOptions();
      this.fetchSummary();
      this.fetchTrend();
      this.fetchDetailList();
      setTimeout(() => {
        this.refresherTriggered = false;
      }, 1000);
    },
    getAlgorithmOptions() {
      getWarnTypeList()
        .then((res) => {
          const options = (res.data || []).map((item) => ({
            label: item.algorithmName,
            value: item.id,
          }));
          this.algorithmOptions = [{ label: "全部", value: "" }, ...options];
        })
        .catch(() => {
          this.algorithmOptions = [{ label: "全部", value: "" }];
        });
    },
    buildTrendParams() {
      const params = {
        dimension: this.trendDimension,
      };
      const { algorithmId, regionId } = this.searchFilter;

      if (algorithmId) {
        params.algorithmId = algorithmId;
      }
      if (regionId) {
        params.regionId = regionId;
      }

      return params;
    },
    buildDetailParams(extra = {}) {
      const params = {
        pageNum: this.detailPage.pageNum,
        pageSize: this.detailPage.pageSize,
        ...extra,
      };
      const { algorithmId, regionId, startDate, endDate } = this.searchFilter;

      if (algorithmId) {
        params.algorithmId = algorithmId;
      }
      if (regionId) {
        params.regionId = regionId;
      }

      if (startDate && endDate) {
        params.startDate = startDate;
        params.endDate = endDate;
      } else {
        params.dimension = this.trendDimension;
      }

      return params;
    },
    formatMomRate(rate) {
      if (rate == null || rate === "") return "0%";
      const str = String(rate);
      if (str.includes("%")) return str;
      const num = Number(str.replace("+", ""));
      if (Number.isNaN(num)) return str;
      const prefix = num > 0 ? "+" : "";
      return `${prefix}${num}%`;
    },
    parsePercentValue(value) {
      if (value == null || value === "") return 0;
      const num = Number(String(value).replace("%", "").replace("+", ""));
      return Number.isNaN(num) ? 0 : num;
    },
    onTrendDimensionChange(dimension) {
      if (dimension === this.trendDimension) return;
      this.trendDimension = dimension;
      this.fetchTrend();
      this.fetchDetailList();
    },
    fetchSummary() {
      getAiReportStatistic()
        .then((res) => {
          const data = res.data || {};
          this.summary = {
            todayCount: data.todayCount ?? data.today ?? 0,
            weekCount: data.weekCount ?? 0,
            monthCount: data.monthCount ?? 0,
            yearCount: data.yearCount ?? 0,
          };
        })
        .catch(() => {
          this.summary = { ...EMPTY_SUMMARY };
        });
    },
    fetchTrend() {
      getAiDataChangeTrend(this.buildTrendParams())
        .then((res) => {
          this.applyTrendData(res.data || {});
        })
        .catch(() => {
          this.applyTrendData(null);
        });
    },
    applyTrendData(trendData) {
      const xAxisList = trendData?.xAxis || trendData?.xaxis || [];
      const seriesList = trendData?.series || [];
      this.chartEmpty = !xAxisList.length || !seriesList.length;
      if (this.chartEmpty) {
        this.chartOption = {};
        this.chartLegendItems = [];
        return;
      }
      this.chartLegendItems = seriesList.map((item) => {
        const name = item.algorithmName || item.algorithmId || "未知算法";
        return {
          name,
          algorithmId: item.algorithmId,
          algorithmName: item.algorithmName,
        };
      });
      this.chartOption = this.buildChartOption(xAxisList, seriesList);
    },
    buildChartOption(xAxisList, seriesList) {
      const chartSeries = seriesList.map((item) => {
        const name = item.algorithmName || item.algorithmId || "未知算法";

        return {
          name,
          algorithmId: item.algorithmId,
          type: "line",
          smooth: true,
          symbol: "circle",
          symbolSize: 6,
          showSymbol: true,
          data: item.data || [],
        };
      });
      const hasManyLabels = xAxisList.length > 7;

      return {
        tooltip: {
          trigger: "axis",
          axisPointer: {
            type: "line",
            lineStyle: { color: "#4c72f7", type: "dashed" },
          },
        },
        legend: {
          show: false,
        },
        grid: {
          left: "3%",
          right: "4%",
          top: "12%",
          bottom: "8%",
          containLabel: true,
        },
        xAxis: {
          type: "category",
          boundaryGap: false,
          axisLine: { lineStyle: { color: "#e8e8e8" } },
          axisTick: { show: false },
          axisLabel: {
            color: "#959595",
            fontSize: 11,
            interval: hasManyLabels ? "auto" : 0,
            hideOverlap: hasManyLabels,
            rotate: hasManyLabels ? 35 : 0,
          },
          data: xAxisList,
        },
        yAxis: {
          type: "value",
          minInterval: 1,
          axisLine: { show: false },
          axisTick: { show: false },
          axisLabel: { color: "#959595", fontSize: 11 },
          splitLine: { lineStyle: { color: "#f0f0f0", type: "solid" } },
        },
        series: chartSeries,
      };
    },
    fetchDetailList() {
      this.detailLoading = true;
      getAlgorithmAlarmDetail(this.buildDetailParams())
        .then((res) => {
          const records = res.data?.records || res.data?.list || [];
          this.detailList = records.map(this.normalizeDetailItem);
          this.detailPage.total = res.data?.total || records.length;
        })
        .catch(() => {
          this.detailList = [];
          this.detailPage.total = 0;
        })
        .finally(() => {
          this.detailLoading = false;
        });
    },
    normalizeDetailItem(item) {
      const compare = item.compare || {};
      const momRate =
        item.momRate ??
        item.chainRatio ??
        item.momChange ??
        compare.totalAlarmRate ??
        compare.totalAlarmChange ??
        0;
      const momTrend =
        item.momTrend ||
        item.trend ||
        (compare.totalAlarmChange != null
          ? compare.totalAlarmChange >= 0
            ? "up"
            : "down"
          : this.parsePercentValue(momRate) >= 0
          ? "up"
          : "down");
      const algorithmSource =
        item.algorithms || item.algorithmList || item.algorithmCounts || [];

      return {
        dateLabel: item.dateLabel || item.dateStr || item.statDate || "",
        momRate,
        momTrend,
        totalWarnings:
          item.totalWarnings ??
          item.totalAlarmCount ??
          item.alarmCount ??
          item.total ??
          0,
        deviceCount: item.deviceCount ?? item.equipmentCount ?? 0,
        falseAlarmCount: item.falseAlarmCount ?? item.misreportCount ?? 0,
        falseAlarmRate: item.falseAlarmRate ?? item.misreportRate ?? "0%",
        algorithms: algorithmSource.map((algo) => ({
          name: algo.name || algo.algorithmName || "",
          count: algo.count ?? algo.alarmCount ?? 0,
        })),
        id: item.id,
      };
    },
    async onExport() {
      if (this.exportLoading) {
        toast("导出中...");
        return;
      }

      this.exportLoading = true;
      const exportParams = this.buildDetailParams();
      delete exportParams.pageNum;
      delete exportParams.pageSize;

 
      const filePath = await exportAiReport(exportParams)

      // plus.io.resolveLocalFileSystemURL(
      //   filePath,
      //   function(entry) {
      //     plus.io.resolveLocalFileSystemURL(
      //       '_downloads/',
      //       function(dir) {
      //         entry.copyTo(
      //           dir,
      //           'ai-report-.xlsx',
      //           function() {
      //             console.log('保存完成')
      //           },
      //           function(err){
      //             console.error(
      //               "复制失败",
      //               err
      //             );
      //           }
      //         )
      //       }
      //     )

      //   }
      // )
      uni.openDocument({
        filePath,
        showMenu: true,
      });
      this.exportLoading = false; 
    },
    onFilter() {
      this.showFilterPopup = true;
    },
    closeFilterPopup() {
      this.showFilterPopup = false;
    },
    onSelectFilter(field, value) {
      this.filterForm[field] = value;
    },
    onSelectDate(field) {
      if (field === "startDate") {
        this.$refs.startCalendar.open();
        return;
      }
      this.$refs.endCalendar.open();
    },
    onConfirmStartDate(date) {
      this.filterForm.startDate = date;
      if (this.filterForm.endDate && this.filterForm.endDate < date) {
        this.filterForm.endDate = "";
      }
    },
    onConfirmEndDate(date) {
      if (this.filterForm.startDate && date < this.filterForm.startDate) {
        toast("结束日期不能早于开始日期");
        return;
      }
      this.filterForm.endDate = date;
    },
    validateDateRange() {
      const { startDate, endDate } = this.filterForm;
      if ((startDate && !endDate) || (!startDate && endDate)) {
        toast("请同时选择开始日期和结束日期");
        return false;
      }
      return true;
    },
    onResetFilter() {
      this.filterForm = {
        algorithmId: "",
        startDate: "",
        endDate: "",
      };
    },
    onConfirmFilter() {
      if (!this.validateDateRange()) {
        return;
      }
      this.searchFilter = { ...this.filterForm };
      this.showFilterPopup = false;
      this.detailPage.pageNum = 1;
      this.fetchTrend();
      this.fetchDetailList();
    },
  },
};
</script>

<style scoped lang="scss">
.ai-report-content {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.report-main {
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.overlay-slot {
  flex: none;
  height: 0;
  overflow: visible;

  :deep(.u-popup) {
    flex: none !important;
  }
}

.top-toolbar {
  flex-shrink: 0;
  height: 88rpx;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16rpx 32rpx;
  gap: 16rpx;
}

.dimension-bar {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8rpx;
  min-width: 0;
}

.dim-item {
  min-width: 48rpx;
  height: 48rpx;
  padding: 0 12rpx;
  border-radius: 8rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24rpx;
  color: rgba(34, 34, 34, 0.7);
  background-color: #ffffff;
  border: 1rpx solid #e8e8e8;

  &.active {
    background-color: rgba(76, 114, 247, 0.14);
    color: #4c72f7;
    font-weight: 500;
    border-color: rgba(76, 114, 247, 0.3);
  }
}

.toolbar-filter-btn {
  flex-shrink: 0;
  height: 56rpx;
  padding: 0 20rpx;
  border-radius: 28rpx;
  background-color: #4c72f7;
  color: #ffffff;
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 24rpx;
}

.toolbar-filter-icon {
  width: 28rpx;
  height: 28rpx;
  flex-shrink: 0;
  background-image: url("/static/images/ai-warning/select.png");
  background-size: contain;
  background-repeat: no-repeat;
  background-position: center;
}

.report-scroll {
  height: calc(
    100vh - var(--status-bar-height) - 96rpx - 88rpx - 88rpx -
      var(--window-bottom)
  ) !important;
  padding: 24rpx 32rpx 32rpx;
  box-sizing: border-box;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.title-bar {
  width: 6rpx;
  height: 28rpx;
  background-color: #4c72f7;
  border-radius: 3rpx;
  flex-shrink: 0;
}

.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #222222;
}

.summary-card {
  position: relative;
  border-radius: 16rpx;
  padding: 28rpx 24rpx 32rpx;
  margin-bottom: 24rpx;
  overflow: hidden;
}

.summary-card-bg {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 0;
  pointer-events: none;
}

.summary-card-header {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28rpx;
}

.summary-warning-icon {
  width: 48rpx;
  height: 48rpx;
  flex-shrink: 0;
}

.summary-stats {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: flex-start;
}

.summary-stat-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.summary-value {
  font-size: 44rpx;
  font-weight: 700;
  color: #222222;
  line-height: 1.2;
}

.summary-label {
  font-size: 22rpx;
  color: #999999;
  text-align: center;
  white-space: nowrap;
}

.detail-section {
  background-color: transparent;
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.export-btn {
  height: 56rpx;
  padding: 0 20rpx;
  border-radius: 28rpx;
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 24rpx;
  background-color: #edf2ff;
  color: #4c72f7;
}

.action-icon {
  width: 28rpx;
  height: 28rpx;
  flex-shrink: 0;
  background-image: url("/static/images/ai-warning/download.png");
  background-size: contain;
  background-repeat: no-repeat;
  background-position: center;
}

.detail-card {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.detail-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.detail-date {
  font-size: 30rpx;
  font-weight: 600;
  color: #222222;
}

.mom-badge {
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;

  &.up {
    background-color: #fff0f0;
    color: #ff4d4f;
  }

  &.down {
    background-color: #e8f8ef;
    color: #4caf50;
  }
}

.metrics-box {
  display: flex;
  align-items: center;
  border: 1rpx solid #e8e8e8;
  border-radius: 12rpx;
  padding: 20rpx 12rpx;
  margin-bottom: 20rpx;
}

.metric-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.metric-label {
  font-family: DingTalk-Sans;
  font-size: 22rpx;
  color: #999999;
}

.metric-value {
  font-size: 28rpx;
  font-weight: 600;
  color: #222222;

  &.primary {
    color: #4c72f7;
  }
}

.algo-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.algo-item {
  width: calc(50% - 16rpx);
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16rpx 20rpx;
  background-color: #edf2ff;
  border-radius: 12rpx;

  &.algo-item-full {
    // width: 100%;
  }
}

.algo-name {
  font-size: 24rpx;
  color: #666666;
}

.algo-count {
  font-size: 28rpx;
  font-weight: 600;
  color: #222222;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80rpx 0;
}

.empty-icon {
  width: 200rpx;
  height: 200rpx;
  margin-bottom: 24rpx;
  background-image: url("/static/images/device/warning/icon_empty.png");
  background-size: contain;
  background-repeat: no-repeat;
  background-position: center;
}

.empty-text {
  font-size: 28rpx;
  color: #999999;
}

.filter-popup {
  width: 620rpx;
  height: 100vh;
  background-color: #ffffff;
  display: flex;
  flex-direction: column;
}

.filter-header {
  box-sizing: border-box;
  height: calc(96rpx + var(--status-bar-height));
  padding: var(--status-bar-height) 32rpx 0;
  border-bottom: 1rpx solid #f2f4f7;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.filter-title {
  font-size: 34rpx;
  font-weight: 600;
  color: #222222;
}

.reset-text {
  font-size: 28rpx;
  color: #4c72f7;
}

.filter-body {
  flex: 1;
  min-height: 0;
  height: 0;
  padding: 32rpx;
  box-sizing: border-box;
}

.filter-section {
  margin-bottom: 40rpx;
}

.filter-section .section-title {
  display: block;
  margin-bottom: 20rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: #222222;
}

.tag-group {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.filter-tag {
  min-width: 120rpx;
  height: 56rpx;
  padding: 0 24rpx;
  border-radius: 8rpx;
  background: #f4f6fa;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24rpx;
  color: #666666;

  &.active {
    background: #4c72f7;
    color: #ffffff;
  }
}

.date-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.date-input {
  flex: 1;
  height: 72rpx;
  padding: 0 16rpx;
  border-radius: 8rpx;
  background: #f4f6fa;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.date-text {
  font-size: 24rpx;
  color: #222222;

  &.placeholder {
    color: #9aa0aa;
  }
}

.date-split {
  font-size: 24rpx;
  color: #a0a6b0;
}

.filter-footer {
  padding: 20rpx 32rpx calc(20rpx + constant(safe-area-inset-bottom));
  padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
  border-top: 1rpx solid #f2f4f7;
  display: flex;
  gap: 16rpx;
}

.footer-btn {
  flex: 1;
  height: 76rpx;
  border-radius: 38rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 500;
}

.cancel-btn {
  background: #f3f5f9;
  color: #9aa0aa;
}

.confirm-btn {
  background: #4c72f7;
  color: #ffffff;
}
</style>
