<template>
  <u-modal
    :show="innerShow"
    :showConfirmButton="false"
    title=""
    class="device-detail-bg"
  >
    <view
      @touchmove.stop.prevent
      style="min-height: 800rpx; width: 100%; box-sizing: border-box;"
    >
      <view class="content-header">
        <text>设备详情</text>
        <u-icon
          name="close"
          @click="close"
        />
      </view>
      <scroll-view
        class="device-detail-scroll"
        scroll-y
        :enable-back-to-top="true"
        :enhanced="true"
      >
        <u--form
          labelPosition="top"
          :model="deviceDetailInfo"
        >
          <u-form-item label="设备名称">
            <u-input
              v-model="deviceDetailInfo.name"
              :maxlength="deviceNameMaxLength"
              placeholder=""
            />
          </u-form-item>
          <u-form-item label="设备编号">
            <u-input
              v-model="deviceDetailInfo.deviceId"
              :disabled="true"
              placeholder=""
            />
          </u-form-item>
          <u-form-item label="设备状态">
            <u-input
              :value="onlineText"
              :disabled="true"
              placeholder=""
              :color="deviceDetailInfo.online === 1 ? '#00C800' : '#222222'"
            />
          </u-form-item>
          <u-form-item label="设备推送状态">
            <u-input
              :value="pushStatusText"
              :disabled="true"
              placeholder=""
              :color="(deviceDetailInfo.pushStatus === 1 && deviceDetailInfo.pushMclz) ? '#00C800' : '#222222'"
            />
          </u-form-item>
          <u-form-item label="关联资源包">
            <u-input
              v-model="deviceDetailInfo.resourcePackage"
              :disabled="true"
              placeholder=""
            />
          </u-form-item>
          <u-form-item
            label="通道编号"
            prop="channelId"
          >
            <u-input
              v-model="deviceDetailInfo.channelId"
              disabled
            />
          </u-form-item>
          <template v-if="deviceDetailInfo.accessMethod === 'hand'">
            <u-form-item
              label="SIP服务器IP"
              prop="sipConfig.sipIp"
            >
              <u-input
                :value="deviceDetailInfo.sipConfig.sipIp || ''"
                :disabled="true"
              />
            </u-form-item>
            <u-form-item
              label="SIP服务器ID"
              prop="sipConfig.sipId"
            >
              <u-input
                :value="deviceDetailInfo.sipConfig.sipId || ''"
                :disabled="true"
              />
            </u-form-item>
            <u-form-item
              label="SIP服务器域"
              prop="sipConfig.sipDomain"
            >
              <u-input
                :value="deviceDetailInfo.sipConfig.sipDomain || ''"
                :disabled="true"
              />
            </u-form-item>
            <u-form-item
              label="SIP服务器端口"
              prop="sipConfig.sipPort"
            >
              <u-input
                :value="deviceDetailInfo.sipConfig.sipPort || ''"
                :disabled="true"
              />
            </u-form-item>
            <u-form-item
              label="SIP服务器密码"
              prop="sipConfig.accountPwd"
            >
              <u-input
                :value="decrypt(deviceDetailInfo.sipConfig.accountPwd || '')"
                :disabled="true"
              />
            </u-form-item>
          </template>
        </u--form>
      </scroll-view>
      <view class="content-footer">
        <u-button
          color="#436FFF"
          text="确定"
          @click="detailConfirm"
        />
      </view>
    </view>
  </u-modal>
</template>

<script>
import { getDeviceInfo, updateDeviceName } from '@/api/device';
import { regEx, STATIC } from '@/utils/constant';
import { toast } from '@/plugins/message';
import { aes } from '@/utils/cryption';
import { formatOnlineText } from '../../utils/helpers';

function createEmptyDetail() {
  return {
    name: '',
    deviceId: '',
    online: 0,
    resourcePackage: '',
    channelId: '',
    sipConfig: {},
    accessMethod: '',
    id: '',
    pushMclz: false,
    pushStatus: 0,
  };
}

