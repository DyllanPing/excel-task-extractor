<template>
  <div>
    <el-select v-model="value" clearable placeholder="请选择" @change="select_change">
      <el-option
        v-for="item in options"
        :key="item.value"
        :label="item.label || item.value"
        :value="item.value"
      ></el-option>
    </el-select>
  </div>
</template>
<script>
export default {
  props: {
    select_option: {
      type: String,
      default: ""
    },
    select_config: {
      type: Object,
      default: () => {}
    }
  },
  data() {
    return {
      options: [],
      option: [
        { value: "name", label: "姓名" },
        { value: "phone", label: "手机号" },
        { value: "id", label: "任务ID" }
      ],
      value: ""
    };
  },
  methods: {
    init_option() {
      let sel_pick_int = this.select_config.init;
      let sel_option = [];
      sel_pick_int.forEach(item => {
        let arr = this.option.filter(elem => elem.value == item)[0];
        sel_option.push(arr);
      });
      this.options = sel_option;
    },
    select_change() {
      this.$emit("update:select_option", this.value);
    }
  },
  watch: {
    config: {
      handler(newValue, oldValue) {
        this.init_option();
      },
      immediate: true // 组件初始化时，马上对config监听。
    }
  }
};
</script>