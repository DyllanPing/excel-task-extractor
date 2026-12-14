<template>
  <view
    id="video"
    class="comp-player"
    :url="videoUrl"
    :direction="customDirection"
    :change:url="jessibuca.bindUrl"
    :change:direction="jessibuca.bindDirection"
  >
    <!--播放失败-->
    <view
      class="comp-player-error"
      v-if="!url"
    >
      <!--失败图标-->
      <image
        src="/static/images/device/monitor/icon_error.png"
        class="icon"
        :style="{ transform: direction === '90' ? 'rotate(90deg) translate(33rpx, -33rpx)' : 'none' }"
      />
      <!--失败文本-->
      <text
        class="text"
        :style="{ transform: direction === '90' ? 'rotate(90deg) translate(-80rpx, 91rpx)' : 'none' }"
      >
        视界什么都没看到~
      </text>
    </view>
  </view>
</template>

<script>
export default {
  name: "CompPlayer",
  props: {
    // 视频链接
    url: {
      type: String,
      default: "",
    },
    // 方向
    direction: {
      type: [Number, String],
      default: 0,
    },
  },
  data() {
    return {
      // 视频链接
      videoUrl: "",
      // 自定义角度
      customDirection: 0,
    };
  },
  watch: {
    // 监听链接变化
    url(newVal) {
      this.videoUrl = newVal;
    },
  },
  mounted() {
    // 使render.js监听值的变化
    setTimeout(() => {
      this.customDirection = this.direction;
      this.videoUrl = this.url;
    }, 100);
  },
};
</script>

<script lang="renderjs" module="jessibuca">
import { dependencyFile } from "@/utils/constant";
export default{
  data(){
    return{
      // 播放器实例
      jessibucaPlayer:null,
      // 视频链接
      videoUrl: '',
      // promise对象
      promise:null,
      // resolve对象
			resolve:null,
			// 旋转角度
			rotate: 0
    }
  },
  mounted(){
    if(typeof window.JessibucaPro !== 'function'){
      this.loadPlayer();
      const self = this;
      this.promise = new Promise((resolve)=>{
        self.resolve = resolve;
      })
    }
  },
  methods: {
    /**
     * 加载播放器依赖文件
     */
    loadPlayer() {
			const script = document.createElement('script');
			script.src = dependencyFile.src;
			script.type = 'text/javascript';
			document.head.append(script);
			script.onload = this.loadComplete.bind(this);
		},
		/**
     * resolve
     */
		loadComplete() {
			this.resolve();
		},
    /**
     * 初始化
     */
    init() {
      if (this.jessibucaPlayer) {
        this.onDestroy();
      }
      this.createPlayer();
      if (this.jessibucaPlayer.hasLoaded()) {
        this.jessibucaPlayer.play(this.videoUrl);
      } else {
        this.jessibucaPlayer.on("load", () => {
          this.jessibucaPlayer.play(this.videoUrl);
        });
      }
    },
    /**
     * 实例化jessibuca对象
     */
    createPlayer() {
      this.jessibucaPlayer = new window.JessibucaPro(
        {
          container: document.getElementById('video'),
          autoWasm: true,
          background: "",
          controlAutoHide: false,
          debug: false,
          decoder: dependencyFile.decoder,
          forceNoOffscreen: true,
          hasAudio: true,
          hasVideo: true,
          heartTimeout: 5,
          heartTimeoutReplay: true,
          heartTimeoutReplayTimes: 3,
          hiddenAutoPause: false,
          hotKey: false,
          isFlv: false,
          isFullResize: false,
          isResize: false,
          keepScreenOn: false,
          loadingText: "",
          loadingTimeout: 10,
          loadingTimeoutReplay: true,
          loadingTimeoutReplayTimes: 3,
          openWebglAlignment: false,
          recordType: "webm",
          rotate: this.rotate,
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
          wcsUseVideoRender: true
        }
      );
      //如果超时没有传输数据，则重新取流
      this.jessibucaPlayer.on("delayTimeout",() => {
        console.error('delayTimeout')
      });
    },
    /**
     * 销毁
     */
    onDestroy() {
      this.jessibucaPlayer.destroy();
      this.jessibucaPlayer = null;
    },
    /**
     * 监听链接变化
     * @param url 链接
     */
    bindUrl(url) {
      if(url) {
        this.videoUrl = url;
        if(this.promise) {
          this.promise.then(() => {
            this.init();
          })
        }else {
          this.init();
        }
      }
    },
    /**
     * 监听角度变化
     * @param direction 角度
     */
    bindDirection(direction) {
      this.rotate = parseInt(direction);
    }
  },
}
</script>

<style scoped lang="scss">
.comp-player {
  width: 100%;
  height: 100%;
  position: relative;
  background-color: #000000;
  &-error {
    width: 100%;
    height: 100%;
    background-color: #222222;
    position: absolute;
    left: 0;
    top: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-direction: column;
    .icon {
      width: 194rpx;
      height: 128rpx;
      margin-bottom: 30rpx;
    }
    .text {
      height: 34rpx;
      font-weight: 400;
      font-size: 24rpx;
      color: rgba(255, 255, 255, 0.49);
      line-height: 34rpx;
    }
  }
}
</style>
