<template>
  <el-dialog
    @open="onOpen"
    :before-close="bindDialogBeforeClose"
    :close-on-click-modal="false"
    :visible="visible"
    :width="width"
    :append-to-body="appendToBody"
    :modal-append-to-body="modalAppendToBody"
    :modal="modal"
  >
    <template #title>
      {{ title }}
    </template>

    <template
      #footer
      v-if="!!cancelText || !!confirmText"
    >
      <el-button
        @click="onCancel"
        :disabled="disabled"
      >
        {{ cancelText }}
      </el-button>
      <el-button
        type="primary"
        @click="onConfirm"
        v-if="confirmText"
        :disabled="disabled"
        :loading="loading"
      >
        {{ confirmText }}
      </el-button>
    </template>
    <slot />
  </el-dialog>
</template>

<script>
export default {
  name: "VbwDialog",
  props: {
    // 弹窗标题
    title: {
      type: String,
      default: "",
    },
    // 弹窗是否可见
    visible: {
      type: Boolean,
      default: false,
    },
    // 弹窗宽度
    width: {
      type: String,
      default: "482px",
    },
    // 取消按钮
    cancelText: {
      type: String,
      default: "取消",
    },
    // 确认按钮
    confirmText: {
      type: String,
      default: "确定",
    },
    /**
     * 是否需要遮罩层
     * */
    modal: {
      type: Boolean,
      default: true,
    },
    /**
     * 套在外层 el-dialog 内时建议开启，避免子弹窗关闭后父级遮罩盖在父弹窗上
     */
    appendToBody: {
      type: Boolean,
      default: false,
    },
    /**
     * 与 appendToBody 配合；嵌套场景与 Element 建议一致，需随内容挂到 body
     */
    modalAppendToBody: {
      type: Boolean,
      default: false,
    },
    // 按钮是否禁用
    disabled: {
      type: Boolean,
      default: false,
    },
    // 确认按钮是否加载中
    loading: {
      type: Boolean,
      default: false,
    },
  },
  methods: {
    /**
     * 打开
     */
    onOpen() {
      this.$emit("open");
    },
    /**
     * 关闭前
     * @param {*} done done函数
     */
    bindDialogBeforeClose(done) {
      this.$emit("cancel");
      done();
    },
    /**
     * 取消
     */
    onCancel() {
      this.$emit("cancel");
    },
    /**
     * 确认
     */
    onConfirm() {
      this.$emit("confirm");
    },
  },
};
</script>

<style scoped lang="scss">
::v-deep .el-dialog {
  &__header {
    height: 56px;
    padding: 16px;
    font-family: PingFangSC-Medium, serif;
    font-weight: 500;
    font-size: 16px;
    color: #000000d9;
    border-bottom: 1px solid #e7e9ea;
  }
  &__body {
    max-height: 552px;
    min-height: 74px;
    padding: 24px;
  }
  &__footer {
    height: 56px;
    padding: 12px 24px 12px;
    border-top: 1px solid #e7e9ea;
    .el-button--default {
      width: auto;
      height: 32px;
      background: #ffffff;
      border: 1px solid #d9d9d9;
      border-radius: 2px;
      font-weight: 400;
      font-size: 14px;
      line-height: 0;
      &:hover {
        color: #000000a6;
        background: #f5f5f5;
      }
    }
    .el-button--primary {
      width: auto;
      height: 32px;
      background: #2d68f6;
      border-radius: 2px;
      border-color: #2d68f6;
      font-weight: 400;
      font-size: 14px;
      &:hover {
        opacity: 0.8;
        background: #2d68f6;
      }
    }
  }
}
</style>
