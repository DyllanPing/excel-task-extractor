<template>
  <vbw-dialog
    title="分类信息"
    :visible="dialogVisible"
    width="400px"
    append-to-body
    cancel-text="取消"
    confirm-text="保存"
    @cancel="onClose"
    @confirm="onSave"
  >
    <el-form
      :model="form"
      :rules="rules"
      label-width="80px"
      ref="formRef"
    >
      <el-form-item
        label="分类名称"
        prop="name"
      >
        <el-input
          v-model="form.name"
          placeholder="请输入分类名称"
        />
      </el-form-item>
    </el-form>
  </vbw-dialog>
</template>

<script>
import { deepClone } from "@/utils/common";
import VbwDialog from "@/components/vbw-dialog";

export default {
  name: "CategoryDialog",
  components: {
    VbwDialog,
  },
  data() {
    return {
      dialogVisible: false,
      form: {},
      editingData: null,
      rules: {
        name: [{ required: true, message: "请输入分类名称", trigger: "blur" }],
      },
    };
  },
  methods: {
    open(data = null, templateId) {
      this.editingData = data;
      if (data) {
        this.form = deepClone({
          id: data.id,
          name: data.name,
          templateId: templateId || data.templateId,
        });
      } else {
        this.form = {
          name: "",
          templateId,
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
