<template>
  <!--监控设备-->
  <view
    class="device"
    :style="{
      '--tabBarHeight': tabBarHeight,
    }"
  >
    <device-header
      :respects="respectsText"
      :phone="phone"
      :system-name="systemName"
      :group-name="currentGroupInfo.groupName"
      @show-group="onShowGroupPopup"
      @access="onAccess"
    />

    <view class="device-model">
      <image
        src="/static/images/device/multiple_column.png"
        class="model-icon"
        @click="onChangeModel('multiple')"
      />
      <image
        src="/static/images/device/single_column.png"
        class="model-icon"
        @click="onChangeModel('single')"
      />
    </view>

    <view class="device-content">
      <device-card
        v-for="(item, index) in videoList"
        :key="index"
        :item="item"
        :active="curIndex === index"
        :online-status="onlineStatus"
        @to-monitor="onToMonitorPage(item.ecId, item.online, item.regStatus)"
        @wifi-qr="onWifiQr"
        @active-password="onActivePassword"
        @show-detail="onShowDeviceDetail"
        @refresh-status="onRefreshDeviceStatus(item, index)"
        @bind-resource="onBindResourcePackage"
        @toggle-expand="toggleExpand(index)"
        @operate="onOperate(index)"
      />
      <view
        v-if="videoList.length <= 0"
        class="device-content--empty"
      >
        <image
          class="empty__icon"
          src="~@/static/images/device/device_empty.png"
        />
        <text class="empty__text">暂无设备</text>
      </view>
    </view>

    <view class="device-footer">
      右上角“
      <text class="add">+</text>
      ”添加设备
    </view>

    <operate-popup
      :show="isShowOperate"
      :duration="operateDuration"
      :tab-bar-height="tabBarHeight"
      @delete="onDelete"
      @rename="onRename"
      @share="onShareQr"
    />

    <vba-modal
      title="删除设备"
      :showModal="showDelete"
      confirmColor="#F01243"
      @cancel="showDelete = false"
      @confirm="onDeleteConfirm"
    >
      <text class="delete-text">设备删除后，相关服务包将解绑并且设备需要重新接入，是否确认删除。</text>
    </vba-modal>

    <rename-modal
      :show="showRename"
      :name="renameName"
      :max-length="deviceNameMaxLength"
      @cancel="showRename = false"
      @confirm="onRenameConfirm"
    />

    <share-qr-modal
      ref="shareQrModal"
      :show.sync="showShareQr"
      @status-change="updateDeviceShareStatus"
    />

    <view
      v-if="!deviceDetailShow"
      :style="{ 'z-index': isShowOperate ? 0 : -1 }"
      class="mask"
      @click.prevent.stop="onCancel"
      @touchmove.stop.prevent
    >
      <vba-navbar
        text="更多"
        @back="onBack"
      />
    </view>

    <vba-update />

    <access-type-popup
      ref="accessPopup"
      @change="onChangePopup"
      @select="onCheckAccessType"
    />

    <group-popup
      ref="groupPopup"
      :list="groupList"
      :current-id="currentGroupInfo.id"
      @change="onChangePopup"
      @select="onChangeGroup"
    />

    <activate-password-modal
      :show="deviceActivePasswordShow"
      :password="activationPassword"
      @close="deviceActivePasswordShow = false"
    />

    <wifi-online-modal
      ref="wifiOnlineModal"
      :show.sync="deviceOnlineShow"
      :group-id="currentGroupInfo.id"
    />

    <device-detail-modal
      ref="deviceDetailModal"
      :show.sync="deviceDetailShow"
      @updated="getBindingDevice"
    />

    <u-loading-page
      loading-mode="semicircle"
      loading-text="加载中.."
      :loading="videoListIsLoading"
    />
  </view>
</template>

<script>
import { mapGetters } from 'vuex';
import { maskPhone, closeRefresh, openRefresh } from '@/utils/common';
import { deleteDevice, updateDeviceName } from '@/api/device';
import { STATIC } from '@/utils/constant';
import { toast } from '@/plugins/message';
import { getRespects } from './utils/helpers';
import deviceListMixin from './mixins/device-list';

