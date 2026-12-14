<template>
  <div
    class="vbw-player"
    :style="{
      '--controlHeight': isLarge || isFull ? '104px' : '55px',
      '--customLeft': isLarge || isFull ? '32px' : '16px',
      '--remindFontSize': isLarge ? '24px' : '16px',
    }"
  >
    <!--加载中-->
    <div
      class="is-loading"
      v-if="isLoading"
    >
      <img
        src="@/assets/images/components/video_loading.png"
        alt="加载中"
        class="icon"
      />
      <div class="label">正在加载</div>
    </div>
    <!--暂无视频-->
    <div
      class="is-empty"
      v-else-if="isEmpty"
    >
      <img
        src="@/assets/images/components/video_empty.png"
        alt="暂无视频"
        class="icon"
      />
      <div class="label">暂无视频</div>
    </div>
    <!--播放失败-->
    <div
      class="is-error"
      v-else-if="isError && !isHistory"
    >
      <img
        src="@/assets/images/components/video_error.png"
        alt="加载失败"
        class="icon"
      />
      <div class="label">
        加载失败，
        <span
          class="reload"
          @click="onStartPlay"
        >
          重新加载
        </span>
      </div>
    </div>
    <!--正常播放-->
    <div
      :id="'player-container-' + id"
      class="is-right"
      v-else
    >
      <!--播放器容器,通过设置父元素宽高从而设置播放器宽高-->
      <div class="player-container">
        <!--使用场景：回放视频-->
        <comp-video
          v-if="isHistory && !isLocal"
          ref="compVideo"
          :id="id"
          :url="playbackUrl"
          :speed="speed"
          :name="name"
        />
        <!--使用场景：实时视频-->
        <comp-jessibuca
          v-else
          ref="compJessibuca"
          :id="id"
          :url="isLocal ? playbackUrl : previewUrl"
          :name="name"
          :isLocal="isLocal"
          :reconnectParams="reconnectParams"
          :currentTimeNum="currentTimeNum"
        />
      </div>
      <!--实时视频控制条-->
      <div
        class="fact-control"
        v-if="!isHistory && isControl"
      >
        <!--声音控制-->
        <img
          :src="isMute ? ICON_MUTE : ICON_CANCEL_MUTE"
          alt="声音控制"
          class="icon"
          @click="onMuteControl"
        />
        <!--截图-->
        <img
          :src="ICON_SHOT"
          alt="截图"
          class="icon"
          @click="onShot"
        />
        <!--全屏控制-->
        <img
          :src="isFull ? ICON_EXIT_FULL : ICON_FULL"
          alt="全屏控制"
          class="icon"
          @click="onFullScreen"
        />
      </div>
      <!--回放视频控制条-->
      <div
        class="playback-control"
        v-else-if="isHistory && isControl"
      >
        <!--暂停/播放-->
        <img
          :src="ICON_PLAY"
          alt="暂停"
          class="icon"
          @click="onPause"
          v-if="isPlay"
        />
        <img
          :src="ICON_PAUSE"
          alt="播放"
          class="icon"
          @click="onPlay"
          v-else
        />
        <!--时间-->
        <!-- <div class="time">{{ currentTime }} / {{ totalTime }}</div> -->
        <!--进度条-->
        <!-- <comp-slider
          v-model="currentTimeNum"
          :min="0"
          :max="totalTimeNum"
          :show-tooltip="false"
          @change="onChangeProgress"
        /> -->
        <!--倍速-->
        <div class="select-speed" v-if="isLocal"></div>
        <div
          class="select-speed"
          v-if="isHistory && !isLocal"
        >
          倍速
          <div class="option-box">
            <div class="option">
              <div
                v-for="(item, index) in SPEED_OPTION"
                :key="index"
                :class="item.value === speed ? 'active' : ''"
                class="option-item"
                @click="onSelectSpeed(item.value)"
              >
                {{ item.label }}
              </div>
            </div>
          </div>
        </div>
        <!--声音控制-->
        <img
          :src="isMute ? ICON_MUTE : ICON_CANCEL_MUTE"
          alt="声音控制"
          class="icon"
          @click="onMuteControl"
        />
        <!--截图-->
        <img
          :src="ICON_SHOT"
          alt="截图"
          class="icon"
          @click="onShot"
        />
        <!--全屏控制-->
        <img
          :src="isFull ? ICON_EXIT_FULL : ICON_FULL"
          alt="全屏控制"
          class="icon"
          @click="onFullScreen"
        />
      </div>
    </div>
  </div>
