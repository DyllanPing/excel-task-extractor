<!--
 - @author likj36
 - @time 2024/8/26
 - @description 输入框
-->
<template>
  <view
    class="vba-input"
    :style="style"
  >
    <!-- 文本 -->
    <u-input
      v-if="type === STATIC_TYPE_LIST.TEXT"
      :class="type"
      v-model="curValue"
      :placeholder="curPlaceholder"
      :maxlength="phoneMaxLength"
      placeholderClass="placeholder"
      @input="onInput"
      clearable
    />
    <!-- 手机号 -->
    <u-input
      v-if="type === STATIC_TYPE_LIST.PHONE"
      v-model="curValue"
      :placeholder="curPlaceholder"
      placeholderClass="placeholder"
      @input="onInput"
      :maxlength="phoneMaxLength"
      :type="phoneInputType"
      clearable
    />
    <!-- 密码 -->
    <u-input
      v-if="type === STATIC_TYPE_LIST.PASSWORD && !isShow"
      key="password"
      v-model="curValue"
      :placeholder="curPlaceholder"
      placeholderClass="placeholder"
      @input="onInput"
      :maxlength="PASSWORD_MAX_LENGTH"
      type="password"
      clearable
    >
      <template slot="suffix">
        <image
          @click="isShow = !isShow"
          class="image"
          src="~@/static/images/components/input_hide.png"
        />
      </template>
    </u-input>
    <u-input
      v-if="type === STATIC_TYPE_LIST.PASSWORD && isShow"
      key="password-text"
      v-model="curValue"
      :placeholder="curPlaceholder"
      placeholderClass="placeholder"
      @input="onInput"
      :maxlength="PASSWORD_MAX_LENGTH"
      clearable
    >
      <template slot="suffix">
        <image
          @click="isShow = !isShow"
          class="image"
          src="~@/static/images/components/input_show.png"
        />
      </template>
    </u-input>
    <!-- 数字 -->
    <!-- 账号密码验证码 -->
    <u-input
      v-if="type === STATIC_TYPE_LIST.CAPTCHA"
      :class="type"
      v-model="curValue"
      :placeholder="curPlaceholder"
      placeholderClass="placeholder"
      @input="onInput"
      maxlength="5"
    >
      <template slot="suffix">
        <image
          @click="onChangeCapture"
          class="image-captcha"
          :src="imageBase64"
        />
      </template>
    </u-input>
    <!-- 手机登录验证码 -->
    <u-input
      v-if="type === STATIC_TYPE_LIST.CODE"
      v-model="curValue"
      :placeholder="curPlaceholder"
      placeholderClass="placeholder"
      @input="onInput"
      :maxlength="PHONE_CODE_LENGTH"
      type="number"
    >
      <template slot="suffix">
        <text
          class="text-code"
          @click="onSendCode"
        >
          {{ buttonText }}
        </text>
      </template>
    </u-input>
    <text
      v-if="subtitle"
      class="subtitle"
    >
      {{ subtitle }}
    </text>
  </view>
</template>

<script>
import { getCaptcha, getUpdatePhoneCode } from "@/api/login";
import { mapGetters } from "vuex";
import { aes, rsa } from "@/utils/cryption";
import { STATIC } from "@/utils/constant";
// 输入框类型 文本、手机号、密码、账号密码验证码、手机登录验证码
const STATIC_TYPE_LIST = {
  TEXT: "text",
  PHONE: "phone",
  PASSWORD: "password",
  CAPTCHA: "captcha",
  CODE: "code",
};

