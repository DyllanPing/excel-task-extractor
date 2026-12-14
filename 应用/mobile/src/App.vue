<script>
import { getToken } from "@/utils/token";
import store from "@/store";

export default {
  onLaunch: function () {
    this.initApp();
  },
  methods: {
    /**
     * 初始化应用
     */
    initApp() {
      // 获取系统信息
      store.dispatch("getSystemInfo");
      // 检查用户登录状态
      this.checkLogin();
    },
    /**
     * 检查用户登录状态
     */
    checkLogin() {
      // #ifdef APP-PLUS
      setTimeout(() => {
        plus.navigator.closeSplashscreen();
      }, 2000);
      // #endif
      if (!getToken()) {
        this.$tab.reLaunch("/pages/login/index");
      } else {
        store.dispatch("getUserInfo");
      }
    },
  },
};
</script>

<style lang="scss">
/* #ifndef APP-PLUS-NVUE */
@font-face {
  font-family: "Source Han Sans SC";
  src: url("/static/fonts/SourceHanSansCN-Regular.woff2") format("woff2");
  font-weight: 400;
  font-style: normal;
  font-display: swap;
}

page {
  height: 100%;
  background-color: #f5f7f9;
  font-family: "Source Han Sans SC", "PingFang SC", "Microsoft YaHei", sans-serif;
}
/* #endif */
@import "uview-ui/index.scss";
@import "~@/static/scss/index.scss";
@import "~@/static/font-icons/iconfont.css";

</style>
