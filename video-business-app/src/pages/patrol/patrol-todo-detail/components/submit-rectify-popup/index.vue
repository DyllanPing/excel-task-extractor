<template>
  <u-popup
    :show="show"
    mode="center"
    round="16"
    :closeOnClickOverlay="true"
    @close="onClose"
  >
    <view class="rectify-popup" @touchmove.stop>
      <text class="rectify-popup__title">提交整改</text>

      <view class="rectify-popup__field">
        <text class="rectify-popup__field-label">处理说明：</text>
        <textarea
          :value="remark"
          class="rectify-popup__textarea"
          maxlength="50"
          placeholder="请输入处理说明"
          placeholder-class="rectify-popup__placeholder"
          @input="onRemarkInput"
        />
      </view>

      <view class="rectify-popup__field">
        <text class="rectify-popup__field-label">整改后</text>
        <view v-if="images.length" class="rectify-popup__photos">
          <view
            v-for="(url, index) in images"
            :key="'rectify-img-' + index"
            class="rectify-popup__photo"
          >
            <image
              class="rectify-popup__photo-img"
              :src="url"
              mode="aspectFill"
              @click="previewImages(index)"
            />
            <view
              class="rectify-popup__photo-remove"
              @click.stop="removeImage(index)"
            >
              <u-icon name="close" color="#ffffff" :size="10" />
            </view>
          </view>
          <view
            v-if="images.length < maxCount"
            class="rectify-popup__photo rectify-popup__photo--add"
            @click="chooseImages"
          >
            <u-icon name="camera" color="#c0c4cc" :size="28" />
            <text class="rectify-popup__upload-text">拍照/上传</text>
          </view>
        </view>
        <view
          v-else
          class="rectify-popup__uploader"
          @click="chooseImages"
        >
          <u-icon name="camera" color="#c0c4cc" :size="36" />
          <text class="rectify-popup__upload-text">拍照/上传</text>
        </view>
      </view>

      <view class="rectify-popup__footer">
        <view
          class="rectify-popup__btn rectify-popup__btn--cancel"
          @click="onClose"
        >
          <text>取消</text>
        </view>
        <view
          class="rectify-popup__btn rectify-popup__btn--submit"
          @click="onSubmit"
        >
          <text>提交</text>
        </view>
      </view>
    </view>
  </u-popup>
</template>

<script>
import { toast } from "@/plugins/message";

const MAX_IMAGE_COUNT = 9;

export default {
  name: "SubmitRectifyPopup",
  props: {
    show: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      remark: "",
      images: [],
      maxCount: MAX_IMAGE_COUNT,
    };
  },
  watch: {
    show(val) {
      if (val) {
        this.remark = "已经整改完成";
        this.images = [];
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
    onSubmit() {
      const remark = (this.remark || "").trim();
      if (!remark) {
        toast("请输入处理说明");
        return;
      }
      if (!this.images.length) {
        toast("请上传整改图片");
        return;
      }
      this.$emit("submit", {
        remark,
        images: [...this.images],
      });
    },
    chooseImages() {
      const remain = this.maxCount - this.images.length;
      if (remain <= 0) {
        toast(`最多上传${this.maxCount}张图片`);
        return;
      }
      uni.chooseImage({
        count: remain,
        sizeType: ["compressed"],
        sourceType: ["camera", "album"],
        success: (res) => {
          const paths = (res && res.tempFilePaths) || [];
          if (!paths.length) return;
          this.images = this.images.concat(paths).slice(0, this.maxCount);
        },
      });
    },
    removeImage(index) {
      this.images.splice(index, 1);
    },
    previewImages(current) {
      if (!this.images.length) return;
      uni.previewImage({
        urls: this.images,
        current: this.images[current] || this.images[0],
      });
    },
  },
};
</script>

<style lang="scss" scoped>
.rectify-popup {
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

  &__field {
    margin-bottom: 28rpx;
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

  &__uploader {
    width: 100%;
    height: 240rpx;
    border-radius: 12rpx;
    border: 1rpx solid #eef0f3;
    background: #ffffff;
    box-sizing: border-box;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
  }

  &__upload-text {
    margin-top: 12rpx;
    font-size: 24rpx;
    color: #c0c4cc;
    line-height: 34rpx;
  }

  &__photos {
    display: flex;
    flex-wrap: wrap;
  }

  &__photo {
    position: relative;
    width: 168rpx;
    height: 168rpx;
    margin: 0 16rpx 16rpx 0;
    border-radius: 12rpx;
    overflow: hidden;
    background: #f5f6f8;
    box-sizing: border-box;

    &--add {
      border: 1rpx solid #eef0f3;
      background: #ffffff;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;

      .rectify-popup__upload-text {
        margin-top: 8rpx;
        font-size: 22rpx;
      }
    }
  }

  &__photo-img {
    width: 100%;
    height: 100%;
    display: block;
  }

  &__photo-remove {
    position: absolute;
    top: 0;
    right: 0;
    width: 36rpx;
    height: 36rpx;
    border-radius: 0 0 0 12rpx;
    background: rgba(30, 33, 40, 0.55);
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &__footer {
    display: flex;
    gap: 20rpx;
    margin-top: 4rpx;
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

    &--cancel {
      background: #edf1ff;
      color: #436fff;
    }

    &--submit {
      background: #436fff;
      color: #ffffff;
    }
  }
}
</style>
