<template>
  <!--添加设备结果-->
  <view
    class="setting-result"
    :style="{
      '--nav-bar-height': navBarHeight + 'px',
    }"
  >
    <vba-navbar
      text="添加设备"
      @back="onBack"
    />
    <view class="setting-result-body">
      <!--图标-->
      <image
        :src="
          isSuccess
            ? '/static/images/device/setting/result_add_success.png'
            : '/static/images/device/setting/result_add_fail.png'
        "
        class="icon"
      />
      <!--文本-->
      <text class="text">
        {{ isSuccess ? "恭喜！添加设备成功" : "设备添加失败" }}
      </text>
      <text class="text-detail">
        {{ isSuccess ? "新增设备可前往首页管理并查看" : "建议重新绑定试试～" }}
      </text>
    </view>
    <view class="setting-result-footer">
      <vba-button
        text="完成"
        @click="onBack"
      />
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      // 添加设备是否成功
      isSuccess: true,
    };
  },
  computed: {
    navBarHeight() {
      return this.$store.state.system.navBarHeight;
    },
  },
  onLoad(options) {
    // 获取设备添加结果
    this.isSuccess = !!options.isSuccess;
  },
  methods: {
    /**
     * 返回
     */
    onBack() {
      this.$tab.reLaunch("/pages/device/index");
    },
  },
};
</script>

<style lang="scss" scoped>
.setting-result {
  width: 100%;
  height: 100%;
  background: #ffffff;
  &-body {
    height: calc(100vh - (var(--nav-bar-height) + 128rpx + var(--status-bar-height)));
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    .icon {
      width: 378rpx;
      height: 378rpx;
      margin-bottom: 48rpx;
    }
    .text {
      font-weight: 500;
      font-size: 36rpx;
      color: #222222;
      margin-bottom: 20rpx;
    }
    .text-detail {
      opacity: 0.5;
      font-weight: 400;
      font-size: 28rpx;
      color: #222222;
    }
  }
  &-footer {
    position: fixed;
    width: 100%;
    height: 128rpx;
    display: flex;
    align-items: center;
    padding: 0 40rpx;
  }
}
</style>
