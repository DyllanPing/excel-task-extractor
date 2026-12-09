<template>
  <div
    class="login"
    @keydown.enter="onSubmit"
  >
    <!-- 登录页面logo -->
    <vbw-logo is-login />
    <!-- 登录页内容 -->
    <div class="login-container">
      <!-- 欢迎登录标题 -->
      <div
        v-if="!isResetPwd"
        class="login-container__title"
      >
        <span class="title">欢迎登录{{ title }}</span>
        <img
          class="image"
          src="~@/assets/images/login/login_text.png"
          alt="login"
        />
        <div class="line" />
      </div>
      <!-- tabs -->
      <div
        v-if="!isResetPwd"
        class="login-container__tabs"
      >
        <div
          v-for="(item, index) in ['短信登录', '密码登录']"
          :key="index"
          @click="onTabClick(index)"
          class="tabs__item"
          :class="{ 'tabs__item--active': curIndex === index }"
        >
          <span>{{ item }}</span>
          <div
            v-if="curIndex === index"
            class="bar"
          />
        </div>
      </div>
      <!-- 重置密码 返回表单 -->
      <div
        v-if="isResetPwd"
        class="login-container__reset"
      >
        <div
          class="reset-back"
          @click="curIndex = STATIC_CAPTCHA"
        >
          <img
            class="image"
            src="~@/assets/images/login/icon_back.png"
            alt="login"
          />
          <span>返回</span>
        </div>
        <div class="reset-title">重置密码</div>
      </div>
      <!-- 表单 -->
      <el-form
        :model="loginForm"
        :rules="loginRules"
        ref="loginForm"
        label-width="0"
      >
        <!-- 用户名 -->
        <el-form-item
          prop="username"
          key="username"
        >
          <InputPhone
            v-model="loginForm.username"
            placeholder="请输入手机号/账号"
            :maxlength="usernameMaxlength"
          />
        </el-form-item>
        <!-- 密码 -->
        <el-form-item
          v-if="isCaptcha"
          key="password"
          prop="password"
        >
          <InputPassword v-model="loginForm.password" />
        </el-form-item>
        <!-- 验证码 -->
        <el-form-item
          v-if="isCaptcha"
          key="captcha"
          prop="captcha"
        >
          <InputImageCode
            ref="captcha"
            v-model="loginForm.captcha"
            :code.sync="loginForm.key"
          />
        </el-form-item>
        <!-- 验证码 -->
        <el-form-item
          v-if="isPhone || isResetPwd"
          key="code"
          prop="code"
        >
          <InputPhoneCode
            :is-reset-pwd="isResetPwd"
            :username="loginForm.username"
            v-model="loginForm.code"
          />
        </el-form-item>
        <!-- 新密码 -->
        <el-form-item
          v-if="isResetPwd"
          key="newPassword"
          prop="newPassword"
        >
          <InputPassword
            placeholder="请输入新密码"
            v-model="loginForm.newPassword"
          />
        </el-form-item>
        <!-- 新密码 -->
        <el-form-item
          v-if="isResetPwd"
          key="newAgainPassword"
          prop="newAgainPassword"
        >
          <InputPassword
            placeholder="请再次输入新密码"
            v-model="loginForm.newAgainPassword"
          />
        </el-form-item>

        <!-- 记住密码与忘记密码 -->
        <el-form-item
          v-if="isCaptcha"
          class="login-container__pwd"
        >
          <el-checkbox v-model="loginForm.isRemember">记住密码</el-checkbox>
          <span
            class="forget"
            @click="curIndex = STATIC_RESET_PWD"
          >
            忘记密码
          </span>
        </el-form-item>
        <!-- 重置密码提示词 -->
        <div
          v-if="isResetPwd"
          class="login-container__tips"
        >
          <span>密码必须由大写英文字母、小写英文字母、数字和特殊字符组成，长度为 8 - 20位文本</span>
        </div>
        <!-- 按钮 -->
        <el-form-item class="login-container__btn">
          <el-button
            type="primary"
            @click="onSubmit"
            :loading="isLoading"
          >
            {{ buttonText }}
          </el-button>
        </el-form-item>
      </el-form>
      <template v-if="!isResetPwd">
        <div class="login-container__scan">
          <span class="text">移动端扫码</span>
          <div class="scan">
            <img
              class="image"
              src="~@/assets/images/login/icon_scan.png"
              alt="login"
            />
            <span>下载app(安卓)</span>
          </div>
        </div>
        <div class="login-container__privacy">
          <div class="text">
            <span>登录即同意</span>
            <span @click="onJump('agreement')">《用户协议》</span>
            <span>、</span>
            <span @click="onJump('privacy')">《隐私政策》</span>
          </div>
          <div class="line" />
        </div>
      </template>
    </div>
  </div>
