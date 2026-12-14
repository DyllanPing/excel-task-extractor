<template>
  <!--区域绘制-->
  <view class="draw-container">
    <!--返回-->
    <image
      src="@/static/images/device/draw/icon_return.png"
      class="back"
      @click="onBack"
    />
    <!--视频-->
    <view class="player">
      <comp-player
        :url="videoUrl"
        direction="90"
      />
      <!--提示-->
      <view class="player-remind">
        <image
          src="/static/images/device/draw/icon_remind_white.png"
          class="icon"
        />
        计时5s自动选定锚点，并框选已选范围
      </view>
    </view>
    <!--保存-->
    <view
      class="save"
      @click="onSavePoints"
      v-if="!isDrawing"
    >
      保存
    </view>
    <!--取消-->
    <view
      class="cancel"
      @click="onCancel"
      v-if="!isDrawing"
    >
      取消
    </view>
    <!--canvas-->
    <canvas
      canvas-id="canvas"
      id="canvas"
      disable-scroll
      class="canvas"
      @click="onAddPoint"
    />
  </view>
</template>

<script>
import CompPlayer from "@/pages/device/deploy/components/comp-player/index.vue";
import { toast } from "@/plugins/message";
import { STATIC } from "@/utils/constant";

export default {
  name: "DeviceDraw",
  components: {
    CompPlayer,
  },
  data() {
    return {
      // 定时器
      timer: null,
      // 画布实例
      canvasContext: null,
      // 横轴分辨率
      basicWidth: 1920,
      // 纵轴分辨率
      basicHeight: 1080,
      // 坐标列表
      points: [],
      // 画布宽度
      canvasWidth: 0,
      // 画布高度
      canvasHeight: 0,
      // 实际分辨率坐标列表
      realityPoints: [],
      // 是否绘制中
      isDrawing: true,
      // 视频链接
      videoUrl: "",
      // 是否特殊处理
      isSpecialTreatment: false,
    };
  },
  onLoad(option) {
    this.videoUrl = option.url;
    this.basicWidth = option.width;
    this.basicHeight = option.height;
    this.isSpecialTreatment = STATIC.SPECIAL_TREATMENT_CODES.includes(option.algorithmCode);
  },
  onReady() {
    this.initCanvas();
  },
  onHide() {
    this.timer && clearTimeout(this.timer);
  },
  methods: {
    /**
     * 返回
     */
    onBack() {
      this.$tab.navigateBack();
    },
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
        });
    },
    /**
     * 添加锚点
     * @param e 锚点相关数据
     */
    onAddPoint(e) {
      if (this.isDrawing) {
        this.points.push({
          x: e.detail.x,
          y: e.detail.y - e.target.offsetTop,
        });
        this.points.forEach((item) => {
          this.canvasContext.beginPath();
          this.canvasContext.arc(item.x, item.y, 4, 0, 2 * Math.PI);
          this.canvasContext.setFillStyle("#FFFFFF");
          this.canvasContext.fill();
          this.canvasContext.setStrokeStyle("#12DED8");
          this.canvasContext.stroke();
        });
        this.canvasContext.draw();
        this.timer && clearTimeout(this.timer);
        if ((this.isSpecialTreatment && this.points.length >= 2) || this.points.length >= 10) {
          this.onDraw();
        } else {
          this.timer = setTimeout(() => {
            this.onDraw();
          }, 5000);
        }
      }
    },
    /**
     * 保存绘制
     */
    onDraw() {
      if (this.isSpecialTreatment && this.points.length < 2) {
        toast("请最少选择2个锚点");
      } else if (!this.isSpecialTreatment && this.points.length < 3) {
        toast("请最少选择3个锚点");
      } else {
        this.isDrawing = false;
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
        // 记录实际分辨率坐标点
        this.realityPoints = [];
        this.points.forEach((item) => {
          const obj = {
            x: parseInt(((item.y * this.basicWidth) / this.canvasHeight).toFixed(0)),
            y: parseInt((((this.canvasWidth - item.x) * this.basicHeight) / this.canvasWidth).toFixed(0)),
          };
          this.realityPoints.push(obj);
        });
        this.points = [];
      }
    },
    /**
     * 保存
     */
    onSavePoints() {
      const eventChannel = this.getOpenerEventChannel();
      eventChannel.emit("savePoints", this.realityPoints);
      this.onBack();
    },
    /**
     * 取消
     */
    onCancel() {
      // 清空锚点数据
      this.realityPoints = [];
      this.points = [];
      // 清除canvas
      this.canvasContext.beginPath();
      this.canvasContext.draw();
      // 开始绘制
      this.isDrawing = true;
    },
  },
};
</script>

<style scoped lang="scss">
.draw-container {
  width: 750rpx;
  height: 100vh;
  padding-top: var(--status-bar-height);
  box-sizing: border-box;
  background-color: #f5f7f9;
  position: relative;
  .back {
    width: 48rpx;
    height: 48rpx;
    margin: 24rpx 0;
    position: absolute;
    top: var(--status-bar-height);
    right: 40rpx;
  }
  .player {
    width: 100%;
    height: calc(100% - 216rpx - var(--status-bar-height));
    position: absolute;
    top: calc(96rpx + var(--status-bar-height));
    &-remind {
      width: 468rpx;
      height: 34rpx;
      font-weight: 500;
      font-size: 24rpx;
      color: #ffffff;
      display: flex;
      align-items: center;
      justify-content: center;
      position: absolute;
      left: -200rpx;
      top: 50%;
      transform: rotate(90deg) translateY(-50%);
      .icon {
        width: 44rpx;
        height: 44rpx;
        transform: rotate(90deg);
        margin-right: 8rpx;
      }
    }
  }
  .save {
    width: 96rpx;
    height: 64rpx;
    background: #436fff;
    border-radius: 8rpx;
    font-weight: 400;
    font-size: 28rpx;
    color: #ffffff;
    text-align: center;
    line-height: 64rpx;
    position: absolute;
    right: 16rpx;
    bottom: 0;
    transform: rotate(90deg) translateX(-32rpx);
  }
  .cancel {
    width: 96rpx;
    height: 64rpx;
    border-radius: 8rpx;
    background: #ffffff;
    border: 2rpx solid #588df4;
    font-weight: 400;
    font-size: 28rpx;
    color: #436fff;
    text-align: center;
    line-height: 64rpx;
    position: absolute;
    right: 16rpx;
    bottom: 118rpx;
    transform: rotate(90deg) translateX(-32rpx);
    z-index: 10;
  }
  .canvas {
    width: 100%;
    height: calc(100% - 216rpx - var(--status-bar-height));
    position: absolute;
    top: calc(96rpx + var(--status-bar-height));
  }
}
</style>
