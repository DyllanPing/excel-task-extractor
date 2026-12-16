import request from "@/utils/request";

/**
 * 账号密码登录
 * @param data
 * @returns {*}
 */
export function loginCaptcha(data) {
  return request({
    url: "/login/loginCaptcha",
    method: "post",
    data,
  });
}

/**
 * 手机验证码登录
 * @param data
 * @returns {*}
 */
export function loginPhone(data) {
  return request({
    url: "/login/loginPhone",
    method: "post",
    data,
  });
}

/**
 * 校验验证码
 * @param data
 * @returns {*}
 */
export function checkCode(data) {
  return request({
    url: "login/checkCode",
    method: "post",
    data,
  });
}

/**
 * 修改密码
 * @param data
 * @returns {*}
 */
export function updatePassword(data) {
  return request({
    url: "/login/updatePassword",
    method: "post",
    data,
  });
}

/**
 * 退出登录
 * @returns {*}
 */
export function logout() {
  return request({
    url: "/login/logout",
    method: "post",
  });
}

/**
 * 获取用户信息
 * @returns {*}
 */
export function getInfo() {
  return request({
    url: "/login/getInfo",
    method: "get",
  });
}

/**
 * 是否云网小微用户（展示用标识，提交时后端仍会二次校验）
 * data 为 true：名下有效资源包全部为云网小微类型，可展示修改手机号等入口
 */
export function isYunwangxiaowei() {
  return request({
    url: "/login/isYunwangxiaowei",
    method: "get",
  });
}

/**
 * 获取图形验证码
 * @returns {*}
 */
export function getCaptcha() {
  return request({
    url: "/login/captcha",
    method: "get",
  });
}

/**
 * 获取手机验证码，用来登录
 * @returns {*}
 */
export function getPhoneCode(phoneNumber) {
  return request({
    url: "/login/getLoginMessageCode",
    method: "get",
    params: {
      phoneNumber,
    },
  });
}

/**
 * 获取手机验证码，用来重置密码
 * @returns {*}
 */
export function getUpdatePhoneCode(phoneNumber) {
  return request({
    url: "/login/getUpdateMessageCode",
    method: "get",
    params: {
      phoneNumber,
    },
  });
}

/**
 * 获取修改手机号验证码（发送至新手机号）
 * @param {String} phoneNumber RSA 加密后的新手机号
 */
export function getUpdatePhoneMessageCode(phoneNumber) {
  return request({
    url: "/login/getUpdatePhoneMessageCode",
    method: "get",
    params: {
      phoneNumber,
    },
  });
}

/**
 * 修改手机号
 * @param {Object} data { newPhone, code }
 */
export function updatePhone(data) {
  return request({
    url: "/login/updatePhone",
    method: "post",
    data,
  });
}

/**
 * 获取最新版本信息
 * @returns {*}
 */
export function getNewVersion() {
  return request({
    url: "/login/getNewVersion",
    method: "get",
  });
}