</template>

<script>
import InputPhone from "@/views/login/components/input-phone";
import InputPassword from "@/views/login/components/input-password";
import InputImageCode from "@/views/login/components/input-image-code";
import InputPhoneCode from "@/views/login/components/input-phone-code";
import { regEx, STATIC } from "@/utils/constant";
import { base64 } from "@/utils/cryption";

export default {
  name: "Login",
  components: {
    InputPhone,
    InputPassword,
    InputImageCode,
    InputPhoneCode,
  },
  data() {
    return {
      // 登录方式，默认手机号登录
      curIndex: this.STATIC_PHONE,
      // 登录表单
      loginForm: {
        // 是否记住密码
        isRemember: false,
        // 手机号
        username: "",
        // 密码
        password: "",
        // 图像验证码的key
        key: "",
        // 图像验证码
        captcha: "",
        // 短信验证码
        code: "",
        // 重置密码
        newPassword: "",
        // 重置密码
        newAgainPassword: "",
      },
      // 是否提交加载
      isLoading: false,
    };
  },
  computed: {
    // 登录表单规则
    loginRules() {
      return {
        username: this.isCaptcha
          ? [
              { required: true, message: "请输入手机号/账号", trigger: ["blur", "change"] },
              {
                pattern: regEx.account,
                message: "手机号/账号需4-50位字母或数字",
                trigger: ["blur", "change"],
              },
            ]
          : [
              { required: true, message: "请输入手机号", trigger: ["blur", "change"] },
              { pattern: regEx.phone, message: "请输入正确的手机号", trigger: ["blur", "change"] },
            ],
        password: [
          {
            required: true,
            message: "请输入密码",
            trigger: ["blur", "change"],
          },
        ],
        captcha: [
          {
            required: true,
            message: "请输入验证码",
            trigger: ["blur", "change"],
          },
        ],
        code: [
          {
            required: true,
            message: "请输入验证码",
            trigger: ["blur", "change"],
          },
          {
            pattern: regEx.phoneCode,
            message: "验证码格式不正确",
            trigger: ["blur", "change"],
          },
        ],
        newPassword: [
          {
            required: true,
            message: "请输入新密码",
            trigger: ["blur", "change"],
          },
          {
            pattern: regEx.password,
            message: "新密码不符合要求",
            trigger: ["blur", "change"],
          },
        ],
        newAgainPassword: [
          {
            required: true,
            message: "请再次输入新密码",
            trigger: ["blur", "change"],
          },
          {
            validator: (rule, value, callback) => {
              if (value !== this.loginForm.newPassword) return callback(new Error("两次密码输入不一致，请重新输入"));
              return callback();
            },
            trigger: ["blur", "change"],
          },
        ],
      };
    },
    usernameMaxlength() {
      return STATIC.ACCOUNT_MAX_LENGTH;
    },
    // 获取标题
    title() {
      return process.env.VUE_APP_TITLE;
    },
    // 是否密码登录
    isCaptcha() {
      return this.curIndex === this.STATIC_CAPTCHA;
    },
    // 是否短信登录
    isPhone() {
      return this.curIndex === this.STATIC_PHONE;
    },
    // 是否重置密码
    isResetPwd() {
      return this.curIndex === this.STATIC_RESET_PWD;
    },
    // 按钮文字
    buttonText() {
      return this.isResetPwd ? "确认" : "登录";
    },
    redirect() {
      return "/";
    },
  },
  watch: {
    curIndex() {
      // 重置表单
      this.$refs.loginForm.resetFields();
    },
  },
  beforeCreate() {
    // 登录方式
    // 手机号
    this.STATIC_PHONE = 0;
    // 账号密码
    this.STATIC_CAPTCHA = 1;
    // 重置密码
    this.STATIC_RESET_PWD = 2;
  },
  created() {
    this.getLocalStorage();
  },
  methods: {
    /**
     * 点击切换登录方式
     * @param index
     */
    onTabClick(index) {
      this.curIndex = index;
    },
    /**
     * 提交表单
     */
    onSubmit() {
      this.$refs.loginForm.validate((valid) => {
        if (valid) {
          if (this.isCaptcha) this.loginByCaptcha();
          else if (this.isPhone) this.loginByPhone();
          else this.updatePassword();
        }
      });
    },
    /**
     * 跳转
     * @param name
     */
    onJump(name) {
      this.$router.push(`/login/${name}`);
    },
    /**
     * 账号密码登录
     */
    loginByCaptcha() {
      this.isLoading = true;
      this.$store
        .dispatch("loginByCaptcha", this.loginForm)
        .then(() => {
          if (this.loginForm.isRemember) this.saveLocalStorage();
          else this.clearLocalStorage();
          this.$message.success("登录成功");
          // 登录成功后先获取企业列表（首次登录且多企业时自动弹窗），再跳转首页
          this.$store.dispatch("fetchOwnerList", true).finally(() => {
            this.$router.push({ path: this.redirect });
          });
        })
        .catch(() => {
          this.$refs.captcha.updateCaptcha();
        })
        .finally(() => {
          this.isLoading = false;
        });
    },
    /**
     * 手机号登录
     */
    loginByPhone() {
      this.isLoading = true;
      this.$store
        .dispatch("loginByPhone", {
          ...this.loginForm,
        })
        .then(() => {
          this.$message.success("登录成功");
          // 登录成功后先获取企业列表（首次登录且多企业时自动弹窗），再跳转首页
          this.$store.dispatch("fetchOwnerList", true).finally(() => {
            this.$router.push({ path: this.redirect });
          });
        })
        .finally(() => {
          this.isLoading = false;
        });
    },
    /**
     * 修改密码
     */
    updatePassword() {
      this.isLoading = true;
      this.$store
        .dispatch("updatePassword", {
          ...this.loginForm,
          password: this.loginForm.newPassword,
        })
        .then((res) => {
          this.$message.success(res.data);
          // 登录方式切换
          this.curIndex = this.STATIC_CAPTCHA;
        })
        .finally(() => {
          this.isLoading = false;
        });
    },
    /**
     * 从本地获取密码
     */
    getLocalStorage() {
      const accountInfo = window.localStorage.getItem(STATIC.ACCOUNT_KEY);
      if (accountInfo) {
        const parseAccountInfo = JSON.parse(base64.de(accountInfo));
        if (parseAccountInfo?.isRemember) this.loginForm = { ...this.loginForm, ...parseAccountInfo };
      }
    },
    /**
     * 保存密码
     */
    saveLocalStorage() {
      const { isRemember, username, password } = this.loginForm;
      window.localStorage.setItem(STATIC.ACCOUNT_KEY, base64.en(JSON.stringify({ isRemember, username, password })));
    },
    /**
     * 清空密码
     */
    clearLocalStorage() {
      window.localStorage.removeItem(STATIC.ACCOUNT_KEY);
    },
  },
};
</script>

