<template>
  <u-popup
    :show="popupVisible"
    mode="bottom"
    height="1000rpx"
    border-radius="20"
    @click="handleCancel"
  >
    <view class="taobao-popup">
      <view class="popup-header">
        <text class="popup-title">{{ isTaobaoBinded ? '淘宝解绑' : '淘宝绑定' }}</text>
        <u-icon
          name="close"
          @click="handleCancel"
          class="close-icon"
        ></u-icon>
      </view>

      <view class="popup-content">
        <u-form
          :model="taobaoForm"
          :rules="taobaoRules"
          ref="taobaoForm"
          labelWidth="200"
          labelPosition="top"
          :labelStyle="{ marginBottom: '16rpx ', color: '#666', fontSize: '28rpx' }"
        >
          <u-form-item
            label="统一社会信用代码"
            prop="creditCode"
            required
            class="custom-form-item"
          >
            <u-input
              v-model="taobaoForm.creditCode"
              :disabled="isTaobaoBinded"
              disabledColor="#f5f7fa"
              placeholder="请输入统一社会信用代码"
              border="surround"
              customStyle="padding: 20rpx;"
            />
          </u-form-item>

          <view class="store-id-query-tip">
            <u-icon
              name="question-circle-fill"
              color="#436fff"
              size="32"
            />
            <view class="store-id-query-tip__content">
              <text class="store-id-query-tip__title">门店ID怎么查询？</text>
              <text class="store-id-query-tip__desc">
                登陆商家版app-我的-门店设置-门店ID
              </text>
            </view>
          </view>

          <u-form-item
            label="门店ID"
            prop="storeId"
            class="custom-form-item"
          >
            <u-input
              v-model="taobaoForm.storeId"
              :disabled="isTaobaoBinded"
              disabledColor="#f5f7fa"
              placeholder="选填，从商家端门店信息获取"
              border="surround"
              customStyle="padding: 20rpx;"
            />
          </u-form-item>

          <u-form-item
            label="设备点位"
            prop="devicePoint"
            required
            class="custom-form-item"
            @click="openDevicePointPicker"
          >
            <u-input
              v-model="taobaoForm.devicePointName"
              placeholder="请选择设备点位"
              :disabled="true"
              disabledColor="#ffffff"
              border="surround"
              customStyle="padding: 20rpx;"
              suffixIcon="arrow-right"
              @click.stop = '()=>{}'
            />
          </u-form-item>

          <u-form-item
            v-if="!isTaobaoBinded"
            label="选择资源包"
            prop="currentSourceId"
            required
            class="custom-form-item"
            @click="handleSourceBagClick"
          >
            <u-input
              v-model="taobaoForm.currentSourceName"
              placeholder="请选择资源包"
              disabled
              disabledColor="#ffffff"
              border="surround"
              customStyle="padding: 20rpx;"
              suffixIcon="arrow-right"
            />
          </u-form-item>
          <view v-else class="custom-form-item">
            <resource-package-card
              :key="deviceResource.id"
              :title="'推送资源包'"
              balance-label="可用余量"
              :balance-value="'-'"
              :id="deviceResource.id"
              :validate="deviceResource.validate"
              :selected="false"
              @click="() => {}"
            />
          </view>
        </u-form>
      </view>

      <view class="popup-footer">
        <view
          class="confirm-btn"
          :class="{ 'is-disabled': actionSubmitting }"
          @click="showConfirm"
        >
          {{ isTaobaoBinded ? '解除绑定' : '立即绑定' }}
        </view>
      </view>
    </view>

    <u-modal
      :show="confirmVisible"
      :content="isTaobaoBinded ? '确定要解除淘宝绑定吗？' : '确定要绑定淘宝闪购吗？'"
      title="提示"
      showCancelButton
      @confirm="handleConfirm"
      @cancel="confirmVisible = false"
    ></u-modal>

    <u-picker
      :show="showDevicePointPicker"
      :columns="devicePointColumns"
      keyName="label"
      @confirm="onDevicePointConfirm"
      @cancel="showDevicePointPicker = false"
    ></u-picker>

    <u-popup
      :show="showResourcePicker"
      mode="bottom"
      round="20"
      height="1000rpx"
      :z-index="10090"
      :closeOnClickOverlay="true"
      @close="showResourcePicker = false"
    >
      <view class="resource-picker-sheet" @click.stop>
        <view class="resource-picker-header">
          <text class="resource-picker-title">选择资源包</text>
          <u-icon
            name="close"
            class="resource-picker-close"
            @click="showResourcePicker = false"
          ></u-icon>
        </view>
        <scroll-view scroll-y class="resource-picker-scroll">
          <view class="resource-picker-body">
            <resource-package-card
              v-for="item in sourceBags"
              :key="item.id"
              :title="item.name"
              balance-label="可用余量"
              :id="item.id"
              :validate="item.validate"
              :balance-value="item.status"
              :orderSource="item.orderSource"
              :serialNumber="item.serialNumber"
              :selected="String(currentSourceId) === String(item.id)"
              @click="onPickResourcePackage(item)"
            />
            <view v-if="sourceBags.length === 0" class="resource-picker-empty">
              暂无可用资源包
            </view>
          </view>
        </scroll-view>
      </view>
    </u-popup>
  </u-popup>
