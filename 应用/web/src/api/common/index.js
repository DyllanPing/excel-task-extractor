import request from "@/utils/request";

/**
 * 视频点播
 * @param params 参数
 */
export function startPlay(params) {
  return request({
    method: "get",
    url: "/video/play/start",
    params,
  });
}

/**
 * 云存录像截图
 * @param params 云存录像截图
 */
export function getOssSnap(params) {
  return request({
    method: "get",
    url: "/video/getOssSnap",
    params,
  });
}

/**
 * 获取所有成员
 * @param params 参数
 */
export function getGroupMemberList(params) {
  return request({
    method: "get",
    url: "/userGroupRelation/users",
    params,
  });
}

/**
 * 获取所有分组列表
 */
export function getAllGroupList() {
  return request({
    method: "get",
    url: "/groupInfo/list-app",
  });
}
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
 * 获取用户权限选项列表
 */
export function getPermissionList() {
  return request({
    method: "get",
    url: "/userGroupRelation/permissionLevel?typeCode=permission_level",
  });
}

/**
 * 添加分组成员
 * @param data 参数
 */
export function addGroupMember(data) {
  return request({
    method: "post",
    url: "/userGroupRelation/add",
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
 * 获取设备列表
 * @param params 参数
 */
export function getDeviceList(params) {
  return request({
    method: "get",
    url: "/video/page",
    params,
  });
}

/**
 * 新增分组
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
