import request from "@/utils/request";

/**
 * @description: 获取模板列表
 * @param {*} params
 * @return {*}
 */
export function getTemplateList(params) {
  return request({
    url: "/inspectionTemplate/list",
    method: "get",
    params,
  });
}

/**
 * @description: 添加模板
 * @param {*} data
 * @return {*}
 */
export function addTemplate(data) {
  return request({
    url: "/inspectionTemplate/save",
    method: "post",
    data,
  });
}

/**
 * @description: 更新模板
 * @param {*} data
 * @return {*}
 */
export function updateTemplate(data) {
  const { id, ...body } = data;
  return request({
    url: `/inspectionTemplate/update?id=${id}`,
    method: "post",
    data: body,
  });
}

/**
 * @description: 删除模板
 * @param {*} params
 * @return {*}
 */
export function deleteTemplate(params) {
  return request({
    url: "/inspectionTemplate/delete",
    method: "delete",
    params,
  });
}

/**
 * @description: 设置当前模板
 * @param {*} params
 * @return {*}
 */
export function setCurrentTemplate(params) {
  return request({
    url: "/inspectionTemplate/setCurrent",
    method: "post",
    params,
  });
}

export function getCategoryList(params) {
  return request({
    url: "/inspection/category/list",
    method: "get",
    params,
  });
}

/**
 * @description: 新建分类
 * @param {*} data
 * @return {*}
 */
export function addCategory(data) {
  return request({
    url: "/inspectionTemplate/category/save",
    method: "post",
    data,
  });
}

export function updateCategory(data) {
  const { id, ...body } = data;
  return request({
    url: `/inspectionTemplate/category/update?id=${id}`,
    method: "post",
    data: body,
  });
}

export function deleteCategory(params) {
  return request({
    url: "/inspectionTemplate/category/delete",
    method: "delete",
    params,
  });
}

export function getItemList(params) {
  return request({
    url: "/inspection/item/list",
    method: "get",
    params,
  });
}
/**
 * @description: 添加点检项
 * @param {*} data
 * @return {*}
 */
export function addItem(data) {
  return request({
    url: "/inspectionTemplate/item/save",
    method: "post",
    data,
  });
}

export function updateItem(data) {
  const { id, ...body } = data;
  return request({
    url: `/inspectionTemplate/item/update?id=${id}`,
    method: "post",
    data: body,
  });
}

export function deleteItem(params) {
  return request({
    url: "/inspectionTemplate/item/delete",
    method: "delete",
    params,
  });
}