<template>
  <view class="list-wrapper">
    <view class="alarm-list" v-if="alarmTimelineList.length > 0">
      <view
        class="alarm-list-item"
        v-for="(item, index) in alarmTimelineList"
        :key="item.id || index"
        @click="$emit('item-click', item)"
      >
        <view class="alarm-diagram" @click.stop="onImageClick(item)">
          <image
            :src="item.imageUrl || coverLink"
            class="alarm-diagram-cover"
            mode="aspectFill"
          />
        </view>
        <view class="alarm-info">
          <view
            class="alarm-info-name"
            :class="{ 'alarm-info-name-active': currentAlarmId === item.id }"
          >
            {{ getAlarmTitle(item) }}
          </view>
          <view class="alarm-info-sub">
            {{ getAlarmSubInfo(item) }}
          </view>
        </view>
        <view class="alarm-type-tag" :style="getAlgorithmTagStyle(item.algorithmId, item.algorithmName)">
          <text class="alarm-type-dot">●</text>
          <text>{{ getAlgorithmShortName(item) }}</text>
        </view>
      </view>
    </view>
    <view class="empty" v-else>
      <image
        src="/static/images/device/warning/icon_empty.png"
        class="empty-icon"
      />
      <text class="empty-label">暂无告警记录</text>
    </view>
  </view>
</template>

<script>
import { getAlgorithmTagStyle } from "@/utils/alarm-algorithm-color";
import {
  getAlarmSubInfo,
  getAlarmTitle,
  getAlgorithmShortName,
} from "@/utils/alarm-timeline";

export default {
  name: "CompAlarmRecordList",
  props: {
    alarmTimelineList: {
      type: Array,
      default: () => [],
    },
    coverLink: {
      type: String,
      default: "",
    },
    currentAlarmId: {
      type: [String, Number],
      default: "",
    },
  },
  // created() {
  //   console.log("alarmTimelineList", this.alarmTimelineList);
  // },
  methods: {
    getAlgorithmTagStyle,
    getAlarmTitle,
    getAlarmSubInfo,
    getAlgorithmShortName,
    onImageClick(item) {
      if (item.imageUrl) {
        this.$emit("image-click", item.imageUrl);
      }
    },
  },
};
</script>

<style scoped lang="scss">
.list-wrapper{
  flex: 1;
  overflow-y: auto;
}

.alarm-list {
  width: 100%;
  flex: 1;
  min-height: 0;
  padding: 0 40rpx;
  box-sizing: border-box;
  overflow: auto;

  &-item {
    width: 100%;
    min-height: 128rpx;
    border-bottom: 1rpx solid rgba(34, 34, 34, 0.15);
    margin-bottom: 16rpx;
    display: flex;
    align-items: center;
    padding-bottom: 16rpx;
    box-sizing: border-box;

    .alarm-diagram {
      width: 176rpx;
      height: 112rpx;
      border-radius: 8rpx;
      overflow: hidden;
      flex-shrink: 0;

      &-cover {
        width: 100%;
        height: 100%;
      }
    }

    .alarm-info {
      flex: 1;
      min-width: 0;
      margin-left: 24rpx;
      margin-right: 16rpx;

      &-name {
        font-size: 28rpx;
        font-weight: 500;
        color: #222222;
        line-height: 40rpx;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
        margin-bottom: 8rpx;
      }

      &-name-active {
        color: #4c72f7;
      }

      &-sub {
        font-size: 24rpx;
        color: rgba(34, 34, 34, 0.37);
        line-height: 34rpx;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
      }
    }

    .alarm-type-tag {
      flex-shrink: 0;
      display: flex;
      align-items: center;
      padding: 4rpx 12rpx;
      border-radius: 8rpx;
      font-size: 20rpx;
      line-height: 28rpx;

      .alarm-type-dot {
        margin-right: 4rpx;
        font-size: 16rpx;
      }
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
</style>
