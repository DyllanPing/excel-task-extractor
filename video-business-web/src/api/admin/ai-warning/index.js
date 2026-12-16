import request from "@/utils/request";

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
 * @description: 批量删除 AI 预警
 * @param {*} data { ids }
 * @return {*}
 */
export function batchDeleteAiWarning(data) {
  return request({
    url: "/admin/aiWarning/batchDelete",
    method: "post",
    data,
  });
}

/**
 * @description: 批量同步市监局
 * @param {*} data { ids }
 * @return {*}
 */
export function syncAiWarningToMarket(data) {
  return request({
    url: "/admin/aiWarning/syncMarket",
    method: "post",
    data,
  });
}

/**
 * @description: 获取告警类型列表
 * @return {*}
 */
export function getAiWarningAlarmTypeList() {
  return request({
    url: "/admin/aiWarning/listAlarmType",
    method: "get",
  });
}

/**
 * @description: 导出 AI 预警列表
 * @param {*} data 查询参数（与列表筛选一致，不含分页）
 * @return {*}
 */
export function exportAiWarning(data) {
  return request({
    url: "/admin/aiWarning/export",
    method: "post",
    data,
    responseType: "blob",
  });
}
