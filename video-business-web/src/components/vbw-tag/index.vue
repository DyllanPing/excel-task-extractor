<!--
 - @author pany
 - @time 2024/8/14
 - @description 标签
-->
<template>
  <div
    :class="{ [current.class]: true, 'vbw-tag': true }"
    :style="current.style + (background && current.background)"
  >
    <!-- 圈 -->
    <div
      v-if="current.hasCircle"
      :style="current.circleStyle"
      class="vbw-tag-point"
    />
    <!-- 文本 -->
    <div>{{ text }}</div>
  </div>
</template>
<script>
export default {
  props: {
    // 背景
    background: {
      type: Boolean,
      default: false,
    },
    //文本内容
    text: {
      type: String,
      required: true,
    },
  },
  computed: {
    // 获取当前字典中某个值
    current() {
      return this.dictionary.find((item) => item.text.includes(this.text)) || {}
    },
  },
  beforeCreate() {
    this.dictionary = [
      {
        text: ['离线', '未使用','未推送'],
        style: `color: #ff4e4e;`,
        class: 'vbw-tag-text',
        background: `
          background: #fff2f0;
          border: 1px solid #ff4e4e;
          border-radius: 2.4px;
          width: 48px;
          justify-content: center;
        `,
      },
      {
        text: ['在线', '使用中','已推送'],
        style: `color: #00c852;`,
        class: 'vbw-tag-text',
        background: `
          background: #f6ffed;
          border: 1px solid #00c852;
          border-radius: 2.4px;
          width: 48px;
          justify-content: center;
        `,
      },
      {
        text: ['已过期', '未注册'],
        style: `color: #00000073;`,
        class: 'vbw-tag-text',
        background: `
          background: #F5F5F5;
          border: 1px solid #00000073;
          border-radius: 2.4px;
          width: 48px;
          justify-content: center;
        `,
      },
       {
        text: ['非推送包'],
        style: `color: #0052D9;`,
        class: 'vbw-tag-text',
        background: `
          background: #F5F5F5;
          border: 1px solid #0052D9;
          border-radius: 2.4px;
          width: 48px;
          justify-content: center;
        `,
      },
      {
        text: ['消息类型'],
        style: `color: #E6A23C;`,
        class: 'vbw-tag-title',
        background: `
          background: #FCF6EC;
        `,
      },
      {
        text: ['设备离线'],
        style: `color: #F56C6C;`,
        class: 'vbw-tag-title',
        background: `
          background: #FEF0F0;
        `,
      },
      {
        text: ['正在配置'],
        style: 'color: #000000a6;',
        class: 'vbw-tag-circle',
        hasCircle: true,
        circleStyle: 'background: #2D68F6;',
      },
      {
        text: ['已完成'],
        style: 'color: #000000a6',
        class: 'vbw-tag-circle',
        hasCircle: true,
        circleStyle: 'background: #00C852;',
      },
      {
        text: ['未配置'],
        style: 'color: #000000a6',
        class: 'vbw-tag-circle',
        hasCircle: true,
        circleStyle: 'background: #FF4E4E;',
      },
      {
        text: ['已绑定'],
        style: `color: #0052D9;`,
        class: 'vbw-tag-text',
        background: `
          background: #F5F5F5;
          border: 1px solid #00000073;
          border-radius: 2.4px;
          width: 48px;
          justify-content: center;
        `,
      },
      {
        text: ['未绑定'],
        style: `color: #FF4E4E;`,
        class: 'vbw-tag-text',
        background: `
          background: #F5F5F5;
          border: 1px solid #00000073;
          border-radius: 2.4px;
          width: 48px;
          justify-content: center;
        `,
      },
    ]
  },
}
</script>
<style scoped lang="scss">
.vbw-tag {
  display: inline-block;
  &-text {
    font-weight: 400;
    font-size: 14px;
    display: flex;
    height: 26px;
    align-items: center;
  }
  &-title {
    font-family: PingFangSC-Medium, serif;
    font-weight: 500;
    font-size: 16px;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 96px;
    height: 38px;
    border-radius: 4px;
  }
  &-circle {
    display: flex;
    align-items: center;
    font-weight: 400;
    font-size: 14px;
    color: #000000a6;
    .vbw-tag-point {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      margin-right: 4px;
    }
  }
}
</style>
