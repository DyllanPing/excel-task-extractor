import request from "@/utils/request";

/**
 * 获取人流统计
 * @param params
 * @returns {*}
 */
export function getOverlineStat(params) {
  return request({
    url: "/device/queryOverlineStat",
    method: "get",
    params: params,
  });
}

/**
 * 获取监控列表
 * @returns {*}
 */
export function getVideoList() {
  return request({
    url: "/video/list",
    method: "post",
  });
}
