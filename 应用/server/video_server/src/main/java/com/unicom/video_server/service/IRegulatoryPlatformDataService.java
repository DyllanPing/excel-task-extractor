package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.api.R;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.entity.EquipmentCameraEntity;

import javax.validation.Valid;
import java.util.List;

/**
 * 监管平台数据推送/校验/删除 服务类
 *
 * @author caiguangzhou
 * @since 2025-11-12
 */
public interface IRegulatoryPlatformDataService {

    /**
     * 批量验证许可证号
     *
     * @param licenseNos 许可证号列表
     * @return 验证结果
     */
    ResponseResult<LicenseValidateResponseDTO> validateLicenseNoBatch(List<String> licenseNos);

    /**
     * 添加或更新食品许可证信息
     *
     * @param addUpdateReqs 食品许可证信息列表
     * @return 操作结果
     */
    ResponseResult<String> addOrUpdateFoodLicense(List<FoodLicAddUpdateReq> addUpdateReqs);

    /**
     * 删除食品许可证信息
     * <p>目前调用接口报错'权限未开放！', 平台方回复是不让删除</p>
     * @param deleteReqs 删除请求列表
     * @return 删除结果
     */
    ResponseResult<String> deleteFoodLicense(List<FoodLicDeleteReq> deleteReqs);

	/**
	 * 批量删除企业已推送的生产经营许可信息
	 * <p>省市场监管局</p>
	 * @param enterpriseIds 企业id集合
	 * @return
	 */
	ResponseResult<String> deleteLicBatch(List<Long> enterpriseIds);

    /**
	 * 添加或更新监控设备信息
	 *
	 * @param requestDTOS@return 操作结果
	 */
    ResponseResult<String> addOrUpdateMonitorDeviceInfo(List<DeviceRequestDTO> requestDTOS);

    /**
     * 删除监控设备信息
     *
     * @param deleteDTOS 设备ID列表
     * @return 删除结果
     */
    ResponseResult<String> deleteMonitorDeviceInfo(List<DeviceDeleteDTO> deleteDTOS);

    /**
     * 生成监管平台设备编码
     *
     * @param request 设备编码请求参数
     * @return 20位设备编码
     */
    ResponseResult<String> generateDeviceCode(DeviceCodeRequestDTO request);

    /**
	 * 批量生成通道编码
	 * <p>通道编码有唯一性校验, 后6位的序列号采用随机数生成</p>
	 * <p>NVR设备通道数最多大约10个,暂定循环DB校验重复</p>
	 * @param deviceId 设备编码请求参数
	 * @param count    需要生成的设备编码数量
	 * @return 20位设备编码列表
	 */
    ResponseResult<List<String>> generateChannelCodeBatch(String deviceId, Integer count);

    /**
     * 校验监管平台设备编码
     *
     * @param deviceCode 20位设备编码
     * @return 校验结果
     */
    ResponseResult<Boolean> validateDeviceCode(String deviceCode);

    /**
	 * 批量校验许可证号与企业信用代码是否匹配
	 * <p>用户实体列表不为空时,会优先使用用户的号码和姓名信息</p>
	 * @param checkList 校验请求列表
	 * @param userList 用户实体列表<p>新增用户时不为空,其余情况都为空</p>
	 * @return 校验结果
	 */
    ResponseResult<LicNoCreditCodeCheckRespDTO> checkLicenseCreditCodeBatch(List<LicenseCreditCodeCheckDTO> checkList, List<UserEntity> userList);

	/**
	 * 企业初次登录,校验许可证号与企业信用代码是否匹配
	 *
	 * @param checkList 校验请求列表
	 * @return 校验结果
	 */
	ResponseResult<Boolean> checkLicenseNo(List<LicenseCreditCodeCheckDTO> checkList);

	/**
	 * 校验许可证号
	 * @param licNos 许可证号列表
	 * @return 会根据许可证号自动验证该企业下的设备资源包
	 */
	ResponseResult<List<LicNoUnisCIDRespDTO>> validLicNoBatch(List<String> licNos);

	/**
	 * 生成设备编号
	 * <p>设备编号在推送时没有强制要求唯一</p>
	 * @param generateCodeDTO 请求DTO
	 * @return
	 */
	ResponseResult<String> createCode(GenerateCodeDTO generateCodeDTO);

