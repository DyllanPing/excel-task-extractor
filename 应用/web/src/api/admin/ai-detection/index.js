import request from '@/utils/request'

/**
 * AI算法报表统计
 * @returns {*}
 */
export function getAiReportStatistic() {
  return request({
    url: '/aiReport/statistics',
    method: 'get',
  })
}

/**
 * 导出AI算法报表
 * @returns {*}
 */
export function exportAiReport(params) {
  return request({
    url: '/aiReport/exportDailyStat',
    method: 'get',
    params,
    responseType: 'blob',
  })
}

/**
 * 算法类型分布
 * @param {Object} params
 * @param {string} params.dimension 统计维度：day/week/month/year
 * @param {string} [params.regionId] 区域筛选
 * @returns {*}
 */
export function getAlgorithmTypeAnalysis(params) {
  return request({
    url: '/aiReport/algorithmDistribution',
    method: 'get',
    params,
  })
}

/**
 * 数据变化趋势
 * @param {Object} params
 * @param {string} params.dimension 统计维度：day/week/month/year
 * @param {string} [params.regionId] 区域筛选
 * @param {number} [params.algorithmId] 算法筛选
 * @returns {*}
 */
export function getAiDataChangeTrend(params) {
  return request({
    url: '/aiReport/trend',
    method: 'get',
    params,
  })
}

/**
 * 每日统计列表（分页）
 * @param {Object} params
 * @param {number} params.pageNum 页码
 * @param {number} params.pageSize 每页条数
 * @param {string} [params.dimension] 统计维度：day/week/month/year，与startDate+endDate互斥
 * @param {string} [params.regionId] 区域筛选
 * @param {number} [params.algorithmId] 算法筛选
 * @param {string} [params.startDate] 自定义开始日期 yyyy-MM-dd
 * @param {string} [params.endDate] 自定义结束日期 yyyy-MM-dd
 * @returns {*}
 */
export function getAlgorithmAlarmDetail(params) {
  return request({
    url: '/aiReport/dailyStatPage',
    method: 'get',
    params,
  })
}

/**
 * 设备报警排行 TOP10
 * @param {Object} params
 * @param {string} params.dimension 统计维度：day/week/month/year
 * @param {string} [params.regionId] 区域筛选
 * @returns {*}
 */
export function getDeviceAlarmRanking(params) {
  return request({
    url: '/aiReport/equipmentRanking',
    method: 'get',
    params,
  })
}
