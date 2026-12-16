<!--
 * @Description: 管理端设备页 - 宫格播放区（单宫格 / 多宫格 / 空态）
-->
<template>
  <div class="device-player">
    <div
      v-if="gridMode === 1 && playDevices.length"
      class="body body--single"
    >
      <div class="body-fact">
        <monitor-fact
          :playInfo="playInfo"
          :playType="playType"
          :isEditPermission="isEditPermission"
          :device-name="deviceInfo.name"
          :device-online="deviceInfo.online"
          :offline-time="deviceInfo.offlineTime || ''"
          :user-id="userId"
          @selectPlayType="$emit('selectPlayType', $event)"
          @playByIndex="$emit('playByIndex', $event)"
          @device-detail="$emit('device-detail', $event)"
        />
      </div>
      <div
        class="body-operation"
        :class="{ 'is-wide': playType !== staticFact }"
      >
        <monitor-operation
          v-if="playType === staticFact"
          :deviceId="curDeviceId"
          :isEditPermission="isEditPermission"
        />
        <monitor-videolist
          v-else
          :videoList="playBackList"
          :playBackInfo="playBackInfo"
          :isEditPermission="isEditPermission"
          :device-detail="deviceDetail"
        />
      </div>
    </div>
    <div
      v-else-if="playDevices.length"
      class="body"
    >
      <monitor-multiplayer
        :gridMode="gridMode"
        :totalPlayFacts="playDevices"
        :poll-from-given="true"
      />
    </div>
    <div
      v-else
      v-loading="playLoading"
      class="body"
    >
      <vbw-empty
        v-if="!playLoading"
        label="暂无视频设备"
      />
    </div>
  </div>
</template>

<script>
import MonitorOperation from "@/views/user/monitor/components/monitor-operation";
import MonitorFact from "@/views/user/monitor/components/monitor-fact";
import MonitorVideolist from "@/views/user/monitor/components/monitor-videolist";
import MonitorMultiplayer from "@/views/user/monitor/components/monitor-multiplayer";

export default {
  name: "AdminDevicePlayer",
  components: {
    MonitorOperation,
    MonitorFact,
    MonitorVideolist,
    MonitorMultiplayer,
  },
  props: {
    gridMode: {
      type: Number,
      default: 4,
    },
    playDevices: {
      type: Array,
      default: () => [],
    },
    playLoading: {
      type: Boolean,
      default: false,
    },
    playInfo: {
      type: Object,
      default: () => ({}),
    },
    playType: {
      type: String,
      default: "fact",
    },
    isEditPermission: {
      type: Boolean,
      default: true,
    },
    deviceInfo: {
      type: Object,
      default: () => ({}),
    },
    curDeviceId: {
      type: [String, Number],
      default: "",
    },
    playBackList: {
      type: Array,
      default: () => [],
    },
    playBackInfo: {
      type: Object,
      default: () => ({}),
    },
    deviceDetail: {
      type: Object,
      default: null,
    },
    /** 当前播放设备所属用户（来自设备列表），拉平台推送资源包用 */
    userId: {
      type: [String, Number],
      default: "",
    },
    staticFact: {
      type: String,
      default: "fact",
    },
  },
};
</script>

<style scoped lang="scss">
.device-player {
  width: 100%;
  height: 100%;
  min-width: 0;
  min-height: 0;
}
.body {
  width: 100%;
  height: 100%;
  display: flex;
  min-width: 0;
  min-height: 0;
  &--single {
    border: 1px solid #e5e6eb;
    border-radius: 8px;
    overflow: hidden;
    background: #ffffff;
  }
  &-fact {
    flex: 1;
    min-width: 0;
    height: 100%;
    background: #ffffff;
  }
  &-operation {
    width: 280px;
    flex-shrink: 0;
    height: 100%;
    border-left: 1px solid #f0f0f0;
    background: #ffffff;
    &.is-wide {
      width: 400px;
    }
  }
}
</style>
