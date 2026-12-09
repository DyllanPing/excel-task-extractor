<template>
  <picker
    class="rp-picker"
    mode="selector"
    :range="names"
    :value="index"
    :disabled="!stores.length"
    @change="onChange"
  >
    <view class="rp-picker-value">{{ displayName }}</view>
    <text class="rp-caret">▾</text>
  </picker>
</template>

<script>
import { getStoreList } from "@/api/patrol";

export default {
  name: "ReportStorePicker",
  props: {
    value: {
      type: [String, Number],
      default: "",
    },
  },
  data() {
    return {
      stores: [],
      index: 0,
    };
  },
  computed: {
    names() {
      return this.stores.map((item) => item.name);
    },
    displayName() {
      if (!this.stores.length) return "暂无门店";
      return this.stores[this.index] ? this.stores[this.index].name : "请选择门店";
    },
  },
  watch: {
    value(val) {
      this.syncIndex(val);
    },
  },
  created() {
    this.fetchStores();
  },
  methods: {
    fetchStores() {
      getStoreList()
        .then((res) => {
          const list = Array.isArray(res && res.data) ? res.data : [];
          this.stores = list.map((item) => ({
            id: String(item.id || item.storeId || ""),
            name: item.name || item.storeName || "未命名门店",
          }));
          this.$emit("loaded", this.stores);
          if (!this.stores.length) return;
          const matched = this.stores.findIndex((item) => String(item.id) === String(this.value));
          this.index = matched >= 0 ? matched : 0;
          // 首次进入时回填默认门店
          if (matched < 0) this.$emit("input", this.stores[0].id);
        })
        .catch(() => {
          this.stores = [];
        });
    },
    onChange(event) {
      const index = Number(event.detail.value);
      if (!this.stores[index]) return;
      this.index = index;
      this.$emit("input", this.stores[index].id);
    },
    syncIndex(val) {
      const matched = this.stores.findIndex((item) => String(item.id) === String(val));
      if (matched >= 0) this.index = matched;
    },
  },
};
</script>

<style scoped lang="scss">
@import "../report.scss";
</style>
