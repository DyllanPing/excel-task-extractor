<!--
 * @Author: yangyanjun
 * @Date: 2024-08-13 11:33:14
 * @LastEditors: Please set LastEditors
 * @LastEditTime: 2024-09-12 14:57:34
 * @FilePath: \video-business-web\src\views\admin\device\index.vue
 * @Description: 视频设备（编排层：组织树 / 列表 / 宫格播放）
-->
<template>
  <div class="device">
    <device-tree @node-click="onTreeNodeClick" />

    <div class="device-main">
      <div class="device-main__header">
        <monitor-header
          ref="monitorHeader"
          :deviceInfo="deviceInfo"
          :supportMulti="isSupportMulti"
          :viewMode="viewMode"
          :pollDevices="playDevices"
          :ensurePollDevices="ensurePollDevices"
          @selectGridMode="onSelectGridMode"
          @selectViewMode="onSelectViewMode"
        />
      </div>
      <div class="device-main__content">
        <!-- v-show 保留列表状态，切回列表时不丢筛选条件 -->
        <div
          v-show="viewMode === 'list'"
          class="body"
        >
          <device-list
            ref="deviceList"
            :region-user-ids="regionUserIds"
            @play="onRowPlay"
            @push="onDevicePush"
            @device-info="onShowDeviceInfo"
            @algorithm="onShowAlgorithmConfig"
            @list-loaded="onListLoaded"
          />
        </div>
        <device-player
          v-if="viewMode === 'grid'"
          :gridMode="gridMode"
          :playDevices="playDevices"
          :playLoading="playLoading"
          :playInfo="playInfo"
          :playType="playType"
          :isEditPermission="isEditPermission"
          :deviceInfo="deviceInfo"
          :curDeviceId="curDeviceId"
          :playBackList="playBackList"
          :playBackInfo="playBackInfo"
          :deviceDetail="deviceDetail"
          :userId="playInfo.userId"
          :staticFact="STATIC_FACT"
          @selectPlayType="onSelectPlayType"
          @playByIndex="onPlayByIndex"
          @device-detail="onDeviceDetail"
        />
      </div>
    </div>

    <push-meituan
      ref="PushMeituan"
      @meituanBind="refreshDeviceList"
      @meituanUnbind="refreshDeviceList"
    />
    <push-taobao
      ref="PushTaobao"
      @taobaoBind="refreshDeviceList"
      @taobaoUnbind="refreshDeviceList"
    />
    <push-market
      ref="PushMarket"
      @marketBind="refreshDeviceList"
      @marketUnbind="refreshDeviceList"
    />
    <monitor-device-info
      ref="deviceInfo"
      :video-id="activeDeviceId"
      :editable="true"
      :show-trigger="false"
      @rename="onDeviceRename"
    />
    <algorithm-config-drawer ref="algorithmConfig" />
  </div>
</template>

<script>
import { getDeviceListAPI } from "@/api/admin/device";
import { getScreenConfig, getPlayBackList, decryptRecordUrl } from "@/api/user/monitor";
import { formatTime } from "@/utils/common";
import PushMeituan from "./components/comp-push-meituan/index.vue";
import PushMarket from "./components/comp-push-market/index.vue";
import PushTaobao from "./components/comp-push-taobao/index.vue";
import DeviceTree from "./components/device-tree/index.vue";
import DeviceList from "./components/device-list/index.vue";
import DevicePlayer from "./components/device-player/index.vue";
import MonitorHeader from "@/views/user/monitor/components/monitor-header";
import MonitorDeviceInfo from "@/views/user/monitor/components/monitor-device-info/index.vue";
import AlgorithmConfigDrawer from "@/views/user/monitor/components/monitor-fact/AlgorithmConfigDrawer.vue";

