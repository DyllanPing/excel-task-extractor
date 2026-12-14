<template>
  <u-popup
    :show="show"
    mode="bottom"
    round="16"
    :closeOnClickOverlay="false"
    @close="onContinue"
  >
    <view class="result-modal">
      <text class="result-modal__title">巡店结果</text>
      <view class="result-modal__card">
        <text class="result-modal__summary">
          已检查{{ evaluatedCount }}/{{ totalCount }}项，耗时{{ duration }}{{ cameraSummary }}
        </text>
        <view class="result-modal__stats">
          <view class="result-modal__stat">
            <text class="result-modal__stat-num result-modal__stat-num--pass">
              {{ counts.pass }}
            </text>
            <text class="result-modal__stat-label">合格</text>
          </view>
          <view class="result-modal__stat">
            <text class="result-modal__stat-num result-modal__stat-num--fail">
              {{ counts.fail }}
            </text>
            <text class="result-modal__stat-label">不合格</text>
          </view>
          <view class="result-modal__stat">
            <text class="result-modal__stat-num result-modal__stat-num--na">
              {{ counts.na }}
            </text>
            <text class="result-modal__stat-label">不适用</text>
          </view>
        </view>
      </view>
      <text class="result-modal__warn">
        当前巡店有 {{ uncheckedCount }} 项未检查，未检查项将按合格计分
      </text>
      <text class="result-modal__tip">
        提交后可在巡店记录中为不合格项创建工单
      </text>
      <view class="result-modal__footer">
        <view
          class="result-modal__btn result-modal__btn--continue"
          @click="onContinue"
        >
          <text class="result-modal__btn-text result-modal__btn-text--continue">
            继续巡店
          </text>
        </view>
        <view
          class="result-modal__btn result-modal__btn--confirm"
          @click="onConfirm"
        >
          <text class="result-modal__btn-text result-modal__btn-text--confirm">
            确认提交
          </text>
        </view>
      </view>
    </view>
  </u-popup>
</template>

<script>
export default {
  name: "ResultPopup",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    evaluatedCount: {
      type: Number,
      default: 0,
    },
    totalCount: {
      type: Number,
      default: 0,
    },
    duration: {
      type: String,
      default: "00:00",
    },
    counts: {
      type: Object,
      default: () => ({
        pass: 0,
        fail: 0,
        na: 0,
      }),
    },
    uncheckedCount: {
      type: Number,
      default: 0,
    },
    cameraCount: {
      type: Number,
      default: 0,
    },
  },
  computed: {
    cameraSummary() {
      if (this.cameraCount > 1) return `，共${this.cameraCount}台摄像头`;
      return "";
    },
  },
  methods: {
    onContinue() {
      this.$emit("continue");
    },
    onConfirm() {
      this.$emit("confirm");
    },
  },
};
</script>

<style lang="scss" scoped>
.result-modal {
  padding: 40rpx 32rpx 32rpx;
  box-sizing: border-box;
  background: #ffffff;
  border-radius: 16rpx;
  text-align: center;

  &__title {
    display: block;
    font-size: 34rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 48rpx;
    text-align: center;
  }

  &__card {
    margin-top: 28rpx;
    padding: 24rpx 20rpx 20rpx;
    border: 2rpx solid #eef0f3;
    border-radius: 16rpx;
    box-sizing: border-box;
    text-align: center;
  }

  &__summary {
    display: block;
    font-size: 26rpx;
    color: #1e2128;
    line-height: 36rpx;
    text-align: center;
  }

  &__stats {
    display: flex;
    gap: 16rpx;
    margin-top: 20rpx;
  }

  &__stat {
    flex: 1;
    min-height: 140rpx;
    padding: 20rpx 8rpx;
    border-radius: 12rpx;
    background: #f5f7f9;
    box-sizing: border-box;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
  }

  &__stat-num {
    font-size: 48rpx;
    font-weight: 600;
    line-height: 56rpx;
    color: #1e2128;
    text-align: center;

    &--pass {
      color: #00baad;
    }

    &--fail {
      color: #ff5778;
    }

    &--na {
      color: #1e2128;
    }
  }

  &__stat-label {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #1e2128;
    line-height: 34rpx;
    text-align: center;
  }

  &__score {
    margin-top: 16rpx;
    height: 80rpx;
    border-radius: 12rpx;
    background: #edf1ff;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__score-text {
    font-size: 36rpx;
    font-weight: 600;
    color: #436fff;
    line-height: 50rpx;
    text-align: center;
  }

  &__warn {
    display: block;
    margin-top: 24rpx;
    font-size: 24rpx;
    color: #ff5778;
    line-height: 34rpx;
    text-align: center;
  }

  &__tip {
    display: block;
    margin-top: 12rpx;
    font-size: 24rpx;
    color: #436fff;
    line-height: 34rpx;
    text-align: center;
  }

  &__footer {
    display: flex;
    gap: 20rpx;
    margin-top: 32rpx;
  }

  &__btn {
    flex: 1;
    height: 88rpx;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;

    &--continue {
      background: #edf1ff;
    }

    &--confirm {
      background: #436fff;
    }
  }

  &__btn-text {
    font-size: 30rpx;
    font-weight: 500;
    line-height: 42rpx;

    &--continue {
      color: #436fff;
    }

    &--confirm {
      color: #ffffff;
    }
  }
}
</style>
