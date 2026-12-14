<template>
  <u-modal
    :show="innerShow"
    :showConfirmButton="false"
    title=""
    class="device-online-bg"
  >
    <view
      class="device-online-content"
      @touchmove.stop.prevent
    >
      <view class="content-header">
        <text>设备联网</text>
        <u-icon
          name="close"
          @click="close"
        />
      </view>
      <u--form
        labelPosition="left"
        :model="wifiForm"
        :rules="wifiRules"
        ref="wifiForm"
      >
        <u-form-item prop="name">
          <view class="form-item">
            <view class="form-item-title">WLAN名称</view>
            <u-input
              v-model="wifiForm.name"
              maxlength="32"
              minlength="1"
              placeholder="请选择/输入WLAN名称"
            >
              <template slot="suffix">
                <u-icon
                  name="arrow-down"
                  @click="onSelectWlanName"
                />
              </template>
            </u-input>
          </view>
        </u-form-item>
        <u-form-item>
          <view class="form-item">
            <view class="form-item-title">WLAN密码(选填)</view>
            <u-input
              v-show="!showPassword"
              type="password"
              v-model="wifiForm.password"
              maxlength="64"
              minlength="8"
              placeholder="请选择WLAN密码"
            >
              <template slot="suffix">
                <u-icon
                  name="eye-fill"
                  @click="togglePasswordVisibility"
                />
              </template>
            </u-input>
            <u-input
              v-show="showPassword"
              type="text"
              v-model="wifiForm.password"
              placeholder="请选择WLAN密码"
              maxlength="64"
            >
              <template slot="suffix">
                <u-icon
                  name="eye-off"
                  @click="togglePasswordVisibility"
                />
              </template>
            </u-input>
          </view>
        </u-form-item>
      </u--form>

      <view class="content-tooltip-text">
        更改设备连网请将摄像头通电后长按重置按钮，重启完成后对准二维码，自动连接WI-FI,等待设备恢复上线。
      </view>
      <view class="qrcode-wrapper">
        <canvas
          ref="qrCanvas"
          canvas-id="qrCanvas"
          class="qr-code-placeholder"
          @click="onClickScanQrcode"
        />
        <view class="tips">点击放大</view>
      </view>
      <view class="content-footer">
        <u-button
          color="#436FFF"
          text="重新生成二维码"
          @click="generateUQRCode(null, true)"
        />
      </view>
    </view>
    <WifiSelect
      ref="wifiselect"
      @confirm="onSelectWlanNameConfirm"
    />
  </u-modal>
</template>

<script>
import UQRCode from 'uqrcodejs';
import { getUpdateWifi } from '@/api/device';
import { getBindingDevice } from '@/api/mine/group';
import { toast } from '@/plugins/message';
import WifiSelect from '../../wifi-select/index.vue';

export default {
  name: 'WifiOnlineModal',
  components: {
    WifiSelect,
  },
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    groupId: {
      type: [String, Number],
      default: '',
    },
  },
  data() {
    return {
      innerShow: false,
      wifiForm: {
        name: 'test-name',
        password: 'test-password',
      },
      showPassword: false,
      wifiRules: {
        name: [{ required: true, message: '请输入WLAN名称', trigger: 'blur' }],
      },
      templateEcId: '',
    };
  },
  watch: {
    show(val) {
      this.innerShow = val;
    },
  },
  methods: {
    close() {
      this.innerShow = false;
      this.$emit('update:show', false);
      this.$emit('close');
    },
    /**
     * 打开联网弹窗并生成二维码
     * @param {string|number|null} ecId
     * @param {boolean} isUpdate
     */
    async open(ecId = null, isUpdate = false) {
      this.innerShow = true;
      this.$emit('update:show', true);
      await this.generateUQRCode(ecId, isUpdate);
    },
    async generateUQRCode(ecId = null, isUpdate = false) {
      this.innerShow = true;
      this.$emit('update:show', true);
      if (ecId) {
        this.templateEcId = ecId;
        const itemInfoRes = await getBindingDevice({
          groupId: this.groupId,
          videoId: ecId,
        });
        this.wifiForm.name = itemInfoRes.data[0].ssid;
        this.wifiForm.password = itemInfoRes.data[0].psword;
      }
      if (this.wifiForm.name == '' && !ecId) {
        toast('WLAN名称为空');
        return;
      }
      await this.$nextTick();

      if (!this.$refs.qrCanvas) {
        console.warn('Canvas元素未准备好');
        return;
      }

      const openWifiObj = {
        ssid: this.wifiForm.name,
        psword: this.wifiForm.password,
      };
      const data = {
        videoId: this.templateEcId,
        ssid: this.wifiForm.name,
        psword: this.wifiForm.password,
      };

      try {
        if (isUpdate) {
          await getUpdateWifi(data);
        }
        const ctx = uni.createCanvasContext('qrCanvas', this);
        const qr = new UQRCode();
        qr.data = JSON.stringify(openWifiObj);
        qr.size = 200;
        qr.margin = 15;
        qr.backgroundColor = '#ffffff';
        qr.errorCorrectLevel = 0;
        qr.make();
        qr.canvasContext = ctx;
        await qr.drawCanvas();
      } catch (err) {
        console.error('生成二维码失败:', err);
      }
    },
    onClickScanQrcode() {
      uni.canvasToTempFilePath(
        {
          destWidth: 400,
          destHeight: 400,
          canvasId: 'qrCanvas',
          success: (res) => {
            uni.previewImage({
              urls: [res.tempFilePath],
            });
          },
          fail: (err) => {
            console.log(err);
          },
        },
        this
      );
    },
    onSelectWlanName() {
      this.$refs.wifiselect && this.$refs.wifiselect.open();
    },
    onSelectWlanNameConfirm(data) {
      this.wifiForm.name = data.ssid;
    },
    togglePasswordVisibility() {
      this.showPassword = !this.showPassword;
    },
  },
};
</script>

<style scoped lang="scss">
.device-online-bg {
  ::v-deep .u-popup__content {
    background-color: transparent;
    .u-modal {
      background-image: url(@/static/images/device/device-online-bg.png);
      background-size: 100% 100%;
    }
  }
}
.device-online-content {
  min-height: 672rpx;
  width: 100%;
  .content-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-size: 32rpx;
    color: #222222;
    padding-bottom: 16rpx;
  }
  .form-item {
    .form-item-title {
      font-weight: 400;
      font-size: 14px;
      color: #4c505c;
      letter-spacing: 0;
      margin-bottom: 16rpx;
    }
  }
  .content-tooltip-text {
    padding: 16rpx 0 32rpx 0;
    font-weight: 400;
    font-size: 12px;
    color: #4c505c;
    letter-spacing: 0;
  }
  .qrcode-wrapper {
    position: relative;
    width: 100%;
    display: flex;
    justify-content: center;
    padding-bottom: 48rpx;
    .qr-code-placeholder {
      width: 400rpx;
      height: 400rpx;
    }
    .tips {
      position: absolute;
      bottom: 16rpx;
      right: 50%;
      transform: translateX(50%);
      font-size: 24rpx;
      color: #4c505c;
      letter-spacing: 0;
    }
  }
  .content-footer {
    font-size: 24rpx;
    color: #222222;
  }
  ::v-deep {
    .u-form-item {
      height: 150rpx;
      .u-form-item__body {
        padding: 0;
      }
    }
    .u-form-item__body__right__content__slot {
      flex-direction: column;
      align-items: normal;
    }
  }
}
</style>
