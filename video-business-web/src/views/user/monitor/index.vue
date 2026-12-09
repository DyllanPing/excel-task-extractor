<template>
  <!--视频监控-->
  <div class="monitor">
    <!--暂无设备-->
    <vbw-box
      v-if="!isExistDevice"
      class="monitor-empty"
    >
      <vbw-empty :label="'暂无视频设备'" />
    </vbw-box>
    <template v-else>
      <!--组织树-->
      <vbw-box class="monitor-aside">
        <div class="monitor-aside__title">设备列表</div>
        <monitor-tree
          ref="monitorTree"
          :device-tree="deviceTree"
          @node-click="onNodeClick"
        />
      </vbw-box>
      <!--主体内容-->
      <div class="monitor-container">
      <!---头部区域--->
      <div class="monitor-container__header">
        <monitor-header
          ref='monitorHeader'
          :deviceInfo="deviceInfo"
          :supportMulti="isSupportMulti"
          :viewMode="viewMode"
          @selectGridMode="onSelectGridMode"
          @selectViewMode="onSelectViewMode"
        />
      </div>
      <!---内容区域--->
      <div class="monitor-container__content">
        <!---列表区域，尺寸与宫格主体一致--->
        <div
          v-if="viewMode === 'list'"
          class="body"
        >
          <monitor-list
            :device-tree="deviceTree"
            @play="onListPlay"
            @rename="onListRename"
          />
        </div>
        <!---单宫格主体区域--->
        <div
          v-else-if="gridMode === 1"
          class="body body--single"
        >
          <!---左侧实况区域--->
          <div class="body-fact">
            <monitor-fact
              @selectPlayType="onSelectPlayType"
              :playInfo="playInfo"
              :playType="playType"
              :isEditPermission="isEditPermission"
              :device-name="deviceInfo.name"
              :device-online="deviceInfo.online"
              :offline-time="deviceInfo.offlineTime || ''"
              @playByIndex="onPlayByIndex"
              @device-detail="onDeviceDetail"
            />
          </div>
          <!---右侧实况操作区域-->
          <div
            class="body-operation"
            :class="{ 'is-wide': playType !== STATIC_FACT }"
          >
            <monitor-operation
              v-if="playType === STATIC_FACT"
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
        <!---多宫格主体区域--->
        <div
          v-else
          class="body"
        >
          <monitor-multiplayer 
          :gridMode="gridMode"
          :totalPlayFacts="monitorList"
          :currentGroupId="monitorList[0]?.parentId"
          />
        </div>
      </div>
      </div>
    </template>
  </div>
</template>

