<!--
 - @description 登录页顶部发版预告，橙色标签 + 横向滚动
-->
<template>
  <view
    v-if="visible"
    class="preview-bar"
  >
    <view class="preview-bar__tag">发版预告</view>
    <view class="preview-bar__track">
      <view
        class="preview-bar__scroll"
        :class="{ 'preview-bar__scroll--run': playing }"
        :style="scrollStyle"
      >
        <view
          v-for="copy in copies"
          :key="copy"
          class="preview-bar__chunk"
          :style="chunkStyle"
        >
          <text
            v-for="segment in segments"
            :key="segment.key"
            class="preview-bar__text"
            :class="{ 'preview-bar__text--highlight': segment.highlight }"
          >
            {{ segment.text }}
          </text>
        </view>
      </view>
    </view>
    <text class="preview-bar__measure">{{ measureText }}</text>
  </view>
</template>

<script>
import { getPublicPreview } from "@/api/announcement";

export default {
  name: "LoginPreviewBar",
  data() {
    return {
      visible: false,
      playing: false,
      segments: [],
      copies: [0, 1],
      scrollStyle: {},
      chunkStyle: {},
      measureTimer: null,
      measureTimes: 0,
      alive: true,
    };
  },
  computed: {
    measureText() {
      return this.segments.map((segment) => segment.text).join("");
    },
  },
  mounted() {
    this.loadPreview();
  },
  beforeDestroy() {
    this.alive = false;
    this.clearMeasureTimer();
  },
  methods: {
    /**
     * 拉取登录前公开预告，无数据或失败时不展示
     */
    async loadPreview() {
      try {
        const res = await getPublicPreview();
        if (!this.alive) return;
        const segments = this.buildSegments(res?.data);
        this.segments = segments;
        this.visible = segments.length > 0;
        this.$emit("visible-change", this.visible);
        if (this.visible) {
          this.scheduleMeasure();
        }
      } catch (e) {
        if (!this.alive) return;
        this.visible = false;
        this.$emit("visible-change", false);
      }
    },
    /**
     * 拼装「版本 + 上线时间 + 概要」
     * 上线时间单独成段，便于高亮；概要开头的时段一并高亮
     */
    buildSegments(data) {
      if (!data || typeof data !== "object" || Array.isArray(data)) return [];
      const versionText = this.formatVersion(data.version);
      const summaryRaw = String(data.summary || "").trim();
      const releaseTimeText = this.formatReleaseDate(data.releaseDate);
      const timeRangeMatch = summaryRaw.match(/^(\d{1,2}:\d{2}\s*[-~～至到]\s*\d{1,2}:\d{2})/);
      const timeRange = timeRangeMatch ? timeRangeMatch[1].replace(/\s+/g, " ").trim() : "";
      const summary = timeRangeMatch ? summaryRaw.slice(timeRangeMatch[0].length).trim() : summaryRaw;
      const highlightText = [releaseTimeText, timeRange].filter(Boolean).join(" ");
      const segments = [];
      if (versionText && highlightText) {
        segments.push({
          key: "prefix",
          text: `商企视界${versionText} 将于 `,
          highlight: false,
        });
      } else if (versionText) {
        segments.push({
          key: "prefix",
          text: versionText,
          highlight: false,
        });
      } else if (highlightText) {
        segments.push({
          key: "prefix",
          text: "将于 ",
          highlight: false,
        });
      }
      if (highlightText) {
        segments.push({
          key: "time",
          text: highlightText,
          highlight: true,
        });
      }
      if (summary) {
        segments.push({
          key: "summary",
          text: segments.length ? ` ${summary}` : summary,
          highlight: false,
        });
      }
      return segments;
    },
    /**
     * 数字版本补 V，已带 V 的规范成大写
     */
    formatVersion(version) {
      const text = String(version || "").trim();
      if (!text) return "";
      if (/^v\d/i.test(text)) return `V${text.slice(1)}`;
      if (/^\d/.test(text)) return `V${text}`;
      return text;
    },
    /**
     * 上线日期展示为 M月D日，带时间时附上 HH:mm
     */
    formatReleaseDate(value) {
      const text = String(value || "").trim();
      if (!text) return "";
      const matched = text.match(/^(\d{4})-(\d{1,2})-(\d{1,2})(?:[ T](\d{1,2}):(\d{2}))?/);
      if (!matched) return text;
      const dateText = `${Number(matched[2])}月${Number(matched[3])}日`;
      if (!matched[4]) return dateText;
      const hour = String(matched[4]).padStart(2, "0");
      return `${dateText} ${hour}:${matched[5]}`;
    },
    scheduleMeasure() {
      this.$nextTick(() => {
        this.clearMeasureTimer();
        this.measureTimer = setTimeout(() => {
          this.measureAndPlay();
        }, 60);
      });
    },
    /**
     * 按文案宽度计算滚动距离，两段相同内容首尾相接循环
     */
    measureAndPlay() {
      if (!this.alive || !this.visible) return;
      const query = uni.createSelectorQuery().in(this);
      query.select(".preview-bar__measure").boundingClientRect();
      query.exec((rects) => {
        if (!this.alive) return;
        const measure = rects && rects[0];
        const textWidth = measure && measure.width ? measure.width : 0;
        if (!textWidth) {
          this.retryMeasure();
          return;
        }
        const gap = uni.upx2px(120);
        const chunkWidth = Math.ceil(textWidth + gap);
        const duration = Math.max(Math.round(chunkWidth / 40), 8);
        this.chunkStyle = {
          width: `${chunkWidth}px`,
        };
        this.scrollStyle = {
          width: `${chunkWidth * 2}px`,
          animationDuration: `${duration}s`,
        };
        this.playing = true;
      });
    },
    retryMeasure() {
      if (this.measureTimes >= 3) return;
      this.measureTimes += 1;
      this.clearMeasureTimer();
      this.measureTimer = setTimeout(() => {
        this.measureAndPlay();
      }, 120);
    },
    clearMeasureTimer() {
      if (this.measureTimer) {
        clearTimeout(this.measureTimer);
        this.measureTimer = null;
      }
    },
  },
};
</script>

