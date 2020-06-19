<template>
  <div class="header_container">
    <div class="left_icons">
      <slot name="fold"></slot>
    </div>
    <div class="right_icons">
      <i class="el-icon-s-custom"></i>
      <svg-icon class="icon_svg" name="out" />
    </div>
  </div>
</template>
<style lang="scss" scoped>
.header_container {
  background-color: $head_bg_color;
  height: 50px;
  line-height: 50px;
  display: flex;
  justify-content: space-between;
  i,
  .icon_svg {
    line-height: 50px;
    padding: 0 10px;
    color: $head_color;
    transition: all 0.1s ease-in;
  }
  i:hover,
  .icon_svg:hover {
    color: $head_hover_color;
  }
  .left_icons i {
    padding: 0 15px;
  }
  .right_icons {
    padding: 0 10px;
    display: flex;
    align-items: center;
  }
}
</style>
