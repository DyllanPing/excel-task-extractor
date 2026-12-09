<template>
  <!--用户权限选择-->
  <uni-popup
    ref="picker"
    type="bottom"
  >
    <view class="picker-content">
      <!--标题-->
      <view class="picker-content-title">用户权限</view>
      <!--关闭按钮-->
      <view
        class="picker-content-close"
        @click="onClose"
      >
        <image
          src="@/static/images/device/deploy/icon_close.png"
          class="icon"
        />
      </view>
      <!--选择器-->
      <picker-view
        class="picker-content-pick"
        indicator-class="active-item"
        :value="value"
        @change="onChange"
      >
        <!--类型-->
        <picker-view-column>
          <view
            class="item"
            v-for="(item, index) in options"
            :key="index"
          >
            {{ item.dictValue }}
          </view>
        </picker-view-column>
      </picker-view>
      <!--确认按钮-->
      <view class="picker-content-confirm">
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
  name: "PermissionPicker",
  data() {
    return {
      // 值
      value: [0],
    };
  },
  computed: {
    // 选项
    options() {
      return this.$store.getters.permissionList.filter((item) => item.dictCode !== "0");
    },
  },
  methods: {
    /**
     * 打开弹窗
     */
    open() {
      this.$refs.picker.open();
    },
    /**
     * 关闭
     */
    onClose() {
      this.$refs.picker.close();
    },
    /**
     * picker-view选择事件
     * @param val 值
     */
    onChange(val) {
      this.value = val.detail.value;
    },
    /**
     * 确认
     */
    onConfirm() {
      this.$emit("confirm", this.options[this.value[0]]);
      this.onClose();
    },
  },
};
</script>

<style scoped lang="scss">
.picker-content {
  width: 100%;
  height: 518rpx;
  background-color: #ffffff;
  border-radius: 16rpx 16rpx 0 0;
  padding-top: 32rpx;
  box-sizing: border-box;
  position: relative;
  &-title {
    width: 100%;
    height: 44rpx;
    text-align: center;
    line-height: 44rpx;
    font-weight: 600;
    font-size: 32rpx;
    color: #222222;
    margin-bottom: 24rpx;
  }
  &-close {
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
    .icon {
      width: 24rpx;
      height: 24rpx;
    }
  }
  &-pick {
    width: 100%;
    height: 290rpx;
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
  &-confirm {
    width: 100%;
    height: 128rpx;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 #0000000a;
    padding: 16rpx 40rpx;
    box-sizing: border-box;
  }
}
</style>
