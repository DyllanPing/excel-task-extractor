<!--
 * @Description: AI预警（左侧组织树 + 右侧列表）
-->
<template>
  <div class="ai-warning">
    <vbw-box class="left">
      <div class="title">组织列表</div>
      <el-input
        suffix-icon="el-icon-search"
        placeholder="查询组织名称"
        v-model="orgName"
        clearable
        class="search-org"
      />
      <el-tree
        :data="treeList"
        :props="defaultProps"
        :filter-node-method="bindFilterNode"
        ref="tree"
        class="tree"
        @node-click="onHandleNodeClick"
        :expand-on-click-node="false"
        lazy
        :load="bindLoadData"
        node-key="id"
        :default-expanded-keys="defaultExpandedKeys"
        highlight-current
      />
    </vbw-box>

    <div class="right">
      <vbw-box class="search-header">
        <div class="search-header-form">
          <div class="form-item">
            <div class="label">设备名称：</div>
            <el-input
              v-model="formBinding.deviceName"
              clearable
              maxlength="20"
              placeholder="请输入设备名称"
            />
          </div>
          <div class="form-item">
            <div class="label">告警类型：</div>
            <el-select
              v-model="formBinding.algorithmId"
              placeholder="请选择告警类型"
              clearable
            >
              <el-option
                v-for="item in alarmTypeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </div>
          <div class="form-item">
            <div class="label">推送状态：</div>
            <el-select
              v-model="formBinding.pushStatus"
              placeholder="请选择推送状态"
              clearable
            >
              <el-option
                v-for="item in pushStatusOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </div>
          <div class="form-item">
            <div class="label">时间区间：</div>
            <el-date-picker
              v-model="formBinding.timeRange"
              type="daterange"
              range-separator="-"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="yyyy-MM-dd"
              clearable
            />
          </div>
        </div>
        <div class="search-header-btn">
          <el-button type="default" @click="onReset">重 置</el-button>
          <el-button type="primary" @click="onSearch">查 询</el-button>
        </div>
      </vbw-box>

      <vbw-box isMargin class="content">
        <div class="content-title">
          <vbw-title title="AI预警" />
          <div class="content-title-actions">
            <el-button
              type="default"
              :disabled="!selectedRows.length"
              @click="onBatchDelete"
            >
              批量删除
            </el-button>
            <el-button
              type="default"
              :disabled="!selectedRows.length"
              @click="onBatchSyncMarket"
            >
              同步市监局
            </el-button>
            <el-button
              type="primary"
              :loading="exportLoading"
              @click="onExport"
            >
              导出Excel
            </el-button>
          </div>
        </div>
        <div class="has-data" v-if="tableData.length">
          <el-table
            ref="warningTableRef"
            :data="tableData"
            style="width: 100%"
            height="calc(100% - 72px)"
            v-loading="loading"
            :row-key="bindRowKey"
            @selection-change="onSelectionChange"
          >
            <el-table-column
              type="selection"
              width="55"
              align="center"
              reserve-selection
            />
            <el-table-column
              prop="deviceName"
              label="设备名称"
              show-overflow-tooltip
              min-width="180"
            />
            <el-table-column
              prop="deviceCode"
              label="设备编号"
              show-overflow-tooltip
              min-width="140"
            />
            <el-table-column
              prop="channelCode"
              label="通道编号"
              show-overflow-tooltip
              min-width="120"
            />
            <el-table-column label="图片" width="100" align="center">
              <template #default="{ row }">
                <el-image
                  v-if="row.imageUrl"
                  :src="row.imageUrl"
                  :preview-src-list="[row.imageUrl]"
                  fit="cover"
                  class="warning-image"
                />
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column
              prop="alarmType"
              label="告警类型"
              show-overflow-tooltip
              min-width="120"
            />
            <el-table-column
              prop="occurTime"
              label="发生时间"
              show-overflow-tooltip
              min-width="170"
            />
            <el-table-column label="推送方式" min-width="100">
              <template #default="{ row }">
                {{ getPushMethodLabel(row.pushMethod) }}
              </template>
            </el-table-column>
            <el-table-column label="市监局同步" min-width="110">
              <template #default="{ row }">
                {{ getMarketSyncLabel(row.marketSupervisionSync) }}
              </template>
            </el-table-column>
            <el-table-column label="推送状态" min-width="100">
              <template #default="{ row }">
                {{ getPushStatusLabel(row.pushStatus) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="text" @click="onView(row)">查看</el-button>
                <el-button type="text" @click="onDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="paging">
            <vbw-pagination
              :total="total"
              :page-num.sync="page.pageNum"
              :page-size.sync="page.pageSize"
              @change="onPageChange"
            />
          </div>
        </div>
        <vbw-empty v-else />
      </vbw-box>
    </div>

    <vbw-dialog
      title="预警详情"
      :visible="detailDialogVisible"
      width="560px"
      @cancel="onCloseDetailDialog"
      confirmText=""
    >
      <el-form label-width="100px" class="detail-form">
        <el-form-item label="设备名称">
          <el-input :value="detailForm.deviceName" disabled />
        </el-form-item>
        <el-form-item label="设备编号">
          <el-input :value="detailForm.deviceCode" disabled />
        </el-form-item>
        <el-form-item label="通道编号">
          <el-input :value="detailForm.channelCode" disabled />
        </el-form-item>
        <el-form-item label="告警类型">
          <el-input :value="detailForm.alarmType" disabled />
        </el-form-item>
        <el-form-item label="告警内容">
          <el-input
            type="textarea"
            :rows="3"
            :value="detailForm.alarmContent"
            disabled
          />
        </el-form-item>
        <el-form-item label="发生时间">
          <el-input :value="detailForm.occurTime" disabled />
        </el-form-item>
        <el-form-item label="推送方式">
          <el-input :value="getPushMethodLabel(detailForm.pushMethod)" disabled />
        </el-form-item>
        <el-form-item label="市监局同步">
          <el-input
            :value="getMarketSyncLabel(detailForm.marketSupervisionSync)"
            disabled
          />
        </el-form-item>
        <el-form-item label="推送状态">
          <el-input :value="getPushStatusLabel(detailForm.pushStatus)" disabled />
        </el-form-item>
        <el-form-item label="图片" v-if="detailForm.imageUrl">
          <el-image
            :src="detailForm.imageUrl"
            :preview-src-list="[detailForm.imageUrl]"
            fit="contain"
            class="detail-image"
          />
        </el-form-item>
      </el-form>
    </vbw-dialog>
  </div>
</template>

<script>
import { getUserByRegionId, getRegionTree } from "@/api/admin/device";
import {
  batchDeleteAiWarning,
  exportAiWarning,
  getAiWarningAlarmTypeList,
  getAiWarningList,
  syncAiWarningToMarket,
} from "@/api/admin/ai-warning";
import { deepClone, formatTime } from "@/utils/common";

const PUSH_METHOD_IMMEDIATE = 1;
const PUSH_METHOD_MANUAL = 2;

const PUSH_METHOD_OPTIONS = [
  { label: "立即推送", value: PUSH_METHOD_IMMEDIATE },
  { label: "人工推送", value: PUSH_METHOD_MANUAL },
];

const MARKET_SYNC_UNSYNCED = 0;
const MARKET_SYNC_SYNCED = 1;

const MARKET_SYNC_OPTIONS = [
  { label: "未同步", value: MARKET_SYNC_UNSYNCED },
  { label: "已同步", value: MARKET_SYNC_SYNCED },
];

const PUSH_STATUS_PENDING = 0;
const PUSH_STATUS_SUCCESS = 1;
const PUSH_STATUS_FAILED = 2;

const PUSH_STATUS_OPTIONS = [
  { label: "未推送", value: PUSH_STATUS_PENDING },
  { label: "已推送", value: PUSH_STATUS_SUCCESS },
  { label: "推送失败", value: PUSH_STATUS_FAILED },
];

const PLACEHOLDER_IMAGE =
  "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='80' height='60' viewBox='0 0 80 60'%3E%3Crect fill='%23f5f5f5' width='80' height='60'/%3E%3Ctext x='50%25' y='50%25' dominant-baseline='middle' text-anchor='middle' fill='%23bfbfbf' font-size='12'%3E%E5%9B%BE%E7%89%87%3C/text%3E%3C/svg%3E";

const ALARM_TYPE_OPTIONS = [
  { label: "口罩未佩戴", value: 1 },
  { label: "未穿工作服", value: 2 },
  { label: "鼠患检测", value: 3 },
  { label: "地面油污", value: 4 },
];

function createMockData() {
  return [
    {
      id: 1,
      deviceName: "深圳市福田区XX餐厅-A",
      deviceCode: "DEV-FUTIAN-001",
      channelCode: "CH-01",
      imageUrl: PLACEHOLDER_IMAGE,
      algorithmId: 1,
      alarmType: "口罩未佩戴",
      alarmContent: "检测到后厨人员未佩戴口罩",
      occurTime: "2026-04-24 10:30:00",
      pushMethod: PUSH_METHOD_IMMEDIATE,
      marketSupervisionSync: MARKET_SYNC_UNSYNCED,
      pushStatus: PUSH_STATUS_SUCCESS,
      regionId: "440304",
    },
    {
      id: 2,
      deviceName: "深圳市南山区XX超市-B",
      deviceCode: "DEV-NANSHAN-002",
      channelCode: "CH-02",
      imageUrl: PLACEHOLDER_IMAGE,
      algorithmId: 2,
      alarmType: "未穿工作服",
      alarmContent: "检测到从业人员未穿工作服",
      occurTime: "2026-04-24 09:15:00",
      pushMethod: PUSH_METHOD_MANUAL,
      marketSupervisionSync: MARKET_SYNC_SYNCED,
      pushStatus: PUSH_STATUS_PENDING,
      regionId: "440305",
    },
    {
      id: 3,
      deviceName: "深圳市罗湖区XX酒店-C",
      deviceCode: "DEV-LUOHU-003",
      channelCode: "CH-01",
      imageUrl: PLACEHOLDER_IMAGE,
      algorithmId: 3,
      alarmType: "鼠患检测",
      alarmContent: "检测到疑似鼠患活动痕迹",
      occurTime: "2026-04-23 18:42:00",
      pushMethod: PUSH_METHOD_IMMEDIATE,
      marketSupervisionSync: MARKET_SYNC_UNSYNCED,
      pushStatus: PUSH_STATUS_FAILED,
      regionId: "440303",
    },
    {
      id: 4,
      deviceName: "深圳市宝安区XX食堂-D",
      deviceCode: "DEV-BAOAN-004",
      channelCode: "CH-03",
      imageUrl: PLACEHOLDER_IMAGE,
      algorithmId: 1,
      alarmType: "口罩未佩戴",
      alarmContent: "检测到配餐区人员未佩戴口罩",
      occurTime: "2026-04-23 12:08:00",
      pushMethod: PUSH_METHOD_MANUAL,
      marketSupervisionSync: MARKET_SYNC_SYNCED,
      pushStatus: PUSH_STATUS_SUCCESS,
      regionId: "440306",
    },
    {
      id: 5,
      deviceName: "深圳市龙岗区XX餐厅-E",
      deviceCode: "DEV-LONGGANG-005",
      channelCode: "CH-02",
      imageUrl: PLACEHOLDER_IMAGE,
      algorithmId: 4,
      alarmType: "地面油污",
      alarmContent: "检测到操作间地面存在油污",
      occurTime: "2026-04-22 16:20:00",
      pushMethod: PUSH_METHOD_IMMEDIATE,
      marketSupervisionSync: MARKET_SYNC_UNSYNCED,
      pushStatus: PUSH_STATUS_SUCCESS,
      regionId: "440307",
    },
  ];
}

export default {
  name: "AdminAiWarning",
  data() {
    return {
      orgName: "",
      treeList: [],
      orgList: [],
      defaultProps: {
        children: "children",
        label: "name",
        isLeaf: "leaf",
      },
      regionUserIds: {
        regionId: "",
        userId: "",
      },
      formBinding: deepClone(this.initForm),
      searchForm: {},
      page: deepClone(this.initPage),
      tableData: [],
      total: 0,
      defaultExpandedKeys: [],
      loading: false,
      exportLoading: false,
      mockDataSource: createMockData(),
      selectedRows: [],
      detailDialogVisible: false,
      detailForm: {},
      pushMethodOptions: PUSH_METHOD_OPTIONS,
      pushStatusOptions: PUSH_STATUS_OPTIONS,
      alarmTypeOptions: [],
    };
  },
  watch: {
    orgName(val) {
      this.$refs.tree && this.$refs.tree.filter(val);
    },
  },
  beforeCreate() {
    this.initPage = {
      pageNum: 1,
      pageSize: 10,
    };
    this.initForm = {
      deviceName: "",
      algorithmId: "",
      pushStatus: "",
      timeRange: [],
    };
  },
  created() {
    this.fetchAlarmTypeOptions();
    this.fetchTableData();
  },
  methods: {
    bindRowKey(row) {
      return row.id;
    },
    getPushMethodLabel(value) {
      return PUSH_METHOD_OPTIONS.find((item) => item.value === value)?.label || "-";
    },
    getMarketSyncLabel(value) {
      return MARKET_SYNC_OPTIONS.find((item) => item.value === value)?.label || "-";
    },
    getPushStatusLabel(value) {
      return PUSH_STATUS_OPTIONS.find((item) => item.value === value)?.label || "-";
    },
    getListQueryParams() {
      const params = {
        ...this.regionUserIds,
        deviceName: (this.searchForm.deviceName || "").trim(),
        algorithmId: this.searchForm.algorithmId,
        pushStatus: this.searchForm.pushStatus,
      };
      if (this.searchForm.timeRange?.length === 2) {
        params.startTime = this.searchForm.timeRange[0];
        params.endTime = this.searchForm.timeRange[1];
      }
      Object.keys(params).forEach((key) => {
        if (params[key] === "" || params[key] === null || params[key] === undefined) {
          delete params[key];
        }
      });
      return params;
    },
    async fetchAlarmTypeOptions() {
      const useMock = true;
      if (useMock) {
        this.alarmTypeOptions = ALARM_TYPE_OPTIONS;
        return;
      }
      const res = await getAiWarningAlarmTypeList();
      if (res.code === 200) {
        this.alarmTypeOptions = (res.data || []).map((item) => ({
          label: item.algorithmName || item.name,
          value: item.id || item.algorithmId,
        }));
      }
    },
    filterMockList() {
      let list = [...this.mockDataSource];
      const deviceName = (this.searchForm.deviceName || "").trim();
      const algorithmId = this.searchForm.algorithmId;
      const pushStatus = this.searchForm.pushStatus;
      const timeRange = this.searchForm.timeRange || [];
      if (deviceName) {
        list = list.filter((item) => item.deviceName.includes(deviceName));
      }
      if (algorithmId !== "" && algorithmId !== null && algorithmId !== undefined) {
        list = list.filter((item) => item.algorithmId === algorithmId);
      }
      if (pushStatus !== "" && pushStatus !== null && pushStatus !== undefined) {
        list = list.filter((item) => item.pushStatus === pushStatus);
      }
      if (timeRange.length === 2) {
        const [startTime, endTime] = timeRange;
        list = list.filter((item) => {
          const occurDate = (item.occurTime || "").slice(0, 10);
          return occurDate >= startTime && occurDate <= endTime;
        });
      }
      if (this.regionUserIds.regionId) {
        list = list.filter((item) => item.regionId === this.regionUserIds.regionId);
      }
      return list;
    },
    async fetchTableData() {
      this.loading = true;
      const useMock = true;
      try {
        if (useMock) {
          const list = this.filterMockList();
          this.total = list.length;
          const start = (this.page.pageNum - 1) * this.page.pageSize;
          this.tableData = list.slice(start, start + this.page.pageSize);
          return;
        }
        const params = {
          ...this.getListQueryParams(),
          ...this.page,
        };
        const res = await getAiWarningList(params);
        if (res.code === 200) {
          this.tableData = res.data?.records || res.data?.list || [];
          this.total = res.data?.total || 0;
        }
      } finally {
        this.loading = false;
      }
    },
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = {
        ...this.formBinding,
        deviceName: (this.formBinding.deviceName || "").trim(),
      };
      this.clearTableSelection();
      this.fetchTableData();
    },
    onReset() {
      this.formBinding = deepClone(this.initForm);
      this.searchForm = deepClone(this.initForm);
      this.page = deepClone(this.initPage);
      this.clearTableSelection();
      this.fetchTableData();
    },
    onSelectionChange(rows) {
      this.selectedRows = rows;
    },
    clearTableSelection() {
      this.selectedRows = [];
      this.$refs.warningTableRef && this.$refs.warningTableRef.clearSelection();
    },
    onView(row) {
      this.detailForm = { ...row };
      this.detailDialogVisible = true;
    },
    onCloseDetailDialog() {
      this.detailDialogVisible = false;
      this.detailForm = {};
    },
    onDelete(row) {
      this.$confirm("确认删除该条预警吗？", "提示", {
        type: "warning",
      })
        .then(() => {
          this.submitDelete([row.id]);
        })
        .catch(() => {});
    },
    onBatchDelete() {
      if (!this.selectedRows.length) return;
      this.$confirm(`确认删除选中的 ${this.selectedRows.length} 条预警吗？`, "提示", {
        type: "warning",
      })
        .then(() => {
          const ids = this.selectedRows.map((item) => item.id);
          this.submitDelete(ids);
        })
        .catch(() => {});
    },
    async submitDelete(ids) {
      const useMock = true;
      if (!useMock) {
        const res = await batchDeleteAiWarning({ ids });
        if (res?.code !== 200) return;
      } else {
        this.mockDataSource = this.mockDataSource.filter((item) => !ids.includes(item.id));
      }
      this.$message.success("删除成功");
      this.clearTableSelection();
      if (this.tableData.length === ids.length && this.page.pageNum > 1) {
        this.page.pageNum -= 1;
      }
      this.fetchTableData();
    },
    onBatchSyncMarket() {
      if (!this.selectedRows.length) return;
      const unsyncedRows = this.selectedRows.filter(
        (item) => item.marketSupervisionSync === MARKET_SYNC_UNSYNCED
      );
      if (!unsyncedRows.length) {
        this.$message.warning("所选预警均已同步市监局");
        return;
      }
      this.$confirm(
        `确认将选中的 ${unsyncedRows.length} 条未同步预警推送到市监局吗？`,
        "提示",
        {
          type: "warning",
        }
      )
        .then(() => {
          this.submitSyncMarket(unsyncedRows.map((item) => item.id));
        })
        .catch(() => {});
    },
    async submitSyncMarket(ids) {
      const useMock = true;
      if (!useMock) {
        const res = await syncAiWarningToMarket({ ids });
        if (res?.code !== 200) return;
      } else {
        this.mockDataSource.forEach((item) => {
          if (ids.includes(item.id)) {
            item.marketSupervisionSync = MARKET_SYNC_SYNCED;
          }
        });
      }
      this.$message.success("同步市监局请求已提交");
      this.clearTableSelection();
      this.fetchTableData();
    },
    onExport() {
      const params = this.getListQueryParams();
      this.exportLoading = true;
      exportAiWarning(params)
        .then((blob) => {
          if (!(blob instanceof Blob)) {
            this.$message.error("导出失败，请稍后重试");
            return;
          }
          const fileName = `AI预警_${formatTime(new Date(), "yyyyMMdd_HHmmss")}.xlsx`;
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
    async getRegionTreeList() {
      const res = await getRegionTree();
      if (res.code === 200) {
        this.orgList = Object.freeze(res.data[0].children);
        this.defaultExpandedKeys = [];
        this.getExpandedKeys(this.orgList);
      }
    },
    getExpandedKeys(dataList) {
      if (!dataList?.length) return;
      dataList.forEach((item) => {
        if (item.children?.length) {
          this.defaultExpandedKeys.push(item.id);
          this.getExpandedKeys(item.children);
        }
      });
    },
    bindFilterNode(val, data, node) {
      if (!val) return true;
      let parentNode = node.parent;
      let labels = [data.name];
      let level = 1;
      while (level < node.level) {
        labels = [...labels, parentNode.data.name];
        parentNode = parentNode.parent;
        level++;
      }
      return labels.some((label) => label.indexOf(val) !== -1);
    },
    onHandleNodeClick(data) {
      if (data.leaf) {
        this.regionUserIds.regionId = "";
        this.regionUserIds.userId = data.id;
      } else {
        this.regionUserIds.userId = "";
        this.regionUserIds.regionId = data.id;
      }
      this.page.pageNum = 1;
      this.clearTableSelection();
      this.fetchTableData();
    },
    async bindLoadData(node, resolve) {
      if (node.level === 0) {
        await this.getRegionTreeList();
        return resolve(
          this.orgList.map((item) => ({
            ...item,
          }))
        );
      }
      if (node.level < 2) {
        const tmpList = this.getChildrenList(node.data.id);
        return resolve(
          tmpList.map((item) => ({
            ...item,
          }))
        );
      }
      if (node.level === 2) {
        const params = { regionId: node.data.id };
        let tmpList = [];
        const res = await getUserByRegionId(params);
        if (res.code === 200) {
          tmpList = res.data;
        }
        return resolve(
          tmpList.map((item) => ({
            ...item,
          }))
        );
      }
      return resolve([]);
    },
    getChildrenList(targetId) {
      let tmpList = null;
      function traverseFun(dataList) {
        if (!dataList?.length || tmpList) {
          return;
        }
        for (const element of dataList) {
          if (element.id === targetId) {
            tmpList = element.children || [];
            break;
          } else traverseFun(element.children);
        }
      }
      traverseFun(this.orgList);
      return tmpList;
    },
    onPageChange() {
      this.fetchTableData();
    },
  },
};
</script>

<style scoped lang="scss">
.ai-warning {
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: flex-start;
  align-items: center;

  .left {
    width: 318px;
    height: 100%;
    margin-right: 16px;

    ::v-deep .vbw-box-content {
      height: 100%;
      width: 100%;
    }

    .title {
      width: 100%;
      height: 24px;
      font-family: PingFangSC-Medium;
      font-weight: 500;
      font-size: 16px;
      color: #262626;
      letter-spacing: 0;
      line-height: 24px;
      margin: 8px 0 16px;
    }

    ::v-deep .el-input {
      width: 286px !important;

      &__inner {
        width: 100%;
        border-radius: 4px;
      }
    }

    .tree {
      margin-top: 16px;
      height: calc(100% - 96px);
      overflow: auto;
    }
  }

  .right {
    width: calc(100% - 334px);
    height: 100%;

    .search-header {
      width: 100%;
      height: 80px;

      ::v-deep .vbw-box-content {
        height: 100%;
        width: 100%;
        display: flex;
        justify-content: flex-start;
        align-items: center;
      }

      .search-header-form {
        flex: 80%;
        display: flex;
        justify-content: flex-start;
        align-items: center;
        gap: 8px;

        .form-item {
          display: flex;
          justify-content: flex-start;
          align-items: center;

          .label {
            width: 70px;
            height: 22px;
            line-height: 22px;
            font-weight: 400;
            font-size: 14px;
            color: #262626;
            flex-shrink: 0;
          }

          ::v-deep .el-date-editor--daterange {
            width: 240px;
          }
        }
      }

      .search-header-btn {
        flex: 15%;
        display: flex;
        justify-content: flex-end;
        align-items: center;
      }
    }

    .content {
      height: calc(100% - 96px);

      ::v-deep .vbw-box-content {
        height: 100%;
        width: 100%;
        padding-bottom: 8px !important;
      }

      .content-title {
        display: flex;
        justify-content: space-between;
        align-items: center;
        height: 32px;

        &-actions {
          display: flex;
          align-items: center;
          gap: 8px;
        }
      }

      .has-data {
        width: 100%;
        height: calc(100% - 48px);
        margin-top: 16px;

        .paging {
          width: 100%;
          height: 56px;
          margin-top: 16px;
          padding: 12px 0;
        }

        ::v-deep .el-table {
          th,
          td {
            height: 54px;
          }
        }

        .warning-image {
          width: 56px;
          height: 42px;
          border-radius: 4px;
        }
      }

      .vbw-empty {
        height: calc(100% - 48px);
      }
    }
  }
}

.detail-form {
  ::v-deep .el-input.is-disabled .el-input__inner,
  ::v-deep .el-textarea.is-disabled .el-textarea__inner {
    color: #595959;
  }
}

.detail-image {
  width: 100%;
  max-height: 240px;
}
</style>
