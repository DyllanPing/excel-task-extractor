<template>
  <view
    v-if="visible"
    class="sign-board"
    @touchmove.stop.prevent="noop"
  >
    <!-- 竖屏机下 CSS 旋转成横屏白板；用户横握手写 -->
    <view class="sign-board__landscape">
      <view class="sign-board__toolbar">
        <view class="sign-board__action" @click.stop="onCancel">
          <text class="sign-board__action-text">取消</text>
        </view>
        <text class="sign-board__title">{{ title || "请签名" }}</text>
        <view class="sign-board__actions">
          <view class="sign-board__action" @click.stop="onClear">
            <text class="sign-board__action-text sign-board__action-text--link">
              清除
            </text>
          </view>
          <view
            class="sign-board__action sign-board__action--primary"
            @click.stop="onConfirm"
          >
            <text
              class="sign-board__action-text sign-board__action-text--primary"
            >
              完成
            </text>
          </view>
        </view>
      </view>

      <view class="sign-board__body">
        <text class="sign-board__hint">请横向握持手机，在空白区域书写签名</text>
        <view
          class="sign-board__canvas-wrap"
          @touchstart.stop.prevent="onTouchStart"
          @touchmove.stop.prevent="onTouchMove"
          @touchend.stop.prevent="onTouchEnd"
          @touchcancel.stop.prevent="onTouchEnd"
          @mousedown.stop.prevent="onMouseDown"
          @mousemove.stop.prevent="onMouseMove"
          @mouseup.stop.prevent="onMouseUp"
          @mouseleave.stop.prevent="onMouseUp"
        >
          <canvas
            class="sign-board__canvas"
            :style="canvasStyle"
            :canvas-id="canvasId"
            :id="canvasId"
            :disable-scroll="true"
          />
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { toast } from "@/plugins/message";

let boardSeq = 0;

const PEN_COLOR = "#1e2128";
const PEN_WIDTH = 3;

