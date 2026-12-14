import request from "@/utils/request";
import CryptoJS from "crypto-js";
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
/**
 * 实况播放
 * @param id
 */
export function startFactPlay(id) {
  return request({
    url: "/video/play/start",
    method: "post",
    params: { id },
  });
}
/**
 * 获取回放列表
 * @param data
 */
export function getPlayBackList(data) {
  return request({
    url: "/video/getOssList",
    method: "post",
    data,
  });
}
/**
 * 云台控制
 * @param params
 * @return {*}
 */
export function getCloudControl(params) {
  return request({
    url: "/video/control",
    method: "get",
    params,
  });
}
// 同一设备详情在请求未结束时复用，避免页面初始化时连续打同一个接口
const deviceInfoPending = new Map();

/**
 * 获取设备信息
 * @param videoId
 * @return {*}
 */
export function getDeviceInfo(videoId) {
  const key = videoId == null || videoId === "" ? "" : String(videoId);
  if (key && deviceInfoPending.has(key)) {
    return deviceInfoPending.get(key);
  }
  const pending = request({
    url: "/video/getDeviceInfo",
    method: "get",
    params: { videoId },
  }).finally(() => {
    if (key) {
      deviceInfoPending.delete(key);
    }
  });
  if (key) {
    deviceInfoPending.set(key, pending);
  }
  return pending;
}
/**
 * 更新设备名称
 * @param params
 * @return {*}
 */
export function updateDeviceName(params) {
  if (params && params.videoId != null) {
    deviceInfoPending.delete(String(params.videoId));
  }
  return request({
    url: "/video/updateDeviceName",
    method: "get",
    params,
  });
}
/**
 * 开启设备分享并取得凭证。已开启时复用当前凭证，二维码由前端生成，播放页在 H5。
 * @param {string} equipmentId 设备主键，保持字符串
 */
export function generateDeviceShare(equipmentId) {
  return request({
    url: "/video/generateQRCode",
    method: "POST",
    data: { equipmentId: String(equipmentId) },
  });
}

/**
 * 读取已开启分享的凭证，不会隐式开启分享。
 * @param {string} equipmentId
 */
export function readDeviceShareQr(equipmentId) {
  return request({
    url: "/video/deviceQRCode",
    method: "get",
    params: { equipmentId: String(equipmentId) },
  });
}
/**
 * 撤销指定设备分享。仅能由用户明确点击触发。
 * @param {string} equipmentId
 */
export function cancelDeviceShare(equipmentId) {
  return request({
    url: "/video/cancelQRCode/" + encodeURIComponent(String(equipmentId)),
    method: "get",
  });
}
/**
 * 开始喊话
 * @param params
 * @return {*}
 */
export function startBroadcast(params) {
  return request({
    url: "/video/getAudioStream",
    method: "get",
    params,
  });
}
/**
 * 停止喊话
 * @param id
 * @return {*}
 */
export function stopBroadcast(id) {
  return request({
    url: "/video/stopAudioStream",
    method: "get",
    params: { id },
  });
}
/**
 * 云存录像链接解密
 * @param data
 * @param key
 * @return {string}
 */
export function decryptRecordUrl(data, key = "h3SjMV8v*Yp8TM5L") {
  // 解密
  const decrypted = CryptoJS.AES.decrypt(data, CryptoJS.enc.Utf8.parse(key), {
    mode: CryptoJS.mode.ECB,
    padding: CryptoJS.pad.Pkcs7,
  });
  return CryptoJS.enc.Utf8.stringify(decrypted).toString();
}

/**
 * 获取设备树
 */
export function getDeviceTree() {
  return request({
    url: "/groupInfo/tree",
    method: "get",
  });
}

/**
 * 获取用户设备扁平列表
 */
export function getDeviceList() {
  return request({
    url: "/groupInfo/deviceList",
    method: "get",
  });
}
/**
 * 绑定设备
 * @param data
 */
export function postSyncBind(data, resourceId) {
  return request({
    url: `/video/sync/bind?resourceId=${resourceId}`,
    method: "post",
    data,
  });
}
/**
 * 解绑设备
 * @param data
 */
export function postSyncUnbind(data, resourceId) {
  return request({
    url: `/video/sync/unbind?resourceId=${resourceId}`,
    method: "post",
    data,
  });
}

