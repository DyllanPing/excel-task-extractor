/**
 * @author likj36
 * @time 2024/8/27
 * @description 系统参数
 */
import { title, versionCode, versionName } from "@/config";
import { getNewVersion } from "@/api/login";
import { toast } from "@/plugins/message";

const system = {
  state: {
    // 屏幕高度
    screenHeight: 0,
    // 屏幕宽度
    screenWidth: 0,
    // 屏幕底部安全区域
    safeAreaInsetsBottom: 0,
    // 手机状态栏的高度
    statusBarHeight: 0,
    // 状态栏高度
    navBarHeight: uni.upx2px(96),
    // css可以使用--window-bottom 在H5中表示TabBar的高度+安全区域的高度，在APP与小程序值为0
    // https://uniapp.dcloud.net.cn/tutorial/syntax-css.html#css-%E5%8F%98%E9%87%8F
    // tabBar高度
    tabBarHeight: 50,
    // 系统名称
    systemName: title,
    // 平台: platform -- web ios android
    platform: "",
    // 版本信息
    versionName: "",
    // 版本code
    versionCode: "",
    // 下载进度
    downloadPercent: "",
    // 是否需要更新
    isUpdate: false,
    // 线上的信息
    versionInfo: {
      // 版本名称
      version: "",
      // 下载链接
      appUrl: "",
    },
  },
  mutations: {
    SET_SCREEN_HEIGHT(state, height) {
      state.screenHeight = height;
    },
    SET_SCREEN_WIDTH(state, width) {
      state.screenWidth = width;
    },
    SET_SAFE_AREA_INSETS_BOTTOM(state, bottom) {
      state.safeAreaInsetsBottom = bottom;
    },
    SET_STATUS_BAR_HEIGHT(state, height) {
      state.statusBarHeight = height;
    },
    SET_PLATFORM: (state, platform) => {
      state.platform = platform;
    },
    SET_VERSION_NAME: (state, versionName) => {
      state.versionName = versionName;
    },
    SET_VERSION_CODE: (state, versionCode) => {
      state.versionCode = versionCode;
    },
    SET_DOWNLOAD_PERCENT: (state, percent) => {
      state.downloadPercent = percent;
    },
    SET_IS_UPDATE: (state, isUpdate) => {
      state.isUpdate = isUpdate;
    },
    SET_VERSION_INFO: (state, versionInfo) => {
      state.versionInfo = versionInfo;
    },
  },
  actions: {
    /**
     * 下载更新
     * @param commit
     * @param state
     * @returns {Promise<unknown>}
     */
    download({ commit, state }) {
      return new Promise((res, rej) => {
        // 清空下载进度
        commit("SET_DOWNLOAD_PERCENT", "");
        const downloadTask = uni.downloadFile({
          //下载地址接口返回
          url: state.versionInfo.appUrl,
          success: (data) => {
            if (data.statusCode === 200) {
              // 下载完成等 100ms 再进行相关操作
              setTimeout(() => {
                // #ifdef APP-PLUS
                plus.runtime.install(
                  data.tempFilePath,
                  {
                    force: true,
                  },
                  () => {
                    plus.runtime.restart();
                  },
                  (err) => {
                    console.info("success中的下载失败", err);
                    rej(err);
                    toast("失败请重新下载");
                  }
                );
                // #endif
                // #ifdef H5
                uni.openDocument({
                  filePath: data.tempFilePath,
                  success: () => {
                    console.info("打开apk成功");
                  },
                });
                // #endif
                res();
              }, 100);
            } else toast("更新失败");
          },
          fail: (err) => {
            console.info("downloadFile中的下载失败", err);
            rej(err);
            toast("失败请重新下载");
          },
        });
        // 监听下载进度变化
        downloadTask.onProgressUpdate((res) => {
          commit("SET_DOWNLOAD_PERCENT", res.progress + "%");
        });
      });
    },
    /**
     * 验证码登录
     * @param dispatch
     * @param data
     * @returns {Promise<unknown>}
     * @constructor
     */
    getSystemInfo({ commit, dispatch }, data) {
      return new Promise((resolve, reject) => {
        uni.getSystemInfo({
          success: (info) => {
            const {
              screenHeight,
              screenWidth,
              safeAreaInsets: { bottom },
              statusBarHeight,
              platform,
              // app端需要取应用资源（wgt）的版本名称。取appVersion只是取基座的版本名称。
              appWgtVersion,
              appVersionCode,
            } = info;
            let curPlatform, curVersionName, curVersionCode;
            // #ifdef APP-PLUS
            curPlatform = platform;
            curVersionName = appWgtVersion;
            curVersionCode = appVersionCode;
            // #endif
            // #ifdef H5
            curPlatform = "web";
            curVersionName = versionName;
            curVersionCode = versionCode;
            // #endif
            commit("SET_SCREEN_HEIGHT", screenHeight);
            commit("SET_SCREEN_WIDTH", screenWidth);
            commit("SET_SAFE_AREA_INSETS_BOTTOM", bottom);
            commit("SET_STATUS_BAR_HEIGHT", statusBarHeight);
            commit("SET_PLATFORM", curPlatform);
            commit("SET_VERSION_NAME", curVersionName);
            commit("SET_VERSION_CODE", curVersionCode);
            dispatch("getNewVersion");
            resolve(info);
          },
          fail: (error) => {
            reject(error);
          },
        });
      });
    },
    /**
     * 获取最新版本信息
     */
    getNewVersion({ commit, state }) {
      getNewVersion().then((res) => {
        const { version, appUrl } = res.data;
        // 如果是非苹果端
        if (state.platform !== "ios") {
          // 如果版本不一致则提示更新
          console.log("version "  , version);
          console.log("state.versionName "  , state.versionName);
          commit("SET_IS_UPDATE", version !== state.versionName);
          commit("SET_VERSION_INFO", {
            version,
            appUrl,
          });
        }
      });
    },
  },
};

export default system;
