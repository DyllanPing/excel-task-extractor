<template>
  <view class="success-page">
    <view class="success-page__content">
      <view class="success-mark">
        <view class="success-mark__icon">
          <view class="success-mark__check" />
        </view>
      </view>

      <text class="success-page__title">巡店提交成功</text>
      <text class="success-page__tip">如需创建整改工单，请前往巡店记录</text>

      <view class="result-card">
        <text class="result-card__title">巡店结果</text>
        <view class="result-card__stats">
          <view class="result-card__stat">
            <text class="result-card__value">
              {{ score }}/{{ totalScore }}
            </text>
            <text class="result-card__label">得分</text>
          </view>
          <view class="result-card__stat">
            <text class="result-card__value">
              {{ checkedCount }}/{{ totalCount }}
            </text>
            <text class="result-card__label">已检查项</text>
          </view>
          <view class="result-card__stat">
            <text class="result-card__value">{{ formattedDuration }}</text>
            <text class="result-card__label">耗时</text>
          </view>
        </view>

        <view class="result-card__divider" />
        <view class="result-card__store">
          <text class="result-card__store-name">{{ result.storeName || "—" }}</text>
          <text class="result-card__type">{{ typeLabel }}</text>
        </view>
      </view>

      <!-- <text v-if="uncheckedCount > 0" class="success-page__warn">
        当前巡店有 {{ uncheckedCount }} 项未检查，未检查项将按合格计分
      </text> -->

      <view class="success-page__actions">
        <view class="action-button action-button--primary" @click="viewRecords">
          <text>查看巡店记录</text>
        </view>
        <view
          class="action-button action-button--order"
          :class="{ 'action-button--disabled': !canCreateOrder }"
          @click="createOrder"
        >
          <text>{{ createOrderText }}</text>
        </view>
        <view class="action-button action-button--back" @click="backToPatrol">
          <text>返回巡检首页</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { toast } from "@/plugins/message";

const toNumber = (value, fallback = 0) => {
  const number = Number(value);
  return Number.isFinite(number) ? number : fallback;
};

const parseResult = (value) => {
  if (value && typeof value === "object") return value;
  if (typeof value !== "string") return {};
  try {
    return JSON.parse(value);
  } catch (e) {
    return JSON.parse(decodeURIComponent(value));
  }
};

export default {
  name: "PatrolRemoteSuccess",
  data() {
    return {
      result: {},
    };
  },
  computed: {
    score() {
      return toNumber(this.result.score);
    },
    totalScore() {
      return toNumber(this.result.totalScore);
    },
    checkedCount() {
      if (this.result.checkedCount !== null && this.result.checkedCount !== undefined) {
        return toNumber(this.result.checkedCount);
      }
      return (
        toNumber(this.result.qualifiedCount) +
        toNumber(this.result.unqualifiedCount) +
        toNumber(this.result.notApplicableCount)
      );
    },
    totalCount() {
      if (this.result.totalCount !== null && this.result.totalCount !== undefined) {
        return toNumber(this.result.totalCount);
      }
      return this.checkedCount;
    },
    uncheckedCount() {
      if (this.result.uncheckedCount !== null && this.result.uncheckedCount !== undefined) {
        return toNumber(this.result.uncheckedCount);
      }
      return Math.max(
        toNumber(this.result.totalCount) - toNumber(this.result.checkedCount),
        0
      );
    },
    formattedDuration() {
      const seconds = Math.max(0, toNumber(this.result.duration));
      const hours = Math.floor(seconds / 3600);
      const minutes = Math.floor((seconds % 3600) / 60);
      const remainSeconds = seconds % 60;
      const parts = [minutes, remainSeconds].map((item) =>
        String(item).padStart(2, "0")
      );
      if (hours > 0) parts.unshift(String(hours).padStart(2, "0"));
      return parts.join(":");
    },
    typeLabel() {
      const labels = {
        remote: "远程巡店",
        onsite: "现场巡店",
      };
      return labels[this.result.type] || "巡店";
    },
    pendingOrderCount() {
      return Math.max(0, toNumber(this.result.unqualifiedCount));
    },
    canCreateOrder() {
      return this.pendingOrderCount > 0;
    },
    createOrderText() {
      return this.canCreateOrder
        ? `一键创建工单 · ${this.pendingOrderCount}项待创建`
        : "一键创建工单 · 无待创建项";
    },
  },
  onLoad(query = {}) {
    if (!query.data) {
      toast("缺少巡店结果");
      return;
    }
    try {
      const data = parseResult(query.data);
      this.result = data && typeof data === "object" ? data : {};
    } catch (e) {
      toast("巡店结果解析失败");
    }
  },
  methods: {
    viewRecords() {
      const id = encodeURIComponent(this.result.id || "");
      this.$tab.redirectTo(
        `/pages/patrol/patrol-records-detail/index?id=${id}`
      );
    },
    createOrder() {
      if (!this.canCreateOrder) return;
      const id = encodeURIComponent(this.result.id || "");
      this.$tab.redirectTo(
        `/pages/patrol/patrol-records-detail/index?id=${id}`
      );
    },
    backToPatrol() {
      this.$tab.backTo("/pages/patrol/index");
    },
  },
};
</script>

