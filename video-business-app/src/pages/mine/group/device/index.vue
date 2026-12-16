<template>
  <!--分组设备-->
  <view class="device">
    <!--头部标题-->
    <vba-navbar text="分组设备" />
    <!--设备列表-->
    <u-checkbox-group
      v-if="deviceList.length"
      v-model="checkDeviceIds"
    >
      <view class="device-list">
        <view
          v-for="(item, index) in deviceList"
          :key="index"
          class="device-list-item"
          :class="{ 'device-list-item__current': checkDeviceIds.includes(item.id) }"
          @click="onCheck(item)"
        >
          <!--多选框-->
          <u-checkbox
            :name="item.id"
            shape="circle"
            size="12"
            iconSize="10"
            activeColor="#436fff"
            :disabled="isDefault"
          />
          <!--图标-->
          <image
            src="/static/images/mine/group/icon_camera.png"
            class="icon"
          />
          <!--名称-->
          <text class="name">{{ item.name }}</text>
          <!--状态-->
          <vba-tag
            :text="onlineStatus[item.online]"
            size="small"
          />
        </view>
      </view>
    </u-checkbox-group>
    <!--暂无设备-->
    <view
      class="device-empty"
      v-else
    >
      <image
        class="device-empty-icon"
        src="/static/images/device/device_empty.png"
      />
      <text class="device-empty-label">暂无设备</text>
      <text class="device-empty-label">
        请下方点击“
        <text class="device-empty-label__blue">添加设备</text>
        ”
      </text>
    </view>
    <!--添加设备-->
    <view class="device-operate">
      <vba-button
        text="添加设备"
        @click="onToAdd"
      />
    </view>
    <!--顶部弹出层-->
    <u-popup
      :show="showPopup"
      :overlay="false"
      mode="top"
      safeAreaInsetTop
    >
      <view class="popup-top">
        <!--取消按钮-->
        <text
          class="popup-top-operate"
          @click="onCancel"
        >
          取消
        </text>
        <!--标题-->
        <text class="popup-top-text">已选中{{ checkDeviceIds.length }}个设备</text>
        <!--权限按钮-->
        <text
          class="popup-top-operate"
          @click="onCheckAll"
        >
          全选
        </text>
      </view>
    </u-popup>
    <!--底部弹出层-->
    <u-popup
      :show="showPopup"
      :overlay="false"
      mode="bottom"
    >
      <view
        class="popup-bottom"
        @click="showModal = true"
      >
        <image
          src="/static/images/mine/group/icon_delete.png"
          class="popup-bottom-icon"
        />
        <text class="popup-bottom-text">删除</text>
      </view>
    </u-popup>
    <!--删除设备对话框-->
    <vba-modal
      title="移除设备"
      :show-modal="showModal"
      confirmColor="#F01243"
      @cancel="showModal = false"
      @confirm="onDeleteBindingDevice"
    >
      <text>确定移除设备？</text>
    </vba-modal>
  </view>
</template>

<script>
import { getBindingDevice, deleteBindingDevice } from "@/api/mine/group";
import { mapGetters } from "vuex";
import { toast } from "@/plugins/message";

export default {
  name: "GroupDevice",
  data() {
    return {
      // 设备列表
      deviceList: [],
      // 选择设备编号
      checkDeviceIds: [],
      // 是否显示删除设备对话框
      showModal: false,
      // 分组编号
      groupId: "",
      // 是否默认分组
      isDefault: false,
    };
  },
  computed: {
    // 是否显示弹出层
    showPopup() {
      return !!this.checkDeviceIds.length;
    },
    ...mapGetters(["dict"]),
    // 在线状态
    onlineStatus() {
      return this.dict.onlineStatus;
    },
  },
  onLoad(option) {
    this.isDefault = JSON.parse(option.isDefault);
    this.groupId = option.groupId;
  },
  onShow() {
    this.getDeviceList();
  },
  methods: {
    /**
     * 设备选择
     * @param device 设备信息
     */
    onCheck(device) {
      if (this.isDefault) return;
      if (this.checkDeviceIds.includes(device.id)) {
        this.checkDeviceIds = this.checkDeviceIds.filter((item) => item !== device.id);
      } else {
        this.checkDeviceIds.push(device.id);
      }
    },
    /**
     * 跳转至添加设备页面
     */
    onToAdd() {
      this.$tab.navigateTo(`/pages/mine/group/device/add/index?groupId=${this.groupId}`);
    },
    /**
     * 取消
     */
    onCancel() {
      this.checkDeviceIds = [];
    },
    /**
     * 全选
     */
    onCheckAll() {
      this.checkDeviceIds = this.deviceList.map((item) => item.id);
    },
    /**
     * 获取设备列表
     */
    getDeviceList() {
      getBindingDevice({ groupId: this.groupId }).then((res) => {
        this.deviceList = res.data;
      });
    },
    /**
     * 删除设备
     */
    onDeleteBindingDevice() {
      const params = {
        ids: this.checkDeviceIds.join(","),
      };
      deleteBindingDevice(params)
        .then((res) => {
          toast(res.data);
          this.checkDeviceIds = [];
          this.getDeviceList();
        })
        .finally(() => {
          this.showModal = false;
        });
    },
  },
};
</script>

<style scoped lang="scss">
.device {
  width: 100%;
  height: 100%;
  position: relative;
  ::v-deep .u-checkbox-group {
    width: 100%;
    height: calc(100% - 224rpx - var(--status-bar-height));
  }
  &-list {
    width: 100%;
    height: 100%;
    padding: 14rpx 0;
    box-sizing: border-box;
    overflow: auto;
    background-color: #ffffff;
    &-item {
      width: 100%;
      height: 196rpx;
      display: flex;
      padding: 48rpx 40rpx;
      box-sizing: border-box;
      position: relative;
      .icon {
        width: 60rpx;
        height: 100rpx;
        margin-left: 20rpx;
        margin-right: 40rpx;
      }
      .name {
        font-size: 28rpx;
        color: #222222;
        line-height: 40rpx;
        font-weight: 600;
      }
      ::v-deep .vba-tag {
        position: absolute;
        left: 196rpx;
        bottom: 54rpx;
      }
      &__current,
      &:active {
        background-color: rgba(67, 111, 255, 0.06);
      }
    }
  }
  &-empty {
    width: 100%;
    height: calc(100% - 224rpx - var(--status-bar-height));
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    &-icon {
      width: 504rpx;
      height: 400rpx;
    }
    &-label {
      font-size: 28rpx;
      color: #a6b0ba;
      line-height: 40rpx;
      margin-bottom: 8rpx;
      &__blue {
        color: #436fff;
      }
    }
  }
  &-operate {
    width: 100%;
    height: 128rpx;
    padding: 16rpx 40rpx;
    box-sizing: border-box;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 #0000000a;
    position: absolute;
    bottom: 0;
  }
  .popup-top {
    width: 100%;
    height: 96rpx;
    background-color: #ffffff;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 40rpx;
    box-sizing: border-box;
    &-operate {
      font-size: 32rpx;
      color: #436fff;
    }
    &-text {
      font-size: 32rpx;
      color: #1e2128;
      font-weight: 600;
    }
  }
  .popup-bottom {
    width: 100%;
    height: 128rpx;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 #0000000a;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8rpx;
    &-icon {
      width: 48rpx;
      height: 48rpx;
    }
    &-text {
      font-size: 22rpx;
      color: #222222;
      line-height: 32rpx;
    }
  }
}
</style>
