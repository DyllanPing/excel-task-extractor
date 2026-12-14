<!--
 - @author likj36
 - @time 2024/8/26
 - @description 账号密码登录
-->
<template>
  <view
    class="login-captcha"
    :class="{ 'login-captcha--has-preview': hasPreview }"
  >
    <login-preview-bar @visible-change="onPreviewVisible" />
    <LoginHeader />
    <view class="login-captcha-content">
      <u-form
        :model="loginForm"
        :rules="loginRules"
        ref="loginForm"
      >
        <u-form-item prop="username">
          <vba-input
            v-model="loginForm.username"
            type="phone"
            subtitle="请输入手机号/账号"
            :maxlength="accountMaxLength"
          />
        </u-form-item>
        <u-form-item prop="password">
          <vba-input
            v-model="loginForm.password"
            type="password"
            subtitle="密码"
          />
        </u-form-item>
        <u-form-item prop="captcha">
          <vba-input
            ref="captcha"
            v-model="loginForm.captcha"
            type="captcha"
            subtitle="验证码"
            :code.sync="loginForm.key"
          />
        </u-form-item>
      </u-form>
      <view
        class="login-captcha-remember"
        @click="rememberPassword = !rememberPassword"
      >
        <view
          class="login-captcha-remember__checkbox"
          :class="{ 'login-captcha-remember__checkbox--active': rememberPassword }"
        >
          <u-icon
            v-if="rememberPassword"
            name="checkbox-mark"
            size="24rpx"
            color="#fff"
          />
        </view>
        <text class="login-captcha-remember__text">记住密码</text>
      </view>
      <vba-button
        text="立即登录"
        :height="112"
        @click="onValidateLogin"
        :loading="isLoading"
      />
      <text
        class="text"
        @click="onToLoginPage"
      >
        验证码登录
      </text>
    </view>
    <LoginFooter v-model="loginForm.isAgree" />
    <!-- 如果没有在没有同意的情况下，点击获取验证码，则弹出弹窗 -->
    <vba-modal
      title="用户协议及隐私政策"
      :showModal="isShowModal"
      @cancel="isShowModal = false"
      @confirm="onLogin"
    >
      <LoginModalText />
    </vba-modal>
  </view>
</template>

<script>
import LoginHeader from "@/pages/login/components/login-header";
import LoginFooter from "@/pages/login/components/login-footer";
import LoginModalText from "@/pages/login/components/login-modal-text";
import LoginPreviewBar from "@/pages/login/components/login-preview-bar";
import { STATIC } from "@/utils/constant";
import { aes } from "@/utils/cryption";

// 记住密码本地存储键
const REMEMBER_PASSWORD_KEY = "login_remember_password";

export default {
  name: "LoginCaptcha",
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
        username: "",
        password: "",
        captcha: "",
        isAgree: false,
        key: "",
      },
      // 是否显示弹窗
      isShowModal: false,
      // 是否记住密码
      rememberPassword: false,
      // 是否加载中
      isLoading: false,
      // 表单验证规则
      loginRules: {
        username: [
          {
            type: "string",
            required: true,
            message: "请输入手机号/账号",
            trigger: ["blur", "change"],
          },
          {
            max: STATIC.ACCOUNT_MAX_LENGTH,
            message: `账号不能超过${STATIC.ACCOUNT_MAX_LENGTH}个字符`,
            trigger: ["blur", "change"],
          },
        ],
        password: [
          {
            type: "string",
            required: true,
            message: "请输入验证码密码",
            trigger: "blur",
          },
        ],
        captcha: [
          {
            required: true,
            message: "请输入验证码",
            trigger: ["blur", "change"],
          },
        ],
      },
    };
  },
  computed: {
    // 账号最大长度
    accountMaxLength() {
      return STATIC.ACCOUNT_MAX_LENGTH;
    },
  },
  created() {
    this.onFillRememberedAccount();
  },
  methods: {
    /**
     * 发版预告显隐，用来让开顶部滚动条
     */
    onPreviewVisible(visible) {
      this.hasPreview = !!visible;
    },
    /**
     * 账号密码登录
     */
    onValidateLogin() {
      this.$refs.loginForm.validate().then(() => {
        this.isShowModal = !this.loginForm.isAgree;
        if (this.loginForm.isAgree) {
          this.onLogin();
        }
      });
    },
    /**
     * 登录
     */
    onLogin() {
      this.isLoading = true;
      this.$store
        .dispatch("loginByCaptcha", this.loginForm)
        .then(() => {
          this.onSaveRememberedAccount();
        })
        .catch(() => {
          // 登录失败重新获取验证码
          this.$refs.captcha.updateCaptcha();
          // 将弹窗隐藏
          this.isShowModal = false;
        })
        .finally(() => {
          this.isLoading = false;
        });
    },
    /**
     * 回填本地记住的账号密码
     */
    onFillRememberedAccount() {
      try {
        const remembered = uni.getStorageSync(REMEMBER_PASSWORD_KEY);
        if (!remembered) return;
        const { username, password } = JSON.parse(aes.de(remembered));
        if (!username || !password) return;
        this.loginForm.username = username;
        this.loginForm.password = password;
        this.rememberPassword = true;
      } catch (e) {
        uni.removeStorageSync(REMEMBER_PASSWORD_KEY);
      }
    },
    /**
     * 登录成功后按勾选状态保存/清除本地账号密码
     */
    onSaveRememberedAccount() {
      if (!this.rememberPassword) {
        uni.removeStorageSync(REMEMBER_PASSWORD_KEY);
        return;
      }
      const { username, password } = this.loginForm;
      uni.setStorageSync(REMEMBER_PASSWORD_KEY, aes.en(JSON.stringify({ username, password })));
    },
    /**
     * 跳转到账号密码登录页面
     */
    onToLoginPage() {
      this.$tab.reLaunch(`/pages/login/index`);
    },
  },
};
</script>

<style scoped lang="scss">
.login-captcha {
  width: 100vw;
  height: 100vh;
  background: transparent url("~@/static/images/login/background.png") center/100% 100%;
  padding: 130rpx 64rpx 16rpx 64rpx;
  position: relative;
  &--has-preview {
    padding-top: calc(var(--status-bar-height) + 80rpx);
  }
  &-remember {
    display: flex;
    align-items: center;
    align-self: flex-start;
    margin-top: 32rpx;
    font-weight: 400;
    font-size: 28rpx;
    color: #222222;
    &__checkbox {
      width: 32rpx;
      height: 32rpx;
      border: 2rpx solid #222222;
      border-radius: 4rpx;
      margin-right: 12rpx;
      display: flex;
      align-items: center;
      justify-content: center;
    }
    &__checkbox--active {
      background-color: #222222;
    }
  }
  &-content {
    display: flex;
    flex-direction: column;
    align-items: center;
    margin-top: 176rpx;
    ::v-deep {
      .u-form {
        width: 100%;
      }
      .vba-button {
        margin: 72rpx 0 64rpx 0;
      }
    }
  }
}
</style>