<style scoped lang="scss">
.login {
  width: 100%;
  height: 100%;
  background: transparent url("~@/assets/images/login/background.png") center/100% 100% no-repeat;
  position: relative;
  .vbw-logo {
    padding: 32px 0 0 56px;
  }

  &-container {
    position: absolute;
    right: 196px;
    top: 50%;
    transform: translateY(-50%);
    width: 528px;
    height: 674px;
    background: #ffffff;
    box-shadow: 0 0 10px 2px #0000001a;
    border-radius: 4px;
    padding: 64px 64px 40px 64px;
    &__title {
      position: relative;
      display: flex;
      align-items: center;
      margin-bottom: 42px;
      padding: 0 20px;
      caret-color: transparent;
      .line {
        width: 100%;
        height: 1px;
        background: #979797;
      }
      .title {
        position: absolute;
        left: 50%;
        padding: 0 32px;
        transform: translateX(-50%);
        font-family: PingFangSC-SNaNpxibold, serif;
        font-weight: 600;
        font-size: 24px;
        color: #000000d9;
        letter-spacing: 1.2px;
        background-color: white;
        white-space: nowrap;
      }
      .image {
        position: absolute;
        left: 50%;
        transform: translateX(-50%);
        top: -30px;
        width: 117px;
        height: 27px;
      }
    }
    &__tabs {
      padding: 0 40px;
      display: flex;
      justify-content: space-evenly;
      caret-color: transparent;
      .tabs__item {
        font-weight: 400;
        color: #000000a6;
        font-size: 18px;
        position: relative;
        cursor: pointer;
        .bar {
          width: 36px;
          height: 4px;
          background: #2d68f6;
          border-radius: 3px;
          position: absolute;
          left: 50%;
          transform: translateX(-50%);
          bottom: -8px;
        }
      }
      .tabs__item--active {
        span {
          font-family: PingFangSC-Medium, serif;
          font-weight: 500;
          color: #2d68f6;
        }
      }
    }
    &__reset {
      .reset-back {
        display: flex;
        align-items: center;
        cursor: pointer;
        img {
          width: 24px;
          height: 24px;
          margin-right: 8px;
        }
        span {
          font-family: PingFangSC-Medium, serif;
          font-weight: 500;
          font-size: 18px;
          color: #2d68f6;
        }
      }
      .reset-title {
        text-align: center;
        font-family: PingFangSC-Medium, serif;
        font-weight: 500;
        font-size: 18px;
        color: #000000d9;
      }
    }
    ::v-deep {
      .el-form {
        .el-form-item:first-child {
          margin-top: 34px;
        }
        .el-form-item {
          margin-top: 24px;
          .el-form-item__content {
            width: 100%;
            display: flex;
            align-items: center;
            justify-content: space-between;
            &::before,
            &::after {
              display: none;
            }
          }
        }
        .login-container__btn {
          width: 100%;
          .el-button {
            width: 100%;
            height: 54px;
            background: #2d68f6;
            box-shadow: 0 5px 12px 0 #2d68f652;
            border-radius: 4px;
            span {
              font-family: PingFangSC-Medium, serif;
              font-weight: 500;
              font-size: 20px;
              color: #ffffff;
              letter-spacing: 8px;
            }
            .el-icon-loading {
              font-size: 20px;
            }
          }
        }
      }
    }
    .login-container__pwd {
      ::v-deep {
        .el-checkbox {
          &__input {
            .el-checkbox__inner {
              display: flex;
              width: 18px;
              height: 18px;
              border-color: #0000001a;
              &::after {
                position: relative;
                left: 6px;
                top: 2px;
              }
            }
            &.is-checked {
              .el-checkbox__inner {
                border-color: #2d68f6;
                background-color: #2d68f6;
              }
              + .el-checkbox__label {
                color: #2d68f6;
              }
            }
          }
          &__label {
            font-size: 16px;
            padding-left: 8px;
          }
        }
      }
      .forget {
        font-weight: 400;
        font-size: 16px;
        color: #2d68f6;
        cursor: pointer;
      }
    }
    .login-container__scan {
      width: 100%;
      text-align: right;
      position: relative;
      .text {
        font-weight: 400;
        font-size: 14px;
        color: #2d68f6;
        text-decoration: underline;
        cursor: pointer;
        &:hover ~ .scan {
          opacity: 1;
          z-index: 1;
        }
      }
      .scan {
        position: absolute;
        transition: opacity 0.5s;
        top: 32px;
        right: -50px;
        opacity: 0;
        z-index: 0;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        padding: 24px;
        background: #ffffff;
        box-shadow: 0 0 10px 2px #0000001a;
        border-radius: 8px;
        .image {
          width: 120px;
          height: 120px;
          margin-bottom: 8px;
        }
        span {
          font-weight: 400;
          font-size: 14px;
          color: #00000073;
        }
      }
    }
    .login-container__tips {
      font-weight: 400;
      font-size: 14px;
      color: #00000073;
    }
    .login-container__privacy {
      position: absolute;
      left: 64px;
      right: 0;
      width: calc(100% - 64px - 64px);
      bottom: 0;
      display: flex;
      align-items: center;
      margin-bottom: 42px;
      caret-color: transparent;
      .line {
        width: 100%;
        height: 1px;
        border: 1px dashed #979797;
      }
      .text {
        position: absolute;
        left: 50%;
        padding: 0 12px;
        transform: translateX(-50%);
        color: #000000d9;
        background-color: white;
        white-space: nowrap;
        font-size: 14px;
        font-weight: 400;
        > :nth-child(n) {
          color: #00000073;
        }
        > :nth-child(2n) {
          cursor: pointer;
          color: #2d68f6;
        }
      }
    }
  }
}
</style>
