<template>
  <view class="record-tabs">
    <view
      v-for="item in tabs"
      :key="item.key"
      class="record-tab-item"
      :class="{ active: value === item.key }"
      @click="onTabClick(item.key)"
    >
      <text>{{ item.label }}</text>
      <view v-if="value === item.key" class="record-tab-line"></view>
    </view>
  </view>
</template>

<script>
export default {
  name: "CompRecordTabs",
  props: {
    tabs: {
      type: Array,
      default: () => [],
    },
    value: {
      type: String,
      default: "playback",
    },
  },
  methods: {
    onTabClick(key) {
      if (this.value === key) return;
      this.$emit("input", key);
      this.$emit("change", key);
    },
  },
};
</script>

<style scoped lang="scss">
.record-tabs {
  display: flex;
  align-items: center;
  justify-content: space-around;
  height: 88rpx;
  border-bottom: 1rpx solid #f2f4f7;
  flex-shrink: 0;

  .record-tab-item {
    position: relative;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 100%;
    font-size: 28rpx;
    color: #666666;

    &.active {
      color: #4c72f7;
      font-weight: 600;
    }

    .record-tab-line {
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