</template>

<script>
import {
  getDeviceInfo,
  postSyncShopVideoDevices,
  getElemePushDetail,
  getAvailablePushResource,
  getResourceById,
  getValidateShopVideoStatus
} from '@/api/device/monitor';
import ResourcePackageCard from '@/pages/device/monitor/components/resource-package-card';
import { toast } from '@/plugins/message';

/** 与 PC 版 copy.vue 设备点位 subType 一致 */
const DEVICE_POINT_OPTIONS = [
  { value: 15, label: '加工制作区域' },
  { value: 14, label: '餐具洗消区域' },
  { value: 13, label: '专间区域' },
  { value: 12, label: '烹饪制作区域' },
  { value: 11, label: '粗加工区域' },
  { value: 2, label: '前厅' },
  { value: 0, label: '其他区域' },
];

export default {
  name: 'CompPushTaobao',
  components: {
    ResourcePackageCard,
  },
  props: {
    visible: {
      type: Boolean,
      default: false,
    },
    videoId: {
      type: String,
      required: true,
    },
  },
  data() {
    return {
      popupVisible: false,
      confirmVisible: false,
      loading: false,
      actionSubmitting: false,
      isTaobaoBinded: false,
      taobaoResourceId: '',
      taobaoBindDetail: {},
      sourceBags: [],
      currentSourceId: '',
      showResourcePicker: false,
      showDevicePointPicker: false,
      devicePointColumns: [DEVICE_POINT_OPTIONS],
      deviceResource: {
        id: '',
        name: '',
        validate: '',
        status: '',
        usedCount: '',
        totalCount: '',
        orderSource: '',
        serialNumber: '',
      },
      taobaoForm: {
        creditCode: '',
        storeId: '',
        devicePoint: '',
        devicePointName: '',
        currentSourceId: '',
        currentSourceName: '',
      },
      taobaoRules: {
        creditCode: [
          { required: true, message: '请输入统一社会信用代码', trigger: 'blur' },
        ],
        devicePoint: [
          {
            validator: (rule, value, callback) => {
              if (value === '' || value === undefined || value === null) {
                callback(new Error('请选择设备点位'));
              } else {
                callback();
              }
            },
            trigger: 'change',
          },
        ],
        currentSourceId: [
          { required: true, message: '请选择资源包', trigger: 'change' },
        ],
      },
    };
  },
  watch: {
    visible: {
      handler(newVal) {
        if (newVal) {
          this.openPopup();
        } else {
          this.popupVisible = false;  
        }
      },
      immediate: true,
    },
    popupVisible(newVal) {
      if (!newVal && this.visible) {
        this.$emit('update:visible', false);
      }
    },
  },
  methods: {
    openDevicePointPicker() {
      if (this.isTaobaoBinded) return;
      this.showDevicePointPicker = true;
    },
    syncDevicePointName() {
      const v = this.taobaoForm.devicePoint;
      if (v === '' || v === undefined || v === null) {
        this.taobaoForm.devicePointName = '';
        return;
      }
      const found = DEVICE_POINT_OPTIONS.find((o) => String(o.value) === String(v));
      this.taobaoForm.devicePointName = found ? found.label : '';
    },
    onDevicePointConfirm(e) {
      const item = e.value && e.value[0];
      if (item) {
        this.taobaoForm.devicePoint = item.value;
        this.taobaoForm.devicePointName = item.label;
      }
      this.showDevicePointPicker = false;
      this.$nextTick(() => {
        this.$refs.taobaoForm?.clearValidate('devicePoint');
      });
    },
    async fetchSourceBags() {
      try {
        if (this.isTaobaoBinded) {
          const res = await getResourceById({ resourceId: this.taobaoResourceId });
          this.deviceResource = {
            id: res.data.id,
            name: res.data.name,
            validate: res.data.startDate + '-' + res.data.endDate,
            status: res.data.usingStatus,
            usedCount: res.data.usedCount,
            totalCount: res.data.totalCount,
            orderSource: res.data.orderSource || '',
            serialNumber: res.data.serialNumber || '',
          };
        } else {
          const res = await getAvailablePushResource({ type: 3 });
          if (!res.data || res.data.length === 0) {
            this.sourceBags = [];
            return;
          }
          this.sourceBags = res.data.map((item) => {
            const displayName = '推送资源包';
            return {
              ...item,
              id: item.id,
              name: displayName,
              validate: item.startDate + '-' + item.endDate,
              status: item.usingStatus,
              usedCount: item.usedCount,
              totalCount: item.totalCount,
              isSelected: false,
            };
          });
        }
      } catch (err) {
        console.error('获取资源包失败', err);
      }
    },
    async fetchTaobaoBindDetail() {
      try {
        const res = await getElemePushDetail({ equipmentId: this.videoId });
        const detail = res && res.data ? res.data : {};
        this.taobaoBindDetail = { ...this.taobaoBindDetail, ...detail };
        if (detail.resourceId != null && detail.resourceId !== '') {
          this.taobaoResourceId = String(detail.resourceId);
        }
        this.taobaoForm.creditCode =  detail.taobaoCreditCode || '';
        this.taobaoForm.storeId = this.taobaoForm.storeId || detail.shopId || '';
        const subType = detail.subType;
        this.taobaoForm.devicePoint =
          subType !== undefined && subType !== null && subType !== ''
            ? String(subType)
            : '0';
        this.syncDevicePointName();
      } catch (_) {
        this.taobaoBindDetail = {};
      }
    },
    /**
     * 与 copy.vue 一致：operateType 1 绑定，3 解绑
     */
    buildSyncPayload(operateType) {
      const parsedDevicePoint = this.taobaoForm.devicePoint;
      const resolvedResourceId =
        operateType === '1'
          ? this.currentSourceId
          : this.taobaoResourceId ||
            this.currentSourceId ||
            (this.taobaoBindDetail && this.taobaoBindDetail.resourceId);

      return {
        licenseNo: this.taobaoForm.creditCode,
        operateType,
        shopId: this.taobaoForm.storeId || this.taobaoBindDetail.shopId || '',
        resourceId: resolvedResourceId,
        equipmentCameraId: this.videoId,
        subType: parsedDevicePoint !== '' && parsedDevicePoint != null ? String(parsedDevicePoint) : '0',
      };
    },
    async openPopup() {
      if (this.loading) return;
      this.loading = true;
      try {
        const res = await getDeviceInfo({ videoId: this.videoId });
        const d = res.data || {};

        if (!d.pushMclz) {
          toast('该设备不支持推送淘宝');
          this.$emit('update:visible', false);
          return;
        }

        this.isTaobaoBinded = Boolean(d.taobaoFlashResourceId);
        this.taobaoResourceId = d.taobaoFlashResourceId ? String(d.taobaoFlashResourceId) : '';

        this.taobaoForm.creditCode = d.licenseNo || '';
        this.taobaoForm.storeId = d.shopId || '';
        this.taobaoForm.devicePoint = d.devicePoint ?? '0';

        this.taobaoForm.currentSourceId = '';
        this.taobaoForm.currentSourceName = '';
        this.taobaoForm.devicePointName = '';
        this.currentSourceId = '';
        this.taobaoBindDetail = {};

        if (this.isTaobaoBinded) {
          await this.fetchTaobaoBindDetail();
        } else {
          this.syncDevicePointName();
        }

        await this.fetchSourceBags();

        if (!this.sourceBags.length && !this.isTaobaoBinded) {
          toast('暂无可用推送资源包，不支持该功能。');
          this.$emit('update:visible', false);
          return;
        }

        if (!this.isTaobaoBinded) {
          const preferredId = this.taobaoResourceId;
          let picked = null;
          if (preferredId) {
            picked = this.sourceBags.find((i) => String(i.id) === String(preferredId));
          }
          if (!picked) {
            picked = this.sourceBags.find((item) => item.usedCount < item.totalCount);
          }
          if (picked) {
            this.onSelectedSourceBag(picked);
          }
          if (!this.currentSourceId) {
            toast('暂无可用的推送资源包余量');
            this.$emit('update:visible', false);
            return;
          }
        }

        this.$refs.taobaoForm?.clearValidate();
        this.popupVisible = true;
      } catch (err) {
        toast('无法加载设备信息');
        this.$emit('update:visible', false);
      } finally {
        this.loading = false;
      }
    },
    handleCancel() {
      this.showResourcePicker = false;
      this.showDevicePointPicker = false;
      this.confirmVisible = false;
      this.popupVisible = false;
      this.$emit('update:visible', false);
      this.$emit('cancel');
    },
    onSelectedSourceBag(selectItem) {
      this.currentSourceId = selectItem.id;
      this.taobaoForm.currentSourceId = selectItem.id;
      this.taobaoForm.currentSourceName = selectItem.name + selectItem.id || '';
      this.sourceBags.forEach((item) => {
        item.isSelected = selectItem.id === item.id;
      });
    },
    handleSourceBagClick() {
      if (this.isTaobaoBinded) return;
      if (!this.sourceBags.length) {
        toast('暂无可用资源包');
        return;
      }
      this.showResourcePicker = true;
    },
    onPickResourcePackage(item) {
      this.onSelectedSourceBag(item);
      this.showResourcePicker = false;
    },
    showConfirm() {
      if (this.actionSubmitting) return;
      if (this.isTaobaoBinded) {
        this.confirmVisible = true;
        return;
      }
      this.$refs.taobaoForm
        .validate()
        .then((valid) => {
          if (!valid) return;
          if (!this.currentSourceId) {
            toast('请选择资源包');
            return;
          }
          this.confirmVisible = true;
        })
        .catch(() => {});
    },
    handleConfirm() {
      this.confirmVisible = false;
      if (this.isTaobaoBinded) {
        this.onTaobaoUnbind();
      } else {
        this.onTaobaoBind();
      }
    },
    async onTaobaoBind() {
      const payload = this.buildSyncPayload('1');
      this.actionSubmitting = true;
      try {

        const verifyRes = await getValidateShopVideoStatus({
          licenseNo: this.taobaoForm.creditCode,
        });
        if (!verifyRes.data) {
          toast( "该证照未在淘宝闪购资质审核通过" );
          return;
        }

        const syncRes = await postSyncShopVideoDevices(payload);
        if (syncRes.data.result) {
          const msg = syncRes.data.error ? syncRes.data.error.message : "绑定成功";
          toast(msg);
          this.isTaobaoBinded = true;
          this.taobaoResourceId = String(this.currentSourceId);
          this.popupVisible = false;
          this.$emit('update:visible', false);
          this.$emit('bind-success');
        } else {
          toast('绑定失败：' + (syncRes.message || syncRes.msg || '未知错误'));
        }
      } catch (err) {
        const resp = err && err.response && err.response.data;
        const bizMsg = (resp && (resp.msg || resp.message)) || (err && err.message) || '';
        toast(bizMsg || '绑定失败，请稍后重试');
      } finally {
        this.actionSubmitting = false;
      }
    },
    async onTaobaoUnbind() {
      this.actionSubmitting = true;
      try {
        const payload = this.buildSyncPayload('3');
        if (!payload.resourceId) {
          toast('缺少资源包信息，无法解绑');
          return;
        }
        const syncRes = await postSyncShopVideoDevices(payload);
        if (syncRes.code === 200) {
          toast('解绑成功');
          this.isTaobaoBinded = false;
          this.taobaoResourceId = '';
          this.taobaoBindDetail = {};
          this.currentSourceId = '';
          this.taobaoForm.currentSourceId = '';
          this.taobaoForm.currentSourceName = '';
          this.popupVisible = false;
          this.$emit('update:visible', false);
          this.$emit('unbind-success');
        } else {
          toast('解绑失败：' + (syncRes.message || syncRes.msg || '未知错误'));
        }
      } catch (err) {
        const resp = err && err.response && err.response.data;
        const bizMsg = (resp && (resp.msg || resp.message)) || (err && err.message) || '';
        toast(bizMsg || '解绑失败，请稍后重试');
      } finally {
        this.actionSubmitting = false;
      }
    },
  },
};
</script>

