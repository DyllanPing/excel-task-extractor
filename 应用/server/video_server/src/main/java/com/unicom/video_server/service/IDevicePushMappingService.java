package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.StreamingStatisticsDTO;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.entity.EquipmentCameraEntity;

import java.util.List;

/**
 * 设备推送映射服务接口
 * <p>
 * 该接口提供设备推送映射相关的增删改查操作，用于管理内部设备与外部平台设备之间的映射关系。
 * 主要用于视频监控系统的设备同步和推送功能。
 * </p>
 *
 * @author caiguangzhou
 * @date 2025年11月14日
 */
public interface IDevicePushMappingService extends IService<DevicePushMapping> {

    /**
     * 根据内部设备ID查询设备推送映射
     *
     * @param internalDeviceId 内部设备ID
     * @return 设备推送映射
     */
    DevicePushMapping getByInternalDeviceId(Long internalDeviceId);

    /**
     * 根据平台类型和外部平台设备ID查询设备推送映射
     *
     * @param platformType 平台类型
     * @param platformDeviceId 外部平台设备ID
     * @return 设备推送映射
     */
    DevicePushMapping getByPlatformTypeAndDeviceId(String platformType, String platformDeviceId);

    /**
     * 根据内部设备ID删除设备推送映射
     *
     * @param internalDeviceId 内部设备ID
     * @return 删除结果
     */
    boolean removeByInternalDeviceId(Long internalDeviceId);

    /**
     * 根据平台类型和内部设备ID查询设备推送映射
     *
     * @param platformType 平台类型
     * @param internalDeviceId 内部设备ID
     * @return 设备推送映射
     */
    DevicePushMapping getByPlatformTypeAndInternalDeviceId(String platformType, Long internalDeviceId);

    /**
     * 更新设备推送映射状态
     *
     * @param id         映射ID
     * @param pushStatus 推送状态
     * @return 是否更新成功
     */
    boolean updatePushStatus(Long id, Integer pushStatus);

    /**
     * 根据企业ID逻辑删除所有相关的设备推送数据
     *
     * @param enterpriseId 企业ID
     * @return 删除的记录数量
     */
    int deleteByEnterpriseId(String enterpriseId);

	/**
	 * 利旧数据-设置映射编号信息
	 * @param videoEquipmentIPage 设备信息分页结果
	 */
    void setMappingInfo(IPage<EquipmentCameraEntity> videoEquipmentIPage);

	/**
	 * @param cameraList 设备列表
	 * <p>设备的通道编码已符合省市场监督管理局规范,无须再次生成</p>
	 * @return 保存的数据量
	 */
    int saveMappingData(List<EquipmentCameraEntity> cameraList);

	/**
	 * <p>
	 * 通过通道ID查找对应的设备推送映射信息，用于根据视频通道定位设备映射关系。
	 * </p>
	 *
	 * @param channelId 通道ID
	 * @return 设备推送映射对象，如果未找到则返回null
	 */
	DevicePushMapping findByChannelId(String channelId);

	/**
	 * <p>
	 * 根据提供的内部设备ID列表批量删除对应的推送映射数据，
	 * 用于批量清理设备映射关系。
	 * </p>
	 *
	 * @param equipmentIds 内部设备ID集合
	 */
	void removeByInternalDeviceIds(List<String> equipmentIds);

    /**
     * 批量删除映射记录并添加备注
     * <p>
     * 批量删除指定ID的映射记录，并在删除时添加备注信息，
     * 用于记录删除原因或操作说明。
     * </p>
     *
     * @param toDeleteIds 需要删除的映射记录ID列表
     * @param remark      删除备注信息
     */
    void deleteBatchIdsWithRemark(List<Long> toDeleteIds, String remark);

    /**
     * 导出推流统计信息，按地市分组
     * <p>
     * 包括本周推流企业数、本周推流路数、累计推流企业数、累计推流路数
     * 本周定义为从上周日到今天的前一天
     * </p>
     *
     * @return 推流统计信息列表
     */
//    List<StreamingStatisticsDTO> exportStreamingStatistics();
}
