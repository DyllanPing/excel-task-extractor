<template>
  <div
    class="collection"
    v-loading="isLoading"
  >
    <!-- 头部搜索栏 -->
    <vbw-box is-form>
      <!-- 左边输入框 -->
      <el-form
        inline
        label-width="85px"
      >
        <!-- 告警类型 -->
        <el-form-item label="告警类型：">
          <el-select
            v-model="formBinding.algorithmId"
            placeholder="请选择"
            clearable
          >
            <el-option
              v-for="(item, index) in alarmType"
              :key="index"
              :label="item.algorithmName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <!-- 所属组织 -->
        <el-form-item label="所属组织：">
          <el-cascader
            v-model="formBinding.regionId"
            :options="orgList"
            :props="defaultParams"
            clearable
          />
        </el-form-item>
        <!-- 告警时间 -->
        <el-form-item label="告警时间：">
          <el-date-picker
            v-model="formBinding.timeRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            format="yyyy-MM-dd"
            value-format="yyyy-MM-dd"
          />
        </el-form-item>
        <!-- 确认误报 -->
        <el-form-item label="确认误报：">
          <el-select
            v-model="formBinding.confirmMisreport"
            placeholder="请选择"
            clearable
          >
            <el-option
              v-for="item in falseStatus"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <!-- 按钮 -->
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
    <!-- 表格以及分页器部分 -->
    <vbw-box
      is-margin
      v-if="falseDateList.length"
    >
      <vbw-title title="误报数据" />
      <el-table
        :data="falseDateList"
        height="calc(100% - 68px)"
      >
        <el-table-column
          label="序号"
          min-width="50"
          :formatter="bindStartNumber"
        />
        <!-- 检测图片 -->
        <el-table-column
          show-overflow-tooltip
          prop="algorithmName"
          label="检测图片"
          min-width="180"
        >
          <template #default="scope">
            <el-image
              :src="scope.row.imageUrl"
              :preview-src-list="[scope.row.imageUrl]"
            />
          </template>
        </el-table-column>
        <!-- 告警类型 -->
        <el-table-column
          prop="algorithmName"
          label="告警类型"
          show-overflow-tooltip
          min-width="180"
        />
        <!-- 设备编号 -->
        <el-table-column
          prop="deviceId"
          label="设备编号"
          show-overflow-tooltip
          min-width="190"
        />
        <!-- 所属组织 -->
        <el-table-column
          prop="regionName"
          label="所属组织"
          show-overflow-tooltip
          min-width="190"
        />
        <!-- 所属摄像头 -->
        <el-table-column
          prop="deviceName"
          label="所属摄像头"
          show-overflow-tooltip
          min-width="100"
        />
        <!-- 告警时间 -->
        <el-table-column
          prop="alarmTime"
          label="告警时间"
          show-overflow-tooltip
          min-width="180"
        />
        <el-table-column
          label="操作"
          min-width="180"
          fixed="right"
        >
          <template #default="scope">
            <el-select
              v-model="scope.row.confirmMisreport"
              placeholder="请选择"
              @change="onChangeMisreport(scope.row)"
            >
              <el-option
                v-for="item in falseStatus"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </template>
        </el-table-column>
      </el-table>
      <vbw-pagination
        :total="total"
        :page-size.sync="page.pageSize"
        :page-num.sync="page.pageNum"
        @change="onPaginationChange"
      />
    </vbw-box>
    <!-- 空数据页面 -->
    <vbw-empty v-else />
  </div>
</template>

