<template>
  <!--jessibuca播放器，支持h265格式视频播放-->
  <div
    :ref="'comp-jessibuca-' + id"
    class="comp-jessibuca"
  />
</template>

<script>
import { startPlay } from "@/api/common";
import {  getLocalPlayback , setSeek } from "@/api/user/monitor";
export default {
  name: "CompJessibuca",
  props: {
    // id
    id: {
      type: [String, Number],
      default: "",
    },
    // 视频链接
    url: {
      type: String,
      default: "",
    },
    // 设备名称
    name: {
      type: String,
      default: "",
    },
    // 是否是本地录像
    isLocal: {
      type: Boolean,
      default: false,
    },
    // 重连参数
    reconnectParams: {
      type: Object,
      default: () => ({
          startTime: '',
          endTime: '',
          deviceId: '',
          channelId: '',
        }),
    },
    // 当前播放时间
    currentTimeNum: {
      type: Number,
      default: 0,
    },
  },
  data() {
    return {
      // jessibuca播放器对象
      player: null,
      // ws对象
      ws: null,
    };
  },
  watch: {
    /**
     * 监听视频链接的变化
     * @param newData
     */
    url(newData) {
      if (newData) {
        !this.player && this.onPlay(newData);
        this.player.play(newData);
        this.initWebsocket(newData);
      } else {
        this.onDestroy();
        this.ws?.close();
      }
    },
    immediate: false,
  },
  mounted() {
    this.$nextTick(() => {
      this.url && this.onPlay(this.url);
    });
  },
  beforeDestroy() {
    this.player && this.onDestroy();
    this.ws?.close();
  },
  methods: {
    /**
     * 实例化jessibuca对象
     */
    initPlayer() {
      this.player = new window.JessibucaPro({
        container: this.$refs["comp-jessibuca-" + this.id],
        autoWasm: true,
        background: "",
        controlAutoHide: false,
        debug: false,
        decoder: `${process.env.VUE_APP_PUBLIC_PATH || "/"}jessibuca-pro/decoder-pro.js`,
        forceNoOffscreen: true,
        hasAudio: true,
        hasVideo: true,
        heartTimeout: 5,
        heartTimeoutReplay: true,
        heartTimeoutReplayTimes: 3,
        hiddenAutoPause: false,
        hotKey: false,
        isFlv: true,
        isFullResize: false,
        isResize: false,
        keepScreenOn: false,
        loadingText: "请稍等, 视频加载中......",
        loadingTimeout: 10,
        loadingTimeoutReplay: true,
        loadingTimeoutReplayTimes: 3,
        openWebglAlignment: false,
        recordType: "mp4",
        rotate: 0,
        showBandwidth: false,
        supportDblclickFullscreen: false,
        timeout: 10,
        useMSE: true,
        useOffscreen: false,
        useWCS: true,
        useWebFullScreen: false,
        videoBuffer: 1,
        wasmDecodeAudioSyncVideo: true,
        wasmDecodeErrorReplay: true,
        wcsUseVideoRender: true,
      });
      // 如果超时没有传输数据，则重新取流
      this.player.on("delayTimeout", () => {
        this.reconnect();
      });
    },
    /**
     * 初始化websocket连接
     */
    initWebsocket(url) {
      this.ws = new WebSocket(url);
      this.ws.onclose = () => {
        this.player && this.reconnect();
      };
    },
    /**
     * 开始播放
     * @param url 视频链接
     */
    onPlay(url) {
      this.player && this.onDestroy();
      this.initPlayer();
      this.initWebsocket(url);
      if (this.player.hasLoaded()) {
        this.player.play(url);
      } else {
        this.player.on("load", () => {
          this.player.play(url);
        });
      }
    },
    /**
     * 播放
     */
    onStart() {
      this.player.play(this.url);
    },
    /**
     * 暂停
     */
    onPause() {
      this.player?.pause();
    },
    /**
     * 截图
     */
    onScreenshot() {
      this.player?.screenshot(this.name + " " + new Date().getTime(), "png", 0.92, "download");
    },
    /**
     * 静音
     */
    onMute() {
      this.player?.mute();
    },
    /**
     * 取消静音
     */
    onCancelMute() {
      this.player?.cancelMute();
    },
    /**
     * 更改音量大小
     * @param volume 大小
     */
    onChangeVolume(volume) {
      this.player?.setVolume(volume);
    },
    /**
     * 销毁
     */
    onDestroy() {
      this.player.destroy();
      this.player = null;
    },
    /**
     * 断流重连
     */
    reconnect() {
      console.log("断流重连", this.isLocal)
      if(this.isLocal) {
        const { deviceId, channelId , endTime , startTime  } = this.reconnectParams;
        getLocalPlayback(deviceId, channelId, { startTime , endTime }).then((res) => {
          const url = res.data[document.location.protocol.includes("https") ? "wss_flv" : "ws_flv"];
          setSeek(res.data.stream , this.currentTimeNum ).then(() => {
            this.player.play(url);
            this.initWebsocket(url);
          });
        });
        return
      }

      startPlay({ id: this.id }).then((res) => {
        const url = res.data[document.location.protocol.includes("https") ? "wss_flv" : "ws_flv"];
        this.player.play(url);
        this.initWebsocket(url);
      });
    },
  },
};
</script>

<style scoped lang="scss">
.comp-jessibuca {
  width: 100%;
  height: 100%;
  background-color: #000000;
}
</style>
