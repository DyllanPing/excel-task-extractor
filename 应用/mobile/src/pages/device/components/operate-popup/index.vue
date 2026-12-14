<template>
  <u-popup
    :show="show"
    :overlay="false"
    :duration="duration"
  >
    <view
      class="popup-content"
      :style="{ height: tabBarHeight }"
    >
      <view
        class="popup-content__item"
        @click="$emit('delete')"
      >
        <image
          class="icon"
          src="~@/static/images/device/device_icon_delete.png"
        />
        <text class="text">删除</text>
      </view>
      <view
        class="popup-content__item"
        @click="$emit('rename')"
      >
        <image
          class="icon"
          src="~@/static/images/device/device_icon_rename.png"
        />
        <text class="text">重命名</text>
      </view>
      <view
        class="popup-content__item"
        @click="$emit('share')"
      >
        <image
          class="icon"
          src="~@/static/images/device/qrcode.svg"
        />
        <text class="text">分享二维码</text>
      </view>
    </view>
  </u-popup>
</template>

<script>
export default {
  name: 'OperatePopup',
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    duration: {
      type: Number,
      default: 300,
    },
    tabBarHeight: {
      type: String,
      default: '0px',
    },
  },
};
</script>

<style scoped lang="scss">
.popup-content {
  display: flex;
  justify-content: space-evenly;
  &__item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    .icon {
      width: 48rpx;
      height: 48rpx;
      margin-bottom: 2rpx;
    }
    .text {
      font-size: 22rpx;
      color: #222222;
      text-align: center;
      white-space: nowrap;
    }
  }
}
</style>
