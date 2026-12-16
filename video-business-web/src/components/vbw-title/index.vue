<template>
  <div class="vbw-title">
    <img
      v-if="isDevice"
      src="@/assets/images/components/title_device.png"
      alt="logo"
      class="vbw-title-device"
    />
    <img
      v-else
      src="@/assets/images/components/title_circle.png"
      alt="logo"
      class="vbw-title-img"
    />
    <div class="vbw-title-text">{{title}}</div>
  </div>
</template>

<script>
export default {
  name: "VbwTitle",
  props: {
    // 标题
    title: {
      type: String,
      required: true,
    },
    // 图标
    isDevice: {
      type: Boolean,
      default: false
    }
  },
}
</script>

<style scoped lang="scss">
.vbw-title{
  display: flex;
  align-items: center;

  &-device{
    width: 40px;
    height: 40px;
  }

  &-img{
    width: 23px;
    height: 14px;
  }

  &-text{
    padding-left: 8px;
    font-family: PingFangSC-Medium, serif;
    font-weight: 500;
    font-size: 16px;
    color: #000000d9;
  }
}
</style>
