<template>
  <u-popup
    :show="show"
    mode="center"
    round="16"
    :closeOnClickOverlay="true"
    @close="onClose"
  >
    <view class="accept-popup" @touchmove.stop @click.stop>
      <text class="accept-popup__title">工单验收</text>

      <view class="accept-popup__compare">
        <view class="accept-popup__col">
          <text class="accept-popup__label">整改前</text>
          <view class="accept-popup__img-wrap">
            <image
              v-if="beforeImages.length === 1"
              class="accept-popup__img"
              :src="beforeImage"
              mode="aspectFill"
              @click.stop="previewImages(beforeImages, 0)"
            />
            <scroll-view
              v-else-if="beforeImages.length > 1"
              class="accept-popup__img-scroll"
              scroll-x
              :show-scrollbar="false"
            >
              <view class="accept-popup__img-list">
                <image
                  v-for="(url, index) in beforeImages"
                  :key="index"
                  class="accept-popup__thumb"
                  :src="url"
                  mode="aspectFill"
                  @click.stop="previewImages(beforeImages, index)"
                />
              </view>
            </scroll-view>
            <view v-else class="accept-popup__img-empty">
              <text class="accept-popup__img-empty-text">暂无图片</text>
            </view>
          </view>
        </view>
        <view class="accept-popup__col">
          <text class="accept-popup__label">整改后</text>
          <view class="accept-popup__img-wrap">
            <image
              v-if="afterImages.length === 1"
              class="accept-popup__img"
              :src="afterImage"
              mode="aspectFill"
              @click.stop="previewImages(afterImages, 0)"
            />
            <scroll-view
              v-else-if="afterImages.length > 1"
              class="accept-popup__img-scroll"
              scroll-x
              :show-scrollbar="false"
            >
              <view class="accept-popup__img-list">
                <image
                  v-for="(url, index) in afterImages"
                  :key="index"
                  class="accept-popup__thumb"
                  :src="url"
                  mode="aspectFill"
                  @click.stop="previewImages(afterImages, index)"
                />
              </view>
            </scroll-view>
            <view v-else class="accept-popup__img-empty">
              <text class="accept-popup__img-empty-text">暂无图片</text>
            </view>
          </view>
        </view>
      </view>

      <view class="accept-popup__field">
        <text class="accept-popup__field-label">验收说明：</text>
        <textarea
          :value="remark"
          class="accept-popup__textarea"
          maxlength="200"
          placeholder="请输入验收说明"
          placeholder-class="accept-popup__placeholder"
          @input="onRemarkInput"
        />
      </view>

      <view class="accept-popup__footer">
        <view
          class="accept-popup__btn accept-popup__btn--reject"
          @click="onReject"
        >
          <text>退回重改</text>
        </view>
        <view
          class="accept-popup__btn accept-popup__btn--accept"
          @click="onAccept"
        >
          <text>验收通过</text>
        </view>
      </view>
    </view>
  </u-popup>
</template>

<script>
import { toast } from "@/plugins/message";

export default {
  name: "AcceptPopup",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    beforeImages: {
      type: Array,
      default: () => [],
    },
    afterImages: {
      type: Array,
      default: () => [],
    },
  },
  data() {
    return {
      remark: "",
    };
  },
  computed: {
    beforeImage() {
      return this.beforeImages[0] || "";
    },
    afterImage() {
      return this.afterImages[0] || "";
    },
  },
  watch: {
    show(val) {
      if (val) {
        this.remark = "";
      }
    },
  },
  methods: {
    onRemarkInput(e) {
      this.remark = (e && e.detail && e.detail.value) || "";
    },
    onClose() {
      this.$emit("close");
    },
    onReject() {
      const remark = (this.remark || "").trim();
      if (!remark) {
        toast("请输入验收说明");
        return;
      }
      this.$emit("reject", remark);
    },
    onAccept() {
      this.$emit("accept", (this.remark || "").trim());
    },
    previewImages(urls, current) {
      const list = (Array.isArray(urls) ? urls : []).filter((item) => !!item);
      if (!list.length) return;
      const currentUrl = list[current] || list[0];
      // 等本次点击结束再打开，避免同一下点击把预览层立刻关掉
      setTimeout(() => {
        uni.previewImage({
          urls: list,
          current: currentUrl,
        });
      }, 80);
    },
  },
};
</script>

<style lang="scss" scoped>
.accept-popup {
  width: 622rpx;
  padding: 40rpx 32rpx 32rpx;
  background: #ffffff;
  border-radius: 16rpx;
  box-sizing: border-box;

  &__title {
    display: block;
    margin-bottom: 32rpx;
    font-size: 32rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 44rpx;
    text-align: center;
  }

  &__compare {
    display: flex;
    gap: 20rpx;
    margin-bottom: 28rpx;
  }

  &__col {
    flex: 1;
    min-width: 0;
  }

  &__label {
    display: block;
    margin-bottom: 12rpx;
    font-size: 24rpx;
    color: #8a94a6;
    line-height: 34rpx;
    text-align: center;
  }

  &__img-wrap {
    width: 100%;
    height: 220rpx;
    border-radius: 12rpx;
    border: 1rpx solid #eef0f3;
    overflow: hidden;
    background: #f5f6f8;
    box-sizing: border-box;
  }

  &__img {
    width: 100%;
    height: 100%;
    display: block;
  }

  &__img-scroll {
    width: 100%;
    height: 218rpx;
    white-space: nowrap;
  }

  &__img-list {
    display: inline-flex;
    flex-direction: row;
    flex-wrap: nowrap;
    width: max-content;
    height: 218rpx;
  }

  &__thumb {
    width: 200rpx;
    height: 218rpx;
    margin-right: 12rpx;
    flex-shrink: 0;
    display: block;
  }

  &__img-empty {
    width: 100%;
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__img-empty-text {
    font-size: 24rpx;
    color: #a6b0ba;
  }

  &__field {
    margin-bottom: 32rpx;
  }

  &__field-label {
    display: block;
    margin-bottom: 12rpx;
    font-size: 26rpx;
    color: #1e2128;
    line-height: 36rpx;
  }

  &__textarea {
    width: 100%;
    min-height: 160rpx;
    padding: 20rpx 24rpx;
    box-sizing: border-box;
    border-radius: 12rpx;
    border: 1rpx solid #eef0f3;
    background: #ffffff;
    font-size: 26rpx;
    color: #1e2128;
    line-height: 40rpx;
  }

  &__placeholder {
    color: #c0c4cc;
  }

  &__footer {
    display: flex;
    gap: 20rpx;
  }

  &__btn {
    flex: 1;
    height: 80rpx;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 28rpx;
    font-weight: 500;
    line-height: 1;
    box-sizing: border-box;

    &--reject {
      background: #edf1ff;
      color: #436fff;
    }

    &--accept {
      background: #436fff;
      color: #ffffff;
    }
  }
}
</style>
