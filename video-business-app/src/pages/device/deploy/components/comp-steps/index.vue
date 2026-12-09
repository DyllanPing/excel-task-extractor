<template>
  <!--步骤条-->
  <view class="comp-steps">
    <view
      class="item"
      v-for="(item, index) in options"
      :key="index"
    >
      <!--图标-->
      <image
        :src="getStepIcon(index)"
        class="item-icon"
      />
      <!--文字-->
      <text
        class="item-label"
        :style="{ color: getStepColor(index) }"
      >
        {{ item }}
      </text>
      <!--横线-->
      <view
        class="item-line"
        :style="{ borderColor: getStepBorderColor(index) }"
        v-if="index < options.length - 1"
      />
    </view>
  </view>
</template>

<script>
export default {
  name: "CompSteps",
  props: {
    // 当前处于第几步
    current: {
      type: Number,
      default: 0,
    },
    // 配置项
    options: {
      type: Array,
      default: () => [],
    },
  },
  data() {
    return {
      // 步骤平常图标
      IMAGE_STEP_NORMAL: "/static/images/device/deploy/icon_step_normal.png",
      // 步骤激活图标
      IMAGE_STEP_ACTIVE: "/static/images/device/deploy/icon_step_active.png",
      // 步骤选中图标
      IMAGE_STEP_CURRENT: "/static/images/device/deploy/icon_step_current.png",
    };
  },
  methods: {
    /**
     * 步骤图标
     * @param index 序号
     */
    getStepIcon(index) {
      if (index === this.current) return this.IMAGE_STEP_CURRENT;
      if (index < this.current) return this.IMAGE_STEP_ACTIVE;
      return this.IMAGE_STEP_NORMAL;
    },
    /**
     * 步骤文字颜色
     * @param index 序号
     */
    getStepColor(index) {
      if (index <= this.current) return "#436FFF";
      return "#C5CAD8";
    },
    /**
     * 步骤条颜色
     * @param index 序号
     */
    getStepBorderColor(index) {
      if (index < this.current) return "#436FFF";
      return "rgba(197, 202, 216, 0.6)";
    },
  },
};
</script>

<style scoped lang="scss">
.comp-steps {
  width: 100%;
  height: 112rpx;
  padding: 14rpx 119rpx 24rpx;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  // background-color: #ffffff;
  .item {
    height: 72rpx;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    margin-right: 100rpx;
    position: relative;
    &-icon {
      width: 24rpx;
      height: 24rpx;
      margin-bottom: 12rpx;
    }
    &-label {
      height: 36rpx;
      font-weight: 400;
      font-size: 26rpx;
    }
    &-line {
      width: 148rpx;
      height: 2rpx;
      border-width: 2rpx;
      border-style: dashed;
      box-sizing: border-box;
      position: absolute;
      top: 12rpx;
      left: 80rpx;
    }
    &:last-child {
      margin-right: 0;
    }
  }
}
</style>
