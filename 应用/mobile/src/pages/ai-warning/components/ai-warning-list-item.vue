<template>
  <view class="warning-card" @click="onCardClick">
    <view class="card-header">
      <view class="header-top">
        <text class="device-name">{{ item.deviceName || "-" }}</text>
        <view v-if="pushStatusLabel" :class="['status-tag', item.pushStatus]">
          {{ pushStatusLabel }}
        </view>
      </view>
      <view class="device-meta">
        <text class="meta-text">设备编号：{{ item.deviceId || "-" }}</text>
      </view>
    </view>

    <view class="card-divider"></view>

    <view class="card-body">
      <image
        :src="item.thumbnail || defaultThumbnail"
        class="warning-thumbnail"
        mode="aspectFill"
      />
      <view class="body-right">
        <view class="detail-list">
          <view class="detail-item">
            <text class="detail-label">通道编号：</text>
            <text class="detail-value">{{ item.channelId || "-" }}</text>
          </view>
          <view class="detail-item">
            <text class="detail-label">告警类型</text>
            <text class="detail-value alarm-type">{{ item.alarmType || "-" }}</text>
          </view>
          <view class="detail-item">
            <text class="detail-label">告警时间</text>
            <text class="detail-value">{{ item.alarmTime || "-" }}</text>
          </view>
          <!-- <view class="detail-item">
            <text class="detail-label">推送方式</text>
            <text class="detail-value">{{ item.pushMethod || "-" }}</text>
          </view>
          <view class="detail-item">
            <text class="detail-label">市监局同步</text>
            <text :class="['detail-value', syncStatusClass]">{{ item.syncStatus || "-" }}</text>
          </view> -->
        </view>
        <view class="card-footer">
          <view
            :class="['false-alarm-btn', { disabled: misreportLoading }]"
            @click.stop="onFalseAlarm"
          >
            误报
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { misReport } from "@/api/ai-warning";
import { toast } from "@/plugins/message";

const PUSH_STATUS_MAP = {
  success: "推送成功",
  "not-pushed": "未推送",
  failed: "推送失败",
  推送成功: "推送成功",
  未推送: "未推送",
  推送失败: "推送失败",
};

export default {
  name: "AiWarningListItem",
  props: {
    item: {
      type: Object,
      required: true,
    },
  },
  data() {
    return {
      defaultThumbnail: "/static/images/device/monitor/icon_warning_normal.png",
      misreportLoading: false,
    };
  },
  computed: {
    pushStatusLabel() {
      return PUSH_STATUS_MAP[this.item.pushStatus] || this.item.pushStatus || "";
    },
    syncStatusClass() {
      return this.item.syncStatus === "已同步" ? "sync-status" : "";
    },
  },
  methods: {
    onCardClick() {
      this.$emit("click", this.item);
    },
    onFalseAlarm() {
      if (this.misreportLoading) {
        return;
      }

      const aiAlarmInfoId = this.item.id ?? this.item.aiAlarmInfoId;
      if (!aiAlarmInfoId) {
        toast("告警信息不完整");
        return;
      }

      this.misreportLoading = true;
      misReport(aiAlarmInfoId)
        .then((res) => {
          toast(res.data || "操作成功");
          this.$emit("false-alarm", this.item);
        })
        .finally(() => {
          this.misreportLoading = false;
        });
    },
  },
};
</script>

<style scoped lang="scss">
.warning-card {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 28rpx 24rpx 24rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.04);
}

.card-header {
  margin-bottom: 20rpx;
}

.header-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  margin-bottom: 8rpx;
}

.device-name {
  flex: 1;
  min-width: 0;
  font-size: 32rpx;
  font-weight: 600;
  color: #222222;
  line-height: 44rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.device-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 24rpx;
}

.meta-text {
  font-size: 24rpx;
  color: #999999;
  line-height: 34rpx;
}

.status-tag {
  flex-shrink: 0;
  padding: 4rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  font-weight: 500;
  line-height: 32rpx;

  &.success,
  &.推送成功 {
    background-color: #e8f8ef;
    color: #2db55d;
  }

  &.not-pushed,
  &.未推送 {
    background-color: #fff4e8;
    color: #f5a623;
  }

  &.failed,
  &.推送失败 {
    background-color: #ffeded;
    color: #f44336;
  }
}

.card-divider {
  height: 1rpx;
  background-color: #f0f2f5;
  margin-bottom: 20rpx;
}

.card-body {
  display: flex;
  align-items: flex-start;
  gap: 20rpx;
}

.warning-thumbnail {
  width: 200rpx;
  height: 150rpx;
  border-radius: 8rpx;
  background-color: #f5f7f9;
  flex-shrink: 0;
}

.body-right {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 150rpx;
}

.detail-list {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.detail-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.detail-label {
  flex-shrink: 0;
  font-size: 24rpx;
  color: #999999;
  line-height: 34rpx;
}

.detail-value {
  flex: 1;
  font-size: 24rpx;
  color: #222222;
  line-height: 34rpx;
  text-align: right;
  word-break: break-all;

  &.alarm-type {
    color: #f44336;
    font-weight: 500;
  }

  &.sync-status {
    color: #2db55d;
    font-weight: 500;
  }
}

.card-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 12rpx;
}

.false-alarm-btn {
  height: 48rpx;
  padding: 0 24rpx;
  border-radius: 24rpx;
  background-color: #edf2ff;
  color: #4c72f7;
  font-size: 24rpx;
  line-height: 48rpx;
  text-align: center;

  &.disabled {
    opacity: 0.6;
  }
}
</style>
