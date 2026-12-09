<template>
  <vbw-dialog
    :title="editingData ? '修改点检项' : '添加点检项'"
    :visible="dialogVisible"
    width="500px"
    append-to-body
    cancel-text="取消"
    confirm-text="保存"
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
        label="点检项名称"
        prop="name"
      >
        <el-input
          v-model="form.name"
          placeholder="请输入点检项名称"
          :maxlength="20"
          show-word-limit
        />
      </el-form-item>
      <el-form-item
        label="检查标准"
        prop="standard"
      >
        <el-input
          v-model="form.standard"
          type="textarea"
          :rows="3"
          placeholder="请输入检查标准"
          :maxlength="50"
          show-word-limit
        />
      </el-form-item>
    </el-form>
  </vbw-dialog>
</template>

<script>
import { deepClone } from "@/utils/common";
import VbwDialog from "@/components/vbw-dialog";

export default {
  name: "ItemDialog",
  components: {
    VbwDialog,
  },
  data() {
    return {
      dialogVisible: false,
      form: {},
      editingData: null,
      rules: {
        name: [{ required: true, message: "请输入点检项名称", trigger: "blur" }],
        standard: [{ required: true, message: "请输入检查标准", trigger: "blur" }],
      },
    };
  },
  methods: {
    open(categoryId, item = null) {
      this.editingData = item;
      if (item) {
        this.form = deepClone({
          id: item.id,
          name: item.name,
          standard: item.standard,
          categoryId,
        });
      } else {
        this.form = {
          name: "",
          standard: "",
          categoryId,
        };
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
      this.$refs.formRef?.clearValidate();
      this.$emit("close");
    },
    onSave() {
      this.$refs.formRef.validate((valid) => {
        if (valid) {
          const result = {
            ...this.form,
            isEdit: !!this.editingData,
          };
          this.$emit("save", result);
        }
      });
    },
  },
};
</script>
