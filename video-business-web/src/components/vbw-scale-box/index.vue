<template>
  <!--自适应-->
  <div
    ref="scaleBox"
    class="scale-box"
    :id="id"
    :style="{
      ...style,
    }"
  >
    <slot />
  </div>
</template>

<script>
/**
 * id           元素ID
 * width        宽
 * height       高
 * delay        自适应缩放防抖延迟时间（ms）
 * isFlat       是否启用拉伸模式
 */
export default {
  name: "VbwScaleBox",
  props: {
    // 容器id
    id: {
      type: String,
      default: "app",
    },
    // 宽度
    width: {
      type: Number,
      default: 1920,
    },
    // 高度
    height: {
      type: Number,
      default: 1080,
    },
    // 自适应缩放防抖延迟时间（ms）
    delay: {
      type: Number,
      default: 100,
    },
    // 是否启用拉伸模式
    isFlat: {
      type: Boolean,
      default: true,
    },
  },
  data() {
    return {
      style: {
        width: 0,
        height: 0,
      },
      scale: 0,
      scaleX: 0,
      scaleY: 0,
    };
  },
  computed: {
    // 缩放值
    transform() {
      return this.isFlat ?
        `scaleX(var(--scaleX)) scaleY(var(--scaleY)) translate(-50%, -50%)` :
        `scale(var(--scale)) translate(-50%, -50%)`
    },
    // 根据当前路由配置，来决定是否缩放，并且默认值为 true
    isScale() {
      return this.$route.meta.isScale ?? true
    },
  },
  watch: {
    // 监听是否缩放值发生改变，来重新设置缩放值
    isScale() {
      this.setScale();
    },
  },
  beforeCreate() {
    this.notScaleStyle = {
      position: 'initial',
      width: '100vw',
      height: '100vh',
      transform: 'none',
    }
    this.scaleStyle = {
      position: 'fixed',
      left: '50%',
      top: '50%',
      'transform-origin': '0 0',
      'z-index': '999',
    }
  },
  mounted() {
    this.setScale();
    window.addEventListener("resize", this.debounce(this.setScale));
  },
  beforeDestroy() {
    window.removeEventListener("resize", this.debounce(this.setScale));
  },
  methods: {
    /**
     * 获取缩放值
     * @returns {number} 缩放值
     */
    getScale() {
      const { width, height } = this;
      // 高比
      const hh = window.innerHeight / height
      // 宽比
      const ww = window.innerWidth / width
      // 是否等比
      const isProportional = window.innerHeight *  width === window.innerWidth * height
      // 设置宽高
      this.style.width = width + 'px'
      this.style.height = (isProportional ? height : window.innerHeight / ww) + 'px'
      // 设置transform值
      this.style.transform = this.transform
      return ww < hh ? ww : hh
    },
    /**
     * 获取缩放值
     * @returns {number} 缩放值
     */
    getScaleX() {
      return window.innerWidth / parseInt(this.style.width)
    },
    /**
     * 获取缩放值
     * @returns {number} 缩放值
     */
    getScaleY() {
      return window.innerHeight / parseInt(this.style.height)
    },
    /**
     * 设置缩放值
     */
    setScale() {
      // 不缩放，赋值非缩放样式，并且返回
      if(!this.isScale) {
        this.style = this.notScaleStyle
        return
      }
      // 容器缩放
      else this.style = this.scaleStyle
      if (this.$refs.scaleBox) {
        this.scale = this.getScale();
        if (this.isFlat) {
          // 拉伸模式
          this.scaleX = this.getScaleX();
          this.scaleY = this.getScaleY();
          this.$refs.scaleBox.style.setProperty("--scaleX", this.scaleX);
          this.$refs.scaleBox.style.setProperty("--scaleY", this.scaleY);
        } else {
          // 等比缩放模式
          this.scale = this.getScale();
          this.$refs.scaleBox.style.setProperty("--scale", this.scale);
        }
        // 强制更新DOM，避免响应式不渲染
        this.$forceUpdate()
      }
    },
    /**
     * 防抖
     * @param fn 回调函数
     * @param delay 延迟时间
     * @returns {(function(): void)|*} 返回函数
     */
    debounce(fn, delay = this.delay) {
      let timer;
      return function () {
        const args = arguments;
        if (timer) clearTimeout(timer)
        timer = setTimeout(function () {
          timer = null;
          fn.apply(this, args);
        }, delay);
      };
    },
  },
};
</script>

<style lang="scss" scoped>
.scale-box {
  background-color: transparent;
}
</style>
