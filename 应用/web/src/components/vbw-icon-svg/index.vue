<template>
  <svg class="vbw-icon-svg" aria-hidden="true">
    <use :xlink:href="`#icon-${name}`" />
  </svg>
</template>

<script>
export default {
  name: "VbwIconSvg",
  props: {
    // 图标名称
    name: {
      type: String,
      required: true
    },
  },
}
</script>

<style scoped lang="scss">
.vbw-icon-svg {
  width: 24px;
  height: 24px;
  position: relative;
  top: 0.5px;
  font-size: 16px;
  fill: currentColor;
  overflow: hidden;
}
</style>
