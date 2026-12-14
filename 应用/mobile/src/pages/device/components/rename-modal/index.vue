<template>
  <vba-modal
    title="重命名"
    :showModal="show"
    @cancel="$emit('cancel')"
    @confirm="onConfirm"
  >
    <u-form
      :model="form"
      :rules="rules"
      ref="deviceForm"
    >
      <u-form-item prop="name">
        <vba-input
          type="text"
          :maxlength="maxLength"
          v-model="form.name"
          placeholder="请输入设备名称"
        />
      </u-form-item>
    </u-form>
  </vba-modal>
</template>

<script>
import { regEx } from '@/utils/constant';

export default {
  name: 'RenameModal',
  props: {
    show: {
      type: Boolean,
      default: false,
    },
    name: {
      type: String,
      default: '',
    },
    maxLength: {
      type: Number,
      default: 20,
    },
  },
  data() {
    return {
      form: {
        name: '',
      },
      rules: {
        name: [
          {
            required: true,
            message: '请输入设备名称',
            trigger: ['blur', 'change'],
          },
          {
            pattern: regEx.deviceName,
            message: '请输入中文/英文数字组合',
            trigger: ['blur', 'change'],
          },
        ],
      },
    };
  },
  watch: {
    show(val) {
      if (val) {
        this.form.name = this.name || '';
      }
    },
  },
  methods: {
    onConfirm() {
      this.$refs.deviceForm.validate().then(() => {
        this.$emit('confirm', this.form.name);
      });
    },
  },
};
</script>
