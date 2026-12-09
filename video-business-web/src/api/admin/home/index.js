import request from '@/utils/request'

/**
 * 各区域用户资源包信息统计
 * @returns {*}
 */
export function getRegionCount() {
  return request({
    url: '/admin/getRegionResourceCount',
    method: 'get',
  })
}

/**
 * 区县级各区域用户资源包信息统计
 * @param params
 * @returns {*}
 */
export function getCountryCount(params) {
  return request({
    url: '/admin/getCountryRegionResourceCount',
    method: 'get',
    params,
  })
}

/**
 * 今日告警数据
 * @returns {*}
 */
export function todayAlarmCount() {
  return request({
    url: '/admin/getAlarmCount',
    method: 'get',
  })
}

/**
 * 设备信息
 * @returns {*}
 */
export function deviceInfo() {
  return request({
    url: '/admin/getDeviceCount',
    method: 'get',
  })
}

/**
 * 用户资源包信息统计
 * @returns {*}
 */
export function resourceInfo() {
  return request({
    url: '/admin/getUserResourceCount',
    method: 'get',
  })
}

/**
 * 数据变换趋势
 * @returns {*}
 */
export function resourceTrend() {
  return request({
    url: '/admin/showWeekResourceCount',
    method: 'get',
  })
}
