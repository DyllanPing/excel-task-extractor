package com.unicom.video_server.constant;

/**
 * 市监局 AI平台 API地址常量类
 * 定义系统中使用的各种API端点地址
 */
public class ApiUrlConstants {

	public static final String BUSINESS_API_PREFIX = "/hnfs-span-api/api/recv";

	/**
	 * 认证相关API
	 */
	public static final String AUTH_TOKEN = "/hnfs-span-api/api/auth/token";

	/**
	 * 主体许可信息验证接口
	 */
	public static final String VALIDATE_LICENSE_NO_BATCH = BUSINESS_API_PREFIX + "/validateLicNoBatch";

	/**
	 * 食品生产经营许可或预包装备案主体信息接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_FOOD_LICENSE = BUSINESS_API_PREFIX + "/addOrUpdateFoodLicense";

	/**
	 * 食品生产经营许可或预包装备案主体信息接口<b>删除</b>
	 */
	public static final String DELETE_FOOD_LICENSE = BUSINESS_API_PREFIX + "/deleteFoodLicense";

	/**
	 * 可视化视频监控设备基本信息接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_DEVICE_INFO = BUSINESS_API_PREFIX + "/addOrUpdateMonitorDeviceInfo";

	/**
	 * 可视化视频监控设备基本信息接口<b>删除</b>
	 */
	public static final String DELETE_DEVICE_INFO = BUSINESS_API_PREFIX + "/deleteMonitorDeviceInfo";

	/**
	 * 可视化视频监控实时调用信息表接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_DEVICE_ACTION_INFO = BUSINESS_API_PREFIX + "/addOrUpdateMonitorDeviceActionInfo";

	/**
	 * 可视化视频监控实时调用信息表接口<b>删除</b>
	 */
	public static final String DELETE_DEVICE_ACTION_INFO = BUSINESS_API_PREFIX + "/deleteMonitorDeviceActionInfo";

	/**
	 * 可视化视频监控回放信息接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_DEVICE_REPLAY = BUSINESS_API_PREFIX + "/addOrUpdateMonitorDeviceReplay";

	/**
	 * 可视化视频监控回放信息接口<b>删除</b>
	 */
	public static final String DELETE_DEVICE_REPLAY = BUSINESS_API_PREFIX + "/deleteMonitorDeviceReplay";

	/**
	 * 违法违规行为识别信息接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_RISK_IDENTITY_INFO = BUSINESS_API_PREFIX + "/addOrUpdateRiskIdentityInfo";

	/**
	 * 违法违规行为识别信息接口<b>删除</b>
	 */
	public static final String DELETE_RISK_IDENTITY_INFO = BUSINESS_API_PREFIX + "/deleteRiskIdentityInfo";

	/**
	 * 违法违规识别图片固证文件存储信息表接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_RISK_FILE_PIC = BUSINESS_API_PREFIX + "/addOrUpdateRiskFilePic";

	/**
	 * 违法违规识别图片固证文件存储信息表接口<b>删除</b>
	 */
	public static final String DELETE_RISK_FILE_PIC = BUSINESS_API_PREFIX + "/deleteRiskFilePic";

	/**
	 * 违法违规识别视频固证文件存储信息表接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_RISK_FILE_VIDEO = BUSINESS_API_PREFIX + "/addOrUpdateRiskFileVideo";

	/**
	 * 违法违规识别视频固证文件存储信息表接口<b>删除</b>
	 */
	public static final String DELETE_RISK_FILE_VIDEO = BUSINESS_API_PREFIX + "/deleteRiskFileVideo";

	/**
	 * 违法违规处置证明文件存储信息接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_RISK_FILE_HANDLE = BUSINESS_API_PREFIX + "/addOrUpdateRiskFileHandle";

	/**
	 * 违法违规处置证明文件存储信息接口<b>删除</b>
	 */
	public static final String DELETE_RISK_FILE_HANDLE = BUSINESS_API_PREFIX + "/deleteRiskFileHandle";

	/**
	 * 省局设备巡检结果反馈信息接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_DEV_IPQC_RESULT = BUSINESS_API_PREFIX + "/addOrUpdateDevIpqcResult";

	/**
	 * 省局设备巡检结果反馈信息接口<b>删除</b>
	 */
	public static final String DELETE_DEV_IPQC_RESULT = BUSINESS_API_PREFIX + "/deleteDevIpqcResult";

	/**
	 * 服务方设备巡检记录信息接口<b>新增/更新</b>
	 */
	public static final String ADD_UPDATE_DEV_IPQC_FWF = BUSINESS_API_PREFIX + "/addOrUpdateDevIpqcFwf";

	/**
	 * 服务方设备巡检记录信息接口<b>删除</b>
	 */
	public static final String DELETE_DEV_IPQC_FWF = BUSINESS_API_PREFIX + "/deleteDevIpqcFwf";

	/**
	 * 省局设备巡检结果信息接口<b>查询</b>
	 */
	public static final String QUERY_DEV_IPQC = BUSINESS_API_PREFIX + "/qureyDevIpqc";
}