<style lang="scss" scoped>
.preview-bar {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  z-index: 3;
  display: flex;
  flex-direction: row;
  align-items: center;
  box-sizing: border-box;
  height: calc(var(--status-bar-height) + 64rpx);
  padding: var(--status-bar-height) 24rpx 0 32rpx;
  background: #E8F3FF;
  &__tag {
    flex-shrink: 0;
    margin-right: 16rpx;
    padding: 0 12rpx;
    height: 36rpx;
    border-radius: 8rpx;
    background: #436FFF;
    color: #ffffff;
    font-size: 22rpx;
    font-weight: 600;
    line-height: 36rpx;
    white-space: nowrap;
  }
  &__track {
    flex: 1;
    min-width: 0;
    height: 40rpx;
    overflow: hidden;
  }
  &__scroll {
    display: flex;
    flex-direction: row;
    flex-wrap: nowrap;
    align-items: center;
    height: 40rpx;
  }
  &__scroll--run {
    animation-name: login-preview-marquee;
    animation-timing-function: linear;
    animation-iteration-count: infinite;
  }
  &__chunk {
    display: flex;
    flex-direction: row;
    flex-shrink: 0;
    align-items: center;
    box-sizing: border-box;
    height: 40rpx;
    padding-right: 120rpx;
    overflow: hidden;
  }
  &__text {
    flex-shrink: 0;
    font-size: 26rpx;
    font-weight: 400;
    line-height: 40rpx;
    color: #1e2128;
    white-space: nowrap;
  }
  &__text--highlight {
    color: #436FFF;
  }
  &__measure {
    position: fixed;
    left: -9999px;
    top: 0;
    font-size: 26rpx;
    font-weight: 400;
    line-height: 40rpx;
    white-space: nowrap;
    visibility: hidden;
    pointer-events: none;
  }
}

</style>
