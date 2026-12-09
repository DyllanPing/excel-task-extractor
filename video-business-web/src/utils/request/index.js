/**
 * 请求封装
 */
import axios from "axios";
import { Message } from "element-ui";
import { getToken, removeToken } from "@/utils/token";
import { rsa, md5 } from "@/utils/cryption";
import router from "@/router";
const baseURL = process.env.VUE_APP_BASE_API;
const service = axios.create({
  baseURL,
  timeout: 100000,
  headers: { "Content-Type": "application/json;charset=utf-8" },
});

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    if (getToken()) {
      const timestamp = new Date().getTime();
      config.headers["authToken"] = getToken();
      config.headers["sign"] = rsa.en(`${md5(getToken() + timestamp)};${timestamp}`);
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// 响应拦截器
service.interceptors.response.use(
  (res) => {
    // 二进制/文件流：不再按 JSON 解析，直接返回 blob
    if (res.config.responseType === "blob" && res.data instanceof Blob) {
      return res.data;
    }
    const { code, message } = res.data;
    // 404：接口地址不存在
    if (code === 404) {
      Message.error(res.data.msg);
      return Promise.reject(new Error("error"));
    }
    // 401：token过期（鉴权失败）
    else if (code === 401) {
      Message.error(message);
      removeToken();
      router.push("/login");
      return Promise.reject(code);
    }
    // 500：错误（别返回代码错误，后端返回什么信息【message】，前端就展示什么信息）
    else if (code === 500) {
      Message.error(message);
      return Promise.reject(code);
    }
    /// 200：返回数据
    else if (code === 200) {
      return res.data;
    }
    // 其他code，只在控制台报错，不提示
    else {
      return Promise.reject(code);
    }
  },
  (error) => {
    return Promise.reject(error);
  }
);

export default service;
