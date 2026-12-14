import request from "@/utils/request";

/**
 * 获取资源包列表
 * @param {*} params 参数
 * @return {*}
 */
export function getResourceList(params) {
  return request({
    url: "/resource/page",
    method: "get",
    params,
  });
}

/**
 * 获取设备列表
 */
export function getDeviceList() {
  return request({
    url: "/video/list",
    method: "post",
  });
}

/**
 * 绑定云存资源包或者解绑资源包(解绑的时候包括云存和场景包)
 */
export function bindResource(params) {
  return request({
    url: "/video/bindResource",
    method: "get",
    params,
  });
}

/**
 * 获取设备下所有算法及其算法配置状态
 */
export function getAllAiByDevice(params) {
  return request({
    url: "/video/getAlgorithmList",
    method: "get",
    params,
  });
}

/**
 * 开启或关闭设备算法配置
 */
export function changeAiConfigStatus(params) {
  return request({
    url: "/aiConfigure/changeConfigStatus",
    method: "get",
    params,
  });
}

/**
 * 获取某资源包下的所有算法
 */
export function getAllAiByResource(params) {
  return request({
    url: "/resource/listResourceAlgorithm",
    method: "get",
    params,
  });
}

/**
 * 获取某资源包下的所有算法
 */
export function getResourceAlgorithmList(params) {
  return request({
    url: "/video/getResourceAlgorithmList",
    method: "get",
    params,
  });
}

/**
 * 提交Ai配置
 */
export function setAiConfig(data) {
  return request({
    url: "/aiConfigure/set",
    method: "post",
    data,
  });
}

/**
 * 获取某算法的Ai配置信息
 */
export function getAiConfigInfo(params) {
  return request({
    url: "/aiConfigure/detail",
    method: "get",
    params,
  });
}

/**
 * 获取某资源包下的所有设备
 */
export function getResourceDeviceList(params) {
  return request({
    url: "/resource/listResourceDevice",
    method: "get",
    params,
  });
}

/**
 * 获取获取可绑定设备列表
 */
export function listBindableDevices(params) {
  return request({
    url: "/resource/listBindableDevices",
    method: "get",
    params,
  });
}

/**
 * 云存储取消绑定
 */
export function unbindDevices(data) {
  return request({
    url: "/resource/unbindDevices",
    method: "post",
    data,
  });
}

/**
 * 云存储绑定设备
 */
export function bindDevices(data) {
  return request({
    url: "/resource/bindDevices",
    method: "post",
    data,
  });
}

/**
 * AI算法删除配置（删除 AI 资源包下设备全部 AI 配置并释放资源）
 */
export function removeAiDeviceConfig(params) {
  return request({
    url: "/resource/removeAiDeviceConfig",
    method: "post",
    params,
  });
}

/**
 * 平台推送取消推送（取消平台推送资源包下设备推送并释放资源）
 */
export function cancelDevicePush(params) {
  return request({
    url: "/resource/cancelDevicePush",
    method: "post",
    params,
  });
}