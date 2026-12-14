<template>
  <u-modal
    :show="show"
    :showConfirmButton="false"
    title=""
    class="activate-pw-bg"
  >
    <view
      class="active-password-content"
      @touchmove.stop.prevent
    >
      <view style="height: 240rpx;" />
      <view class="content-title">
        <image
          src="@/static/images/device/activate-pw-title.png"
          class="content-title-icon"
        />
      </view>
      <view class="content-password">
        <text class="password">{{ password }}</text>
        <image
          src="@/static/images/device/activate-pw-copy.png"
          class="password-copy-icon"
          @click.stop="onCopy"
        />
      </view>
      <view class="content-tooltip-text">
        此为新款设备默认激活密码。若设备状态显示‘未激活’，请使用品牌官方工具进行自主激活
      </view>
      <view class="content-footer">
        <u-button
          color="#436FFF"
          text="我知道了"
          @click="$emit('close')"
        />
      </view>
    </view>
  </u-modal>
</template>

<script>
export default {
  name: 'ActivatePasswordModal',
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    password: {
      type: String,
      default: '',
    },
  },
  methods: {
    onCopy() {
      if (!this.password) return;
      uni.setClipboardData({
        data: this.password,
        success() {
          uni.showToast({
            title: '复制成功',
            icon: 'success',
          });
        },
        fail(err) {
          console.log('复制失败：', err);
        },
      });
    },
  },
};
</script>

<style scoped lang="scss">
.activate-pw-bg {
  ::v-deep .u-popup__content {
    background-color: transparent;
    .u-modal {
      background-image: url(@/static/images/device/activate-pw-bg.png);
      background-size: 100% 100%;
    }
  }
}
.active-password-content {
  min-height: 672rpx;
  width: 100%;
  .content-title {
    padding-bottom: 32rpx;
    display: flex;
    justify-content: center;
    .content-title-icon {
      width: 280rpx;
      height: 44rpx;
    }
  }
  .content-password {
    display: flex;
    justify-content: center;
    align-items: center;
    gap: 8rpx;
    padding: 16rpx 32rpx;
    font-size: 32rpx;
    background: #ffffff;
    border: 2rpx solid #cecece;
    border-radius: 8rpx;
    .password {
      color: #222222;
      font-weight: 500;
    }
    .password-copy-icon {
      width: 40rpx;
      height: 40rpx;
    }
  }
  .content-tooltip-text {
    padding: 16rpx 0 32rpx 0;
    font-weight: 400;
    font-size: 12px;
    color: #4c505c;
    letter-spacing: 0;
    margin-top: 16rpx;
  }
  .content-footer {
    font-size: 24rpx;
    color: #222222;
  }
}
</style>
