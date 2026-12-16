<template>
  <!--添加设备-->
  <view class="add">
    <!--头部标题-->
    <vba-navbar text="添加设备" />
    <!--搜索栏-->
    <view class="add-search">
      <u-input
        placeholder="搜索设备名称"
        border="none"
        placeholderStyle="color: rgba(34, 34, 34, 0.5);"
        fontSize="32rpx"
        color="rgba(34, 34, 34, 0.8)"
        clearable
        v-model="searchForm.name"
      >
        <image
          src="/static/images/mine/group/icon_search.png"
          class="icon"
          slot="prefix"
        />
      </u-input>
    </view>
    <!--设备列表-->
    <u-checkbox-group
      v-if="deviceList.length"
      v-model="checkDeviceIds"
    >
      <view class="add-list">
        <view
          v-for="(item, index) in deviceList"
          :key="index"
          class="add-list-item"
          :class="{ 'add-list-item__current': checkDeviceIds.includes(item.channelId) }"
          @click="onCheck(item)"
        >
          <!--多选框-->
          <u-checkbox
            :name="item.channelId"
            shape="circle"
            size="12"
            iconSize="10"
            activeColor="#436fff"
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
      class="add-empty"
      v-else
    >
      <image
        class="add-empty-icon"
        src="/static/images/device/device_empty.png"
      />
      <text class="add-empty-label">暂无设备</text>
    </view>
    <!--确认添加-->
    <view class="add-operate">
      <vba-button
        :text="`确认添加（${checkDeviceIds.length}）`"
        :disabled="!checkDeviceIds.length"
        :loading="isWaiting"
        @click="onAddDevice"
      />
    </view>
  </view>
</template>

<script>
import { getUnboundDevice, addUnboundDevice } from "@/api/mine/group";
import { mapGetters } from "vuex";
import { toast } from "@/plugins/message";

export default {
  name: "GroupDeviceAdd",
  data() {
    return {
      // 设备列表
      deviceList: [],
      // 选择设备编号
      checkDeviceIds: [],
      // 查询表单
      searchForm: {
        groupId: "",
        name: "",
      },
      // 是否等待中
      isWaiting: false,
    };
  },
  computed: {
    ...mapGetters(["dict"]),
    // 在线状态
    onlineStatus() {
      return this.dict.onlineStatus;
    },
  },
  watch: {
    // 监听输入内容变化
    "searchForm.name"() {
      uni.$u.debounce(this.getUnboundDevice, 500);
    },
  },
  onLoad(option) {
    this.searchForm.groupId = option.groupId;
    this.getUnboundDevice();
  },
  methods: {
    /**
     * 获取未绑定设备列表
     */
    getUnboundDevice() {
      getUnboundDevice(this.searchForm).then((res) => {
        this.deviceList = res.data;
      });
    },
    /**
     * 设备选择
     * @param device 设备信息
     */
    onCheck(device) {
      if (this.checkDeviceIds.includes(device.channelId)) {
        this.checkDeviceIds = this.checkDeviceIds.filter((item) => item !== device.channelId);
      } else {
        this.checkDeviceIds.push(device.channelId);
      }
    },
    /**
     * 添加设备
     */
    onAddDevice() {
      if (this.isWaiting) return;
      this.isWaiting = true;
      const params = {
        groupId: this.searchForm.groupId,
        channelIds: this.checkDeviceIds.join(","),
      };
      addUnboundDevice(params)
        .then((res) => {
          toast(res.data);
          this.checkDeviceIds = [];
          this.getUnboundDevice();
        })
        .finally(() => {
          this.isWaiting = false;
        });
    },
  },
};
</script>

<style scoped lang="scss">
.add {
  width: 100%;
  height: 100%;
  position: relative;
  &-search {
    width: 100%;
    padding: 16rpx 40rpx 40rpx;
    box-sizing: border-box;
    background-color: #ffffff;
    ::v-deep .u-input {
      width: 100%;
      height: 100rpx;
      border: 4rpx solid #222222;
      border-radius: 50rpx;
      padding: 18rpx 16rpx !important;
      box-sizing: border-box;
    }
    .icon {
      width: 48rpx;
      height: 48rpx;
      margin: 12rpx;
    }
  }
  ::v-deep .u-checkbox-group {
    width: 100%;
    height: calc(100% - 380rpx - var(--status-bar-height));
  }
  &-list {
    width: 100%;
    height: 100%;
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
        background-color: rgba(197, 202, 216, 0.2);
      }
    }
  }
  &-empty {
    width: 100%;
    height: calc(100% - 380rpx - var(--status-bar-height));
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
}
</style>
