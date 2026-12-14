<template>
  <!--录像回看-->
  <view class="video-replay">
    <comp-ai-alarm-legend
      :alarmTimelineList="alarmTimelineList"
      :activeAlgorithmIds="activeAlgorithmIds"
      @toggle="onLegendToggle"
    />
    <comp-time-slider
      ref="timeSlider"
      :currentTimeNum.sync="currentTimeNum"
      :recordList="recordList"
      :alarmTimelineList="alarmTimelineList"
      :activeAlgorithmIds="activeAlgorithmIds"
      :replayDate="replayDate"
      @changeProcess="onChangeProcess"
      @alarmMarkerClick="onAlarmMarkerClick"
    />
    <comp-replay-control-bar
      :replayDate="replayDate"
      :vedioType="vedioType"
      :isRecordLoading="isRecordLoading"
      @jump-date="onJumpDate"
      @open-calendar="onOpen"
      @generate-record="onGenerateRecord"
      @video-type-change="handlerVeidoTypeChange"
    />
    <comp-record-tabs
      :tabs="recordTabs"
      :value="recordTab"
      @change="onRecordTabChange"
    />
    <comp-playback-record-list
      
      v-if="recordTab === 'playback'"
      :recordList="recordList"
      :coverLink="coverLink"
      :currentRecordStartTime="currentRecordStartTime"
      :currentRecordEndTime="currentRecordEndTime"
      :vedioType="vedioType"
      :isDownloading="isDownloading"
      :downloadIndex="downloadIndex"
      @play="onRecordPlay"
      @download="onDownload"
    />
    <comp-alarm-record-list
      v-else
      :alarmTimelineList="alarmTimelineList"
      :coverLink="coverLink"
      :currentAlarmId="currentAlarmId"
      @item-click="onAlarmItemClick"
      @image-click="onPreviewAlarmImage"
    />
    <comp-calendar
      :date="replayDate"
      :startDate="calendarStartDate"
      :endDate="calendarEndDate"
      ref="calendar"
      @confirm="onConfirmDate"
    />
  </view>
</template>

<script>
import CompCalendar from "@/pages/device/monitor/components/comp-calendar/index.vue";
import CompTimeSlider from "@/pages/device/monitor/components/comp-time-slider/index.vue";
import CompAiAlarmLegend from "@/pages/device/monitor/components/comp-ai-alarm-legend/index.vue";
import CompReplayControlBar from "@/pages/device/monitor/components/comp-replay-control-bar/index.vue";
import CompRecordTabs from "@/pages/device/monitor/components/comp-record-tabs/index.vue";
import CompPlaybackRecordList from "@/pages/device/monitor/components/comp-playback-record-list/index.vue";
import CompAlarmRecordList from "@/pages/device/monitor/components/comp-alarm-record-list/index.vue";
import {
  getOssList,
  getSnap,
  getOssSnap,
  getRestartRecord,
  getLocalRecord,
  getLocalPlayback,
  setSeek,
  getAlarmTimeline,
} from "@/api/device/monitor";
import { formatTime } from "@/utils/common";
import { aes } from "@/utils/cryption";
import { toast } from "@/plugins/message";
import { STATIC } from "@/utils/constant";
import { getMockAlarmTimelineList } from "@/utils/alarm-timeline";
import {
  buildDefaultActiveAlgorithmIds,
  isAlgorithmActive,
} from "@/utils/alarm-algorithm-color";

