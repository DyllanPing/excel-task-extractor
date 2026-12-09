<!--
 - @author likj36
 - @time 2024/8/19
 - @description 验证码输入框
-->
<template>
  <el-input
    size="medium"
    v-model.trim="curValue"
    placeholder="请输入验证码"
    :maxlength="PHONE_CODE_LENGTH"
    @input="onInput"
  >
    <template #prefix>
      <img
        class="form-item__prefix"
        src="~@/assets/images/login/icon_shield.png"
        alt="shield"
      />
    </template>
    <template #suffix>
      <el-button
        type="primary"
        :disabled="isDisabled"
        @click="onGetCode"
      >
        {{ buttonText }}
      </el-button>
    </template>
  </el-input>
</template>

<script>
import { getPhoneCode, getUpdatePhoneCode } from "@/api/login";
import { rsa } from "@/utils/cryption";
import { regEx, STATIC } from "@/utils/constant";
export default {
  name: "InputPhoneCode",
  props: {
    value: {
      type: String,
      default: "",
    },
    // 是否重置密码
    isResetPwd: {
      type: Boolean,
      default: false,
    },
    // 手机号
    username: {
      type: String,
      required: true,
    },
  },
  data() {
    return {
      // 值
      curValue: "",
      // 倒计时
      count: 0,
      // 手机验证码长度
      PHONE_CODE_LENGTH: STATIC.PHONE_CODE_LENGTH,
    };
  },
  computed: {
    // 是否禁用
    isDisabled() {
      return this.count > 0 || !regEx.phone.test(this.username);
    },
    // 按钮文字
    buttonText() {
      return this.count > 0 ? `重新发送(${this.count}s)` : "获取验证码";
    },
  },
  watch: {
    value: {
      handler(val) {
        this.curValue = val;
      },
      immediate: true,
    },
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
     * 获取验证码
     */
    onGetCode() {
      // 获取验证码，用来登录
      let fun = getPhoneCode;
      // 获取验证码，用来重置密码
      if (this.isResetPwd) fun = getUpdatePhoneCode;
      fun(rsa.en(this.username)).then((res) => {
        this.$message.success(res.data);
        this.countDown();
      });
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
::v-deep {
  .el-input__inner {
    padding-left: 76px;
  }
  .el-input__prefix {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 56px;
    .form-item__prefix {
      box-sizing: initial;
      padding: 0 12px;
      width: 32px;
      height: 32px;
      border-right: 1px solid #d8d8d8;
    }
  }
  .el-input__suffix {
    display: flex;
    align-items: center;
    justify-content: center;
    .el-input__suffix-inner {
      display: flex;
      align-items: center;
      justify-content: center;
    }
  }
}
</style>
