import request from "@/utils/request";

/**
 * 获取登录后当前公告
 * data 为单对象或 null
 */
export function getCurrentAnnouncement() {
  return request({
    method: "get",
    url: "/announcement/current",
  });
}

/**
 * 公告分页，取前若干条。正文不返回，缩略用 summary
 * @param params {{ pageNum: number, pageSize: number }}
 */
export function getAnnouncementPage(params) {
  return request({
    method: "get",
    url: "/announcement/page",
    params,
  });
}

/**
 * 按 id 获取公告详情，正文在 content
 * @param params {{ id: string }}
 */
export function getAnnouncementById(params) {
  return request({
    method: "get",
    url: "/announcement/getById",
    params,
  });
}

/**
 * 确认当前公告（我知道了）
 * 按服务端用户 + version 去重，不传 userId
 * @param data {{ version: string }}
 */
export function confirmAnnouncement(data) {
  return request({
    method: "post",
    url: "/announcement/confirm",
    data,
  });
}