<script>
import MonitorHeader from "@/views/user/monitor/components/monitor-header";
import MonitorOperation from "@/views/user/monitor/components/monitor-operation";
import MonitorFact from "@/views/user/monitor/components/monitor-fact";
import MonitorVideolist from "@/views/user/monitor/components/monitor-videolist";
import MonitorMultiplayer from "@/views/user/monitor/components/monitor-multiplayer";
import MonitorTree from "@/views/user/monitor/components/monitor-tree/index.vue";
import MonitorList from "@/views/user/monitor/components/monitor-list/index.vue";
import { getPlayBackList, decryptRecordUrl, getDeviceTree, getScreenConfig } from "@/api/user/monitor";
import { formatTime } from "@/utils/common";
import { mapMutations } from 'vuex'
export default {
  name: "UserMonitor",
  components: {
    MonitorHeader,
    MonitorOperation,
    MonitorFact,
    MonitorVideolist,
    MonitorMultiplayer,
    MonitorTree,
    MonitorList,
  },
  data() {
    return {
      //播放类型 fact:实况 back:回放
      playType: this.STATIC_FACT,
      //是否支持多宫格
      isSupportMulti: true,
      //宫格模式 1:单宫格 4/9:多宫格
      gridMode: 1,
      // 内容视图 grid:宫格 list:列表
      viewMode: "grid",
      //监控列表
      monitorList: [],
      //回放列表
      playBackList: [],
      //回放信息
      playBackInfo: {},
      //播放信息
      playInfo: { ...this.STATIC_VIDEO },
      //设备信息
      deviceInfo: { ...this.STATIC_DEVICE },
      //当前设备id
      curDeviceId: "",
      // 设备树
      deviceTree: [],
      // 选择设备信息
      currentVideoInfo: {},
      // 当前选择分组信息
      currentGroupInfo: {},
      // 当前播放的设备索引
      curIndex: 0,
      // 防抖
      playInfoTimer: null,
      // 屏幕布局配置（与设备树一起返回后再渲染播放区）
      screenConfig: null,
      // 当前设备详情，供回放列表复用，避免再次请求 getDeviceInfo
      deviceDetail: null,
    };
  },
  computed: {
    // 当前账号下是否存在设备
    isExistDevice() {
      return this.deviceTree.some((item) => item.deviceCount);
    },
    // 当前分组是否拥有编辑权限
    isEditPermission() {
      return this.currentGroupInfo.permissionLevel !== 2;
    },
  },
  beforeCreate() {
    //初始化STATIC_VIDEO对象
    this.STATIC_VIDEO = {
      name: "",
      id: "",
      url: "",
      index: 0,
      newStartTime: 0,
    };
    //初始化STATIC_DEVICE对象
    this.STATIC_DEVICE = {
      name: "",
      multiName: "视频监控",
      online: false,
      offlineTime: "",
      isSingle: true, //单个设备
    };
    this.STATIC_FACT = "fact";
  },
  created() {
    this.$eventBus.$on("user::monitor::progressBarUpdataPlayInfo", this.updataPlayInfo);
  },
  destroyed(){
    this.$eventBus.$off("user::monitor::progressBarUpdataPlayInfo")
  },
  mounted() {
    this.initMonitor();
  },
  methods: {
    ...mapMutations( ["SET_ALLUSERMONITORS"]),
    /**
     * 设备树和屏幕布局都返回后，再决定宫格并开始播放，避免先单宫格取流再被布局打断
     */
    initMonitor() {
      const settle = (request) => request.then(
        (value) => ({ ok: true, value }),
        (reason) => ({ ok: false, reason })
      );
      Promise.all([settle(getDeviceTree()), settle(getScreenConfig())]).then(([treeResult, screenResult]) => {
        if (screenResult.ok) {
          this.screenConfig = screenResult.value.data;
        }
        if (!treeResult.ok) return;

        this.deviceTree = treeResult.value.data || [];
        if (!this.isExistDevice) return;

        this.currentGroupInfo = this.deviceTree.find((item) => item.deviceCount);
        this.monitorList = this.currentGroupInfo.children || [];

        const allUserMonitor = [];
        this.deviceTree.forEach((element) => {
          if (element.deviceCount) {
            allUserMonitor.push(...element.children);
          }
        });
        const seen = new Set();
        const uniqueList = allUserMonitor.filter((item) => {
          if (seen.has(item.channelId)) return false;
          seen.add(item.channelId);
          return true;
        });
        this.SET_ALLUSERMONITORS(uniqueList);

        const grid = this.resolveGridMode(this.screenConfig);
        this.gridMode = grid;
        this.deviceInfo.isSingle = grid === 1;
        if (this.monitorList.length) {
          this.setSinglePlayInfo(this.monitorList[0], 0);
        }
        this.syncHeaderScreenConfig(grid);
      });
    },
    /**
     * 没有布局配置时保持单宫格；有配置但未写宫格数时沿用原来的 4 宫格
     */
    resolveGridMode(config) {
      if (!config) return 1;
      const count = Number(config.videoGridCount == null ? 4 : config.videoGridCount);
      return count > 0 ? count : 4;
    },
    /**
     * 同步头部宫格和轮巡，只下发一次
     */
    syncHeaderScreenConfig(grid) {
      const pollingEnabled = this.screenConfig ? this.screenConfig.pollingEnabled : 0;
      this.$nextTick(() => {
        const header = this.$refs.monitorHeader;
        if (!header) return;
        header.activeMode = grid;
        const enablePoll = pollingEnabled === 1 && grid !== 1;
        header.pollSwitch = enablePoll;
        if (enablePoll) {
          this.$nextTick(() => {
            this.$eventBus.$emit("user::monitor::header::pollSwitchChange", true);
          });
        }
      });
    },
    /**
     * 记录当前设备详情，回放侧直接复用
     */
    onDeviceDetail(detail) {
      this.deviceDetail = detail;
    },
    /**
     * 获取设备回看列表
     * @param curId
     * @param curIndex
     */
    getPlayBackList(curId, curIndex) {
      const today = new Date();
      let todayDate = formatTime(today, "yyyy-MM-dd");
      let data = {
        dateDay: todayDate,
        id: curId,
        pageNum: 1,
        pageSize: 1000,
      };
      getPlayBackList(data).then((res) => {
        //回放列表
        if (!res.data) {
          this.playBackList = [];
        } else {
          this.playBackList = res.data.list.map((item) => {
            return {
              deviceId: curId,
              id: item.id,
              //从最后一个点号处分割，并去掉最后一个分割的后缀名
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
        // 更新回放列表 给 progress-bar 组件使用
        this.$eventBus.$emit("user::monitor::updatePlayBackList", {
          list: this.playBackList,
          date: todayDate,
        });

        let total = res.data?.total;
        //设置回放信息
        this.playBackInfo = {
          deviceId: curId,
          date: todayDate,
          total: total || 0,
          currentId: "",
        };
      });
    },
    /**
     * 更新播放信息
     * @param playInfo
     */
    updataPlayInfo(playInfo) {
      if ( this.playInfoTimer) {
        clearTimeout( this.playInfoTimer);
      }
      // 进度条拖动侧已有防抖；此处短延迟合并同帧重复更新，保证带 newStartTime 的 seek 尽快生效
      this.playInfoTimer = setTimeout(()=>{
        if (!playInfo.isHistory) return;
        this.playInfo = {
          ...this.STATIC_VIDEO,
          ...playInfo,
          index: this.curIndex,
        };
        this.playInfoTimer = null; // 标记已结束
      }, 50)
    },
    /**
     * 获取播放时长
     * @param item
     * @returns {number}
     */
    getPlayDuration(item) {
      let startTime = new Date(item.startTime);
      let endTime = new Date(item.endTime);
      let duration = (endTime.getTime() - startTime.getTime()) / 1000;
      return duration;
    },
    /**
     * 回放列表点击播放
     * @param item
     */
    selectPlayback(item) {
      this.playInfo = {
        ...item,
        index: this.curIndex,
      };
    },
    /**
     * 播放单个设备的实况
     * @param item
     * @param index
     */
    setSinglePlayInfo(item, index) {
      //设置当前设备id
      this.curDeviceId = item.id;
      //设置播放信息
      if (this.playType === this.STATIC_FACT) {
        //实况默认播放
        this.setPlayFactInfo(item, index);
      } else {
        
        //回放默认不播放
        this.setDefaultPlayBackInfo(item, index);
        // 补丁
        this.$eventBus.$emit("user::monitor::videoTypeChange", 'cloud');
        this.getPlayBackList(item.id, index);
      }
      //设置设备信息
      this.setDeviceInfo(item);
    },
    /**
     * 设置实况播放信息
     * @param item
     * @param index
     */
    setPlayFactInfo(item, index) {
      this.curIndex = index;
      this.playInfo = {
        id: item.id,
        name: item.name,
        index: index,
        deviceId: item.id,
        online: item.online,
      };
    },
    /**
     * 设置回放默认信息
     * @param item
     * @param index
     */
    setDefaultPlayBackInfo(item, index) {
      this.curIndex = index;
      this.playInfo = {
        ...this.STATIC_VIDEO,
        index: index,
        deviceId: item.id,
        isHistory: true,
      };
      console.log("setDefaultPlayBackInfo this.playInfo " ,  this.playInfo );
      
    },
    /**
     * 设置头部的设备信息
     * @param item
     */
    setDeviceInfo(item) {
      this.deviceInfo.name = item.name;
      this.deviceInfo.online = item.online;
      this.deviceInfo.offlineTime = item.keepAliveTime;
    },
    /**
     * 选择播放类型
     * @param type
     */
    onSelectPlayType(type) {
      this.playType = type;
      //回放-多宫格模式不支持
      this.isSupportMulti = type === this.STATIC_FACT;
      if (this.monitorList.length > 0) {
        let item = this.monitorList[this.playInfo.index];
        this.setSinglePlayInfo(item, this.playInfo.index);
      }
    },
    /**
     * 切换监控设备
     * @param index
     */
    onPlayByIndex(index) {
      if (index < 0) {
        index = this.monitorList.length - 1;
      }
      let curIndex = index < this.monitorList.length ? index : index - this.monitorList.length;
      this.setSinglePlayInfo(this.monitorList[curIndex], curIndex);
    },
    /**
     * 选择宫格模式
     * @param value
     */
    onSelectGridMode(value) {
      this.gridMode = value;
      if (value === 1) {
        //单宫格
        this.deviceInfo.isSingle = true;
      } else {
        //多宫格
        this.deviceInfo.isSingle = false;
      }
    },
    /**
     * 切换列表 / 宫格视图
     * @param mode
     */
    onSelectViewMode(mode) {
      this.viewMode = mode;
    },
    /**
     * 列表中定位到指定设备
     * @param device
     */
    prepareListDevice(device) {
      const group = this.deviceTree.find((item) => item.id === device.parentId);
      if (group) {
        this.currentGroupInfo = group;
        this.monitorList = group.children || [];
      }
      const index = this.monitorList.findIndex((item) => item.id === device.id);
      this.setSinglePlayInfo(device, index > -1 ? index : 0);
    },
    /**
     * 列表点击播放，切回单宫格实况
     * @param device
     */
    onListPlay(device) {
      this.viewMode = "grid";
      this.playType = this.STATIC_FACT;
      this.isSupportMulti = true;
      const header = this.$refs.monitorHeader;
      if (header) {
        header.onModeChange(1);
      } else {
        this.onSelectGridMode(1);
      }
      this.prepareListDevice(device);
    },
    /**
     * 更新设备名称
     */
    updateDeviceName(name, id) {
      this.deviceInfo.name = name;
      for (let i = 0; i < this.monitorList.length; i++) {
        if (this.monitorList[i].id === id) {
          this.monitorList[i].name = name;
          break;
        }
      }
    },
    /**
     * 列表中修改设备名称后，仅同步当前正在展示的设备
     */
    onListRename(name, id) {
      if (String(this.curDeviceId) === String(id)) {
        this.deviceInfo.name = name;
      }
      for (let i = 0; i < this.monitorList.length; i++) {
        if (String(this.monitorList[i].id) === String(id)) {
          this.monitorList[i].name = name;
          break;
        }
      }
    },
    /**
     * 节点点击事件
     * @param data 节点数据
     */
    onNodeClick(data) {
      //  原支持 6 布局，26/1/7 修改为支持 4，6，9 布局
      if (data.type === "group" && this.gridMode !== 1) {
        // 赋值设备列表
        this.monitorList = data.children;
        this.$refs.monitorHeader.changeNode();
      } else if (data.type === "device" && this.gridMode === 1) {
        // 赋值当前选中分组信息
        this.currentGroupInfo = this.deviceTree.find((item) => item.id === data.parentId);
        // 赋值设备列表
        this.monitorList = this.currentGroupInfo.children;
        // 设置播放信息
        this.setSinglePlayInfo(data, this.monitorList.map((item) => item.id).indexOf(data.id));
      }
    },
  },
};
</script>

<style scoped lang="scss">
.monitor {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: stretch;
  gap: 16px;
  &-empty {
    width: 100%;
    height: 100%;
  }
  &-aside {
    flex: 0 0 280px;
    width: 280px !important;
    height: 100%;
    overflow: hidden;
    ::v-deep .vbw-box-content {
      height: 100%;
      display: flex;
      flex-direction: column;
      box-sizing: border-box;
    }
    &__title {
      height: 24px;
      margin-bottom: 16px;
      font-family: PingFangSC-Medium;
      font-weight: 500;
      font-size: 16px;
      color: #262626;
      line-height: 24px;
    }
  }
  &-container {
    flex: 1;
    min-width: 0;
    height: 100%;
    display: flex;
    flex-direction: column;
    background: #ffffff;
    border-radius: 8px;
    box-shadow: 0 1px 3px 0 #3d71e81a;
    padding: 0 24px 16px;
    &__header {
      flex: 0 0 56px;
      display: flex;
      justify-content: space-between;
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
    }
  }
}
</style>
