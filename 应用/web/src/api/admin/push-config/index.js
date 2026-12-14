import request from "@/utils/request";

/**
 * @description: 保存推送配置账号
 * @param {*} data 账号信息
 * @return {*}
 */
export function savePushAccount(data) {
  return request({
    url: "/admin/savePushAccount",
    method: "post",
    data,
  });
}

/**
 * @description: 重置推送配置账号密码
 * @param {*} data { id }
 * @return {*}
 */
export function resetPushAccountPassword(data) {
  return request({
    url: "/admin/resetPushAccountPassword",
    method: "post",
    data,
  });
}

/**
 * @description: 获取 AI 预警列表
 * @param {*} params 查询参数
 * @return {*}
 */
export function getAiWarningList(params) {
  return request({
    url: "/admin/aiWarning/page",
    method: "get",
    params,
  });
}

/**
 * @description: 变更推送方式
 * @param {*} data { ids, pushMethod }
 * @return {*}
 */
export function changePushMethod(data) {
  return request({
    url: "/admin/aiWarning/changePushMethod",
    method: "post",
    data,
  });
}
