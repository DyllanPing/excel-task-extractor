import request from "@/utils/request";

/**
 * @description: 获取资源包统计信息
 * @param {*} params 查询参数
 * @return {*}
 */
export function getStatisticData(params) {
  return request({
    url: "/admin/getAlgorithmData",
    method: "get",
    params,
  });
}

/**
 * @description: 资源包分页查询
 * @param {*} params 查询参数
 * @return {*}
 */
export function getAlgorithmList(params) {
  return request({
    url: "/admin/pageAlgorithm",
    method: "get",
    params,
  });
}

/**
 * @description: 获取资源包信息字典
 * @return {*}
 */
export function getResourceInfoDict() {
  return request({
    url: "/admin/resourceInfoDict",
    method: "get",
  });
}

/**
 * @description: admin下发资源包
 * @param {*} data 数据
 * @return {*}
 */
export function addResourcePackage(data) {
  return request({
    url: "/admin/addResourcePackage",
    method: "post",
    data,
  });
}

/**
 * @description: 判断用户是否存在
 * @param {*} username 用户名
 * @return {*}
 */
export function judgeUserExist(username) {
  return request({
    url: "/admin/judgeUserExist",
    method: "get",
    params: {
      username,
    },
  });
}
