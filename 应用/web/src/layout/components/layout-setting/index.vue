<template>
  <!--系统设置对话框-->
  <vbw-dialog
    title="系统设置"
    :visible="visible"
    width="1000px"
    cancel-text=""
    confirm-text=""
    @cancel="onCancel"
  >
    <!--系统设备内容-->
    <div class="setting">
      <!--标签选择-->
      <el-tabs
        v-model="currentTab"
        tab-position="left"
        @tab-click="onTabClick"
      >
        <el-tab-pane
          v-for="(item, index) in tabs"
          :key="index"
          :label="item.label"
          :name="item.value"
        />
      </el-tabs>
      <!--标签内容-->
      <div class="setting-content">
        <!--头部-->
        <div class="setting-content-header">
          <el-input
            v-model="searchForm.name"
            :placeholder="tabMap[currentTab].placeholder"
            suffix-icon="el-icon-search"
            @keydown.enter.native="onSearch"
          />
          <el-button
            type="primary"
            @click="tabMap[currentTab].method"
          >
            {{ tabMap[currentTab].label }}
            <i class="el-icon-plus" />
          </el-button>
        </div>
        <!--表格-->
        <div class="setting-content-table">
          <el-table
            ref="table"
            :data="tabMap[currentTab].data"
            height="100%"
            style="width: 100%"
          >
            <el-table-column
              v-for="(item, index) in currentTableHeader"
              :key="index"
              :label="item.label"
              :prop="item.prop"
              :width="item.minWidth"
              :show-overflow-tooltip="item.showOverflowTooltip"
            >
              <!-- 头部可进行脱敏与明文展示 -->
              <template
                #header
                v-if="item.expressions === 'desensitization'"
              >
                <div class="username">
                  <span>用户账号</span>
                  <img
                    class="icon"
                    :src="require(`@/assets/images/login/icon_eye_${isShow ? 'show' : 'hide'}.png`)"
                    alt="眼睛"
                    @click="isShow = !isShow"
                  />
                </div>
              </template>
              <!-- 自定义表格内容 -->
              <template #default="scope">
                <!-- 脱敏 -->
                <span v-if="item.expressions === 'desensitization'">
                  {{ isShow ? scope.row[item.prop] : maskPhone(scope.row[item.prop]) }}
                </span>
                <!-- 下拉框 -->
                <el-select
                  v-model="scope.row[item.prop]"
                  v-else-if="item.expressions === 'selection'"
                  :disabled="scope.row.permissionLevel === '0'"
                  @change="item.changeEvent($event, scope.row)"
                >
                  <el-option
                    v-for="(option, index) in item.options"
                    :key="index"
                    :label="option[item.key]"
                    :value="option[item.value]"
                    :disabled="bindJudgeOptionDisabled(item.prop, item.value, option)"
                  />
                </el-select>
                <!-- 操作 -->
                <div v-else-if="item.expressions === 'operation'">
                  <el-button
                    type="text"
                    :disabled="!!scope.row.createdByOther"
                    @click="onEditGroup(scope.row)"
                  >
                    编辑
                  </el-button>
                  <el-button
                    type="text"
                    :disabled="!!scope.row.isDefault || !!scope.row.createdByOther"
                    @click="onDeleteGroup(scope.row)"
                  >
                    删除
                  </el-button>
                </div>
                <!-- 文本 -->
                <span
                  v-else
                  class="text"
                >
                  {{ scope.row[item.prop] ? scope.row[item.prop] : "-" }}
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <!--分页-->
        <div class="setting-content-pagination">
          <vbw-pagination
            :total="tabMap[currentTab].total"
            :pageNum.sync="searchForm.pageNum"
            :pageSize.sync="searchForm.pageSize"
            @change="tabMap[currentTab].get"
          />
        </div>
      </div>
    </div>
  </vbw-dialog>
</template>

<script>
import { maskPhone } from "@/utils/common";
import {
  getGroupMemberList,
  getGroupList,
  updateGroupMember,
  deleteGroupMember,
  deleteGroup,
  getAllGroupList,
} from "@/api/common";

