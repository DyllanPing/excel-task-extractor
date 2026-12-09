import { getToken } from "@/utils/token";

// 登录页面
const loginPage = "/pages/login/index";

// 页面白名单
const whiteList = [
  loginPage,
  "/pages/login/code/index",
  "/pages/login/captcha/index",
  "/pages/mine/index",
  "/pages/login/agreement/index",
  "/pages/login/privacy/index",
];

// 页面跳转验证拦截器
const list = ["navigateTo", "redirectTo", "reLaunch", "switchTab"];
list.forEach((item) => {
  uni.addInterceptor(item, {
    invoke(to) {
      if (getToken()) {
        if (to.url === loginPage) {
          uni.reLaunch({ url: "/" }).then();
        }
        return true;
      } else {
        const url = to.url.split("?")[0];
        if (whiteList.includes(url)) {
          return true;
        }
        uni.reLaunch({ url: loginPage }).then();
        return false;
      }
    },
    fail(err) {
      console.log(err);
    },
  });
});
