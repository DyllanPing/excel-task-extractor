import request from "@/utils/request";

/**
 * 获取门店列表（分页）
 * @param {Object} params - 请求参数
 * @param {string} [params.keyword] - 门店名称模糊搜索
 * @returns {Promise} - 响应数据
 */
export function getStoreList(params) {
  return request({
    url: "/store/page",
    method: "get",
    params,
  });
}

/**
 * 获取门店列表（不分页，用于选择）
 * @param {Object} params - 请求参数
 * @param {string} [params.keyword] - 门店名称模糊搜索
 * @param {string} [params.city] - 城市
 * @param {string} [params.region] - 区域
 * @returns {Promise} - 响应数据
 */
export function getStoreSelectList(params) {
  return request({
    url: "/store/list",
    method: "get",
    params,
  });
}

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

/**
 * 新建门店
 * @param {Object} data - 门店数据
 * @param {string} [data.address] - 详细地址
 * @param {string} [data.city] - 城市
 * @param {number[]} [data.deviceIds] - 关联设备ID列表
 * @param {string} [data.district] - 区县
 * @param {string} data.name - 门店名称
 * @param {string} [data.province] - 省份
 * @param {string} [data.region] - 所属区域
 * @returns {Promise} - 响应数据
 */
export function saveStore(data) {
  return request({
    url: "/store/save",
    method: "post",
    data,
  });
}

/**
 * 更新门店
 * @param {Object} data - 门店数据
 * @param {string} data.id - 门店ID
 * @param {string} [data.address] - 详细地址
 * @param {string} [data.city] - 城市
 * @param {number[]} [data.deviceIds] - 关联设备ID列表
 * @param {string} [data.district] - 区县
 * @param {string} data.name - 门店名称
 * @param {string} [data.province] - 省份
 * @param {string} [data.region] - 所属区域
 * @returns {Promise} - 响应数据
 */
export function updateStore(data,storeId){
  return request({
    url: "/store/update",
    method: "post",
    params: { id: storeId },
    data,
  });
}

/**
 * 更新门店关联设备
 * @param {number} storeIdD
 * @param {string[]} deviceIds - 设备ID列表
 * @returns {Promise} - 响应数据
 */
export function updateStoreDevices(storeId, deviceIds) {
  return request({
    url: "/store/updateDevices",
    method: "post",
    params: { id: storeId },
    data: {deviceIds },
  });
}

/**
 * 获取门店详情
 * @param {number} id - 门店ID
 * @returns {Promise} - 响应数据
 */
export function getStoreDetail(id) {
  return request({
    url: "/store/detail",
    method: "get",
    params: { id },
  });
}

export function unbindDevice(storeId, deviceId) {
  return request({
    url: "/store/unbindDevice",
    method: "delete",
    params: { storeId, deviceId },
  });
}

export function deleteStore(id) {
  return request({
    url: "/store/delete",
    method: "delete",
    params: { id },
  });
}




