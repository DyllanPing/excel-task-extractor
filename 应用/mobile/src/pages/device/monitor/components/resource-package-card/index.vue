<template>
  <view
    class="resource-package-card"
    :class="{ 'resource-package-card--selected': selected }"
    @click.stop="$emit('click')"
  >
    <view class="resource-package-card__main">
      <text class="resource-package-card__title">{{ title }}</text>
      <view class="resource-package-card__balance" v-if="balanceValue !== '-'">
        <text class="resource-package-card__balance-label">{{ balanceLabel }}</text>
        <text class="resource-package-card__balance-value">{{ balanceValue }}</text>
      </view>
    </view>
    <view class="resource-package-card__content">
      <view class="id">{{ "资源包id：" + id }}</view>
      <view
        class="date"
        style="margin-top: 8rpx"
      >
        {{ "有效期：" + validate }}
      </view>
      <view class="extra" style="margin-top: 8rpx">
        {{ "宽带账号/接入号：" + (serialNumber || "—") }}
      </view>
      <view class="extra" style="margin-top: 8rpx">
        {{ "下单来源：" + formatOrderSource(orderSource) }}
      </view>
    </view>
    <image
      v-if="selected"
      class="resource-package-card__corner"
      src="/static/images/device/setting/result_selected.png"
      mode="aspectFit"
    />
  </view>
</template>

<script>
export default {
  name: 'ResourcePackageCard',
  props: {
    title: {
      type: String,
      default: '',
    },
    balanceLabel: {
      type: String,
      default: '可用余量',
    },
    balanceValue: {
      type: String,
      default: '',
    },
    id:{
      type: String,
      default: '',
    },
    validate:{
      type: String,
      default: '',
    },
    serialNumber: {
      type: [String, Number],
      default: "",
    },
    orderSource: {
      type: [String, Number],
      default: "",
    },
    selected: {
      type: Boolean,
      default: false,
    },
  },
  methods: {
    /** 下单来源：1=普通CBSS，2=云网小微 */
    formatOrderSource(orderSource) {
      const orderSourceMap = {
        1: "普通CBSS",
        2: "云网小微",
      };
      if (!orderSource) return "—";
      return orderSourceMap[orderSource] || orderSource;
    },
  },
};
</script>

<style lang="scss" scoped>
.resource-package-card {
  position: relative;
  box-sizing: border-box;
  margin-bottom: 24rpx;
  padding: 28rpx 24rpx;
  background: #fff;
  border-radius: 16rpx;
  border: 2rpx solid #e8eaed;
  overflow: hidden;

  &--selected {
    border-color: #436fff;
  }

  &__main {
    display: flex;
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    padding-right: 36rpx;
  }

  &__title {
    flex: 1;
    padding-right: 24rpx;
    font-size: 30rpx;
    font-weight: 500;
    color: #222;
    line-height: 42rpx;
  }

  &__balance {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    flex-shrink: 0;
  }

  &__balance-label {
    font-size: 22rpx;
    color: #999;
    line-height: 32rpx;
    margin-bottom: 4rpx;
  }

  &__balance-value {
    font-size: 34rpx;
    font-weight: 600;
    color: #436fff;
    line-height: 40rpx;
  }

  &__corner {
    position: absolute;
    right: -2rpx;
    bottom: -2rpx;
    width: 50rpx;
    height: 48rpx;
  }
  &__content {
    width: 100%;
    margin-top: 28rpx;
    .id,
    .date,
    .extra {
      opacity: 0.6;
      font-weight: 400;
      font-size: 28rpx;
      color: #222222;
    }
  }
}
</style>
