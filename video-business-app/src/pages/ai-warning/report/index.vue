<template>
  <view class="ai-report-page">
    <view class="page-header">
      <ai-warning-tabs activeTab="report" @change="onTabChange" />
    </view>
    <view class="report-body">
      <ai-algorithm-report-content />
    </view>
  </view>
</template>

<script>
import AiWarningTabs from "../components/ai-warning-tabs.vue";
import AiAlgorithmReportContent from "../components/ai-algorithm-report-content.vue";

export default {
  name: "AiAlgorithmReport",
  components: {
    AiWarningTabs,
    AiAlgorithmReportContent,
  },
  methods: {
    onTabChange(key) {
      if (key === "list") {
        uni.setStorageSync("aiWarningActiveTab", "list");
        this.$tab.switchTab("/pages/ai-warning/index");
      }
    },
  },
};
</script>

<style scoped lang="scss">
.ai-report-page {
  width: 100%;
  min-height: 100vh;
  background-color: #f5f7f9;
  display: flex;
  flex-direction: column;
}

.page-header {
  padding-top: var(--status-bar-height);
  background-color: #ffffff;
}

.report-body {
}
</style>