// resourceId
/**
 * 通过资源 id 获取已绑定资源包
 * @param params
 */
export function getResourceById(params) {
  return request({
    url: "/resource/getById",
    method: "get",
    params
  });
}

/**
 * 获取轮询列表
 */
export function getPollingList() {
  return request({
    url: "/groupInfo/pollingList",
    method: "get",
  });
}

/**
 * 保存轮询列表
 * @param data
 */
export function postSavePollingList(data) {
  return request({
    url: "/groupInfo/savePollingList",
    method: "post",
    data,
  });
}

/**
 * 获取屏幕布局配置
 */
export function getScreenConfig() {
  return request({
    url: "/video/screenConfig",
    method: "get",
  });
}

/**
 * 保存屏幕布局配置
 * @param data
 * @param {Number} data.videoGridCount 视频个数: 1/4/9/16
 * @param {Number} data.pollingEnabled 是否轮询: 0-否, 1-是
 */
export function postSaveScreenConfig(data) {
  return request({
    url: "/video/saveScreenConfig",
    method: "post",
    data,
  });
}

/**
 * 获取回放列表
 * @param data
 */
export function getLocalRecord(deviceId,channelId, params) {
  return request({
    url: `/video/getRecord/${deviceId}/${channelId}/`,
    method: "get",
    params,
  });
}
/**
 * 获取回放
 * @param data
 */
export function getLocalPlayback(deviceId,channelId, params) {
  return request({
    url: `/video/playback/${deviceId}/${channelId}/`,
    method: "get",
    params,
  });
}

/**
 * 回放视频进度控制
 * @param streamId 流id
 * @param seekTime 时长
 */
export function setSeek(streamId, seekTime) {
  return request({
    method: "get",
    url: `/video/seek/${streamId}/${seekTime}`,
  });
}

// 获取监控环节列表
export function getMonitorLinkList(data) {
  return request({
    method: "get",
    url: "/regulatoryPlatform/monitoring-tree",
    params: data,
  });
}

// 校验生产经营许可证号  ?licNo=
export function getValidateBusinessLicense(data) {
  return request({
    url: "/regulatoryPlatform/validLicNo",
    method: "get",
    params: data,
  });
}

/**
 * 推送市监局设备数据
 * @param data
 */
export function postPushDeviceDataBatch(data) {
  return request({
    url: "/regulatoryPlatform/pushDeviceDataBatch",
    method: "post",
    data,
  });
}

/**
 * 市监局推送设备详情（回显）
 * @param {Object} params equipmentId
 */
export function getPushDeviceDetail(params) {
  return request({
    url: "/regulatoryPlatform/pushDeviceDetail",
    method: "get",
    params,
  });
}

/**
 * 获取推送市  资源包数据列表
 * @param params
 */
export function listAvailablePushResource(params) {
  return request({
    url: "/resource/listAvailablePushResource",
    method: "get",
    params,
  });
}

/**
 * 淘宝闪购：门店入驻 / 资质校验（与设备信息同步前调用）
 * @param {Object} params
 * @param {String} params.licenseNo 社会信用代码
 */
export function getValidateShopVideoStatus(params) {
  return request({
    url: "/api/eleme/validateShopVideoStatus",
    method: "get",
    params,
  });
}

/**
 * 淘宝闪购：推送与取消推送
 * @param {Object} data
 * 
 * //  推送与提交的data 结构  operateType 为1 推送 3取消
// {eleme/validateShopVideoStatus
//   "licenseNo": "123456789123456789",
//   "supplyId": "119",
//   "operateType": "1",
//   "shopId": "123",
//   "resourceId":"2030909513933918210",
//   "equipmentCameraId":"1932334813948092418",
//   "subType":"0"
// }
 * 
 */
export function postSyncShopVideoDevices(data) {
  return request({
    url: "/api/eleme/syncShopVideoDevices",
    method: "post",
    data,
  });
}

/**
 * 淘宝闪购：设备详情
 * @param {Object} data 
 * @param {String} params.equipmentId 设备id
 */
export function getElemePushDetail(params) {
  return request({
    url: "/api/eleme/elemePushDetail",
    method: "get",
    params,
  });
}