<script>
import { getAlarmType, getRegionList, getFalseList, updateFalseList } from "@/api/collection/index";
import { deepClone } from "@/utils/common";
export default {
  name: "Collection",
  data() {
    return {
      // isLoading: true,
      // 表单绑定数据
      formBinding: deepClone(this.initForm),
      // 表单查询数据
      formQuery: deepClone(this.initForm),
      // 告警类型
      alarmType: [],
      // 所属组织
      orgList: [],
      // 列表数据总数
      total: 0,
      // 误报状态选项
      falseStatus: [
        {
          label: "是",
          value: 1,
        },
        {
          label: "否",
          value: 0,
        },
      ],
      // 级联默认属性
      defaultParams: {
        label: "name",
        value: "id",
        // 取消父子节点关联，可选任意一级
        checkStrictly: true,
        // 仅返回勾选的节点值
        emitPath: false,
      },
      // 设备列表数据
      falseDateList: [],
      // 分页数据
      page: {
        // 当前页
        pageNum: 1,
        // 当前页数量
        pageSize: 10,
      },
      // 单独页面访问的密钥
      SECRET_KEY: "",
      // 误报数据是否成功
      falseLoading: true,
      // 组织区域是否成功
      reginListLoading: true,
      //
      alarmTypeLoading: true,
    };
  },
  computed: {
    isLoading() {
      return this.falseLoading || this.reginListLoading || this.alarmTypeLoading;
    },
  },
  beforeCreate() {
    this.initForm = {
      // 告警类型
      algorithmId: null,
      // 所属组织
      regionId: "",
      // 告警时间
      timeRange: [],
      // 确认误报
      confirmMisreport: null,
    };
  },
  created() {
    // 获取密钥
    this.getSecretKey();
  },
  methods: {
    /**
     * 密钥输入弹窗
     */
    getSecretKey() {
      this.$prompt("请输入密钥", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        beforeClose: (action, instance, done) => {
          if (action === "confirm") {
            this.SECRET_KEY = instance.inputValue;
            this.getAlarmType(done);
          } else {
            done();
          }
        },
      })
        .then(({ value }) => {
          this.SECRET_KEY = value;
        })
        .catch(() => {
          this.$message({
            type: "info",
            message: "取消输入",
          });
        });
    },
    /**
     * 计算序列值
     * @param {Object} row 当前行数据
     * @param {Object} column 当前列数据
     * @param {Object} cellValue 当前单元格数据
     * @param {Number} index 当前行索引
     */
    bindStartNumber(row, column, cellValue, index) {
      return (this.page.pageNum - 1) * this.page.pageSize + index + 1;
    },
    /**
     * 获取告警类型
     */
    getAlarmType(done) {
      const data = {
        secretKey: this.SECRET_KEY,
      };
      getAlarmType(data).then((res) => {
        this.alarmType = res.data;
        // this.isLoading = false
        this.alarmTypeLoading = false;
        // 获取组织
        this.getRegionList();
        // 获取误报数据列表
        this.getFalseList();
        done();
      });
    },
    /**
     * 获取组织数据
     */
    getRegionList() {
      getRegionList().then((res) => {
        this.reginListLoading = false;
        this.orgList = res.data[0].children;
      });
    },
    /**
     * 获取误报数据
     */
    getFalseList() {
      const secretData = {
        secretKey: this.SECRET_KEY,
      };
      const data = {
        ...this.page,
        algorithmId: this.formQuery.algorithmId,
        confirmMisreport: this.formQuery.confirmMisreport,
        endTime: this.formQuery.timeRange.length ? this.formQuery.timeRange[1] : "",
        regionId: this.formQuery.regionId,
        startTime: this.formQuery.timeRange.length ? this.formQuery.timeRange[0] : "",
      };
      getFalseList(secretData, data).then((res) => {
        this.falseLoading = false;
        this.falseDateList = res.data.records;
        this.total = res.data.total;
      });
    },
    /**
     * 查询功能
     */
    onSearch() {
      this.page.pageNum = 1;
      this.formBinding.timeRange = this.formBinding.timeRange || [];
      this.formQuery = deepClone(this.formBinding);
      this.getFalseList();
    },
    /**
     * 重置功能
     */
    onReset() {
      this.page.pageNum = 1;
      //表单绑定数据
      this.formBinding = deepClone(this.initForm);
      // 表单查询数据
      this.formQuery = deepClone(this.initForm);
      this.getFalseList();
    },
    /**
     * 当前页数据量发生变化
     */
    onPaginationChange() {
      this.getFalseList();
    },
    /**
     * 误报状态变化
     * @param {*} row 当前行数据
     */
    onChangeMisreport(row) {
      const updataData = {
        secretKey: this.SECRET_KEY,
        id: row.id,
        setConfirmMisreport: row.confirmMisreport,
      };
      updateFalseList(updataData).then(() => {
        this.getFalseList();
      });
    },
  },
};
</script>

<style scoped lang="scss">
.collection {
  width: 100%;
  height: 100%;
  background: transparent url("~@/assets/images/layout/background.png") no-repeat center top/cover;
  .vbw-box:first-child {
    ::v-deep {
      .el-form {
        overflow: hidden;
        > :last-child {
          float: right;
        }
      }
    }
  }
  .vbw-box:nth-child(2) {
    height: calc(100% - 110px);
    ::v-deep .vbw-box-content {
      height: 100%;
      .vbw-title {
        margin-bottom: 20px;
      }
      .el-table {
        .el-input {
          width: 120px;
          &__inner {
            width: 120px;
          }
        }
        .el-image {
          width: 70px;
          height: 50px;
        }
      }
      .vbw-pagination {
        margin-top: 10px;
      }
    }
  }
  .vbw-empty {
    height: calc(100% - 110px);
    margin-top: 10px;
  }
}
</style>
<style>
.el-message-box__content {
  display: flex;
  padding: 8px 32px 20px;
  align-items: center;
}
.el-message-box__container {
  padding-right: 10px;
}
.el-input--small .el-input__inner {
  width: 100%;
}
</style>
