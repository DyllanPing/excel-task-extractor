<template>
  <!--按钮-->
  <view
    class="vba-button"
    :class="{
      'vba-disabled': disabled,
      'vba-loading': loading,
    }"
    :style="{
      '--customColor': currentColor,
      '--customBorder': currentBorder,
      '--customFontWeight': currentFontWeight,
      '--customBorderRadius': currentBorderRadius,
      '--customHeight': `${currentHeight}px`,
      '--customBackgroundColor': currentBackgroundColor,
    }"
    @click="onClick"
  >
    <!--文本-->
    {{ text }}
    <!--加载中，禁止点击-->
    <text
      class="loading"
      v-if="loading"
    >
      ...
    </text>
  </view>
</template>

<script>
export default {
  name: "VbaButton",
  props: {
    // 文本
    text: {
      type: String,
      default: "",
    },
    // 类型(primary/text/danger)
    type: {
      type: String,
      default: "primary",
      validator(value) {
        return ["primary", "text", "danger"].includes(value);
      },
    },
    // 是否加载中
    loading: {
      type: Boolean,
      default: false,
    },
    // 是否禁用
    disabled: {
      type: Boolean,
      default: false,
    },
    // 按钮高度
    height: {
      type: [Number, String],
      default: 96,
    },
  },
  computed: {
    // 按钮高度，转换为px
    currentHeight() {
      return uni.upx2px(this.height);
    },
    // 根据属性设置按钮文本颜色
    currentColor() {
      return this.STATIC_COLOR_LIST[this.type];
    },
    // 根据属性设置按钮边框样式
    currentBorder() {
      return this.STATIC_BORDER_LIST[this.type];
    },
    // 根据属性设置文字粗细
    currentFontWeight() {
      return this.STATIC_FONT_WEIGHT_LIST[this.type];
    },
    // 根据属性设置按钮背景颜色
    currentBackgroundColor() {
      return this.STATIC_BACKGROUND_COLOR_LIST[this.type];
    },
    // 根据属性设置按钮圆角
    currentBorderRadius() {
      return this.STATIC_BORDER_RADIUS_LIST[this.type];
    },
  },
  beforeCreate() {
    // 颜色列表
    this.STATIC_COLOR_LIST = {
      text: "#4C505C",
      danger: "#F01243",
      primary: "#FFFFFF",
    };
    // 边框列表
    this.STATIC_BORDER_LIST = {
      text: "none",
      danger: "1px solid #F01243",
      primary: "none",
    };
    // 文字粗细列表
    this.STATIC_FONT_WEIGHT_LIST = {
      text: 400,
      danger: 400,
      primary: 500,
    };
    // 圆角列表
    this.STATIC_BORDER_RADIUS_LIST = {
      text: "none",
      danger: "4px",
      primary: "8px",
    };
    // 背景颜色列表
    this.STATIC_BACKGROUND_COLOR_LIST = {
      text: "none",
      danger: "#f012431a",
      primary: "#436FFF",
    };
  },
  methods: {
    /**
     * 点击事件
     */
    onClick() {
      // 禁止以及加载中不触发点击事件
      if (!(this.loading || this.disabled)) {
        this.$emit("click");
      }
    },
  },
};
</script>

<style scoped lang="scss">
.vba-button {
  width: 100%;
  height: var(--customHeight);
  line-height: var(--customHeight);
  background: var(--customBackgroundColor);
  opacity: 1;
  border-radius: var(--customBorderRadius);
  border: var(--customBorder);
  text-align: center;
  font-weight: var(--customFontWeight);
  font-size: 32rpx;
  color: var(--customColor);
  box-sizing: border-box;
}

.vba-loading {
  opacity: 0.6;
}

.vba-disabled {
  opacity: 0.5;
  background-color: #8c91a1;
}
</style>
