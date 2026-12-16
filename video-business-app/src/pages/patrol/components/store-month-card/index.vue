<template>
  <view class="month-card" @click="onClick">
    <view class="month-card__head">
      <view class="month-card__logo">
        <u-icon name="home-fill" color="#ffffff" size="18" />
      </view>
      <view class="month-card__titles">
        <text class="month-card__name">{{ storeName || "—" }}</text>
        <text class="month-card__sub">{{ summaryText }}</text>
      </view>
      <u-icon v-if="showArrow" name="arrow-right" color="#c0c4cc" size="14" />
    </view>

    <view v-if="!ready" class="month-card__placeholder">
      <text>{{ placeholder }}</text>
    </view>
    <block v-else>
      <view class="month-card__grid">
        <view
          v-for="cell in metrics"
          :key="cell.key"
          class="month-card__metric"
        >
          <text class="month-card__value" :class="metricClass(cell)">{{
            cell.value
          }}</text>
          <text class="month-card__label">{{ cell.label }}</text>
        </view>
      </view>
      <text class="month-card__formula"
        >综合评分 = 得分率 × 70% + 覆盖率 × 30%</text
      >
    </block>
  </view>
</template>

<script>
export default {
  name: "StoreMonthCard",
  props: {
    storeName: {
      type: String,
      default: "",
    },
    summaryText: {
      type: String,
      default: "",
    },
    metrics: {
      type: Array,
      default: () => [],
    },
    ready: {
      type: Boolean,
      default: true,
    },
    placeholder: {
      type: String,
      default: "汇总加载中",
    },
    showArrow: {
      type: Boolean,
      default: false,
    },
  },
  methods: {
    onClick() {
      this.$emit("click");
    },
    metricClass(cell) {
      const tone = cell && cell.tone ? cell.tone : "default";
      return [  
        `month-card__value--${tone}`,
        cell && cell.compact ? "month-card__value--compact" : "",
      ];
    },
  },
};
</script>

<style lang="scss" scoped>
.month-card {
  background: #ffffff;
  border-radius: 16rpx;
  padding: 28rpx 24rpx 20rpx;
  box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);
}

.month-card__head {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.month-card__logo {
  width: 72rpx;
  height: 72rpx;
  border-radius: 16rpx;
  background: #436fff;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.month-card__titles {
  flex: 1;
  min-width: 0;
}

.month-card__name {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: #101318;
  line-height: 44rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.month-card__sub {
  display: block;
  margin-top: 4rpx;
  font-size: 24rpx;
  color: #8a9099;
  line-height: 34rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.month-card__grid {
  display: flex;
  flex-wrap: wrap;
  margin-top: 28rpx;
  padding-top: 8rpx;
  border-top: 1rpx solid #eef0f3;
}

.month-card__metric {
  width: 25%;
  box-sizing: border-box;
  padding: 20rpx 4rpx 8rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.month-card__value {
  max-width: 100%;
  font-size: 34rpx;
  font-weight: 600;
  line-height: 44rpx;
  color: #101318;
  text-align: center;

  &--primary {
    color: #436fff;
  }

  &--success {
    color: #00baad;
  }

  &--danger {
    color: #ff5778;
  }

  &--compact {
    font-size: 26rpx;
    line-height: 44rpx;
  }
}

.month-card__label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #8a9099;
  line-height: 30rpx;
  text-align: center;
}

.month-card__formula {
  display: block;
  margin-top: 16rpx;
  font-size: 22rpx;
  color: #8a9099;
  line-height: 32rpx;
}

.month-card__placeholder {
  margin-top: 28rpx;
  padding: 36rpx 0 16rpx;
  border-top: 1rpx solid #eef0f3;
  text-align: center;
  font-size: 26rpx;
  color: #9aa0aa;
}
</style>