<style lang="scss" scoped>
.success-page {
  min-height: 100vh;
  padding: 56rpx 28rpx calc(48rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  background: #ffffff;

  &__content {
    width: 100%;
    max-width: 686rpx;
    margin: 0 auto;
  }

  &__title,
  &__tip {
    display: block;
    text-align: center;
  }

  &__title {
    margin-top: 32rpx;
    color: #1e2128;
    font-size: 38rpx;
    font-weight: 600;
    line-height: 54rpx;
  }

  &__tip {
    margin-top: 12rpx;
    color: #8a9099;
    font-size: 26rpx;
    line-height: 38rpx;
  }

  &__warn {
    display: block;
    margin-top: 24rpx;
    padding: 0 12rpx;
    color: #ff5778;
    font-size: 24rpx;
    line-height: 34rpx;
    text-align: center;
  }

  &__actions {
    margin-top: 64rpx;
  }
}

.success-mark {
  width: 112rpx;
  height: 112rpx;
  margin: 0 auto;
  border-radius: 50%;
  background: rgba(0, 186, 173, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;

  &__icon {
    width: 56rpx;
    height: 56rpx;
    border-radius: 10rpx;
    background: #00baad;
    box-shadow: 0 6rpx 14rpx rgba(0, 186, 173, 0.24);
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__check {
    width: 28rpx;
    height: 14rpx;
    margin-top: -6rpx;
    border-left: 6rpx solid #ffffff;
    border-bottom: 6rpx solid #ffffff;
    transform: rotate(-45deg);
  }
}

.result-card {
  margin-top: 72rpx;
  padding: 0 12rpx;

  &__title {
    display: block;
    color: #1e2128;
    font-size: 30rpx;
    font-weight: 600;
    line-height: 44rpx;
  }

  &__stats {
    margin-top: 38rpx;
    display: flex;
  }

  &__stat {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
  }

  &__value {
    color: #436fff;
    font-size: 40rpx;
    font-weight: 500;
    line-height: 54rpx;
  }

  &__label {
    margin-top: 6rpx;
    color: #8a9099;
    font-size: 24rpx;
    line-height: 34rpx;
  }

  &__divider {
    height: 2rpx;
    margin-top: 32rpx;
    background: #eef0f3;
  }

  &__store {
    min-height: 88rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24rpx;
  }

  &__store-name,
  &__type {
    color: #747b87;
    font-size: 26rpx;
    line-height: 38rpx;
  }

  &__store-name {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.action-button {
  width: 100%;
  height: 88rpx;
  margin-top: 22rpx;
  border-radius: 44rpx;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 600;

  &--primary {
    margin-top: 0;
    color: #ffffff;
    background: #436fff;
  }

  &--order {
    color: #436fff;
    border: 2rpx solid #436fff;
    background: #ffffff;
  }

  &--back {
    color: #4c505c;
    border: 2rpx solid #d9dce2;
    background: #ffffff;
  }

  &--disabled {
    color: #c5c8ce;
    border-color: #e5e7eb;
    background: #fafafa;
  }
}
</style>