export default {
  name: "LayoutSetting",
  data() {
    return {
      // 是否显示
      visible: false,
      // 标签
      tabs: [
        {
          label: "成员",
          value: "member",
        },
        {
          label: "分组管理",
          value: "group",
        },
      ],
      // 搜索表单
      searchForm: {
        name: "",
        pageSize: 10,
        pageNum: 1,
      },
      // 表格数据
      tableData: [],
      // 是否展示
      isShow: false,
      // 成员列表
      memberList: [],
      // 成员总数
      memberTotal: 0,
      // 分组列表
      groupList: [],
      // 所有分组
      allGroupList: [],
      // 分组总数
      groupTotal: 0,
      // 选中标签
      currentTab: "member",
      // 移除分组标识
      STATIC_REMOVE_CODE: "4",
    };
  },
  computed: {
    // 权限列表
    permissionList() {
      return [
        ...this.$store.getters.permissionList,
        {
          dictCode: this.STATIC_REMOVE_CODE,
          dictValue: "移出分组",
        },
      ];
    },
    // 表头列表
    tableHeader() {
      return [
        {
          label: "用户名",
          prop: "userName",
          permission: ["member"],
          expressions: "desensitization",
          showOverflowTooltip: true,
          width: "25%",
        },
        {
          label: "所属分组",
          prop: "groupId",
          width: "25%",
          permission: ["member"],
          expressions: "selection",
          options: this.allGroupList,
          key: "groupName",
          value: "id",
          changeEvent: (val, row) => this.onChangeGroup(val, row),
        },
        {
          label: "上次登录时间",
          prop: "loginTime",
          width: "25%",
          permission: ["member"],
          expressions: "text",
          showOverflowTooltip: true,
        },
        {
          label: "用户权限",
          prop: "permissionLevel",
          width: "25%",
          permission: ["member"],
          expressions: "selection",
          options: this.permissionList,
          key: "dictValue",
          value: "dictCode",
          changeEvent: (val, row) => this.onChangePermission(val, row),
        },
        {
          label: "分组名称",
          prop: "groupName",
          width: "33%",
          permission: ["group"],
          expressions: "text",
          showOverflowTooltip: true,
        },
        {
          label: "创建时间",
          prop: "createTime",
          width: "33%",
          permission: ["group"],
          expressions: "text",
          showOverflowTooltip: true,
        },
        {
          label: "操作",
          prop: "operation",
          width: "33%",
          permission: ["group"],
          expressions: "operation",
        },
      ];
    },
    // 当前表头
    currentTableHeader() {
      return this.tableHeader.filter((item) => item.permission.includes(this.currentTab));
    },
    // 标签映射
    tabMap() {
      return {
        member: {
          label: "添加成员",
          placeholder: "查询用户名",
          method: this.onAddMember,
          data: this.memberList,
          total: this.memberTotal,
          get: this.getMemberList,
        },
        group: {
          label: "新增分组",
          placeholder: "查询分组名称",
          method: this.onAddGroup,
          data: this.groupList,
          total: this.groupTotal,
          get: this.getGroupList,
        },
      };
    },
  },
  methods: {
    maskPhone,
    /**
     * 打开弹窗
     */
    onOpen() {
      this.visible = true;
      this.getAllGroupList();
    },
    /**
     * 获取所有分组
     * @param isGetMember 是否获取成员列表
     */
    getAllGroupList(isGetMember = true) {
      getAllGroupList().then((res) => {
        this.allGroupList = res.data;
        isGetMember && this.getMemberList();
      });
    },
    /**
     * 点击切换标签
     */
    onTabClick() {
      this.searchForm.name = "";
      this.searchForm.pageNum = 1;
      if (this.currentTab === "member") {
        this.getAllGroupList();
      } else {
        this.getGroupList();
      }
      // 对 Table 进行重新布局
      this.$nextTick(() => {
        this.$refs.table.doLayout();
      });
    },
    /**
     * 切换分组事件
     * @param val 值
     * @param row 行数据
     */
    onChangeGroup(val, row) {
      this.updateGroupMember(row);
    },
    /**
     * 切换权限事件
     * @param val 值
     * @param row 行数据
     */
    onChangePermission(val, row) {
      if (val === this.STATIC_REMOVE_CODE) {
        this.deleteGroupMember(row);
      } else {
        this.updateGroupMember(row);
      }
    },
    /**
     * 添加成员
     */
    onAddMember() {
      this.$emit("member", {
        groupList: this.allGroupList,
      });
    },
    /**
     * 新增分组
     */
    onAddGroup() {
      this.$emit("group");
    },
    /**
     * 搜索
     */
    onSearch() {
      this.searchForm.pageNum = 1;
      if (this.currentTab === "member") {
        this.getMemberList();
      } else {
        this.getGroupList();
      }
    },
    /**
     * 获取分组列表
     */
    getGroupList() {
      getGroupList(this.searchForm).then((res) => {
        this.groupList = res.data.records;
        this.groupTotal = res.data.total;
      });
    },
    /**
     * 获取成员列表
     */
    getMemberList() {
      getGroupMemberList(this.searchForm).then((res) => {
        this.memberList = res.data.records;
        this.memberTotal = res.data.total;
      });
    },
    /**
     * 移除分组成员
     * @param member 成员信息
     */
    deleteGroupMember(member) {
      this.$emit("confirm", {
        text: "确定移出分组成员吗？",
        confirm: () => {
          deleteGroupMember({ id: member.userGroupId })
            .then((res) => {
              this.$message.success(res.data);
            })
            .finally(() => {
              this.getMemberList();
            });
        },
        cancel: () => {
          this.getMemberList();
        },
      });
    },
    /**
     * 修改成员
     * @param member 成员信息
     */
    updateGroupMember(member) {
      updateGroupMember(member)
        .then((res) => {
          this.$message.success(res.data);
        })
        .finally(() => {
          this.getMemberList();
        });
    },
    /**
     * 编辑分组
     * @param group 分组信息
     */
    onEditGroup(group) {
      this.$emit("editGroup", group);
    },
    /**
     * 删除分组
     * @param group 分组信息
     */
    onDeleteGroup(group) {
      this.$emit("confirm", {
        text: "确定删除分组吗？",
        confirm: () => {
          deleteGroup({ id: group.id }).then((res) => {
            this.$message.success(res.data);
            this.getGroupList();
            this.getAllGroupList(false);
          });
        },
      });
    },
    /**
     * 关闭弹窗
     */
    onCancel() {
      this.visible = false;
      this.currentTab = "member";
    },
    /**
     * 判断选项是否禁止
     * @param prop 属性
     * @param key 关键值
     * @param data 数据
     */
    bindJudgeOptionDisabled(prop, key, data) {
      // 所属分组选项来自其他用户
      const isOriginOtherUser = prop === "groupId" && !!data.createdByOther;
      // 用户权限为管理员
      const isPermissionAdmin = prop === "permissionLevel" && data[key] === "0";
      // 返回
      return isOriginOtherUser || isPermissionAdmin;
    },
  },
};
</script>

