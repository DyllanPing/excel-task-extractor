import config from "@/config";
import { getToken, removeToken } from "@/utils/token";
import { toast, showConfirm } from "@/plugins/message";
import store from "@/store";
import tab from "@/plugins/tab";
import { md5, rsa } from "@/utils/cryption";
// 默认超时时间
const timeout = 60000;
// 默认请求地址
const baseUrl = config.baseUrl;

/**
 * 登录过期，重新登录
 */
const showModal = () => {
  showConfirm("登录状态已过期，您可以继续留在该页面，或者重新登录?").then((res) => {
    if (res.confirm) {
      store.dispatch("logout").then(() => {
        tab.reLaunch("/pages/login/index");
      });
    }
  });
};

/**
 * 处理响应
 * @param reject
 * @param resolve
 * @param res 响应数据
 */
function handleResponse(reject, resolve, res) {
  const { code, message } = res;
  // 404：接口地址不存在
  if (code === 404) {
    // 提示
    reject(code);
  }
  // 401：token过期（鉴权失败）
  else if (code === 401) {
    showModal();
    removeToken();
    reject(code);
  }
  // 500：错误（别返回代码错误，后端返回什么信息【message】，前端就展示什么信息）
  else if (code === 500) {
    toast(message);
    reject(res);
  }
  // 200：返回数据
  else if (code === 200) {
    resolve(res);
  }
  // 其他code，只在控制台报错，不提示
  else {
    reject(code);
  }
}

/**
 * 请求拦截器
 * @param config 请求配置
 * @returns {Promise<unknown>}
 */
export default (config) => {
  // token默认为 true（需要设置token）
  const isToken = config?.headers?.isToken ?? true;
  config.header = config.header || {};
  // 如果存在token，并且需要设置token的，则设置到请求头中
  if (getToken() && isToken) {
    const timestamp = new Date().getTime();
    config.header["authToken"] = getToken();
    config.header["sign"] = rsa.en(`${md5(getToken() + timestamp)};${timestamp}`);
  }
  return new Promise((resolve, reject) => {
    uni.request({
      method: config.method || "get",
      timeout: config.timeout || timeout,
      url: config.baseUrl || baseUrl + config.url,
      data: config.data || config.params,
      header: config.header,
      dataType: "json",
      sslVerify: false,
      success: (res) => {
        handleResponse(reject, resolve, res.data);
      },
      fail: (err) => {
        return Promise.reject(err);
      },
    });
  });
};

/**
 * 上传文件
 * @param options
 * @returns {Promise<unknown>}
 */
export const upload = (options) => {
  const timestamp = new Date().getTime();
  return new Promise((resolve, reject) => {
    // 获取图片路径
    uni.uploadFile({
      url: config.baseUrl + options.url,
      filePath: options.filePath,
      name: options.name || "file",
      header: {
        authToken: getToken(),
        sign: rsa.en(`${md5(getToken() + timestamp)};${timestamp}`),
      },
      success: (res) => {
        let response = {};
        try {
          response = typeof res.data === "string" ? JSON.parse(res.data) : res.data;
        } catch (e) {
          reject(e);
          return;
        }
        if (res.statusCode === 200) {
          handleResponse(reject, resolve, response);
        } else {
          reject(res.statusCode);
        }
      },
      fail: (err) => {
        reject(err);
      },
    });
  });
};
