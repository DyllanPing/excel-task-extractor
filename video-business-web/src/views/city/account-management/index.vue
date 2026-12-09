<!--
 * @Description: 管理员账号管理（左侧组织树 + 右侧账号列表）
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
            <div class="label">账号：</div>
            <el-input
              v-model="formBinding.username"
              clearable
              maxlength="50"
              placeholder="请输入账号"
            />
          </div>
          <div class="form-item">
            <div class="label">姓名：</div>
            <el-input
              v-model="formBinding.realName"
              clearable
              maxlength="20"
              placeholder="请输入姓名"
            />
          </div>
          <div class="form-item form-item-user-type">
            <div class="label">用户角色：</div>
            <el-select
              v-model="formBinding.userType"
              placeholder="全部"
              clearable
            >
              <el-option
                v-for="item in userTypeOptions"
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
          <vbw-title title="账号管理" />
          <el-button type="primary" icon="el-icon-plus" @click="onAddAccount">
            新增管理员账号
          </el-button>
        </div>
        <div class="has-data" v-if="tableData.length">
          <el-table
            :data="tableData"
            style="width: 100%"
            height="calc(100% - 72px)"
            v-loading="loading"
          >
            <el-table-column
              type="index"
              align="center"
              label="序号"
              :index="bindCurrentIndex"
              width="80"
            />
            <el-table-column
              prop="username"
              label="账号"
              show-overflow-tooltip
              min-width="160"
            />
            <el-table-column
              prop="realName"
              label="姓名"
              show-overflow-tooltip
              min-width="120"
            />
            <el-table-column
              label="用户角色"
              show-overflow-tooltip
              min-width="140"
              :formatter="bindUserType"
            />
            <el-table-column
              prop="regionName"
              label="所属区域"
              show-overflow-tooltip
              min-width="220"
            />
            <el-table-column
              prop="createTime"
              label="创建时间"
              show-overflow-tooltip
              min-width="120"
            />
            <el-table-column label="操作" width="160" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="text" @click="onEditAccount(row)">编辑</el-button>
                <el-button type="text" @click="onResetPassword(row)">重置密码</el-button>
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
      :title="accountDialogTitle"
      :visible="accountDialogVisible"
      width="520px"
      :disabled="accountSubmitLoading"
      @cancel="onCloseAccountDialog"
      @confirm="onSaveAccount"
    >
      <el-form
        ref="accountFormRef"
        :model="accountForm"
        :rules="accountFormRules"
        :label-width="accountFormLabelWidth"
      >
        <el-form-item :label="usernameFieldLabel" prop="username">
          <el-input
            v-model.trim="accountForm.username"
            :placeholder="usernameFieldPlaceholder"
            :maxlength="usernameFieldMaxlength"
            clearable
            :disabled="isUsernameDisabled"
          />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input
            v-model.trim="accountForm.realName"
            placeholder="请输入姓名"
            maxlength="20"
            show-word-limit
            clearable
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model.trim="accountForm.password"
            :placeholder="isEditMode ? '不修改请留空' : '请输入密码'"
            type="password"
            show-password
            clearable
          />
        </el-form-item>
        <el-form-item label="所属区域" prop="regionIds">
          <el-cascader
            :value="accountForm.regionIds? String(accountForm.regionIds).replace(/00/, '') : ''"
            @change="handleRegionChange"
            :options="regionOptions"
            :props="regionCascaderProps"
            placeholder="请选择所属区域"
            clearable
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
    </vbw-dialog>
  </div>
</template>

<script>
import { getRegionTree } from "@/api/admin/device";
import {
  getAccountPage,
  addAccount,
  updateAccount,
  resetAccountPassword,
} from "@/api/admin/account";
import { deepClone } from "@/utils/common";
import { accountUsernameRules, adminAccountUsernameRules, regEx, STATIC } from "@/utils/constant";

const DEFAULT_PASSWORD = "Tz9!qWx#Rm4&vP";
const USER_TYPE_MAP = {
  admin: "管理员",
  normal: "普通用户",
  yunwangxiaowei: "云网小微用户",
  both: "双身份用户",
};
const USER_TYPE_OPTIONS = [
  { label: "管理员", value: "admin" },
  { label: "普通用户", value: "normal" },
  { label: "云网小微用户", value: "yunwangxiaowei" },
  { label: "双身份用户", value: "both" },
];
const CLOUD_MICRO_USER_ROLE = 2;

