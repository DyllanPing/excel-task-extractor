<template>
  <view class="report-analysis">
    <view v-if="!items.length" class="rp-state">暂无分析结论</view>
    <view
      v-for="(item, index) in items"
      :key="item.code || index"
      class="rp-analysis-item"
    >
      <view class="rp-analysis-top">
        <text class="rp-tag" :class="tagClass(item.level)">{{ item.levelName || "提示" }}</text>
      </view>
      <view class="rp-analysis-text">{{ item.text }}</view>
      <view v-if="item.basis" class="rp-analysis-meta">依据：{{ item.basis }}</view>
      <view v-if="item.rule" class="rp-analysis-meta">参考规则：{{ item.rule }}</view>
    </view>
  </view>
</template>

<script>
import { levelTagClass } from "../utils";

export default {
  name: "ReportAnalysis",
  props: {
    list: {
      type: Array,
      default: () => [],
    },
  },
  computed: {
    items() {
      return this.list || [];
    },
  },
  methods: {
    tagClass(level) {
      return levelTagClass(level);
    },
  },
};
</script>

<style scoped lang="scss">
@import "../report.scss";
</style>
