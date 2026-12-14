<template>
  <div class="rp-store-pill" :class="{ 'is-open': opened }">
    <span class="rp-store-pin" v-html="pinSvg" />
    <el-select
      :value="value"
      :loading="loading"
      :placeholder="placeholder"
      filterable
      clearable
      size="small"
      popper-class="rp-store-popper"
      class="rp-store-select"
      @change="onChange"
      @visible-change="onVisibleChange"
    >
      <el-option
        v-for="item in list"
        :key="item.id"
        :label="item.name"
        :value="item.id"
      />
    </el-select>
  </div>
</template>

<script>
import { getStoreSelectList } from "@/api/user/shop-management";
import { getCachedStoreList, setCachedStoreList } from "../filter-cache";

const PIN_SVG =
  '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 21s7-5.5 7-11a7 7 0 1 0-14 0c0 5.5 7 11 7 11z"/><circle cx="12" cy="10" r="2.5"/></svg>';

export default {
  name: "ReportStoreSelect",
  props: {
    value: {
      type: [String, Number],
      default: "",
    },
    placeholder: {
      type: String,
      default: "请选择门店",
    },
    // 未选中时是否自动选中第一项
    autoSelect: {
      type: Boolean,
      default: true,
    },
  },
  data() {
    return {
      // 先用缓存列表回显，避免切页时下拉先展示默认门店再跳转
      list: getCachedStoreList(),
      loading: false,
      opened: false,
      pinSvg: PIN_SVG,
    };
  },
  created() {
    this.fetchStores();
  },
  methods: {
    fetchStores() {
      this.loading = true;
      getStoreSelectList()
        .then((res) => {
          const list = (res && res.data) || [];
          this.list = list;
          setCachedStoreList(list);
          this.$emit("loaded", list);
          if (this.autoSelect && !this.value && list.length) {
            this.$emit("input", list[0].id);
          }
        })
        .catch(() => {
          this.list = [];
        })
        .finally(() => {
          this.loading = false;
        });
    },
    onChange(val) {
      this.$emit("input", val);
      this.$emit("change", val);
    },
    onVisibleChange(visible) {
      this.opened = visible;
    },
  },
};
</script>

<style scoped lang="scss">
.rp-store-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 4px 0 10px;
  background: #f2f3f5;
  border-radius: 8px;
  transition: background 0.15s;
  &:hover,
  &.is-open {
    background: #eceef2;
  }
  .rp-store-pin {
    display: flex;
    align-items: center;
    color: #2d68f6;
    svg {
      display: block;
    }
  }
}
.rp-store-select {
  width: 168px;
  ::v-deep .el-input__inner {
    height: 30px;
    line-height: 30px;
    padding: 0 22px 0 0;
    border: none;
    background: transparent;
    font-size: 13px;
    color: #595959;
    &::placeholder {
      color: #8a9099;
    }
  }
  ::v-deep .el-input__icon {
    line-height: 30px;
    color: #8a9099;
  }
  ::v-deep .el-input__suffix-inner {
    display: inline-flex;
    align-items: center;
  }
}
</style>

<style lang="scss">
/* 门店下拉面板（挂载在 body，需全局样式） */
.rp-store-popper {
  border: 1px solid #eef0f4;
  border-radius: 8px;
  box-shadow: 0 8px 24px rgba(16, 24, 40, 0.12);
  .el-select-dropdown__list {
    padding: 4px 0;
  }
  .el-select-dropdown__item {
    height: 38px;
    line-height: 38px;
    padding: 0 16px;
    font-size: 14px;
    color: #1f2329;
  }
  .el-select-dropdown__item.hover,
  .el-select-dropdown__item:hover {
    background: #f5f8ff;
  }
  .el-select-dropdown__item.selected {
    background: #eef4ff;
    color: #2d68f6;
    font-weight: 500;
  }
  .popper__arrow {
    display: none;
  }
}
</style>
