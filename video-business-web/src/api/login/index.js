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
 * 获取身份下的企业列表（多企业选择）
 * @returns {*}
 */
export function getOwnerList() {
  return request({
    url: "/identity/ownerList",
    method: "get",
  });
}

/**
 * 切换身份/企业
 * @param data
 * @returns {*}
 */
export function switchIdentity(data) {
  return request({
    url: "/identity/switch",
    method: "post",
    data,
  });
}
