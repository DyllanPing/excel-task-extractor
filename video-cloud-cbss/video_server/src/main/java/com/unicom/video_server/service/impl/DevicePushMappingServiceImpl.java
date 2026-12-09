package com.unicom.video_server.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.alibaba.excel.util.DateUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.converter.DeviceRequestConverter;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.mapper.DevicePushMappingMapper;
import com.unicom.video_server.service.IDevicePushMappingService;
import com.unicom.video_server.utils.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

/**
 * fileName: DevicePushMappingServiceImpl.java
 * @author caiguangzhou
 *     date: 2025年11月14日
 * description: 设备推送映射服务实现类
 */
@Service
@Slf4j
public class DevicePushMappingServiceImpl extends ServiceImpl<DevicePushMappingMapper, DevicePushMapping> implements IDevicePushMappingService {

	@Resource
	private DevicePushMappingMapper devicePushMappingMapper;

//	@Resource
//	private VideoEquipmentService videoEquipmentService;
	@Resource
	private DeviceRequestConverter deviceRequestConverter;

	@Override
    public DevicePushMapping getByInternalDeviceId(Long internalDeviceId) {
        return getOne(new LambdaQueryWrapper<DevicePushMapping>()
                .eq(DevicePushMapping::getInternalDeviceId, internalDeviceId));
    }

    @Override
    public DevicePushMapping getByPlatformTypeAndDeviceId(String platformType, String platformDeviceId) {
        return getOne(new LambdaQueryWrapper<DevicePushMapping>()
                .eq(DevicePushMapping::getPlatformType, platformType)
                .eq(DevicePushMapping::getPlatformDeviceId, platformDeviceId));
    }

    @Override
    public boolean removeByInternalDeviceId(Long internalDeviceId) {
        return remove(new LambdaQueryWrapper<DevicePushMapping>()
                .eq(DevicePushMapping::getInternalDeviceId, internalDeviceId));
    }

    @Override
    public DevicePushMapping getByPlatformTypeAndInternalDeviceId(String platformType, Long internalDeviceId) {
        return getOne(new LambdaQueryWrapper<DevicePushMapping>()
                .eq(DevicePushMapping::getPlatformType, platformType)
                .eq(DevicePushMapping::getInternalDeviceId, internalDeviceId));
    }

    @Override
    public boolean updatePushStatus(Long id, Integer pushStatus) {
        DevicePushMapping devicePushMapping = getById(id);
        if (devicePushMapping != null) {
            devicePushMapping.setPushStatus(pushStatus);
            devicePushMapping.setPushTime(new Date());
            devicePushMapping.setUpdateTime(new Date());
            return updateById(devicePushMapping);
        }
        return false;
    }

    @Override
    public int deleteByEnterpriseId(String enterpriseId) {
//        if (enterpriseId == null || enterpriseId.trim().isEmpty()) {
//            return 0;
//        }
//
//        // 获取企业下的所有视频设备
//        List<VideoEquipment> equipmentList = videoEquipmentService.getByEnterpriseId(enterpriseId);
//        if (equipmentList == null || equipmentList.isEmpty()) {
//            return 0;
//        }
//
//        // 提取内部设备ID
//        List<Long> internalDeviceIds = equipmentList.stream()
//                .map(VideoEquipment::getId)
//                .collect(Collectors.toList());
//
//		if (CollectionUtils.isEmpty(internalDeviceIds)) {
//			return 0;
//		}
//		// 查询已经推送的设备数据
//		List<DevicePushMapping> pushMappingList = devicePushMappingMapper.selectByInternalBatch(internalDeviceIds);
//		// 转换为平台数据删除请求,调用接口删除数据, 推送成功则DB逻辑删除,否则将推送状态设置为推送失败
//		// id集合
//		List<Long> idsToDelete = pushMappingList.stream().map(DevicePushMapping::getId).collect(Collectors.toList());
//        // 批量逻辑删除所有匹配的设备推送映射
//		boolean deleted = removeBatchByIds(idsToDelete);
//        return deleted ? 0 : internalDeviceIds.size();
		return 0;
    }

