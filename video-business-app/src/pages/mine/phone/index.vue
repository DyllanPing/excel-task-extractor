<!--
 - @description 修改手机号
-->
<template>
  <view class="mine-phone">
    <vba-navbar :text="navbarText" />
    <view class="content">
      <!-- 步骤指示 -->
      <view class="steps">
        <view class="steps__item steps__item--active">
          <text class="steps__dot">1</text>
          <text class="steps__label">填写新手机号</text>
        </view>
        <view
          class="steps__line"
          :class="{ 'steps__line--active': isCodeStep }"
        />
        <view
          class="steps__item"
          :class="{ 'steps__item--active': isCodeStep }"
        >
          <text class="steps__dot">2</text>
          <text class="steps__label">验证码校验</text>
        </view>
      </view>

      <!-- 第一步：填写新手机号 -->
      <block v-if="!isCodeStep">
        <view class="intro">
          <text class="intro__title">请输入新手机号</text>
          <text class="intro__desc">验证码将发送至您填写的新手机号，而非当前登录手机号</text>
        </view>
        <u-form
          :model="phoneForm"
          :rules="phoneRules"
          ref="phoneForm"
        >
          <view class="card">
            <u-form-item prop="phoneNumber">
              <view class="field">
                <text class="field__label">
                  <text class="field__star">*</text>
                  新手机号
                </text>
                <view class="field__control">
                  <u-input
                    v-model="phoneForm.phoneNumber"
                    type="number"
                    maxlength="11"
                    border="none"
                    placeholder="请输入新手机号"
                    placeholderClass="placeholder"
                    clearable
                    @input="onPhoneInput"
                  />
                </view>
              </view>
            </u-form-item>
          </view>
        </u-form>
        <view class="notice">
          <u-icon
            name="info-circle"
            color="#ff9800"
            size="15"
          />
          <text class="notice__text">修改成功后需使用新手机号重新登录</text>
        </view>
        <view class="footer">
          <vba-button
            :loading="sending"
            text="发送验证码"
            @click="onSendCode"
          />
        </view>
      </block>

      <!-- 第二步：填写验证码 -->
      <block v-else>
        <view class="intro">
          <text class="intro__title">请填写短信验证码</text>
          <text class="intro__desc">
            验证码已发送至新手机号
            <text class="intro__phone">{{ maskedNewPhone }}</text>
            ，请查收短信
          </text>
        </view>
        <u-form
          :model="codeForm"
          :rules="codeRules"
          ref="codeForm"
        >
          <view class="card">
            <u-form-item prop="code">
              <view class="field">
                <text class="field__label">
                  <text class="field__star">*</text>
                  验证码
                </text>
                <view class="field__control">
                  <u-input
                    v-model="codeForm.code"
                    type="number"
                    :maxlength="PHONE_CODE_LENGTH"
                    border="none"
                    placeholder="请输入验证码"
                    placeholderClass="placeholder"
                    @input="onCodeInput"
                  >
                    <template slot="suffix">
                      <view class="resend">
                        <text class="resend__divider" />
                        <text
                          class="resend__text"
                          :class="{ 'resend__text--disabled': resendDisabled }"
                          @click="onResendCode"
                        >
                          {{ resendText }}
                        </text>
                      </view>
                    </template>
                  </u-input>
                </view>
              </view>
            </u-form-item>
          </view>
        </u-form>
        <view class="footer">
          <vba-button
            :loading="submitting"
            text="确认修改"
            @click="onConfirmChange"
          />
          <view
            class="back"
            @click="onBackToPhone"
          >
            手机号填写有误？返回修改
          </view>
        </view>
      </block>
    </view>
  </view>
</template>

<script>
import { mapGetters } from "vuex";
import { maskPhone } from "@/utils/common";
import { rsa } from "@/utils/cryption";
import { regEx, STATIC } from "@/utils/constant";
import { getUpdatePhoneMessageCode } from "@/api/login";
import { toast, loading, closeLoading } from "@/plugins/message";

