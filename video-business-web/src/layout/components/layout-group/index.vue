<template>
  <!--新建分组对话框-->
  <vbw-dialog
    :title="relationShip[type].title"
    :visible="visible"
    width="804px"
    v-if="visible"
    @cancel="onCancel"
    @confirm="onConfirm"
  >
    <!--主体内容-->
    <div class="group">
      <!--表单-->
      <el-form
        ref="form"
        :model="formInline"
        :rules="rules"
        label-width="95px"
      >
        <el-form-item
          label="分组名称："
          prop="groupName"
        >
          <el-input
            v-model="formInline.groupName"
            placeholder="请输入分组名称"
            clearable
            maxlength="20"
          />
        </el-form-item>
      </el-form>
      <!--表格-->
      <div class="group-table">
        <el-table
          ref="table"
          :data="deviceList"
          row-key="channelId"
          height="100%"
          style="width: 100%"
          @selection-change="onHandleSelection"
        >
          <el-table-column
            type="selection"
            reserve-selection
            width="80"
            :selectable="
              () => {
                return !isDefault;
              }
            "
          />
          <el-table-column
            label="设备名称"
            prop="name"
            show-overflow-tooltip
            min-width="45%"
          />
          <el-table-column
            label="资源包信息"
            :formatter="bindResourceInfo"
            show-overflow-tooltip
          />
          <el-table-column
            fixed="right"
            align="right"
            min-width="128"
          >
            <template #header>
              <el-input
                placeholder="查询设备名称"
                suffix-icon="el-icon-search"
                v-model="searchForm.name"
                @keydown.enter.native="onSearch"
              />
            </template>
          </el-table-column>
        </el-table>
      </div>
      <!--分页-->
      <vbw-pagination
        :total="total"
        :pageSize.sync="searchForm.pageSize"
        :pageNum.sync="searchForm.pageNum"
        @change="onGetDeviceList"
      />
    </div>
  </vbw-dialog>
</template>

<script>
import { addGroup, getDeviceList, getBindingDevice, updateGroup } from "@/api/common";
import { regEx } from "@/utils/constant";

export default {
  name: "LayoutGroup",
  data() {
    return {
      // 操作类型，默认为新增
      type: "add",
      // 是否显示
      visible: false,
      // 表单
      formInline: {
        groupName: "",
        cameraList: [],
      },
      // 校验规则
      rules: {
        groupName: [
          {
            required: true,
            message: "请输入分组名称",
            trigger: ["blur", "change"],
          },
          {
            pattern: regEx.groupName,
            message: "分组名称格式错误",
            trigger: ["blur", "change"],
          },
        ],
      },
      // 设备列表
      deviceList: [],
      // 查询表单
      searchForm: {
        name: "",
        pageSize: 10,
        pageNum: 1,
      },
      // 设备总数
      total: 0,
      // 分组绑定设备备份
      backup: [],
      // 分组编号
      groupId: "",
      // 是否默认分组
      isDefault: false,
    };
  },
  computed: {
    // 关系映射
    relationShip() {
      return {
        add: {
          title: "新建分组",
          method: addGroup,
          params: this.formInline,
        },
        edit: {
          title: "编辑分组",
          method: updateGroup,
          params: {
            groupName: this.formInline.groupName,
            cameraList: this.formInline.cameraList.concat(this.backup),
            id: this.groupId,
          },
        },
      };
    },
  },
  methods: {
    /**
     * 打开弹窗
     * @param groupId 分组id
     * @param groupName 分组名称
     * @param isDefault 是否默认分组
     */
    onOpen(groupId = null, groupName = null, isDefault = false) {
      this.visible = true;
      this.isDefault = isDefault;
      if (groupId && groupName) {
        this.type = "edit";
        this.formInline.groupName = groupName;
        this.groupId = groupId;
        getBindingDevice({ groupId: groupId }).then((res) => {
          this.backup = res.data.map((item) => item.cameraId);
          this.onGetDeviceList();
        });
      } else {
        this.type = "add";
        this.formInline.groupName = "";
        this.onGetDeviceList();
      }
    },
    /**
     * 搜索
     */
    onSearch() {
      this.searchForm.pageNum = 1;
      this.onGetDeviceList();
    },
    /**
     * 获取设备列表
     */
    onGetDeviceList() {
      getDeviceList(this.searchForm).then((res) => {
        this.deviceList = res.data.records;
        this.total = res.data.total;
        // 判断是否分组已绑定设备
        this.backup.length &&
          this.deviceList.forEach((item) => {
            if (this.backup.includes(item.channelId)) {
              this.$refs.table.toggleRowSelection(item);
              // 从备份数据中删除已处理设备，防止来回切换分页时重复处理
              this.backup.splice(this.backup.indexOf(item.channelId), 1);
            }
          });
      });
    },
    /**
     * 取消
     */
    onCancel() {
      this.formInline.groupName = "";
      this.formInline.cameraList = [];
      this.searchForm = { ...this.$options.data.searchForm };
      this.$refs.form.resetFields();
      this.backup = [];
      this.visible = false;
    },
    /**
     * 确认
     */
    onConfirm() {
      this.$refs.form.validate((valid) => {
        if (valid) {
          // 对应接口
          const currentMethod = this.relationShip[this.type].method;
          // 对应参数
          const params = this.relationShip[this.type].params;
          currentMethod(params).then((res) => {
            this.$message.success(res.data);
            this.$emit("edit");
            this.onCancel();
          });
        }
      });
    },
    /**
     * 资源包信息
     * @param row 当前行数据
     */
    bindResourceInfo(row) {
      if (Number(row.cloudRecordDays) === 0 && !row.scene) return "视频纳管";
      return row.scene ? row.cloudRecordDays + "天云存储，" + row.scene : row.cloudRecordDays + "天云存储";
    },
    /**
     * 表格多选事件
     * @param val 值
     */
    onHandleSelection(val) {
      this.formInline.cameraList = val.map((item) => item.channelId);
    },
  },
};
</script>

<style scoped lang="scss">
.group {
  ::v-deep .el-form-item__label {
    color: #000000;
  }
  &-table {
    width: 100%;
    height: 400px;
    margin-bottom: 16px;
    ::v-deep .el-table td .cell:empty::before {
      content: "";
    }
  }
}
</style>
