<!--
 - @author likj36
 - @time 2024/8/28
 - @description 退出登录弹窗
-->
<template>
  <u-popup
    :show="show"
    :style="{
      '--safe-area-inset-bottom': safeAreaInsetsBottom,
    }"
    :duration="duration"
  >
    <view class="logout-content">
      <view class="box">
        <view class="piece" />
        <view class="tips">确定要退出当前账号？</view>
        <view
          class="btn"
          @click="$emit('confirm')"
        >
          退出登录
        </view>
      </view>
      <u-button @click="$emit('cancel')">取消</u-button>
    </view>
  </u-popup>
</template>

<script>
export default {
  name: "logout-popup",
  props: {
    // 是否显示
    show: {
      type: Boolean,
      default: false,
    },
    // 显示时间 ms
    duration: {
      type: Number,
      default: 300,
    },
  },
  computed: {
    safeAreaInsetsBottom() {
      return this.$store.state.system.safeAreaInsetsBottom;
    },
  },
};
</script>

<style scoped lang="scss">
$font-size: 30rpx;

.u-popup ::v-deep {
  flex: initial;
  .u-popup__content {
    padding: 0 32rpx calc(88rpx - calc(var(--safe-area-inset-bottom) * 1rpx)) 32rpx;
    background-color: transparent;
    .logout-content {
      .box {
        margin-bottom: 12rpx;
        display: flex;
        flex-direction: column;
        align-items: center;
        height: 292rpx;
        background: #ffffff;
        box-shadow: 0 8rpx 12rpx 0 #00000005;
        border-radius: 16rpx;
        padding: 16rpx 32rpx;
        .piece {
          width: 128rpx;
          height: 8rpx;
          background: #d4d8e6;
          border-radius: 4rpx;
        }
        .tips {
          margin: 60rpx 0 46rpx 0;
          font-weight: 400;
          font-size: $font-size;
          color: #8c91a1;
        }
        .btn {
          text-align: center;
          width: 100%;
          border-top: 2rpx solid rgba(#8c91a1, 0.2);
          padding: 32rpx 0;
          font-weight: 500;
          font-size: $font-size;
          color: #ff4e4e;
        }
      }
      .u-button {
        width: 100%;
        height: 112rpx;
        background: #ffffff;
        box-shadow: 0 8rpx 12rpx 0 #00000005;
        border-radius: 16rpx;

        font-weight: 500;
        font-size: $font-size;
        color: #588df4;
      }
    }
  }
}
</style>
