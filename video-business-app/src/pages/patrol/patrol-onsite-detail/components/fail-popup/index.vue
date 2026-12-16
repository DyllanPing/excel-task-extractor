<template>
  <u-popup
    :show="show"
    mode="bottom"
    round="16"
    :closeOnClickOverlay="true"
    @close="onCancel"
  >
    <view class="fail-popup">
      <view class="fail-popup__handle" />
      <view class="fail-popup__header">
        <text class="fail-popup__title">问题描述</text>
        <text class="fail-popup__subtitle">请描述发现的问题</text>
      </view>
      <view class="fail-popup__body">
        <view class="modal-field">
          <view class="modal-field__head">
            <text class="modal-field__label">
              问题描述
              <text class="modal-field__required">*</text>
            </text>
            <text class="modal-field__count">
              {{ (form.reason || "").length }}/200
            </text>
          </view>
          <textarea
            :value="form.reason"
            class="modal-field__textarea"
            maxlength="200"
            placeholder="请输入问题描述（必填）"
            placeholder-class="modal-field__placeholder"
            @input="onReasonInput"
          />
        </view>
      </view>
      <view class="fail-popup__footer">
        <view
          class="fail-popup__btn fail-popup__btn--cancel"
          @click="onCancel"
        >
          <text class="fail-popup__btn-text fail-popup__btn-text--cancel">
            取消
          </text>
        </view>
        <view
          class="fail-popup__btn fail-popup__btn--confirm"
          @click="onConfirm"
        >
          <text class="fail-popup__btn-text fail-popup__btn-text--confirm">
            确定
          </text>
        </view>
      </view>
    </view>
  </u-popup>
</template>

<script>
export default {
  name: "FailPopup",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    form: {
      type: Object,
      default: () => ({
        reason: "",
      }),
    },
  },
  methods: {
    onReasonInput(e) {
      const reason = (e && e.detail && e.detail.value) || "";
      this.$emit("update:form", {
        ...this.form,
        reason,
      });
    },
    onCancel() {
      this.$emit("cancel");
    },
    onConfirm() {
      this.$emit("confirm");
    },
  },
};
</script>

<style lang="scss" scoped>
.fail-popup {
  padding: 16rpx 32rpx calc(24rpx + env(safe-area-inset-bottom));
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-sizing: border-box;

  &__handle {
    width: 64rpx;
    height: 8rpx;
    margin: 0 auto 20rpx;
    border-radius: 8rpx;
    background: #e5e7eb;
  }

  &__header {
    margin-bottom: 28rpx;
    text-align: center;
  }

  &__title {
    display: block;
    font-size: 34rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 48rpx;
  }

  &__subtitle {
    display: block;
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #9aa0aa;
    line-height: 34rpx;
  }

  &__body {
    width: 100%;
  }

  &__footer {
    display: flex;
    gap: 20rpx;
    margin-top: 36rpx;
  }

  &__btn {
    flex: 1;
    height: 88rpx;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;

    &--cancel {
      background: #edf1ff;
    }

    &--confirm {
      background: #436fff;
    }
  }

  &__btn-text {
    font-size: 30rpx;
    font-weight: 500;
    line-height: 42rpx;

    &--cancel {
      color: #436fff;
    }

    &--confirm {
      color: #ffffff;
    }
  }
}

.modal-field {
  &__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12rpx;
  }

  &__label {
    font-size: 26rpx;
    color: #1e2128;
    line-height: 36rpx;
    font-weight: 500;
  }

  &__count {
    font-size: 22rpx;
    color: #9aa0aa;
    line-height: 32rpx;
  }

  &__required {
    color: #ff5778;
  }

  &__textarea {
    width: 100%;
    min-height: 180rpx;
    padding: 20rpx 24rpx;
    box-sizing: border-box;
    border-radius: 16rpx;
    background: #f5f6f8;
    font-size: 26rpx;
    color: #1e2128;
    line-height: 40rpx;
  }

  &__placeholder {
    color: #9aa0aa;
  }
}
</style>
