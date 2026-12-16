import request from "@/utils/request";

/**
 * 获取人流统计
 * @param params
 */
export function getOverlineStat(params) {
  return request({
    url: "/device/queryOverlineStat",
    method: "get",
    params: params,
  });
}
