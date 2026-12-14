<template>
  <view class="page">
    <view class="page-header">
      <view class="header">
        <image
          class="header-back"
          src="/static/images/components/navbar_back.png"
          @click="onBack"
        />
        <text class="header-title">签到</text>
      </view>
    </view>

    <view class="container">
      <view class="sign-card">
        <text class="sign-card__name">{{ storeName || "门店名称" }}</text>

        <view class="sign-card__address-row">
          <text class="sign-card__address">{{
            storeAddress || "暂无地址信息"
          }}</text>
          <!-- <view
            class="sign-card__refresh"
            :class="{ 'sign-card__refresh--loading': locating }"
            @click="onRefreshLocation"
          >
            <u-icon name="reload" color="#436fff" size="14" />
          </view> -->
        </view>

        <view class="sign-card__upload" @click="onChoosePhoto">
          <view class="sign-card__badge" :class="badgeClass">
            <text>{{ badgeText }}</text>
          </view>

          <image
            v-if="photoUrl"
            class="sign-card__preview"
            :src="photoUrl"
            mode="aspectFill"
            @click.stop="onPreviewPhoto"
          />
          <view v-else class="sign-card__placeholder">
            <u-icon name="camera" color="#c0c4cc" size="48" />
            <text class="sign-card__placeholder-text">拍照签到</text>
          </view>
        </view>

        <vba-button
          class="sign-card__btn"
          text="签到并开始巡店"
          :loading="submitting"
          :disabled="submitting"
          @click="onSignIn"
        />
      </view>
    </view>
  </view>
</template>

<script>
import {
  getStoreDetail,
  getOnsiteNearbyStores,
  uploadInspectionFile,
} from "@/api/patrol";
import { createInspectionSessionId } from "@/utils/common";
import { toast, loading, closeLoading } from "@/plugins/message";

const ONSITE_SIGN_IN_KEY = "patrolOnsiteSignIn";

export default {
  name: "PatrolOnsiteDetail",
  data() {
    return {
      storeId: "",
      storeName: "",
      storeAddress: "",
      // 本地临时路径或已上传远端 URL
      localPhotoPath: "",
      photoUrl: "",
      locating: false,
      submitting: false,
      uploading: false,
    };
  },
  computed: {
    isPhotoUploaded() {
      return this.isRemoteUrl(this.photoUrl);
    },
    badgeText() {
      if (this.isPhotoUploaded) return "已上传";
      if (this.photoUrl) return "已拍照";
      return "未上传";
    },
    badgeClass() {
      if (this.isPhotoUploaded) return "sign-card__badge--done";
      if (this.photoUrl) return "sign-card__badge--ready";
      return "sign-card__badge--pending";
    },
  },
  onLoad(query = {}) {
    this.initFromQuery(query);
    if (this.storeId && !this.storeAddress) {
      this.fetchStoreDetail();
    }
  },
  methods: {
    isRemoteUrl(url = "") {
      return /^https?:\/\//i.test(url);
    },

    onBack() {
      this.$tab.navigateBack();
    },

    initFromQuery(query = {}) {
      this.storeId = query.storeId || "";
      this.storeName = query.storeName
        ? decodeURIComponent(query.storeName)
        : "";
      this.storeAddress = query.storeAddress
        ? decodeURIComponent(query.storeAddress)
        : query.address
        ? decodeURIComponent(query.address)
        : "";
    },

    normalizeStore(item = {}) {
      return {
        id: item.id || item.storeId || item.shopId || "",
        name: item.name || item.storeName || item.shopName || "",
        address:
          item.fullAddress ||
          item.address ||
          item.storeAddress ||
          item.shopAddress ||
          "",
      };
    },

    async fetchStoreDetail() {
      if (!this.storeId) return;
      try {
        const res = await getStoreDetail({ id: this.storeId });
        const store = this.normalizeStore(res?.data || {});
        if (store.name) this.storeName = store.name;
        if (store.address) this.storeAddress = store.address;
      } catch (e) {
        // 详情失败不阻断签到，保留路由参数
      }
    },

    getDeviceLocation() {
      return new Promise((resolve, reject) => {
        uni.getLocation({
          type: "wgs84",
          isHighAccuracy: true,
          success: (res) => {
            resolve({
              latitude: res.latitude,
              longitude: res.longitude,
            });
          },
          fail: (err) => reject(err),
        });
      });
    },

    async onRefreshLocation() {
      if (this.locating) return;
      this.locating = true;
      loading("定位中...");
      try {
        const location = await this.getDeviceLocation();
        const res = await getOnsiteNearbyStores({
          lat: location.latitude,
          lng: location.longitude,
        });
        const list = Array.isArray(res?.data)
          ? res.data
          : Array.isArray(res?.data?.list)
          ? res.data.list
          : [];
        const stores = list.map((item) => this.normalizeStore(item));
        const matched = stores.find(
          (item) => String(item.id) === String(this.storeId),
        );

        if (matched) {
          if (matched.name) this.storeName = matched.name;
          if (matched.address) this.storeAddress = matched.address;
          toast("位置已更新");
        } else if (stores.length) {
          toast("当前位置附近未匹配到该门店");
        } else {
          toast("附近暂无匹配门店");
        }
      } catch (e) {
        toast("获取定位失败，请开启定位权限后重试");
      } finally {
        this.locating = false;
        closeLoading();
      }
    },

    onChoosePhoto() {
      if (this.uploading || this.submitting) return;
      uni.chooseImage({
        count: 1,
        sizeType: ["compressed"],
        sourceType: ["camera", "album"],
        success: (res) => {
          const path = (res && res.tempFilePaths && res.tempFilePaths[0]) || "";
          if (!path) return;
          this.localPhotoPath = path;
          this.photoUrl = path;
        },
      });
    },

    onPreviewPhoto() {
      if (!this.photoUrl) return;
      uni.previewImage({
        urls: [this.photoUrl],
        current: this.photoUrl,
      });
    },

    extractUploadUrl(res) {
      const data = res?.data;
      if (typeof data === "string" && data) return data;
      if (data && typeof data === "object") {
        return (
          data.url ||
          data.fileUrl ||
          data.path ||
          data.filePath ||
          data.ossUrl ||
          ""
        );
      }
      return "";
    },

    async uploadSignInPhoto(filePath) {
      if (this.isRemoteUrl(filePath)) return filePath;
      if (!filePath) throw new Error("invalid_local_path");
      const res = await uploadInspectionFile(filePath);
      const url = this.extractUploadUrl(res);
      if (!url) throw new Error("empty_upload_url");
      return url;
    },

    resolveSessionId() {
      return createInspectionSessionId();
    },

    async onSignIn() {
      if (this.submitting) return;
      // if (!this.storeId) {
      //   toast("缺少门店信息");
      //   return;
      // }
      if (!this.localPhotoPath && !this.photoUrl) {
        toast("请先拍照签到");
        return;
      }

      this.submitting = true;
      loading("上传签到照片...");
      try {
        const sourcePath = this.localPhotoPath || this.photoUrl;
        const signInPhotoUrl = await this.uploadSignInPhoto(sourcePath);
        this.photoUrl = signInPhotoUrl;
        this.localPhotoPath = signInPhotoUrl;

        uni.setStorageSync(ONSITE_SIGN_IN_KEY, {
          storeId: this.storeId,
          storeName: this.storeName,
          storeAddress: this.storeAddress,
          signInPhotoUrl,
          sessionId: this.resolveSessionId(),
          signedAt: Date.now(),
        });

        toast("签到成功");
        const storeName = encodeURIComponent(this.storeName || "");
        const storeAddress = encodeURIComponent(this.storeAddress || "");
        this.$tab.redirectTo(
          `/pages/patrol/patrol-onsite-detail/patrol-onsite-template/index?storeId=${this.storeId}&storeName=${storeName}&storeAddress=${storeAddress}`,
        );
      } catch (e) {
        if (
          e &&
          (e.message === "empty_upload_url" ||
            e.message === "invalid_local_path")
        ) {
          toast("图片上传失败，请重试");
        }
      } finally {
        this.submitting = false;
        closeLoading();
      }
    },
  },
};
</script>

