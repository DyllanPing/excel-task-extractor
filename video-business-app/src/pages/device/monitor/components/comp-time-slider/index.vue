<template>
  <!--时间轴-->
  <view class="sva-time-slider-wrapper">
    <view class="sva-time-slider" id="sva-time-slider">
      <!--选中竖线-->
      <image
        src="/static/images/device/monitor/icon_select_line.png"
        class="select-line"
      />
      <!--可滚动视图区域-->
      <scroll-view
        class="scroll"
        :scroll-x="true"
        :scroll-left="scrollLeft"
        :show-scrollbar="false"
        scroll-with-animation
        @scroll="onScroll"
        @touchstart="onTouchStart"
      >
        <view class="scroll-wrapper">
          <!--左侧补白-->
          <view
            class="scroll-wrapper-filler"
            :style="{ width: windowWidth / 2 + 'px' }"
          />
          <!--标尺区域-->
          <view class="scroll-wrapper-container">
            <!-- 刻度点 -->
            <view class="point">
              <view
                class="point-item"
                v-for="i in intervalNumber"
                :key="i"
                :style="{
                  width: intervalWidth + 'px',
                  height: i % intervalGroupLength === 0 ? '24px' : '12px',
                }"
              />
            </view>
            <!-- 标尺数显示，长度：每格长度*个数 -->
            <view
              class="scale"
              :style="{ width: intervalNumber * intervalWidth + 'px' }"
            >
              <view
                class="scale-value scale-first"
                :style="{ width: intervalWidth + 'px' }"
              >
                00:00
              </view>

              <view
                class="scale-value"
                v-for="i in intervalNumber"
                :key="i"
                :style="{ width: '25px' }"
              >
                {{ i % 5 === 0 ? dateArr[i] : "" }}
              </view>
            </view>
            <!--存在回放视频时间段-->
            <view
              class="active"
              v-for="item in recordPositionInfoList"
              :key="item.recordId"
              :style="{
                left: item.playbackStartX + 'px',
                width: item.playbackWidth + 'px',
              }"
            >
            
            </view>
            <!-- 告警标记竖线（同时间点多告警按颜色分段） -->
            <view
              class="alarm-marker"
              v-for="item in alarmPositionList"
              :key="item.id"
              :style="{ left: item.positionX + 'px' }"
            >
              <view
                class="alarm-marker-segment"
                v-for="(seg, segIndex) in item.segments"
                :key="segIndex"
                :style="{ backgroundColor: seg.color }"
                @click.stop="onAlarmMarkerClick(seg.alarm)"
              />
            </view>
          </view>
          <!--右侧补白-->
          <view
            class="scroll-wrapper-filler"
            :style="{ width: windowWidth / 2 + 'px' }"
          />
          <view />
        </view>
      </scroll-view>
    </view>
    
    <view class="slider-time">
      {{showStartTime}}
    </view>
  </view>
</template>

<script>
import {
  secondToDate,
  dropTime,
  generateTimes,
  getMinutesWithRoundings,
  formatSeconds,
  clampTimeToDay,
} from "./index";

import { toast } from "@/plugins/message";
import { getAlgorithmColor, getAlarmAlgorithmId, isAlgorithmActive } from "@/utils/alarm-algorithm-color";

