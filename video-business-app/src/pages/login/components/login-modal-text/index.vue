<template>
  <view class="login-modal-text">
    为了更好的保障您的合法权益，请您阅读并同意以下协议
    <text
      class="link"
      @click="onToAgreementPage"
    >
      《用户协议》
    </text>
    、
    <text
      class="link"
      @click="onToPrivacyPage"
    >
      《隐私政策》
    </text>
  </view>
</template>

<script>
export default {
  name: "LoginModalText",
  methods: {
    /**
     * 跳转到协议页面
     */
    onToAgreementPage() {
      this.$tab.navigateTo("/pages/login/agreement/index");
    },
    /**
     * 跳转到隐私页面
     */
    onToPrivacyPage() {
      this.$tab.navigateTo("/pages/login/privacy/index");
    },
  },
};
</script>

<style scoped lang="scss">
.login-modal-text {
  color: #22222280;
  font-size: 28rpx;
  font-weight: 400;
  .link {
    color: #222222;
  }
}
</style>
