<!--
 - @author pany
 - @time 2024/8/15
 - @description 视频监控-头部
-->
<template>
  <div class="monitor-header">
    <div class="monitor-header-left">
      <span class="monitor-mark" aria-hidden="true">
        <svg viewBox="0 0 16 16" fill="none">
          <rect width="16" height="16" rx="4" fill="#E8F1FF"></rect>
          <rect x="3" y="3.2" width="10" height="7.2" rx="1.2" stroke="#2d68f6" stroke-width="1.2"></rect>
          <path d="M6.2 12.4h3.6" stroke="#2d68f6" stroke-width="1.2" stroke-linecap="round"></path>
          <path d="M8 10.4v2" stroke="#2d68f6" stroke-width="1.2" stroke-linecap="round"></path>
        </svg>
      </span>
      <span class="monitor-title">视频监控</span>
    </div>
    <div
      v-if="!isCityAdmin"
      class="monitor-header-right"
    >
      <!-- 轮巡：仅宫格视图展示；关闭时不展示轮巡设置 -->
      <template v-if="supportMulti && viewMode === 'grid'">
        <div class="poll-tool">
          <span class="poll-tool__label">轮巡开关</span>
          <el-tooltip
            :disabled="!isSingleScreen"
            content="单画面播放时不支持轮巡"
            placement="top"
          >
            <span class="poll-tool__switch">
              <el-switch
                v-model="pollSwitch"
                :active-value="true"
                :inactive-value="false"
                :disabled="isSingleScreen"
                active-color="#2d68f6"
                inactive-color="#e5e6eb"
                @change="handlePollSwitch"
              ></el-switch>
            </span>
          </el-tooltip>
          <button
            v-if="pollSwitch"
            type="button"
            class="poll-setting-btn"
            @click="handlePollSetting"
          >
            轮巡设置
          </button>
        </div>
        <span class="header-divider"></span>
      </template>

      <!-- 宫格密度 -->
      <div
        v-if="supportMulti"
        class="mode-icons"
      >
        <button
          type="button"
          class="mode-icon"
          :class="{ 'is-active': activeMode === 1 }"
          title="单画面"
          @click="onModeChange(1)"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
            <rect x="3" y="4" width="18" height="16" rx="2"></rect>
          </svg>
        </button>
        <button
          type="button"
          class="mode-icon"
          :class="{ 'is-active': activeMode === 4 }"
          title="四画面"
          @click="onModeChange(4)"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
            <rect x="3" y="4" width="8" height="7" rx="1"></rect>
            <rect x="13" y="4" width="8" height="7" rx="1"></rect>
            <rect x="3" y="13" width="8" height="7" rx="1"></rect>
            <rect x="13" y="13" width="8" height="7" rx="1"></rect>
          </svg>
        </button>
        <button
          type="button"
          class="mode-icon"
          :class="{ 'is-active': activeMode === 9 }"
          title="九画面"
          @click="onModeChange(9)"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
            <rect x="3" y="3" width="5" height="5" rx="1"></rect>
            <rect x="9.5" y="3" width="5" height="5" rx="1"></rect>
            <rect x="16" y="3" width="5" height="5" rx="1"></rect>
            <rect x="3" y="9.5" width="5" height="5" rx="1"></rect>
            <rect x="9.5" y="9.5" width="5" height="5" rx="1"></rect>
            <rect x="16" y="9.5" width="5" height="5" rx="1"></rect>
            <rect x="3" y="16" width="5" height="5" rx="1"></rect>
            <rect x="9.5" y="16" width="5" height="5" rx="1"></rect>
            <rect x="16" y="16" width="5" height="5" rx="1"></rect>
          </svg>
        </button>
      </div>
      <span
        v-if="supportMulti"
        class="header-divider"
      ></span>

      <!-- 列表 / 宫格 -->
      <div class="view-segment">
        <button
          type="button"
          class="view-segment__item"
          :class="{ 'is-active': viewMode === 'list' }"
          @click="onViewModeChange('list')"
        >
          列表
        </button>
        <button
          type="button"
          class="view-segment__item"
          :class="{ 'is-active': viewMode === 'grid' }"
          @click="onViewModeChange('grid')"
        >
          宫格
        </button>
      </div>

      <el-button
        v-if="supportMulti"
        type="primary"
        class="save-btn"
        @click="handleSaveSetting"
      >
        保存配置
      </el-button>
    </div>

    <!-- 轮巡设置对话框 -->
    <vbw-dialog
      :visible="pollSettingVisible"
      title="轮巡设置"
      width="800px"
      @cancel="handleClosePollSetting"
      @confirm="handleConfirmPollSetting"
    >
      <div class="poll-setting">
        <el-select
          v-model="pollingTime"
          placeholder="请选择轮巡间隔"
          style="width: 100px !important"
        >
          <el-option
            label="30秒"
            :value="30"
          ></el-option>
          <el-option
            label="1分钟"
            :value="60"
          ></el-option>
          <el-option
            label="3分钟"
            :value="180"
          ></el-option>
          <el-option
            label="5分钟"
            :value="300"
          ></el-option>
        </el-select>
      </div>

      <el-table
        ref="multipleTable"
        :data="tableData"
        max-height="400px"
        :row-key="(row) => row.channelId"
        @selection-change="handleSelectionChange"
      >
        <el-table-column
          type="selection"
          width="55"
          reserve-selection
        ></el-table-column>
        <el-table-column
          prop="name"
          label="设备名称"
          min-width="180"
        ></el-table-column>
        <el-table-column
          prop="deviceId"
          label="设备编号"
          min-width="180"
        ></el-table-column>
        <el-table-column
          prop="channelId"
          label="通道编号"
          min-width="180"
        ></el-table-column>
        <el-table-column
          prop="online"
          label="设备状态"
          min-width="100"
        >
          <template slot-scope="scope">
            <span :class="scope.row.online == 1 ? 'status-online' : 'status-offline'">
              {{ scope.row.online == 1 ? '在线' : '离线'}}
            </span>
          </template>
        </el-table-column>
      </el-table>

      <vbw-pagination
        :total="page.total"
        :page-size.sync="page.pageSize"
        :page-num.sync="page.pageNum"
        @change="onPaginationChange"
        style="margin-top: 10px"
      />
    </vbw-dialog>
  </div>
