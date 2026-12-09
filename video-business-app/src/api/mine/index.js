import request, { upload } from "@/utils/request";

/**
 * @author likj36
 * @time 2024/8/30
 * @description 分页查询资源包数据
 */

/**
 * 分页查询资源包数据
 * @param params
 * @returns {Promise<*>|*}
 */
export function getResourceList(params) {
  return request({
    url: "/resource/page",
    method: "get",
    params,
  });
}

/**
 * 上传图片
 * @param filePath 文件路径
 * @returns {Promise<*>|*}
 */
export function uploadProfilePic(filePath) {
  return upload({
    url: "/user/uploadProfilePic",
    filePath,
  });
}
