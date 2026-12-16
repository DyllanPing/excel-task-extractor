<template>
  <div class="time-line-container">
    <div class="current-time-line"></div>
    <div
      ref="container"
      class="time-line-content"
      :class="{ 'is-dragging': isDragging }"
      :style="contentStyle"
      @mousedown.prevent="onMouseDown"
    >
      <div class="time-scale">
        <div
          v-for="hour in HOURS"
          :key="hour"
          class="time-item"
          :style="{ width: hourWidth + 'px' }"
        >
          <div class="time-label" draggable="false">{{ formatHour(hour - 1) }}</div>
          <div class="scale-lines">
            <div v-for="line in SCALES_PER_HOUR" :key="line" class="scale-line"></div>
          </div>
        </div>
      </div>
      <div class="video-block">
        <div
          v-for="item in videoBlocks"
          :key="item.id"
          class="video-block-item"
          :style="{ width: item.width + 'px', left: item.left + 'px' }"
        ></div>
      </div>
    </div>
    <div class="current-time-show">
      <span class="time">{{ displayTime }}</span>
    </div>
  </div>
</template>

<script>
import { formatTime } from "@/utils/common/index.js";

/** 每分钟像素 */
const PX_PER_MINUTE = 6;
/** 每小时刻度数（每格 10 分钟） */
const SCALES_PER_HOUR = 6;
/** 时间轴总小时数（含 24:00） */
const HOURS = 25;
/** 游标固定偏左 */
const FIXED_LEFT = 400;
/** 当天分钟数 */
const DAY_MINUTES = 24 * 60;
/** 拖动松手后的防抖 */
const SEEK_DEBOUNCE_MS = 1000;

const EVENTS = {
  UPDATE_LIST: "user::monitor::updatePlayBackList",
  PLAY_ID: "user::monitor::playCurrentVideoId",
  PLAY_END: "component::vbwPlayer::playBackEnd",
  UPDATE_PLAY: "user::monitor::progressBarUpdataPlayInfo",
};

