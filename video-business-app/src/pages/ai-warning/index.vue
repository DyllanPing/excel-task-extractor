<template>
  <view class="ai-warning-container">
    <view class="page-header">
      <view class="header">
        <text class="header-title">AI预警</text>
      </view>
      <ai-warning-tabs :activeTab="currentTab" @change="onTabChange" />
    </view>

    <view class="page-content">
      <view class="tab-body" v-show="currentTab === 'list'">
        <ai-warning-list-content />
      </view>

      <view class="tab-body" v-show="currentTab === 'report'">
        <ai-algorithm-report-content />
      </view>
    </view>
  </view>
</template>

<script>
import AiWarningTabs from "./components/ai-warning-tabs.vue";
import AiWarningListContent from "./components/ai-warning-list-content.vue";
import AiAlgorithmReportContent from "./components/ai-algorithm-report-content.vue";

export default {
  name: "AiWarning",
  components: {
    AiWarningTabs,
    AiWarningListContent,
    AiAlgorithmReportContent,
  },
  data() {
    return {
      currentTab: "list",
    };
  },
  onLoad(options) {
    if (options.tab === "report") {
      this.currentTab = "report";
    }
  },
  onShow() {
    const tab = uni.getStorageSync("aiWarningActiveTab");
    if (tab) {
      this.currentTab = tab;
      uni.removeStorageSync("aiWarningActiveTab");
    }
  },
  methods: {
    onTabChange(key) {
      this.currentTab = key;
    },
  },
};
</script>

<style scoped lang="scss">
.ai-warning-container {
  width: 100%;
  height: 100vh;
  background: transparent url("~@/static/images/serve/background.png")
  center/100% 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.page-header {
  flex-shrink: 0;
  height: calc(var(--status-bar-height) + 184rpx);
  box-sizing: border-box;
}

.header {
  position: relative;
  width: 100%;
  height: calc(96rpx + var(--status-bar-height));
  padding: calc(26rpx + var(--status-bar-height)) 112rpx 26rpx;
  box-sizing: border-box;
  text-align: center;
}

.header-back {
  position: absolute;
  left: 40rpx;
  width: 48rpx;
  height: 48rpx;
}

.header-title {
  width: 100%;
  height: 44rpx;
  line-height: 44rpx;
  font-size: 32rpx;
  color: #1e2128;
  text-align: center;
}

.page-content {
  height: calc(
    100vh - var(--status-bar-height) - 184rpx - var(--window-bottom)
  );
  overflow: hidden;
}

.tab-body {
  height: 100%;
  overflow: hidden;
}
</style>
