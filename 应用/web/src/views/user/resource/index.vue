<template>
  <div class="resource">
    <!-- 资源包表单的盒子 -->
    <vbw-box is-form>
      <!-- 顶部切换标签 -->
      <el-tabs
        v-model="activeTab"
        class="resource-tabs"
        @tab-click="onTabChange"
      >
        <el-tab-pane
          label="云存储"
          name="1"
        />
        <el-tab-pane
          label="AI算法"
          name="2"
        />
        <el-tab-pane
          label="平台推送"
          name="3"
        />
      </el-tabs>
      <el-form
        :model="resourceBindForm"
        inline
      >
        <!-- <el-form-item label="资源包信息:">
          <el-input
            v-model="resourceBindForm.resourceInfo"
            placeholder="请输入资源包信息"
            clearable
            maxlength="25"
          />
        </el-form-item> -->
        <el-form-item label="有效时间:">
          <el-date-picker
            v-model="resourceBindForm.timeRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="yyyy-MM-dd"
          />
        </el-form-item>
        <el-form-item label="宽带账号:">
          <el-input
            v-model="resourceBindForm.serialNumber"
            placeholder="请输入宽带账号/接入号"
            clearable
          />
        </el-form-item>
        <el-form-item label="下单来源:">
          <el-select
            v-model="resourceBindForm.orderSource"
            placeholder="全部"
            clearable
          >
            <el-option
              label="普通CBSS"
              value="1"
            />
            <el-option
              label="云网小微"
              value="2"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button @click="onReset">重 置</el-button>
          <el-button
            @click="onSearch"
            type="primary"
          >
            查 询
          </el-button>
        </el-form-item>
      </el-form>
    </vbw-box>
    <!-- 资源包表单的盒子 -->
    <vbw-box
      is-margin
      v-if="resourceList.length"
    >
      <vbw-title :title="'资源包管理'" />
      <el-table
        v-loading="isTableLoading"
        :data="resourceList"
        height="calc(100% - 70px)"
      >
        <!-- 序号 -->
        <el-table-column
          label="序号"
          min-width="50"
          :formatter="bindStartNumber"
        />
        <el-table-column
          prop="id"
          label="资源包ID"
          show-overflow-tooltip
          min-width="180"
        />
        <el-table-column
          prop="cloudRecordDays"
          label="云存天数"
          show-overflow-tooltip
          min-width="180"
          v-if="activeTab === '1'"
        />
        <el-table-column
          prop="scene"
          label="场景"
          show-overflow-tooltip
          min-width="180"
          v-if="activeTab === '2'"
        />
        <el-table-column
          prop="serialNumber"
          label="宽带账号/接入号"
          show-overflow-tooltip
          min-width="180"
        />
        <el-table-column
          prop="orderSource"
          label="下单来源"
          show-overflow-tooltip
          min-width="120"
          :formatter="formatOrderSource"
        />
        <!-- 生效时间 -->
        <el-table-column
          prop="startDate"
          label="生效时间"
          min-width="120"
        />
        <!-- 失效时间 -->
        <el-table-column
          prop="endDate"
          label="失效时间"
          min-width="120"
        />
        <!-- 剩余有效期 -->
        <el-table-column
          prop="remainPeriod"
          label="剩余有效期"
          min-width="100"
          :formatter="bindRemainPeriod"
        />
        <!-- 绑定设备 -->
        <el-table-column
          prop="usingStatus"
          label="使用量"
          min-width="80"
        />
        <!-- 操作 -->
        <el-table-column
          prop="createTime"
          label="操作"
          min-width="150"
        >
          <template #default="scoped">
            <el-button
              type="text"
              size="small"
              @click="onShowDevice(scoped.row)"
            >
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <vbw-pagination
        v-if="total > 0"
        :total="total"
        :page-size.sync="page.pageSize"
        :page-num.sync="page.pageNum"
        @change="onPaginationChange"
      />
    </vbw-box>
    <!-- 空数据的盒子 -->
    <vbw-empty
      v-else
      v-loading="isTableLoading"
    />
    <!-- 云存设备详情弹窗 -->
    <CloudDialog ref="cloudDeviceDialog" />
    <!-- AI场景包详情弹窗 -->
    <AiDialog
      ref="aiDeviceDialog"
      @save-success="onAiSaveSuccess"
    />
    <!-- 设备列表 -->
    <deviceList
      ref="deviceList"
      @config="onConfig"
      @resource-change="getResourceList"
    />
  </div>
</template>

