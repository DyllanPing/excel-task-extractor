<!--
 * @Description: 管理端设备页 - 列表筛选 / 表格 / 分页
-->
<template>
  <div class="admin-list">
    <div class="list-filter">
      <div class="filter-item">
        <div class="label">设备编号</div>
        <el-input
          v-model="formBinding.deviceId"
          clearable
          maxlength="25"
          placeholder="请输入设备编号"
        />
      </div>
      <div class="filter-item">
        <div class="label">用户账号</div>
        <el-input
          clearable
          v-model="formBinding.username"
          maxlength="11"
          placeholder="请输入用户账号"
        />
      </div>
      <div class="filter-item">
        <div class="label">设备状态</div>
        <el-select
          v-model="formBinding.online"
          placeholder="请选择设备状态"
          clearable
        >
          <el-option
            v-for="(value, key) in dict.onlineStatus"
            :key="key"
            :label="value"
            :value="key"
          />
        </el-select>
      </div>
      <div class="filter-item">
        <div class="label">产品类型</div>
        <el-select
          v-model="formBinding.resourceTypeIds"
          class="product-type-select"
          placeholder="请选择产品类型"
          multiple
          collapse-tags
          clearable
        >
          <el-option
            v-for="item in productTypeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </div>
      <div class="filter-item">
        <div class="label">资源包信息</div>
        <el-input
          v-model="formBinding.resource"
          clearable
          maxlength="25"
          placeholder="请输入资源包信息"
          :disabled="productTypeSelected"
        />
      </div>
      <div class="filter-item">
        <div class="label">宽带账号/接入号</div>
        <el-input
          v-model="formBinding.serialNumber"
          clearable
          maxlength="25"
          placeholder="请输入宽带"
        />
      </div>
      <div class="filter-item">
        <div class="label">通道编号</div>
        <el-input
          v-model="formBinding.channelId"
          clearable
          maxlength="50"
          placeholder="请输入通道编号"
        />
      </div>
      <div class="filter-item">
        <div class="label">MAC地址</div>
        <el-input
          v-model="formBinding.macAddress"
          clearable
          maxlength="50"
          placeholder="请输入MAC地址"
        />
      </div>
      <div class="filter-actions">
        <el-button
          type="default"
          @click="onReset"
        >
          重置
        </el-button>
        <el-button
          type="primary"
          @click="onSearch"
        >
          查询
        </el-button>
        <el-button
          type="default"
          :loading="exportLoading"
          @click="onExport"
        >
          导出
        </el-button>
      </div>
    </div>

    <div
      class="list-main"
      v-loading="loading"
    >
      <div
        class="list-table"
        v-if="tableData.length"
      >
        <el-table
          :data="tableData"
          style="width: 100%"
          height="100%"
        >
          <el-table-column
            type="index"
            align="center"
            label="序号"
            :index="bindCurrentIndex"
            width="70"
          />
          <el-table-column
            prop="deviceId"
            label="设备编号"
            show-overflow-tooltip
            min-width="180"
          />
          <el-table-column
            prop="enterpriseName"
            label="企业名称"
            show-overflow-tooltip
            min-width="140"
          />
          <el-table-column
            prop="name"
            label="设备名称"
            show-overflow-tooltip
            min-width="140"
          />
          <el-table-column
            prop="deviceDept"
            label="设备组织"
            show-overflow-tooltip
            min-width="140"
          />
          <el-table-column
            prop="username"
            label="用户账号"
            label-class-name="label-username"
            show-overflow-tooltip
            min-width="130"
          >
            <template #header>
              用户账号
              <img
                :src="isDesensitized ? IMAGE_HIDE : IMAGE_SHOW"
                @click="onDesensitized"
                alt="eyes"
                class="icon-eyes"
              />
            </template>
            <template #default="scope">
              {{
                isDesensitized
                  ? formatPhoneNumber(scope.row.username)
                  : scope.row.username
              }}
            </template>
          </el-table-column>
          <el-table-column
            prop="online"
            label="状态"
            width="100"
          >
            <template #default="scope">
              <vbw-tag
                background
                :text="dict.onlineStatus[scope.row.online]"
              />
            </template>
          </el-table-column>
          <el-table-column
            prop="resource"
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
            <template #default="scope">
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
            <template #default="scope">
              <div class="ops">
                <span
                  v-if="!isCityAdmin"
                  class="link-btn"
                  @click="$emit('play', scope.row)"
                >
                  播放
                </span>
                <el-dropdown
                  trigger="click"
                  @command="(command) => $emit('push', scope.row, command)"
                >
                  <span class="link-btn">平台推送</span>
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
                  @command="(command) => onMoreCommand(scope.row, command)"
                >
                  <span class="link-btn">
                    更多
                    <i class="el-icon-arrow-down"></i>
                  </span>
                  <el-dropdown-menu slot="dropdown">
                    <el-dropdown-item
                      command="audio"
                      :disabled="isAudioSwitching(scope.row)"
                    >
                      {{ audioActionLabel(scope.row) }}
                    </el-dropdown-item>
                    <el-dropdown-item command="device">设备信息</el-dropdown-item>
                    <el-dropdown-item command="algorithm">算法配置</el-dropdown-item>
                  </el-dropdown-menu>
                </el-dropdown>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <vbw-empty
        v-else-if="!loading"
        class="list-empty"
      />
    </div>

    <div
      v-if="tableData.length"
      class="list-pager"
    >
      <vbw-pagination
        :total="total"
        :page-num.sync="page.pageNum"
        :page-size.sync="page.pageSize"
        @change="onPageChange"
      />
    </div>
  </div>