export default {
  name: "SignBoard",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    title: {
      type: String,
      default: "请签名",
    },
  },
  data() {
    boardSeq += 1;
    return {
      visible: false,
      canvasId: `signBoardCanvas${boardSeq}`,
      ctx: null,
      drawing: false,
      moved: false,
      hasDrawn: false,
      lastX: 0,
      lastY: 0,
      canvasWidth: 0,
      canvasHeight: 0,
      canvasRect: null,
      rotatedRect: true,
      usingTouch: false,
      mousePressed: false,
      confirming: false,
      scrollLocked: false,
      savedBodyStyle: null,
    };
  },
  computed: {
    canvasStyle() {
      if (!this.canvasWidth || !this.canvasHeight) {
        return "width:100%;height:100%;";
      }
      return `width:${this.canvasWidth}px;height:${this.canvasHeight}px;`;
    },
  },
  watch: {
    show: {
      immediate: true,
      handler(val) {
        if (val) {
          this.openBoard();
        } else if (this.visible) {
          this.teardownBoard();
        }
      },
    },
  },
  beforeDestroy() {
    this.unbindResize();
    this.unlockPageScroll();
  },
  methods: {
    noop() {},

    openBoard() {
      this.visible = true;
      this.hasDrawn = false;
      this.drawing = false;
      this.moved = false;
      this.usingTouch = false;
      this.mousePressed = false;
      this.confirming = false;
      this.lockPageScroll();
      this.bindResize();
      this.$nextTick(() => {
        setTimeout(() => {
          this.initCanvas();
        }, 80);
      });
    },

    teardownBoard() {
      this.visible = false;
      this.drawing = false;
      this.mousePressed = false;
      this.unbindResize();
      this.unlockPageScroll();
    },

    closeBoard() {
      this.teardownBoard();
      this.$emit("update:show", false);
      this.$emit("close");
    },

    lockPageScroll() {
      if (this.scrollLocked) return;
      this.scrollLocked = true;
      // #ifdef H5
      try {
        const body = document.body;
        const html = document.documentElement;
        this.savedBodyStyle = {
          bodyOverflow: body.style.overflow,
          bodyPosition: body.style.position,
          bodyTop: body.style.top,
          bodyWidth: body.style.width,
          htmlOverflow: html.style.overflow,
          scrollY: window.scrollY || window.pageYOffset || 0,
        };
        body.style.overflow = "hidden";
        body.style.position = "fixed";
        body.style.top = `-${this.savedBodyStyle.scrollY}px`;
        body.style.width = "100%";
        html.style.overflow = "hidden";
      } catch (e) {
        // ignore
      }
      // #endif
    },

    unlockPageScroll() {
      if (!this.scrollLocked) return;
      this.scrollLocked = false;
      // #ifdef H5
      try {
        const body = document.body;
        const html = document.documentElement;
        const saved = this.savedBodyStyle || {};
        body.style.overflow = saved.bodyOverflow || "";
        body.style.position = saved.bodyPosition || "";
        body.style.top = saved.bodyTop || "";
        body.style.width = saved.bodyWidth || "";
        html.style.overflow = saved.htmlOverflow || "";
        const y = Number(saved.scrollY || 0);
        if (y) window.scrollTo(0, y);
        this.savedBodyStyle = null;
      } catch (e) {
        // ignore
      }
      // #endif
    },

    initCanvas() {
      this.measureCanvasRect(() => {
        this.$nextTick(() => {
          this.ctx = uni.createCanvasContext(this.canvasId, this);
          this.clearCanvas();
        });
      });
    },

    measureCanvasRect(done) {
      // #ifdef H5
      try {
        const el =
          this.$el &&
          this.$el.querySelector &&
          this.$el.querySelector(".sign-board__canvas");
        if (el) {
          // offset* 是旋转前的布局尺寸；boundingClientRect 是旋转后的屏幕矩形
          const layoutW = Math.floor(el.offsetWidth || 0);
          const layoutH = Math.floor(el.offsetHeight || 0);
          const rect = el.getBoundingClientRect();
          if (layoutW && layoutH && rect.width && rect.height) {
            this.canvasWidth = layoutW;
            this.canvasHeight = layoutH;
            this.canvasRect = {
              left: rect.left,
              top: rect.top,
              right: rect.right,
              bottom: rect.bottom,
              width: rect.width,
              height: rect.height,
            };
            this.rotatedRect = Math.abs(rect.width - layoutW) > 1;
            if (typeof done === "function") done();
            return;
          }
        }
      } catch (e) {
        // fall through
      }
      // #endif
      uni
        .createSelectorQuery()
        .in(this)
        .select(".sign-board__canvas")
        .boundingClientRect((rect) => {
          if (rect && rect.width && rect.height) {
            // 白板整体 rotate(90deg)，量到的是旋转后的外接矩形，宽高与自身布局相反
            this.rotatedRect = rect.width < rect.height;
            this.canvasWidth = Math.floor(Math.max(rect.width, rect.height));
            this.canvasHeight = Math.floor(Math.min(rect.width, rect.height));
            this.canvasRect = rect;
          }
          if (typeof done === "function") done();
        })
        .exec();
    },

    bindResize() {
      // #ifdef H5
      if (!this.onViewportResize) {
        this.onViewportResize = () => {
          if (this.resizeTimer) clearTimeout(this.resizeTimer);
          this.resizeTimer = setTimeout(() => this.measureCanvasRect(), 200);
        };
      }
      window.addEventListener("resize", this.onViewportResize);
      // #endif
    },

    unbindResize() {
      // #ifdef H5
      if (this.onViewportResize) {
        window.removeEventListener("resize", this.onViewportResize);
      }
      if (this.resizeTimer) {
        clearTimeout(this.resizeTimer);
        this.resizeTimer = null;
      }
      // #endif
    },

    applyPenStyle() {
      if (!this.ctx) return;
      this.ctx.setStrokeStyle(PEN_COLOR);
      this.ctx.setLineWidth(PEN_WIDTH);
      this.ctx.setLineCap("round");
      this.ctx.setLineJoin("round");
    },

    clearCanvas() {
      if (!this.ctx) {
        this.ctx = uni.createCanvasContext(this.canvasId, this);
      }
      const width = this.canvasWidth || 300;
      const height = this.canvasHeight || 200;
      this.ctx.setFillStyle("#ffffff");
      this.ctx.fillRect(0, 0, width, height);
      this.ctx.draw(false);
      this.applyPenStyle();
      this.hasDrawn = false;
      this.drawing = false;
      this.moved = false;
    },

    getEventPoint(e) {
      const source =
        (e.touches && e.touches[0]) ||
        (e.changedTouches && e.changedTouches[0]) ||
        e;
      const clientX = source.clientX != null ? source.clientX : source.pageX;
      const clientY = source.clientY != null ? source.clientY : source.pageY;
      const rect = this.canvasRect;
      if (!rect || clientX == null || clientY == null) {
        // 兜底：部分平台的 touch 已是相对节点坐标
        if (source.x == null || source.y == null) return null;
        return { x: Number(source.x), y: Number(source.y) };
      }
      // 旋转 90° 后：屏幕纵向对应画布横向，屏幕横向反向对应画布纵向
      const point = this.rotatedRect
        ? { x: clientY - rect.top, y: rect.right - clientX }
        : { x: clientX - rect.left, y: clientY - rect.top };
      return {
        x: this.clampValue(point.x, this.canvasWidth),
        y: this.clampValue(point.y, this.canvasHeight),
      };
    },

    clampValue(value, max) {
      if (!max) return value;
      return Math.min(Math.max(value, 0), max);
    },

    startStroke(e) {
      if (!this.ctx || this.confirming) return;
      const point = this.getEventPoint(e);
      if (!point) return;
      this.applyPenStyle();
      this.drawing = true;
      this.moved = false;
      this.lastX = point.x;
      this.lastY = point.y;
    },

    moveStroke(e) {
      if (!this.drawing || !this.ctx || this.confirming) return;
      const point = this.getEventPoint(e);
      if (!point) return;
      // draw() 会清空指令队列，每段笔画都要重新设置笔触
      this.applyPenStyle();
      this.ctx.beginPath();
      this.ctx.moveTo(this.lastX, this.lastY);
      this.ctx.lineTo(point.x, point.y);
      this.ctx.stroke();
      this.ctx.draw(true);
      this.lastX = point.x;
      this.lastY = point.y;
      this.moved = true;
      this.hasDrawn = true;
    },

    endStroke() {
      if (this.drawing && !this.moved && this.ctx) {
        this.ctx.beginPath();
        this.ctx.setFillStyle(PEN_COLOR);
        this.ctx.arc(this.lastX, this.lastY, PEN_WIDTH / 2, 0, Math.PI * 2);
        this.ctx.fill();
        this.ctx.draw(true);
        this.hasDrawn = true;
      }
      this.drawing = false;
      this.moved = false;
    },

    onTouchStart(e) {
      this.usingTouch = true;
      this.startStroke(e);
    },

    onTouchMove(e) {
      this.moveStroke(e);
    },

    onTouchEnd() {
      this.endStroke();
    },

    onMouseDown(e) {
      if (this.usingTouch) return;
      this.mousePressed = true;
      this.startStroke(e);
    },

    onMouseMove(e) {
      if (this.usingTouch || !this.mousePressed) return;
      this.moveStroke(e);
    },

    onMouseUp() {
      if (this.usingTouch || !this.mousePressed) return;
      this.mousePressed = false;
      this.endStroke();
    },

    onClear() {
      if (this.confirming) return;
      this.clearCanvas();
    },

    onCancel() {
      if (this.confirming) return;
      this.closeBoard();
    },

    onConfirm() {
      if (this.confirming) return;
      if (!this.hasDrawn) {
        toast("请先完成签名");
        return;
      }
      this.confirming = true;
      uni.canvasToTempFilePath(
        {
          canvasId: this.canvasId,
          destWidth: this.canvasWidth || undefined,
          destHeight: this.canvasHeight || undefined,
          success: (res) => {
            const path = res.tempFilePath || "";
            this.confirming = false;
            if (!path) {
              toast("签名保存失败");
              return;
            }
            this.$emit("confirm", { path });
            this.closeBoard();
          },
          fail: () => {
            this.confirming = false;
            toast("签名保存失败");
          },
        },
        this
      );
    },
  },
};
</script>

