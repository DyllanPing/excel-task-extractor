<template>
  <!--自定义确认对话框-->
  <vbw-dialog
    title="提示"
    width="420px"
    :visible="visible"
    @cancel="onCancel"
    @confirm="onConfirm"
  >
    <div class="confirm-content">
      <i class="el-icon-warning" />
      <span>{{ remindText }}</span>
    </div>
  </vbw-dialog>
</template>

<script>
export default {
  name: "index",
  data() {
    return {
      // 是否显示
      visible: false,
      // 提示文本
      remindText: "",
      // 确认回调
      confirmCallback: null,
      // 取消回调
      cancelCallback: null,
    };
  },
  methods: {
    /**
     * 显示对话框
     * @param options 配置项
     */
    open(options) {
      this.remindText = options.text;
      this.confirmCallback = options.confirm;
      this.cancelCallback = options?.cancel;
      this.visible = true;
    },
    /**
     * 取消
     */
    onCancel() {
      if (this.cancelCallback) this.cancelCallback();
      this.visible = false;
    },
    /**
     * 确认
     */
    onConfirm() {
      this.confirmCallback();
      this.visible = false;
    },
  },
};
</script>

<style scoped lang="scss">
.confirm-content {
  display: flex;
  align-items: center;
  color: rgba(0, 0, 0, 0.8509803922);
  font-size: 14px;
  ::v-deep .el-icon-warning {
    width: 25px;
    height: 25px;
    color: #ff9800;
    font-size: 24px;
    margin-right: 12px;
  }
}
</style>
