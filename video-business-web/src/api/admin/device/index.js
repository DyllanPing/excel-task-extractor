/*
 * @Author: yangyanjun
 * @Date: 2024-08-23 14:43:27
 * @LastEditors: yangyanjun
 * @LastEditTime: 2024-09-05 10:48:56
 * @FilePath: \video-business-web\src\api\admin\device\index.js
 * @Description: 视频设备相关接口
 */
import request from "@/utils/request";

/**
 * @description: 获取区域树
 * @return {*}
 */
export function getRegionTree() {
  return request({
    url: "/region/regionTree",
    method: "get",
  });
}

/**
 * @description: 根据区域id获取用户列表
 * @param {*} params regionId
 * @return {*}
 */
export function getUserByRegionId(params) {
  return request({
    url: "/admin/getUserByRegion",
    method: "get",
    params,
  });
}

/**
 * @description: 视频设备列表查询
 * @param {*} data 查询参数
 * @return {*}
 */
export function getDeviceListAPI(data) {
  return request({
    url: "/admin/pageDevice",
    method: "post",
    data,
  });
}

/**
 * 导出车牌库数据
 * @param params 参数
 */
export function exportDevice(data) {
  return request({
    method: "post",
    url: "/admin/exportDevice",
    data,
    responseType: "blob",
  });
}

/**
 * 设置摄像头音频开关。deviceId 与 channelId 按下标一一对应，以重复 query 参数传递。
 * @param {{ deviceId: string[], channelId: string[], isOpen: boolean }} params
 */
export function updateAudio(params) {
  return request({
    url: "/video/updateAudio",
    method: "get",
    params,
    paramsSerializer(query) {
      const search = new URLSearchParams();
      const deviceIds = Array.isArray(query.deviceId) ? query.deviceId : [];
      const channelIds = Array.isArray(query.channelId) ? query.channelId : [];
      deviceIds.forEach((id) => search.append("deviceId", id));
      channelIds.forEach((id) => search.append("channelId", id));
      search.append("isOpen", query.isOpen ? "true" : "false");
      return search.toString();
    },
  });
}