<!--
 - @author likj36
 - @time 2024/8/19
 - @description 密码输入框
-->
<template>
  <el-input
    size="medium"
    v-model.trim="curValue"
    :placeholder="placeholder"
    :type="isShowPwd ? 'text' : 'password'"
    :maxlength="PASSWORD_MAX_LENGTH"
    clearable
    @input="onInput"
  >
    <template #prefix>
      <img
        class="form-item__prefix"
        src="~@/assets/images/login/icon_lock.png"
        alt="phone"
      />
    </template>
    <template #suffix>
      <img
        class="form-item__suffix"
        :src="require(`@/assets/images/login/icon_eye_${isShowPwd ? 'show' : 'hide'}.png`)"
        @click="isShowPwd = !isShowPwd"
        alt="phone"
      />
    </template>
  </el-input>
</template>

<script>
import { STATIC } from "@/utils/constant";

export default {
  name: "InputPassword",
  props: {
    value: {
      type: String,
      default: "",
    },
    placeholder: {
      type: String,
      default: "请输入密码",
    },
  },
  data() {
    return {
      // 手机号
      curValue: "",
      // 是否显示密码
      isShowPwd: false,
      // 密码最大长度
      PASSWORD_MAX_LENGTH: STATIC.PASSWORD_MAX_LENGTH,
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
  methods: {
    /**
     * 输入框输入值
     * @param value 输入值
     */
    onInput(value) {
      this.$emit("input", value.trim());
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
    .form-item__suffix {
      cursor: pointer;
      box-sizing: initial;
      padding: 0 12px;
      width: 32px;
      height: 32px;
    }
  }
}
</style>
