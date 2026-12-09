import request from "@/utils/request";

/**
 * 获取区域列表
 * @returns {*}
 */
export function getAreaList() {
  return request({
    url: "/region/regionTree",
    method: "get",
  });
}
/**
 * 获取资源包列表
 * @param params 参数
 */
export function getResPackageList(params) {
  return request({
    url: "/resource/getFreeResource",
    method: "get",
    params,
  });
}
/**
 * 添加设备
 * @param data
 * @returns {*}
 */
export function addDevice(data) {
  return request({
    url: "/video/addDevice",
    method: "post",
    data,
  });
}
/**
 * 检测设备是否已注册
 * @param macAddress
 * @returns {*}
 */
export function checkDevice(macAddress) {
  return request({
    url: "/video/macAddressCheck",
    method: "get",
    params: {
      macAddress,
    },
  });
}

/**
 * 生成设备编号
 * @param data 参数
 */
export function generateDeviceId(data) {
  return request({
    method: "post",
    url: "/video/generateDeviceId",
    data,
  });
}

/**
 * 手动添加设备
 * @param data 参数
 */
export function addDeviceManual(data) {
  return request({
    url: "/video/addDeviceManual",
    method: "post",
    data,
  });
}

/**
 * 生成通道编号
 * @param data 参数
 */
export function generateChannelId(data) {
  return request({
    method: "get",
    url: "/video/generateChannelId",
    params: data,
  });
}

/**
 * 编辑设备配置
 * @param data 参数
 */
export function updateDevice(data) {
  return request({
    url: "/video/updateDevice",
    method: "post",
    data,
  });
}

/**
 * 查看设备配置详情
 * @param params 参数
 */
export function getDeviceDetail(params) {
  return request({
    url: "/video/detail",
    method: "get",
    params,
  });
}

/**
 * 获取NVR设备编号列表
 * @returns {*}
 */
export function getNvrDeviceIds() {
  return request({
    url: "/video/nvrDeviceIds",
    method: "get",
  });
}


export function getRegionId() {
  return request({
    url: "/user/getRegionId",
    method: "get",
  });
}