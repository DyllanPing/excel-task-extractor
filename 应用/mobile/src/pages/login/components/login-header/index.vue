<!--
 - @author likj36
 - @time 2024/8/26
 - @description 登录页头部
-->
<template>
  <view class="login-header">
    <text class="login-header__text">Welcome！</text>
    <text class="login-header__text login-header__text--big">欢迎来到</text>
    <text class="login-header__text login-header__text--big">{{ systemName }}</text>
    <image
      class="login-header__image"
      src="~@/static/images/login/icon_smile.png"
    />
  </view>
</template>

<script>
export default {
  name: "LoginHeader",
  computed: {
    // 系统名称
    systemName() {
      return this.$store.state.system.systemName;
    },
  },
};
</script>

<style scoped lang="scss">
.login-header {
  display: flex;
  flex-direction: column;
  &__text {
    font-weight: 700;
    font-size: 54rpx;
    color: #0d0d0d;
  }
  &__text--big {
    font-size: 64rpx;
    color: #1e2128;
    letter-spacing: 2rpx;
  }
  &__image {
    width: 100rpx;
    height: 40rpx;
  }
}
</style>
