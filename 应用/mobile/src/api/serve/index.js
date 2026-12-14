import request from "@/utils/request";

/**
 * @author likj36
 * @time 2024/8/30
 * @description 获取服务列表
 */
export function getServeList() {
  return request({
    url: "/resource/queryService",
    method: "get",
  });
}