export default {
  name: "MinePhone",
  data() {
    return {
      step: "send",
      sending: false,
      submitting: false,
      count: 0,
      timer: null,
      PHONE_CODE_LENGTH: STATIC.PHONE_CODE_LENGTH,
      phoneForm: {
        phoneNumber: "",
      },
      codeForm: {
        code: "",
      },
      phoneRules: {
        phoneNumber: [
          {
            required: true,
            message: "请输入新手机号",
            trigger: ["blur", "change"],
          },
          {
            validator: (rule, value, callback) => {
              if (!regEx.phone.test(value)) return callback(new Error("请输入正确的手机号"));
              if (value === this.username) return callback(new Error("新手机号不能与当前手机号相同"));
              return callback();
            },
            trigger: ["blur", "change"],
          },
        ],
      },
      codeRules: {
        code: [
          {
            required: true,
            message: "请输入验证码",
            trigger: ["blur", "change"],
          },
          {
            pattern: regEx.phoneCode,
            message: `请输入${STATIC.PHONE_CODE_LENGTH}位数字验证码`,
            trigger: ["blur", "change"],
          },
        ],
      },
    };
  },
  computed: {
    ...mapGetters(["username"]),
    isCodeStep() {
      return this.step === "code";
    },
    navbarText() {
      return this.isCodeStep ? "填写验证码" : "修改手机号";
    },
    maskedNewPhone() {
      return maskPhone(this.phoneForm.phoneNumber || "");
    },
    resendDisabled() {
      return this.count > 0 || this.sending;
    },
    resendText() {
      return this.count > 0 ? `重新发送 ${this.count}s` : "重新发送";
    },
  },
  onUnload() {
    this.clearCountDown();
  },
  methods: {
    onPhoneInput(value) {
      this.phoneForm.phoneNumber = String(value || "").trim();
    },
    onCodeInput(value) {
      this.codeForm.code = String(value || "").trim();
    },
    /**
     * 发送验证码至新手机号，成功后切换到验证码页并开始 60 秒倒计时
     */
    onSendCode() {
      if (this.sending) return;
      this.$refs.phoneForm
        .validate()
        .then(() => {
          this.requestCode(true);
        })
        .catch(() => {});
    },
    /**
     * 验证码页重新发送
     */
    onResendCode() {
      if (this.resendDisabled) return;
      this.requestCode(false);
    },
    /**
     * 请求新手机号验证码
     * @param {Boolean} switchStep 成功后是否进入填写验证码步骤
     */
    requestCode(switchStep) {
      this.sending = true;
      loading("发送中...");
      getUpdatePhoneMessageCode(rsa.en(this.phoneForm.phoneNumber))
        .then((res) => {
          toast(res.data || "验证码已发送");
          if (switchStep) this.step = "code";
          this.startCountDown(60);
        })
        .finally(() => {
          this.sending = false;
          closeLoading();
        });
    },
    /**
     * 返回第一步重新填写手机号
     */
    onBackToPhone() {
      this.step = "send";
      this.codeForm.code = "";
    },
    startCountDown(seconds = 60) {
      this.clearCountDown();
      const startTime = Date.now();
      this.count = seconds;
      this.timer = setInterval(() => {
        const time = seconds - Math.floor((Date.now() - startTime) / 1000);
        if (time <= 0) {
          this.clearCountDown();
          this.count = 0;
        } else {
          this.count = time;
        }
      }, 1000);
    },
    clearCountDown() {
      if (this.timer) {
        clearInterval(this.timer);
        this.timer = null;
      }
    },
    /**
     * 确认修改手机号
     */
    onConfirmChange() {
      if (this.submitting) return;
      this.$refs.codeForm
        .validate()
        .then(() => {
          this.submitting = true;
          loading("提交中...");
          this.$store
            .dispatch("updatePhone", {
              code: this.codeForm.code,
              newPhone: this.phoneForm.phoneNumber,
            })
            .then((res) => {
              toast(res.data || "完成手机号修改，请使用新手机号重新登录");
              this.onLogout();
            })
            .finally(() => {
              this.submitting = false;
              closeLoading();
            });
        })
        .catch(() => {});
    },
    /**
     * 退出登录并返回登录页
     */
    onLogout() {
      this.$store.dispatch("logout").finally(() => {
        this.$tab.reLaunch("/pages/login/index");
      });
    },
  },
};
</script>

