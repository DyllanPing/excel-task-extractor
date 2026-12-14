import request, { upload } from "@/utils/request";

/**
 * 批量新建工单
 * @param {Array} data List<WorkOrderSaveDTO>
 * @param {String|Number} data[].storeId 门店ID（必填）
 * @param {String} [data[].category] 问题分类
 * @param {String} [data[].severity] 严重程度：serious / general / minor
 * @param {String} [data[].description] 问题描述
 * @param {String} [data[].requirement] 整改要求
 * @param {String} [data[].deadline] 整改时限 yyyy-MM-dd HH:mm:ss
 * @param {String|Number} [data[].assigneeId] 责任人ID
 * @param {String|Number} [data[].inspectionRecordId] 关联巡店记录ID
 * @param {String|Number} [data[].inspectionRecordItemId] 关联点检项结果ID
 * @param {String[]} [data[].photoUrls] 照片URL列表
 * @returns {Promise} data: List<WorkOrderVO>
 */
export function batchSaveWorkOrder(data) {
  return request({
    url: "/workOrder/batchSave",
    method: "post",
    data,
  });
}

/**
 * 获取门店列表
 * @returns {Promise} 
 */
export function getStoreList() {
  return request({
    url: "/store/list",
    method: "get",
  });
}

/**
 * 门店分页（巡店摄像头筛选）
 * @param {Object} params
 * @param {Number|String} params.pageNum 页码
 * @param {Number|String} params.pageSize 每页条数
 * @param {String} [params.keyword] 门店名称关键词
 */
export function getStorePage(params) {
  return request({
    url: "/store/page",
    method: "get",
    params,
  });
}

/**
 * 当前身份可巡摄像头分页
 * @param {Object} params
 * @param {Number|String} params.pageNum 页码
 * @param {Number|String} params.pageSize 每页条数，最大 100
 * @param {String} [params.storeId] 门店 ID，不传则查当前身份可访问摄像头
 * @returns {Promise} data.records: [{ storeId, storeName, equipmentId, equipmentName, online, itemCount }]
 */
export function getInspectionCameras(params) {
  return request({
    url: "/store/pageInspectionCameras",
    method: "get",
    params,
  });
}

/**
 * 查询摄像头已关联点检项
 * @param {Object} params
 * @param {String} params.storeId 门店 ID
 * @param {String} params.equipmentId 摄像头 ID
 * @returns {Promise} data: 点检项 ID 数组
 */
export function getCameraItems(params) {
  return request({
    url: "/inspectionTemplate/getCameraItems",
    method: "get",
    params,
  });
}

/**
 * 保存摄像头关联点检项（整集合替换）
 * @param {Object} data
 * @param {String} data.storeId 门店 ID
 * @param {String} data.equipmentId 摄像头 ID
 * @param {String[]} data.itemIds 点检项 ID，清空传 []
 */
export function saveCameraItems(data) {
  return request({
    url: "/inspectionTemplate/saveCameraItems",
    method: "post",
    data,
  });
}

/**
 * 巡店模板列表
 * @returns {Promise} data: 模板数组
 */
export function getInspectionTemplateList() {
  return request({
    url: "/inspectionTemplate/list",
    method: "get",
  });
}

/**
 * 巡店模板详情（含分类与点检项）
 * @param {Object} params
 * @param {String} params.id 模板 ID
 */
export function getInspectionTemplateDetail(params) {
  return request({
    url: "/inspectionTemplate/detail",
    method: "get",
    params,
  });
}

/**
 * 获取巡检类型字典
 * @returns {Promise}
 */
export function getInspectionTypes() {
  return request({
    url: "/inspectionUser/dict",
    method: "get",
    params: { typeCode: "inspectionType" },
  });
}

/**
 * 获取巡店记录列表（分页，明细条）
 * @param {Object} params
 * @param {Number} params.pageNum 页码
 * @param {Number} params.pageSize 每页条数
 * @param {String} [params.type] 类型 remote / onsite
 * @param {Number|String} [params.storeId] 门店ID
 * @param {Number|String} [params.equipmentId] 摄像头ID（仅远程）
 * @param {String} [params.dateRange] 日期下界：today / week / month（无 all、无 month 参数）
 * @returns {Promise} data.records 含 sessionId；total 为明细条数
 */
export function getInspectionRecordPage(params) {
  return request({
    url: "/inspectionRecord/page",
    method: "get",
    params,
  });
}

/**
 * 门店月评分分页（按门店聚合，巡店次数按 sessionId 去重）
 * @param {Object} params
 * @param {Number} params.pageNum 页码
 * @param {Number} params.pageSize 每页条数
 * @param {String} [params.dateRange] 时间范围：month / week / today / all（与 month 二选一，同时传以 dateRange 为准）
 * @param {String} [params.month] 自然月 yyyy-MM（不传 dateRange 时必填）
 * @param {Number|String} [params.storeId] 门店 ID
 * @returns {Promise} data.records: [{ storeId, storeName, region, recordCount, targetCount, scoreSum, totalScoreSum, scoreRate, coverageRate, compositeScore, problemCount, qualifiedRate }]
 */
