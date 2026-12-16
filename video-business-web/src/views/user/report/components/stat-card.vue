<template>
  <div class="rp-stat-card">
    <span
      class="rp-sc-ic"
      :class="tone"
    >{{ icon }}</span>
    <div class="rp-sc-body">
      <div class="rp-sc-k">{{ label }}</div>
      <div class="rp-sc-v">
        {{ value }}<span v-if="unit">{{ unit }}</span>
      </div>
      <div
        v-if="note"
        class="rp-sc-d"
      >
        {{ note }}
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: "ReportStatCard",
  props: {
    label: { type: String, default: "" },
    value: { type: [String, Number], default: "—" },
    unit: { type: String, default: "" },
    note: { type: String, default: "" },
    icon: { type: String, default: "" },
    tone: {
      type: String,
      default: "blue",
      validator: (val) => ["blue", "teal", "orange", "purple"].indexOf(val) >= 0,
    },
  },
};
</script>
