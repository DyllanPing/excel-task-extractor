<template>
  <u-modal
    :show="innerShow"
    :showConfirmButton="false"
    :showCancelButton="false"
    title=""
    width="640rpx"
    class="share-qr-bg"
    :closeOnClickOverlay="true"
    @close="close"
  >
    <view
      class="share-qr"
      @touchmove.stop.prevent
    >
      <view class="share-qr__header">
        <text class="share-qr__title">分享二维码</text>
        <u-icon
          name="close"
          color="#8a9099"
          size="18"
          @click="close"
        />
      </view>
      <view
        v-if="shareDevice.qrCodeBase64"
        class="share-qr__body"
      >
        <image
          class="share-qr__image"
          :src="shareDevice.qrCodeBase64"
          mode="aspectFit"
        />
        <text class="share-qr__name">{{ shareDevice.name }}</text>
        <text class="share-qr__no">设备编号：{{ shareDevice.deviceNo || '--' }}</text>
        <view class="share-qr__actions">
          <view
            class="share-qr__btn"
            @click="onCopyShareLink"
          >复制链接</view>
          <view
            class="share-qr__btn"
            @click="onCancelShare"
          >取消分享</view>
        </view>
      </view>
      <view
        v-else
        class="share-qr__body share-qr__body--idle"
      >
        <text class="share-qr__name">{{ shareDevice.name }}</text>
        <text class="share-qr__no">设备编号：{{ shareDevice.deviceNo || '--' }}</text>
        <text
          v-if="!shareInfoReady"
          class="share-qr__hint"
        >正在获取分享状态</text>
        <template v-else-if="shareDevice.shareStatus === 1">
          <text class="share-qr__hint">分享已开启，二维码加载失败</text>
          <vba-button
            text="查看二维码"
            type="primary"
            height="80"
            :loading="shareSubmitting"
            :disabled="shareSubmitting"
            @click="onEnableShare"
          />
        </template>
        <template v-else>
          <text class="share-qr__hint">开启后生成分享二维码，扫码即可查看设备画面</text>
          <vba-button
            text="开启分享"
            type="primary"
            height="80"
            :loading="shareSubmitting"
            :disabled="shareSubmitting"
            @click="onEnableShare"
          />
        </template>
      </view>
    </view>
  </u-modal>
</template>

<script>
import config from '@/config';
import {
  getDeviceInfo,
  generateDeviceShare,
  cancelDeviceShare,
  getGenerateQR,
} from '@/api/device';
import { toast, loading, closeLoading, showConfirm } from '@/plugins/message';

function createEmptyShareDevice() {
  return {
    equipmentId: '',
    name: '',
    deviceNo: '',
    shareStatus: 0,
    shareUrl: '',
    qrCodeBase64: '',
  };
}