	/**
	 * 删除三方平台已推送的设备基本数据
	 *
	 * @param deviceIds 设备id
	 * @return
	 */
	ResponseResult<String> removeBatchByIds(List<Long> deviceIds);

	/**
	 * 监控设备管理页 手动推送设备信息
	 * <p>批量修改设备名称信息</p>
	 * @param pushReq
	 * @return
	 */
	ResponseResult<String> pushDeviceInfoBatch(DevicePushReq pushReq);

	/**
	 * 监控设备管理页 手动删除已推送的设备信息
	 *
	 * @param deleteReq
	 * @param pushType 推送类型
	 * @return
	 */
	ResponseResult<String> deleteDeviceInfoBatch(DeviceDeleteReq deleteReq, String pushType);

    /**
     * 外部取消成功后，将本地映射变更交给调用方事务，与资源解绑和额度释放共同提交。
     * localTransaction仅在成功时调用一次；参数Runnable不包含外部请求。
     */
    ResponseResult<String> deleteDeviceInfoBatch(DeviceDeleteReq deleteReq, String pushType,
                                                java.util.function.Consumer<Runnable> localTransaction);

	/**
	 * 调用视频中台接口添加国标级联
	 *
	 * @param devicePushMappingList 级联信息，包含需要添加级联的设备和通道信息
	 * @param pushReq
	 * @param catalogId 目录ID
	 * @param platformId 平台ID
	 * @param pushType 推送类型
	 * @return 级联操作结果
	 */
	ResponseResult<String> addGbCascade(List<DevicePushMapping> devicePushMappingList, DevicePushReq pushReq, String catalogId, String platformId, String pushType);

	/**	 * 调用视频中台接口取消国标级联
	 *
	 * @param devicePushMappingList 级联信息，包含需要取消级联的设备和通道信息
	 * @param pushType 推送类型
	 * @return 级联操作结果
	 */
	ResponseResult<String> removeGbCascade(List<DevicePushMapping> devicePushMappingList,String catalogId, String platformId, String pushType);

	/**
	 *
	 * @param equipmentList 设备实体列表
	 * @return
	 */
	ResponseResult<List<DeviceChannelOld>> getChannelList(List<EquipmentCameraEntity> equipmentList, String pushType);

	/** 获取已添加的国标级联信息
	 * @param channelIds
	 * @param pushType 推送类型
	 * @return
	 */
	ResponseResult<List<DeviceInfoDTO>> getGBChannelList(List<String> channelIds, String pushType);

	/**
	 * 修正行政编码,分配唯一的映射通道编码
	 * <b>设备无关联企业信息时,返回错误信息,否则返回成功</b>
	 * <p>设备类型不合法时, {@link com.unicom.video_server.enums.TypeCodeEnum#isMclzValidCode(String)} 直接指定为 {@link com.unicom.video_server.enums.TypeCodeEnum#IPC_CAMERA}类型</p>
	 * <p>直接将第14位替换为'7', 省市场监督局的通道编码规范这里固定为7</p>
	 * <p>为避免重复和减少DB次数,直接从后6位序列号开始进行生成唯一通道编码</p>
	 *
	 * @param readyToPush 映射数据
	 * @return
	 */
	ResponseResult<String> handleReadyToPush(List<DevicePushMapping> readyToPush);

	/**
	 * 添加或更新实时视频调用信息
	 * <p>可视化视频监控实时调用信息表</p>
	 *
	 * @param requestDTOs 请求DTO列表
	 * @return 操作结果
	 */
	ResponseResult<String> addOrUpdateMonitorDeviceActionInfo(List<DeviceActionInfoDTO> requestDTOs);

	/**
	 * 删除实时视频调用信息
	 *
	 * @param deleteDTOs 删除请求DTO列表
	 * @return 删除结果
	 */
	ResponseResult<String> deleteMonitorDeviceActionInfo(List<DeviceActionInfoDeleteDTO> deleteDTOs);

	/**
	 * 添加或更新视频回放信息
	 * <p>可视化视频监控回放信息表</p>
	 *
	 * @param requestDTOs 请求DTO列表
	 * @return 操作结果
	 */
	ResponseResult<String> addOrUpdateMonitorDeviceReplay(List<DeviceReplayInfoDTO> requestDTOs);

