<template>
    <vbw-dialog
      title="绑定设备"
      :visible="visible"
      @cancel="visible = false"
      @confirm="onConfirm"
      width="900px"
      :modal="false"
    >
      <el-table
        v-loading="isTableLoading"
        :data="deviceList"
        v-if="deviceList.length > 0"
        height="300px"
        @selection-change="handleSelectionChange"
      >
        <el-table-column
          type="selection"
          width="55">
        </el-table-column>
        <el-table-column
          prop="deviceName"
          label="设备名称"
          show-overflow-tooltip
        />
        <el-table-column
          prop="deviceId"
          label="设备编号"
          width="200"
        />
        <el-table-column
          prop="channelId"
          label="通道编号"
          width="200"
        />        
        <el-table-column
          prop="bindStatus"
          label="绑定状态"
          width="200"
        >
          <template #default="scope">
            <vbw-tag :text="scope.row.bindStatus == '1' ? '已绑定' : '未绑定'" /> 
          </template>        
        </el-table-column>
      </el-table>
      <!-- 空数据的盒子 -->
      <vbw-empty
        v-loading="isTableLoading"
        v-else
      />
    </vbw-dialog>
  </template>
  
  <script>
  import { listBindableDevices, bindDevices } from "@/api/user/resource";
  
  export default {
  name: "DeviceBind",
    data() {
      return {
        // 弹窗是否显示
        visible: false,
        // 资源包id
        resourceId: "",
        // 设备列表
        deviceList: [],
        // 表格加载
        isTableLoading: false,
        // 分页
        page: {
          pageNum: 1,
          pageSize: 10,
        },
        // 总条数
        total: 0,
        // 信息
        propInfo: {},
        // 选中的设备
        selectedDevices: [],
      };
    },
    methods: {
      /**
       * 列表
       */
      getList() {
        const params = {
          resourceId: this.resourceId,
          ...this.searchForm,
        };
        this.isTableLoading = true;
        listBindableDevices(params)
          .then((res) => {
            this.deviceList = res.data;
          })
          .finally(() => {
            this.isTableLoading = false;
          });
      },
      /**
       * 打开弹窗，供外部调用
       * @param {Object} row 该行数据
       */
      open(row) {
        this.resourceId = row.id;
        this.propInfo = row;
        this.visible = true;
        this.getList();
      },
  
      /**
       * 确定按钮
       */
      onConfirm() {
        if (!this.selectedDevices.length) {
          this.$message.warning("请选择设备");
          return;
        }
        const equipmentIds = this.selectedDevices.map(
          (item) => item.equipmentId
        );
        const data = {
          resourceId: this.resourceId,
          equipmentIds,
        };
        this.isTableLoading = true;
        bindDevices(data)
          .then(() => {
            this.$message.success("绑定成功");
            this.visible = false;
            this.selectedDevices = [];
            this.$emit("bind-success");
          })
          .finally(() => {
            this.isTableLoading = false;
          });
      },
      // 多选变化
      handleSelectionChange(val) {
        this.selectedDevices = val || [];
      },
    },
  };
  </script>
  
  <style scoped lang="scss">
  .el-form {
    &-item:last-child {
      float: right;
    }
  }
  .el-table {
    margin: 16px 0;
  }
  </style>
  