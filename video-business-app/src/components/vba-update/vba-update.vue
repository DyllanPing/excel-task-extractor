<!--
 - @author likj36
 - @time 2024/9/4
 - @description 更新弹窗
-->
<template>
  <vba-modal
    :showModal="isUpdate"
    title=""
    @cancel="onCancel"
    @confirm="onConfirm"
    @touchmove.native.stop.prevent
  >
    <image
      class="icon"
      src="/static/images/components/update_icon.png"
    />
    <text class="title">发现新版本</text>
    <view class="version">V{{ version }}</view>
    <text class="text">{{ text }}</text>
  </vba-modal>
</template>

<script>
import { closeRefresh } from "@/utils/common";

export default {
  name: "VbaUpdate",
  computed: {
    // 是否显示更新弹窗
    isUpdate() {
      return this.$store.state.system.isUpdate;
    },
    // 下载进度
    downloadPercent() {
      return this.$store.state.system.downloadPercent;
    },
    // 正在更新
    text() {
      return this.downloadPercent
        ? `正在更新${this.downloadPercent}`
        : "检测到存在新版本，点击“确定”后将更新并重新启动";
    },
    // 线上版本号
    version() {
      return this.$store.state.system.versionInfo.version;
    },
  },
  watch: {
    isUpdate: {
      handler(val) {
        // 如果需要更新，则关闭tabBar
        if (val) {
          uni.hideTabBar();
          // 关闭刷新功能
          closeRefresh();
        }
        // 如果不需要更新，则显示tabBar
        else {
          uni.showTabBar();
        }
      },
      immediate: true,
    },
  },
  methods: {
    /**
     * 取消
     */
    onCancel() {
      // 退出应用
      this.exitApp();
    },
    /**
     * 确定
     */
    onConfirm() {
      if (!this.downloadPercent) this.$store.dispatch("download");
    },
    /**
     * 退出应用
     */
    exitApp() {
      // #ifdef APP-PLUS
      plus.runtime.quit();
      // #endif
      // #ifdef H5
      window.close();
      // #endif
    },
  },
};
</script>

<style scoped lang="scss">
::v-deep {
  .u-modal__content {
    display: flex;
    flex-direction: column;
    align-items: center;
    background: transparent url("~@/static/images/components/update_background.png") 100% 100% / cover;
    .icon {
      width: 240rpx;
      height: 240rpx;
    }
    .title {
      font-size: 42rpx;
      color: #222222;
    }
    .version {
      opacity: 0.3;
      font-size: 24rpx;
      color: #222222;
      margin: 8rpx 0 20rpx 0;
    }
    .text {
      opacity: 0.7;
      font-size: 28rpx;
      color: #222222;
      text-align: center;
    }
  }
}
</style>
