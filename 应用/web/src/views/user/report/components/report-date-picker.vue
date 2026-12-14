<template>
  <div class="rp-dp">
    <span class="rp-dp-ico" v-html="ICON.calendar" />
    <span class="rp-dp-txt">{{ value || placeholder }}</span>
    <span v-if="weekday" class="rp-dp-wd">{{ weekday }}</span>
    <span class="rp-dp-chev">▼</span>
    <el-date-picker
      v-model="inner"
      class="rp-dp-native"
      type="date"
      value-format="yyyy-MM-dd"
      :clearable="false"
      :editable="false"
      @change="onChange"
    />
  </div>
</template>

<script>
const ICON = {
  calendar:
    '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3.5" y="5" width="17" height="15.5" rx="2.5"/><path d="M3.5 9.5h17M8 3.5v3M16 3.5v3"/></svg>',
};

export default {
  name: "ReportDatePicker",
  props: {
    value: {
      type: String,
      default: "",
    },
    placeholder: {
      type: String,
      default: "选择日期",
    },
  },
  data() {
    return {
      ICON,
      inner: this.value,
    };
  },
  computed: {
    weekday() {
      if (!this.value) return "";
      const parts = this.value.split("-").map(Number);
      if (parts.length !== 3 || parts.some((item) => !item)) return "";
      const date = new Date(parts[0], parts[1] - 1, parts[2]);
      if (Number.isNaN(date.getTime())) return "";
      return `周${"日一二三四五六"[date.getDay()]}`;
    },
  },
  watch: {
    value(val) {
      if (val !== this.inner) this.inner = val;
    },
  },
  methods: {
    onChange(val) {
      this.$emit("input", val);
      this.$emit("change", val);
    },
  },
};
</script>

<style scoped lang="scss">
.rp-dp {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 32px;
  padding: 0 12px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #ffffff;
  font-size: 13px;
  color: #1f2329;
  cursor: pointer;
  transition: border-color 0.15s, box-shadow 0.15s;

  &:hover {
    border-color: #b9c8f5;
  }

  &:focus-within {
    border-color: #2d68f6;
    box-shadow: 0 0 0 3px rgba(45, 104, 246, 0.1);
  }
}

.rp-dp-ico {
  display: inline-flex;
  color: #8a93a3;
}

.rp-dp-txt {
  white-space: nowrap;
}

.rp-dp-wd {
  font-size: 12px;
  color: #99a0ab;
}

.rp-dp-chev {
  margin-left: 2px;
  font-size: 10px;
  color: #a3a9b3;
}

/* 原生日期框铺满容器并隐藏，点击任意位置即可唤起日历 */
.rp-dp-native {
  position: absolute !important;
  inset: 0 !important;
  width: 100% !important;
  height: 100% !important;
  opacity: 0;

  ::v-deep .el-input__inner {
    width: 100%;
    height: 100%;
    cursor: pointer;
  }
}
</style>
