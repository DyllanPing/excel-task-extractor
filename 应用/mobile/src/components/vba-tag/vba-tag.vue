<template>
  <!--标签-->
  <view
    :class="{ [currentSize]: true, 'vba-tag': true }"
    :style="currentStyle.style"
  >
    {{ text }}
  </view>
</template>

<script>
export default {
  name: "VbaTag",
  props: {
    // 文本
    text: {
      type: String,
      default: "",
    },
    // 尺寸（small/middle/large）
    size: {
      type: String,
      default: "large",
      validator(value) {
        return ["small", "middle", "large"].includes(value);
      },
    },
  },
  computed: {
    // 标签尺寸
    currentSize() {
      return "vba-tag-" + this.size;
    },
    // 标签样式
    currentStyle() {
      return this.STATIC_STYLE_DICTIONARY.find((item) => item.text.includes(this.text)) || {};
    },
  },
  beforeCreate() {
    // 样式词典
    this.STATIC_STYLE_DICTIONARY = [
      {
        text: ["在线", "使用中"],
        style: {
          color: "#fff",
          backgroundColor: "rgba(40, 225, 240, 1)",
        },
      },
      {
        text: ["离线"],
        style: {
          color: " #fff",
          backgroundColor: "rgba(240, 18, 67,1)",
        },
      },
      {
        text: ["未注册", "未生效"],
        style: {
          color: "#fff",
          backgroundColor: "rgba(140, 145, 161, 1)",
        },
      },
      {
        text: ["未使用","注册中"],
        style: {
          color: "#fff",
          backgroundColor: "rgba(67, 111, 255, 1)",
        },
      },
      {
        text: ["已配置"],
        style: {
          color: "#fff",
          backgroundColor: "rgba(67, 111, 255, 1)",
          borderRadius: "4rpx",
        },
      },
      {
        text: [ "未配置"],
        style: {
          color: "#fff",
          backgroundColor: "rgba(140, 145, 161, 1)",
          borderRadius: "4rpx",
        },
      },
      {
        text: ["已到期", "已过期"],
        style: {
          color: "#fff",
          backgroundColor: "rgba(76, 80, 92, 1)",
        },
      },
    ];
  },
};
</script>

<style scoped lang="scss">
.vba-tag {
  box-sizing: border-box;
  display: flex;
  align-items: center;
  &-small {
    height: 32rpx;
    border-radius: 4rpx;
    padding: 0 8rpx;
    font-size: 22rpx;
  }
  &-middle {
    height: 38rpx;
    border-radius: 8rpx;
    padding: 0 12rpx;
    font-size: 24rpx;
  }
  &-large {
    height: 40rpx;
    border-radius: 20rpx;
    padding: 0 14rpx;
    font-size: 24rpx;
  }
}
</style>
