<template>
  <!--布防时间轴-->
  <div class="deployment-timeline">
    <div
      v-for="i in TIME_NUMBER"
      :key="i"
      class="item"
      :class="{
        'odd-item': i % 2 === 0,
        'active-item': selectTimes.includes(i - 1),
        'active-left-item': selectTimes.includes(i - 2) && !selectTimes.includes(i),
        'active-right-item': selectTimes.includes(i) && !selectTimes.includes(i - 2),
        'active-none-item': !selectTimes.includes(i - 2) && !selectTimes.includes(i),
        'last-item': i === TIME_NUMBER,
      }"
      :style="{ cursor: isEditable ? 'pointer' : 'not-allowed' }"
      @mousedown.prevent="onMousedown(i - 1)"
      @mouseup.prevent="onMouseup"
      @mouseover.prevent="onMouseover(i - 1)"
    >
      <div
        class="item-label"
        v-if="i % 2 === 1 || i === TIME_NUMBER"
      >
        {{ showDate(i) }}
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: "AiDialogTimeline",
  props: {
    //时间段
    times: {
      type: Array,
      default: () => [],
    },
    //是否可编辑
    isEditable: {
      type: Boolean,
      default: true,
    },
  },
  data() {
    return {
      // 选择时间点
      selectTimes: [],
      // 是否拖拽中
      isDrawing: false,
      // 时间段数字
      TIME_NUMBER: 24,
    };
  },
  computed: {
    // 布防时间段
    deployTime: {
      get() {
        return this.times;
      },
      set(val) {
        this.$emit("update:times", val);
      },
    },
  },
  watch: {
    // 监听选择时间点
    selectTimes(newVal) {
      if (newVal.length > 0) {
        let arr = [...newVal];
        arr.sort((a, b) => {
          return a - b;
        });
        this.deployTime = this.mergeConsecutiveNumbers(arr);
      } else {
        this.deployTime = [];
      }
    },
  },
  mounted() {
    //新增鼠标松开监听事件
    document.addEventListener("mouseup", this.stopDrawing, false);
    this.selectTimes = this.expandRanges(this.times);
  },
  beforeDestroy() {
    //取消鼠标松开监听事件
    document.removeEventListener("mouseup", this.stopDrawing, false);
  },
  methods: {
    /**
     * 展示布防时间
     * @param {*} i 当前数值
     */
    showDate(i) {
      if (i % 2 === 1) {
        return i - 1 + ":00";
      } else if (i === this.TIME_NUMBER) {
        return "24:00";
      }
    },
    /**
     * 停止拖拽
     */
    stopDrawing() {
      if (this.isDrawing) {
        this.$emit("change", this.deployTime);
      }
      this.isDrawing = false;
    },
    /**
     * 处理选中时间格
     * @param item 当前数值
     */
    handleSlider(item) {
      if (this.selectTimes.includes(item)) {
        const index = this.selectTimes.indexOf(item);
        this.selectTimes.splice(index, 1);
      } else {
        this.selectTimes.push(item);
      }
    },
    /**
     * 鼠标松开事件
     */
    onMouseup() {
      this.isDrawing = false;
      this.$emit("change", this.deployTime);
    },
    /**
     * 鼠标按下事件
     * @param i 时间格序号
     */
    onMousedown(i) {
      if (this.isEditable) {
        this.isDrawing = true;
        this.handleSlider(i);
      }
    },
    /**
     * 鼠标移动事件
     * @param i 时间格序号
     */
    onMouseover(i) {
      if (this.isEditable && this.isDrawing) {
        this.handleSlider(i);
      }
    },
    /**
     * 将数组[1,2,3,5,6,8,9]转换成['1-4','5-7','8-10']
     * @param arr 源数组
     */
    mergeConsecutiveNumbers(arr) {
      let result = [];
      let start = null;
      let end = null;
      for (let value of arr) {
        if (start === null) {
          start = value;
          end = value;
        } else if (value === end + 1) {
          end = value;
        } else {
          if (start === end) {
            result.push(`${start}-${start + 1}`);
          } else {
            result.push(`${start}-${end + 1}`);
          }
          start = value;
          end = value;
        }
      }
      // 处理最后一个数字或数字范围
      if (start === end) {
        result.push(`${start}-${start + 1}`);
      } else {
        result.push(`${start}-${end + 1}`);
      }
      return result;
    },
    /**
     * 将数组['1-3','5-6','8-9']转换成[1,2,5,8]
     * @param arr 源数组
     */
    expandRanges(arr) {
      let result = [];
      for (let value of arr) {
        const item = value;
        if (typeof item === "string" && item.includes("-")) {
          // 处理范围字符串
          const [start, end] = item.split("-").map(Number);
          for (let j = start; j <= end - 1; j++) {
            result.push(j);
          }
        } else {
          // 直接添加数字到结果数组
          result.push(Number(item));
        }
      }
      return result;
    },
    /**
     * 修改选择时间点
     * @param time 时间点
     * @param isUpdate 是否触发事件
     */
    changeSelectTime(time, isUpdate) {
      this.selectTimes = this.expandRanges(time);
      isUpdate && this.$emit("change", this.deployTime);
    },
  },
};
</script>

<style scoped lang="scss">
.deployment-timeline {
  width: 100%;
  height: 14px;
  background: rgba(0, 0, 0, 0.05);
  border-radius: 10px;
  padding: 0 7px;
  position: relative;
  display: flex;
  .item {
    width: calc(100% / 24);
    height: 100%;
    text-align: center;
    position: relative;
    cursor: pointer;
    &::before {
      content: "";
      width: 5px;
      height: 1px;
      background-color: #0000001a;
      position: absolute;
      left: -5px;
      transform: rotate(90deg);
      top: 17px;
    }
    &-label {
      width: 27px;
      height: 16px;
      font-weight: 400;
      font-size: 10px;
      color: rgba(0, 0, 0, 0.5);
      text-align: center;
      position: absolute;
      left: -15.5px;
      top: 22px;
    }
  }
  .odd-item {
    &::before {
      top: -4px;
    }
  }
  .active-item {
    background: #2d68f6;
  }
  .active-left-item {
    border-radius: 0 9px 9px 0;
  }
  .active-right-item {
    border-radius: 9px 0 0 9px;
  }
  .active-none-item {
    border-radius: 9px;
  }
  .last-item {
    .item-label {
      left: 10px;
      &::before {
        content: "";
        width: 5px;
        height: 1px;
        background-color: #0000001a;
        position: absolute;
        left: 1px;
        top: -7px;
        transform: rotate(90deg);
      }
    }
  }
}
</style>
