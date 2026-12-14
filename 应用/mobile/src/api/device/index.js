/**
 * @author likj36
 * @time 2024/8/30
 * @description 设备摄像头列表
 */
import request from "@/utils/request";

/**
 * 设备摄像头列表
 * @returns {*}
 */
export function getVideoList() {
  return request({
    url: "/video/list",
    method: "post",
  });
}

/**
 * 删除设备摄像头
 * @param videoId 设备id
 * @returns {*}
 */
export function deleteDevice(videoId) {
  return request({
    url: "/video/deleteDevice",
    method: "get",
    params: {
      videoId,
    },
  });
}

/**
 * 修改设备名称
 * @param videoId 设备id
 * @param name 设备名称
 * @returns {*}
 */
export function updateDeviceName(videoId, name) {
  return request({
    url: "/video/updateDeviceName",
    method: "get",
    params: {
      videoId,
      name,
    },
  });
}

/**
 * 更改wifi
 * @param params 参数
 */
export function getUpdateWifi(params) {
  return request({
    method: "get",
    url: "/video/updateWifi",
    params,
  });
}

/**
 * 刷新设备状态
 * @param params 参数
 */
export function refreshDeviceStatus(id) {
  return request({
    url: "/video/syncStatus",
    method: "get",
    params: {
      id,
    },
  });
}

/**
 * 获取设备信息
 * @param params 参数
 */
export function getDeviceInfo(videoId) {
  return request({
    method: "get",
    url: "/video/getDeviceInfo",
    params: {
      videoId,
    },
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
 * 开启设备分享，只返回生成二维码所需信息
 * @param {string} equipmentId 设备主键，保持字符串
 * @returns data: { equipmentId, token }
 */
export function generateDeviceShare(equipmentId) {
  return request({
    url: "/video/generateQRCode",
    method: "post",
    data: {
      equipmentId,
    },
  });
}

/**
 * 撤销指定设备分享
 * @param {string} equipmentId 设备主键，保持字符串
 */
export function cancelDeviceShare(equipmentId) {
  return request({
    url: "/video/cancelQRCode/" + encodeURIComponent(equipmentId),
    method: "get",
  });
}

/**
 * 按字符串内容生成二维码图片
 * @param {Object} params
 * @param {string} params.data 要写入二维码的内容
 */
export function getGenerateQR(params) {
  return request({
    url: "/video/generateQR",
    method: "get",
    params,
  });
}