<template>
  <view>
    <view class="vedio-contrl">
      <view class="date-part">
        <u-icon name="arrow-left" color="#222" size="12" @click="$emit('jump-date', 'before')"></u-icon>
        <view class="line"></view>
        <text class="text-date" @click="$emit('open-calendar')">{{ replayDate }}</text>
        <view class="line"></view>
        <u-icon name="arrow-right" color="#222" size="12" @click="$emit('jump-date', 'after')"></u-icon>
      </view>
      <view class="generate-record" @click="$emit('generate-record')" v-if="vedioType === 'cloud'">
        <u-loading-icon mode="semicircle" v-if="isRecordLoading" size="16" color="#0052d9"></u-loading-icon>
        <text class="iconfont icon-vedio" v-else></text>
        <text>即刻生成录像</text>
      </view>
      <view class="vedio-type">
        <text
          class="iconfont icon-cloud"
          :class="{ 'type-active': vedioType === 'cloud' }"
          @click="$emit('video-type-change', 'cloud')"
        ></text>
        <text
          class="iconfont icon-baocun"
          :class="{ 'type-active': vedioType === 'local' }"
          @click="$emit('video-type-change', 'local')"
        ></text>
        <view class="block" :class="{ 'block-active': vedioType === 'local' }"></view>
      </view>
    </view>
    <view class="remind">
      <image src="/static/images/device/monitor/icon_remind.png" class="icon" />
      <text v-if="vedioType === 'cloud'">倍速播放无效时请检查摄像头音频格式是否为AAC</text>
      <text v-if="vedioType === 'local'">本地录像受限于设备性能与网络状况，频繁点播可能导致取流异常</text>
    </view>
  </view>
</template>

<script>
export default {
  name: "CompReplayControlBar",
  props: {
    replayDate: {
      type: String,
      default: "",
    },
    vedioType: {
      type: String,
      default: "cloud",
    },
    isRecordLoading: {
      type: Boolean,
      default: false,
    },
  },
};
</script>

<style scoped lang="scss">
.vedio-contrl {
  height: 96rpx;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 16rpx;
  font-size: 28rpx;

  .date-part {
    background: rgba(154, 177, 251, 0.12);
    border-radius: 4px;
    display: flex;
    align-items: center;
    padding: 8rpx 16rpx;
    column-gap: 16rpx;

    .line {
      height: 16rpx;
      width: 2rpx;
      background-color: #cecece;
    }
  }

  .generate-record {
    display: flex;
    align-items: center;
    column-gap: 8rpx;
    padding: 8rpx 16rpx;
    background: rgba(154, 177, 251, 0.2);
    border-radius: 4px;
  }

  .vedio-type {
    position: relative;
    display: flex;
    justify-content: space-around;
    align-items: center;
    height: 56rpx;
    width: 144rpx;
    background: rgba(154, 177, 251, 0.2);
    border: 2rpx solid #eaeffe;
    border-radius: 28px;
    font-size: 32rpx;
    z-index: 1;

    .block {
      position: absolute;
      left: 0;
      z-index: -1;
      width: 72rpx;
      height: 56rpx;
      background: #436fff;
      border-radius: 14px;
    }

    .block-active {
      left: auto;
      right: 0;
    }

    .type-active {
      color: #fff;
    }
  }
}

.remind {
  width: 100%;
  height: 34rpx;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  font-weight: 400;
  font-size: 24rpx;
  color: rgba(34, 34, 34, 0.4);
  padding-left: 40rpx;
  box-sizing: border-box;
  margin-bottom: 16rpx;

  .icon {
    width: 28rpx;
    height: 28rpx;
    margin-right: 8rpx;
  }
}
</style>
