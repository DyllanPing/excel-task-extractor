<template>
  <!--空白页-->
  <view class="vba-empty">
    <!--图标-->
    <image
      src="/static/images/components/empty_icon.png"
      class="icon"
    />
    <!--文本-->
    <text class="text">
      {{ text }}
    </text>
  </view>
</template>

<script>
export default {
  name: "VbaEmpty",
  props: {
    // 缺省文本
    text: {
      type: String,
      default: '暂无数据'
    }
  }
}
</script>

<style scoped lang="scss">
.vba-empty{
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  .icon{
    width: 276rpx;
    height: 186rpx;
    margin-bottom: 32rpx;
  }
  .text{
    font-weight: 400;
    font-size: 28rpx;
    color: rgba(34, 34, 34, 0.35);
    line-height: 40rpx;
  }
}
</style>