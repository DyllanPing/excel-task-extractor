import request from "@/utils/request";

/**
 * @description: 分页查询管理员账号列表
 * @param {*} params 查询参数
 * @return {*}
 */
export function getAccountPage(params) {
  return request({
    url: "/admin/account/page",
    method: "get",
    params,
  });
}

/**
 * @description: 新增管理员账号
 * @param {*} data 账号信息
 * @return {*}
 */
export function addAccount(data) {
  return request({
    url: "/admin/account/add",
    method: "post",
    data,
  });
}

/**
 * @description: 编辑管理员账号
 * @param {*} data 账号信息
 * @return {*}
 */
export function updateAccount(data) {
  return request({
    url: "/admin/account/update",
    method: "post",
    data,
  });
}

/**
 * @description: 删除管理员账号
 * @param {*} params { id }
 * @return {*}
 */
export function deleteAccount(params) {
  return request({
    url: "/admin/account/delete",
    method: "delete",
    params,
  });
}

/**
 * @description: 重置管理员账号密码
 * @param {*} data { id }
 * @return {*}
 */
export function resetAccountPassword(data) {
  return request({
    url: "/admin/account/resetPassword",
    method: "post",
    data,
  });
}
