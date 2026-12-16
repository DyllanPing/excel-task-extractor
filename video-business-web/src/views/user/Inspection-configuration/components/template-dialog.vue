<template>
  <vbw-dialog
    title="模板信息"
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
        label="模板名称"
        prop="name"
      >
        <el-input
          v-model="form.name"
          placeholder="请输入模板名称"
        />
      </el-form-item>
      <el-form-item
        label="适用行业"
        prop="industry"
      >
        <el-select
          v-model="form.industry"
          placeholder="请选择适用行业"
        >
          <el-option label="零售行业" value="零售行业" />
          <el-option label="餐饮行业" value="餐饮行业" />
          <el-option label="酒店行业" value="酒店行业" />
          <el-option label="其他" value="其他" />
        </el-select>
      </el-form-item>
    </el-form>
  </vbw-dialog>
</template>

<script>
import { deepClone } from "@/utils/common";
import VbwDialog from "@/components/vbw-dialog";

export default {
  name: "TemplateDialog",
  components: {
    VbwDialog,
  },
  data() {
    return {
      dialogVisible: false,
      form: {},
      editingData: null,
      rules: {
        name: [{ required: true, message: "请输入模板名称", trigger: "blur" }],
        industry: [
          { required: true, message: "请选择适用行业", trigger: "change" },
        ],
      },
    };
  },
  methods: {
    open(data = null) {
      this.editingData = data;
      if (data) {
        this.form = deepClone({
          id: data.id,
          name: data.name,
          industry: data.industry,
          categories: data.categories?.join(",") || "",
        });
      } else {
        this.form = {
          name: "",
          industry: "",
          categories: "",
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
            categories: this.form.categories
              .split(",")
              .map((c) => c.trim())
              .filter(Boolean),
            isEdit: !!this.editingData,
          };
          this.$emit("save", result);
        }
      });
    },
  },
};
</script>
