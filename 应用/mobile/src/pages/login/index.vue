<template>
  <view
    class="login"
    :class="{ 'login--has-preview': hasPreview }"
  >
    <login-preview-bar @visible-change="onPreviewVisible" />
    <LoginHeader />
    <view class="login-content">
      <u-form
        :model="loginForm"
        :rules="loginRules"
        ref="loginForm"
      >
        <u-form-item prop="username">
          <vba-input
            v-model="loginForm.username"
            type="phone"
            subtitle="手机号码"
          />
        </u-form-item>
      </u-form>
      <vba-button
        :loading="loading"
        text="获取验证码"
        :height="112"
        @click="onGetCode"
      />
      <text
        class="text"
        @click="onToCaptchaPage"
      >
        账号密码登录
      </text>
    </view>
    <LoginFooter v-model="loginForm.isAgree" />
    <!-- 如果没有在没有同意的情况下，点击获取验证码，则弹出弹窗 -->
    <vba-modal
      title="用户协议及隐私政策"
      :showModal="isShowModal"
      @cancel="isShowModal = false"
      @confirm="onToGetCodePage"
    >
      <LoginModalText />
    </vba-modal>
    <!-- 更新弹窗 -->
    <vba-update />
  </view>
</template>

<script>
import LoginHeader from "@/pages/login/components/login-header";
import LoginFooter from "@/pages/login/components/login-footer";
import LoginModalText from "@/pages/login/components/login-modal-text";
import LoginPreviewBar from "@/pages/login/components/login-preview-bar";
import { regEx } from "@/utils/constant";
import { aes, rsa } from "@/utils/cryption";
import { getPhoneCode } from "@/api/login";
export default {
  components: {
    LoginHeader,
    LoginFooter,
    LoginModalText,
    LoginPreviewBar,
  },
  data() {
    return {
      // 是否展示发版预告
      hasPreview: false,
      // 表单数据
      loginForm: {
        // 账号
        username: "",
        // 是否同意用户协议、隐私政策
        isAgree: false,
      },
      // 加载中
      loading: false,
      // 是否显示弹窗
      isShowModal: false,
      // 表单验证规则
      loginRules: {
        username: [
          {
            type: "number",
            required: true,
            message: "请输入手机号",
            trigger: ["blur", "change"],
          },
          {
            validator: (rule, value, callback) => {
              const isPhone = regEx.phone.test(value);
              if (!isPhone) return callback(new Error("请输入正确的手机号"));
              return callback();
            },
            trigger: ["blur", "change"],
          },
        ],
      },
    };
  },
  methods: {
    /**
     * 发版预告显隐，用来让开顶部滚动条
     */
    onPreviewVisible(visible) {
      this.hasPreview = !!visible;
    },
    /**
     * 获取验证码
     */
    onGetCode() {
      this.$refs.loginForm
        .validate()
        .then(() => {
          this.isShowModal = !this.loginForm.isAgree;
          if (this.loginForm.isAgree) {
            this.onToGetCodePage();
          }
        })
        .catch((err) => {
          console.log(err);
        });
    },
    /**
     * 获取手机验证码，如果成功则跳转到获取验证码页面
     */
    onToGetCodePage() {
      if (this.loading) return;
      this.loading = true;
      getPhoneCode(rsa.en(this.loginForm.username))
        .then((res) => {
          this.$message.toast(res.data);
          this.$tab.navigateTo(`/pages/login/code/index?phone=${encodeURIComponent(aes.en(this.loginForm.username))}`);
        })
        .finally(() => {
          this.loading = false;
        });
    },
    /**
     * 跳转到账号密码登录页面
     */
    onToCaptchaPage() {
      this.$tab.reLaunch(`/pages/login/captcha/index`);
    },
  },
};
</script>

<style lang="scss" scoped>
.login {
  width: 100vw;
  height: 100vh;
  background: transparent url("~@/static/images/login/background.png") center/100% 100%;
  padding: 130rpx 64rpx 16rpx 64rpx;
  position: relative;
  &--has-preview {
    padding-top: calc(var(--status-bar-height) + 80rpx);
  }
  &-content {
    display: flex;
    flex-direction: column;
    align-items: center;
    width: calc(100% - 128rpx);
    position: absolute;
    top: 50%;
    transform: translateY(-50%);
    .vba-button {
      margin: 32rpx 0 64rpx 0;
    }
    .u-form {
      width: 100%;
    }
    .text {
      font-weight: 400;
      font-size: 32rpx;
      color: #222222;
    }
  }
}
</style>
