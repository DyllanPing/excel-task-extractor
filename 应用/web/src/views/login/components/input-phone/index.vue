<!--
 - @author likj36
 - @time 2024/8/19
 - @description 手机号输入框
-->
<template>
  <el-input
    v-model.trim="curValue"
    size="medium"
    :placeholder="placeholder"
    clearable
    @input="onInput"
    :maxlength="maxlength"
  >
    <template #prefix>
      <img
        class="form-item__prefix"
        src="~@/assets/images/login/icon_phone.png"
        alt="phone"
      >
    </template>
  </el-input>
</template>

<script>
export default {
  name: "InputImageCode",
  props: {
    value: {
      type: String,
      default: '',
    },
    placeholder: {
      type: String,
      default: "请输入手机号/账号",
    },
    maxlength: {
      type: Number,
      default: 50,
    },
  },
  data() {
    return {
      // 手机号
      curValue: '',
    }
  },
  watch: {
    value: {
      handler(val) {
        this.curValue = val
      },
      immediate: true
    }
  },
  methods: {
    /**
     * 输入框输入值
     * @param value 输入值
     */
    onInput(value) {
      this.$emit('input', value.trim())
    }
  },
}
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
      border-right: 1px solid #D8D8D8;
    }
  }
}
</style>