</template>

<script>
import screenfull from "screenfull";
import CompJessibuca from "./components/comp-jessibuca/index.vue";
import CompVideo from "./components/comp-video/index.vue";
// import CompSlider from "./components/comp-slider/index.vue";
import ICON_CANCEL_MUTE from "@/assets/images/components/video_cancel_mute.png";
import ICON_MUTE from "@/assets/images/components/video_mute.png";
import ICON_EXIT_FULL from "@/assets/images/components/video_exit_full.png";
import ICON_FULL from "@/assets/images/components/video_full.png";
import ICON_SHOT from "@/assets/images/components/video_shot.png";
import ICON_PLAY from "@/assets/images/components/video_play.png";
import ICON_PAUSE from "@/assets/images/components/video_pause.png";
import { startPlay, getOssSnap } from "@/api/common";
import { aes } from "@/utils/cryption";
import { setSeek } from "@/api/user/monitor";

export default {
  name: "VbwPlayer",
  components: {
    CompJessibuca,
    // CompSlider,
    CompVideo,
  },
  props: {
    // id
    id: {
      type: [String, Number],
      default: "",
      required: true,
    },
    // 回放视频链接
    playbackUrl: {
      type: String,
      default: "",
    },
    // 设备名称
    name: {
      type: String,
      default: "",
      required: true,
    },
    // 是否回放
    isHistory: {
      type: Boolean,
      default: false,
    },
    // 是否显示控制条
    isControl: {
      type: Boolean,
      default: true,
    },
    // 视频是否大尺寸
    isLarge: {
      type: Boolean,
      default: true,
    },
    // 视频播放时间
    newStartTime: {
      type: Number,
      default: 0,
    },
    // 是否本地视频
    isLocal:{
      type: Boolean,
      default: false,
    },
    // 当前流id
    stream:{
      type:String,
      default: '',
    },
    // 视频播放时间范围
    reconnectParams: {
      type: Object,
      default: () => ({
        startTime: '',
        endTime: '',
        deviceId: '',
        channelId: '',
      }),
    },
  },
  data() {
    return {
      // 截图图标
      ICON_SHOT,
      // 全屏图标
      ICON_FULL,
      // 退出全屏图标
      ICON_EXIT_FULL,
      // 静音图标
      ICON_MUTE,
      // 取消静音图标
      ICON_CANCEL_MUTE,
      // 开始图标
      ICON_PLAY,
      // 暂停图标
      ICON_PAUSE,
      // 倍速选项
      SPEED_OPTION: [
        {
          label: "8.0X",
          value: 8,
        },
        {
          label: "4.0X",
          value: 4,
        },
        {
          label: "2.0X",
          value: 2,
        },
        {
          label: "1.0X",
          value: 1,
        },
        {
          label: "0.5X",
          value: 0.5,
        },
        {
          label: "0.25X",
          value: 0.25,
        },
      ],
      // 是否静音
      isMute: true,
      // 是否全屏
      isFull: false,
      // 是否播放
      isPlay: true,
      // 是否播放失败
      isError: false,
      // 是否加载中
      isLoading: false,
      // 倍速
      speed: 1,
      // 当前播放时长（时间格式）
      currentTime: "00:00:00",
      // 当前播放时长
      currentTimeNum: 0,
      // 总时长（时间格式）
      totalTime: "00:00:00",
      // 总时长
      totalTimeNum: 2400,
      // 视频回放定时器
      historyTimer: null,
      // 流id
      streamId: "",
      // 实时监控视频链接
      previewUrl: "",
      // 横轴分辨率
      basicWidth: 1920,
      // 纵轴分辨率
      basicHeight: 1080,
      // 请求时间戳
      requestStamp: "",
    };
  },
  computed: {
    // 是否暂无视频
    isEmpty() {
      return (!this.isHistory && !this.id) || ((this.isHistory || this.isLocal)  && !this.playbackUrl) || (this.isLocal && !this.playbackUrl)
    },
  },
  watch: {
    // 监听回放链接变化
    playbackUrl(newVal, oldVal) {
      if (newVal !== oldVal) {
        console.log("回放链接已更改:", newVal);
      }
    },
    // 监听设备id变化
    id(newVal) {
      newVal && !this.isHistory && this.onStartPlay();
      if (!newVal) this.previewUrl = "";
    },
    // 监听回放视频总时长的变化
    totalTimeNum(newVal) {
      this.totalTime = this.onFormatSeconds(newVal);
    },
    // 监听回放视频当前播放进度的变化
    currentTimeNum(newVal) {
      this.currentTime = this.onFormatSeconds(newVal);
      if (newVal >= this.totalTimeNum) {
        this.clearHistoryTimer();
        this.onPause();
        this.$eventBus.$emit("component::vbwPlayer::playBackEnd", this.id);
      }
    },
    // 监听视频播放时间
    newStartTime(newVal) {
      if (!this.isHistory) return;
      this.currentTimeNum = newVal;

      if(this.isLocal && this.stream){
        this.jessibucaSeek(newVal);
        return 
      }

      setTimeout(() => {
        this.$refs.compVideo?.onSeekControl(newVal);
      }, );
    },
  },
  mounted() {
    // 监听页面全屏
    window.addEventListener("fullscreenchange", this.onFullScreenChange, false);
    // 视频点播
    this.id && !this.isHistory && this.onStartPlay();
    // 监听是否加载中
    this.$eventBus.$on("components::vbw-player::changeIsLoading", (isLoading) => {
      this.isLoading = isLoading;
    });
  },
  beforeDestroy() {
    // 移除是否加载中监听
    this.$eventBus.$off("components::vbw-player::changeIsLoading");
    // 移除页面全屏监听
    window.removeEventListener("fullscreenchange", this.onFullScreenChange, false);
    // 清除定时器
    this.historyTimer && this.clearHistoryTimer();
  },
  methods: {
    /**
     * 监听页面全屏事件
     */
    onFullScreenChange() {
      this.isFull = screenfull.isFullscreen;
    },
    /**
     * 全屏事件
     */
    onFullScreen() {
      this.isFull = !this.isFull;
      const element = document.getElementById("player-container-" + this.id); //指定全屏区域元素
      this.isFull && element.requestFullscreen();
      !this.isFull && document.exitFullscreen();
    },
    /**
     * 截图
     */
    onShot() {
      if(this.isHistory && !this.isLocal){
        this.$refs.compVideo.onScreenshot()
        return
      }
      this.$refs.compJessibuca.onScreenshot();
    },
    /**
     * 倍速选择
     * @param speed 速度
     */
    onSelectSpeed(speed) {
      this.speed = speed;
      this.isHistory && this.createHistoryTimer();
    },
    /**
     * 暂停
     */
    onPause() {
      this.isPlay = false;
      if(this.isLocal){
        this.$refs.compJessibuca.onPause();
      }else{
        this.$refs.compVideo.onPause();
      }
      this.historyTimer && this.clearHistoryTimer();
    },
    /**
     * 播放
     */
    onPlay() {
      this.isPlay = true;
       if(this.isLocal){
        this.$refs.compJessibuca.onStart();
      }else{
        this.$refs.compVideo.onPlay();
      }

      this.createHistoryTimer();
    },
    /**
     * 声音控制
     */
    onMuteControl() {
      this.isMute = !this.isMute;
      //静音
      if (this.isMute) {
       (this.isHistory && !this.isLocal) && this.$refs.compVideo.onMuteControl();
        (!this.isHistory || this.isLocal) && this.$refs.compJessibuca.onMute();
      } else {
        //取消静音
        (this.isHistory && !this.isLocal) && this.$refs.compVideo.onMuteControl();
        (!this.isHistory || this.isLocal) && this.$refs.compJessibuca.onCancelMute();
      }
    },
    /**
     * 开始播放回放视频
     * @param totalTimeNum 总时长
     */
    startPlayBack(totalTimeNum) {
      this.currentTimeNum = 0;
      this.totalTimeNum = totalTimeNum;
      //恢复默认值
      if(this.isLocal){
        this.speed = 1;
      }
      this.isPlay = true;
      this.isMute = true;
      this.isFull = false;
      this.createHistoryTimer();
      this.$nextTick(() => {
        this.$refs.compVideo?.applyPlaybackRate?.();
      });
    },
    /**
     * 格式化时间
     * @param value 数值
     */
    onFormatSeconds(value) {
      const result = parseInt(value);
      const h = Math.floor(result / 3600) < 10 ? "0" + Math.floor(result / 3600) : Math.floor(result / 3600);
      const m =
        Math.floor((result / 60) % 60) < 10 ? "0" + Math.floor((result / 60) % 60) : Math.floor((result / 60) % 60);
      const s = Math.floor(result % 60) < 10 ? "0" + Math.floor(result % 60) : Math.floor(result % 60);
      return `${h}:${m}:${s}`;
    },
    /**
     * 创建播放定时器
     */
    createHistoryTimer() {
      this.historyTimer && this.clearHistoryTimer();
      this.historyTimer = setInterval(() => {
        this.currentTimeNum += 1;
      }, 1000 / this.speed);
    },
    /**
     * 销毁播放定时器
     */
    clearHistoryTimer() {
      clearInterval(this.historyTimer);
    },
    /**
     * 进度条拖拽事件
     */
    onChangeProgress() {
      this.$refs.compVideo.onSeekControl(this.currentTimeNum);
    },
    /**
     * 视频点播
     */
    onStartPlay() {
      this.isLoading = true;
      // 请求发起的时间戳
      const stamp = new Date().getTime();
      this.requestStamp = stamp;
      startPlay({ id: this.id })
        .then((res) => {
          // 判断时间戳是否相等，防止切换设备时上个请求数据覆盖当前请求数据
          if (this.requestStamp === stamp) {
            this.isError = false;
            this.previewUrl = res.data[document.location.protocol.includes("https") ? "wss_flv" : "ws_flv"];
            // 获取视频分辨率
            const videoInfo = res.data.tracks.filter((item) => item.codec_type === 0);
            this.basicWidth = videoInfo[0].width;
            this.basicHeight = videoInfo[0].height;
          }
        })
        .catch(() => {
          // 判断时间戳是否相等，防止切换设备时上个请求数据覆盖当前请求数据
          if (this.requestStamp === stamp) {
            this.isError = true;
            this.previewUrl = "";
          }
        })
        .finally(() => {
          this.isLoading = false;
          this.$emit("getResolution", {
            basicWidth: this.basicWidth,
            basicHeight: this.basicHeight,
          });
        });
    },
    /**
     * 云存录像截图
     */
    getOssSnap() {
      const params = {
        videoUrl: aes.en(this.playbackUrl),
        timeSec: this.currentTimeNum,
      };
      getOssSnap(params).then((res) => {
        const url = "data:image/png;base64," + res.data;
        this.downloadFile(`${this.name} ${new Date().getTime()}.jpg`, url);
      });
    },
    /**
     * 下载文件
     * @param fileName 名称
     * @param content 内容
     */
    downloadFile(fileName, content) {
      const aLink = document.createElement("a");
      const blob = this.base64ToBlob(content);
      const evt = document.createEvent("HTMLEvents");
      evt.initEvent("click", true, true);
      aLink.download = fileName;
      aLink.href = URL.createObjectURL(blob);
      aLink.click();
    },
    /**
     * base64转blob
     * @param code 内容
     */
    base64ToBlob(code) {
      const parts = code.split(";base64,");
      const contentType = parts[0].split(":")[1];
      const raw = window.atob(parts[1]);
      const rawLength = raw.length;
      const uInt8Array = new Uint8Array(rawLength);
      for (let i = 0; i < rawLength; ++i) {
        uInt8Array[i] = raw.charCodeAt(i);
      }
      return new Blob([uInt8Array], { type: contentType });
    },
    /**
     * jessibuca 快进
     */
    async jessibucaSeek(newValue){
      console.log("this.stream" , this.stream);
      
      console.log("newValue" ,  newValue)
      await setSeek(this.stream, newValue);
    }
  },
};
</script>