export default {
  name: 'DeviceDetailModal',
  props: {
    show: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      innerShow: false,
      deviceDetailInfo: createEmptyDetail(),
    };
  },
  computed: {
    deviceNameMaxLength() {
      return STATIC.DEVICE_NAME_MAX_LENGTH;
    },
    onlineText() {
      return formatOnlineText(this.deviceDetailInfo.online);
    },
    pushStatusText() {
      if (!this.deviceDetailInfo.pushMclz) return '非推送包';
      return this.deviceDetailInfo.pushStatus === 1 ? '已推送' : '未推送';
    },
  },
  watch: {
    show(val) {
      this.innerShow = val;
    },
  },
  methods: {
    decrypt(encryptedData) {
      return aes.de(encryptedData, 'e80e3bb91fa0aa158a0320ff5dcf6f93');
    },
    close() {
      this.innerShow = false;
      this.$emit('update:show', false);
      this.$emit('close');
    },
    /**
     * 打开详情并拉取数据
     * @param {object} item
     */
    async open(item) {
      this.innerShow = true;
      this.$emit('update:show', true);
      try {
        const res = await getDeviceInfo(item.ecId);
        if (res.data) {
          this.deviceDetailInfo = {
            name: res.data.name ?? '',
            deviceId: res.data.deviceId ?? '',
            online:
              !isNaN(parseFloat(res.data.online)) && isFinite(res.data.online)
                ? Number(res.data.online)
                : 0,
            resourcePackage:
              '云存储' +
              (res.data.cloudRecordSaveDays ?? 0) +
              '天' +
              (res.data.algorithmSceneName ? ',' + res.data.algorithmSceneName : ''),
            channelId: res.data.channelId,
            sipConfig: res.data.sipConfig || {},
            accessMethod: res.data.accessMethod || '',
            id: res.data.id,
            pushStatus:
              !isNaN(parseFloat(res.data.pushStatus)) && isFinite(res.data.pushStatus)
                ? Number(res.data.pushStatus)
                : 0,
            pushMclz: res.data.pushMclz || false,
          };
        }
      } catch (err) {
        console.error('获取设备详情失败:', err);
        this.deviceDetailInfo = {
          ...createEmptyDetail(),
          name: item.name || '',
          deviceId: item.ecId || '',
          online: item.online || 0,
        };
      }
    },
    async detailConfirm() {
      if (!this.deviceDetailInfo.name) {
        toast('请输入设备名称');
        return;
      }
      if (!regEx.deviceName.test(this.deviceDetailInfo.name)) {
        toast('设备名称只能包含中文/英文数字组合');
        return;
      }
      try {
        const res = await updateDeviceName(
          this.deviceDetailInfo.id,
          this.deviceDetailInfo.name
        );
        if (res.data) {
          toast('设备名称已更新');
          this.close();
          this.$emit('updated');
        }
      } catch (err) {
        console.error('更新设备名称失败:', err);
        toast('更新失败，请稍后重试');
      }
    },
  },
};
</script>

<style scoped lang="scss">
.device-detail-bg {
  ::v-deep .u-popup__content {
    background-color: transparent;
    .u-modal {
      background-image: url(@/static/images/device/device-online-bg.png);
      background-size: 100% 100%;
    }
  }
  .content-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-size: 32rpx;
    color: #222222;
    margin-bottom: 60rpx;
    font-weight: bold;
    flex-shrink: 0;
  }
  .device-detail-scroll {
    flex: 1;
    width: 100%;
    max-height: 800rpx;
    overflow-y: auto;
    ::v-deep {
      .uni-scroll-view {
        padding-right: 16rpx;
      }
      &::-webkit-scrollbar {
        width: 12rpx !important;
        display: block;
      }
      &::-webkit-scrollbar-thumb {
        background-color: rgba(204, 204, 204, 0.6);
        border-radius: 10rpx;
      }
    }
  }
  .content-footer {
    margin-top: 32rpx;
    flex-shrink: 0;
  }
  ::v-deep {
    .u-form-item {
      height: auto;
      min-height: 100rpx;
      margin-bottom: 32rpx;
      .u-form-item__body {
        padding: 0;
      }
      .u-form-item__body__left__content__label {
        font-weight: 400;
        font-size: 14px;
        color: #4c505c;
        letter-spacing: 0;
      }
      .u-form-item__body__left {
        width: fit-content !important;
      }
      .u-form-item__body__right__content__slot {
        flex-direction: column;
        align-items: normal;
      }
    }
  }
}
</style>
