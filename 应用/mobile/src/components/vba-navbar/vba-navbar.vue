<template>
  <!--头部导航栏-->
  <view
    class="vba-navbar"
    :style="{ '--customAlign': align, '--customBackground': background }"
  >
    <!--返回图标-->
    <image
      src="/static/images/components/navbar_back.png"
      class="icon"
      @click="onBack"
      v-if="isShowBack"
    />
    <!--文本-->
    <text class="text">
      {{ text }}
    </text>
  </view>
</template>

<script>
export default {
  name: "VbaNavbar",
  props: {
    // 文本
    text: {
      type: String,
      default: "",
    },
    // 是否显示返回按钮
    isShowBack: {
      type: Boolean,
      default: true,
    },
    // 对其形式
    align: {
      type: String,
      default: "center",
    },
    // 返回页面数
    delta: {
      type: Number,
      default: 1,
    },
    // 背景颜色
    background: {
      type: String,
      default: "#ffffff",
    },
  },
  methods: {
    /**
     * 页面回退
     */
    onBack() {
      this.$emit("back");
      // 如果没有监听back事件，则使用tab页面的navigateBack方法
      if (!this.$listeners.back) this.$tab.navigateBack(this.delta);
    },
  },
};
</script>

<style scoped lang="scss">
.vba-navbar {
  width: 100%;
  height: calc(96rpx + var(--status-bar-height));
  padding: calc(26rpx + var(--status-bar-height)) 112rpx 26rpx;
  box-sizing: border-box;
  background-color: var(--customBackground);
  position: relative;
  .icon {
    width: 48rpx;
    height: 48rpx;
    position: absolute;
    left: 40rpx;
  }
  .text {
    width: 100%;
    height: 44rpx;
    line-height: 44rpx;
    font-weight: 600;
    font-size: 32rpx;
    color: #1e2128;
    text-align: var(--customAlign);
  }
}
</style>
