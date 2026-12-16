<template>
  <div
    ref="chart"
    class="rp-chart"
    :style="{ height: `${height}px` }"
  />
</template>

<script>
export default {
  name: "ReportChart",
  props: {
    // ECharts 配置
    option: {
      type: Object,
      default: null,
    },
    // 图表高度
    height: {
      type: Number,
      default: 300,
    },
  },
  watch: {
    option: {
      deep: true,
      handler() {
        this.render();
      },
    },
  },
  mounted() {
    this.chart = this.$echarts.init(this.$refs.chart);
    this.render();
    window.addEventListener("resize", this.resize);
  },
  beforeDestroy() {
    window.removeEventListener("resize", this.resize);
    if (this.chart) {
      this.chart.dispose();
      this.chart = null;
    }
  },
  methods: {
    render() {
      if (!this.chart || !this.option) return;
      this.chart.setOption(this.option, true);
    },
    resize() {
      if (this.chart) this.chart.resize();
    },
  },
};
</script>