<style lang="scss" scoped>
.sign-board {
  position: fixed;
  left: 0;
  top: 0;
  right: 0;
  bottom: 0;
  z-index: 10050;
  width: 100vw;
  height: 100vh;
  background: #1e2128;
  overflow: hidden;
  touch-action: none;
}

.sign-board__landscape {
  position: absolute;
  left: 0;
  top: 0;
  width: 100vh;
  height: 100vw;
  padding-left: var(--status-bar-height);
  box-sizing: border-box;
  background: #f5f7f9;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  transform-origin: top left;
  transform: rotate(90deg) translateY(-100%);
}

.sign-board__toolbar {
  flex-shrink: 0;
  height: 88rpx;
  padding: 0 28rpx;
  padding-left: calc(28rpx + constant(safe-area-inset-top));
  padding-left: calc(28rpx + env(safe-area-inset-top));
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
  box-shadow: 0 2rpx 8rpx rgba(30, 33, 40, 0.06);
  box-sizing: border-box;
}

.sign-board__title {
  flex: 1;
  margin: 0 16rpx;
  text-align: center;
  font-size: 30rpx;
  font-weight: 600;
  color: #1e2128;
  line-height: 42rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sign-board__actions {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.sign-board__action {
  min-width: 96rpx;
  height: 56rpx;
  padding: 0 18rpx;
  border-radius: 28rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;

  &--primary {
    background: #436fff;
  }
}

.sign-board__action-text {
  font-size: 26rpx;
  color: #1e2128;
  line-height: 36rpx;

  &--link {
    color: #436fff;
  }

  &--primary {
    color: #ffffff;
    font-weight: 500;
  }
}

.sign-board__body {
  flex: 1;
  min-height: 0;
  padding: 16rpx 24rpx 24rpx;
  padding-right: calc(24rpx + constant(safe-area-inset-bottom));
  padding-right: calc(24rpx + env(safe-area-inset-bottom));
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}

.sign-board__hint {
  flex-shrink: 0;
  margin-bottom: 12rpx;
  font-size: 24rpx;
  color: #8a9099;
  line-height: 34rpx;
}

.sign-board__canvas-wrap {
  flex: 1;
  min-height: 0;
  border: 2rpx dashed #d9dce2;
  border-radius: 12rpx;
  background: #ffffff;
  overflow: hidden;
  touch-action: none;
  box-sizing: border-box;
}

.sign-board__canvas {
  display: block;
  width: 100%;
  height: 100%;
  touch-action: none;
}
</style>