<style scoped lang="scss">
.special-font {
  font-family: "PingFangSC-Medium", serif;
  font-weight: 500;
}
.vbw-player {
  width: 100%;
  height: 100%;
  border-radius: 8px;
  background: #f5f7fa;
  position: relative;
  overflow: hidden;
  .is-loading,
  .is-empty,
  .is-error {
    height: 68.85%;
    max-height: 210px;
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    .icon {
      width: 100%;
      height: 100%;
    }
    .label {
      width: 250px;
      font-weight: 400;
      font-size: var(--remindFontSize);
      color: #8c8c8c;
      line-height: 32px;
      text-align: center;
      position: absolute;
      bottom: 0;
      left: 50%;
      transform: translate(-50%);
      .reload {
        color: #2d68f6;
        cursor: pointer;
        text-decoration: underline;
      }
    }
  }
  .is-right {
    width: 100%;
    height: 100%;
    position: relative;
    .player-container {
      width: 100%;
      height: 100%;
    }
    .fact-control {
      width: 100%;
      height: var(--controlHeight);
      background-image: linear-gradient(180deg, #6f6f6f00 2%, #00000080 97%);
      position: absolute;
      bottom: 0;
      left: 0;
      z-index: 2;
      padding: 0 var(--customLeft);
      box-sizing: border-box;
      display: flex;
      align-items: center;
      justify-content: flex-end;
      .icon {
        height: 44%;
        max-height: 46px;
        margin-right: var(--customLeft);
        cursor: pointer;
        &:last-child {
          margin-right: 0;
        }
      }
    }
    .playback-control {
      width: 100%;
      height: 104px;
      background-image: linear-gradient(180deg, #6f6f6f00 2%, #00000080 97%);
      position: absolute;
      bottom: 0;
      left: 0;
      padding: 0 32px;
      box-sizing: border-box;
      display: flex;
      align-items: center;
      .icon {
        width: 46px;
        height: 46px;
        margin-right: 32px;
        cursor: pointer;
        &:first-child {
          margin-right: 0;
        }
        &:last-child {
          margin-right: 0;
        }
      }
      .time {
        width: 220px;
        height: 30px;
        font-size: 22px;
        color: #ffffff;
        text-align: left;
        margin: 0 24px;
        @extend .special-font;
      }
      .select-speed {
        width: 56px;
        height: 40px;
        font-size: 28px;
        color: #ffffff;
        margin: 0 32px;
        cursor: pointer;
        position: relative;
        @extend .special-font;
        .option-box {
          width: 82px;
          height: 192px;
          padding-bottom: 8px;
          box-sizing: border-box;
          position: absolute;
          top: -192px;
          left: -13px;
          z-index: 1;
          display: none;
          .option {
            width: 100%;
            height: 100%;
            background: #ffffff;
            box-shadow: 0 1px 4px 0 #0000000f;
            border-radius: 2px;
            padding: 4px;
            box-sizing: border-box;
            &-item {
              width: 100%;
              height: 26px;
              margin-bottom: 4px;
              line-height: 26px;
              text-align: center;
              font-weight: 400;
              font-size: 14px;
              color: #000000d9;
              border-radius: 2px;
              &:hover {
                background-color: #f6f7fe;
              }
            }
            .active {
              background-color: rgba(45, 104, 246, 0.2);
              color: #2d68f6;
              @extend .special-font;
            }
          }
        }
        &:hover .option-box {
          display: block;
        }
      }
      ::v-deep .el-slider {
        width: calc(100% - 636px);
        &__runway {
          height: 14px;
          border: 1px solid #ffffff;
          border-radius: 6px;
          background: transparent;
          margin: 0;
          box-sizing: border-box;
        }
        &__bar {
          height: 13px;
          background-color: #ffffff;
          border-radius: 6px;
        }
        &__button {
          width: 32px;
          height: 14px;
          background: #ffffff;
          border: 1px solid #ffffff;
          border-radius: 6px;
          &-wrapper {
            top: -11.5px;
          }
        }
      }
    }
  }
}
</style>
