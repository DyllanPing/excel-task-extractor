<template>
  <view
    class="source-bag"
    :style="sourceItem.isSelected ? 'border: 2px solid #436FFF;' : ''"
    @click="onSelectSourceBag"
  >
    <view class="source-bag__title">
      <view class="name">{{ sourceItem.name }}</view>
      <view class="usage">
        <text class="usage-label">可用余量：</text>
        <text class="usage-count">{{ sourceItem.status }}</text>
      </view>
    </view>
    <view class="source-bag__content">
      <view class="id">{{ "资源包id：" + sourceItem.id }}</view>
      <view
        class="date"
        style="margin-top: 8rpx"
      >
        {{ "有效期：" + sourceItem.validate }}
      </view>
      <view class="extra" style="margin-top: 8rpx">
        {{ "宽带账号/接入号：" + (sourceItem.serialNumber || "—") }}
      </view>
      <view class="extra" style="margin-top: 8rpx">
        {{ "下单来源：" + formatOrderSource(sourceItem.orderSource) }}
      </view>
    </view>
    <image
      v-if="sourceItem.isSelected"
      class="icon"
      src="/static/images/device/setting/result_selected.png"
    />
  </view>
</template>

<script>
export default {
  name: "SourceBag",
  props: {
    // 资源包
    sourceItem: {
      type: Object,
      default: () => {},
    },
    // 选中资源包编号
    currentResourceId: {
      type: String,
      default: "",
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
    /**
     * 选择资源包
     */
    onSelectSourceBag() {
      const use = Number(this.sourceItem.status.split("/")[0]);
      const total = Number(this.sourceItem.status.split("/")[1]);
      //使用量少于总量或者为编辑时所选资源包才触发事件
      if (use != '0' || this.currentResourceId === this.sourceItem.id) {
        this.$emit("selectSourceBag", this.sourceItem);
      }
    },
  },
};
</script>

<style lang="scss" scoped>
.source-bag {
  display: flex;
  flex-direction: column;
  position: relative;
  min-height: 224rpx;
  background: #ffffff;
  border-radius: 8px;
  margin-top: 16rpx;
  padding: 32rpx;
  &__title {
    display: flex;
    justify-content: space-between;
    width: 100%;
    .name {
      font-weight: 600;
      font-size: 32rpx;
      color: #222222;
      line-height: 44rpx;
    }
    .usage {
      position: absolute;
      right: 32rpx;
      top: 32rpx;
      &-label {
        font-size: 20rpx;
        color: #222222;
        line-height: 36rpx;
        opacity: 0.6;
      }
      &-count {
        font-size: 36rpx;
        color: #436fff;
        line-height: 42rpx;
      }
    }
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
  .icon {
    display: flex;
    position: absolute;
    right: -2rpx;
    bottom: -2rpx;
    width: 50rpx;
    height: 48rpx;
  }
}
</style>