import DeviceHeader from './components/device-header/index.vue';
import DeviceCard from './components/device-card/index.vue';
import OperatePopup from './components/operate-popup/index.vue';
import RenameModal from './components/rename-modal/index.vue';
import ShareQrModal from './components/share-qr-modal/index.vue';
import AccessTypePopup from './components/access-type-popup/index.vue';
import GroupPopup from './components/group-popup/index.vue';
import ActivatePasswordModal from './components/activate-password-modal/index.vue';
import WifiOnlineModal from './components/wifi-online-modal/index.vue';
import DeviceDetailModal from './components/device-detail-modal/index.vue';

export default {
  name: 'Device',
  mixins: [deviceListMixin],
  components: {
    DeviceHeader,
    DeviceCard,
    OperatePopup,
    RenameModal,
    ShareQrModal,
    AccessTypePopup,
    GroupPopup,
    ActivatePasswordModal,
    WifiOnlineModal,
    DeviceDetailModal,
  },
  onPageScroll(e) {
    this.scrollTop = e.scrollTop || 0;
  },
  data() {
    return {
      curIndex: -1,
      showDelete: false,
      showRename: false,
      renameName: '',
      operateDuration: 300,
      isWaiting: false,
      deviceActivePasswordShow: false,
      activationPassword: '',
      deviceOnlineShow: false,
      deviceDetailShow: false,
      scrollTop: 0,
      showShareQr: false,
    };
  },
  computed: {
    tabBarHeight() {
      return this.$store.state.system.tabBarHeight + 'px';
    },
    ...mapGetters(['username', 'dict']),
    onlineStatus() {
      return this.dict.onlineStatus;
    },
    phone() {
      return maskPhone(this.username);
    },
    isShowOperate() {
      return this.curIndex >= 0;
    },
    systemName() {
      return this.$store.state.system.systemName;
    },
    isUpdate() {
      return this.$store.state.system.isUpdate;
    },
    deviceNameMaxLength() {
      return STATIC.DEVICE_NAME_MAX_LENGTH;
    },
    respectsText() {
      return getRespects();
    },
  },
  watch: {
    deviceDetailShow(val) {
      if (val) {
        if (typeof document !== 'undefined' && document.body) {
          const body = document.body;
          body.style.position = 'fixed';
          body.style.top = `-${this.scrollTop || 0}px`;
          body.style.left = '0';
          body.style.right = '0';
          body.style.width = '100%';
          body.style.overflow = 'hidden';
        }
      } else {
        this.$nextTick(() => {
          if (typeof document !== 'undefined' && document.body) {
            const body = document.body;
            body.style.position = '';
            body.style.top = '';
            body.style.left = '';
            body.style.right = '';
            body.style.width = '';
            body.style.overflow = '';
          }
          uni.pageScrollTo({
            scrollTop: this.scrollTop || 0,
            duration: 0,
          });
        });
      }
    },
    isShowOperate: {
      handler(val) {
        if (this.isUpdate) return;
        if (val) {
          uni.hideTabBar();
          closeRefresh();
        } else {
          openRefresh();
          setTimeout(() => {
            uni.showTabBar();
          }, this.operateDuration + 100);
        }
      },
      immediate: true,
    },
  },
  onShow() {
    if (this.isUpdate || this.isShowOperate) return;
    uni.showTabBar();
    this.getGroupList();
  },
  methods: {
    captureScrollTop() {
      return new Promise((resolve) => {
        if (typeof window !== 'undefined') {
          const y =
            window.pageYOffset ||
            (document && document.documentElement && document.documentElement.scrollTop) ||
            0;
          this.scrollTop = y;
        }
        try {
          uni
            .createSelectorQuery()
            .selectViewport()
            .scrollOffset((res) => {
              if (res && typeof res.scrollTop === 'number') this.scrollTop = res.scrollTop;
              resolve(this.scrollTop || 0);
            })
            .exec();
        } catch (e) {
          resolve(this.scrollTop || 0);
        }
      });
    },
    onOperate(index) {
      if (!!this.currentGroupInfo.permissionLevel) {
        toast(STATIC.NO_AUTH_TIP);
        return;
      }
      this.curIndex = index;
    },
    onCancel() {
      this.curIndex = -1;
      this.closeShareModal();
    },
    onDelete() {
      this.showDelete = true;
    },
    onRename() {
      this.renameName = this.videoList[this.curIndex].name;
      this.showRename = true;
    },
    onShareQr() {
      const item = this.videoList[this.curIndex];
      this.$refs.shareQrModal && this.$refs.shareQrModal.open(item);
    },
    closeShareModal() {
      this.$refs.shareQrModal && this.$refs.shareQrModal.close();
    },
    onToMonitorPage(videoId, online, regStatus) {
      const isNotRegistered = [2, '2'].includes(online);
      if (!this.isShowOperate && !isNotRegistered) {
        this.$tab.navigateTo(
          `/pages/device/monitor/index?videoId=${videoId}&permissionLevel=${this.currentGroupInfo.permissionLevel}`
        );
      } else if (isNotRegistered) {
        const content = regStatus == 1 ? '该设备注册中，请稍后再试' : '该设备未注册，请稍后再试';
        this.$message.toast(content);
      }
    },
    onDeleteConfirm() {
      if (this.isWaiting) {
        toast('请求处理中，请勿频繁提交');
        return;
      }
      this.isWaiting = true;
      deleteDevice(this.videoList[this.curIndex].ecId)
        .then((res) => {
          this.$message.toast(res.data);
          this.showDelete = false;
          this.curIndex = -1;
          this.getBindingDevice();
        })
        .finally(() => {
          this.isWaiting = false;
        });
    },
    onRenameConfirm(name) {
      updateDeviceName(this.videoList[this.curIndex].ecId, name).then((res) => {
        this.$message.toast(res.data);
        this.showRename = false;
        this.curIndex = -1;
        this.getBindingDevice();
      });
    },
    onBack() {
      this.curIndex = -1;
      this.closeShareModal();
    },
    onChangePopup(e) {
      e.show && uni.hideTabBar();
      !e.show && uni.showTabBar();
    },
    onAccess() {
      this.$refs.accessPopup && this.$refs.accessPopup.open();
    },
    onCheckAccessType(type) {
      this.$tab.navigateTo(`/pages/device/setting/index?accessType=${type}`);
    },
    onShowGroupPopup() {
      this.$refs.groupPopup && this.$refs.groupPopup.open();
    },
    onActivePassword(item) {
      this.activationPassword = item.activationPssword;
      this.deviceActivePasswordShow = true;
    },
    onWifiQr(item) {
      this.$refs.wifiOnlineModal && this.$refs.wifiOnlineModal.open(item.ecId);
    },
    async onShowDeviceDetail(item) {
      await this.captureScrollTop();
      this.$refs.deviceDetailModal && this.$refs.deviceDetailModal.open(item);
    },
    onBindResourcePackage(item) {
      if (!item || !item.ecId) {
        toast('设备信息异常');
        return;
      }
      this.$tab.navigateTo(
        `/pages/device/bind-resource/index?equipmentId=${encodeURIComponent(item.ecId)}`
      );
    },
  },
  onPullDownRefresh() {
    this.getBindingDevice();
  },
};
</script>

