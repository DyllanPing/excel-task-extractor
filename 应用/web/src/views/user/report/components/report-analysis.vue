<template>
  <div class="rp-analysis">
    <div
      v-for="(item, index) in list"
      :key="`${item.code}-${index}`"
      class="rp-concl"
    >
      <span
        v-if="item.levelName"
        class="rp-tag"
        :class="levelTagClass(item.level)"
      >{{ item.levelName }}</span>
      {{ item.text }}
      <span
        v-if="item.basis"
        class="rp-why"
      >——依据：{{ item.basis }}</span>
      <span
        v-if="item.rule"
        class="rp-ref"
      >参考规则：{{ item.rule }}</span>
    </div>
  </div>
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
  methods: {
    levelTagClass,
  },
};
</script>
