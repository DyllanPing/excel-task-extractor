<template>
  <view class="list-wrapper">
    <view class="list" v-if="recordList.length > 0">
      <view class="list-item" v-for="(item, index) in recordList" :key="index">
        <view class="diagram">
          <image
            :src="coverLink"
            class="diagram-cover"
            @click="$emit('play', item, 'click')"
          />
          <view class="diagram-duration">
            {{ getRecordDuration(item.startTime, item.endTime) }}
          </view>
          <view
            class="diagram-playing"
            v-if="isPlaying(item)"
          >
            正在播放...
          </view>
        </view>
        <view class="info">
          <view class="info-name" :class="{ 'info-name-active': isPlaying(item) }">
            {{ item.name }}
          </view>
          <view class="info-range">
            {{ getRecordTimeRange(item.startTime, item.endTime) }}
          </view>
        </view>
        <view
          class="download"
          @click="$emit('download', item, index)"
          v-if="vedioType === 'cloud'"
        >
          <image
            src="/static/images/device/monitor/icon_download.svg"
            v-if="isDownloading && downloadIndex === index"
            class="icon download-active"
          />
          <image
            src="/static/images/device-new/monitor/icon_download.svg"
            class="icon"
            v-else
          />
        </view>
      </view>
    </view>
    <view class="empty" v-else>
      <image
        src="/static/images/device/monitor/icon_record_empty.png"
        class="empty-icon"
      />
      <text class="empty-label">暂无录像文件</text>
    </view>
  </view>
</template>

<script>
import { getRecordDuration, getRecordTimeRange } from "@/utils/alarm-timeline";

export default {
  name: "CompPlaybackRecordList",
  props: {
    recordList: {
      type: Array,
      default: () => [],
    },
    coverLink: {
      type: String,
      default: "",
    },
    currentRecordStartTime: {
      type: String,
      default: "",
    },
    currentRecordEndTime: {
      type: String,
      default: "",
    },
    vedioType: {
      type: String,
      default: "cloud",
    },
    isDownloading: {
      type: Boolean,
      default: false,
    },
    downloadIndex: {
      type: Number,
      default: -1,
    },
  },
  methods: {
    getRecordDuration,
    getRecordTimeRange,
    isPlaying(item) {
      return (
        this.currentRecordStartTime === item.startTime &&
        this.currentRecordEndTime === item.endTime
      );
    },
  },
};
</script>

<style scoped lang="scss">
.list-wrapper{
  flex: 1;
  overflow-y: auto;
}

.list {
  width: 100%;
  min-height: 0;
  padding: 0 40rpx;
  box-sizing: border-box;
  overflow: auto;

  &-item {
    width: 100%;
    height: 128rpx;
    border-bottom: 1rpx solid rgba(34, 34, 34, 0.15);
    margin-bottom: 16rpx;
    display: flex;
    align-items: center;
    padding-bottom: 16rpx;
    box-sizing: border-box;

    .info {
      width: calc(100% - 330rpx);
      margin-left: 32rpx;
      height: 100%;

      &-name {
        width: 100%;
        height: 44rpx;
        line-height: 44rpx;
        font-weight: 400;
        font-size: 28rpx;
        color: #222222;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
        margin-bottom: 6rpx;
      }

      &-name-active {
        color: #436fff;
      }

      &-range {
        width: 100%;
        height: 40rpx;
        line-height: 40rpx;
        font-weight: 400;
        font-size: 24rpx;
        color: rgba(34, 34, 34, 0.37);
      }
    }

    .diagram {
      width: 176rpx;
      height: 112rpx;
      border-radius: 4rpx;
      overflow: hidden;
      position: relative;

      &-cover {
        width: 100%;
        height: 100%;
      }

      &-duration {
        height: 28rpx;
        line-height: 28rpx;
        font-weight: 400;
        font-size: 20rpx;
        color: #ffffff;
        text-shadow: 0 0 8rpx rgba(0, 0, 0, 0.5);
        position: absolute;
        left: 12rpx;
        bottom: 10rpx;
      }

      &-playing {
        width: 100%;
        height: 100%;
        position: absolute;
        top: 0;
        left: 0;
        background-color: rgba(34, 34, 34, 0.4);
        font-weight: 400;
        font-size: 24rpx;
        color: #ffffff;
        text-shadow: 0 0 8rpx rgba(0, 0, 0, 0.5);
        text-align: center;
        line-height: 112rpx;
      }
    }

    .download {
      width: 56rpx;
      height: 56rpx;
      margin-left: auto;
      display: flex;
      align-items: center;
      justify-content: center;
      background-color: #0052d90f;
      border-radius: 8rpx;

      .icon {
        width: 40rpx;
        height: 40rpx;
      }
    }

    .download-active {
      animation: scale 1s infinite;
    }

    &:last-child {
      margin-bottom: 0;
    }
  }
}

.empty {
  width: 100%;
  flex: 1;
  min-height: 0;
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  &-icon {
    width: 366rpx;
    height: 178rpx;
    margin-bottom: 32rpx;
  }

  &-label {
    font-weight: 400;
    font-size: 28rpx;
    color: rgba(34, 34, 34, 0.35);
    line-height: 40rpx;
  }
}

@keyframes scale {
  0% {
    transform: translateY(-4rpx);
  }
  30% {
    transform: translateY(0rpx);
  }
  60% {
    transform: translateY(4rpx);
  }
  100% {
    transform: translateY(-4rpx);
  }
}
</style>
