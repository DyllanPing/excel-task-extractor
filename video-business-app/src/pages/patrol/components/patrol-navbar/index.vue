<template>
  <view class="patrol-navbar">
    <image
      src="/static/images/components/navbar_back.png"
      class="patrol-navbar__back"
      @click="onBack"
    />
    <text class="patrol-navbar__title">{{ title }}</text>
    <text
      class="patrol-navbar__action"
      @click="onAction"
    >
      {{ actionText }}
    </text>
  </view>
</template>

<script>
export default {
  name: "PatrolNavbar",
  props: {
    title: {
      type: String,
      default: "",
    },
    actionText: {
      type: String,
      default: "巡店记录",
    },
    actionPath: {
      type: String,
      default: "/pages/patrol/patrol-records/index",
    },
    delta: {
      type: Number,
      default: 1,
    },
  },
  methods: {
    onBack() {
      this.$emit("back");
      if (!this.$listeners.back) {
        this.$tab.navigateBack(this.delta);
      }
    },
    onAction() {
      this.$emit("action");
      if (this.actionPath) {
        this.$tab.navigateTo(this.actionPath);
      }
    },
  },
};
</script>

<style scoped lang="scss">
.patrol-navbar {
  width: 100%;
  height: calc(96rpx + var(--status-bar-height));
  padding: calc(26rpx + var(--status-bar-height)) 40rpx 26rpx;
  box-sizing: border-box;
  background-color: #ffffff;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;

  &__back {
    width: 48rpx;
    height: 48rpx;
    position: absolute;
    left: 40rpx;
    bottom: 26rpx;
  }

  &__title {
    max-width: 360rpx;
    height: 44rpx;
    line-height: 44rpx;
    font-weight: 600;
    font-size: 32rpx;
    color: #1e2128;
    text-align: center;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__action {
    position: absolute;
    right: 40rpx;
    bottom: 26rpx;
    height: 44rpx;
    line-height: 44rpx;
    font-size: 28rpx;
    color: #436fff;
  }
}
</style>
