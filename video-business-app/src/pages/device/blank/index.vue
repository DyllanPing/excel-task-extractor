<template>
  <!--空白页，防止视频退出全屏页面布局错误问题-->
  <view />
</template>
<script>
export default {
  name: "Blank",
  onShow() {
    this.$tab.navigateBack();
  },
};
</script>