export default {
  name: "AdminAccountManagement",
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
      accountDialogVisible: false,
      accountSubmitLoading: false,
      isEditMode: false,
      lastAddAccountTime: 0,
      lastEditAccountTime: 0,
      accountForm: deepClone(this.initAccountForm),
      regionOptions: [],
      currentRegionOption: null,
      hasLowerRegionOptions: true,
      regionCascaderProps: {
        value: "id",
        label: "name",
        children: "children",
        checkStrictly: true,
        // 父子节点不关联
        emitPath: true,
      },
      userTypeOptions: USER_TYPE_OPTIONS,
    };
  },
  computed: {
    accountDialogTitle() {
      return this.isEditMode ? "编辑账号" : "新增管理员账号";
    },
    isCloudMicroUser() {
      return (
        this.accountForm.userType === "yunwangxiaowei" ||
        Number(this.accountForm.isCityAccount) === CLOUD_MICRO_USER_ROLE
      );
    },
    isUsernameDisabled() {
      return this.isEditMode && !this.isCloudMicroUser;
    },
    usernameFieldLabel() {
      return this.isEditMode && this.isCloudMicroUser ? "手机号" : "账号/手机号";
    },
    usernameFieldPlaceholder() {
      return this.isEditMode && this.isCloudMicroUser
        ? "请输入账号/手机号"
        : "请输入账号";
    },
    usernameFieldMaxlength() {
      return this.isEditMode && this.isCloudMicroUser ? 11 : STATIC.ACCOUNT_MAX_LENGTH;
    },
    accountFormLabelWidth() {
      return this.isEditMode && this.isCloudMicroUser ? "90px" : "120px";
    },
    accountFormRules() {
      const passwordRules = this.isEditMode
        ? [
            {
              validator: (rule, value, callback) => {
                if (value && !regEx.password.test(value)) {
                  callback(new Error("密码需8-20位，包含大小写字母、数字和特殊字符"));
                } else {
                  callback();
                }
              },
              trigger: ["blur", "change"],
            },
          ]
        : [
            { required: true, message: "请输入密码", trigger: ["blur", "change"] },
            {
              pattern: regEx.password,
              message: "密码需8-20位，包含大小写字母、数字和特殊字符",
              trigger: ["blur", "change"],
            },
          ];
      return {
        username:
          this.isEditMode && this.isCloudMicroUser
            ? [
                { required: true, message: "请输入账号/手机号", trigger: ["blur", "change"] },
                {
                  pattern: regEx.phone,
                  message: "请输入正确的手机号",
                  trigger: ["blur", "change"],
                },
              ]
            : this.isEditMode
              ? accountUsernameRules
              : adminAccountUsernameRules,
        realName: [
          { required: true, message: "请输入姓名", trigger: ["blur", "change"] },
          { max: 20, message: "姓名不能超过20个字符", trigger: ["blur", "change"] },
        ],
        password: passwordRules,
        regionIds: [{ required: true, message: "请选择所属区域", trigger: ["blur", "change"] }],
      };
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
      username: "",
      realName: "",
      userType: "",
    };
    this.initAccountForm = {
      id: "",
      username: "",
      realName: "",
      password: "",
      regionIds: [],
      isCityAccount: "",
      userType: "",
    };
  },
  created() {
    this.loadRegionOptions();
    this.fetchTableData();
  },
  methods: {
    handleRegionChange(val) {

      this.accountForm.regionIds = val[val.length - 1 || 0];

      console.log("this.accountForm.regionIds", this.accountForm.regionIds);
    },
    fetchTableData() {
      this.loading = true;
      const params = {
        ...this.page,
        ...this.searchForm,
      };
      if (this.regionUserIds.regionId) {
        params.regionId = this.regionUserIds.regionId;
      }
      if (!params.userType) {
        delete params.userType;
      }
      getAccountPage(params)
        .then((res) => {
          if (res.code === 200) {
            this.tableData = res.data.records || [];
            this.total = res.data.total || 0;
          }
        })
        .finally(() => {
          this.loading = false;
        });
    },
    async loadRegionOptions() {
      const res = await getRegionTree();
      if (res.code === 200) {
        const currentRegion = res.data?.[0] || null;
        const lowerRegions = currentRegion?.children || [];
        this.currentRegionOption = currentRegion;
        this.hasLowerRegionOptions = lowerRegions.length > 0;
        // this.regionOptions = this.hasLowerRegionOptions
        //   ? lowerRegions
        //   : currentRegion
        //   ? [{ ...currentRegion, children: [] }]
        //   : [];
        this.regionOptions = res.data || [];
      }
    },
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = {
        username: (this.formBinding.username || "").trim(),
        realName: (this.formBinding.realName || "").trim(),
        userType: this.formBinding.userType || "",
      };
      this.fetchTableData();
    },
    onReset() {
      this.formBinding = deepClone(this.initForm);
      this.searchForm = deepClone(this.initForm);
      this.page = deepClone(this.initPage);
      this.orgName = "";
      this.regionUserIds = { regionId: "", userId: "" };
      this.$refs.tree && this.$refs.tree.setCurrentKey(null);
      this.fetchTableData();
    },
    async onAddAccount() {
      const now = Date.now();
      if (now - this.lastAddAccountTime < 1000) return;
      this.lastAddAccountTime = now;
      this.isEditMode = false;
      if (!this.regionOptions.length) {
        await this.loadRegionOptions();
      }
      this.accountForm = {
        ...deepClone(this.initAccountForm),
        regionIds: this.getDefaultAccountRegionId(),
      };
      this.accountDialogVisible = true;
      this.$nextTick(() => {
        this.$refs.accountFormRef && this.$refs.accountFormRef.clearValidate();
      });
    },
    getDefaultAccountRegionId() {
      if (this.hasLowerRegionOptions) return "";
      return this.currentRegionOption?.id || "";
    },
    onEditAccount(row) {
      const now = Date.now();
      if (now - this.lastEditAccountTime < 1000) return;
      this.lastEditAccountTime = now;
      this.isEditMode = true;
      this.accountForm = {
        id: row.id,
        username: row.username,
        realName: row.realName,
        password: "",
        regionIds: row.regionId,
        isCityAccount: row.isCityAccount,
        userType: row.userType,
      };
      this.accountDialogVisible = true;
      this.$nextTick(() => {
        this.$refs.accountFormRef && this.$refs.accountFormRef.clearValidate();
      });
    },
    onCloseAccountDialog() {
      this.accountDialogVisible = false;
      this.accountSubmitLoading = false;
    },
    onSaveAccount() {
      if (this.accountSubmitLoading) return;
      this.accountSubmitLoading = true;
      this.$refs.accountFormRef.validate(async (valid) => {
        if (!valid) {
          this.accountSubmitLoading = false;
          return;
        }
        try {
          const regionId = this.accountForm.regionIds;
          let res;
          if (this.isEditMode) {
            const payload = { id: this.accountForm.id };
            if (this.accountForm.realName) {
              payload.realName = this.accountForm.realName;
            }
            if (regionId) {
              payload.regionId = regionId;
            }
            if (this.accountForm.password) {
              payload.password = this.accountForm.password;
            }
            if (this.isCloudMicroUser) {
              payload.username = this.accountForm.username;
            }
            res = await updateAccount(payload);
          } else {
            res = await addAccount({
              username: this.accountForm.username,
              realName: this.accountForm.realName,
              regionId,
              password: this.accountForm.password,
            });
          }
          if (res?.code !== 200) return;
          this.$message.success(res.data || "保存成功");
          this.accountDialogVisible = false;
          this.fetchTableData();
        } finally {
          this.accountSubmitLoading = false;
        }
      });
    },
    getSelectedRegionId(regionIds) {
      if (!regionIds?.length) return "";
      return regionIds[regionIds.length - 1];
    },
    findRegionPathByName(regionName) {
      if (!regionName || !this.regionOptions?.length) return [];
      const names = regionName.split(" / ").map((item) => item.trim()).filter(Boolean);
      if (!names.length) return [];
      const path = [];
      let options = this.regionOptions;
      for (const name of names) {
        const node = options.find((item) => item.name === name);
        if (!node) break;
        path.push(node.id);
        options = node.children || [];
      }
      return path;
    },
    async onResetPassword(row) {
      try {
        await this.$confirm(
          `确认将账号「${row.username}」的密码重置为 ${DEFAULT_PASSWORD} 吗？`
        );
        const res = await resetAccountPassword({ id: row.id });
        if (res?.code !== 200) return;
        this.$message.success(res.data || "重置密码成功");
      } catch (e) {
        // 用户取消
      }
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
      this.regionUserIds.userId = "";
      this.regionUserIds.regionId = data.id;
      this.page.pageNum = 1;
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
            leaf: node.level === 1 || item.leaf,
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
    bindCurrentIndex(index) {
      return index + this.page.pageSize * (this.page.pageNum - 1) + 1;
    },
    bindUserType(row) {
      return USER_TYPE_MAP[row.userType] || "—";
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

          .el-select {
            width: 180px;
          }

          &.form-item-user-type .label {
            width: 84px;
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
</style>
