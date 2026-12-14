package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.enums.AlarmPushMethodEnum;
import com.unicom.video_server.enums.AlarmPushStatusEnum;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.service.*;
import com.unicom.video_server.task.AlarmPushAsyncTask;
import com.unicom.video_server.vo.PushConfigVO;
import com.unicom.video_server.vo.SupervisorAlarmVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理员/地市AI预警管理Service实现
 */
@Slf4j
@Service
public class SupervisorAlarmServiceImpl implements SupervisorAlarmService {

    @Resource
    private AiAlarmInfoMapper aiAlarmInfoMapper;

    @Resource
    private AlarmPushConfigMapper alarmPushConfigMapper;

    @Resource
    private AlarmPushConfigService alarmPushConfigService;

    @Resource
    private AlarmPushLogService alarmPushLogService;

    @Resource
    private AiDeviceConfigService aiDeviceConfigService;

    @Resource
    private DevicePushMappingMapper devicePushMappingMapper;

    @Resource
    private AiAlarmInfoService aiAlarmInfoService;

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    @Resource
    private RegionService regionService;

    @Resource
    private AlarmPushAsyncTask alarmPushAsyncTask;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public IPage<SupervisorAlarmVO> pageSupervisorAlarm(SupervisorAlarmQueryDTO dto, UserInfo currentUser) {
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, dto.getRegionId());
        LocalDateTime startTime = dto.getStartTime() != null ? LocalDateTime.parse(dto.getStartTime(), FORMATTER) : null;
        LocalDateTime endTime = dto.getEndTime() != null ? LocalDateTime.parse(dto.getEndTime(), FORMATTER) : null;
        return aiAlarmInfoMapper.pageSupervisorAlarm(
                new Page<>(dto.getPageNum(), dto.getPageSize()),
                regionIds, dto.getEquipmentName(), dto.getAlgorithmId(),
                dto.getPushStatus(), startTime, endTime, dto.getAlarmStatus());
    }

    @Override
    @Transactional
    public void pushAlarm(SupervisorAlarmPushDTO dto, UserInfo currentUser) {
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, null);
        for (Long alarmId : dto.getAlarmIds()) {
            AiAlarmInfoEntity alarm = aiAlarmInfoService.getById(alarmId);
            if (alarm == null || alarm.isDeleteStatus()) {
                throw new ServiceException("预警不存在或已删除");
            }
            EquipmentCameraEntity camera = equipmentCameraMapper.selectById(alarm.getEquipmentId());
            if (camera == null) {
                throw new ServiceException("设备不存在");
            }
            if (regionIds != null && !regionIds.contains(camera.getAreaCode())) {
                throw new ServiceException("无权操作该区域下的预警");
            }
            alarm.setPushStatus(AlarmPushStatusEnum.PUSHING.getCode());
            aiAlarmInfoService.updateById(alarm);
            alarmPushAsyncTask.pushToSupervisor(alarmId);
        }
    }

    @Override
    @Transactional
    public void deleteAlarm(SupervisorAlarmDeleteDTO dto, UserInfo currentUser) {
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, null);
        for (Long alarmId : dto.getAlarmIds()) {
            AiAlarmInfoEntity alarm = aiAlarmInfoService.getById(alarmId);
            if (alarm == null || alarm.isDeleteStatus()) {
                throw new ServiceException("预警不存在或已删除");
            }
            EquipmentCameraEntity camera = equipmentCameraMapper.selectById(alarm.getEquipmentId());
            if (camera == null) {
                throw new ServiceException("设备不存在");
            }
            if (regionIds != null && !regionIds.contains(camera.getAreaCode())) {
                throw new ServiceException("无权操作该区域下的预警");
            }
            alarm.setDeleteStatus(true);
            alarm.setDeleteSyncStatus(1);
            aiAlarmInfoService.updateById(alarm);
            alarmPushAsyncTask.deleteSyncToSupervisor(alarmId);
        }
    }

    @Override
    @Transactional
    public void retryPush(SupervisorAlarmRetryDTO dto, UserInfo currentUser) {
        AiAlarmInfoEntity alarm = aiAlarmInfoService.getById(dto.getAlarmId());
        if (alarm == null || alarm.isDeleteStatus()) {
            throw new ServiceException("预警不存在或已删除");
        }
        checkAlarmPermission(alarm, currentUser);
        alarm.setPushStatus(AlarmPushStatusEnum.PUSHING.getCode());
        aiAlarmInfoService.updateById(alarm);
        alarmPushAsyncTask.pushToSupervisor(dto.getAlarmId());
    }

    @Override
    @Transactional
    public void retryDeleteSync(SupervisorAlarmRetryDTO dto, UserInfo currentUser) {
        AiAlarmInfoEntity alarm = aiAlarmInfoService.getById(dto.getAlarmId());
        if (alarm == null || !alarm.isDeleteStatus()) {
            throw new ServiceException("预警不存在或未被删除");
        }
        checkAlarmPermission(alarm, currentUser);
        alarm.setDeleteSyncStatus(1);
        aiAlarmInfoService.updateById(alarm);
        alarmPushAsyncTask.deleteSyncToSupervisor(dto.getAlarmId());
    }

    @Override
    public void exportAlarm(SupervisorAlarmQueryDTO dto, HttpServletResponse response, UserInfo currentUser) {
        // 不分页导出，直接查询所有数据
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, dto.getRegionId());
        LocalDateTime startTime = dto.getStartTime() != null ? LocalDateTime.parse(dto.getStartTime(), FORMATTER) : null;
        LocalDateTime endTime = dto.getEndTime() != null ? LocalDateTime.parse(dto.getEndTime(), FORMATTER) : null;
        IPage<SupervisorAlarmVO> page = aiAlarmInfoMapper.pageSupervisorAlarm(
                new Page<>(1, 10000),
                regionIds, dto.getEquipmentName(), dto.getAlgorithmId(),
                dto.getPushStatus(), startTime, endTime, dto.getAlarmStatus());
        try {
            com.unicom.video_server.utils.ExcelUtil.exportSimpleExcel(
                    response, page.getRecords(), SupervisorAlarmVO.class, "AI预警报表", "预警明细");
        } catch (Exception e) {
            log.error("导出Excel失败", e);
            throw new ServiceException("导出失败");
        }
    }

    @Override
    public IPage<PushConfigVO> pagePushConfig(PushConfigQueryDTO dto, UserInfo currentUser) {
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, dto.getRegionId());
        return alarmPushConfigMapper.pagePushConfig(
                new Page<>(dto.getPageNum(), dto.getPageSize()),
                regionIds, dto.getEquipmentName(), dto.getAlgorithmId(), dto.getPushMethod());
    }

    @Override
    @Transactional
    public void updatePushMethod(PushConfigUpdateDTO dto, UserInfo currentUser) {
        if (dto.getConfigs() != null && !dto.getConfigs().isEmpty()) {
            for (PushConfigUpdateDTO.ConfigItem item : dto.getConfigs()) {
                updateSinglePushMethod(item.getEquipmentId(), item.getAlgorithmId(), item.getPushMethod(), currentUser);
            }
        } else if (dto.getEquipmentId() != null && dto.getAlgorithmId() != null) {
            updateSinglePushMethod(dto.getEquipmentId(), dto.getAlgorithmId(), dto.getPushMethod(), currentUser);
        } else {
            throw new ServiceException("请指定设备ID和算法ID");
        }
    }

    private void updateSinglePushMethod(Long equipmentId, Integer algorithmId, Integer pushMethod, UserInfo currentUser) {
        if (!AlarmPushMethodEnum.IMMEDIATE.getCode().equals(pushMethod)
                && !AlarmPushMethodEnum.MANUAL.getCode().equals(pushMethod)) {
            throw new ServiceException("无效的推送方式");
        }

        // 校验设备已推送市监局
        DevicePushMapping mapping = devicePushMappingMapper.selectOne(
                new LambdaQueryWrapper<DevicePushMapping>()
                        .eq(DevicePushMapping::getInternalDeviceId, equipmentId)
                        .eq(DevicePushMapping::getPushStatus, 1)
                        .eq(DevicePushMapping::getIsDeleted, 0));
        if (mapping == null) {
            throw new ServiceException("该设备尚未推送市监局，不可配置推送方式");
        }

        // 校验设备已配置该算法
        LambdaQueryWrapper<AiDeviceConfigEntity> adcWrapper = new LambdaQueryWrapper<>();
        adcWrapper.eq(AiDeviceConfigEntity::getEquipmentId, equipmentId);
        adcWrapper.eq(AiDeviceConfigEntity::getAlgorithmId, algorithmId);
        adcWrapper.eq(AiDeviceConfigEntity::getDeleteStatus, 0);
        AiDeviceConfigEntity deviceConfig = aiDeviceConfigService.getOne(adcWrapper);
        if (deviceConfig == null) {
            throw new ServiceException("该设备尚未配置该算法，不可配置推送方式");
        }

        // 区域权限校验
        EquipmentCameraEntity camera = equipmentCameraMapper.selectById(equipmentId);
        if (camera != null) {
            List<String> regionIds = resolveRegionIdsForQuery(currentUser, null);
            if (regionIds != null && !regionIds.contains(camera.getAreaCode())) {
                throw new ServiceException("无权操作该区域下的设备");
            }
        }

        // 保存或更新配置
        AlarmPushConfigEntity config = alarmPushConfigService.getByEquipmentAndAlgorithm(equipmentId, algorithmId);
        if (config == null) {
            config = new AlarmPushConfigEntity();
            config.setEquipmentId(equipmentId);
            config.setAlgorithmId(algorithmId);
            config.setPushMethod(pushMethod);
            config.setCreateUser(currentUser.getId());
            alarmPushConfigService.save(config);
        } else {
            config.setPushMethod(pushMethod);
            config.setUpdateUser(currentUser.getId());
            alarmPushConfigService.updateById(config);
        }

        // 同步更新该设备+算法下未推送告警的pushMethod
        LambdaQueryWrapper<AiAlarmInfoEntity> alarmWrapper = new LambdaQueryWrapper<>();
        alarmWrapper.eq(AiAlarmInfoEntity::getEquipmentId, equipmentId);
        alarmWrapper.eq(AiAlarmInfoEntity::getAlgorithmId, algorithmId);
        alarmWrapper.eq(AiAlarmInfoEntity::isDeleteStatus, false);
        alarmWrapper.in(AiAlarmInfoEntity::getPushStatus,
                AlarmPushStatusEnum.PENDING.getCode(), AlarmPushStatusEnum.PUSH_FAILED.getCode());
        List<AiAlarmInfoEntity> alarms = aiAlarmInfoService.list(alarmWrapper);
        for (AiAlarmInfoEntity alarm : alarms) {
            alarm.setPushMethod(pushMethod);
            aiAlarmInfoService.updateById(alarm);
        }

        log.info("推送方式配置变更: equipmentId={}, algorithmId={}, pushMethod={}, operator={}",
                equipmentId, algorithmId, pushMethod, currentUser.getId());
    }

    private void checkAlarmPermission(AiAlarmInfoEntity alarm, UserInfo currentUser) {
        EquipmentCameraEntity camera = equipmentCameraMapper.selectById(alarm.getEquipmentId());
        if (camera == null) {
            throw new ServiceException("设备不存在");
        }
        List<String> regionIds = resolveRegionIdsForQuery(currentUser, null);
        if (regionIds != null && !regionIds.contains(camera.getAreaCode())) {
            throw new ServiceException("无权操作该区域下的预警");
        }
    }

    private List<String> resolveRegionIdsForQuery(UserInfo currentUser, String queryRegionId) {
        if (queryRegionId != null && !queryRegionId.isEmpty()) {
            return resolveChildRegionIds(queryRegionId);
        }
        if (SessionUserUtils.isAdmin()) {
            return null;
        }
        Integer isCityAccount = currentUser.getIsCityAccount();
        if (isCityAccount != null && isCityAccount == 1 && currentUser.getRegionId() != null) {
            return resolveChildRegionIds(currentUser.getRegionId());
        }
        // 区县管理员：仅自身区县
        if (currentUser.getRegionId() != null) {
            return resolveChildRegionIds(currentUser.getRegionId());
        }
        return null;
    }

    private List<String> resolveChildRegionIds(String regionId) {
        List<String> variants = regionService.getRegionIdVariantsForMatch(regionId);
        List<String> allIds = new ArrayList<>(variants);
        List<RegionEntity> children = regionService.list(
                new LambdaQueryWrapper<RegionEntity>().in(RegionEntity::getPid, variants));
        allIds.addAll(children.stream().map(RegionEntity::getId).collect(Collectors.toList()));
        List<String> padded = allIds.stream()
                .filter(id -> id != null && id.length() == 4)
                .map(id -> id + "00")
                .collect(Collectors.toList());
        allIds.addAll(padded);
        return allIds;
    }
}
