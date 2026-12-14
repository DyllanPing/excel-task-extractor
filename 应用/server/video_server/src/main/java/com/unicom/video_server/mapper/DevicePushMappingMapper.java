package com.unicom.video_server.mapper;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.dto.PushStreamDeviceInfoDTO;
import com.unicom.video_server.dto.StreamingStatisticsDTO;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.enums.PushStatusEnum;
import com.unicom.video_server.utils.StringUtils;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 设备推送映射Mapper接口
 * @author caiguangzhou
 */
@Mapper
public interface DevicePushMappingMapper extends BaseMapper<DevicePushMapping> {

	/**
	 * 根据设备id查询已推送的数据
	 * @param internalDeviceIds
	 * @return
	 */
	default List<DevicePushMapping> selectByInternalBatch(Collection<Long> internalDeviceIds) {
		if (CollectionUtils.isEmpty(internalDeviceIds)) {
			return Collections.emptyList();
		}
		LambdaQueryWrapper<DevicePushMapping> wrapper = new LambdaQueryWrapper<>();
		wrapper.in(DevicePushMapping::getInternalDeviceId, internalDeviceIds);
		wrapper.eq(DevicePushMapping::getIsDeleted, 0);
		return selectList(wrapper);
	}

	/**
	 * 根据平台设备id查询映射表中未推送或者推送失败的数据
	 * @param deviceIds 平台设备id集合
	 * @return
	 */
	default List<DevicePushMapping> selectPushFailed(List<Long> deviceIds) {
		if (CollectionUtils.isEmpty(deviceIds)) {
			return Collections.emptyList();
		}
		LambdaQueryWrapper<DevicePushMapping> wrapper = new LambdaQueryWrapper<>();
		wrapper.in(DevicePushMapping::getInternalDeviceId, deviceIds);
		wrapper.eq(DevicePushMapping::getIsDeleted, 0);
		wrapper.in(DevicePushMapping::getPushStatus, PushStatusEnum.PUSH_FAILED.getCode());
		return selectList(wrapper);
	}

	/**
	 * 查询推送数据的通道编码的映射数据
	 * @param channelId
	 * @return
	 */
	default DevicePushMapping selectByPlatformChannelId(String channelId) {
		if (StringUtils.isEmpty(channelId)) {
			return null;
		}
		LambdaQueryWrapper<DevicePushMapping> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(DevicePushMapping::getPlatformChannelId, channelId);
		wrapper.eq(DevicePushMapping::getIsDeleted, 0);
		return selectOne(wrapper);
	}

	/**
	 * 根据平台设备id查询映射表中推送成功的数据
	 * @param deviceIds 平台设备id集合
	 * @return
	 */
	default List<DevicePushMapping> selectSuccessPushed(List<Long> deviceIds) {
		LambdaQueryWrapper<DevicePushMapping> wrapper = new LambdaQueryWrapper<>();
		wrapper.in(DevicePushMapping::getInternalDeviceId, deviceIds);
		wrapper.eq(DevicePushMapping::getIsDeleted, 0);
		wrapper.eq(DevicePushMapping::getPushStatus, PushStatusEnum.PUSHED.getCode());
		return selectList(wrapper);
	}

	/**
	 * 根据平台设备id查询映射表中推送状态的数据
	 * @param deviceIds 平台设备id集合
	 * @param pushStatus 推送状态 {@link PushStatusEnum#getCode()}
	 * @return
	 */
	default List<DevicePushMapping> selectByStatusAndIds(List<Long> deviceIds, Integer pushStatus) {
		if (!PushStatusEnum.isValidCode(pushStatus) || CollectionUtil.isEmpty(deviceIds)) {
			return new ArrayList<>();
		}
		LambdaQueryWrapper<DevicePushMapping> wrapper = new LambdaQueryWrapper<>();
		wrapper.in(DevicePushMapping::getInternalDeviceId, deviceIds);
		wrapper.eq(DevicePushMapping::getIsDeleted, 0);
		wrapper.eq(DevicePushMapping::getPushStatus, pushStatus);
		return selectList(wrapper);
	}

	/**
	 * 校验映射表中的通道编码是否唯一
	 * <p>{@link DevicePushMapping#getId()}不为空时,会排除当前数据</p>
	 * @param devicePushMapping
	 * @return
	 */
	default boolean checkUnique(DevicePushMapping devicePushMapping) {
		if (devicePushMapping == null) {
			return false;
		}
		if (StringUtils.isEmpty(devicePushMapping.getPlatformChannelId())) {
			return false;
		}
		LambdaQueryWrapper<DevicePushMapping> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(DevicePushMapping::getPlatformChannelId, devicePushMapping.getPlatformChannelId());
		wrapper.eq(DevicePushMapping::getIsDeleted, 0);
		return selectCount(wrapper) == 0;
	}

	/**
	 * 根据企业ID查询其设备最后一次推送成功时使用的许可证号
	 * @param enterpriseId 企业ID
	 * @return 最后一次推送成功的许可证号，若无推送记录则返回null
	 */
	@Select("SELECT dpm.lic_no " +
			"FROM mclz_device_push_mapping dpm " +
			"JOIN mclz_device d ON dpm.internal_device_id = d.id " +
			"WHERE d.enterprise_id = #{enterpriseId} " +
			"AND dpm.push_status = 1 " +
			"AND dpm.is_deleted = 0 " +
			"AND dpm.lic_no IS NOT NULL " +
			"ORDER BY dpm.push_time DESC " +
			"LIMIT 1")
	String selectLastPushedLicNoByEnterpriseId(Long enterpriseId);

	/**
	 * 获取推流统计信息，按地市分组
	 * TODO 是否按照许可证号统计企业数还是按照企业表的id计数
	 * @param currentWeekStart 本周开始时间
	 * @param currentWeekEnd 本周结束时间
	 * @return 推流统计信息列表
	 */
	List<StreamingStatisticsDTO> getStreamingStatistics(
			LocalDateTime currentWeekStart,
			LocalDateTime currentWeekEnd);


	/**
	 * 查询前一天推送的设备信息，包含企业信息
	 * @param previousDayStart 前一天开始时间
	 * @param previousDayEnd 前一天结束时间
	 * @return 推流设备信息列表
	 */
	List<PushStreamDeviceInfoDTO> selectPushDeviceInfo(
			@Param("previousDayStart") Date previousDayStart,
			@Param("previousDayEnd") Date previousDayEnd,
			@Param("aesKey") String aesKey);

	/**
	 * 查询每个设备最新的推送记录
	 * @return 设备推送映射列表
	 */
	@Select("SELECT " +
			"t.* " +
			"FROM (" +
			"SELECT " +
			"*, " +
			"ROW_NUMBER() OVER (" +
			"PARTITION BY internal_device_id " +
			"ORDER BY id DESC " +
			") AS row_num " +
			"FROM " +
			"mclz_device_push_mapping " +
			"WHERE " +
			"is_deleted = 0 " +
			"AND push_status = 1 " +
			") t " +
			"WHERE " +
			"t.row_num = 1")
	List<DevicePushMapping> selectLatestPushedDevices();

	String getResourceIdByEquipmentAndType(@Param("equipmentId") String equipmentId, @Param("pushType") String pushType);

	DevicePushMapping selectByPlatformTypeAndInternalDeviceId(@Param("platformType") String platformType, @Param("internalDeviceId") Long internalDeviceId);
}
