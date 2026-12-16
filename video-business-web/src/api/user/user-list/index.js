import request from "@/utils/request";

export function getUserList(params) {
  return request({
    url: "/inspectionUser/page",
    method: "get",
    params,
  });
}

/**
 * 保存巡检员
 * @param {Object} data - 巡检员数据
 * @param {Object} data.inspectionUserSaveDTO - 巡检员保存DTO
 * @param {string} data.inspectionUserSaveDTO.password - 密码
 * @param {string} data.inspectionUserSaveDTO.realName - 真实姓名
 * @param {number} [data.inspectionUserSaveDTO.storeId] - 门店ID(门店员工必填)
 * @param {string} data.inspectionUserSaveDTO.username - 登录用户名(即手机号)
 * @returns {Promise} - 响应数据
 */
export function saveInspector(data) {
  return request({
    url: "/inspectionUser/saveInspector",
    method: "post",
    data,
  });
}

export function saveStoreManager(data) {
  return request({
    url: "/inspectionUser/saveStoreManager",
    method: "post",
    data,
  });
}

export function checkEditable(userId) {
  return request({
    url: "/inspectionUser/checkEditable",
    method: "get",
    params: { userId },
  });
}

export function updateUser(data) {
  return request({
    url: "/inspectionUser/update",
    method: "post",
    data,
  });
}

export function resetPassword(data) {
  return request({
    url: "/inspectionUser/resetPassword",
    method: "post",
    data,
  });
}

export function deleteUser(id) {
  return request({
    url: "/inspectionUser/delete",
    method: "delete",
    params: { id },
  });
}
