<template>
  <u-popup
    :show="show"
    mode="bottom"
    round="16"
    :closeOnClickOverlay="true"
    @close="onCancel"
  >
    <view class="popup-panel">
      <view class="popup-panel__handle" />
      <view class="popup-panel__header">
        <text class="popup-panel__title">减分</text>
        <text class="popup-panel__subtitle">请确认减分原因</text>
      </view>
      <view class="modal-body">
        <view class="modal-field">
          <view class="modal-field__head">
            <text class="modal-field__label">
              减分原因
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
            placeholder="请填写减分原因（必填）"
            placeholder-class="modal-field__placeholder"
            @input="onReasonInput"
          />
        </view>
      </view>
      <view class="popup-panel__footer">
        <view
          class="popup-panel__btn popup-panel__btn--cancel"
          @click="onCancel"
        >
          <text class="popup-panel__btn-text">取消</text>
        </view>
        <view
          class="popup-panel__btn popup-panel__btn--confirm"
          @click="onConfirm"
        >
          <text class="popup-panel__btn-text popup-panel__btn-text--confirm">
            确定
          </text>
        </view>
      </view>
    </view>
  </u-popup>
</template>

<script>
import { toast } from "@/plugins/message";

export default {
  name: "DeductPopup",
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
      const reason = (this.form.reason || "").trim();
      if (!reason) {
        toast("请填写减分原因");
        return;
      }
      this.$emit("confirm");
    },
  },
};
</script>

<style lang="scss" scoped>
.popup-panel {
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

  &__footer {
    display: flex;
    gap: 20rpx;
    margin-top: 36rpx;
  }

  &__btn {
    flex: 1;
    height: 88rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 12rpx;

    &--cancel {
      background: #edf1ff;
    }

    &--confirm {
      background: #436fff;
    }
  }

  &__btn-text {
    font-size: 30rpx;
    color: #436fff;
    line-height: 42rpx;
    font-weight: 500;

    &--confirm {
      color: #ffffff;
    }
  }
}

.modal-body {
  width: 100%;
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
