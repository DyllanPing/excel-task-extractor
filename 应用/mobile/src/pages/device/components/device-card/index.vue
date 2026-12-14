<template>
  <view
    class="device-content-item"
    :class="{ 'device-content-itemexpand': item.expand }"
    :style="{ 'z-index': active ? 5 : 0 }"
    @click="$emit('to-monitor', item)"
  >
    <view class="video-cover">
      <image
        v-if="!item.snapshot"
        src="/static/images/device-new/icon_device.png"
        class="video-cover-icon"
      />
      <image
        v-else
        :src="item.snapshot"
        class="video-cover-icon"
      />
      <view
        class="video-status"
        :style="{
          'background-image': item.snapshot
            ? 'linear-gradient(180deg, #000000bf 0%, #00000000 100%)'
            : 'linear-gradient(180deg, #436FFF 2%, #436fff00 99%)',
          color: item.snapshot ? '#FFF' : '#000',
        }"
      >
        <view class="device-name-text">
          <text v-if="item.expand">{{ displayNameExpand }}</text>
        </view>
        <vba-tag
          :text="statusText"
          size="small"
          :style="{
            'font-size': item.expand ? '14px' : '12px',
            padding: '2px 8px',
            height: 'fit-content',
            'border-radius': '4px 8px 4px 4px',
            width: 'fit-content',
          }"
        />
      </view>
    </view>

    <view
      class="video-info"
      :style="{
        height: item.expand ? '56px' : '32px',
        padding: item.expand ? '8px 10px 6px 10px' : '6px 8px',
      }"
    >
      <text
        v-if="!item.expand"
        style="font-size: 14px; font-weight: 500;"
      >{{ displayNameCollapse }}</text>
      <view class="video-info-left">
        <view
          v-if="item.networkType == 'wireless' && item.expand"
          class="subscript-wrapper"
          @click.stop="$emit('wifi-qr', item)"
        >
          <image
            src="/static/images/device/qrcode.svg"
            class="device-expend"
          />
          <text class="device-info-text">联网码</text>
        </view>
        <view
          v-if="item.isActivation == '1' && item.expand"
          class="subscript-wrapper"
          @click.stop="$emit('active-password', item)"
        >
          <image
            src="/static/images/device/key.svg"
            class="device-expend"
          />
          <text class="device-info-text">激活密码</text>
        </view>
        <view
          v-if="item.expand"
          class="subscript-wrapper"
          @click.stop="$emit('show-detail', item)"
        >
          <image
            src="/static/images/device/detail.svg"
            class="device-expend"
          />
          <text class="device-info-text">设备详情</text>
        </view>
        <view
          v-if="item.expand"
          class="subscript-wrapper"
          @click.stop="$emit('refresh-status', item)"
        >
          <image
            src="/static/images/device/refresh.svg"
            class="device-expend"
          />
          <text class="device-info-text">同步状态</text>
        </view>
        <view
          v-if="item.expand && !item.resourceId"
          class="subscript-wrapper"
          @click.stop="$emit('bind-resource', item)"
        >
          <image
            src="/static/images/device/source.svg"
            class="device-expend"
          />
          <text class="device-info-text">绑定资源包</text>
        </view>
      </view>
      <view class="video-info-right">
        <view
          class="subscript-wrapper"
          @click.stop="$emit('toggle-expand')"
        >
          <image
            v-if="item.expand"
            src="/static/images/device-new/lefttop.png"
            class="device-expend"
          />
          <image
            v-else
            src="/static/images/device-new/rightbottom.png"
            class="device-expend"
            style="height: 20px; width: 20px;"
          />
        </view>
        <view
          v-if="item.expand"
          class="subscript-wrapper"
          @click.stop="$emit('operate')"
        >
          <image
            src="/static/images/device/device_select.png"
            class="device-select"
          />
        </view>
      </view>
    </view>

    <view
      v-if="!item.resourceId"
      class="device-resource-tips"
    >
      <text>未绑定资源包</text>
    </view>
  </view>
</template>

<script>
import { truncateName } from '../../utils/helpers';

export default {
  name: 'DeviceCard',
  props: {
    item: {
      type: Object,
      required: true,
    },
    active: {
      type: Boolean,
      default: false,
    },
    onlineStatus: {
      type: Object,
      default: () => ({}),
    },
  },
  computed: {
    displayNameExpand() {
      return truncateName(this.item.name, 15);
    },
    displayNameCollapse() {
      return truncateName(this.item.name, 4);
    },
    statusText() {
      const key =
        this.item.online == 2 && this.item.regStatus == 1
          ? '4'
          : this.item.online;
      return this.onlineStatus[key];
    },
  },
};
</script>

<style scoped lang="scss">
.device-content-item {
  height: 122px;
  width: 48%;
  background: #ffffff;
  border-radius: 8px;
  display: flex;
  justify-content: space-between;
  flex-direction: column;
  .video-cover {
    width: 100%;
    height: 90px;
    position: relative;
    .video-cover-icon {
      width: 100%;
      height: 100%;
      border-radius: 8px 8px 0 0;
    }
    .video-status {
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      z-index: 1;
      display: flex;
      flex-direction: row;
      justify-content: space-between;
      align-items: flex-start;
      box-sizing: border-box;
      border-radius: 8px 8px 0px 0px;
      height: 32px;
      .device-name-text {
        max-width: 80%;
        font-size: 14px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        border-radius: 8px 0px 0px 0px;
        padding: 6px 0px 6px 8px;
      }
    }
  }
  .video-info {
    font-size: 28rpx;
    display: flex;
    justify-content: space-between;
    align-items: center;
    .video-info-left {
      display: flex;
      align-items: center;
      gap: 12px;
    }
    .video-info-right {
      display: flex;
      align-items: center;
      gap: 16px;
    }
    .device-select {
      width: 6rpx;
      height: 30rpx;
    }
    .device-expend {
      height: 24px;
      width: 24px;
    }
    .device-info-text {
      margin-top: 1px;
      font-size: 10px;
      font-weight: 500;
      height: 16px;
    }
    .subscript-wrapper {
      height: 42px;
      width: fit-content;
      min-width: 48rpx;
      display: flex;
      justify-content: center;
      align-items: center;
      flex-direction: column;
    }
  }
  .device-resource-tips {
    font-size: 12px;
    color: #ff4500;
    padding: 8px 16px;
    background: #fff0f5;
    border-radius: 8rpx;
    text-align: center;
  }
}
.device-content-itemexpand {
  height: 228px;
  width: 100%;
  .video-cover {
    height: 172px;
  }
}
</style>
