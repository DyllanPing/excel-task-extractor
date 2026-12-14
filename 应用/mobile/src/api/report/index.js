import request from "@/utils/request";

/**
 * 经营报表 - 门店总览
 * @param {Object} params
 * @param {String|Number} params.storeId 门店ID
 * @param {String} params.date 查询日期 yyyy-MM-dd
 */
export function getReportOverview(params) {
  return request({
    url: "/report/overview",
    method: "get",
    params,
  });
}

/**
 * 经营报表 - 周期报表（日/周/月/年）
 * @param {Object} params
 * @param {String|Number} params.storeId 门店ID
 * @param {String} params.period day / week / month / year
 * @param {String} params.date 查询日期 yyyy-MM-dd
 */
export function getReportPeriod(params) {
  return request({
    url: "/report/period",
    method: "get",
    params,
  });
}

/**
 * 经营报表 - 节假日
 * @param {Object} params
 * @param {String|Number} params.storeId 门店ID
 * @param {String|Number} params.year 年份
 * @param {String} params.view holiday / workday
 */
export function getReportHoliday(params) {
  return request({
    url: "/report/holiday",
    method: "get",
    params,
  });
}

/**
 * 经营报表 - 店铺对比
 * @param {Object} params
 * @param {String|Number} params.storeAId 门店A
 * @param {String|Number} params.storeBId 门店B
 * @param {String} params.startDate 开始日期
 * @param {String} params.endDate 结束日期
 */
export function getReportStoreCompare(params) {
  return request({
    url: "/report/store-compare",
    method: "get",
    params,
  });
}

/**
 * 经营报表 - 区域对比（本期占位）
 * @param {Object} params
 * @param {String|Number} params.storeId 门店ID
 * @param {String} params.date 查询日期 yyyy-MM-dd
 */
export function getReportAreaCompare(params) {
  return request({
    url: "/report/area-compare",
    method: "get",
    params,
  });
}
