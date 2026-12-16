import request from "@/utils/request";

/**
 * @author likj36
 * @time 2024/9/3
 * @description 获取某设备已配置的资源包
 */
export function getEquipmentConfigured(equipmentId) {
  return request({
    url: "/resource/getEquipmentConfigured",
    method: "get",
    params: {
      equipmentId,
    },
  });
}