export default {
  name: "MonitorProgressBar",
  data() {
    return {
      HOURS,
      SCALES_PER_HOUR,
      videoLineList: [],
      videoBlocks: [],
      /** 当天零点时间戳 */
      dayStartMs: 0,
      displayTime: "00:00:00",
      isDragging: false,
      /** 时间轴 left 偏移 */
      offsetLeft: FIXED_LEFT,
      /** 按下时的 pageX / left */
      dragStartX: 0,
      dragStartLeft: 0,
      seekTimer: null,
    };
  },
  computed: {
    hourWidth() {
      return PX_PER_MINUTE * 60;
    },
    totalWidth() {
      return this.hourWidth * HOURS;
    },
    minOffset() {
      return -(this.totalWidth - FIXED_LEFT);
    },
    contentStyle() {
      return {
        left: `${this.offsetLeft}px`,
        width: `${this.totalWidth}px`,
      };
    },
  },
  created() {
    this.$eventBus.$on(EVENTS.UPDATE_LIST, this.updatePlayBackList);
    this.$eventBus.$on(EVENTS.PLAY_ID, this.playCurrentVideoId);
    this.$eventBus.$on(EVENTS.PLAY_END, this.playBackEnd);
  },
  beforeDestroy() {
    this.clearSeekTimer();
    this.unbindDrag();
    this.$eventBus.$off(EVENTS.UPDATE_LIST, this.updatePlayBackList);
    this.$eventBus.$off(EVENTS.PLAY_ID, this.playCurrentVideoId);
    this.$eventBus.$off(EVENTS.PLAY_END, this.playBackEnd);
  },
  methods: {
    formatHour(h) {
      return `${String(h).padStart(2, "0")}:00`;
    },

    emitPlayInfo(payload) {
      this.$eventBus.$emit(EVENTS.UPDATE_PLAY, payload);
    },

    emitEmpty() {
      this.emitPlayInfo({ isHistory: true, isEmpty: true });
    },

    clearSeekTimer() {
      if (this.seekTimer) {
        clearTimeout(this.seekTimer);
        this.seekTimer = null;
      }
    },

    setDisplayTime(ms) {
      this.displayTime = formatTime(new Date(ms)).split(" ")[1];
    },

    clampOffset(left) {
      return Math.min(FIXED_LEFT, Math.max(this.minOffset, left));
    },

    /** 时间轴 left → 相对零点的分钟数 */
    offsetToMinutes(left = this.offsetLeft) {
      return (FIXED_LEFT - left) / PX_PER_MINUTE;
    },

    /** 相对零点的分钟数 → 时间轴 left */
    minutesToOffset(minutes) {
      return FIXED_LEFT - minutes * PX_PER_MINUTE;
    },

    /**
     * 解析当天零点
     * @param videoLineList 片段列表
     * @param dateStr yyyy-MM-dd（优先）
     */
    resolveDayStart(videoLineList, dateStr) {
      if (dateStr) {
        return new Date(`${dateStr.replace(/-/g, "/")} 00:00:00`).getTime();
      }
      const first = videoLineList[0];
      const start = new Date(first.startTime);
      const end = new Date(first.endTime);
      const endDay = new Date(end);
      endDay.setHours(0, 0, 0, 0);
      // 跨零点片段：按结束日作为当天
      if (start < endDay) return endDay.getTime();
      const startDay = new Date(start);
      startDay.setHours(0, 0, 0, 0);
      return startDay.getTime();
    },

    minutesFromDayStart(timeStr) {
      return (new Date(timeStr).getTime() - this.dayStartMs) / 60000;
    },

    /** 片段相对真实开始时间，裁剪到当天零点后的 seek 秒数 */
    getClipSeekSeconds(item) {
      if (!item?.startTime || !this.dayStartMs) return 0;
      const startMs = new Date(item.startTime).getTime();
      return startMs < this.dayStartMs
        ? Math.floor((this.dayStartMs - startMs) / 1000)
        : 0;
    },

    buildVideoBlocks(list) {
      return list.reduce((blocks, item) => {
        const startMin = Math.max(0, this.minutesFromDayStart(item.startTime));
        const endMin = Math.min(DAY_MINUTES, this.minutesFromDayStart(item.endTime));
        if (endMin <= startMin) return blocks;
        blocks.push({
          id: item.id,
          width: (endMin - startMin) * PX_PER_MINUTE,
          left: startMin * PX_PER_MINUTE,
        });
        return blocks;
      }, []);
    },

    /**
     * 更新回放列表并重绘时间轴
     * @param payload 片段数组，或 { list, date }
     */
    updatePlayBackList(payload) {
      const list = Array.isArray(payload) ? payload : payload?.list || [];
      const dateStr = Array.isArray(payload) ? null : payload?.date || null;

      this.videoLineList = list;
      this.videoBlocks = [];

      if (!list.length) {
        this.emitEmpty();
        return;
      }

      this.dayStartMs = this.resolveDayStart(list, dateStr);  // 当天的凌晨时间戳
 
      this.videoBlocks = this.buildVideoBlocks(list);
      this.offsetLeft = FIXED_LEFT;
      this.playFirstVideo();
    },

    // ——— 拖动 ———
    onMouseDown(e) {
      this.clearSeekTimer();
      this.isDragging = true;
      this.dragStartX = e.pageX;
      this.dragStartLeft = this.offsetLeft;
      document.addEventListener("mousemove", this.onMouseMove);
      document.addEventListener("mouseup", this.onMouseUp);
    },

    onMouseMove(e) {
      if (!this.isDragging) return;
      this.offsetLeft = this.clampOffset(this.dragStartLeft + e.pageX - this.dragStartX);
      const minutes = this.offsetToMinutes();
      this.setDisplayTime(this.dayStartMs + minutes * 60 * 1000);
    },

    onMouseUp() {
      this.unbindDrag();
      if (!this.isDragging) return;
      this.isDragging = false;
      if (this.offsetLeft === this.dragStartLeft) return;
      this.seekByMinutes(this.offsetToMinutes());
    },

    unbindDrag() {
      document.removeEventListener("mousemove", this.onMouseMove);
      document.removeEventListener("mouseup", this.onMouseUp);
    },

    /**
     * 按分钟定位播放片段（防抖）
     */
    seekByMinutes(minutes) {
      this.clearSeekTimer();
      this.seekTimer = setTimeout(() => {
        this.seekTimer = null;
        const lockTime = new Date(this.dayStartMs + minutes * 60 * 1000);
        const { type, ...playInfo } = this.getPlayInfoByTime(lockTime);

        this.emitPlayInfo(playInfo);
        this.setDisplayTime(lockTime.getTime());

        if (type === "first" || type === "next") {
          // 吸附到片段起点：仅对齐时间轴（播放信息已 emit）
          this.playCurrentVideoId(playInfo.id, { emitPlay: false });
        } else if (type === "last") {
          this.$message.warning("没有命中视频片段");
        }
      }, SEEK_DEBOUNCE_MS);
    },

    /**
     * 根据锁定时间确定播放片段
     * - first: 早于全部片段 → 第一个
     * - in: 落在某片段内
     * - next: 落在两片段间隙 → 下一个
     * - last: 晚于全部片段
     */
    getPlayInfoByTime(lockTime) {
      const list = this.videoLineList;
      if (!list.length) return { type: "last" };

      const first = list[0];
      const last = list[list.length - 1];

      if (lockTime < new Date(first.startTime)) {
        return {
          ...first,
          newStartTime: this.getClipSeekSeconds(first),
          type: "first",
        };
      }
      if (lockTime > new Date(last.endTime)) {
        return { type: "last" };
      }

      for (let i = 0; i < list.length; i++) {
        const item = list[i];
        const start = new Date(item.startTime);
        const end = new Date(item.endTime);

        if (lockTime >= start && lockTime <= end) {
          return {
            ...item,
            newStartTime: (lockTime - start) / 1000,
            type: "in",
          };
        }

        const next = list[i + 1];
        if (next && lockTime > end && lockTime < new Date(next.startTime)) {
          return {
            ...next,
            newStartTime: this.getClipSeekSeconds(next),
            type: "next",
          };
        }
      }

      return { type: "last" };
    },

    /**
     * 对齐时间轴并按当天裁剪起点 seek
     * @param videoId 视频 id
     * @param options.emitPlay 是否向外同步播放信息，默认 true
     */
    playCurrentVideoId(videoId, options = {}) {
      const { emitPlay = true } = options;
      const item = this.videoLineList.find((v) => v.id === videoId);
      if (!item) return;

      const seekSeconds = this.getClipSeekSeconds(item);
      const displayMs = Math.max(new Date(item.startTime).getTime(), this.dayStartMs);
      this.setDisplayTime(displayMs);

      if (emitPlay) {
        this.emitPlayInfo({ ...item, newStartTime: seekSeconds });
      }

      const block = this.videoBlocks.find((v) => v.id === videoId);
      if (block) {
        this.offsetLeft = this.clampOffset(this.minutesToOffset(block.left / PX_PER_MINUTE));
      }
    },

    playBackEnd(videoId) {
      const idx = this.videoLineList.findIndex((v) => v.id === videoId);
      if (idx < 0 || idx >= this.videoLineList.length - 1) return;
      this.playCurrentVideoId(this.videoLineList[idx + 1].id);
    },

    playFirstVideo() {
      const first = this.videoBlocks[0];
      if (!first) {
        this.emitEmpty();
        return;
      }
      this.playCurrentVideoId(first.id);
    },
  },
};
</script>