	@Override
	public void setMappingInfo(IPage<EquipmentCameraEntity> videoEquipmentIPage) {
//		if (videoEquipmentIPage.getRecords() == null || videoEquipmentIPage.getRecords().isEmpty()) {
//			return;
//		}
//		List<Long> internalDeviceIds = videoEquipmentIPage.getRecords().stream().map(VideoEquipment::getId).collect(Collectors.toList());
//		List<DevicePushMapping> pushMappingList = devicePushMappingMapper.selectByInternalBatch(internalDeviceIds);
//		// 平台设备id-推送设备数据的通道编码
//		Map<Long, String> idMappingChannelMap = pushMappingList.stream()
//			.collect(Collectors.toMap(
//				DevicePushMapping::getInternalDeviceId,  // Key：设备ID（原重复字段）
//				DevicePushMapping::getPlatformChannelId, // Value：渠道ID
//				(v1, v2) -> v1  // 重复时保留第一个值（v1是先出现的，v2是后出现的）
//			));
//
//		for (VideoEquipment videoEquipment : videoEquipmentIPage.getRecords()) {
//			String mappingChannelId = idMappingChannelMap.get(videoEquipment.getId());
//			if (mappingChannelId == null) { // 默认值'/'
//				videoEquipment.setMappingChannelId("/");
//			} else {
//				videoEquipment.setMappingChannelId(mappingChannelId);
//			}
//		}
	}

	@Override
	public int saveMappingData(List<EquipmentCameraEntity> cameraList) {
		if (CollectionUtils.isEmpty(cameraList)) {
			return 0;
		}
		List<DevicePushMapping> devicePushMappingList = deviceRequestConverter.convertMappingList(cameraList);
		if (CollectionUtils.isEmpty(devicePushMappingList)) {
			return 0;
		}
		boolean saved = this.saveBatch(devicePushMappingList);
		if (saved) {
			log.info("保存设备映射编码信息[{}]条", devicePushMappingList.size());
			return devicePushMappingList.size();
		}
		return 0;
	}

	@Override
	public DevicePushMapping findByChannelId(String channelId) {
		return devicePushMappingMapper.selectByPlatformChannelId(channelId);
	}

	@Override
	public void removeByInternalDeviceIds(List<String> equipmentIds) {
		Set<Long> deviceIds = new HashSet<>();
		for (String equipmentId : equipmentIds) {
			if (StringUtils.isEmpty(equipmentId)) {
				continue;
			}
			try {
				deviceIds.add(Long.parseLong(equipmentId));
			} catch (NumberFormatException e) {
				log.info("设备id[{}]转换失败", equipmentId);
			}
		}
		if (CollectionUtils.isEmpty(deviceIds)) {
			return;
		}
		List<DevicePushMapping> pushMappings = devicePushMappingMapper.selectByInternalBatch(deviceIds);
		List<Long> idsToDelete = pushMappings.stream().map(DevicePushMapping::getId).collect(Collectors.toList());
		boolean removed = removeByIds(idsToDelete);
		if (removed) {
			log.info("删除[{}]个设备的映射数据[{}]条成功", equipmentIds.size(), deviceIds.size());
		}else {
			log.info("删除[{}]个设备的映射数据失败", equipmentIds.size());
		}
	}

	@Override
	public void deleteBatchIdsWithRemark(List<Long> toDeleteIds, String remark) {
		if (CollectionUtil.isEmpty(toDeleteIds) || StringUtils.isEmpty(remark)) {
			return;
		}
		LambdaUpdateWrapper<DevicePushMapping> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.set(DevicePushMapping::getIsDeleted, Boolean.TRUE)
			.set(DevicePushMapping::getRemark, remark)
			.in(DevicePushMapping::getId, toDeleteIds);
		this.update(updateWrapper);
	}

//	@Override
//	public List<StreamingStatisticsDTO> exportStreamingStatistics() {
//		// 计算本周起始时间（上周日0点）和结束时间（今天0点）
//		DateTimeFormatter dtf = DateTimeFormatter.ofPattern(DateUtils.DATE_FORMAT_19);
//		LocalDate today = LocalDate.now();
//		LocalDate lastSunday = today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.SUNDAY));
//		LocalDateTime currentWeekStart = LocalDateTime.of(lastSunday, LocalTime.MIDNIGHT);
//		LocalDateTime currentWeekEnd = LocalDateTime.of(today, LocalTime.MIDNIGHT);
//
//		// 查询所有设备推送映射数据，按地市分组
//		log.info("查询 {} - {} 推流统计数据", currentWeekStart.format(dtf), currentWeekEnd.format(dtf));
//		return devicePushMappingMapper.getStreamingStatistics(currentWeekStart, currentWeekEnd);
//	}
}
