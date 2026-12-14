<!--
 - @author likj36
 - @time 2024/8/26
 - @description 登录页底部信息
-->
<template>
  <view class="login-footer">
    <view
      class="login-footer__checkbox"
      :class="{ 'login-footer__checkbox--active': isAgree }"
      @click="isAgree = !isAgree"
    >
      <u-icon
        v-if="isAgree"
        name="checkbox-mark"
        size="28rpx"
        color="#fff"
      />
    </view>
    我已阅读并同意
    <text
      class="login-footer__link"
      @click="onToAgreementPage"
    >
      《用户协议》
    </text>
    、
    <text
      class="login-footer__link"
      @click="onToPrivacyPage"
    >
      《隐私政策》
    </text>
  </view>
</template>

<script>
export default {
  name: "LoginFooter",
  props: {
    value: {
      type: Boolean,
      required: true,
    },
  },
  computed: {
    // 是否同意
    isAgree: {
      get() {
        return this.value;
      },
      set(val) {
        this.$emit("input", val);
      },
    },
  },
  watch: {
    value: {
      handler(val) {
        this.isAgree = val;
      },
      immediate: true,
    },
  },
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
.login-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  position: absolute;
  bottom: 40rpx;
  width: calc(100% - 128rpx);
  text-align: center;
  color: #22222280;
  font-size: 28rpx;
  font-weight: 400;
  &__checkbox {
    width: 32rpx;
    height: 32rpx;
    border: 2rpx solid #222222;
    border-radius: 4rpx;
    margin-right: 16rpx;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  &__checkbox--active {
    background-color: #222222;
  }
  &__link {
    color: #222222;
  }
}
</style>
