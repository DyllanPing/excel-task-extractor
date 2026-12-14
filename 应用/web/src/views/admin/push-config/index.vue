<!--
 * @Description: AI预警列表（左侧组织树 + 右侧列表）
-->
<template>
  <div class="push-config">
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
              maxlength="50"
              placeholder="请输入设备名称"
            />
          </div>
          <div class="form-item">
            <div class="label">告警类型：</div>
            <el-input
              v-model="formBinding.alarmType"
              clearable
              maxlength="50"
              placeholder="请输入告警类型"
            />
          </div>
          <div class="form-item">
            <div class="label">推送方式：</div>
            <el-select v-model="formBinding.pushMethod" placeholder="请选择" clearable>
              <el-option
                v-for="item in pushMethodOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </div>
        </div>
        <div class="search-header-btn">
          <el-button type="default" @click="onReset">重 置</el-button>
          <el-button type="primary" @click="onSearch">查 询</el-button>
        </div>
      </vbw-box>

      <vbw-box isMargin class="content">
        <div class="content-title">
          <vbw-title title="AI预警列表" />
          <el-button
            type="primary"
            :disabled="!selectedRows.length"
            @click="onBatchPushChange"
          >
            批量推送变更
          </el-button>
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
            <el-table-column type="selection" width="55" align="center" reserve-selection />
            <el-table-column
              prop="deviceName"
              label="设备名称"
              show-overflow-tooltip
              min-width="200"
            />
            <el-table-column
              prop="district"
              label="区县"
              show-overflow-tooltip
              min-width="120"
            />
            <el-table-column
              prop="alarmType"
              label="告警类型"
              show-overflow-tooltip
              min-width="140"
            />
            <el-table-column
              prop="occurTime"
              label="发生时间"
              show-overflow-tooltip
              min-width="180"
            />
            <el-table-column label="推送方式" min-width="120">
              <template #default="{ row }">
                {{ getPushMethodLabel(row.pushMethod) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="text" @click="onSinglePushChange(row)">推送变更</el-button>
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
      :title="pushChangeDialogTitle"
      :visible="pushChangeDialogVisible"
      width="520px"
      @cancel="onClosePushChangeDialog"
      @confirm="onConfirmPushChange"
    >
      <div class="push-change-tip">{{ pushChangeTip }}</div>
      <el-form label-width="90px">
        <el-form-item label="推送方式" required>
          <el-radio-group v-model="pushChangeForm.pushMethod">
            <el-radio
              v-for="item in pushMethodOptions"
              :key="item.value"
              :label="item.value"
            >
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </vbw-dialog>
  </div>
</template>

<script>
import { getUserByRegionId, getRegionTree } from "@/api/admin/device";
import { changePushMethod } from "@/api/admin/push-config";
import { deepClone } from "@/utils/common";

const PUSH_METHOD_IMMEDIATE = 1;
const PUSH_METHOD_MANUAL = 2;

const PUSH_METHOD_OPTIONS = [
  { label: "立即推送", value: PUSH_METHOD_IMMEDIATE },
  { label: "人工推送", value: PUSH_METHOD_MANUAL },
];

function createMockData() {
  return [
    {
      id: 1,
      deviceName: "深圳市福田区XX餐厅-A",
      district: "福田区",
      alarmType: "口罩未佩戴",
      occurTime: "2026-04-24 10:30:00",
      pushMethod: PUSH_METHOD_IMMEDIATE,
      regionId: "440304",
    },
    {
      id: 2,
      deviceName: "深圳市南山区XX超市-B",
      district: "南山区",
      alarmType: "未穿工作服",
      occurTime: "2026-04-24 09:15:00",
      pushMethod: PUSH_METHOD_MANUAL,
      regionId: "440305",
    },
    {
      id: 3,
      deviceName: "深圳市罗湖区XX酒店-C",
      district: "罗湖区",
      alarmType: "鼠患检测",
      occurTime: "2026-04-23 18:42:00",
      pushMethod: PUSH_METHOD_IMMEDIATE,
      regionId: "440303",
    },
    {
      id: 4,
      deviceName: "深圳市宝安区XX食堂-D",
      district: "宝安区",
      alarmType: "口罩未佩戴",
      occurTime: "2026-04-23 12:08:00",
      pushMethod: PUSH_METHOD_MANUAL,
      regionId: "440306",
    },
    {
      id: 5,
      deviceName: "深圳市龙岗区XX餐厅-E",
      district: "龙岗区",
      alarmType: "地面油污",
      occurTime: "2026-04-22 16:20:00",
      pushMethod: PUSH_METHOD_IMMEDIATE,
      regionId: "440307",
    },
  ];
}

export default {
  name: "AdminPushConfig",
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
      mockDataSource: createMockData(),
      selectedRows: [],
      pushChangeDialogVisible: false,
      pushChangeMode: "single",
      pushChangeTargets: [],
      pushChangeForm: {
        pushMethod: PUSH_METHOD_IMMEDIATE,
      },
      pushMethodOptions: PUSH_METHOD_OPTIONS,
    };
  },
  computed: {
    pushChangeDialogTitle() {
      return this.pushChangeMode === "batch" ? "批量推送变更" : "推送变更";
    },
    pushChangeTip() {
      if (this.pushChangeMode === "batch") {
        return `已选择 ${this.pushChangeTargets.length} 条预警`;
      }
      const deviceName = this.pushChangeTargets[0]?.deviceName || "";
      return `设备：${deviceName}`;
    },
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
      alarmType: "",
      pushMethod: "",
    };
  },
  created() {
    this.fetchTableData();
  },
  methods: {
    bindRowKey(row) {
      return row.id;
    },
    getPushMethodLabel(value) {
      return PUSH_METHOD_OPTIONS.find((item) => item.value === value)?.label || "-";
    },
    fetchTableData() {
      this.loading = true;
      Promise.resolve()
        .then(() => {
          let list = [...this.mockDataSource];
          const deviceName = (this.searchForm.deviceName || "").trim();
          const alarmType = (this.searchForm.alarmType || "").trim();
          const pushMethod = this.searchForm.pushMethod;
          if (deviceName) {
            list = list.filter((item) => item.deviceName.includes(deviceName));
          }
          if (alarmType) {
            list = list.filter((item) => item.alarmType.includes(alarmType));
          }
          if (pushMethod) {
            list = list.filter((item) => item.pushMethod === pushMethod);
          }
          if (this.regionUserIds.regionId) {
            const regionId = this.regionUserIds.regionId;
            list = list.filter((item) => item.regionId === regionId);
          }
          this.total = list.length;
          const start = (this.page.pageNum - 1) * this.page.pageSize;
          this.tableData = list.slice(start, start + this.page.pageSize);
        })
        .finally(() => {
          this.loading = false;
        });
    },
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = { ...this.formBinding };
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
    onSinglePushChange(row) {
      this.pushChangeMode = "single";
      this.pushChangeTargets = [row];
      this.pushChangeForm.pushMethod = row.pushMethod;
      this.pushChangeDialogVisible = true;
    },
    onBatchPushChange() {
      if (!this.selectedRows.length) return;
      this.pushChangeMode = "batch";
      this.pushChangeTargets = [...this.selectedRows];
      this.pushChangeForm.pushMethod = this.selectedRows[0].pushMethod;
      this.pushChangeDialogVisible = true;
    },
    onClosePushChangeDialog() {
      this.pushChangeDialogVisible = false;
      this.pushChangeTargets = [];
    },
    onConfirmPushChange() {
      const methodLabel = this.getPushMethodLabel(this.pushChangeForm.pushMethod);
      const confirmText =
        this.pushChangeMode === "batch"
          ? `确认将已选 ${this.pushChangeTargets.length} 条预警的推送方式变更为「${methodLabel}」吗？`
          : `确认将推送方式变更为「${methodLabel}」吗？`;
      this.$confirm(confirmText, "提示", {
        type: "warning",
      })
        .then(() => {
          this.submitPushChange();
        })
        .catch(() => {});
    },
    async submitPushChange() {
      const ids = this.pushChangeTargets.map((item) => item.id);
      const payload = {
        ids,
        pushMethod: this.pushChangeForm.pushMethod,
      };
      const res = await this.requestChangePushMethod(payload);
      if (res?.code !== 200) return;
      this.updateMockPushMethod(ids, payload.pushMethod);
      this.$message.success("推送方式变更成功");
      this.pushChangeDialogVisible = false;
      this.pushChangeTargets = [];
      this.clearTableSelection();
      this.fetchTableData();
    },
    /**
     * 变更推送方式：后端接入后将 useMock 设为 false
     */
    async requestChangePushMethod(payload) {
      const useMock = true;
      if (useMock) {
        return { code: 200 };
      }
      return changePushMethod(payload);
    },
    updateMockPushMethod(ids, pushMethod) {
      this.mockDataSource.forEach((item) => {
        if (ids.includes(item.id)) {
          item.pushMethod = pushMethod;
        }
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
.push-config {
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
      }

      .vbw-empty {
        height: calc(100% - 48px);
      }
    }
  }
}

.push-change-tip {
  margin-bottom: 16px;
  font-size: 14px;
  color: #595959;
  line-height: 22px;
}
</style>
