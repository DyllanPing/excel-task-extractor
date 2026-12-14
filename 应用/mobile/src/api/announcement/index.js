import request from "@/utils/request";

/**
 * 登录前公开预告
 * 无需 token；data 为单条公告或 null，不是轮播数组
 */
export function getPublicPreview() {
  return request({
    url: "/announcement/publicPreview",
    method: "get",
    headers: {
      isToken: false,
    },
  });
}
