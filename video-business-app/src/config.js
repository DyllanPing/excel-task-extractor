// 应用全局配置
// H5 本地联调：开发环境走本地代理，避免影响 APP 打包环境
const isH5Dev =
  process.env.NODE_ENV === "development" && process.env.UNI_PLATFORM === "h5";

module.exports = {
  // 应用名称
  title: "AI商企视界",
  // 应用版本号
  versionName: "1.9.2",

  // 应用版本Code-应用与IOS
  versionCode: "1",
  /**
   * 测试环境
   */
  // 后台地址
  // baseUrl: "http://116.162.100.247:8091/dev_api/",
  baseUrl: isH5Dev ? "http://127.0.0.1:9900" : "http://116.162.243.206:31671/aisight/dev_api/",
  // 设备分享页，查询参数 equipmentId、token 由页面拼接
  publicPlayUrl: "http://116.162.100.247:8091/h5/#/pages/public-play/index",
  // baseUrl: "http://10.47.93.24:9900",
  // 用户协议
  //agreementUrl: "http://116.162.100.247:8091/#/login/agreement",
  // 隐私政策
  //privacyUrl: "http://116.162.100.247:8091/#/login/privacy",
  /**
   * 正式环境
   */
  // 后台地址
  // baseUrl: "https://aisight.5gweilaixilie.cn/dev_api/",
  // 设备分享页，查询参数 equipmentId、token 由页面拼接
  // publicPlayUrl: "https://aisight.5gweilaixilie.cn/h5/#/pages/public-play/index",
  // 用户协议
  agreementUrl: "https://aisight.5gweilaixilie.cn/#/login/agreement",
  // 隐私政策
  privacyUrl: "https://aisight.5gweilaixilie.cn/#/login/privacy",
};