<style lang="scss" scoped>
.page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: transparent url("~@/static/images/serve/background.png")
    center/100% 100%;
  overflow: hidden;
}

.page-header {
  position: sticky;
  top: 0;
  z-index: 10;
  flex-shrink: 0;
}

.header {
  position: relative;
  width: 100%;
  height: calc(96rpx + var(--status-bar-height));
  padding: calc(26rpx + var(--status-bar-height)) 112rpx 26rpx;
  box-sizing: border-box;
  background: transparent;
  text-align: center;
}

.header-back {
  position: absolute;
  left: 40rpx;
  width: 48rpx;
  height: 48rpx;
}

.header-title {
  width: 100%;
  height: 44rpx;
  line-height: 44rpx;
  font-size: 32rpx;
  color: #1e2128;
  text-align: center;
}

.container {
  flex: 1;
  min-height: 0;
  padding: 24rpx 32rpx;
  box-sizing: border-box;
}

.sign-card {
  padding: 48rpx 32rpx 40rpx;
  background: #ffffff;
  border-radius: 16rpx;
  box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);
  box-sizing: border-box;

  &__name {
    display: block;
    font-size: 36rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 50rpx;
    text-align: center;
  }

  &__address-row {
    margin-top: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0 16rpx;
  }

  &__address {
    max-width: 520rpx;
    font-size: 26rpx;
    color: #747b87;
    line-height: 36rpx;
    text-align: center;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  &__refresh {
    flex-shrink: 0;
    margin-left: 12rpx;
    width: 40rpx;
    height: 40rpx;
    border-radius: 50%;
    background: rgba(67, 111, 255, 0.1);
    display: flex;
    align-items: center;
    justify-content: center;

    &--loading {
      opacity: 0.6;
    }
  }

  &__upload {
    position: relative;
    margin-top: 40rpx;
    height: 360rpx;
    border: 2rpx solid #eef0f3;
    border-radius: 12rpx;
    overflow: hidden;
    background: #fafbfc;
  }

  &__badge {
    position: absolute;
    top: 16rpx;
    right: 16rpx;
    z-index: 2;
    padding: 4rpx 12rpx;
    border-radius: 8rpx;
    font-size: 22rpx;
    line-height: 32rpx;
    color: #ffffff;

    &--pending {
      background: #ff5778;
    }

    &--ready {
      background: #ff9800;
    }

    &--done {
      background: #00baad;
    }
  }

  &__preview {
    width: 100%;
    height: 100%;
  }

  &__placeholder {
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
  }

  &__placeholder-text {
    margin-top: 16rpx;
    font-size: 28rpx;
    color: #9aa0aa;
    line-height: 40rpx;
  }

  &__btn {
    margin-top: 40rpx;
  }
}
</style>
