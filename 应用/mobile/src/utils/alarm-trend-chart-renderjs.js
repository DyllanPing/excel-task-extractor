import * as echarts from "echarts";

const CHART_ID = "alarmTrendChart";
const MAX_INIT_RETRY = 20;
const INIT_RETRY_DELAY = 50;

function isValidOption(option) {
  return option && option.series && option.series.length;
}

export default {
  data() {
    return {
      chartContext: null,
      lastOption: null,
    };
  },
  methods: {
    getChartElement() {
      return document.getElementById(CHART_ID);
    },
    resolveChartSize(el) {
      el.style.width = "100%";
      el.style.boxSizing = "border-box";

      const parent = el.parentElement;
      if (parent) {
        parent.style.width = "100%";
        parent.style.boxSizing = "border-box";
      }

      const width = parent?.clientWidth || el.clientWidth || window.innerWidth;
      const height = el.clientHeight || el.offsetHeight;

      return {
        width: Math.max(width, 1),
        height: Math.max(height, 1),
      };
    },
    observeChartResize(el) {
      if (typeof ResizeObserver === "undefined") return;

      if (this._resizeObserver) {
        this._resizeObserver.disconnect();
      }

      this._resizeObserver = new ResizeObserver((entries) => {
        if (!this.chartContext) return;
        const entry = entries[0];
        if (!entry) return;

        const { width, height } = entry.contentRect;
        if (width > 0 && height > 0) {
          this.chartContext.resize({ width, height });
        }
      });
      this._resizeObserver.observe(el);
    },
    paintChart(option, retry = 0) {
      if (!isValidOption(option)) return;

      const el = this.getChartElement();
      if (!el) {
        if (retry < MAX_INIT_RETRY) {
          setTimeout(() => this.paintChart(option, retry + 1), INIT_RETRY_DELAY);
        }
        return;
      }

      const { width, height } = this.resolveChartSize(el);
      if ((width === 0 || height === 0) && retry < MAX_INIT_RETRY) {
        setTimeout(() => this.paintChart(option, retry + 1), INIT_RETRY_DELAY);
        return;
      }

      this.lastOption = option;

      if (!this.chartContext) {
        this.chartContext = echarts.init(el, null, { width, height });
        this.chartContext.setOption(option, true);
        this.observeChartResize(el);
      } else {
        this.chartContext.setOption(option, false);
        this.chartContext.resize({ width, height });
      }
    },
    update(newVal) {
      try {
        this.paintChart(newVal);
      } catch (error) {
        console.error("报警趋势图渲染失败", error);
      }
    },
    onRenderTrigger() {
      this.paintChart(this.option || this.lastOption);
    },
    tryInitialRender() {
      if (this.lastOption && this.chartContext) return;
      this.paintChart(this.option);
    },
  },
  mounted() {
    this._resizeHandler = () => {
      this.chartContext && this.chartContext.resize();
    };
    window.addEventListener("resize", this._resizeHandler);

    // change:option 首次绑定时不会触发，需在 mounted 后补一次渲染
    setTimeout(() => this.tryInitialRender(), INIT_RETRY_DELAY);
  },
  beforeDestroy() {
    if (this._resizeObserver) {
      this._resizeObserver.disconnect();
      this._resizeObserver = null;
    }
    if (this._resizeHandler) {
      window.removeEventListener("resize", this._resizeHandler);
    }
    if (this.chartContext) {
      this.chartContext.dispose();
      this.chartContext = null;
    }
    this.lastOption = null;
  },
};
