<template>
  <!--video播放器-->
  <video
    :id="'comp-video-' + id"
    :ref="'comp-video-' + id"
    :muted="isMute"
    class="comp-video"
    :src="url"
    autoplay
    preload
    @loadedmetadata="applyPlaybackRate"
    @playing="applyPlaybackRate"
  />
</template>

<script>
export default {
  name: "CompVideo",
  props: {
    // id
    id: {
      type: [String, Number],
      default: "",
    },
    // 名称
    name: {
      type: String,
      default: "",
    },
    // 视频链接
    url: {
      type: String,
      default: "",
    },
    // 播放速度
    speed: {
      type: Number,
      default: 1,
    },
  },
  data() {
    return {
      // 是否静音
      isMute: true,
    };
  },
  watch: {
    // 监听倍速变化
    speed() {
      this.applyPlaybackRate();
    },
    // 切换视频时 src 变化会重置 playbackRate，需重新应用当前倍速
    url() {
      this.$nextTick(this.applyPlaybackRate);
    },
  },
  mounted() {
    this.applyPlaybackRate();
  },
  beforeDestroy() {
    this.onPause();
  },
  methods: {
    /**
     * 应用播放倍速
     */
    applyPlaybackRate() {
      const video = this.$refs["comp-video-" + this.id];
      if (video) {
        video.playbackRate = this.speed;
      }
    },
    /**
     * 播放
     */
    onPlay() {
      this.applyPlaybackRate();
      this.$refs["comp-video-" + this.id].play();
    },
    /**
     * 截图
     */
    onScreenshot() {
      const canvas = document.createElement("canvas");
      const video = document.getElementById("comp-video-" + this.id);
      // 设置canvas大小
      canvas.width = video.videoWidth ? video.videoWidth : 1920;
      canvas.height = video.videoHeight ? video.videoHeight : 1080;
      // 将video内容绘制到canvas上
      const context = canvas.getContext("2d");
      context.drawImage(this.$refs["comp-video-" + this.id], 0, 0);
      // 获取截图后的Data URL并保存到data属性中
      const imgUrl = canvas.toDataURL("image/png");
      const a = document.createElement("a");
      a.href = imgUrl;
      a.download = this.name + " " + new Date().getTime();
      a.click();
    },
    /**
     * 暂停
     */
    onPause() {
      this.$refs["comp-video-" + this.id].pause();
    },
    /**
     * 静音控制
     */
    onMuteControl() {
      this.isMute = !this.isMute;
    },
    /**
     * 进度控制
     * @param currentTime 滑动时间
     */
    onSeekControl(currentTime) {
      this.$refs["comp-video-" + this.id].currentTime = currentTime;
    },
  },
};
</script>

<style scoped lang="scss">
.comp-video {
  width: 100%;
  height: 100%;
  background-color: #000000;
  object-fit: fill;
}
</style>