<style scoped lang="scss">
.taobao-popup {
  position: relative;
  overflow-y: auto;
  height: 1000rpx;
  display: flex;
  flex-direction: column;

  .popup-header {
    display: flex;
    justify-content: center;
    align-items: center;
    padding: 30rpx 40rpx;
    position: relative;
    border-bottom: 1rpx solid #eee;

    .popup-title {
      font-size: 34rpx;
      font-weight: 600;
      color: #333;
    }

    .close-icon {
      position: absolute;
      top: 50%;
      right: 40rpx;
      transform: translateY(-50%);
      font-size: 32rpx;
      color: #999;
    }
  }

  .popup-content {
    flex: 1;
    padding: 30rpx 40rpx;
    overflow-y: auto;

    .custom-form-item {
      margin-bottom: 20rpx;
    }

    ::v-deep .u-form-item {
      min-height: 156rpx;

      .u-input {
        border: 0;
        border-bottom: 1rpx solid #e5e5e5;
      }
    }
  }

  .store-id-query-tip {
    display: flex;
    align-items: flex-start;
    margin: 0 0 8rpx;
    padding: 22rpx 26rpx 22rpx 22rpx;
    background: linear-gradient(135deg, #f3f7ff 0%, #fafcff 100%);
    border-radius: 12rpx;
    border: 1rpx solid rgba(67, 111, 255, 0.12);
    box-shadow: 0 4rpx 16rpx rgba(67, 111, 255, 0.06);
    gap: 18rpx;
  }

  .store-id-query-tip__content {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 10rpx;
    min-width: 0;
  }

  .store-id-query-tip__title {
    display: block;
    font-size: 28rpx;
    font-weight: 600;
    color: #333131;
    line-height: 1.45;
  }

  .store-id-query-tip__desc {
    display: block;
    font-size: 24rpx;
    color: #666;
    line-height: 1.55;
    word-break: break-all;
  }

  .popup-footer {
    padding: 20rpx 48rpx;
    padding-bottom: calc(20rpx + constant(safe-area-inset-bottom));
    padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
    background: #fff;
    box-shadow: 0 -2rpx 10rpx rgba(0, 0, 0, 0.05);

    .confirm-btn {
      height: 88rpx;
      line-height: 88rpx;
      text-align: center;
      background: #436fff;
      border-radius: 12rpx;
      color: #fff;
      font-size: 30rpx;
      font-weight: 500;

      &:active {
        opacity: 0.9;
      }

      &.is-disabled {
        opacity: 0.55;
        pointer-events: none;
      }
    }
  }
}

.resource-picker-sheet {
  height: 1000rpx;
  padding-bottom: constant(safe-area-inset-bottom);
  padding-bottom: env(safe-area-inset-bottom);
  background: #fff;
}

.resource-picker-header {
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  padding: 28rpx 40rpx;
  border-bottom: 1rpx solid #eee;
}

.resource-picker-title {
  font-size: 32rpx;
  font-weight: 600;
  color: #333;
}

.resource-picker-close {
  position: absolute;
  right: 40rpx;
  top: 50%;
  transform: translateY(-50%);
  font-size: 36rpx;
  color: #999;
}

.resource-picker-scroll {
  max-height: 65vh;
}

.resource-picker-body {
  padding: 32rpx 40rpx 48rpx;
}

.resource-picker-empty {
  padding: 80rpx 0;
  text-align: center;
  color: #999;
  font-size: 28rpx;
}

::v-deep .u-picker__view__column__item {
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
}
</style>