<style lang="scss" scoped>
.time-line-container {
  position: relative;
  width: 1000px;
  height: 100%;
  margin: 0 auto;
  overflow: hidden;
  background: #f7f8f9;
  background-image: linear-gradient(180deg, #989fb01a 0%, #c1d2e300 100%, #c1d2e300 100%);

  .is-dragging {
    cursor: pointer;
    transition: none;
  }

  .current-time-line {
    position: absolute;
    top: 0;
    left: 396px; // FIXED_LEFT - 4
    width: 8px;
    height: calc(100% - 12px);
    background-image: url("../../../../../assets/images/monitor/current-time-line.png");
    background-size: 100% 100%;
    z-index: 10;
  }

  .time-line-content {
    position: relative;
    bottom: -1px;
    height: calc(100% - 12px);

    .time-scale {
      position: absolute;
      bottom: 0;
      left: 0;
      width: 100%;
      height: 32px;
      display: flex;
      z-index: 1;

      .time-item {
        position: relative;
        display: flex;
        flex-direction: column;
        align-items: center;

        .time-label {
          position: absolute;
          top: -15px;
          left: 0;
          transform: translateX(-50%);
          font-size: 12px;
          font-family: PingFangSC-Regular;
          color: #646464;
          white-space: nowrap;
          user-select: none;
        }

        .scale-lines {
          display: flex;
          width: 100%;
          height: 100%;
          align-items: flex-end;

          .scale-line {
            flex: 1;
            height: 50%;
            border-left: 1px solid #646464;

            &:first-child {
              height: 100%;
            }
          }
        }
      }
    }

    .video-block {
      position: absolute;
      bottom: 0;
      left: 0;
      width: 100%;
      height: 100%;
      z-index: 10;

      &-item {
        position: absolute;
        height: 100%;
        background-color: #436fff;
        opacity: 0.5;
        border-radius: 8px;
        z-index: -1;
      }
    }
  }

  .current-time-show {
    position: relative;
    width: 100%;
    height: 10px;
    font-size: 10px;
    color: #436fff;

    .time {
      position: absolute;
      left: 399px;
      transform: translateX(-50%);
    }
  }
}
</style>
