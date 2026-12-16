<template>
  <view class="ai-warning-tabs">
    <view
      v-for="item in tabs"
      :key="item.key"
      class="tab-item"
      :class="{ active: activeTab === item.key }"
      @click="onTabClick(item.key)"
    >
      <text>{{ item.label }}</text>
      <view v-if="activeTab === item.key" class="active-line"></view>
    </view>
  </view>
</template>

<script>
export default {
  name: "AiWarningTabs",
  props: {
    activeTab: {
      type: String,
      default: "list",
    },
  },
  data() {
    return {
      tabs: [
        { key: "list", label: "AI预警列表" },
        { key: "report", label: "AI算法报表" },
      ],
    };
  },
  methods: {
    onTabClick(key) {
      if (key === this.activeTab) return;
      this.$emit("change", key);
    },
  },
};
</script>

<style scoped lang="scss">
.ai-warning-tabs {
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: space-around;

  .tab-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 100%;
    position: relative;
    font-size: 28rpx;
    color: #666666;

    &.active {
      color: #4c72f7;
      font-weight: 600;
    }

    .active-line {
      position: absolute;
      bottom: 0;
      width: 48rpx;
      height: 4rpx;
      background-color: #4c72f7;
      border-radius: 2rpx;
    }
  }
}
</style>