</template>

<script>
import {
  getDeviceListAPI,
  exportDevice,
  updateAudio,
} from "@/api/admin/device";
import { getResourceInfoDict } from "@/api/admin/resource";
import { maskPhone, deepClone, formatTime } from "@/utils/common";
import { aes } from "@/utils/cryption";
import { mapGetters } from "vuex";

const INIT_PAGE = {
  pageNum: 1,
  pageSize: 10,
};

const INIT_FORM = {
  deviceId: "",
  username: "",
  online: "",
  resourceTypeIds: [],
  resource: "",
  serialNumber: "",
  channelId: "",
  macAddress: "",
};

export default {
  name: "AdminDeviceList",
  props: {
    regionUserIds: {
      type: Object,
      default: () => ({
        regionId: "",
        userId: "",
      }),
    },
  },
  data() {
    return {
      formBinding: deepClone(INIT_FORM),
      searchForm: {},
      page: deepClone(INIT_PAGE),
      tableData: [],
      total: 0,
      isDesensitized: true,
      IMAGE_SHOW: require("@/assets/images/admin/device/icon_show.png"),
      IMAGE_HIDE: require("@/assets/images/admin/device/icon_hide.png"),
      loading: false,
      exportLoading: false,
      audioSwitchingKey: "",
      productTypeOptions: [],
    };
  },
  computed: {
    ...mapGetters(["dict", "isCityAccount"]),
    /**  */
    isCityAdmin() {
      return Number(this.isCityAccount) != 0;
    },
    productTypeSelected() {
      return (
        Array.isArray(this.formBinding.resourceTypeIds) &&
        this.formBinding.resourceTypeIds.length > 0
      );
    },
  },
  created() {
    this.loadProductTypes();
    this.getDeviceList();
  },
  methods: {
    /**
     * 供父组件在组织切换 / 推送回调后刷新列表
     * @param {{ resetPage?: boolean }} options
     */
    refresh(options = {}) {
      if (options.resetPage) {
        this.page.pageNum = 1;
      }
      this.getDeviceList();
    },
    /**
     * 供父组件宫格播放复用当前查询条件与总数
     */
    getQueryContext() {
      return {
        regionUserIds: { ...this.regionUserIds },
        searchForm: { ...this.searchForm },
        total: this.total,
      };
    },
    updateDeviceName(name, id) {
      const row = this.tableData.find((item) => String(item.id) === String(id));
      if (row) {
        this.$set(row, "name", name);
      }
    },
    getDeviceList() {
      this.loading = true;
      const data = {
        ...this.regionUserIds,
        ...this.searchForm,
        ...this.page,
      };
      getDeviceListAPI(data)
        .then((res) => {
          this.total = res.data.total;
          this.tableData = res.data.records;
          this.tableData.forEach((item) => {
            item.username = aes.de(item.username);
          });
          this.$emit("list-loaded", {
            total: this.total,
            searchForm: { ...this.searchForm },
          });
        })
        .finally(() => {
          this.loading = false;
        });
    },
    loadProductTypes() {
      getResourceInfoDict().then((res) => {
        const raw = res.data && res.data.productTypes;
        const list = Array.isArray(raw) ? raw : [];
        this.productTypeOptions = list
          .map((item) => {
            if (!item || typeof item !== "object") return null;
            const value =
              item.id != null && item.id !== "" ? item.id : item.value;
            if (value == null || value === "") return null;
            return {
              value,
              label: item.name || item.label || String(value),
            };
          })
          .filter((item) => item);
      });
    },
    buildSearchForm() {
      const resourceTypeIds = Array.isArray(this.formBinding.resourceTypeIds)
        ? this.formBinding.resourceTypeIds.slice()
        : [];
      return {
        ...this.formBinding,
        resourceTypeIds,
        resource: resourceTypeIds.length ? "" : this.formBinding.resource,
        username:
          this.formBinding.username && aes.en(this.formBinding.username),
      };
    },
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = this.buildSearchForm();
      this.getDeviceList();
    },
    onReset() {
      this.formBinding = deepClone(INIT_FORM);
      this.searchForm = deepClone(INIT_FORM);
      this.page = deepClone(INIT_PAGE);
      this.getDeviceList();
    },
    onExport() {
      const params = {
        ...this.regionUserIds,
        ...this.searchForm,
      };
      this.exportLoading = true;
      exportDevice(params)
        .then((blob) => {
          if (!(blob instanceof Blob)) {
            this.$message.error("导出失败，请稍后重试");
            return;
          }
          const fileName = `视频设备_${formatTime(new Date(), "yyyyMMdd_HHmmss")}.xlsx`;
          const a = document.createElement("a");
          a.style.display = "none";
          a.href = URL.createObjectURL(blob);
          a.download = fileName;
          document.body.appendChild(a);
          a.click();
          URL.revokeObjectURL(a.href);
          document.body.removeChild(a);
          this.$message.success("导出成功");
        })
        .catch(() => {
          this.$message.error("导出失败，请稍后重试");
        })
        .finally(() => {
          this.exportLoading = false;
        });
    },
    bindCurrentIndex(index) {
      return index + this.page.pageSize * (this.page.pageNum - 1) + 1;
    },
    onPageChange() {
      this.getDeviceList();
    },
    formatPhoneNumber(phone) {
      return maskPhone(phone);
    },
    onDesensitized() {
      this.isDesensitized = !this.isDesensitized;
    },
    handlerPushBtnClick(row, event) {
      const btn = event.target.closest(".push-btn");
      if (!btn) return;
      const channel = this.resolvePushChannel(btn.dataset.target);
      if (channel) {
        this.$emit("push", row, channel);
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
    onMoreCommand(row, command) {
      if (command === "audio") {
        this.onToggleAudio(row);
        return;
      }
      if (command === "device") {
        this.$emit("device-info", row);
        return;
      }
      if (command === "algorithm") {
        this.$emit("algorithm", row);
      }
    },
    audioActionLabel(row) {
      return row && row.audioEnabled === true ? "关闭音频" : "打开音频";
    },
    audioRowKey(row) {
      return `${row.deviceId || ""}_${row.channelId || ""}`;
    },
    isAudioSwitching(row) {
      return this.audioSwitchingKey === this.audioRowKey(row);
    },
    onToggleAudio(row) {
      if (this.isAudioSwitching(row)) return;
      if (!row.deviceId || !row.channelId) {
        this.$message.warning("缺少设备编号或通道编号，无法设置音频");
        return;
      }
      const isOpen = row.audioEnabled !== true;
      const actionText = isOpen ? "打开" : "关闭";
      const deviceName = row.name || row.deviceId;
      this.$confirm(`确定${actionText}设备「${deviceName}」的音频吗？`, "提示", {
        type: "warning",
      })
        .then(() => {
          this.submitAudioSwitch(row, isOpen);
        })
        .catch(() => {});
    },
    submitAudioSwitch(row, isOpen) {
      this.audioSwitchingKey = this.audioRowKey(row);
      updateAudio({
        deviceId: [row.deviceId],
        channelId: [row.channelId],
        isOpen,
      })
        .then((res) => {
          this.$set(row, "audioEnabled", isOpen);
          const tip = typeof res.data === "string" && res.data ? res.data : "设置成功";
          this.$message.success(tip);
        })
        .finally(() => {
          if (this.audioSwitchingKey === this.audioRowKey(row)) {
            this.audioSwitchingKey = "";
          }
        });
    },
  },
};
</script>

<style scoped lang="scss">
.admin-list {
  width: 100%;
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
  .list-filter {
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
      .product-type-select {
        ::v-deep .el-select__tags {
          flex-wrap: nowrap;
        }
        ::v-deep .el-input__inner {
          height: 32px !important;
        }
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
  .list-main {
    flex: 1;
    min-height: 0;
    display: flex;
    flex-direction: column;
    margin-top: 8px;
  }
  .list-table {
    flex: 1;
    min-height: 0;
    ::v-deep .el-table {
      th {
        background: #f7f8fa;
        color: #000000d9;
        font-weight: 500;
      }
      .label-username {
        display: flex;
        justify-content: flex-start;
        align-items: center;
        .icon-eyes {
          cursor: pointer;
          height: 16px;
          width: 16px;
          margin-left: 8px;
        }
      }
    }
  }
  .list-empty {
    flex: 1;
  }
  .list-pager {
    flex-shrink: 0;
    margin-top: 12px;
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
    .jing-dong-push {
      background-color: #f56c6c;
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
}
</style>