<script>
import { getResourceList } from "@/api/user/resource";
// 深拷贝函数
import { deepClone } from "@/utils/common";
// 绑定云存设备弹窗
import CloudDialog from "./components/cloud-dialog/";
// 绑定AI场景包弹窗
import AiDialog from "./components/ai-dialog/";
// 设备列表
import deviceList from "./components/device-list";
export default {
  name: "Resource",
  components: {
    CloudDialog,
    AiDialog,
    deviceList,
  },
  data() {
    return {
      // 顶部标签当前选中
      activeTab: "1",
      // 资源包表单绑定数据
      resourceBindForm: deepClone(this.initForm),
      // 查询表单数据
      resourceQueryForm: deepClone(this.initForm),
      // 分页数据
      page: {
        // 当前页
        pageNum: 1,
        // 当前页数量
        pageSize: 10,
      },
      // 资源管理列表
      resourceList: [],
      // 表格加载
      isTableLoading: false,
      // 数据总量
      total: 0,
    };
  },
  beforeCreate() {
    this.initForm = {
      // 资源包信息
      resourceInfo: "",
      // 有效时间
      timeRange: [],
      // 宽带账号/接入号
      serialNumber: "",
      // 下单来源：空=全部（不传），1=普通CBSS，2=云网小微
      orderSource: "",
    };
  },
  created() {
    this.getResourceList();
  },
  methods: {
    /**
     * 序列值
     * @param {Object} row 当前行数据
     * @param {Object} column 当前列数据
     * @param {Object} cellValue 当前单元格数据
     * @param {Number} index 当前行索引
     */
    bindStartNumber(row, column, cellValue, index) {
      return (this.page.pageNum - 1) * this.page.pageSize + index + 1;
    },
    /**
     * 资源包信息
     * @param {Object} row 当前行数据
     */
    bindResourceInfo(row) {
      if (Number(row.cloudRecordDays) === 0 && !row.scene) return "视频纳管";
      return row.scene ? row.cloudRecordDays + "天云存储，" + row.scene : row.cloudRecordDays + "天云存储";
    },
    /**
     * 剩余有效期显示
     * @param {Object} row 当前行数据
     */
    bindRemainPeriod(row) {
      return row.remainPeriod ? row.remainPeriod + "天" : "0天";
    },
    /**
     * 下单来源格式化
     * @param {Object} row 当前行数据
     * @param {Object} column 当前列数据
     * @param {*} cellValue 当前单元格数据
     * @returns {string}
     */
    formatOrderSource(row, column, cellValue) {
      const orderSourceMap = {
        1: "普通CBSS",
        2: "云网小微",
      };
      if (!cellValue) return "—";
      return orderSourceMap[cellValue] || cellValue;
    },
    /**
     * 获取资源包数据
     */
    getResourceList() {
      const data = {
        ...this.page,
        resourceInfo: this.resourceQueryForm.resourceInfo,
        startTime: this.resourceQueryForm.timeRange.length ? this.resourceQueryForm.timeRange[0] : "",
        endTime: this.resourceQueryForm.timeRange.length ? this.resourceQueryForm.timeRange[1] : "",
        serialNumber: this.resourceQueryForm.serialNumber,
        resourceType: this.activeTab,
      };
      if (this.resourceQueryForm.orderSource) {
        data.orderSource = this.resourceQueryForm.orderSource;
      }
      this.isTableLoading = true;
      getResourceList(data)
        .then((res) => {
          this.resourceList = res.data.records;
          this.total = res.data.total;
        })
        .finally(() => {
          this.isTableLoading = false;
        });
    },
    /**
     * 展示设备详情
     * @param {*} row 当前行
     */
    onShowDevice(row) {
      this.$refs.deviceList.open(row, this.activeTab);
    },
    /**
     * 配置
     * @param row
     */
    onConfig(row) {
      if (row.resourceType) {
        // AI场景包设备详情
        this.$refs.aiDeviceDialog.openDetailDialog(row);
      } else {
        // 云存设备详情
        this.$refs.cloudDeviceDialog.openDetailDialog(row);
      }
    },
    /**
     *  查询
     */
    onSearch() {
      this.page.pageNum = 1;
      this.resourceBindForm.timeRange = this.resourceBindForm.timeRange || [];
      this.resourceQueryForm = deepClone(this.resourceBindForm);
      this.getResourceList();
    },
    /**
     * 重置
     */
    onReset() {
      // 重置回第一页
      this.page.pageNum = 1;
      this.resourceBindForm = deepClone(this.initForm);
      this.resourceQueryForm = deepClone(this.initForm);
      this.getResourceList();
    },
    /**
     * 当前页数据量发生变化
     */
    onPaginationChange() {
      this.getResourceList();
    },
    /**
     * 顶部标签切换
     */
     onTabChange() {
      this.page.pageNum = 1;
      this.getResourceList();
    },
    /**
     * AI 配置弹窗保存成功后，刷新当前设备列表
     */
    onAiSaveSuccess() {
      this.onSearch()
      if (this.$refs.deviceList && typeof this.$refs.deviceList.getList === "function") {
        this.$refs.deviceList.getList();
      }
    },
  },
};
</script>

<style scoped lang="scss">
.resource {
  height: 100% !important;
  ::v-deep .vbw-box:first-child {
    .resource-tabs {
      margin-bottom: 8px;
      .el-tabs__header {
        margin-bottom: 12px;
      }
    }
    .el-form {
      &-item:last-child {
        float: right;
      }
    }
  }
  ::v-deep .vbw-box:nth-child(2) {
    height: calc(100% - 96px);
    .vbw-box-content {
      height: 100% !important;
      .vbw-title {
        margin-bottom: 16px;
      }
      .vbw-pagination {
        margin-top: 10px;
      }
    }
  }
  .vbw-empty {
    height: calc(100% - 90px);
    margin-top: 10px;
  }
}
</style>
