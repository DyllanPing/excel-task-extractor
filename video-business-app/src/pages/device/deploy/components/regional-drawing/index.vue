<template>
  <!--区域绘制-->
  <view class="regional-drawing">
    <!--播放器-->
    <view class="regional-drawing__player">
      <comp-player
        :url="videoUrl"
        direction="0"
      />
    </view>
    <!--未绘制-->
    <view
      class="regional-drawing__not-drawn"
      v-if="realityPoints.length === 0"
    >
      <view
        class="btn"
        @click="onDraw(false)"
      >
        点击全屏绘制
      </view>
    </view>
    <!--重新绘制-->
    <view
      class="regional-drawing__redraw"
      v-if="realityPoints.length > 0"
    >
      <!--提示-->
      <view class="remind">
        <image
          src="/static/images/device/monitor/icon_remind.png"
          class="icon"
        />
        点击重新绘制后，自动清除已绘制区域
      </view>
      <!--按钮-->
      <view class="btn">
        <vba-button
          text="重新绘制"
          type="danger"
          height="64"
          style="line-height: 62rpx"
          @click="onDraw(true)"
        />
      </view>
    </view>
    <!--canvas-->
    <canvas
      canvas-id="canvas"
      id="canvas"
      disable-scroll
      class="regional-drawing__canvas"
    />
  </view>
</template>

<script>
import CompPlayer from "@/pages/device/deploy/components/comp-player/index.vue";
import { startPlay } from "@/api/device/monitor";

export default {
  name: "RegionalDrawing",
  components: {
    CompPlayer,
  },
  props: {
    // 设备id
    equipmentId: {
      type: [Number, String],
      default: "",
    },
    // 选中算法
    currentAlgorithmId: {
      type: [Number, String],
      default: "",
    },
    // 绘制区域锚点
    drawPoints: {
      type: Array,
      default: () => [],
    },
    // 选中算法编码
    currentAlgorithmCode: {
      type: String,
      default: "",
    },
  },
  data() {
    return {
      // 画布实例
      canvasContext: null,
      // 横轴分辨率
      basicWidth: 1920,
      // 纵轴分辨率
      basicHeight: 1080,
      // 画布宽度
      canvasWidth: 0,
      // 画布高度
      canvasHeight: 0,
      // 坐标列表
      points: [],
      // 视频链接
      videoUrl: "",
    };
  },
  computed: {
    // 实际分辨率坐标列表
    realityPoints: {
      get() {
        return this.drawPoints;
      },
      set(val) {
        this.$emit("update:drawPoints", val);
      },
    },
  },
  mounted() {
    this.startPlay();
  },
  methods: {
    /**
     * 创建canvas实例
     */
    initCanvas() {
      this.canvasContext = uni.createCanvasContext("canvas");
      const query = uni.createSelectorQuery().in(this);
      query
        .select("#canvas")
        .boundingClientRect()
        .exec((res) => {
          this.canvasWidth = res[0].width.toFixed(0);
          this.canvasHeight = res[0].height.toFixed(0);
          if (this.realityPoints.length > 0) {
            this.transformPoints();
          }
        });
    },
    /**
     * 绘制区域
     * @param isClearable 是否清除锚点数据
     */
    onDraw(isClearable) {
      if (isClearable) {
        // 清空锚点数据
        this.realityPoints = [];
        this.points = [];
        // 清除canvas
        this.canvasContext.beginPath();
        this.canvasContext.draw();
      }
      uni.navigateTo({
        url: `/pages/device/draw/index?url=${this.videoUrl}&width=${this.basicWidth}&height=${this.basicHeight}&algorithmCode=${this.currentAlgorithmCode}`,
        events: {
          // 保存区域数据
          savePoints: (points) => {
            this.realityPoints = [...points];
            this.$nextTick(() => {
              this.transformPoints();
            });
          },
        },
      });
    },
    /**
     * 转换坐标列表
     */
    transformPoints() {
      this.points = [];
      this.realityPoints.forEach((item, index) => {
        const obj = {
          x: parseInt(((item.x * this.canvasWidth) / this.basicWidth).toFixed(0)),
          y: parseInt(((item.y * this.canvasHeight) / this.basicHeight).toFixed(0)),
        };
        this.points.push(obj);
        if (index === this.realityPoints.length - 1) {
          this.echoDraw();
        }
      });
    },
    // 回显已绘制区域
    echoDraw() {
      // 绘制点
      this.points.forEach((item) => {
        this.canvasContext.beginPath();
        this.canvasContext.arc(item.x, item.y, 4, 0, 2 * Math.PI);
        this.canvasContext.setFillStyle("#12DED8");
        this.canvasContext.fill();
      });
      // 绘制路线
      this.points.forEach((item, index) => {
        if (index === 0) {
          this.canvasContext.moveTo(item.x, item.y);
        }
        this.canvasContext.lineTo(item.x, item.y);
      });
      this.canvasContext.closePath();
      this.canvasContext.setFillStyle("rgba(18, 222, 216, 0.25)");
      this.canvasContext.fill();
      this.canvasContext.setStrokeStyle("#12DED8");
      this.canvasContext.stroke();
      this.canvasContext.draw();
    },
    /**
     * 点播
     */
    startPlay() {
      startPlay({ id: this.equipmentId })
        .then((res) => {
          this.videoUrl = res.data.flv;
          const videoInfo = res.data.tracks.filter((item) => item.codec_type === 0);
          this.basicWidth = videoInfo[0].width;
          this.basicHeight = videoInfo[0].height;
        })
        .finally(() => {
          this.initCanvas();
        });
    },
  },
};
</script>

<style scoped lang="scss">
.regional-drawing {
  width: 100%;
  height: 100%;
  position: relative;
  &__player {
    width: 100%;
    height: 518rpx;
    position: absolute;
  }
  &__not-drawn {
    width: 100%;
    height: 518rpx;
    position: absolute;
    background-color: rgba(34, 34, 34, 0.49);
    display: flex;
    align-items: center;
    justify-content: center;
    z-index: 10;
    .btn {
      width: 334rpx;
      height: 112rpx;
      background-image: url("@/static/images/device/deploy/icon_drawn.png");
      background-size: 100% 100%;
      font-weight: 500;
      font-size: 32rpx;
      color: #ffffff;
      line-height: 112rpx;
      text-align: center;
    }
  }
  &__redraw {
    width: 100%;
    height: 122rpx;
    position: absolute;
    top: 550rpx;
    display: flex;
    justify-content: center;
    flex-direction: column;
    align-items: center;
    .remind {
      width: 100%;
      height: 34rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 400;
      font-size: 24rpx;
      color: rgba(34, 34, 34, 0.4);
      margin-bottom: 24rpx;
      .icon {
        width: 28rpx;
        height: 28rpx;
        margin-right: 8rpx;
      }
    }
    .btn {
      width: 208rpx;
    }
  }
  &__canvas {
    width: 100%;
    height: 518rpx;
    position: absolute;
    z-index: 5;
  }
}
</style>