	/**
	 * 删除视频回放信息
	 *
	 * @param deleteDTOs 删除请求DTO列表
	 * @return 删除结果
	 */
	ResponseResult<String> deleteMonitorDeviceReplay(List<DeviceReplayInfoDeleteDTO> deleteDTOs);

	/**
	 * 添加或更新违法违规行为识别信息
	 *
	 * @param requestDTOs 请求DTO列表
	 * @return 操作结果
	 */
	ResponseResult<String> addOrUpdateRiskIdentityInfo(List<RiskIdentityInfoDTO> requestDTOs);

	/**
	 * 删除违法违规行为识别信息
	 *
	 * @param deleteDTOs 删除请求DTO列表
	 * @return 删除结果
	 */
	ResponseResult<String> deleteRiskIdentityInfo(List<RiskIdentityInfoDeleteDTO> deleteDTOs);

	/**
	 * 添加或更新违法违规识别图片固证文件信息
	 *
	 * @param requestDTOs 请求DTO列表
	 * @return 操作结果
	 */
	ResponseResult<String> addOrUpdateRiskFilePic(List<RiskFilePicDTO> requestDTOs);

	/**
	 * 删除违法违规识别图片固证文件信息
	 *
	 * @param deleteDTOs 删除请求DTO列表
	 * @return 删除结果
	 */
	ResponseResult<String> deleteRiskFilePic(List<RiskFilePicDeleteDTO> deleteDTOs);

	/**
	 * 添加或更新违法违规识别视频固证文件信息
	 *
	 * @param requestDTOs 请求DTO列表
	 * @return 操作结果
	 */
	ResponseResult<String> addOrUpdateRiskFileVideo(List<RiskFileVideoDTO> requestDTOs);

	/**
	 * 删除违法违规识别视频固证文件信息
	 *
	 * @param deleteDTOs 删除请求DTO列表
	 * @return 删除结果
	 */
	ResponseResult<String> deleteRiskFileVideo(List<RiskFileVideoDeleteDTO> deleteDTOs);

	/**
	 * 添加或更新违法违规处置证明文件信息
	 *
	 * @param requestDTOs 请求DTO列表
	 * @return 操作结果
	 */
	ResponseResult<String> addOrUpdateRiskFileHandle(List<RiskFileHandleDTO> requestDTOs);

	/**
	 * 删除违法违规处置证明文件信息
	 *
	 * @param deleteDTOs 删除请求DTO列表
	 * @return 删除结果
	 */
	ResponseResult<String> deleteRiskFileHandle(List<RiskFileHandleDeleteDTO> deleteDTOs);

	/**
	 * 添加或更新设备巡检结果反馈信息
	 *
	 * @param requestDTOs 请求DTO列表
	 * @return 操作结果
	 */
	ResponseResult<String> addOrUpdateDevIpqcResult(List<DevIpqcResultDTO> requestDTOs);

	/**
	 * 删除设备巡检结果反馈信息
	 *
	 * @param deleteDTOs 删除请求DTO列表
	 * @return 删除结果
	 */
	ResponseResult<String> deleteDevIpqcResult(List<DevIpqcResultDeleteDTO> deleteDTOs);

	/**
	 * 添加或更新服务方设备巡检记录信息
	 *
	 * @param requestDTOs 请求DTO列表
	 * @return 操作结果
	 */
	ResponseResult<String> addOrUpdateDevIpqcFwf(List<DevIpqcFwfDTO> requestDTOs);

	/**
	 * 删除服务方设备巡检记录信息
	 *
	 * @param deleteDTOs 删除请求DTO列表
	 * @return 删除结果
	 */
	ResponseResult<String> deleteDevIpqcFwf(List<DevIpqcFwfDeleteDTO> deleteDTOs);

	/**
	 * 查询省局设备巡检结果信息
	 *
	 * @param queryDTOs 查询请求DTO列表
	 * @return 巡检结果列表
	 */
	ResponseResult<List<DevIpqcQueryRespDTO>> queryDevIpqc(List<DevIpqcQueryDTO> queryDTOs);

	/**
	 * 根据设备ID查询推送详情
	 *
	 * @param equipmentId 设备ID
	 * @return 推送详情
	 */
	ResponseResult<PushDetailResp> getPushDetailByEquipmentId(Long equipmentId);
}
