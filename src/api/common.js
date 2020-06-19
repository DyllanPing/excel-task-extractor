import {
  request
} from "@/utils/request";
// 请求表格数据
export function loadTableData(params) {
  return request({
    url: params.url,
    method: params.method || "POST",
    data: params.data || {}
  });
};