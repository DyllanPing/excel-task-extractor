<template>
  <!--时间选择器-->
  <uni-popup
    ref="popup"
    type="bottom"
  >
    <!--弹窗内容-->
    <view class="popup-container">
      <!--标题-->
      <view class="title">{{ subtitle }}</view>
      <!--副标题-->
      <view class="subtitle">选择时间</view>
      <!--关闭按钮-->
      <view
        class="close"
        @click="onClose"
      >
        <image
          src="/static/images/device/deploy/icon_close.png"
          class="close-icon"
        />
      </view>
      <picker-view
        class="picker-view"
        indicator-class="active-item"
        :value="value"
        @change="onChange"
      >
        <!--星期-->
        <picker-view-column>
          <view
            class="item"
            v-for="(item, index) in weeks"
            :key="index"
          >
            {{ item }}
          </view>
        </picker-view-column>
        <!--时段-->
        <picker-view-column>
          <view
            class="item"
            v-for="(item, index) in periods"
            :key="index"
          >
            {{ item }}
          </view>
        </picker-view-column>
        <!--小时-->
        <picker-view-column>
          <view
            class="item"
            v-for="(item, index) in hours"
            :key="index"
          >
            {{ item < 10 ? "0" + item : item }}时
          </view>
        </picker-view-column>
        <!--分钟-->
        <picker-view-column>
          <view class="item">00分</view>
        </picker-view-column>
      </picker-view>
      <!--确认-->
      <view class="confirm">
        <vba-button
          :text="text"
          @click="onConfirm"
        />
      </view>
    </view>
  </uni-popup>
</template>

<script>
export default {
  name: "CompTimePicker",
  data() {
    return {
      // 下一步
      STATIC_NEXT_LABEL: "下一步",
      // 副标题
      subtitle: "",
      // 按钮文本
      text: "",
      // 原始星期数据
      STATIC_ORIGIN_WEEKS: ["周一", "周二", "周三", "周四", "周五", "周六", "周日"],
      // 星期
      weeks: [],
      // 时段
      periods: ["上午", "下午"],
      // 小时
      hours: Array.from({ length: 13 }, (_, index) => index),
      // 值
      value: [0, 0, 0],
      // 第一次选择的值
      beforeValue: "",
      // 第二次选择的值
      afterValue: "",
    };
  },
  methods: {
    /**
     * 打开弹窗
     */
    open() {
      this.subtitle = "起始时间";
      this.text = this.STATIC_NEXT_LABEL;
      this.weeks = [...this.STATIC_ORIGIN_WEEKS];
      this.value = [0, 0, 0];
      this.beforeValue = "";
      this.afterValue = "";
      this.$refs.popup.open();
    },
    /**
     * 确认
     */
    onConfirm() {
      if (this.text === this.STATIC_NEXT_LABEL) {
        this.text = "确认";
        this.subtitle = "终止时间";
        this.weeks = [this.STATIC_ORIGIN_WEEKS[this.value[0]]];
      } else {
        this.$emit("confirm", {
          week: this.weeks[0],
          startTime: Math.min(this.beforeValue, this.afterValue),
          endTime: Math.max(this.beforeValue, this.afterValue),
        });
        this.$refs.popup.close();
      }
    },
    /**
     * picker-view选择事件
     * @param val 值
     */
    onChange(val) {
      // 如果第一个值大于0，则加上12小时
      this.value = val.detail.value;
      const value = val.detail.value[1] > 0 ? 12 + val.detail.value[2] : val.detail.value[2];
      if (this.text === this.STATIC_NEXT_LABEL) {
        this.beforeValue = value;
      } else {
        this.afterValue = value;
      }
    },
    /**
     * 关闭
     */
    onClose() {
      this.$refs.popup.close();
    },
  },
};
</script>

<style scoped lang="scss">
.popup-container {
  width: 100%;
  height: 614rpx;
  background-color: #ffffff;
  border-radius: 16rpx 16rpx 0 0;
  padding-top: 32rpx;
  box-sizing: border-box;
  position: relative;
  .title {
    width: 100%;
    height: 44rpx;
    text-align: center;
    line-height: 44rpx;
    font-weight: 500;
    font-size: 32rpx;
    color: #222222;
  }
  .subtitle {
    width: 100%;
    height: 34rpx;
    text-align: center;
    line-height: 34rpx;
    margin-top: 4rpx;
    margin-bottom: 24rpx;
    font-weight: 500;
    font-size: 24rpx;
    color: #222222;
  }
  .close {
    width: 52rpx;
    height: 52rpx;
    background-color: rgba(34, 34, 34, 0.1);
    border-radius: 50%;
    position: absolute;
    top: 28rpx;
    right: 28rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    &-icon {
      width: 24rpx;
      height: 24rpx;
    }
  }
  .picker-view {
    width: 100%;
    height: 348rpx;
    padding: 0 46.5rpx;
    box-sizing: border-box;
    .item {
      text-align: center;
      height: 90rpx;
      line-height: 90rpx;
    }
    ::v-deep .active-item {
      height: 90rpx;
      line-height: 90rpx;
    }
  }
  .confirm {
    width: 100%;
    height: 128rpx;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 rgba(0, 0, 0, 0.04);
    padding: 16rpx 40rpx;
    box-sizing: border-box;
  }
}
</style>