export default {
  name: "AdminDevice",
  components: {
    PushMeituan,
    PushMarket,
    PushTaobao,
    DeviceTree,
    DeviceList,
    DevicePlayer,
    MonitorHeader,
    MonitorDeviceInfo,
    AlgorithmConfigDrawer,
  },
  data() {
    return {
      regionUserIds: {
        regionId: "",
        userId: "",
      },
      // 与列表同步的查询条件，供宫格拉全量设备
      searchForm: {},
      listTotal: 0,
      viewMode: "list",
      gridMode: 4,
      playType: "fact",
      isSupportMulti: true,
      playDevices: [],
      playLoading: false,
      playRequestId: 0,
      singleIndex: 0,
      playBackList: [],
      playBackInfo: {},
      playInfo: {
        name: "",
        id: "",
        url: "",
        index: 0,
        newStartTime: 0,
      },
      deviceInfo: {
        name: "",
        multiName: "视频监控",
        online: false,
        offlineTime: "",
        isSingle: false,
      },
      curDeviceId: "",
      curIndex: 0,
      playInfoTimer: null,
      deviceDetail: null,
      screenConfig: null,
      pendingPlayId: "",
      activeDeviceId: "",
    };
  },
  computed: {
    isEditPermission() {
      return true;
    },
  },
  beforeCreate() {
    this.STATIC_FACT = "fact";
  },
  created() {
    this.$eventBus.$on("user::monitor::progressBarUpdataPlayInfo", this.updataPlayInfo);
    this.loadScreenConfig();
  },
  destroyed() {
    this.$eventBus.$off("user::monitor::progressBarUpdataPlayInfo", this.updataPlayInfo);
    if (this.playInfoTimer) {
      clearTimeout(this.playInfoTimer);
    }
  },
  methods: {
    onTreeNodeClick(regionUserIds) {
      this.regionUserIds = { ...regionUserIds };
      this.$nextTick(() => {
        const list = this.$refs.deviceList;
        if (!list) return;
        // 刷新后 list-loaded 会在宫格模式下继续拉播放设备
        list.refresh({ resetPage: true });
      });
    },
    onListLoaded({ total, searchForm }) {
      this.listTotal = total;
      this.searchForm = searchForm || {};
      if (this.viewMode === "grid") {
        this.fetchPlayDevices();
      }
    },
    refreshDeviceList() {
      const list = this.$refs.deviceList;
      if (list) {
        list.refresh();
      }
    },
    getListQueryContext() {
      const list = this.$refs.deviceList;
      if (list && typeof list.getQueryContext === "function") {
        return list.getQueryContext();
      }
      return {
        regionUserIds: this.regionUserIds,
        searchForm: this.searchForm,
        total: this.listTotal,
      };
    },
    /**
     * 宫格播放的设备来自当前组织与搜索条件下的列表接口，不受表格分页限制
     */
    fetchPlayDevices() {
      const requestId = ++this.playRequestId;
      this.playLoading = true;
      const ctx = this.getListQueryContext();
      const base = {
        ...ctx.regionUserIds,
        ...ctx.searchForm,
      };
      const pageSize = ctx.total > 0 ? ctx.total : 200;
      return getDeviceListAPI({
        ...base,
        pageNum: 1,
        pageSize,
      })
        .then((res) => {
          if (requestId !== this.playRequestId) return null;
          const records = (res.data && res.data.records) || [];
          const total = (res.data && res.data.total) || records.length;
          if (total > records.length) {
            return getDeviceListAPI({
              ...base,
              pageNum: 1,
              pageSize: total,
            });
          }
          this.applyPlayDevices(records);
          return null;
        })
        .then((res) => {
          if (!res || requestId !== this.playRequestId) return;
          this.applyPlayDevices((res.data && res.data.records) || []);
        })
        .finally(() => {
          if (requestId !== this.playRequestId) return;
          this.playLoading = false;
          if (this.viewMode !== "grid") return;
          if (this.gridMode === 1) {
            this.playCurrentSingle();
            return;
          }
          this.syncHeaderPoll();
        });
    },
    applyPlayDevices(records) {
      this.playDevices = (records || [])
        .filter((item) => item && item.id != null && item.id !== "")
        .map((item) => ({
          id: item.id,
          name: item.name || item.deviceId || "",
          online: item.online,
          deviceId: item.deviceId || "",
          channelId: item.channelId || "",
          keepAliveTime: item.keepAliveTime || item.offlineTime || "",
          userId: item.userId || "",
        }));
      const pendingId = this.pendingPlayId;
      this.pendingPlayId = "";
      if (pendingId) {
        const index = this.playDevices.findIndex((item) => String(item.id) === String(pendingId));
        this.singleIndex = index > -1 ? index : 0;
        return;
      }
      this.singleIndex = 0;
    },
    ensurePollDevices() {
      if (this.playDevices.length) return Promise.resolve();
      return this.fetchPlayDevices();
    },
    onSelectViewMode(mode) {
      if (this.viewMode === mode) return;
      this.viewMode = mode;
      if (mode !== "grid") {
        this.playType = this.STATIC_FACT;
        this.isSupportMulti = true;
        return;
      }
      this.fetchPlayDevices();
    },
    onSelectGridMode(value) {
      this.gridMode = value;
      this.deviceInfo.isSingle = value === 1;
      if (this.viewMode !== "grid" || this.playLoading) return;
      if (value === 1) {
        if (!this.playDevices.length) {
          this.fetchPlayDevices();
          return;
        }
        this.playCurrentSingle();
        return;
      }
      this.syncHeaderPoll();
    },
    loadScreenConfig() {
      getScreenConfig()
        .then((res) => {
          const config = res.data;
          if (!config) return;
          this.screenConfig = config;
          const count = Number(config.videoGridCount == null ? 4 : config.videoGridCount);
          if (count === 1 || count === 4 || count === 9) {
            this.gridMode = count;
          }
          this.deviceInfo.isSingle = this.gridMode === 1;
          this.syncHeaderScreenConfig(this.gridMode);
        })
        .catch(() => {});
    },
    syncHeaderScreenConfig(grid) {
      const pollingEnabled = this.screenConfig ? this.screenConfig.pollingEnabled : 0;
      this.$nextTick(() => {
        const header = this.$refs.monitorHeader;
        if (!header) return;
        header.activeMode = grid;
        header.pollSwitch = Number(pollingEnabled) === 1 && grid !== 1;
      });
    },
    syncHeaderPoll() {
      this.$nextTick(() => {
        const header = this.$refs.monitorHeader;
        const enabled = !!(header && header.pollSwitch && this.gridMode !== 1 && this.viewMode === "grid");
        this.$eventBus.$emit("user::monitor::header::pollSwitchChange", enabled);
      });
    },
    playCurrentSingle() {
      if (!this.playDevices.length) return;
      const pendingId = this.pendingPlayId;
      if (pendingId) {
        this.pendingPlayId = "";
        const pendingIndex = this.playDevices.findIndex((item) => String(item.id) === String(pendingId));
        this.singleIndex = pendingIndex > -1 ? pendingIndex : 0;
      }
      const item = this.playDevices[this.singleIndex] || this.playDevices[0];
      if (!item) return;
      const index = this.playDevices.indexOf(item);
      this.singleIndex = index > -1 ? index : 0;
      this.setSinglePlayInfo(item, this.singleIndex);
    },
    getPlayBackList(curId, curIndex) {
      const today = new Date();
      const todayDate = formatTime(today, "yyyy-MM-dd");
      const data = {
        dateDay: todayDate,
        id: curId,
        pageNum: 1,
        pageSize: 1000,
      };
      getPlayBackList(data).then((res) => {
        if (!res.data) {
          this.playBackList = [];
        } else {
          this.playBackList = res.data.list.map((item) => {
            return {
              deviceId: curId,
              id: item.id,
              name: item.name.split(".").slice(0, -1).join("."),
              url: decryptRecordUrl(item.recordUrl),
              startTime: item.startTime,
              endTime: item.endTime,
              duration: this.getPlayDuration(item),
              index: curIndex,
              isHistory: true,
            };
          });
        }
        this.$eventBus.$emit("user::monitor::updatePlayBackList", {
          list: this.playBackList,
          date: todayDate,
        });
        const total = res.data && res.data.total;
        this.playBackInfo = {
          deviceId: curId,
          date: todayDate,
          total: total || 0,
          currentId: "",
        };
      });
    },
    updataPlayInfo(playInfo) {
      if (this.playInfoTimer) {
        clearTimeout(this.playInfoTimer);
      }
      this.playInfoTimer = setTimeout(() => {
        if (!playInfo.isHistory) return;
        this.playInfo = {
          id: "",
          name: "",
          url: "",
          index: this.curIndex,
          newStartTime: 0,
          ...playInfo,
        };
        this.playInfoTimer = null;
      }, 50);
    },
    getPlayDuration(item) {
      const startTime = new Date(item.startTime);
      const endTime = new Date(item.endTime);
      return (endTime.getTime() - startTime.getTime()) / 1000;
    },
    setSinglePlayInfo(item, index) {
      this.curDeviceId = item.id != null ? String(item.id) : "";
      if (this.playType === this.STATIC_FACT) {
        this.setPlayFactInfo(item, index);
      } else {
        this.setDefaultPlayBackInfo(item, index);
        this.$eventBus.$emit("user::monitor::videoTypeChange", "cloud");
        this.getPlayBackList(item.id, index);
      }
      this.setDeviceInfo(item);
    },
    setPlayFactInfo(item, index) {
      this.curIndex = index;
      this.playInfo = {
        id: item.id,
        name: item.name,
        index: index,
        deviceId: item.id,
        online: item.online,
        userId: item.userId || "",
      };
    },
    setDefaultPlayBackInfo(item, index) {
      this.curIndex = index;
      this.playInfo = {
        id: "",
        name: "",
        url: "",
        index: index,
        newStartTime: 0,
        deviceId: item.id,
        isHistory: true,
        userId: item.userId || "",
      };
    },
    setDeviceInfo(item) {
      this.deviceInfo.name = item.name;
      this.deviceInfo.online = item.online;
      this.deviceInfo.offlineTime = item.keepAliveTime || "";
      this.deviceInfo.isSingle = this.gridMode === 1;
    },
    onDeviceDetail(detail) {
      this.deviceDetail = detail;
    },
    onSelectPlayType(type) {
      this.playType = type;
      this.isSupportMulti = type === this.STATIC_FACT;
      if (!this.playDevices.length) return;
      const current = this.playDevices[this.playInfo.index] || this.playDevices[this.singleIndex];
      if (!current) return;
      const index = this.playDevices.findIndex((item) => String(item.id) === String(current.id));
      this.setSinglePlayInfo(current, index > -1 ? index : 0);
    },
    onPlayByIndex(index) {
      if (!this.playDevices.length) return;
      if (index < 0) {
        index = this.playDevices.length - 1;
      }
      const curIndex = index < this.playDevices.length ? index : index - this.playDevices.length;
      this.singleIndex = curIndex;
      this.setSinglePlayInfo(this.playDevices[curIndex], curIndex);
    },
    updateDeviceName(name, id) {
      this.deviceInfo.name = name;
      this.playDevices.forEach((item) => {
        if (String(item.id) === String(id)) {
          item.name = name;
        }
      });
      const list = this.$refs.deviceList;
      if (list) {
        list.updateDeviceName(name, id);
      }
    },
    onRowPlay(row) {
      if (!row || row.id == null || row.id === "") {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.pendingPlayId = row.id;
      this.playType = this.STATIC_FACT;
      this.isSupportMulti = true;
      const wasSingleGrid = this.viewMode === "grid" && this.gridMode === 1 && !this.playLoading;
      const header = this.$refs.monitorHeader;
      if (header) {
        header.onModeChange(1);
      } else {
        this.viewMode = "grid";
        this.gridMode = 1;
        this.deviceInfo.isSingle = true;
        this.fetchPlayDevices();
        return;
      }
      if (!wasSingleGrid) return;
      const exists = this.playDevices.some((item) => String(item.id) === String(row.id));
      if (exists) {
        this.playCurrentSingle();
      } else {
        this.fetchPlayDevices();
      }
    },
    onShowDeviceInfo(row) {
      if (!row || row.id == null || row.id === "") {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.activeDeviceId = row.id;
      this.$nextTick(() => {
        if (this.$refs.deviceInfo) {
          this.$refs.deviceInfo.onOpen();
        }
      });
    },
    onShowAlgorithmConfig(row) {
      const deviceId = row.id;
      if (!deviceId) {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.$refs.algorithmConfig.open({
        name: row.name || "",
        deviceId,
      });
    },
    onDeviceRename(name, id) {
      this.updateDeviceName(name, id);
    },
    onDevicePush(row, channel) {
      if (channel === "meituan") {
        this.$refs.PushMeituan.open(row);
      }
      if (channel === "taobao") {
        this.$refs.PushTaobao.open(row);
      }
      if (channel === "market") {
        if (!row.pushMclz) {
          this.$message.warning("该设备不支持推送市监局");
          return;
        }
        const marketMode = row.mclzPushStatus == 1 ? "detail" : "push";
        this.$refs.PushMarket.open(row, marketMode);
      }
    },
  },
};
</script>

<style scoped lang="scss">
.device {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: stretch;
 
  .device-main {
    flex: 1;
    min-width: 0;
    height: 100%;
    display: flex;
    flex-direction: column;
    background: #ffffff;
    border-radius: 8px;
    box-shadow: 0 1px 3px 0 #3d71e81a;
    padding: 0 24px 16px;
    margin-left: 16px;
    &__header {
      flex: 0 0 56px;
      display: flex;
      align-items: center;
      min-height: 56px;
    }
    &__content {
      flex: 1;
      min-height: 0;
      display: flex;
      width: 100%;
      .body {
        width: 100%;
        height: 100%;
        display: flex;
        min-width: 0;
        min-height: 0;
      }
    }
  }
}
</style>