</template>
<script>
import {
  getPollingList, postSavePollingList, postSaveScreenConfig
} from "@/api/user/monitor";
import { mapGetters } from 'vuex';

export default {
  name: "MonitorHeader",
  props: {
    deviceInfo: {
      type: Object,
      default: () => {
        return {
          name: "",
          multiName: "",
          online: false,
          offlineTime: "",
          isSingle: true, //单个设备
        };
      },
    },
    //是否支持多宫格
    supportMulti: {
      type: Boolean,
      default: true,
    },
    // 内容视图：grid 宫格 / list 列表
    viewMode: {
      type: String,
      default: "grid",
    },
    // 传入后，轮巡设备用这份列表；不传则沿用用户端全部监控
    pollDevices: {
      type: Array,
      default: null,
    },
    // 打开轮巡设置前补齐设备，例如管理端先按当前组织拉全量设备
    ensurePollDevices: {
      type: Function,
      default: null,
    },

  },
  computed: {
    ...mapGetters(["allUserMonitors", "isCityAccount"]),
    isCityAdmin() {
      return Number(this.isCityAccount) != 0;
    },
    pollDeviceList() {
      return Array.isArray(this.pollDevices) ? this.pollDevices : this.allUserMonitors;
    },
    // 是否单画面播放（单宫格）
    isSingleScreen() {
      return this.activeMode === 1;
    },
  },
  watch: {
    pollDeviceList() {
      this.page.total = this.pollDeviceList.length;
      if (this.pollSettingVisible) return;
      this.refreshPollPage();
    },
  },
  data() {
    return {
      //单宫格模式激活状态
      activeMode: 1,

      //是否开启轮巡
      pollSwitch: false,
      // 轮巡设置弹窗
      pollSettingVisible: false,
      // 轮巡间隔
      pollingTime: 30,
      // 分页相关
      page: {
        pageNum: 1,
        pageSize: 10,
        total: 32,
      },
      // 表格数据
      tableData: [],
      // 轮巡选中项
      selectedPollItems: [],
      // 分组id
      groupId: "",
    };
  },
  mounted(){
    this.refreshPollPage();
  },
  methods: {
    /**
     * 表格选择项变化
     */
    handleSelectionChange(selection) {
      this.selectedPollItems = selection;
    },

    /**
     * 切换多宫格模式
     * 
     * @param {*} modeValue 1单宫格 4宫格 9宫格
     */
    onModeChange(modeValue = 1) {
      if (this.viewMode !== "grid") {
        this.$emit("selectViewMode", "grid");
      }
      if(this.activeMode == modeValue) return // 防重复切换
      if(modeValue == 1){
        this.pollSwitch = false;
        this.$eventBus.$emit("user::monitor::header::pollSwitchChange", false)
      }
      this.activeMode = modeValue
      this.$emit("selectGridMode", modeValue);
    },
    /**
     * 切换列表 / 宫格视图
     * @param mode list | grid
     */
    onViewModeChange(mode) {
      if (this.viewMode === mode) return;
      // 列表态不展示轮巡：切走时关闭，避免后台仍在轮巡
      if (mode === "list" && this.pollSwitch) {
        this.pollSwitch = false;
        this.$eventBus.$emit("user::monitor::header::pollSwitchChange", false);
      }
      this.$emit("selectViewMode", mode);
    },
    /**
     * 轮巡开关切换
     */
    handlePollSwitch() {
      // 通知总线 轮巡开关切换
      this.$eventBus.$emit("user::monitor::header::pollSwitchChange", this.pollSwitch);
    },
     /**
     * 节点切换
     */
    changeNode(){
      this.pollSwitch = false;
      this.$eventBus.$emit("user::monitor::header::pollSwitchChange", false)
    },
    /**
     * 轮巡设置
     */
    async handlePollSetting() {
      if (typeof this.ensurePollDevices === "function") {
        try {
          await this.ensurePollDevices();
        } catch (err) {
          this.$message.error("获取轮巡设置失败");
          return;
        }
      }
      // 需要获取历史数据 回显
      try {
        const res = await getPollingList();
        const cameraIds = (res.data && res.data.cameraId) || [];

        this.pollSettingVisible = true;
        this.pollingTime = (res.data && res.data.pollingTime) || 30;
        this.refreshPollPage();

        this.$nextTick(() => {
          const table = this.$refs.multipleTable;
          if (!table) return;
          this.pollDeviceList.forEach((row) => {
            if (row.channelId && cameraIds.includes(row.channelId)) {
              table.toggleRowSelection(row, true);
            }
          });
        });
      } catch (err) {
        console.log("err", err);
      }
    },
    /**
     * 关闭轮巡设置对话框
     */
    handleClosePollSetting() {
      this.$refs.multipleTable.clearSelection();
      this.pollSettingVisible = false;
    },
    /**
     * 确认轮巡设置
     */
    async handleConfirmPollSetting() {
      let ids 
      if(this.selectedPollItems.length == 0){
        ids  = this.pollDeviceList.map((item) => item.channelId).filter(Boolean)
      }else{
        ids  = this.selectedPollItems.map((item) => item.channelId).filter(Boolean)
      }

      //  更改轮巡的值
      let data = {
        list: ids ,
        pollingTime: this.pollingTime,
      }

      try{
        const res = await postSavePollingList(data);
        console.log("res", res);

        if (this.selectedPollItems.length === 0){
          this.$message.error("轮巡设置成功,将默认轮巡全部设备");
        }else{
          this.$message.success("轮巡设置成功");
        }
        this.$eventBus.$emit("user::monitor::header::pollSwitchChange", this.pollSwitch);

        this.handleClosePollSetting();
      }catch(err){
        this.$message.error("轮巡设置失败");
      }
    },
    /**
     * 分页大小改变
     */
    onPaginationChange() {
      this.refreshPollPage();
    },
    refreshPollPage() {
      const startIndex = (this.page.pageNum - 1) * this.page.pageSize;
      const endIndex = this.page.pageNum * this.page.pageSize;
      this.page.total = this.pollDeviceList.length;
      this.tableData = this.pollDeviceList.slice(startIndex, endIndex);
    },
    // 切换全屏
    handleFullscreen() {
      // 通知总线开启全屏
      this.$eventBus.$emit("user::monitor::header::fullscreenChange", true);
    },
    /**
     * 保存屏幕布局配置（宫格数 + 轮巡开关）
     */
    async handleSaveSetting() {
      const videoGridCount =  this.activeMode || 1;
      const data = {
        videoGridCount,
        pollingEnabled: this.pollSwitch ? 1 : 0,
      };

      if( this.activeMode == 1 ) {
        data.pollingEnabled = 0
      }

      try {
        await postSaveScreenConfig(data);
        this.$message.success("保存成功");
      } catch (err) {
        this.$message.error("保存失败");
      }
    },
  },
};
</script>
<style lang="scss" scoped>
.monitor-header {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;

  &-left {
    display: flex;
    align-items: center;
    min-width: 0;
    gap: 8px;

    .monitor-mark {
      display: inline-flex;
      flex-shrink: 0;
      width: 20px;
      height: 20px;

      svg {
        width: 20px;
        height: 20px;
        display: block;
      }
    }

    .monitor-title {
      color: #1d2129;
      font-size: 16px;
      font-weight: 500;
      line-height: 24px;
      white-space: nowrap;
    }
  }

  &-right {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    flex-shrink: 0;
    gap: 8px;
    $ctrl-h: 32px;

    .header-divider {
      width: 1px;
      height: 16px;
      background: #e5e6eb;
      flex-shrink: 0;
    }

    .poll-tool {
      display: flex;
      align-items: center;
      height: $ctrl-h;
      color: #1d2129;
      font-size: 14px;
      line-height: 22px;

      &__label {
        margin-right: 6px;
        white-space: nowrap;
      }

      &__switch {
        display: inline-flex;
        align-items: center;
      }

      .poll-setting-btn {
        margin-left: 6px;
        height: $ctrl-h;
        padding: 0 10px;
        border: 1px solid #e5e6eb;
        border-radius: 6px;
        background: #fff;
        color: #1d2129;
        font-size: 14px;
        line-height: 30px;
        cursor: pointer;
        white-space: nowrap;

        &:hover {
          border-color: #2d68f6;
          color: #2d68f6;
        }
      }
    }

    .mode-icons {
      display: flex;
      align-items: center;
      box-sizing: border-box;
      height: $ctrl-h;
      gap: 2px;
      padding: 2px;
      background: #f2f3f5;
      border-radius: 8px;

      .mode-icon {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        box-sizing: border-box;
        width: 28px;
        height: 28px;
        padding: 0;
        border: none;
        border-radius: 6px;
        background: transparent;
        color: #86909c;
        cursor: pointer;

        svg {
          width: 16px;
          height: 16px;
          display: block;
        }

        &.is-active {
          background: #2d68f6;
          color: #fff;
        }
      }
    }

    .view-segment {
      display: flex;
      align-items: center;
      box-sizing: border-box;
      height: $ctrl-h;
      padding: 2px;
      background: #f2f3f5;
      border-radius: 8px;

      &__item {
        min-width: 48px;
        height: 28px;
        padding: 0 10px;
        border: none;
        border-radius: 6px;
        background: transparent;
        color: #86909c;
        font-size: 14px;
        line-height: 28px;
        cursor: pointer;
        white-space: nowrap;

        &.is-active {
          background: #fff;
          color: #2d68f6;
          font-weight: 500;
          box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
        }
      }
    }

    .save-btn {
      height: $ctrl-h;
      padding: 0 14px;
      border-radius: 6px;
      border-color: #2d68f6;
      background: #2d68f6;
      font-size: 14px;
    }
  }

  .poll-setting {
    position: absolute;
    left: calc(100% - 260px);
    top: 12px;
    .el-input--small .el-input__inner {
      width: 100px;
    }
  }

  .status-online {
    color: #00c852;
  }

  .status-offline {
    color: #ff4e4e;
  }
}
</style>
