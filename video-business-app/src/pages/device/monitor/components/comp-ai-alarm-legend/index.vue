<template>
  <view class="ai-alarm-header" v-if="legendList.length > 0">
    <view class="ai-alarm-legend">
      <view
        class="legend-list"
        :class="{ 'legend-list--expanded': legendExpanded }"
      >
        <view
          v-for="item in legendList"
          :key="item.key"
          class="legend-item"
          :class="{ 'legend-item--inactive': !isItemActive(item.algorithmId) }"
          @click="onLegendItemClick(item.algorithmId)"
        >
          <view
            class="legend-square"
            :style="{ backgroundColor: getLegendItemColor(item) }"
          />
          <text class="legend-label">{{ item.label }}</text>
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
  </view>
</template>

<script>
import {
  buildLegendListFromAlarms,
  getAlgorithmColor,
  isAlgorithmActive,
  LEGEND_INACTIVE_COLOR,
  MAX_ACTIVE_LEGEND_COUNT,
} from "@/utils/alarm-algorithm-color";
import { toast } from "@/plugins/message";

export default {
  name: "CompAiAlarmLegend",
  props: {
    alarmTimelineList: {
      type: Array,
      default: () => [],
    },
    activeAlgorithmIds: {
      type: Array,
      default: () => [],
    },
  },
  data() {
    return {
      legendExpanded: false,
    };
  },
  computed: {
    legendList() {
      return buildLegendListFromAlarms(this.alarmTimelineList);
    },
    legendExpandable() {
      return this.legendList.length > 3;
    },
  },
  watch: {
    legendList() {
      this.legendExpanded = false;
    },
  },
  methods: {
    isItemActive(algorithmId) {
      return isAlgorithmActive(algorithmId, this.activeAlgorithmIds);
    },
    getLegendItemColor(item) {
      if (!this.isItemActive(item.algorithmId)) {
        return LEGEND_INACTIVE_COLOR;
      }
      return getAlgorithmColor(item.algorithmId, item.label);
    },
    onLegendItemClick(algorithmId) {
      if (this.isItemActive(algorithmId)) {
        this.$emit("toggle", algorithmId);
        return;
      }
      if (this.activeAlgorithmIds.length >= MAX_ACTIVE_LEGEND_COUNT) {
        toast(`最多同时激活${MAX_ACTIVE_LEGEND_COUNT}个图例`);
        return;
      }
      this.$emit("toggle", algorithmId);
    },
    toggleLegendExpand() {
      this.legendExpanded = !this.legendExpanded;
    },
  },
};
</script>

<style scoped lang="scss">
.ai-alarm-header {
  padding: 20rpx 40rpx 12rpx;
  box-sizing: border-box;

  .ai-alarm-legend {
    display: flex;
    align-items: center;
    width: 100%;
    gap: 16rpx;
  }

  .legend-list {
    flex: 1;
    display: flex;
    flex-wrap: nowrap;
    align-items: center;
    gap: 16rpx 32rpx;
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

    &--inactive {
      .legend-label {
        color: #999999;
      }
    }
  }

  .legend-square {
    width: 24rpx;
    height: 24rpx;
    border-radius: 4rpx;
    flex-shrink: 0;
  }

  .legend-label {
    font-size: 24rpx;
    color: #333333;
    line-height: 34rpx;
    white-space: nowrap;
  }

  .legend-expand {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    gap: 4rpx;
    font-size: 24rpx;
    color: #999999;
    line-height: 34rpx;

    &-icon {
      display: flex;
      align-items: center;
      transition: transform 0.3s ease;

      &--expanded {
        transform: rotate(180deg);
      }
    }
  }
}
</style>
