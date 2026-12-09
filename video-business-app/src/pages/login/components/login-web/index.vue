<template>
  <view>
    <vba-navbar :text="title" />
    <web-view
      :src="url"
      :fullscreen="false"
      :webview-styles="webviewStyles"
      :style="webviewStyles"
    />
  </view>
</template>

<script>
export default {
  props: {
    // 跳转地址
    url: {
      type: String,
      required: true,
    },
    // 标题
    title: {
      type: String,
      required: true,
    },
  },
  data() {
    const { screenHeight, screenWidth, safeAreaInsetsBottom, statusBarHeight, navBarHeight } = this.$store.state.system;
    return {
      webviewStyles: {
        // 高度为屏幕高度减去底部安全区高度、状态栏高度、自定义导航栏高度
        height: `${screenHeight - safeAreaInsetsBottom - statusBarHeight - navBarHeight}px`,
        progress: {
          color: "#FF3333",
        },
        width: `${screenWidth}px`,
        // 顶部偏移量为状态栏高度和自定义导航栏高度之和
        top: `${statusBarHeight + navBarHeight}px`,
      },
    };
  },
};
</script>