export default {
  name: 'ShareQrModal',
  props: {
    show: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      innerShow: false,
      shareSeq: 0,
      shareSubmitting: false,
      shareInfoReady: false,
      shareDevice: createEmptyShareDevice(),
    };
  },
  watch: {
    show(val) {
      this.innerShow = val;
    },
  },
  methods: {
    /**
     * 打开分享弹窗
     * @param {object} item 设备列表项
     */
    async open(item) {
      if (!item || item.ecId === undefined || item.ecId === null || String(item.ecId) === '') {
        toast('设备信息异常');
        return;
      }
      const equipmentId = String(item.ecId);
      const seq = ++this.shareSeq;
      this.shareSubmitting = false;
      this.shareInfoReady = false;
      this.shareDevice = {
        equipmentId,
        name: item.name || '',
        deviceNo: item.deviceId != null && item.deviceId !== '' ? String(item.deviceId) : '',
        shareStatus: 0,
        shareUrl: '',
        qrCodeBase64: '',
      };
      this.innerShow = true;
      this.$emit('update:show', true);
      try {
        const res = await getDeviceInfo(equipmentId);
        if (!this.isCurrentShare(seq, equipmentId)) return;
        const data = res && res.data ? res.data : {};
        if (data.name) this.shareDevice.name = data.name;
        if (data.deviceId != null && data.deviceId !== '') {
          this.shareDevice.deviceNo = String(data.deviceId);
        }
        const shared = Number(data.shareStatus) === 1;
        this.shareDevice.shareStatus = shared ? 1 : 0;
        this.$emit('status-change', { equipmentId, status: this.shareDevice.shareStatus });
        if (shared) {
          await this.fetchShareQr(seq, equipmentId);
        }
      } catch (e) {
        // 详情失败时不视为已分享，仍允许用户主动开启
      } finally {
        if (this.isCurrentShare(seq, equipmentId)) {
          this.shareInfoReady = true;
        }
      }
    },
    close() {
      if (!this.innerShow && !this.shareSubmitting) return;
      this.shareSeq += 1;
      this.shareSubmitting = false;
      this.shareInfoReady = false;
      this.innerShow = false;
      this.$emit('update:show', false);
      this.$emit('close');
    },
    isCurrentShare(seq, equipmentId) {
      return (
        this.innerShow &&
        this.shareSeq === seq &&
        this.shareDevice.equipmentId === equipmentId
      );
    },
    buildShareUrl(equipmentId, token) {
      const base = config.publicPlayUrl;
      return `${base}?equipmentId=${encodeURIComponent(equipmentId)}&token=${encodeURIComponent(token)}`;
    },
    async onEnableShare() {
      if (this.shareSubmitting || !this.shareInfoReady) return;
      const equipmentId = this.shareDevice.equipmentId;
      if (!equipmentId) {
        toast('设备信息异常');
        return;
      }
      await this.fetchShareQr(this.shareSeq, equipmentId);
    },
    /**
     * 用分享信息生成二维码。已分享时重复调用会复用当前 token
     */
    async fetchShareQr(seq, equipmentId) {
      if (!this.isCurrentShare(seq, equipmentId)) return;
      this.shareSubmitting = true;
      loading('生成中...');
      try {
        const res = await generateDeviceShare(equipmentId);
        if (!this.isCurrentShare(seq, equipmentId)) return;
        const data = res && res.data ? res.data : {};
        const token = data.token;
        if (data.equipmentId != null && String(data.equipmentId) !== equipmentId) return;
        if (!token) {
          toast('分享信息生成失败');
          return;
        }
        const shareUrl = this.buildShareUrl(equipmentId, token);
        const qrRes = await getGenerateQR({ data: shareUrl });
        if (!this.isCurrentShare(seq, equipmentId)) return;
        const qrCodeBase64 = qrRes && typeof qrRes.data === 'string' ? qrRes.data : '';
        if (!qrCodeBase64) {
          toast('二维码生成失败');
          return;
        }
        this.shareDevice.shareUrl = shareUrl;
        this.shareDevice.qrCodeBase64 = qrCodeBase64;
        this.shareDevice.shareStatus = 1;
        this.$emit('status-change', { equipmentId, status: 1 });
      } catch (e) {
        // code 500 已由 request 提示
      } finally {
        if (this.shareDevice.equipmentId === equipmentId) {
          this.shareSubmitting = false;
        }
        closeLoading();
      }
    },
    onCopyShareLink() {
      const url = this.shareDevice.shareUrl;
      if (!url) {
        toast('暂无可复制的链接');
        return;
      }
      uni.setClipboardData({
        data: url,
        success() {
          uni.showToast({
            title: '复制成功',
            icon: 'success',
          });
        },
        fail() {
          toast('复制失败');
        },
      });
    },
    async onCancelShare() {
      if (this.shareSubmitting) return;
      const equipmentId = this.shareDevice.equipmentId;
      if (!equipmentId) return;
      const modal = await showConfirm('取消后，已分享的二维码和链接将失效，是否确认取消分享？');
      if (!modal || !modal.confirm) return;
      if (!this.innerShow || this.shareDevice.equipmentId !== equipmentId) return;
      const seq = this.shareSeq;
      this.shareSubmitting = true;
      loading('取消中...');
      try {
        await cancelDeviceShare(equipmentId);
        if (!this.isCurrentShare(seq, equipmentId)) return;
        this.shareDevice.shareUrl = '';
        this.shareDevice.qrCodeBase64 = '';
        this.shareDevice.shareStatus = 0;
        this.$emit('status-change', { equipmentId, status: 0 });
        toast('已取消分享');
      } catch (e) {
        // code 500 已由 request 提示
      } finally {
        if (this.shareDevice.equipmentId === equipmentId) {
          this.shareSubmitting = false;
        }
        closeLoading();
      }
    },
  },
};
</script>

<style scoped lang="scss">
.share-qr-bg {
  ::v-deep .u-popup__content {
    background-color: transparent;
    .u-modal {
      background-image: url(@/static/images/device/device-online-bg.png);
      background-size: 100% 100%;
    }
  }
  ::v-deep .u-modal__content {
    padding: 32rpx 28rpx 36rpx;
    width: 100%;
    box-sizing: border-box;
    background-color: transparent;
  }
  ::v-deep .u-modal > .u-line,
  ::v-deep .u-modal__button-group {
    display: none;
  }
}
.share-qr {
  width: 100%;
  box-sizing: border-box;
  &__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 24rpx;
    border-bottom: 2rpx solid #eef0f3;
  }
  &__title {
    font-size: 32rpx;
    font-weight: 600;
    color: #101318;
  }
  &__body {
    display: flex;
    flex-direction: column;
    align-items: center;
    box-sizing: border-box;
    width: 100%;
    height: 616rpx;
    padding-top: 32rpx;
  }
  &__image {
    width: 360rpx;
    height: 360rpx;
    flex-shrink: 0;
  }
  &__name {
    width: 100%;
    margin-top: 24rpx;
    font-size: 32rpx;
    line-height: 44rpx;
    font-weight: 600;
    color: #101318;
    text-align: center;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    display: block;
  }
  &__no {
    margin-top: 12rpx;
    font-size: 24rpx;
    line-height: 34rpx;
    color: #8a9099;
    text-align: center;
  }
  &__hint {
    margin: 28rpx 0 36rpx;
    font-size: 24rpx;
    line-height: 36rpx;
    color: #747b87;
    text-align: center;
  }
  &__actions {
    width: 100%;
    margin-top: 36rpx;
    display: flex;
    justify-content: space-between;
    gap: 16rpx;
    flex-shrink: 0;
  }
  &__btn {
    flex: 1;
    height: 72rpx;
    line-height: 72rpx;
    text-align: center;
    font-size: 26rpx;
    color: #252a32;
    background: #ffffff;
    border: 2rpx solid #d8dde6;
    border-radius: 8rpx;
    box-sizing: border-box;
  }
  &__body--idle {
    justify-content: center;
    padding-top: 0;
    .share-qr__name {
      margin-top: 0;
    }
  }
}
</style>
