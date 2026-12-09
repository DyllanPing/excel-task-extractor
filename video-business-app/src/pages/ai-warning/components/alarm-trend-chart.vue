<template>
  <view class="alarm-trend-chart">
    <view class="chart-header">
      <view class="section-header">
        <view class="title-bar"></view>
        <text class="title">报警趋势</text>
      </view>
    </view>
    <view
      v-show="!isEmpty"
      class="chart-body"
      @touchstart.stop
      @touchmove.stop
      @touchend.stop
    >
      <view
        id="alarmTrendChart"
        class="chart-content"
        :option="renderOption"
        :change:option="alarmTrendEcharts.update"
        :renderTrigger="renderTrigger"
        :change:renderTrigger="alarmTrendEcharts.onRenderTrigger"
      />
    </view>
    <view v-if="!isEmpty && legendItems.length" class="chart-legend">
      <view
        class="legend-list"
        :class="{ 'legend-list--expanded': legendExpanded }"
      >
        <view
          v-for="(item, index) in legendItems"
          :key="`${item.name}-${index}`"
          :class="['legend-item', { 'legend-item--inactive': !isLegendActive(item.name) }]"
          @click="onLegendItemClick(item.name)"
        >
          <view class="legend-marker">
            <view
              class="legend-line"
              :style="{ backgroundColor: getLegendItemColor(item) }"
            />
            <view
              class="legend-dot"
              :style="{ backgroundColor: getLegendItemColor(item) }"
            />
          </view>
          <text class="legend-label">{{ item.name }}</text>
        </view>
      </view>
      <view
        v-if="legendExpandable"
        class="legend-expand"
        @click="toggleLegendExpand"
      >
        <text>{{ legendExpanded ? "收起" : "展开" }}</text>
        <view
          :class="['legend-expand-icon', { 'legend-expand-icon--expanded': legendExpanded }]"
        >
          <u-icon name="arrow-down" color="#999999" size="10" />
        </view>
      </view>
    </view>
    <view class="chart-empty" v-show="isEmpty">
      <image src="/static/images/device/warning/icon_empty.png" class="empty-icon" />
      <text class="empty-text">暂无趋势数据</text>
    </view>
  </view>
</template>

<script>
import {
  getAlgorithmColor,
  LEGEND_INACTIVE_COLOR,
} from "@/utils/alarm-algorithm-color";
import { applyTrendChartOption } from "@/utils/alarm-trend-chart";

export default {
  name: "AlarmTrendChart",
  props: {
    option: {
      type: Object,
      default: () => ({}),
    },
    legendItems: {
      type: Array,
      default: () => [],
    },
    isEmpty: {
      type: Boolean,
      default: true,
    },
  },
  data() {
    return {
      legendExpanded: false,
      seriesVisibility: {},
      renderTrigger: 0,
    };
  },
  computed: {
    legendExpandable() {
      return this.legendItems.length > 3;
    },
    renderOption() {
      return applyTrendChartOption(this.option, this.seriesVisibility);
    },
  },
  watch: {
    legendItems: {
      immediate: true,
      handler(items) {
        this.legendExpanded = false;
        const visibility = {};
        (items || []).forEach((item) => {
          visibility[item.name] = true;
        });
        this.seriesVisibility = visibility;
      },
    },
    isEmpty(val) {
      if (!val) {
        this.$nextTick(() => {
          this.renderTrigger += 1;
        });
      }
    },
  },
  methods: {
    toggleLegendExpand() {
      this.legendExpanded = !this.legendExpanded;
    },
    isLegendActive(name) {
      return this.seriesVisibility[name] !== false;
    },
    getLegendItemColor(item) {
      if (!this.isLegendActive(item.name)) return LEGEND_INACTIVE_COLOR;
      return getAlgorithmColor(item.algorithmId, item.algorithmName || item.name);
    },
    onLegendItemClick(name) {
      this.seriesVisibility = {
        ...this.seriesVisibility,
        [name]: !this.isLegendActive(name),
      };
    },
  },
};
</script>

<script module="alarmTrendEcharts" lang="renderjs">
import alarmTrendEchartsModule from "@/utils/alarm-trend-chart-renderjs.js";

export default alarmTrendEchartsModule;
</script>

<style scoped lang="scss">
.alarm-trend-chart {
  width: 100%;
  box-sizing: border-box;
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 32rpx 24rpx 24rpx;
  margin-bottom: 24rpx;
}

.chart-header {
  margin-bottom: 16rpx;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 12rpx;
  flex-shrink: 0;
}

.title-bar {
  width: 6rpx;
  height: 28rpx;
  background-color: #4c72f7;
  border-radius: 3rpx;
  flex-shrink: 0;
}

.title {
  font-size: 30rpx;
  font-weight: 600;
  color: #222222;
}

.chart-body {
  width: 100%;
  box-sizing: border-box;
}

.chart-content {
  width: 100% !important;
  height: 480rpx;
  box-sizing: border-box;
  display: block;
}

.chart-legend {
  display: flex;
  align-items: flex-start;
  gap: 16rpx;
  margin-top: 16rpx;
}

.legend-list {
  flex: 1;
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 12rpx 24rpx;
  min-width: 0;
  overflow: hidden;

  &--expanded {
    flex-wrap: wrap;
    align-content: flex-start;
    overflow: visible;
  }
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8rpx;
  flex-shrink: 0;
  max-width: 100%;

  &--inactive {
    .legend-label {
      color: #999999;
    }
  }
}

.legend-marker {
  position: relative;
  width: 24rpx;
  height: 16rpx;
  flex-shrink: 0;
}

.legend-line {
  position: absolute;
  top: 50%;
  left: 0;
  right: 0;
  height: 4rpx;
  border-radius: 2rpx;
  transform: translateY(-50%);
}

.legend-dot {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  transform: translate(-50%, -50%);
}

.legend-label {
  font-size: 22rpx;
  color: #666666;
  line-height: 32rpx;
  white-space: nowrap;
}

.legend-expand {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 4rpx;
  font-size: 22rpx;
  color: #999999;
  line-height: 32rpx;

  &-icon {
    display: flex;
    align-items: center;
    transition: transform 0.3s ease;

    &--expanded {
      transform: rotate(180deg);
    }
  }
}

.chart-empty {
  height: 480rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.empty-icon {
  width: 160rpx;
  height: 160rpx;
  margin-bottom: 16rpx;
  opacity: 0.6;
}

.empty-text {
  font-size: 26rpx;
  color: #999999;
}
</style>
