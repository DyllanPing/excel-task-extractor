import request from "@/utils/request";

/**
 * 获取可选摄像头列表
 * @returns {Promise} - 响应数据
 */
export function getAvailableDevices() {
  return request({
    url: "/store/availableDevices",
    method: "get",
  });
}
