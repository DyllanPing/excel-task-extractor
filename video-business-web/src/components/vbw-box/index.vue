<template>
  <div
    class="vbw-box"
    :style="{'margin-top': isMargin ? '16px' : '0'}"
  >
    <!-- 标题部分 -->
    <div class="vbw-box-header" v-if="isShowTabList">
      <div
        v-for="(item, index) in tabList"
        :key="index"
        class="title"
        @click="onClick(item, index)"
      >
        <span>{{ item.title }}</span>
        <div
          v-if="currenIndex === index"
          class="bar"
        />
      </div>
    </div>
    <!-- 内容区域 -->
    <div
      class="vbw-box-content"
      :style="{'padding': isForm ? '24px 24px 6px 24px' : '24px 16px'}"
    >
      <slot />
    </div>
  </div>
</template>

<script>
export default {
  name: "VbwBox",
  props: {
    // tabList 是否显示
    tabList: {
      type: Array,
      default: () => []
    },
    // 默认选中
    defaultValue: {
      type: Number,
      default: 0
    },
    // 顶部距离
    isMargin: {
      type: Boolean,
      default: false
    },
    // 是否是表单
    isForm: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      // 选中的item
      currenValue: null
    }
  },
  computed: {
    // 是否显示tabList
    isShowTabList() {
      return this.tabList.length > 0;
    },
    // 确认默认展示
    currenIndex() {
      return this.currenValue ?? this.defaultValue
    }
  },
  methods: {
    /**
     * 点击事件
     * @param item 选中的item
     * @param index 选中的index
     */
    onClick(item, index) {
      this.currenValue = index;
      this.$emit('tabClick', item, index);
    }
  }
}
</script>

<style scoped lang="scss">
.vbw-box {
  width: 100%;
  background: #FFFFFF;
  box-shadow: 0 1px 3px 0 #3d71e81a;
  border-radius: 8px;
  &-header {
    padding: 0 32px;
    border-bottom: 1px solid #E7EAF1;
    display: flex;
    caret-color: transparent;
    .title {
      margin-right: 48px;
      padding: 16px 0;
      position: relative;
      cursor: pointer;
      .bar {
        width: 64%;
        height: 4px;
        background: #2D68F6;
        border-radius: 2px;
        position: absolute;
        bottom: 0;
        left: 0;
        right: 0;
        margin: auto;
      }
    }
  }
}
</style>
