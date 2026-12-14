<template>
  <uni-popup
    ref="popup"
    type="bottom"
    @change="onChangePopup"
  >
    <!--弹窗内容-->
    <view class="popup-container">
      <!--标题-->
      <view class="title">选择日期</view>
      <!--日历-->
      <uni-calendar
        insert
        :date="date"
        :startDate="startDate"
        :endDate="endDate"
        :lunar="false"
        :showMonth="false"
        @change="onCheckDate"
      />
      <!--确认-->
      <view class="confirm">
        <vba-button
          text="确认"
          @click="onConfirm"
        />
      </view>
    </view>
  </uni-popup>
</template>

<script>
export default {
  name: "CompCalendar",
  props: {
    // 当前时间
    date: {
      type: String,
      default: "",
    },
    // 日期选择范围-开始日期
    startDate: {
      type: String,
      default: "",
    },
    // 日期选择范围-结束日期
    endDate: {
      type: String,
      default: "",
    },
  },
  data() {
    return {
      // 选择日期
      currentDate: new Date().toISOString().substring(0, 10),
    };
  },
  methods: {
    /**
     * 打开弹窗
     */
    open() {
      this.$refs.popup.open();
    },
    /**
     * 日期选择事件
     * @param val 日期
     */
    onCheckDate(val) {
      this.currentDate = val.fulldate;
    },
    /**
     * 确认
     */
    onConfirm() {
      this.$emit("confirm", this.currentDate);
      this.$refs.popup.close();
    },
    /**
     * 弹出层组件状态发生变化触发
     * @param value 值
     */
    onChangePopup(value) {
      !value.show && uni.showTabBar();
      value.show && uni.hideTabBar();
      this.$emit("changePopup", value.show);
    },
  },
};
</script>

<style scoped lang="scss">
.popup-container {
  width: 100%;
  background-color: #ffffff;
  border-radius: 16rpx 16rpx 0 0;
  padding-top: 32rpx;
  box-sizing: border-box;
  .title {
    width: 100%;
    height: 44rpx;
    font-weight: 500;
    font-size: 32rpx;
    color: #222222;
    text-align: center;
    margin-bottom: 32rpx;
  }
  ::v-deep .uni-calendar {
    height: 700rpx;
    overflow: hidden;
    &__header {
      height: 40rpx;
      justify-content: flex-start;
      padding: 0 48rpx;
      box-sizing: border-box;
      border: none;
      &-btn-box {
        width: 36rpx;
        height: 36rpx;
        border-radius: 50%;
        border: 2rpx solid #eeeeee;
        box-sizing: border-box;
      }
      &-btn {
        width: 10rpx;
        height: 10rpx;
        border-left-width: 3rpx;
        border-left-color: #454545;
        border-top-width: 3rpx;
        border-top-color: #454545;
      }
      &-text {
        font-weight: 400;
        font-size: 28rpx;
        color: #222222;
        margin: 0 20rpx;
        line-height: 36rpx;
        position: relative;
        top: -2rpx;
      }
    }
    &__backtoday {
      width: 88rpx;
      height: 40rpx;
      border: 1rpx solid #436fff;
      border-radius: 20rpx;
      position: absolute;
      right: 48rpx;
      top: 0;
      box-sizing: border-box;
      background: transparent;
      font-weight: 400;
      font-size: 20rpx;
      color: #436fff;
      text-align: center;
      line-height: 38rpx;
      padding: 0;
    }
    &__box {
      margin-top: 56rpx;
      padding: 0 20rpx;
      box-sizing: border-box;
    }
    &__weeks {
      margin-bottom: 30rpx;
      &-day {
        height: 32rpx;
        font-weight: 400;
        font-size: 28rpx;
        color: #222222;
        line-height: 32rpx;
        border: none;
      }
      &-item {
        height: 60rpx;
        display: flex;
        justify-content: center;
      }
      &:first-child {
        margin-bottom: 12rpx;
      }
      &:last-child {
        margin-bottom: 0;
      }
    }
    &-item {
      &--disable {
        background: none;
        color: rgba(34, 34, 34, 0.3) !important;
      }
      &__weeks-box-item {
        width: 60rpx;
        height: 60rpx;
      }
      &__weeks-box-text {
        font-weight: 500;
        font-size: 28rpx;
        color: #222222;
        line-height: 32rpx;
      }
      &__weeks-box {
        flex: 0;
      }
      &--checked {
        width: 60rpx;
        border-radius: 50%;
        background: #436fff;
        color: #ffffff !important;
        text-align: center;
        opacity: 1;
      }
      &__weeks-lunar-text {
        display: none;
      }
      &--isDay {
        width: 60rpx;
        border-radius: 50%;
        background: #436fff;
        color: #ffffff !important;
        text-align: center;
        opacity: 1;
      }
    }
    &--left {
      transform: rotate(-45deg) translate(0, 2rpx);
    }
    &--right {
      transform: rotate(135deg) translate(2rpx, 2rpx);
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
