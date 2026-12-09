<!--
 - @description 视频监控-设备列表（与宫格区域同尺寸）
-->
<template>
  <div
    v-loading="listLoading"
    class="monitor-list"
  >
    <div class="monitor-list__filter">
      <div class="filter-item">
        <span class="label">设备编号</span>
        <el-input
          v-model="form.deviceId"
          clearable
          maxlength="25"
          placeholder="请输入设备编号"
        />
      </div>
      <div class="filter-item">
        <span class="label">设备状态</span>
        <el-select
          v-model="form.online"
          clearable
          placeholder="请选择"
        >
          <el-option
            v-for="(label, key) in onlineStatus"
            :key="key"
            :label="label"
            :value="String(key)"
          />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="label">资源包信息</span>
        <el-input
          v-model="form.resource"
          clearable
          maxlength="25"
          placeholder="请输入设备编号"
        />
      </div>
      <div class="filter-item">
        <span class="label">宽带账号/接入号</span>
        <el-input
          v-model="form.serialNumber"
          clearable
          maxlength="25"
          placeholder="请输入设备编号"
        />
      </div>
      <div class="filter-item">
        <span class="label">通道编号</span>
        <el-input
          v-model="form.channelId"
          clearable
          maxlength="50"
          placeholder="请输入设备编号"
        />
      </div>
      <div class="filter-item">
        <span class="label">MAC地址</span>
        <el-input
          v-model="form.macAddress"
          clearable
          maxlength="50"
          placeholder="请输入MAC地址"
        />
      </div>
      <div class="filter-actions">
        <el-button @click="onReset">重置</el-button>
        <el-button
          type="primary"
          @click="onSearch"
        >
          查询
        </el-button>
      </div>
    </div>

    <div
      v-if="filteredList.length"
      class="monitor-list__table"
    >
      <el-table
        :data="pageList"
        height="100%"
      >
        <el-table-column
          type="index"
          label="序号"
          width="70"
          align="center"
          :index="bindIndex"
        />
        <el-table-column
          prop="deviceCode"
          label="设备编号"
          min-width="180"
          show-overflow-tooltip
        />
        <el-table-column
          prop="enterpriseName"
          label="企业名称"
          min-width="140"
          show-overflow-tooltip
        />
        <el-table-column
          prop="name"
          label="设备名称"
          min-width="140"
          show-overflow-tooltip
        />
        <!-- <el-table-column
          prop="groupName"
          label="设备组织"
          min-width="140"
          show-overflow-tooltip
        /> -->
        <el-table-column
          label="用户账号"
          label-class-name="label-username"
          min-width="130"
          show-overflow-tooltip
        >
          <template slot="header">
            用户账号
            <img
              :src="isDesensitized ? IMAGE_HIDE : IMAGE_SHOW"
              alt="eyes"
              class="icon-eyes"
              @click.stop="onDesensitized"
            />
          </template>
          <template slot-scope="scope">
            {{ displayAccount(scope.row.username) }}
          </template>
        </el-table-column>
        <el-table-column
          label="状态"
          width="90"
        >
          <template slot-scope="scope">
            <span :class="['status-text', String(scope.row.online) === '1' ? 'is-on' : 'is-off']">
              {{ statusText(scope.row) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column
          prop="resourceText"
          label="资源包信息"
          min-width="160"
          show-overflow-tooltip
        />
        <el-table-column
          prop="serialNumber"
          label="宽带账号/接入号"
          min-width="160"
          show-overflow-tooltip
        />
        <el-table-column
          prop="channelId"
          label="通道编号"
          min-width="140"
          show-overflow-tooltip
        />
        <el-table-column
          prop="macAddress"
          label="MAC地址"
          min-width="150"
          show-overflow-tooltip
        />
        <el-table-column
          label="推送状态"
          min-width="160"
          align="center"
        >
          <template slot-scope="scope">
            <div
              class="push-btn-container"
              @click="handlerPushBtnClick(scope.row, $event)"
            >
              <div
                class="push-btn"
                data-target="meituan"
                :class="scope.row.meituanPushStatus == '1' ? 'meituan-push' : ''"
              >
                美
              </div>
              <div
                class="push-btn"
                data-target="shijianju"
                :class="scope.row.mclzPushStatus == '1' ? 'shi-jian-ju-push' : ''"
              >
                市
              </div>
              <div
                class="push-btn"
                data-target="taobao"
                :class="scope.row.taobaoPushStatus == '1' ? 'taobao-push' : ''"
              >
                淘
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column
          prop="createTime"
          label="创建时间"
          min-width="160"
          show-overflow-tooltip
        />
        <el-table-column
          label="操作"
          width="220"
          fixed="right"
        >
          <template slot-scope="scope">
            <div class="ops">
              <span
                class="link-btn"
                @click="onPlay(scope.row)"
              >
                播放
              </span>
              <el-dropdown
                trigger="click"
                @command="(command) => onPush(scope.row, command)"
              >
                <span class="link-btn"> 平台推送 </span>
                <el-dropdown-menu slot="dropdown">
                  <el-dropdown-item command="meituan">
                    {{ scope.row.meituanPushStatus == "1" ? "解绑美团" : "上美团" }}
                  </el-dropdown-item>
                  <el-dropdown-item command="market">
                    {{ scope.row.mclzPushStatus == "1" ? "推送详情" : "推送市监局" }}
                  </el-dropdown-item>
                  <el-dropdown-item command="taobao">
                    {{ scope.row.taobaoPushStatus == "1" ? "解绑淘宝" : "上淘宝闪购" }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </el-dropdown>
              <el-dropdown
                trigger="click"
                @command="(command) => onMore(scope.row, command)"
              >
                <span class="link-btn">
                  更多
                  <i class="el-icon-arrow-down"></i>
                </span>
                <el-dropdown-menu slot="dropdown">
                  <el-dropdown-item
                    command="audio"
                    :disabled="audioSwitchingId === scope.row.id"
                  >
                    {{ audioActionLabel(scope.row) }}
                  </el-dropdown-item>
                  <el-dropdown-item command="device">设备信息</el-dropdown-item>
                  <el-dropdown-item
                    v-if="scope.row.editable !== false"
                    command="algorithm"
                  >
                    算法配置
                  </el-dropdown-item>
                </el-dropdown-menu>
              </el-dropdown>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div
      v-else-if="listLoading"
      class="monitor-list__empty"
    />
    <vbw-empty
      v-else
      class="monitor-list__empty"
      label="暂无设备"
    />

    <div
      v-if="filteredList.length"
      class="monitor-list__pager"
    >
      <vbw-pagination
        :total="filteredList.length"
        :page-num.sync="page.pageNum"
        :page-size.sync="page.pageSize"
      />
    </div>
    <div class="monitor-list__push">
      <monitor-meituan
        ref="meituan"
        :device-id="pushDeviceId"
        :show-meituan="false"
        :is-meituan-binded.sync="isMeituanBinded"
      />
      <push-market-dialog
        ref="pushMarket"
        :show-push-market="false"
        :device-push-market="devicePushMarket"
        :if-pushed.sync="ifPushed"
      />
      <monitor-taobao
        ref="taobao"
        :device-id="pushDeviceId"
        :show-taobao="false"
        :is-taobao-binded.sync="isTaobaoBinded"
      />
    </div>
    <monitor-device-info
      ref="deviceInfo"
      :video-id="activeDeviceId"
      :editable="activeEditable"
      :show-trigger="false"
      @rename="onDeviceRename"
    />
    <algorithm-config-drawer ref="algorithmConfig" />
  </div>
</template>

<script>
import { maskPhone } from "@/utils/common";
import { aes } from "@/utils/cryption";
import { getDeviceInfo, getDeviceList } from "@/api/user/monitor";
import { updateAudio } from "@/api/admin/device";
import MonitorMeituan from "@/views/user/monitor/components/monitor-fact/MonitorMeituan.vue";
import MonitorTaobao from "@/views/user/monitor/components/monitor-fact/MonitorTaobao.vue";
import PushMarketDialog from "@/views/user/monitor/components/monitor-fact/PushMarketDialog.vue";
import AlgorithmConfigDrawer from "@/views/user/monitor/components/monitor-fact/AlgorithmConfigDrawer.vue";
import MonitorDeviceInfo from "@/views/user/monitor/components/monitor-device-info/index.vue";

const EMPTY_FORM = {
  deviceId: "",
  online: "",
  resource: "",
  serialNumber: "",
  channelId: "",
  macAddress: "",
};

export default {
  name: "MonitorList",
  components: {
    MonitorMeituan,
    MonitorTaobao,
    PushMarketDialog,
    AlgorithmConfigDrawer,
    MonitorDeviceInfo,
  },
  props: {
    deviceTree: {
      type: Array,
      default: () => [],
    },
  },
  data() {
    return {
      form: { ...EMPTY_FORM },
      searchForm: { ...EMPTY_FORM },
      page: {
        pageNum: 1,
        pageSize: 10,
      },
      pushDeviceId: "",
      isMeituanBinded: false,
      isTaobaoBinded: false,
      ifPushed: 0,
      devicePushMarket: {
        id: "",
        name: "",
      },
      activeDeviceId: "",
      activeEditable: true,
      audioSwitchingId: "",
      deviceList: [],
      listLoading: false,
      isDesensitized: true,
      IMAGE_SHOW: require("@/assets/images/admin/device/icon_show.png"),
      IMAGE_HIDE: require("@/assets/images/admin/device/icon_hide.png"),
    };
  },
  computed: {
    onlineStatus() {
      return (this.$store.getters.dict && this.$store.getters.dict.onlineStatus) || {};
    },
    deviceRows() {
      const groupMap = {};
      (this.deviceTree || []).forEach((group) => {
        if (group && group.id != null) {
          groupMap[String(group.id)] = group;
        }
      });
      return (this.deviceList || [])
        .filter((device) => !device.type || device.type === "device")
        .map((device) => {
          const group = groupMap[String(device.parentId)] || {};
          return {
            ...device,
            deviceCode: device.deviceId || device.id || "",
            enterpriseName: device.enterpriseName || "",
            groupName: group.name || "",
            username: device.username || "",
            resourceText: this.bindResourceText(device),
            macAddress: device.macAddress || "",
            serialNumber: device.serialNumber || "",
            channelId: device.channelId || "",
            editable: group.permissionLevel !== 2,
          };
        });
    },
    filteredList() {
      const form = this.searchForm;
      return this.deviceRows.filter((item) => {
        if (form.deviceId && !String(item.deviceCode).includes(form.deviceId.trim())) return false;
        if (form.online != null && form.online !== "" && String(item.online) !== String(form.online)) return false;
        if (form.resource && !item.resourceText.includes(form.resource.trim())) return false;
        if (form.serialNumber && !String(item.serialNumber).includes(form.serialNumber.trim())) return false;
        if (form.channelId && !String(item.channelId).includes(form.channelId.trim())) return false;
        if (form.macAddress && !String(item.macAddress).toLowerCase().includes(form.macAddress.trim().toLowerCase())) return false;
        return true;
      });
    },
    pageList() {
      const start = (this.page.pageNum - 1) * this.page.pageSize;
      return this.filteredList.slice(start, start + this.page.pageSize);
    },
  },
  watch: {
    filteredList(list) {
      const maxPage = Math.max(1, Math.ceil(list.length / this.page.pageSize) || 1);
      if (this.page.pageNum > maxPage) {
        this.page.pageNum = maxPage;
      }
    },
  },
  created() {
    this.fetchDeviceList();
  },
  methods: {
    fetchDeviceList() {
      this.listLoading = true;
      getDeviceList()
        .then((res) => {
          this.deviceList = Array.isArray(res.data) ? res.data : [];
        })
        .catch(() => {})
        .finally(() => {
          this.listLoading = false;
        });
    },
    bindResourceText(device) {
      if (device.resource) return String(device.resource);
      if (device.resourceId) return String(device.resourceId);
      const days = device.cloudRecordDays;
      if (Number(days) === 0 && !device.scene) return "视频纳管";
      if (device.scene) return `${days}天云存储，${device.scene}`;
      if (days || days === 0) return `${days}天云存储`;
      return "";
    },
    statusText(row) {
      const text = this.onlineStatus[row.online];
      if (text) return text;
      return String(row.online) === "1" ? "在线" : "离线";
    },
    displayAccount(username) {
      if (!username) return "";
      const account = aes.de(username) || "";
      if (!account) return "";
      if (this.isDesensitized && /^1\d{10}$/.test(String(account))) {
        return maskPhone(String(account));
      }
      return account;
    },
    onDesensitized() {
      this.isDesensitized = !this.isDesensitized;
    },
    bindIndex(index) {
      return (this.page.pageNum - 1) * this.page.pageSize + index + 1;
    },
    onSearch() {
      this.searchForm = { ...this.form };
      this.page.pageNum = 1;
    },
    onReset() {
      this.form = { ...EMPTY_FORM };
      this.searchForm = { ...EMPTY_FORM };
      this.page.pageNum = 1;
    },
    onPlay(row) {
      this.$emit("play", row);
    },
    handlerPushBtnClick(row, event) {
      const btn = event.target.closest(".push-btn");
      if (!btn) return;
      const channel = this.resolvePushChannel(btn.dataset.target);
      if (channel) {
        this.onPush(row, channel);
      }
    },
    resolvePushChannel(target) {
      const targetMap = {
        meituan: "meituan",
        shijianju: "market",
        taobao: "taobao",
      };
      return targetMap[target] || target;
    },
    async onPush(row, command) {
      try {
        const res = await getDeviceInfo(row.id);
        const data = res.data || {};
        this.pushDeviceId = data.id || row.id;
        this.isMeituanBinded = !!data.isMeituan;
        this.isTaobaoBinded = !!data.taobaoFlashResourceId;
        this.ifPushed = Number(data.pushStatus) || 0;
        this.devicePushMarket = {
          id: data.id || row.id,
          name: data.name || row.name || "",
        };
        await this.$nextTick();
        if (command === "meituan") {
          if (!data.meiTuan) {
            this.$message.warning("该设备不支持上美团");
            return;
          }
          this.$refs.meituan.onMeituanClick();
          return;
        }
        if (command === "market") {
          if (!data.pushMclz) {
            this.$message.warning("该设备不支持推送市监局");
            return;
          }
          this.$refs.pushMarket.onPushMarketBtnClick();
          return;
        }
        if (command === "taobao") {
          if (!data.pushMclz) {
            this.$message.warning("该设备不支持上淘宝闪购");
            return;
          }
          this.$refs.taobao.onTaobaoClick();
        }
      } catch (err) {
        this.$message.error("获取设备信息失败");
      }
    },
    audioActionLabel(row) {
      return row && row.audioEnabled === true ? "关闭音频" : "打开音频";
    },
    onMore(row, command) {
      if (command === "audio") {
        this.onToggleAudio(row);
        return;
      }
      if (command === "device") {
        this.onShowDeviceInfo(row);
        return;
      }
      if (command === "algorithm") {
        this.onShowAlgorithmConfig(row);
      }
    },
    onShowDeviceInfo(row) {
      this.activeDeviceId = row.id;
      this.activeEditable = row.editable !== false;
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
        readonly: row.editable === false,
      });
    },
    onDeviceRename(name, id) {
      this.patchDevice(id, { name });
      this.$emit("rename", name, id);
    },
    patchDevice(id, patch) {
      const apply = (device) => {
        if (String(device.id) !== String(id)) return;
        Object.keys(patch).forEach((key) => {
          this.$set(device, key, patch[key]);
        });
      };
      (this.deviceList || []).forEach(apply);
      (this.deviceTree || []).forEach((group) => {
        (group.children || []).forEach(apply);
      });
    },
    onToggleAudio(row) {
      if (this.audioSwitchingId) return;
      getDeviceInfo(row.id)
        .then((res) => {
          const data = res.data || {};
          const deviceId = data.deviceId || "";
          const channelId = data.channelId || "";
          if (!deviceId || !channelId) {
            this.$message.warning("缺少设备编号或通道编号，无法设置音频");
            return;
          }
          const audioEnabled = data.audioEnabled === true;
          this.patchDevice(row.id, { audioEnabled });
          const isOpen = !audioEnabled;
          const actionText = isOpen ? "打开" : "关闭";
          const deviceName = data.name || row.name || deviceId;
          this.$confirm(`确定${actionText}设备「${deviceName}」的音频吗？`, "提示", {
            type: "warning",
          })
            .then(() => {
              this.submitAudioSwitch(row.id, deviceId, channelId, isOpen);
            })
            .catch(() => {});
        })
        .catch(() => {
          this.$message.error("获取设备信息失败");
        });
    },
    submitAudioSwitch(videoId, deviceId, channelId, isOpen) {
      this.audioSwitchingId = videoId;
      updateAudio({
        deviceId: [deviceId],
        channelId: [channelId],
        isOpen,
      })
        .then((res) => {
          this.patchDevice(videoId, { audioEnabled: isOpen });
          const tip = typeof res.data === "string" && res.data ? res.data : "设置成功";
          this.$message.success(tip);
        })
        .finally(() => {
          this.audioSwitchingId = "";
        });
    },
  },
};
</script>

<style scoped lang="scss">
.monitor-list {
  flex: 1;
  min-width: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  &__filter {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    column-gap: 32px;
    row-gap: 16px;
    padding: 16px 0;
    .filter-item {
      display: flex;
      flex-direction: row;
      align-items: center;
      min-width: 0;
      .label {
        flex-shrink: 0;
        margin-right: 8px;
        font-size: 14px;
        line-height: 32px;
        color: #1d2129;
        white-space: nowrap;
      }
      ::v-deep .el-input,
      ::v-deep .el-select {
        flex: 1;
        width: auto;
        min-width: 0;
      }
      ::v-deep .el-input__inner {
        width: 100%;
      }
    }
    .filter-actions {
      grid-column: 4;
      grid-row: 2;
      justify-self: end;
      align-self: end;
      display: flex;
      align-items: center;
      ::v-deep .el-button {
        min-width: 72px;
        border-radius: 4px;
      }
      ::v-deep .el-button + .el-button {
        margin-left: 8px;
      }
    }
  }
  &__table {
    flex: 1;
    min-height: 0;
    padding: 16px 0;
    ::v-deep .el-table {
      th {
        background: #f7f8fa;
        color: #000000d9;
        font-weight: 500;
      }
      .label-username {
        .cell {
          display: flex;
          align-items: center;
        }
        .icon-eyes {
          cursor: pointer;
          height: 16px;
          width: 16px;
          margin-left: 8px;
        }
      }
    }
    .ops {
      display: flex;
      align-items: center;
      gap: 16px;
    }
    .link-btn {
      color: #2d68f6;
      font-size: 14px;
      line-height: 22px;
      cursor: pointer;
      white-space: nowrap;
    }
    .push-btn-container {
      display: flex;
      gap: 8px;
      justify-content: center;
      align-items: center;
      .push-btn {
        width: 20px;
        height: 20px;
        border-radius: 4px;
        color: #fff;
        background-color: #ddd;
        text-align: center;
        line-height: 20px;
        font-size: 12px;
        cursor: pointer;
      }
      .meituan-push {
        background-color: #e6a23c;
      }
      .shi-jian-ju-push {
        background-color: #0052d9;
      }
      .taobao-push {
        background-color: #fc8848;
      }
    }
    .status-text {
      font-size: 14px;
      &.is-on {
        color: #00b42a;
      }
      &.is-off {
        color: #f53f3f;
      }
    }
  }
  &__empty {
    flex: 1;
  }
  &__pager {
    flex-shrink: 0;
    margin-top: 12px;
  }
  &__push {
    display: none;
  }
}
</style>
