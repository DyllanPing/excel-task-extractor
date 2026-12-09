<template>
  <view class="device-control">
    <view class="device-control__content">
      <view class="device-control__item" @click="handleFlipClick">
        <view class="device-control__icon-wrap">
          <u-icon name="reload" size="40" color="#436FFF" />
        </view>
        <text class="device-control__text">镜头反转</text>
      </view>
    </view>

    <u-modal
      :show="confirmVisible"
      title="提示"
      content="确定要反转镜头吗？"
      showCancelButton
      @confirm="handleConfirmFlip"
      @cancel="confirmVisible = false"
    />
  </view>
</template>

<script>
import { flipVideo } from "@/api/device/monitor";
import { toast } from "@/plugins/message";
import { STATIC } from "@/utils/constant";

export default {
  name: "CompDeviceControl",
  props: {
    videoId: {
      type: [String, Number],
      default: "",
    },
    isEditPermission: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      flipping: false,
      confirmVisible: false,
    };
  },
  methods: {
    handleFlipClick() {
      if (!this.isEditPermission) {
        toast(STATIC.NO_AUTH_TIP);
        return;
      }
      if (this.flipping || !this.videoId) return;

      this.confirmVisible = true;
    },
    handleConfirmFlip() {
      this.confirmVisible = false;
      if (this.flipping || !this.videoId) return;

      this.flipping = true;
      flipVideo({ id: this.videoId })
        .then((res) => {
          toast(res.data || "操作成功");
        })
        .catch(() => {})
        .finally(() => {
          this.flipping = false;
        });
    },
  },
};
</script>

<style scoped lang="scss">
.device-control {
  width: 100%;
  padding: 32rpx;
  box-sizing: border-box;

  &__content {
    width: 100%;
    min-height: 400rpx;
    background-color: #ffffff;
    border-radius: 16rpx;
    padding: 32rpx;
    box-sizing: border-box;
    display: flex;
    align-items: flex-start;
  }

  &__item {
    display: flex;
    flex-direction: column;
    align-items: center;
  }

  &__icon-wrap {
    width: 40px;
    height: 40px;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__text {
    margin-top: 8rpx;
    font-size: 20rpx;
    color: #222222;
    text-align: center;
    font-weight: 500;
  }
}
</style>
