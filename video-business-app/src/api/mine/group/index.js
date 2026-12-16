import request from "@/utils/request";

/**
 * 获取分组列表
 * @param params 参数
 */
export function getGroupList(params) {
  return request({
    method: "get",
    url: "/groupInfo/list",
    params,
  });
}

/**
 * 获取全部分组列表
 */
export function getAllGroupList() {
  return request({
    method: "get",
    url: "/groupInfo/list-app",
  });
}

/**
 * 创建分组
 * @param data 参数
 */
export function addGroup(data) {
  return request({
    method: "post",
    url: "/groupInfo/add",
    data,
  });
}

/**
 * 获取分组下的设备列表
 * @param data 参数
 */
export function getGroupDeviceList(data) {
  return request({
    method: "post",
    url: "/video/page",
    data,
  });
}

/**
 * 添加成员
 * @param data 参数
 */
export function addMember(data) {
  return request({
    method: "post",
    url: "/userGroupRelation/add",
    data,
  });
}

/**
 * 获取分组下的成员
 */
export function getGroupMemberList() {
  return request({
    method: "get",
    url: "/userGroupRelation/users",
  });
}

/**
 * 编辑分组
 * @param data 参数
 */
export function updateGroup(data) {
  return request({
    method: "post",
    url: "/groupInfo/update",
    data,
  });
}

/**
 * 编辑成员
 * @param data 参数
 */
export function updateGroupMember(data) {
  return request({
    method: "post",
    url: "/userGroupRelation/update",
    data,
  });
}

/**
 * 删除分组成员
 * @param params 参数
 */
export function deleteGroupMember(params) {
  return request({
    method: "get",
    url: "/userGroupRelation/delete",
    params,
  });
}

/**
 * 批量删除分组成员
 * @param params 参数
 */
export function deleteBatchGroupMember(params) {
  return request({
    method: "get",
    url: "/userGroupRelation/delete-batch",
    params,
  });
}

/**
 * 删除分组
 * @param params 参数
 */
export function deleteGroup(params) {
  return request({
    method: "get",
    url: "/groupInfo/delete",
    params,
  });
}

/**
 * 查询分组绑定的设备
 * @param params 参数
 */
export function getBindingDevice(params) {
  return request({
    method: "get",
    url: "/groupCameraRelation/group",
    params,
  });
}

/**
 * 获取分组详情
 * @param params 参数
 */
export function getGroupDetail(params) {
  return request({
    method: "get",
    url: "/groupInfo/detail-app",
    params,
  });
}

/**
 * 删除分组下绑定设备
 * @param params 参数
 */
export function deleteBindingDevice(params) {
  return request({
    method: "get",
    url: "/groupCameraRelation/delete",
    params,
  });
}

/**
 * 获取分组未绑定设备
 * @param params 参数
 */
export function getUnboundDevice(params) {
  return request({
    method: "get",
    url: "/groupCameraRelation/list-add",
    params,
  });
}

/**
 * 添加未绑定设备
 * @param params 参数
 */
export function addUnboundDevice(params) {
  return request({
    method: "get",
    url: "/groupCameraRelation/add",
    params,
  });
}

/**
 * 获取用户权限选项列表
 */
export function getPermissionList() {
  return request({
    method: "get",
    url: "/userGroupRelation/permissionLevel?typeCode=permission_level",
  });
}
