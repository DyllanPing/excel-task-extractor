<template>
  <view class="device-header">
    <view class="right">
      <view class="operate">
        <text class="operate-respects">{{ respects }}</text>
        <view
          class="operate-group"
          @click="$emit('show-group')"
        >
          <u-icon
            name="grid"
            color="#fff"
            size="18"
            class="icon-grid"
          />
          <text class="label">{{ groupName }}</text>
          <image
            src="@/static/images/statistics/icon_down.png"
            class="icon"
          />
        </view>
      </view>
      <text class="name">欢迎{{ phone }}使用{{ systemName }}～</text>
    </view>
    <view class="left">
      <view
        class="icon"
        @click="$emit('access')"
      >
        <u-icon
          bold
          name="plus"
          color="#222222"
          size="14"
        />
      </view>
    </view>
  </view>
</template>

<script>
export default {
  name: 'DeviceHeader',
  props: {
    respects: {
      type: String,
      default: '',
    },
    phone: {
      type: String,
      default: '',
    },
    systemName: {
      type: String,
      default: '',
    },
    groupName: {
      type: String,
      default: '',
    },
  },
};
</script>

<style scoped lang="scss">
.device-header {
  display: flex;
  justify-content: space-between;
  .right {
    display: flex;
    flex-direction: column;
    .operate {
      display: flex;
      align-items: center;
      &-respects {
        font-size: 48rpx;
        color: #0d0d0d;
      }
      &-group {
        height: 56rpx;
        width: 220rpx;
        background-color: #f1f6fb;
        border-radius: 28rpx;
        display: flex;
        align-items: center;
        justify-content: space-evenly;
        .label {
          font-size: 28rpx;
          color: #0d0d0d;
          font-weight: 500;
          max-width: 320rpx;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
        .icon {
          width: 32rpx;
          height: 32rpx;
        }
        .icon-grid {
          width: 40rpx;
          height: 40rpx;
          background: #436fff;
          border-radius: 20rpx;
          text-align: center;
          justify-content: center;
          align-items: center;
        }
      }
    }
    .name {
      margin-top: 16rpx;
      opacity: 0.6;
      font-size: 24rpx;
      color: #0d0d0d;
    }
  }
  .left {
    .icon {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 64rpx;
      height: 64rpx;
      background-color: #f1f6fb;
      border-radius: 50%;
      box-shadow: 0 4px 8px 0 #0000000f;
    }
  }
}
</style>
