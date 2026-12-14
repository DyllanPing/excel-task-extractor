import request from "@/utils/request";

/**
 * 获取告警类型
 * @param {*} params 请求参数
 */
export function getAlarmType(params) {
  return request({
    url: "/misreport/listAlgorithm",
    method: "get",
    params,
  });
}

/**
 * 获取组织数据
 */
export function getRegionList() {
  return request({
    url: "/region/regionTree",
    method: "get",
  });
}
/**
 * 获取误报数据
 * @param {*} data 请求参数
 */
export function getFalseList(params,data) {
  return request({
    url: "/misreport/page",
    method: "post",
    params,
    data
  });
}

/**
 * 修改误报数据
 * @param {*} params 请求参数
 */
export function updateFalseList(params) {
  return request({
    url: "/misreport/update",
    method: "get",
    params
  });
}