import axios from "axios";
//创建axios实例
export function request(config) {
  const BASEURL = process.env.NODE_ENV === 'production' ? "" : "/devApi";
  //1,创建axios的实例
  const instance = axios.create({
    baseURL: BASEURL,
    timeout: 5000,
  });
  //2.axios拦截器拦截
  //2.1 request请求拦截
  instance.interceptors.request.use(
    (config) => {
      //请求前做点什么
      config.headers['Tokey'] = '936ff6efddaca1d1a980b5bdc0f10af4'
      config.headers['UserName'] = '4590@qq.com'
      return config;
    },
    (err) => {
      return Promise.reject(err);
    }
  );
  //2.2 request请求拦截
  instance.interceptors.response.use(
    (res) => {
      // 对响应数据做点什么
      return res;
    },
    (err) => {
      Promise.reject(err);
    }
  );
  //3.发送网络请求
  return instance(config);
}