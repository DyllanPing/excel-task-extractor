<template>
  <!--弹窗-->
  <u-modal
    :show="showModal"
    width="558rpx"
    :title="title"
    :confirmText="confirmText"
    :cancelText="cancelText"
    :confirmColor="confirmColor"
    :cancelColor="cancelColor"
    :closeOnClickOverlay="false"
    showCancelButton
    @confirm="onConfirm"
    @cancel="onCancel"
  >
    <slot />
  </u-modal>
</template>

<script>
export default {
  name: "VbaModal",
  props: {
    // 弹窗是否显示
    showModal: {
      type: Boolean,
      default: true,
    },
    // 标题
    title: {
      type: String,
      default: "标题",
    },
    // 确认按钮文本
    confirmText: {
      type: String,
      default: "确定",
    },
    // 取消按钮文本
    cancelText: {
      type: String,
      default: "取消",
    },
    // 确认按钮颜色
    confirmColor: {
      type: String,
      default: "#436FFF",
    },
    // 取消按钮颜色
    cancelColor: {
      type: String,
      default: "rgba(34, 34, 34, 0.7)",
    },
  },
  methods: {
    /**
     * 确定
     */
    onConfirm() {
      this.$emit("confirm");
    },
    /**
     * 取消
     */
    onCancel() {
      this.$emit("cancel");
    },
  },
};
</script>

<style scoped lang="scss">
::v-deep .u-fade-enter-active {
  background-color: rgba(11, 11, 14, 0.25) !important;
}
::v-deep .u-popup__content {
  border-radius: 16rpx !important;
  .u-modal {
    &__title {
      padding-top: 46rpx;
      font-weight: 700;
      font-size: 32rpx;
      color: #222222;
    }
    &__content {
      padding: 24rpx 54rpx 48rpx;
    }
    .u-line {
      border-bottom: 1rpx solid #d4d7e6 !important;
      border-left: 1rpx solid #d4d7e6 !important;
    }
    &__button-group__wrapper__text {
      font-size: 28rpx;
      font-weight: 400;
    }
  }
}
</style>