export default {
  name: "CompTimeSlider",
  props: {
    // 刻度(分钟)
    interval: {
      type: Number,
      default: 2,
    },
    // 当前播放进度
    currentTimeNum: {
      type: Number,
      default: 0,
    },
    // 录像列表
    recordList: {
      type: Array,
      default: () => [],
    },
    // 告警时间轴标记列表
    alarmTimelineList: {
      type: Array,
      default: () => [],
    },
    // 激活的告警算法 ID 列表
    activeAlgorithmIds: {
      type: Array,
      default: () => [],
    },
    // 回放日期
    replayDate: {
      type: String,
      default: "",
    },
  },
  data() {
    return {
      // 有多少间隔
      intervalNumber: 0,
      // 每个刻度的宽度 （单位px ，相对默认值）
      intervalWidth: 25,
      // 多少间隔为一组 默认 5 个间隔为一组间隔
      intervalGroupLength: 5,

      // 间隔对应的的时间数组
      dateArr: [],

      // 所有回放视频时间范围相对于x轴的位置
      recordPositionInfoList: [],

      // {
      //     "startTime": "2026-08-04 09:47:47",
      //     "endTime": "2026-08-04 09:52:51",
      //     "recordUrl": "JdjA98y960P0rplCxFThgVQkTp/hOumoC54p1UCZXtQO0p3wYeQaCqukc1bsJi6dAIR4KvMG8jMVaV0hZCjI+K44+E4ja5uU8cJfgSQCQ6JpGgqcE6MACcx7o2WjXzqrf9H3DzUmy5fgGs/RzWupoqujjwUEx189hPbf7Xrk+68dImXRov3LqVmLkRW1rIQ1jUK0wAVtUcuCZwPKveU/TQ==",
      //     "dateDay": "2026-08-04",
      //     "id": 1689,
      //     "isLocal": false,
      //     "playBackTriggerTime": null,
      //     "playbackStartX": 7347.291666666666,
      //     "playbackEndX": 7410.625,
      //     "playbackWidth": 63.33333333333394
      // }

      // 告警标记点位置列表
      alarmPositionList: [],

      // 时间总时长（单位：秒）一天  多半天是因为最后一个切片可能会多出
      totalDuration: (24 + 0.5) * 60 * 60,

      // 系统宽度
      windowWidth: 0,
      // 定时器
      timer: null,

      // ----------------------------------- 滚动相关
      // 记录上次横向滚动条位置
      beforeScrollLeft: 0,
      // 横向滚动条位置
      scrollLeft: 0,
      // 时间轴滑动是否可以修改
      isUpdatable: false,
      // 展示的时间
      showStartTime: '00:00:00',
    };
  },
  computed: {
    // 当前播放视频播放进度
    currentNum: {
      get() {
        return this.currentTimeNum;
      },
      set(val) {
        this.$emit("update:currentTimeNum", val);
      },
    },
  },
  watch: {
    // 监听录像列表变化
    recordList(recordListNewVal) {
      let recordPositionInfoList = [];
      let recordPositionInfo = {};
      recordListNewVal.forEach((item) => {
        // 计算回放视频时间范围相对于x轴的位置 以及 获取相关信息
        recordPositionInfo = this.drawActiveTime(item);
        // 将相关信息添加到列表中
        recordPositionInfoList.push({
          startTime: item.startTime,
          endTime: item.endTime,
          recordUrl: item.recordUrl,
          dateDay: item.dateDay,
          id: item.id,
          isLocal: item.isLocal || false,
          playBackTriggerTime: item.playBackTriggerTime,
          ...recordPositionInfo,
        });
      });
      console.log("recordPositionInfoList", recordPositionInfoList);
      this.recordPositionInfoList = recordPositionInfoList;
      this.$nextTick(() => {
        this.initTimeline();
        if (this.recordPositionInfoList.length) {
          this.playNextVideo(this.recordPositionInfoList[0]);
        }
      });
    },
    // 监听告警时间轴标记变化
    alarmTimelineList(list) {
      this.ensureTimelineReady();
      this.updateAlarmPositionList(list);
    },
    activeAlgorithmIds() {
      this.updateAlarmPositionList(this.alarmTimelineList);
    },
    replayDate() {
      this.ensureTimelineReady();
      this.updateAlarmPositionList(this.alarmTimelineList);
    },
  },

  mounted() {
    this.initTimeline();
    uni.$on("jumpRecord", (record) => {
      this.showStartTime = clampTimeToDay(record.startTime, this.replayDate);
      const recordInfo = this.recordPositionInfoList.find(
        (item) => item.id === record.id
      );
      this.scrollLeft = recordInfo.playbackStartX;
    });
  },

  beforeDestroy() {
    uni.$off("jumpRecord");
    if (this.timer) {
      clearTimeout(this.timer);
    }
  },

  methods: {
    /**
     * 确保时间轴刻度已初始化（与录像片段无关）
     */
    ensureTimelineReady() {
      if (!this.intervalNumber) {
        this.initTimeline();
      }
    },

    /**
     * 分钟数转换为时间轴上的像素位置
     */
    minutesToPosition(minutes) {
      return (minutes / this.interval) * this.intervalWidth;
    },

    /**
     * 规范化告警时间（补全日期）
     */
    normalizeAlarmTime(alarmTime) {
      if (!alarmTime || !this.replayDate) return alarmTime;
      return alarmTime.includes(" ")
        ? alarmTime
        : `${this.replayDate} ${alarmTime}`;
    },

    /**
     * 计算告警标记点在时间轴上的位置（不依赖录像片段）
     */
    updateAlarmPositionList(list) {
      if (!list?.length || !this.replayDate) {
        this.alarmPositionList = [];
        return;
      }
      this.ensureTimelineReady();
      const groupedMap = new Map();
      list.forEach((item) => {
        const algorithmId = getAlarmAlgorithmId(item);
        if (!isAlgorithmActive(algorithmId, this.activeAlgorithmIds)) {
          return;
        }
        const alarmTime = this.normalizeAlarmTime(item.alarmTime);
        const minutes = getMinutesWithRoundings(this.replayDate, alarmTime).exact;
        if (Number.isNaN(minutes)) return;
        const positionX = this.minutesToPosition(minutes);
        const alarmItem = {
          ...item,
          alarmTime,
          color: getAlgorithmColor(getAlarmAlgorithmId(item), item.algorithmName),
        };
        if (!groupedMap.has(positionX)) {
          groupedMap.set(positionX, []);
        }
        groupedMap.get(positionX).push(alarmItem);
      });
      this.alarmPositionList = Array.from(groupedMap.entries()).map(
        ([positionX, alarms]) => ({
          positionX,
          id: alarms.map((a) => a.id).join("-"),
          segments: this.buildAlarmSegments(alarms),
        })
      );
    },

    /**
     * 同时间点多条告警合并为竖线颜色分段（按算法类型去重保序）
     */
    buildAlarmSegments(alarms) {
      const colorOrder = [];
      const colorMap = new Map();
      alarms.forEach((alarm) => {
        if (!colorMap.has(alarm.color)) {
          colorMap.set(alarm.color, alarm);
          colorOrder.push(alarm.color);
        }
      });
      return colorOrder.map((color) => ({
        color,
        alarm: colorMap.get(color),
      }));
    },

    /**
     * 点击告警标记
     */
    onAlarmMarkerClick(item) {
      this.scrollToAlarmTime(item);
      this.$emit("alarmMarkerClick", item);
    },

    /**
     * 滚动到告警时间点（无需匹配录像片段）
     */
    scrollToAlarmTime(item) {
      const alarmTime = this.normalizeAlarmTime(item.alarmTime);
      const minutes = getMinutesWithRoundings(this.replayDate, alarmTime).exact;
      if (!Number.isNaN(minutes)) {
        this.scrollLeft = (minutes / 2) * this.intervalWidth;
        this.showStartTime = alarmTime.includes(" ")
          ? alarmTime.split(" ")[1]
          : alarmTime;
      }
    },

    /**
     * 初始化时间轴刻度（不依赖录像片段）
     */
    initTimeline() {
      this.intervalNumber = (24.5 * 60) / this.interval;
      this.dateArr = generateTimes(this.intervalNumber, this.interval);

      const query = uni.createSelectorQuery().in(this);
      this.$nextTick(() => {
        query
          .select("#sva-time-slider")
          .boundingClientRect(() => {})
          .exec((e) => {
            if (e[0]?.width) {
              this.windowWidth = e[0].width;
            }
          });
      });
    },

    /**
     * 回显回放视频时间范围
     * @param record 录像记录
     */
    drawActiveTime(record) {
      // 当前分钟  / 刻度  * 刻度宽度
      const startX = this.minutesToPosition(
        getMinutesWithRoundings(this.replayDate, record.startTime).exact
      );
      const endX = this.minutesToPosition(
        getMinutesWithRoundings(this.replayDate, record.endTime).exact
      );
      return {
        playbackStartX: startX,
        playbackEndX: endX,
        playbackWidth: endX - startX,
      };
    },

    /**
     * 触摸开始事件
     */
    onTouchStart() {
      this.isUpdatable = true;
    },
    /**
     * 滚动触发事件
     * @param e 事件
     */
    onScroll(e) {
      // 当触摸屏幕时才处理
      if (this.isUpdatable) {
        // 移动的距离
        const offset = e.detail.scrollLeft;

        // 计算当前时间轴位置对应的秒数
        const newStartTimeAllSeconds =
          (offset / this.intervalWidth) * this.interval * 60;
        // 计算当前时间轴位置对应的日期时间
        this.showStartTime = formatSeconds(newStartTimeAllSeconds)
        
        // 滚动结束才返回时间点 防抖
        if (this.timer) {
          clearTimeout(this.timer);
        }
        this.timer = setTimeout(() => {
          let record = this.getPalyInfoByTime(offset); // 命中函数

          this.scrollLeft = offset;
          this.isUpdatable = false;
          if (!record) {
            return;
          }
          // 使用 switch 语句
          switch (record.type) {
            case "first":
            case "in": {
              // 计算当前时间轴位置对应的日期时间
              const newStartTime = secondToDate(
                this.replayDate + " 00:00:00",
                newStartTimeAllSeconds
              );
              // 计算当前时间轴位置对应的秒数
              this.currentNum = dropTime(record.data.startTime, newStartTime);
              if (this.currentNum < 0) {
                this.playNextVideo(record.data);
              } else {
                this.$nextTick(() => {
                  this.$emit("changeProcess", record.data, this.currentNum, this.showStartTime);
                });
              }
              break;
            }
            case "last":
              toast("没有命中视频片段");
              break;
            case "next":
              this.currentNum = 0;
              this.playNextVideo(record.data);
              break;
            case "none":
            case "gap":
              break;
            default:
              break;
          }
        }, 1050);
      }
    },
    /**
     * 刻度跳转
     * @param newStartX
     * @param startTimeX
     * @param endTimeX
     */
    // 判断是否在视频片段中
    isTimeArea(newStartX, startTimeX, endTimeX) {
      return newStartX >= startTimeX && newStartX <= endTimeX;
    },

    /**
     * 判断 当前时间 是在视频那一类位置 , 确定需要播放的片段
     * 1. 如果当前时间在视频片段的开始时间之前，则返回第一个视频片段
     * 2. 如果当前时间在视频片段的结束时间之后，则返回空
     * 3. 如果当前时间在视频片段中，则返回该视频片段
     * 4. 如果当前时间不在视频片段中，则返回吓一条
     * @param offset 时间轴锁定的时间
     * @returns 视频片段信息
     */
    getPalyInfoByTime(offset) {
      const list = this.recordPositionInfoList;
      if (!list.length) {
        return { data: null, type: "none" };
      }

      // 如果当前时间在第一个视频片段开始之前
      if (offset < list[0].playbackStartX) {
        return { data: list[0], type: "first" };
      }

      // 如果当前时间在最后一个视频片段结束之后
      if (offset > list[list.length - 1].playbackEndX) {
        return { data: null, type: "last" };
      }

      for (let i = 0; i < list.length; i++) {
        const cur = list[i];
        // 当前时间在视频片段中
        if (this.isTimeArea(offset, cur.playbackStartX, cur.playbackEndX)) {
          return { data: cur, type: "in" };
        }
        // 当前时间在两段视频间隙，返回下一段
        const next = list[i + 1];
        if (next && offset > cur.playbackEndX && offset < next.playbackStartX) {
          return { data: next, type: "next" };
        }
      }

      return { data: null, type: "gap" };
    },

    /**
     * 播放第一个视频
     */
    playNextVideo(record) {
      if (!record) return;
      this.scrollLeft = record.playbackStartX;
      this.showStartTime = clampTimeToDay(record.startTime, this.replayDate);
      this.$nextTick(() => {
        this.$emit("changeProcess", record, 0, this.showStartTime);
      });
    },
  },
};
</script>

