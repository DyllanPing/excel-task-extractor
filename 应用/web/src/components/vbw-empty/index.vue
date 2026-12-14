<template>
  <!--暂无数据页面-->
  <div class="vbw-empty">
    <!-- 图标 -->
    <img
      src="@/assets/images/components/empty_icon.png"
      class="vbw-empty-icon"
      alt="空"
    />
    <!--文本-->
    <div class="vbw-empty-text">
      {{ label }}
    </div>
  </div>
</template>

<script>
export default {
  name: "VbwEmpty",
  props: {
    label: {
      type:String,
      default:'暂无数据'
    }
  }
}
</script>

<style scoped lang="scss">
.vbw-empty{
  width: 100%;
  height: 100%;
  background: white;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  &-icon{
    height: 280px;
    width: 280px;
  }
  &-text{
    font-weight: 400;
    font-size: 14px;
    text-align: center;
    color: #00000073;
  }

}
</style>