<style scoped lang="scss">
.setting {
  width: 100%;
  display: flex;
  ::v-deep .el-tabs {
    &__header.is-left {
      margin-right: 12px;
    }
    &__item {
      width: 155px;
      padding: 10px 26px;
      text-align: left;
      line-height: 20px;
      color: #0e192ad9;
      &.is-active {
        color: #0052d9;
        background: #0052d90f;
      }
    }
    &__active-bar {
      display: none;
    }
    &__nav-wrap::after {
      width: 0;
    }
  }
  &-content {
    width: calc(100% - 167px);
    height: 504px;
    &-header {
      width: 100%;
      display: flex;
      justify-content: space-between;
      margin-bottom: 12px;
    }
    &-table {
      width: 100%;
      height: calc(100% - 84px);
      margin-bottom: 12px;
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
      .text {
        width: 100%;
        display: inline-block;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
      }
      ::v-deep .el-table .cell {
        overflow: visible;
      }
      ::v-deep .el-select {
        .el-input--small {
          width: 143px;
          & .el-input__inner {
            width: 143px;
            padding: 0 10px;
          }
        }
        &-dropdown {
          position: absolute !important;
          top: 32px !important;
          left: 0 !important;
        }
      }
    }
    &-pagination {
      width: 100%;
      height: 32px;
    }
  }
}
</style>
