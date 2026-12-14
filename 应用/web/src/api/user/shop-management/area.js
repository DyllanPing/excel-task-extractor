import request from "@/utils/request";

/**
 * 获取地区树列表
 * @returns {Promise} - 响应数据
 */
export function getAreaList() {
  return request({
    url: "/region/regionTree",
    method: "get",
  });
}
