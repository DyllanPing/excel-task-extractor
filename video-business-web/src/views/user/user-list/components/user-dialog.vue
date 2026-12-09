<template>
  <vbw-dialog
    :title="editingData ? '编辑用户' : '新建用户'"
    :visible="dialogVisible"
    width="450px"
    append-to-body
    cancel-text="取消"
    confirm-text="保存"
    :loading="saving"
    @cancel="onClose"
    @confirm="onSave"
  >
    <el-form
      :model="form"
      :rules="rules"
      label-width="100px"
      ref="formRef"
    >
      <el-form-item
        label="姓名"
        prop="name"
      >
        <el-input
          v-model="form.name"
          placeholder="请输入姓名"
          :maxlength="20"
          show-word-limit
        />
      </el-form-item>
      <el-form-item
        label="角色"
        prop="role"
      >
        <el-select
          v-model="form.role"
          placeholder="请选择角色"
        >
          <el-option label="巡检员" value="巡检员" />
          <el-option label="门店员工" value="门店员工" />
        </el-select>
      </el-form-item>
      <el-form-item
        label="手机号/账号"
        prop="phone"
      >
        <el-input
          v-model="form.phone"
          placeholder="请输入手机号/账号"
          :maxlength="accountMaxLength"
          :disabled="phoneDisabled"
        />
        <span v-if="phoneDisabled" class="disabled-tip">{{ disabledReason }}</span>
      </el-form-item>
      <el-form-item
        v-if="!editingData"
        label="密码"
        prop="password"
      >
        <el-input
          v-model="form.password"
          placeholder="请输入密码"
        />
      </el-form-item>
      <el-form-item
        v-if="form.role === '门店员工'"
        label="绑定门店"
        prop="storeIds"
      >
        <el-table
          :data="storeList"
          :show-header="false"
          class="store-table"
          max-height="200px"
        >
          <el-table-column width="50" align="center">
            <template slot-scope="scope">
              <el-checkbox
                :checked="form.storeIds?.includes(scope.row.id)"
                @change="(val) => onStoreChange(val, scope.row.id)"
              />
            </template>
          </el-table-column>
          <el-table-column prop="name" label="门店名称">
            <template slot-scope="scope">
              {{ scope.row.name }}
            </template>
          </el-table-column>
        </el-table>
      </el-form-item>
    </el-form>
  </vbw-dialog>
</template>

<script>
import { deepClone, debounce } from "@/utils/common";
import VbwDialog from "@/components/vbw-dialog";
import { getStoreSelectList } from "@/api/user/shop-management";
import { regEx, STATIC } from "@/utils/constant";

export default {
  name: "UserDialog",
  components: {
    VbwDialog,
  },
  created() {
    this.debouncedSave = debounce(this.doSave, 500);
  },
  data() {
    return {
      dialogVisible: false,
      form: {},
      editingData: null,
      storeList: [],
      phoneDisabled: false,
      disabledReason: "",
      saving: false,
      accountMaxLength: STATIC.ACCOUNT_MAX_LENGTH,
      rules: {
        name: [{ required: true, message: "请输入姓名", trigger: "blur" }],
        phone: [
          { required: true, message: "请输入手机号/账号", trigger: "blur" },
          {
            pattern: regEx.account,
            message: "手机号/账号需4-50位字母或数字",
            trigger: "blur",
          },
        ],
        role: [{ required: true, message: "请选择角色", trigger: "change" }],
    
        password: [
          { required: true, message: "请输入密码", trigger: ["blur", "change"] },
          {
            pattern: regEx.password,
            message: "密码需8-20位，包含大小写字母、数字和特殊字符",
            trigger: ["blur", "change"],
          },
        ],
        storeIds: [
          { required: true, message: "请选择至少一个门店", trigger: "change" },
        ],
      },
    };
  },
  watch: {
    "form.role"(val) {
      if (val !== "门店员工") {
        this.form.storeIds = [];
      }
    },
  },
  mounted() {
    this.loadStoreList();
  },
  methods: {
    loadStoreList() {
      getStoreSelectList()
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            this.storeList = res.data || [];
          }
        })
        .catch(() => {});
    },
    open(data = null, options = {}) {
      console.log("open", data);
      this.editingData = data;
      this.phoneDisabled = options.phoneDisabled || false;
      this.disabledReason = options.disabledReason || "";

      if (data) {
        const storeIds = data.stores?.map((s) => s.storeId) || [];
        this.form = deepClone({
          userId: data.userId,
          name: data.realName,
          role: data.roleName,
          phone: data.phone,
          storeIds,
        });
      } else {
        this.form = {
          name: "",
          username: "",
          role: "",
          phone: "",
          password: "",
        };
        this.phoneDisabled = false;
        this.disabledReason = "";
      }
      this.dialogVisible = true;
      this.$nextTick(() => {
        this.$refs.formRef?.clearValidate();
      });
    },
    onClose() {
      this.dialogVisible = false;
      this.editingData = null;
      this.form = {};
      this.phoneDisabled = false;
      this.disabledReason = "";
      this.saving = false;
      this.$refs.formRef?.clearValidate();
      this.$emit("close");
    },
    onStoreChange(val, storeId) {
      if (!this.form.storeIds) {
        this.form.storeIds = [];
      }
      if (val) {
        this.form.storeIds.push(storeId);
      } else {
        this.form.storeIds = this.form.storeIds.filter((id) => id !== storeId);
      }
    },
    onSave() {
      this.$refs.formRef.validate((valid) => {
        if (valid) {
          this.debouncedSave();
        }
      });
    },
    doSave() {
      this.saving = true;
      const result = {
        ...this.form,
        isEdit: !!this.editingData,
      };
      this.$emit("save", result);
    },
    resetSaving() {
      this.saving = false;
    },
  },
};
</script>

<style scoped lang="scss">
.store-table {
  border: 1px solid #e7e9ea;
  border-radius: 8px;
}

.disabled-tip {
  display: block;
  color: #909399;
  font-size: 12px;
  margin-top: 8px;
}
</style>