export default {
  name: "VideoReplay",
  components: {
    CompCalendar,
    CompTimeSlider,
    CompAiAlarmLegend,
    CompReplayControlBar,
    CompRecordTabs,
    CompPlaybackRecordList,
    CompAlarmRecordList,
  },
  props: {
    videoId: {
      type: [String, Number],
      default: "",
    },
    cloudRecordSaveDays: {
      type: [String, Number],
      default: 30,
    },
    channelId: {
      type: [String, Number],
      default: "",
    },
    deviceId: {
      type: [String, Number],
      default: "",
    },
    permissionLevel: {
      type: [String, Number],
      default: 0,
    },
  },
  data() {
    return {
      replayDate: "",
      recordList: [],
      currentRecordStartTime: "",
      currentRecordEndTime: "",
      coverLink: "",
      currentRecordUrl: "",
      playbackTimeRange: [],
      historyTimer: null,
      currentTimeNum: 0,
      totalTimeNum: 0,
      speed: 1,
      calendarStartDate: "",
      calendarEndDate: "",
      STATIC_DATE_FORMAT: "yyyy-MM-dd",
      isRecordLoading: false,
      isDownloading: false,
      currentRecordId: "",
      downloadIndex: -1,
      vedioType: "cloud",
      newStartTime: "00:00:00",
      currentTimeNumBar: 0,
      debounceTimeout: null,
      playBackTriggerTime: null,
      recordTab: "playback",
      recordTabs: [
        { key: "playback", label: "回放记录" },
        { key: "alarm", label: "告警记录" },
      ],
      alarmTimelineList: [],
      currentAlarmId: "",
      activeAlgorithmIds: [],
    };
  },
  watch: {
    cloudRecordSaveDays() {
      this.limitTimeRange();
    },
    alarmTimelineList(list) {
      this.activeAlgorithmIds = buildDefaultActiveAlgorithmIds(list);
    },
    currentTimeNum(newVal) {
      if (newVal >= this.totalTimeNum) {
        uni.$emit("video::replay::pauseControl");
        this.$nextTick(() => {
          console.log("当前录像播完后的 播放下一个");
          this.nextRecord();
        });
      }
    },
  },
  mounted() {
    this.replayDate = formatTime(new Date(), this.STATIC_DATE_FORMAT);
    this.limitTimeRange();
    this.getRecordList();
    this.getAlarmTimelineList();
    this.getSnap();
    uni.$on("switchControl", (res) => {
      res && this.setHistoryTimer();
      !res && this.clearHistoryTimer();
    });
    uni.$on("speedControl", (res) => {
      this.speed = res;
      this.setHistoryTimer();
    });
    uni.$on("playbackShot", () => {
      this.getOssSnap();
    });
  },
  beforeDestroy() {
    this.historyTimer && this.clearHistoryTimer();
    uni.$off("switchControl");
    uni.$off("speedControl");
    uni.$off("playbackShot");
  },
  methods: {
    onOpen() {
      this.$refs.calendar.open();
    },
    onConfirmDate(date) {
      if (!this.checkDateAvailable(date)) {
        return;
      }
      this.replayDate = date;
      uni.$emit("video::replay::changeUrl", STATIC.VIDEO_LINK_EMPTY_SYMBOL);

      if (this.vedioType === "cloud") {
        this.getRecordList();
      } else {
        this.getLocalRecordList();
      }

      this.getAlarmTimelineList();
      this.historyTimer && this.clearHistoryTimer();
    },
    onJumpDate(type) {
      const date = new Date(this.replayDate);
      if (type === "before") {
        date.setDate(date.getDate() - 1);
      } else {
        date.setDate(date.getDate() + 1);
      }

      this.onConfirmDate(formatTime(date, this.STATIC_DATE_FORMAT));
    },
    onGenerateRecord() {
      if (this.vedioType == "local") {
        toast("本地录像不支持生成");
        return;
      }
      if (this.permissionLevel === 2) {
        toast("您没有权限生成录像");
        return;
      }
      if (this.isRecordLoading) {
        return;
      }
      this.isRecordLoading = true;
      getRestartRecord({
        channelId: this.channelId,
        deviceId: this.deviceId,
      })
        .then((res) => {
          this.getRecordList();
          toast(res.data);
        })
        .finally(() => {
          this.isRecordLoading = false;
        });
    },
    // 本地录像不受云存天数约束，仅云存回看限制可选日期范围
    limitTimeRange() {
      const saveDays = Number(this.cloudRecordSaveDays);
      this.calendarEndDate = formatTime(new Date(), this.STATIC_DATE_FORMAT);

      if (this.vedioType !== "cloud" || !saveDays || saveDays <= 0) {
        this.calendarStartDate = "";
        return;
      }
      const otherDayStamp =
        new Date().getTime() - (saveDays - 1) * 24 * 60 * 60 * 1000;
      this.calendarStartDate = formatTime(
        new Date(otherDayStamp),
        this.STATIC_DATE_FORMAT
      );
    },
    // 校验日期是否在云存可查范围内，超出时提示并拦截
    checkDateAvailable(date) {
      if (this.vedioType !== "cloud" || !date) {
        return true;
      }
      if (this.calendarStartDate && date < this.calendarStartDate) {
        toast(
          `云存录像仅保存${Number(this.cloudRecordSaveDays)}天，无法查看更早的录像`
        );
        return false;
      }
      if (this.calendarEndDate && date > this.calendarEndDate) {
        toast("已是最新日期");
        return false;
      }
      return true;
    },
    // 将当前日期收敛到云存可查范围内，返回日期是否被修正
    clampReplayDate() {
      if (this.calendarStartDate && this.replayDate < this.calendarStartDate) {
        this.replayDate = this.calendarStartDate;
        return true;
      }
      if (this.calendarEndDate && this.replayDate > this.calendarEndDate) {
        this.replayDate = this.calendarEndDate;
        return true;
      }
      return false;
    },
    getRecordList() {
      const data = {
        pageNum: 1,
        pageSize: 500,
        id: this.videoId,
        dateDay: this.replayDate,
      };

      getOssList(data).then((res) => {
        this.recordList = res.data.list.map((item) => {
          item.playBackTriggerTime = this.playBackTriggerTime;
          return item;
        });
      });
    },
    async getLocalRecordList() {
      let date = this.replayDate
        ? this.replayDate
        : formatTime(new Date(), this.STATIC_DATE_FORMAT);
      const res = await getLocalRecord(this.deviceId, this.channelId, {
        startTime: `${date} 00:00:00`,
        endTime: `${date} 23:59:59`,
      });

      this.recordList = res.data.recordList.map((item) => {
        return {
          id: item.deviceId + item.startTime,
          deviceId: this.deviceId,
          name: item.name,
          dateDay: date,
          recordUrl: "",
          startTime: item.startTime,
          endTime: item.endTime,
          isHistory: true,
          isLocal: true,
          playBackTriggerTime: this.playBackTriggerTime,
        };
      });
    },
    getSnap() {
      getSnap({ id: this.videoId }).then((res) => {
        this.coverLink = "data:image/jpg;base64," + res.data;
      });
    },
    async onRecordPlay(item, type = "play") {
      if (type == "click") {
        this.newStartTime = item.startTime.split(" ")[1];
        uni.$emit("jumpRecord", item);
      }
      if (item.isLocal && item.recordUrl == "") {
        try {
          const { recordUrl, stream } = await this.getLocalPlaybackStream(
            item,
            this.currentTimeNumBar
          );
          if (
            item.playBackTriggerTime &&
            this.playBackTriggerTime &&
            item.playBackTriggerTime < this.playBackTriggerTime
          ) {
            toast("录像已更新，请重新生成");
            return;
          }
          item.recordUrl = recordUrl;
          item.stream = stream;
          uni.$emit("video::replay::setStream", stream);
        } catch (error) {
          console.log("播放本地录像失败", error);
          item.recordUrl = "空";
          uni.$emit("video::replay::setStream", "");
        }
      }

      this.currentRecordStartTime = item.startTime;
      this.currentRecordEndTime = item.endTime;
      if (item.isLocal) {
        this.currentRecordUrl = item.recordUrl;
        uni.$emit("video::replay::vedioPlayType", {
          isLocal: true,
          stream: item.stream || "",
        });
      } else {
        this.currentRecordUrl = aes.de(item.recordUrl, "h3SjMV8v*Yp8TM5L");
      }

      this.currentRecordId = item.id;
      this.currentTimeNum = 0;
      const start = new Date(item.startTime);
      const end = new Date(item.endTime);
      this.totalTimeNum = (end.getTime() - start.getTime()) / 1000;

      this.$nextTick(() => {
        uni.$emit("video::replay::changeUrl", this.currentRecordUrl);
        this.setHistoryTimer();
      });
    },
    setHistoryTimer() {
      this.historyTimer && clearInterval(this.historyTimer);
      this.historyTimer = setInterval(() => {
        this.currentTimeNum++;
      }, 1000 / this.speed);
    },
    clearHistoryTimer() {
      clearInterval(this.historyTimer);
      this.historyTimer = null;
    },
    onChangeProcess(record, currentTime, newStartTime) {
      this.newStartTime = newStartTime;
      this.currentTimeNumBar = currentTime;
      if (record.id == this.currentRecordId) {
        console.log("同一个视频");
        this.currentRecordUrl &&
          uni.$emit("video::replay::processControl", currentTime);
      } else {
        this.onRecordPlay(record);
        setTimeout(() => {
          this.currentTimeNum = currentTime;
          this.currentRecordUrl &&
            uni.$emit("video::replay::processControl", currentTime);
        });
      }
    },
    async getLocalPlaybackStream(record, currentTime) {
      let date = this.replayDate
        ? this.replayDate
        : formatTime(new Date(), this.STATIC_DATE_FORMAT);
      const res = await getLocalPlayback(this.deviceId, this.channelId, {
        startTime: record.startTime,
        endTime: record.endTime,
      });
      const recordUrl = res.data.fmp4;
      const stream = res.data.stream;
      if (currentTime != 0) {
        await setSeek(stream, currentTime);
      }
      return {
        recordUrl,
        stream,
      };
    },
    getOssSnap() {
      // #ifdef APP-PLUS
      plus.android.requestPermissions(["android.permission.CAMERA"], (e) => {
        if (e.deniedAlways.length > 0) {
          toast("相册权限被永久拒绝");
        } else if (e.deniedPresent.length > 0) {
          toast("相册权限被临时拒绝");
        } else if (e.granted.length > 0) {
          this.playbackSnap();
        }
      });
      this.playControl();
      // #endif
    },
    playbackSnap() {
      const params = {
        videoUrl: aes.en(this.currentRecordUrl),
        timeSec: this.currentTimeNum,
      };
      getOssSnap(params).then((res) => {
        const bitmap = new plus.nativeObj.Bitmap("record");
        bitmap.loadBase64Data(
          "data:image/jpg;base64," + res.data,
          () => {
            const url = "_doc/" + formatTime(new Date()) + ".png";
            bitmap.save(
              url,
              {
                overwrite: true,
              },
              () => {
                uni.saveImageToPhotosAlbum({
                  filePath: url,
                  success: () => {
                    toast("截图成功，保存到相册");
                    bitmap.clear();
                  },
                });
                this.playControl();
              },
              () => {
                toast("截图失败");
                bitmap.clear();
              }
            );
          },
          () => {
            toast("截图失败");
            bitmap.clear();
          }
        );
      });
    },
    playControl() {
      setTimeout(() => {
        uni.$emit("playControl");
      }, 500);
    },
    handlerVeidoTypeChange(type) {
      this.debounceTimeout && clearTimeout(this.debounceTimeout);
      this.vedioType = type;

      this.debounceTimeout = setTimeout(() => {
        this.limitTimeRange();
        // 从本地录像切回云存时，当前日期可能已超出云存天数，需要回到可查范围
        if (this.clampReplayDate()) {
          this.getAlarmTimelineList();
        }
        uni.$emit("video::replay::changeUrl", STATIC.VIDEO_LINK_EMPTY_SYMBOL);
        this.playBackTriggerTime = new Date().getTime();

        if (type === "cloud") {
          uni.$emit("video::replay::vedioPlayType", {
            isLocal: false,
          });
          this.getRecordList();
        } else {
          uni.$emit("video::replay::vedioPlayType", {
            isLocal: true,
          });
          this.getLocalRecordList();
        }
      }, 500);
    },
    onDownload(item, index) {
      if (this.permissionLevel === 2) {
        toast("您没有权限下载录像");
        return;
      }
      if (this.isDownloading) {
        toast("下载中...");
        return;
      }
      this.isDownloading = true;
      this.downloadIndex = index;
      const url = aes.de(item.recordUrl, "h3SjMV8v*Yp8TM5L");
      console.log("url--------", url);
      // #ifdef APP-PLUS
      const dtask = plus.downloader.createDownload(
        url,
        {
          filename: "_downloads/" + new Date().getTime() + ".mp4",
        },
        (d, status) => {
          console.log("已经下载", d, status);
          if (status === 200) {
            uni.saveVideoToPhotosAlbum({
              filePath: d.filename,
              success: () => {
                toast("下载成功");
                this.isDownloading = false;
              },
            });
          } else {
            console.log("下载失败:", status);
            toast("下载失败");
            this.isDownloading = false;
          }
        }
      );
      dtask.start();
      // #endif
    },
    nextRecord() {
      let index = 0;
      const recordListLength = this.recordList.length;
      for (let i = 0; i < recordListLength; i++) {
        if (this.recordList[i].id == this.currentRecordId) {
          index = (i + 1) % recordListLength;
          break;
        }
      }

      const nextRecord = this.recordList[index];

      try {
        this.onRecordPlay(nextRecord, "click");
      } catch (error) {
        toast("播放下一录像失败");
      }
    },
    onRecordTabChange(key) {
      this.recordTab = key;
    },
    onLegendToggle(algorithmId) {
      const id = Number(algorithmId);
      if (isAlgorithmActive(id, this.activeAlgorithmIds)) {
        this.activeAlgorithmIds = this.activeAlgorithmIds.filter(
          (item) => Number(item) !== id
        );
        return;
      }
      this.activeAlgorithmIds = [...this.activeAlgorithmIds, id];
    },
    getAlarmTimelineList() {
      if (!this.videoId) {
        this.alarmTimelineList = [];
        return;
      }
      const params = {
        equipmentId: this.videoId,
        startTime: `${this.replayDate} 00:00:00`,
        endTime: `${this.replayDate} 23:59:59`,
      };
      getAlarmTimeline(params)
        .then((res) => {
          console.log("res", res);

          const list = res.data || [];
          this.alarmTimelineList = list.length
            ? list
            : [];
        })
        .catch(() => {
          this.alarmTimelineList = [];
        });
    },
    onAlarmItemClick(item) {
      this.currentAlarmId = item.id;
      this.$refs.timeSlider?.scrollToAlarmTime(item);
    },
    onAlarmMarkerClick(item) {
      this.currentAlarmId = item.id;
      if (item.imageUrl) {
        this.onPreviewAlarmImage(item.imageUrl);
      }
    },
    onPreviewAlarmImage(url) {
      uni.previewImage({
        current: 0,
        urls: [url],
      });
    },
  },
};
</script>

<style scoped lang="scss">
.video-replay {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  background-color: #ffffff;
}
</style>
