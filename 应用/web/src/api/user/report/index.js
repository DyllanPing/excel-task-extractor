import request from "@/utils/request";

/**
 * 报表总览
 * @param {Object} params - { storeId, date }
 * @returns {Promise}
 */
export function getReportOverview(params) {
  return request({
    url: "/report/overview",
    method: "get",
    params,
  });
}

/**
 * 周期报表（日/周/月/年）
 * @param {Object} params - { storeId, period, date }
 * @param {string} params.period - day / week / month / year
 * @returns {Promise}
 */
export function getReportPeriod(params) {
  return request({
    url: "/report/period",
    method: "get",
    params,
  });
}

/**
 * 节假日报表
 * @param {Object} params - { storeId, year, view }
 * @param {string} params.view - holiday / workday
 * @returns {Promise}
 */
export function getReportHoliday(params) {
  return request({
    url: "/report/holiday",
    method: "get",
    params,
  });
}

/**
 * 店铺对比
 * @param {Object} params - { storeAId, storeBId, startDate, endDate }
 * @returns {Promise}
 */
export function getReportStoreCompare(params) {
  return request({
    url: "/report/store-compare",
    method: "get",
    params,
  });
}

/**
 * 区域对比（占位）
 * @param {Object} params - { storeId, date }
 * @returns {Promise}
 */
export function getReportAreaCompare(params) {
  return request({
    url: "/report/area-compare",
    method: "get",
    params,
  });
}