export function getStoreMonthlyPage(params) {
  return request({
    url: "/inspectionRecord/pageStoreMonthly",
    method: "get",
    params,
  });
}

/**
 * 巡店记录详情
 * @param {Object} params
 * @param {String|Number} params.id 巡店记录 ID
 * @returns {Promise} data: InspectionRecordDetailVO
 */
export function getInspectionRecordDetail(params) {
  return request({
    url: "/inspectionRecord/detail",
    method: "get",
    params,
  });
}


/**
 * 根据定位获取附近门店（现场巡店）
 * @param {Object} params
 * @param {Number|String} params.longitude 经度
 * @param {Number|String} params.latitude 纬度
 * @param {String} [params.keyword] 店铺名称关键词
 */
export function getNearbyStores(params) {
  return request({
    url: "/patrol/store/nearby",
    method: "get",
    params,
  });
}

/**
 * 现场巡店：按 GPS 匹配附近门店
 * @param {Object} params
 * @param {Number|String} params.lat 纬度
 * @param {Number|String} params.lng 经度
 */
export function getOnsiteNearbyStores(params) {
  return request({
    url: "/inspection/onsite/nearbyStores",
    method: "get",
    params,
  });
}

/**
 * 门店详情（含关联摄像头 devices）
 * @param {Object} params
 * @param {Number|String} params.id 门店 ID
 * @returns {Promise} data 含 devices: [{ equipmentId, equipmentName, online, deviceId, occupied, occupiedStoreName }]
 */
export function getStoreDetail(params) {
  return request({
    url: "/store/detail",
    method: "get",
    params,
  });
}

/**
 * 获取当前用户巡店身份列表
 * inspectionRole: admin(巡店管理员) / inspector(巡检员) / store_manager(门店员工)
 */
export function getIdentityList() {
  return request({
    url: "/identity/list",
    method: "get",
  });
}

/**
 * 切换当前身份
 * @param {Object} data
 * @param {Number|String} data.roleRecordId 身份记录 ID（来自 list 的 id）
 */
export function switchIdentity(data) {
  return request({
    url: "/identity/switch",
    method: "post",
    data,
  });
}

/**
 * 校验门店切换（是否有未处理工单）
 * @param {Object} params
 * @param {String} params.storeId 目标切换到的门店 ID
 * @param {String} params.userId 员工用户 ID
 * @returns {Promise} data=true 可切换；data=false 有未处理工单
 */
export function checkStoreSwitch(params) {
  return request({
    url: "/identity/checkStoreSwitch",
    method: "get",
    params,
  });
}

/**
 * 远程巡店：可巡店门店列表
 * @returns {Promise} data: [{ id, name, fullAddress, city }]
 */
export function getRemoteStores() {
  return request({
    url: "/inspection/remote/stores",
    method: "get",
  });
}

/**
 * 远程巡店：获取当前门店巡检模板
 * @param {Object} params
 * @param {Number|String} params.storeId 门店 ID
 * @returns {Promise} data: InspectionTemplateVO（含 categories + items）
 */
export function getRemoteTemplate(params) {
  return request({
    url: "/inspection/remote/template",
    method: "get",
    params,
  });
}

/**
 * 远程巡店：提交巡店记录
 * @param {Object} data InspectionRecordSubmitDTO
 * @returns {Promise} data: InspectionRecordVO
 */
export function submitRemoteInspection(data) {
  return request({
    url: "/inspection/remote/submit",
    method: "post",
    data,
  });
}

/**
 * 现场巡店：获取当前门店巡检模板
 * @param {Object} params
 * @param {Number|String} params.storeId 门店 ID
 * @returns {Promise} data: InspectionTemplateVO
 */
export function getOnsiteTemplate(params) {
  return request({
    url: "/inspection/onsite/template",
    method: "get",
    params,
  });
}

/**
 * 现场巡店：提交巡店记录
 * @param {Object} data InspectionRecordSubmitDTO（type=onsite）
 * @returns {Promise} data: InspectionRecordVO
 */
export function submitOnsiteInspection(data) {
  return request({
    url: "/inspection/onsite/submit",
    method: "post",
    data,
  });
}

/**
 * 巡店文件上传（POST /inspection/file/upload，multipart 字段名 file）
 * @param {String} filePath 本地文件路径
 * @returns {Promise} data: 文件 URL 字符串（或含 url 字段的对象）
 */
export function uploadInspectionFile(filePath) {
  return upload({
    url: "/inspection/file/upload",
    filePath,
    name: "file",
  });
}