<style scoped lang="scss">
.mine-phone {
  min-height: 100%;
  background: #f5f7f9;
  .content {
    padding: 32rpx 40rpx calc(48rpx + env(safe-area-inset-bottom)) 40rpx;
  }
  .steps {
    display: flex;
    align-items: center;
    padding: 0 8rpx 40rpx 8rpx;
    &__item {
      display: flex;
      align-items: center;
      column-gap: 12rpx;
    }
    &__dot {
      width: 36rpx;
      height: 36rpx;
      line-height: 36rpx;
      text-align: center;
      border-radius: 50%;
      font-size: 22rpx;
      color: #8a9099;
      background: #e8ebef;
    }
    &__label {
      font-size: 24rpx;
      color: #8a9099;
    }
    &__item--active {
      .steps__dot {
        color: #ffffff;
        background: #436fff;
      }
      .steps__label {
        font-weight: 500;
        color: #1e2128;
      }
    }
    &__line {
      flex: 1;
      height: 2rpx;
      margin: 0 16rpx;
      background: #e8ebef;
      &--active {
        background: #436fff;
      }
    }
  }
  .intro {
    display: flex;
    flex-direction: column;
    row-gap: 12rpx;
    padding-bottom: 32rpx;
    &__title {
      font-weight: 700;
      font-size: 36rpx;
      line-height: 50rpx;
      color: #101318;
    }
    &__desc {
      font-size: 26rpx;
      line-height: 40rpx;
      color: #747b87;
    }
    &__phone {
      font-weight: 500;
      color: #436fff;
    }
  }
  .card {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 32rpx;
    box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);
  }
  .field {
    display: flex;
    flex-direction: column;
    row-gap: 16rpx;
    width: 100%;
    &__label {
      font-weight: 500;
      font-size: 28rpx;
      color: #1e2128;
    }
    &__star {
      color: #ff5778;
    }
    &__control {
      width: 100%;
      height: 88rpx;
      padding: 0 24rpx;
      box-sizing: border-box;
      background: #f5f7f9;
      border: 2rpx solid #eef0f3;
      border-radius: 12rpx;
      display: flex;
      align-items: center;
    }
  }
  .resend {
    display: flex;
    align-items: center;
    column-gap: 20rpx;
    &__divider {
      width: 2rpx;
      height: 32rpx;
      background: #e8ebef;
    }
    &__text {
      font-size: 26rpx;
      color: #436fff;
      &--disabled {
        color: #8a9099;
      }
    }
  }
  .notice {
    display: flex;
    align-items: center;
    column-gap: 10rpx;
    padding: 24rpx 8rpx 0 8rpx;
    &__text {
      font-size: 24rpx;
      line-height: 34rpx;
      color: #747b87;
    }
  }
  .footer {
    margin-top: 56rpx;
  }
  .back {
    margin-top: 32rpx;
    text-align: center;
    font-size: 26rpx;
    color: #747b87;
  }
  ::v-deep .u-form-item__body {
    padding: 0 !important;
  }
  ::v-deep .u-input {
    flex: 1;
    padding: 0 !important;
    background: transparent !important;
    .uni-input-input {
      padding: 0 !important;
      font-weight: 500;
      font-size: 30rpx !important;
      color: #101318;
    }
    .placeholder {
      font-size: 28rpx !important;
      color: #8a9099 !important;
    }
  }
}
</style>
