<template>
  <el-container>
    <LayoutHeader @setting="onShowSetting" @guide="onShowGuide" />
    <el-main>
      <router-view />
    </el-main>
    <!--系统管理对话框-->
    <LayoutSetting
      ref="setting"
      @member="onShowMember"
      @group="onShowGroup"
      @editGroup="onEditGroup"
      @confirm="onConfirm"
    />
    <!--添加成员对话框-->
    <LayoutMember
      ref="member"
      @add="onAddCallback"
    />
    <!--新增分组对话框-->
    <LayoutGroup
      ref="group"
      @edit="onEditCallback"
    />
    <!--确认对话框-->
    <LayoutConfirm ref="confirm" />
    <!-- 用户指南 -->
    <LayoutUserGuide ref="layoutUserGuide" />
  </el-container>
</template>

<script>
import LayoutHeader from "@/layout/components/layout-header";
import LayoutSetting from "@/layout/components/layout-setting/index.vue";
import LayoutMember from "@/layout/components/layout-member/index.vue";
import LayoutGroup from "@/layout/components/layout-group/index.vue";
import LayoutConfirm from "@/layout/components/layout-confirm/index.vue";
import LayoutUserGuide from "@/layout/components/layout-user-guide/index.vue";
export default {
  name: "Layout",
  components: {
    LayoutHeader,
    LayoutSetting,
    LayoutMember,
    LayoutGroup,
    LayoutConfirm,
    LayoutUserGuide,
  },
  methods: {
    /**
     * 显示添加成员对话框
     * @param params 参数
     */
    onShowMember(params) {
      this.$refs.member.onOpen(params.groupList);
    },
    /**
     * 显示新增分组对话框
     */
    onShowGroup() {
      this.$refs.group.onOpen();
    },
    /**
     * 显示系统管理对话框
     */
    onShowSetting() {
      this.$refs.setting.onOpen();
    },
    /**
     * 添加成员回调
     */
    onAddCallback() {
      this.$refs.setting.getMemberList();
    },
    /**
     * 添加，编辑分组回调
     */
    onEditCallback() {
      this.$refs.setting.getGroupList();
      this.$refs.setting.getAllGroupList(false);
    },
    /**
     * 编辑分组
     * @param group 分组
     */
    onEditGroup(group) {
      this.$refs.group.onOpen(group.id, group.groupName, !!group.isDefault);
    },
    /**
     * 移除成员、删除分组确认事件
     * @param options 配置项
     */
    onConfirm(options) {
      this.$refs.confirm.open(options);
    },
    /**
     * 显示用户指南
     */
    onShowGuide() {
      this.$refs.layoutUserGuide.onOpen();
    },
  },
};
</script>

<style lang="scss">
// 保证container是上下布局
.el-container {
  height: 100%;
  flex-direction: column;
  display: flex;
  background: transparent url("~@/assets/images/layout/background.png") no-repeat center top/cover;
  .el-main {
    margin: 24px;
    padding: 0;
  }
}
</style>