<style scoped lang="scss">
.sva-time-slider-wrapper {
  width: 750rpx;
  height: 89px;
}
.sva-time-slider {
  width: 750rpx;
  height: 74px;
  position: relative;
  .select-line {
    width: 7px;
    height: 56px;
    position: absolute;
    top: 0;
    left: 50%;
    transform: translateX(-50%);
    z-index: 10;
  }
  .scroll {
    height: 100%;
    &-wrapper {
      height: 100%;
      display: flex;
      position: relative;
      &-filler {
        flex-shrink: 0;
        box-sizing: border-box;
      }
      &-container {
        position: relative;
        .scale {
          position: relative;
          display: flex;
          text-align: center;
          z-index: 6;
          color: #222222;
          font-size: 10px;
          line-height: 14px;
          font-weight: 400;
          margin-top: 4px;
          &-value {
            transform: translateX(13px);
          }
          &-first {
            position: absolute;
            left: 0;
            transform: translateX(-12px);
          }
        }
        .point {
          height: 56px;
          display: flex;
          z-index: 6;
          background: #f7f8f9;
          &-item {
            position: relative;
            border-right: 0.5px solid rgba(102, 109, 134, 0.3);
            box-sizing: border-box;
            &:first-child::before {
              content: "";
              width: 1px;
              height: 20px;
              background-color: rgba(102, 109, 134, 0.3);
              display: block;
              position: absolute;
              top: 0;
              left: 0;
            }
          }
        }
        .active {
          height: 56px;
          background-color: rgba(67, 111, 255, 0.24);
          position: absolute;
          top: 0;
          z-index: 5;
        }
        .alarm-marker {
          width: 2px;
          height: 56px;
          position: absolute;
          top: 0;
          transform: translateX(-50%);
          z-index: 9;
          display: flex;
          flex-direction: column;
          overflow: hidden;
          &-segment {
            flex: 1;
            width: 100%;
          }
        }
      }
    }
  }
}
.slider-time{
  text-align: center;
  color: #436FFF;
  font-size: 20rpx;
}
</style>
