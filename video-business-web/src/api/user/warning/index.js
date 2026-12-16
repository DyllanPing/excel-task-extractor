import request from "@/utils/request";

/**
 * 获取告警列表
 * @param params
 * @returns {*}
 */
export function getWarnList(params) {
  return request({
    url: "/alarm/page",
    method: "get",
    params: params,
  });
}

/**
 * 获取告警类型列表
 * @returns {*}
 */
export function getWarnTypeList() {
  return request({
    url: "/resource/listUserAlgorithm",
    method: "get",
  });
}

/**
 * 告警误报
 * @param data
 * @returns {*}
 */
export function misReport(data) {
  return request({
    url: "/alarm/misreport",
    method: "post",
    params: data,
  });
}
