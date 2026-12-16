import config from "@/config";
import request from "@/utils/request";
import { getToken } from "@/utils/token";
import { md5, rsa } from "@/utils/cryption";

/**
 * 获取报警汇总统计（今日/本周/本月/本年）
 * @param params 筛选参数
 */
export function getAlarmSummary(params) {
  return request({
    method: "get",
    url: "/alarm/summaryStatistics",
    params,
  });
}

/**
 * 获取报警趋势数据
 * @param params.dimension 时间维度 day|week|month|quarter|year
 */
export function getAlarmTrend(params) {
  return request({
    method: "get",
    url: "/alarm/trend",
    params,
  });
}

/**
 * 获取报警明细列表
 * @param params 参数
 */
export function getAlarmDetailList(params) {
  return request({
    method: "get",
    url: "/alarm/detailPage",
    params,
  });
}

/**
 * 获取 AI 算法报表
 * @param params 参数
 */
export function getAiAlgorithmReport(params) {
  return request({
    method: "get",
    url: "/alarm/algorithmReport",
    params,
  });
}

/**
 * 获取告警列表
 * @param params
 * @returns {*}
 */
export function getWarnList(params) {
  return request({
    url: "/alarm/page",
    method: "get",
    params: params,
  });
}

/**
 * 获取告警类型列表
 * @returns {*}
 */
export function getWarnTypeList() {
  return request({
    url: "/resource/listUserAlgorithm",
    method: "get",
  });
}

/**
 * 告警误报
 * @param {number} aiAlarmInfoId 告警信息主键 id
 * @returns {*}
 */
export function misReport(aiAlarmInfoId) {
  return request({
    method: "post",
    url: `/alarm/misreport?aiAlarmInfoId=${aiAlarmInfoId}`,
  });
}

function buildQueryString(params = {}) {
  return Object.keys(params)
    .filter((key) => params[key] !== "" && params[key] !== undefined && params[key] !== null)
    .map((key) => `${encodeURIComponent(key)}=${encodeURIComponent(params[key])}`)
    .join("&");
}

/**
 * AI算法报表统计
 * @returns {*}
 */
export function getAiReportStatistic() {
  return request({
    url: "/aiReport/statistics",
    method: "get",
  });
}

/**
 * 构建 AI 算法报表导出请求配置
 * @param {Object} params 与 getAlgorithmAlarmDetail 参数一致
 * @returns {{ url: string, header: Object, filename: string }}
 */
export function buildAiReportExportRequest(params = {}) {
  const timestamp = new Date().getTime();
  const token = getToken();
  const query = buildQueryString(params);
  const url = `${config.baseUrl}aiReport/exportDailyStat${query ? `?${query}` : ""}`;

  return {
    url,
    header: {
      authToken: token,
      sign: rsa.en(`${md5(token + timestamp)};${timestamp}`),
    },
    filename: `_downloads/ai-report-${timestamp}.xlsx`,
  };
}

/**
 * 导出AI算法报表
 * @param {Object} params 与 getAlgorithmAlarmDetail 参数一致
 * @returns {Promise<string>} 临时文件路径
 */
export function exportAiReport(params) {
  return new Promise((resolve, reject) => {
    const { url, header } = buildAiReportExportRequest(params);
    uni.downloadFile({
      url,
      header,
      success: (res) => {
        if (res.statusCode === 200) {
          resolve(res.tempFilePath);
        } else {
          reject(res);
        }
      },
      fail: reject,
    });
  });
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
    url: "/aiReport/algorithmDistribution",
    method: "get",
    params,
  });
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
    url: "/aiReport/trend",
    method: "get",
    params,
  });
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
    url: "/aiReport/dailyStatPage",
    method: "get",
    params,
  });
}