<template>
  <div class="home">
    <!-- 大屏模式隐藏通知公告条与公告弹窗；退出大屏后恢复 -->
    <vbw-announcement-bar v-if="!isBigScreenHome" />
    <div class="home-left">
      <img
        src="@/assets/images/user/home/loge.png"
        alt="logo"
        class="logo"
      />
      <div class="welcome">欢迎来到，{{ title }}</div>
    </div>
    <vbw-announcement-dialog v-if="!isBigScreenHome" />
  </div>
</template>

<script>
export default {
  name: "UserHome",

  data() {
    return {
      // 头部菜单是否展开（false = 大屏模式）
      isDownMenu: true,
    };
  },

  computed: {
    // 获取标题
    title() {
      return process.env.VUE_APP_TITLE;
    },
    // 大屏首页且处于大屏模式时隐藏公告
    isBigScreenHome() {
      return !!this.$route.meta.isScreen && !this.isDownMenu;
    },
  },

  mounted() {
    this.$eventBus.$on("layout::header::isDownMenu", this.onDownMenuChange);
  },

  beforeDestroy() {
    this.$eventBus.$off("layout::header::isDownMenu", this.onDownMenuChange);
  },

  methods: {
    onDownMenuChange(val) {
      this.isDownMenu = val;
    },
  },
};
</script>

<style scoped lang="scss">
.home {
  position: relative;
  width: 100%;
  height: 100%;
  background-image: url("~@/assets/images/user/home/background.png");
  background-size: 100% 100%;

  &-left {
    padding-top: 339px;
    padding-left: 234px;

    .logo {
      width: 110px;
      height: 112px;
      margin-bottom: 80px;
      margin-left: 199px;
    }

    .welcome {
      width: 507px;
      height: 84px;
      font-family: PingFangSC-Medium;
      font-weight: 500;
      font-size: 60px;
      /* 标准的语法 */
      background: linear-gradient(270deg, #1890ff, #1ed1e7);
      /* Chrome, Safari, Opera */
      -webkit-background-clip: text;
      /* 让文字透明以显示背景 */
      color: transparent;
    }
  }
}
</style>
