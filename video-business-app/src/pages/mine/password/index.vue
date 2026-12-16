<template>
  <!-- 修改密码 -->
  <view class="mine-password">
    <vba-navbar text="手机号安全验证" />
    <view class="content">
      <text class="title">为确认身份，我们需验证您的安全手机</text>
      <view class="text">
        点击发送验证码按钮，将会发送一条带有验证码的短信至手机
        <text class="phone">{{ phone }}</text>
      </view>
      <vba-button
        text="发送验证码"
        @click="onToGetCodePage"
      />
    </view>
  </view>
</template>

<script>
import { mapGetters } from "vuex";
import { maskPhone } from "@/utils/common";

export default {
  name: "MinePassword",
  computed: {
    ...mapGetters(["username", "profilePic"]),
    phone() {
      return maskPhone(this.username);
    },
  },
  methods: {
    /**
     * 跳转到获取验证码页面
     */
    onToGetCodePage() {
      this.$tab.navigateTo("/pages/mine/password/code/index");
    },
  },
};
</script>

<style scoped lang="scss">
.mine-password {
  .content {
    padding: 48rpx 64rpx 0 64rpx;
    font-size: 32rpx;
    .title {
      font-weight: 700;
      color: #1e2128;
    }
    .text {
      margin-top: 24rpx;
      margin-bottom: 80rpx;
      color: #222222a6;
      .phone {
        color: #436fff;
      }
    }
  }
}
</style>
