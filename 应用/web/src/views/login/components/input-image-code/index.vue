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
    :maxlength="5"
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
      <img
        @click="onGetCaptcha"
        :src="imageBase64"
        alt="code"
      />
    </template>
  </el-input>
</template>

<script>
import { getCaptcha } from "@/api/login";

export default {
  name: "InputImageCode",
  props: {
    value: {
      type: String,
      required: true,
    },
    // 验证码key
    code: {
      type: String,
      required: true,
    },
  },
  data() {
    return {
      // 值
      curValue: "",
      // 图片验证码参数
      imageBase64: "",
    };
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
     * 获取验证码
     */
    onGetCaptcha() {
      getCaptcha().then((res) => {
        this.imageBase64 = res.data.image;
        this.$emit("update:code", res.data.key);
      });
    },
    /**
     * 更新验证码
     */
    updateCaptcha() {
      // 1. 清空输入框，并且重置父组件里面的值
      this.curValue = "";
      this.$emit("input", "");
      // 2. 更新验证码
      this.onGetCaptcha();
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
