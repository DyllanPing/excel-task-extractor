<template>
  <div class="user-list">
    <vbw-box is-form>
      <el-form
        :model="searchForm"
        inline
      >
        <el-form-item label="搜索条件:">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索姓名/手机号"
            class="search-input"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="角色:">
          <el-select
            v-model="searchForm.role"
            placeholder="全部角色"
            class="role-select"
          >
            <el-option label="全部角色" value="" />
            <el-option label="巡检员" value="巡检员" />
            <el-option label="门店员工" value="门店员工" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button @click="handleReset">重置</el-button>
          <el-button
            type="primary"
            @click="handleSearch"
          >
            查询
          </el-button>
        </el-form-item>
      </el-form>
    </vbw-box>

    <vbw-box is-margin>
      <div class="table-header">
        <vbw-title title="用户列表" />
        <el-button
          type="primary"
          @click="openAddDialog"
        >
          + 新建用户
        </el-button>
      </div>
      <el-table
        :data="userList"
        class="user-table"
        height="calc(100% - 70px)"
        v-if="userList.length"
      >
        <el-table-column
          label="序号"
          width="60"
          :formatter="formatIndex"
        />
        <el-table-column
          prop="userId"
          label="用户ID"
          width="100"
        />
        <!-- <el-table-column
          prop="username"
          label="用户名"
          width="100"
        /> -->
        <el-table-column
          prop="realName"
          label="姓名"
          width="100"
        />
        <el-table-column
          prop="role"
          label="角色"
          width="100"
        >
          <template #default="scope">
            <el-tag
              :type="scope.row.roleName === '门店员工' ? 'primary' : 'success'"
              size="small"
            >
              {{ scope.row.roleName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          prop="phone"
          label="手机号/账号"
          width="200"
          show-overflow-tooltip
        />
        <el-table-column
          prop="stores"
          label="绑定门店"
          min-width="200"
        >
          <template #default="scope">
            {{ scope.row.stores?.map((s) => s.storeName).join("、") || "-" }}
          </template>
        </el-table-column>
        <el-table-column
          label="操作"
          width="320"
          fixed="right"
        >
          <template #default="scope">
            <el-button
              type="text"
              size="small"
              @click="openEditDialog(scope.row)"
            >
              编辑
            </el-button>
            <!-- <el-button
              v-if="scope.row.roleName && scope.row.roleName.includes('员工')"
              type="text"
              size="small"
              @click="openBindStoreDialog(scope.row)"
            >
              关联门店
            </el-button> -->
            <el-button
              type="text"
              size="small"
              @click="handleResetPassword(scope.row)"
            >
              重置密码
            </el-button>
            <el-button
              type="text"
              size="small"
              class="delete-btn"
              @click="handleDelete(scope.row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <vbw-pagination
        v-if="total > 0"
        :total="total"
        :page-size.sync="page.pageSize"
        :page-num.sync="page.pageNum"
        @change="loadUserData"
      />
      <vbw-empty v-else />
    </vbw-box>

    <UserDialog
      ref="userDialogRef"
      @save="handleSaveUser"
    />

    <BindStoreDialog
      ref="bindStoreDialogRef"
      @save="handleBindStore"
    />

    <ResetPasswordResultDialog
      ref="resetPasswordResultDialogRef"
    />
  </div>
</template>

<script>
import { deepClone } from "@/utils/common";
import UserDialog from "./components/user-dialog.vue";
import BindStoreDialog from "./components/bind-store-dialog.vue";
import ResetPasswordResultDialog from "./components/reset-password-result-dialog.vue";
import { getUserList, saveInspector, saveStoreManager, checkEditable, updateUser, resetPassword, deleteUser } from "@/api/user/user-list";

export default {
  name: "UserList",
  components: {
    UserDialog,
    BindStoreDialog,
    ResetPasswordResultDialog,
  },
  data() {
    return {
      searchForm: {
        keyword: "",
        role: "",
      },
      page: {
        pageNum: 1,
        pageSize: 10,
      },
      userList: [],
      total: 0,
    };
  },
  mounted() {
    this.handleSearch();
  },
  watch: {
    // 监听身份切换，重新请求数据
    "$store.state.user.selectedOwnerId"() {
      // 先清空旧企业数据，避免空数据时仍显示旧内容
      this.userList = [];
      this.total = 0;
      this.page.pageNum = 1;
      this.handleSearch();
    },
  },
  methods: {
    formatIndex(row, column, cellValue, index) {
      return (this.page.pageNum - 1) * this.page.pageSize + index + 1;
    },
    loadUserData() {
      const params = {
        pageNum: this.page.pageNum,
        pageSize: this.page.pageSize,
        keyword: this.searchForm.keyword,
      };

      if (this.searchForm.role) {
        params.inspectionRole = this.searchForm.role;
      }

      getUserList(params)
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            const data = res.data;
            if (data && data.records && Array.isArray(data.records)) {
              this.userList = data.records.map((item) => ({
                ...item,
                storeName: item.storeName || "-",
              }));
              this.total = data.total || 0;
            }
          }
        })
        .catch(() => {});
    },
    handleSearch() {
      this.page.pageNum = 1;
      this.loadUserData();
    },
    handleReset() {
      this.page.pageNum = 1;
      this.searchForm = {
        keyword: "",
        role: "",
      };
      this.loadUserData();
    },
    openAddDialog() {
      this.$refs.userDialogRef.open();
    },
    openEditDialog(row) {
      checkEditable(row.userId)
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            const data = res.data;
            const options = {
              phoneDisabled: !data.editable,
              disabledReason: data.reason || "",
            };
            this.$refs.userDialogRef.open(deepClone(row), options);
          }
        })
        .catch(() => {
          this.$refs.userDialogRef.open(deepClone(row));
        });
    },
    openBindStoreDialog(row) {
      this.$refs.bindStoreDialogRef.open(deepClone(row));
    },
    handleBindStore(data) {
      const user = this.userList.find((u) => u.id === data.id);
      if (user) {
        user.storeName = data.stores.join("、") || "-";
      }
      this.$refs.bindStoreDialogRef.close();
      this.$message.success("绑定门店成功");
    },
    handleResetPassword(row) {
      this.$confirm(`确定要重置用户「${row.realName}」的密码吗？`, "提示", {
        type: "warning",
      })
        .then(() => {
          resetPassword({ userId: row.userId })
            .then((res) => {
              if (res && (res.code === 0 || res.code === 200 || res.success)) {
                this.$refs.resetPasswordResultDialogRef.open(res.data);
              } else {
                this.$message.error(res.message || "重置失败");
              }
            })
            .catch(() => {
              this.$message.error("重置失败");
            });
        })
        .catch(() => {});
    },
    handleDelete(row) {
      this.$confirm("确定要删除该用户吗？", "提示", {
        type: "warning",
      })
        .then(() => {
          deleteUser(row.id)
            .then((res) => {
              if (res && (res.code === 0 || res.code === 200 || res.success)) {
                this.userList = this.userList.filter((u) => u.id !== row.id);
                this.$message.success("删除成功");
              } else {
                this.$message.error(res.message || "删除失败");
              }
            })
            .catch(() => {
              this.$message.error("删除失败");
            });
        })
        .catch(() => {});
    },
    handleSaveUser(data) {
      if (data.isEdit) {
        const updateData = {
          userId: data.userId,
          realName: data.name,
          inspectionRole: data.role === "巡检员" ? "inspector" : "store_manager",
        };
        if (data.phone) {
          updateData.phone = data.phone;
        }
        if (data.role === "门店员工" && data.storeIds && data.storeIds.length > 0) {
          updateData.storeIds = data.storeIds;
        }
        updateUser(updateData)
          .then((res) => {
            if (res && (res.code === 0 || res.code === 200 || res.success)) {
              this.$message.success("修改成功");
              this.$refs.userDialogRef.onClose();
              this.handleSearch();
            } else {
              this.$message.error(res.message || "修改失败");
              this.$refs.userDialogRef.resetSaving();
            }
          })
          .catch(() => {
            this.$message.error("修改失败");
            this.$refs.userDialogRef.resetSaving();
          });
      } else {
        const inspectionUserSaveDTO = {
          password: data.password,
          realName: data.name,
          phone: data.phone,
        };
        if (data.role === "门店员工" && data.storeIds && data.storeIds.length > 0) {
          inspectionUserSaveDTO.storeId = Number(data.storeIds[0]);
        }
        // 如果为角色为巡检员
        if (data.role === "巡检员") {
          saveInspector(inspectionUserSaveDTO)
          .then((res) => {
            if (res && (res.code === 0 || res.code === 200 || res.success)) {
              const result = res.data;
              this.userList.push({
                ...result,
                storeName: result.storeName || "-",
              });
              this.$message.success("新建巡检员成功");
              this.$refs.userDialogRef.onClose();
              this.handleSearch();
            } else {
              this.$message.error(res.message || "新建失败");
              this.$refs.userDialogRef.resetSaving();
            }
          })
          .catch(() => {
            this.$message.error("新建失败");
            this.$refs.userDialogRef.resetSaving();
          });
        }else {
          // 如果为角色为门店员工
          const storeManagerData = {
            password: data.password,
            phone: data.phone,
            realName: data.name,
            storeIds: data.storeIds || [],
          };
          saveStoreManager(storeManagerData)
          .then((res) => {
            if (res && (res.code === 0 || res.code === 200 || res.success)) {
              this.$message.success("新建门店员工成功");
              this.$refs.userDialogRef.onClose();
              this.handleSearch();
            } else {
              this.$message.error(res.message || "新建失败");
              this.$refs.userDialogRef.resetSaving();
            }
          })
          .catch(() => {
            this.$message.error("新建失败");
            this.$refs.userDialogRef.resetSaving();
          });
        }
        
      }
    },
  },
};
</script>

<style lang="scss" scoped>
.user-list {
  height: 100%;
  ::v-deep .vbw-box:first-child {
    .el-form {
      &-item:last-child {
        float: right;
      }
    }
  }
  ::v-deep .vbw-box:nth-child(2) {
    height: calc(100% - 100px);
    .table-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 16px;
    }
    .vbw-box-content {
      height: 100% !important;
      .vbw-pagination {
        margin-top: 10px;
      }
      .vbw-empty {
        height: calc(100% - 100px);
      }
    }
  }
}
.search-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}

.search-input {
  width: 240px;
}

.role-select {
  width: 160px;
}
.user-table {
  width: 100%;
}

.delete-btn {
  color: #f56c6c;
}

:deep(.el-tag--primary) {
  background: #e4eeff;
  color: #4080ff;
  border-color: #c6d9f5;
}

:deep(.el-tag--success) {
  background: #f0f9eb;
  color: #67c23a;
  border-color: #b7eb8f;
}
</style>
