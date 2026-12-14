<template>
  <div class="resource">
    <!-- 头部搜索栏 -->
    <vbw-box is-form>
      <el-form
        :model="resourceForm"
        label-width="80px"
        inline
      >
        <!-- 资源包名称 -->
        <el-form-item label="资源包ID:">
          <el-input
            v-model="resourceForm.resourceId"
            placeholder="请输入资源包ID"
            clearable
            @input="val => (resourceForm.resourceId = val.replace(/\D/g, ''))"
          />
        </el-form-item>
        <!-- 下单时间 -->
        <el-form-item label="下单时间:">
          <el-date-picker
            v-model="resourceForm.orderTime"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="yyyy-MM-dd"
            size="small"
          />
        </el-form-item>
        <!-- 用户账号 -->
        <el-form-item label="用户账号:">
          <el-input
            v-model="resourceForm.username"
            placeholder="请输入用户账号"
            clearable
            maxlength="11"
          />
        </el-form-item>
        <!-- 宽带账号 -->
        <el-form-item label="宽带账号:">
          <el-input
            v-model="resourceForm.serialNumber"
            placeholder="请输入宽带账号"
            clearable
          />
        </el-form-item>
        <!-- 下单来源 -->
        <el-form-item label="下单来源:">
          <el-select
            v-model="resourceForm.orderSource"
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
          <el-button
            type="default"
            @click="onReset"
          >
            重 置
          </el-button>
          <el-button
            type="primary"
            @click="onSearch"
          >
            查 询
          </el-button>
        </el-form-item>
      </el-form>
    </vbw-box>
    <!-- 内容部分 -->
    <vbw-box
      isMargin
      class="content"
    >
      <div class="content-title">
        <vbw-title title="视频资源包" />
        <el-button
          type="primary"
          icon="el-icon-plus"
          @click="onAdd"
        >
          下发资源包
        </el-button>
      </div>
      <!-- 统计数据 -->
      <div class="statistic">
        <!-- 总量 -->
        <div class="statistic-item total">
          <img
            src="@/assets/images/admin/resource/icon_total.png"
            class="statistic-icon"
            alt="总量"
          />
          <div class="text">
            <span class="title">总量</span>
            <div class="value">
              <span
                class="number"
                v-loading="statisticLoading"
              >
                {{ statisticData.total }}
              </span>
              <span class="unit">个</span>
            </div>
          </div>
        </div>
        <!-- 使用中 -->
        <div class="statistic-item using">
          <img
            src="@/assets/images/admin/resource/icon_using.png"
            class="statistic-icon"
            alt="使用中"
          />
          <div class="text">
            <span class="title">使用中</span>
            <div class="value">
              <div
                class="number"
                v-loading="statisticLoading"
              >
                {{ statisticData.usingCount }}
              </div>
              <div class="unit">个</div>
            </div>
          </div>
        </div>
        <!-- 未使用 -->
        <div class="statistic-item unused">
          <img
            src="@/assets/images/admin/resource/icon_unused.png"
            class="statistic-icon"
            alt="未使用"
          />
          <div class="text">
            <span class="title">未使用</span>
            <div class="value">
              <div
                class="number"
                v-loading="statisticLoading"
              >
                {{ statisticData.notUsingCount }}
              </div>
              <div class="unit">个</div>
            </div>
          </div>
        </div>
        <!-- 已过期 -->
        <div class="statistic-item expired">
          <img
            src="@/assets/images/admin/resource/icon_expired.png"
            class="statistic-icon"
            alt="已过期"
          />
          <div class="text">
            <span class="title">已过期</span>
            <div class="value">
              <div
                class="number"
                v-loading="statisticLoading"
              >
                {{ statisticData.outPeriodCount }}
              </div>
              <div class="unit">个</div>
            </div>
          </div>
        </div>
      </div>
      <el-tabs
        v-model="activeTab"
        @tab-click="handleTabClick"
      >
        <el-tab-pane label="云存储" name="1" />
        <el-tab-pane label="AI算法" name="2" />
        <el-tab-pane label="平台推送" name="3" />
      </el-tabs>
      <div class="tab-pane-content">
        <div
          class="has-data"
          v-if="tableData.length"
        >
          <el-table
            :data="tableData"
            height="100%"
            v-loading="loading"
          >
            <!-- 序号 -->
            <el-table-column
              type="index"
              align="left"
              label="序号"
              :index="bindCurrentIndex"
              width="80"
            />
            <!-- 资源包ID -->
            <el-table-column
              prop="id"
              label="资源包ID"
              min-width="200"
              show-overflow-tooltip
            />
            <!-- 云存天数 -->
            <el-table-column
              prop="cloudRecordDays"
              label="云存天数"
              min-width="120"
              v-if="activeTab === '1'"
            />
            <!-- 场景 -->
            <el-table-column
              prop="algorithmSceneName"
              label="算法场景"
              min-width="200"
              show-overflow-tooltip
              v-if="activeTab === '2'"
            />
            <!-- 用户账号 -->
            <el-table-column
              prop="username"
              min-width="120"
              :formatter="bindFormatter"
            >
              <!-- 头部可进行脱敏与明文展示 -->
              <template #header>
                <div class="username">
                  <span class="text">用户账号</span>
                  <img
                    class="icon"
                    :src="require(`@/assets/images/login/icon_eye_${isShow ? 'show' : 'hide'}.png`)"
                    @click="isShow = !isShow"
                  />
                </div>
              </template>
            </el-table-column>
            <!-- 使用状态 -->
            <el-table-column
              prop="usingStatus"
              label="使用量"
              min-width="120"
              show-overflow-tooltip
            />
            <el-table-column
              prop="serialNumber"
              label="宽带账号/接入号"
              min-width="180"
              show-overflow-tooltip
            />
            <!-- 生效时间 -->
            <el-table-column
              prop="startDate"
              label="生效时间"
              min-width="180"
              show-overflow-tooltip
            />
            <!-- 失效时间 -->
            <el-table-column
              prop="endDate"
              label="失效时间"
              min-width="180"
              show-overflow-tooltip
            />
            <!-- 剩余有效期 -->
            <el-table-column
              prop="remainPeriod"
              label="剩余有效期"
              min-width="120"
              :formatter="(row, column, cellValue) => `${cellValue}天`"
              show-overflow-tooltip
            />
            <!-- 下单时间 -->
            <el-table-column
              prop="createTime"
              label="下单时间"
              min-width="200"
              show-overflow-tooltip
            />
            <!-- 下单来源 -->
            <el-table-column
              prop="orderSource"
              label="下单来源"
              min-width="120"
              :formatter="formatOrderSource"
              show-overflow-tooltip
            />
            <!-- 操作：仅云存储需要详情 -->
            <el-table-column
              prop="createTime"
              label="操作"
              min-width="150"
              v-if="activeTab === '1'"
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
        </div>
        <vbw-empty
          v-loading="loading"
          v-else
        />
        <div class="pagination">
          <vbw-pagination
            :total="total"
            :page-num.sync="page.pageNum"
            :page-size.sync="page.pageSize"
            @change="onPageChange"
          />
        </div>
      </div>
    </vbw-box>
    <ResourceAdd
      ref="resourceAdd"
      @confirm="onSearch"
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
      @resource-change="getTableData"
    />
  </div>
