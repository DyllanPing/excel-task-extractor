import request from "@/utils/request";

/**
 * 获取设备列表
 */
export function getVideoList() {
  return request({
    method: "post",
    url: "/video/list",
  });
}

/**
 * 获取封面
 * @param params 参数
 */
export function getSnap(params) {
  return request({
    method: "get",
    url: "/video/getSnap",
    params,
  });
}

/**
 * 点播
 * @param params 参数
 */
export function startPlay(params) {
  return request({
    method: "get",
    url: "/video/play/start",
    params,
  });
}

/**
 * 视频断流
 * @param params 参数
 */
export function stopPlay(params) {
  return request({
    method: "get",
    url: "/video/play/stop",
    params,
  });
}
/**
 * 云台控制
 * @param params 参数
 */
export function ptzControl(params) {
  return request({
    method: "get",
    url: `/video/control`,
    params,
  });
}

/**
 * 开始喊话
 * @param params 参数
 */
export function startBroadcast(params) {
  return request({
    method: "get",
    url: "/video/getAudioStream",
    params,
  });
}

/**
 * 结束喊话
 * @param params 参数
 */
export function stopBroadcast(params) {
  return request({
    method: "get",
    url: "/video/stopAudioStream",
    params,
  });
}

/**
 * 获取云存录像截图
 * @param params 参数
 */
export function getOssSnap(params) {
  return request({
    method: "get",
    url: "/video/getOssSnap",
    params,
  });
}

/**
 * 获取实时监控截图
 * @param params 参数
 */
export function getRealtimeSnap(params) {
  return request({
    method: "get",
    url: "/video/getTimeRealSnap",
    params,
  });
}

/**
 * 截取录像
 * @param params 参数
 */
export function getRestartRecord(params) {
  return request({
    method: "get",
    url: "/video/restartRecord",
    params,
  });
}

/**
 * 获取云存录像列表
 * @param data 参数
 */
export function getOssList(data) {
  return request({
    method: "post",
    url: "/video/getOssList",
    data,
  });
}

/**
 * 获取AI预警列表
 * @param params 参数
 */
export function getAlarmList(params) {
  return request({
    method: "get",
    url: "/alarm/pageEquipmentAi",
    params,
  });
}

/**
 * 查询告警时间轴标记
 * @param params 参数 equipmentId startTime endTime algorithmId(可选)
 */
export function getAlarmTimeline(params) {
  return request({
    method: "get",
    url: "/video/alarmTimeline",
    params,
  });
}

/**
 * 获取设备下的所有算法
 * @param params 参数
 */
export function getEquipmentAlgorithmList(params) {
  return request({
    method: "get",
    url: "/resource/listEquipmentAlgorithm",
    params,
  });
}

/**
 * 获取设备下的所有算法以及配置信息 旧
 * @param params 参数
 */
export function getAlgorithmListWithConfig(params) {
  return request({
    method: "get",
    url: "/video/getAlgorithmList",
    params,
  });
}
/**
 * 获取设备下的所有算法以及配置信息 新
 * @param params 参数
 */
export function getSelectableAlgorithmList(params) {
  return request({
    method: "get",
    url: "/video/getSelectableAlgorithmList",
    params,
  });
}

/**
 * 误报
 * @param id 预警id
 */
export function misreport(id) {
  return request({
    method: "post",
    url: `/alarm/misreport?aiAlarmInfoId=${id}`,
  });
}

/**
 * 获取算法配置详情
 * @param params 参数
 */
export function getAiConfigureDetail(params) {
  return request({
    method: "get",
    url: "/aiConfigure/detail",
    params,
  });
}

/**
 * ai配置
 * @param data 参数
 */
export function setAiConfigure(data) {
  return request({
    method: "post",
    url: "/aiConfigure/set",
    data,
  });
}

/**
 * 获取设备信息
 * @param params 参数
 */
export function getDeviceInfo(params) {
  return request({
    method: "get",
    url: "/video/getDeviceInfo",
    params,
  });
}

/**
 * 更改算法配置状态
 * @param params 参数
 */
export function changeConfigStatus(params) {
  return request({
    method: "get",
    url: "/aiConfigure/changeConfigStatus",
    params,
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
 * 平台推送取消推送（取消平台推送资源包下设备推送并释放资源）
 */
export function cancelDevicePush(params) {
  return request({
    url: `/resource/cancelDevicePush?resourceId=${params.resourceId}&equipmentId=${params.equipmentId}`,
    method: "post",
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
 * 获取回放列表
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
 * 获取可推送的资源列表
 * @param params 参数
 */
export function getAvailablePushResource(params) {
  return request({
    method: "get",
    url: "/resource/listAvailablePushResource",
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


/**
 * 更新提醒状态
 * @param params 参数
 */
export function getSceneRemain(params) {
  return request({
    method: "get",
    url: "/resource/sceneRemain",
    params,
  });
}



/**
 * 镜头翻转
 * @param params 参数 id-设备主键ID
 */
export function flipVideo(params) {
  return request({
    method: "get",
    url: "/video/flip",
    params,
  });
}

/** 音视频配置字典缓存（字段基本不变，进入配置页可复用） */
let avConfigDictCache = null;

/**
 * 摄像头音视频配置字典
 * 用于渲染下拉选项与数值范围
 */
export function getAvConfigDict() {
  if (avConfigDictCache) {
    return Promise.resolve({ code: 200, data: avConfigDictCache });
  }
  return request({
    method: "get",
    url: "/video/avConfigDict",
  }).then((res) => {
    if (res && res.data) {
      avConfigDictCache = res.data;
    }
    return res;
  });
}

/**
 * 摄像头音视频配置回显
 * @param params 定位参数：id 优先，或 deviceId+channelId，或 macAddress
 */
export function getAvConfig(params) {
  return request({
    method: "get",
    url: "/video/avConfig",
    params,
  });
}

/**
 * 保存摄像头音视频配置（全量提交，有变化时设备会重启）
 * @param data 定位参数 + 配置字段（空串/null 表示保持原值）
 */
export function saveAvConfig(data) {
  return request({
    method: "post",
    url: "/video/saveAvConfig",
    data,
  });
}

/**
 * 更新提醒状态
 * @param params 参数
 */
export function updateReminder(params) {
  return request({
    method: "get",
    url: "/video/updateReminder",
    params,
  });
}