<style scoped lang="scss">
.device {
  padding: calc(32rpx + var(--status-bar-height)) 16px 0 16px;
  width: 100vw;
  min-height: 100%;
  background: transparent url('~@/static/images/serve/background.png') center/100% 100%;
  position: relative;
  &-model {
    display: flex;
    align-items: center;
    margin-top: 16rpx;
    gap: 16rpx;
    .model-icon {
      width: 64rpx;
      height: 64rpx;
    }
  }
  &-content {
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    gap: 24rpx 0;
    &--empty {
      width: 100%;
      display: flex;
      flex-direction: column;
      align-items: center;
      margin-top: 240rpx;
      .empty__icon {
        width: 504rpx;
        height: 400rpx;
      }
      .empty__text {
        font-size: 28rpx;
        color: #a6b0ba;
      }
    }
  }
  &-footer {
    margin-top: 40rpx;
    padding-bottom: calc(var(--window-bottom) + 40rpx);
    display: flex;
    justify-content: center;
    color: #2222224d;
    font-size: 24rpx;
    .add {
      color: #222222;
    }
  }
  .delete-text {
    font-size: 28rpx;
    color: #222222;
    opacity: 0.8;
  }
  .mask {
    position: fixed;
    top: 0;
    left: 0;
    bottom: 0;
    right: 0;
    background: rgba(#0b0b0e, 0.2);
  }
}
</style>