export default {
  name: "VabInput",
  props: {
    // 输入框值
    value: {
      type: String,
      required: true,
    },
    // 输入框类型
    type: {
      type: String,
      default: "text",
      validator(value) {
        return Object.values(STATIC_TYPE_LIST).includes(value);
      },
    },
    // 输入框左上角文本
    subtitle: {
      type: String,
      default: "",
    },
    // 输入框占位符
    placeholder: {
      type: String,
      default: "",
    },
    // 验证码
    code: {
      type: String,
      default: "",
    },
    // 最大长度。手机号类型传入后按账号长度限制，并允许输入非纯数字账号
    maxlength: {
      type: Number,
      default: 0,
    },
  },
  data() {
    return {
      curValue: "",
      STATIC_TYPE_LIST,
      // 密码是否展示
      isShow: false,
      // 验证码，图片地址
      imageBase64: "",
      // 倒计时
      count: 0,
      // 手机验证码长度
      PHONE_CODE_LENGTH: STATIC.PHONE_CODE_LENGTH,
      // 密码最大长度
      PASSWORD_MAX_LENGTH: STATIC.PASSWORD_MAX_LENGTH,
    };
  },
  computed: {
    // 输入框占位符
    curPlaceholder() {
      return this.placeholder || `请输入${this.subtitle}`;
    },
    // 样式
    style() {
      return {
        "--left": this.subtitle ? "0" : uni.upx2px(32) + "px",
        "--inputAlign": this.subtitle ? "center" : "left",
        "--inputBackgroundColor": this.subtitle ? "#f5f7f9" : "#2222220d",
        "--codeTextColor": this.count > 0 ? "rgba(34, 34, 34, 0.3)" : "#436fff",
      };
    },
    // 按钮文字
    buttonText() {
      return this.count > 0 ? `重新发送 ${this.count}s` : "重新发送";
    },
    // 手机号默认 11 位；外部传入时使用账号最大长度
    phoneMaxLength() {
      return this.maxlength > 0 ? this.maxlength : 11;
    },
    // 自定义长度时按账号文本输入，避免只能输入数字
    phoneInputType() {
      return this.maxlength > 0 ? "text" : "number";
    },
    ...mapGetters(["username"]),
  },
  watch: {
    value: {
      handler(val) {
        this.curValue = val;
      },
      immediate: true,
    },
  },
  created() {
    this.onGetCaptcha();
  },
  methods: {
    /**
     * 输入框输入值
     * @param value 输入值
     */
    onInput(value) {
      this.$emit("input", value.trim());
    },
    /**
     * 改变验证码
     */
    onChangeCapture() {
      this.updateCaptcha();
    },
    /**
     * 获取验证码
     */
    onGetCaptcha() {
      if (this.type === STATIC_TYPE_LIST.CAPTCHA) {
        getCaptcha().then((res) => {
          this.imageBase64 = res.data.image;
          this.$emit("update:code", res.data.key);
        });
      }
    },
    /**
     * 发送验证码
     */
    onSendCode() {
      if (this.type === STATIC_TYPE_LIST.CODE && this.count <= 0) {
        getUpdatePhoneCode(rsa.en(this.username)).then((res) => {
          this.$message.toast(res.data);
          this.countDown();
        });
      }
    },
    /**
     * 发送验证码
     */
    sendCode() {
      // 1. 清空输入框
      this.curValue = "";
      // 2. 获取验证码
      this.onSendCode();
    },
    /**
     * 更新验证码
     */
    updateCaptcha() {
      // 1. 清空输入框
      this.curValue = "";
      // 2. 更新验证码
      this.onGetCaptcha();
    },
    /**
     * 倒计时
     */
    countDown(count = 60) {
      const startTime = Date.now();
      this.count = count;
      const timer = setInterval(() => {
        const endTime = Date.now();
        const diffTime = endTime - startTime;
        const time = count - Math.floor(diffTime / 1000);
        if (time <= 0) {
          clearInterval(timer);
          this.count = 0;
        } else this.count = time;
      }, 1000);
    },
  },
};
</script>

<style scoped lang="scss">
.vba-input {
  width: 100%;
  position: relative;
  background-color: var(--inputBackgroundColor);
  .subtitle {
    position: absolute;
    top: -20rpx;
    left: 32rpx;
    font-weight: 700;
    font-size: 24rpx;
    color: #222222;
    padding: 4rpx 12rpx;
    background-color: #f5f7f9;
  }
  ::v-deep {
    .u-input {
      width: 100%;
      height: 112rpx;
      padding: 0 !important;
      border: 4rpx solid #222222 !important;
      border-radius: 16rpx;
      .u-input__content {
        height: 100%;
        &__field-wrapper {
          height: 100%;
          padding-left: var(--left);
          &__field {
            height: 100%;
            .uni-input-wrapper {
              height: 100%;
              text-align: var(--inputAlign);
              .placeholder {
                font-weight: 400;
                font-size: 36rpx;
                color: #222222;
                opacity: 0.5;
              }
              .uni-input-input {
                height: 100%;
                padding: 24rpx 0;
                font-weight: 500;
                font-size: 48rpx;
                color: #222222;
              }
            }
          }
        }
        > :last-child:not(.u-input__content__field-wrapper) {
          position: absolute;
          right: 32rpx;
        }
        > :nth-last-child(2):not(:first-child) {
          position: absolute;
          right: 80rpx;
        }
      }
    }
    .text.u-input {
      height: 86rpx;
      font-size: 28rpx;
      .u-input__content {
        &__field-wrapper {
          padding-left: 32rpx;
          &__field {
            .uni-input-wrapper {
              text-align: left;
            }
          }
        }
      }
      .placeholder {
        font-size: 28rpx !important;
      }
      .uni-input-input {
        font-size: 28rpx !important;
      }
    }
    // 对验证码单独处理,因为placeholder这个被验证码遮挡
    .captcha.u-input {
      .u-input__content {
        &__subfix-icon {
          right: 12rpx !important;
        }
      }
    }
  }
  .image {
    width: 48rpx;
    height: 48rpx;
  }
  .image-captcha {
    width: 178rpx;
    height: 88rpx;
    border-radius: 12rpx;
  }
  .text-code {
    font-size: 28rpx;
    color: var(--codeTextColor);
  }
}
</style>