/**
 * 工单列表（分页）
 * @param {Object} params
 * @param {Number|String} params.pageNum 页码
 * @param {Number|String} params.pageSize 每页条数
 * @param {String} [params.status] 工单状态筛选
 * @returns {Promise} data: { records, total, size, current }
 */
export function getWorkOrderPage(params) {
  return request({
    url: "/workOrder/page",
    method: "get",
    params,
  });
}

/**
 * 当前身份待流转工单数量
 * 企业、用户、角色和门店由登录身份决定，无需请求参数
 * @returns {Promise} data: Number
 */
export function getWorkOrderPendingCount() {
  return request({
    url: "/workOrder/pendingCount",
    method: "get",
  });
}

/**
 * 工单详情（含操作日志）
 * @param {Object} params
 * @param {String|Number} params.id 工单 ID
 * @returns {Promise} data: WorkOrderDetailVO
 */
export function getWorkOrderDetail(params) {
  return request({
    url: "/workOrder/detail",
    method: "get",
    params,
  });
}

/**
 * 当前巡检模板问题分类列表
 * @returns {Promise} data: [{ id, name, ... }]
 */
export function getCurrentCategories() {
  return request({
    url: "/inspectionTemplate/currentCategories",
    method: "get",
  });
}

/**
 * 新建工单
 * @param {Object} data
 * @param {String|Number} data.storeId 门店 ID
 * @param {String} data.category 问题分类（如「环境卫生」）
 * @param {String} data.severity 严重程度：general / serious / critical
 * @param {String} data.description 问题描述
 * @param {String} [data.requirement] 整改要求
 * @param {String} data.deadline 处理截止时间 yyyy-MM-dd HH:mm:ss
 * @param {String|Number} [data.assigneeId] 责任人 ID
 * @param {String|Number} [data.inspectionRecordId] 关联巡店记录 ID
 * @param {String|Number} [data.inspectionRecordItemId] 关联巡店点检项 ID
 * @param {String[]} [data.photoUrls] 问题照片 URL 列表
 */
export function saveWorkOrder(data) {
  return request({
    url: "/workOrder/save",
    method: "post",
    data,
  });
}

/**
 * 某门店可选责任人（门店员工）
 * @param {Object} params
 * @param {String|Number} params.storeId 门店 ID
 * @returns {Promise} data: [{ id, username, realName }]
 */
export function getAssignableUsers(params) {
  return request({
    url: "/workOrder/assignableUsers",
    method: "get",
    params,
  });
}

/**
 * 指派责任人
 * @param {Object} data
 * @param {String|Number} data.id 工单 ID
 * @param {String|Number} data.assigneeId 员工 ID
 */
export function assignWorkOrder(data) {
  return request({
    url: "/workOrder/assign",
    method: "post",
    data,
  });
}

/**
 * 改派责任人（assigned / processing 保持原状态）
 * @param {Object} data
 * @param {String|Number} data.id 工单 ID
 * @param {String|Number} data.assigneeId 新责任人 ID
 */
export function reassignWorkOrder(data) {
  return request({
    url: "/workOrder/reassign",
    method: "post",
    data,
  });
}

/**
 * 开始处理工单
 * @param {Object} params
 * @param {String|Number} params.id 工单 ID
 */
export function startWorkOrder(params) {
  return request({
    url: "/workOrder/start",
    method: "post",
    params,
  });
}

/**
 * 提交整改（processing → audit）
 * @param {Object} data
 * @param {String|Number} data.id 工单 ID
 * @param {String} data.rectificationPhotoUrls 整改照片 URL，逗号分隔
 * @param {String} data.rectificationRemark 处理说明
 */
export function submitWorkOrder(data) {
  return request({
    url: "/workOrder/submit",
    method: "post",
    data,
  });
}

/**
 * 验收通过（audit → closed）
 * @param {Object} data
 * @param {String|Number} data.id 工单 ID
 * @param {String} [data.remark] 验收说明
 */
export function acceptWorkOrder(data) {
  return request({
    url: "/workOrder/approve",
    method: "post",
    data,
  });
}

/**
 * 验收退回（audit → processing / returned）
 * @param {Object} data
 * @param {String|Number} data.id 工单 ID
 * @param {String} data.rejectReason 退回原因
 */
export function rejectWorkOrder(data) {
  return request({
    url: "/workOrder/reject",
    method: "post",
    data,
  });
}

/**
 * 巡店图片分页（图片中心）
 * @param {Object} params
 * @param {Number|String} params.pageNum 页码
 * @param {Number|String} params.pageSize 每页条数
 * @param {String} [params.photoType] 图片类型：sign_in / sign_out / problem / rectification / snapshot
 * @param {String|Number} [params.recordId] 巡店记录 ID
 * @returns {Promise} data: { records, total, size, current }
 */
export function getInspectionPhotoPage(params) {
  return request({
    url: "/inspectionPhoto/page",
    method: "get",
    params,
  });
}
