<!--
 - @author likj36
 - @time 2024/8/22
 - @description 系统logo组件
-->

<template>
  <div class="vbw-logo">
    <img
      class="vbw-logo__logo"
      src="favicon.ico"
      alt="logo"
    />
    <span
      :class="{login: isLogin}"
      class="vbw-logo__title"
    >
      {{ title }}
    </span>
  </div>
</template>

<script>
export default {
  name: "vbw-logo",
  props: {
    isLogin: {
      type: Boolean,
      default: false,
    },
  },
  computed: {
    // 获取标题
    title() {
      return process.env.VUE_APP_TITLE
    },
  },
}
</script>

<style scoped lang="scss">
.vbw-logo {
  caret-color: transparent;
  display: flex;
  align-items: center;
  &__logo {
    width: 42px;
    height: 42px;
    margin-right: 16px;
  }
  &__title {
    font-family: AlimamaShuHeiTi, serif;
    font-size: 32px;
    color: #4C4C4C;
  }
  .login {
    color: #1B46AB;
    // 渐变颜色
    background-image: linear-gradient(to top, #400862 10%, #494ACC 30%, #2599E2 80%, #008BBF 90%);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
  }
}
</style>
