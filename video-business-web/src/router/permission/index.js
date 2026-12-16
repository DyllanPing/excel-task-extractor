import router from "@/router";
// Progress 进度条
import NProgress from "nprogress";
// Progress 进度条样式
import "nprogress/nprogress.css";
// vuex
import store from "@/store";
// 获取token
import { getToken } from "@/utils/token";
// 白名单
const whiteList = ["/login", "/login/privacy", "/login/agreement", "/download", "/collection"];

router.beforeEach((to, from, next) => {
  NProgress.start();
  if (getToken()) {
    if (store.state.route.routes.length === 0) {
      store.dispatch("getUserInfo").then(() => {
        // 静默加载企业列表，用于刷新时展示"当前身份"及切换，不弹窗
        store.dispatch("fetchOwnerList", false);
        next({
          ...to,
        });
      });
    } else {
      next();
    }
  } else if (whiteList.indexOf(to.path) !== -1) {
    next();
  } else {
    next(`/login`);
  }
});

router.afterEach(() => {
  NProgress.done();
});
