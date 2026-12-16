<template>
  <vbw-dialog
    :title="dialogTitle"
    :visible="dialogVisible"
    width="450px"
    cancel-text="关闭"
    @cancel="onClose"
  >
    <div class="reset-password-result">
      <div class="success-icon">
        <el-icon name="Check" :size="48" />
      </div>
      <div class="result-title">重置密码成功</div>
      <div class="result-desc">新密码已生成，请妥善保存</div>
      <div class="password-box">
        <div class="password-value">{{ newPassword }}</div>
        <el-button
          type="text"
          class="copy-btn"
          @click="copyPassword"
          :disabled="copying"
        >
          {{ copying ? "复制成功" : "点击复制" }}
        </el-button>
      </div>
    </div>
  </vbw-dialog>
</template>

<script>
export default {
  name: "ResetPasswordResultDialog",
  data() {
    return {
      dialogVisible: false,
      newPassword: "",
      copying: false,
    };
  },
  computed: {
    dialogTitle() {
      return "重置密码";
    },
  },
  methods: {
    open(password = "") {
      this.newPassword = password;
      this.dialogVisible = true;
    },
    close() {
      this.onClose();
    },
    onClose() {
      this.dialogVisible = false;
      this.newPassword = "";
      this.copying = false;
      this.$emit("close");
    },
    copyPassword() {
      if (this.copying || !this.newPassword) return;

      // 优先使用 Clipboard API（需要安全上下文）
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(this.newPassword).then(() => {
          this.copying = true;
          setTimeout(() => {
            this.copying = false;
          }, 2000);
        }).catch(() => {
          this.fallbackCopy();
        });
      } else {
        // 降级方案：使用 document.execCommand
        this.fallbackCopy();
      }
    },
    fallbackCopy() {
      const textarea = document.createElement('textarea');
      textarea.value = this.newPassword;
      textarea.style.position = 'fixed';
      textarea.style.opacity = '0';
      document.body.appendChild(textarea);
      textarea.select();
      try {
        document.execCommand('copy');
        this.copying = true;
        setTimeout(() => {
          this.copying = false;
        }, 2000);
      } catch (err) {
        console.error('复制失败:', err);
      }
      document.body.removeChild(textarea);
    },
  },
};
</script>

<style scoped lang="scss">
.reset-password-result {
  display: flex;
  flex-direction: column;
  align-items: center;

  .success-icon {
    color: #67c23a;
    margin-bottom: 16px;
  }

  .result-title {
    font-size: 18px;
    font-weight: 600;
    color: #303133;
    margin-bottom: 8px;
  }

  .result-desc {
    font-size: 14px;
    color: #606266;
    margin-bottom: 24px;
  }

  .password-box {
    width: 100%;
    padding: 20px;
    background: #f8f9fa;
    border-radius: 8px;
    display: flex;
    justify-content: space-between;
    gap: 12px;

    .password-label {
      font-size: 13px;
      color: #909399;
    }

    .password-value {
      font-size: 16px;
      font-weight: 600;
      color: #303133;
      word-break: break-all;
    }

    .copy-btn {
      align-self: flex-end;
      color: #409eff;
      font-size: 13px;
      padding: 0;

      &:hover {
        color: #67b8f8;
      }

      &[disabled] {
        color: #67c23a;
      }
    }
  }
}
</style>