</template>

<script>
import { getAlgorithmList, getStatisticData } from "@/api/admin/resource";
import { maskPhone } from "@/utils/common";
import ResourceAdd from "@/views/admin/resource/components/resource-add/index.vue";
// 绑定云存设备弹窗
import CloudDialog from "@/views/user/resource/components/cloud-dialog/";
// 绑定AI场景包弹窗
import AiDialog from "@/views/user/resource/components/ai-dialog/";
// 设备列表
import deviceList from "@/views/user/resource/components/device-list";

export default {
  name: "AdminResource",
  components: {
    ResourceAdd,
    CloudDialog,
    AiDialog,
    deviceList,
  },
  data() {
    return {
      resourceForm: {
        // 资源包名称
        resourceId: "",
        // 下单时间
        orderTime: "",
        // 用户账号
        username: "",
        // 宽带账号
        serialNumber: "",
        // 下单来源：空=全部（不传），1=普通CBSS，2=云网小微
        orderSource: "",
      },
      // 分页数据
      page: {
        // 当前页
        pageNum: 1,
        // 当前页数量
        pageSize: 10,
      },
      // 搜索传值
      searchForm: {},
      // 表格数据
      tableData: [],
      // 是否展示
      isShow: false,
      // 表格加载中
      loading: false,
      // 统计数据
      statisticData: {
        total: 0,
        usingCount: 0,
        notUsingCount: 0,
        outPeriodCount: 0,
      },
      // 统计数据加载
      statisticLoading: false,
      // 当前激活的tab
      activeTab: "1",
    };
  },
  created() {
    this.getStatisticData();
    this.getTableData();
  },
  methods: {
    /**
     * @description: 表格用户名格式化
     * @param row
     * @param column
     * @param cellValue
     * @returns {*|string|string}
     */
    bindFormatter(row, column, cellValue) {
      if (!cellValue) return "—";
      return this.isShow ? cellValue : maskPhone(cellValue);
    },
    /**
     * @description: 下单来源格式化
     * @param row
     * @param column
     * @param cellValue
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
     * @description: 获取统计数据
     * @return {*}
     */
    getStatisticData() {
      this.statisticLoading = true;
      getStatisticData(this.searchForm)
        .then((res) => {
          this.statisticData = res.data;
        })
        .finally(() => {
          this.statisticLoading = false;
        });
    },
    /**
     * @description: 获取表格数据
     * @return {*}
     */
    getTableData() {
      this.loading = true;
      const data = {
        ...this.page,
        ...this.searchForm,
        resourceType: this.activeTab,
      };
      getAlgorithmList(data)
        .then((res) => {
          this.tableData = res.data.records;
          this.total = res.data.total;
        })
        .finally(() => {
          this.loading = false;
        });
    },
    /**
     * @description: 获取当前序号
     * @param {*} index 当前table默认序号
     * @return {*}
     */
    bindCurrentIndex(index) {
      return index + this.page.pageSize * (this.page.pageNum - 1) + 1;
    },
    /**
     * @description: 搜索按钮
     * @return {*}
     */
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = { ...this.resourceForm };
      if (this.resourceForm.orderTime) {
        this.searchForm.orderStart = this.resourceForm.orderTime[0];
        this.searchForm.orderEnd = this.resourceForm.orderTime[1];
      } else {
        this.searchForm.orderStart = "";
        this.searchForm.orderEnd = "";
      }
      delete this.searchForm.orderTime;
      if (!this.searchForm.orderSource) {
        delete this.searchForm.orderSource;
      }
      this.getStatisticData();
      this.getTableData();
    },
    /**
     * @description: 重置按钮
     * @return {*}
     */
    onReset() {
      const initData = this.$options.data();
      this.resourceForm = initData.resourceForm;
      this.searchForm = initData.searchForm;
      this.page = initData.page;
      this.getStatisticData();
      this.getTableData();
    },
    /**
     * @description: 分页器变化
     * @return {*}
     */
    onPageChange() {
      this.getTableData();
    },
    /**
     * 添加
     */
    onAdd() {
      this.$refs.resourceAdd.openDialog();
    },
    /**
     * @description: 切换tab
     * @param tab
     * @return {*}
     */
    handleTabClick(tab) {
      this.activeTab = tab.name;
      this.page.pageNum = 1;
      this.getTableData();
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
     * AI 配置弹窗保存成功后，刷新当前设备列表
     */
    onAiSaveSuccess() {
      this.onSearch();
      if (this.$refs.deviceList && typeof this.$refs.deviceList.getList === "function") {
        this.$refs.deviceList.getList();
      }
    },
  },
};
</script>
<style scoped lang="scss">
.resource {
  width: 100%;
  height: 100%;
  ::v-deep .vbw-box:first-child {
    .el-form {
      &-item:last-child {
        float: right;
      }
    }
  }
  ::v-deep .el-form-item {
    margin-right: 0;
  }
  .content {
    height: calc(100% - 106px);
    display: flex;
    flex-direction: column;
    &-title {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }
    ::v-deep .vbw-box-content {
      height: 100%;
      width: 100%;
      padding-bottom: 8px !important;
      display: flex;
      flex-direction: column;
    }

    .vbw-title {
      height: 16px;
    }

    .statistic {
      width: 100%;
      height: 170px;
      flex-shrink: 0;
      margin-top: 16px;
      margin-bottom: 32px;
      padding: 0 16px;
      display: flex;
      justify-content: flex-start;
      align-items: center;
      gap: 24px;
      &-item {
        height: 100%;
        width: calc((100% - 72px) / 4);
        border-radius: 8.59px;
        position: relative;
      }
      &-icon {
        width: 70px;
        height: 70px;
        position: absolute;
        left: 40px;
        top: 54px;
      }
      .text {
        position: absolute;
        left: 150px;
        top: 41px;
        .title {
          height: 30px;
          line-height: 30px;
          font-weight: 400;
          font-size: 22px;
          color: #262626;
        }
        .value {
          height: 46px;
          display: flex;
          justify-content: flex-start;
          align-items: flex-end;
          margin-top: 10px;
          .number {
            height: 46px;
            line-height: 46px;
            font-family: PingFangSC-SNaNpxibold;
            font-weight: 600;
            font-size: 46px;
            color: #4d4d4d;
          }
          .unit {
            height: 32px;
            line-height: 32px;
            font-weight: 400;
            font-size: 22px;
            color: #262626;
            margin-left: 8px;
          }
        }
      }
      .total {
        background-image: linear-gradient(180deg, #e4eeff 0%, #ffffff 34%);
        border: 1.5px solid #bbc8f3;
        &::before {
          width: 100%;
          height: 12px;
          position: absolute;
          content: "";
          top: 0;
          left: 0;
          background: #114ffe;
          border-radius: 8.59px 8.59px 0 0;
        }
      }
      .using {
        background-image: linear-gradient(180deg, #e4fff6 0%, #ffffff 33%);
        border: 1.5px solid #afeee2;
        &::before {
          width: 100%;
          height: 12px;
          position: absolute;
          content: "";
          top: 0;
          left: 0;
          background: #33ccb2;
          border-radius: 8.59px 8.59px 0 0;
        }
      }
      .unused {
        background-image: linear-gradient(180deg, #fff4e4 0%, #ffffff 33%);
        border: 1.5px solid #ffe8b9;
        &::before {
          width: 100%;
          height: 12px;
          position: absolute;
          content: "";
          top: 0;
          left: 0;
          background: #ffa300;
          border-radius: 8.59px 8.59px 0 0;
        }
      }
      .expired {
        background-image: linear-gradient(180deg, #e6eff3 0%, #ffffff 32%);
        border: 1.5px solid #e5eef3;
        &::before {
          width: 100%;
          height: 12px;
          position: absolute;
          content: "";
          top: 0;
          left: 0;
          background: #cfdee5;
          border-radius: 8.59px 8.59px 0 0;
        }
      }
    }

    ::v-deep .el-tabs__content {
      flex: 1;
      display: flex;
      flex-direction: column;
    }
    ::v-deep .el-tab-pane {
      height: 100%;
    }

    .tab-pane-content {
      flex: 1;
      display: flex;
      flex-direction: column;
    }

    .has-data {
      width: 100%;
      flex: 1;

      ::v-deep .el-table {
        th,
        td {
          height: 54px;
        }
        .username {
          display: flex;
          align-items: center;
          gap: 8px;
          .icon {
            cursor: pointer;
            width: 20px;
            height: 20px;
          }
        }
      }
    }

    .pagination {
      width: 100%;
      height: 56px;
      padding: 12px 0;
      margin-top: 16px;
    }
    .vbw-empty {
      height: 100%;
    }
  }
}
</style>
