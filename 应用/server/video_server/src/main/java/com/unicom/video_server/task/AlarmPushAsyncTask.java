package com.unicom.video_server.task;

import com.unicom.utils.OssUtil;
import com.unicom.video_server.constant.ApiUrlConstants;
import com.unicom.video_server.dto.RiskFilePicDTO;
import com.unicom.video_server.dto.RiskIdentityInfoDTO;
import com.unicom.video_server.dto.RiskIdentityInfoDeleteDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.enums.AlarmPushLogTypeEnum;
import com.unicom.video_server.enums.AlarmPushStatusEnum;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.service.*;
import com.unicom.video_server.service.impl.ApiAuthServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * AI预警异步推送/删除同步到市监局任务
 */
@Slf4j
@Component
public class AlarmPushAsyncTask {

    @Resource
    private AiAlarmInfoService aiAlarmInfoService;

    @Resource
    private AiAlgorithmService aiAlgorithmService;

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    @Resource
    private AlarmPushLogService alarmPushLogService;

    @Resource
    private ApiAuthServiceImpl apiAuthServiceImpl;

    @Resource
    private IDevicePushMappingService devicePushMappingService;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_RETRY = 3;
    private static final int[] RETRY_DELAYS = {5000, 15000, 30000};

    @Async
    public void pushToSupervisor(Long alarmId) {
        log.info("开始异步推送AI预警到市监局, alarmId={}", alarmId);
        AiAlarmInfoEntity alarm = aiAlarmInfoService.getById(alarmId);
        if (alarm == null) {
            log.warn("预警不存在, alarmId={}", alarmId);
            return;
        }

        AlarmPushLogEntity pushLog = createLog(alarmId, AlarmPushLogTypeEnum.PUSH.getCode());
        alarmPushLogService.save(pushLog);

        for (int i = 0; i < MAX_RETRY; i++) {
            try {
                RiskIdentityInfoDTO riskDTO = buildRiskIdentityInfo(alarm);
                Map<String, Object> requestBody = new HashMap<>();
                requestBody.put("data", Collections.singletonList(riskDTO));

                log.info("推送AI预警请求: {}", riskDTO);
                ResponseEntity<String> response = apiAuthServiceImpl.postApi(
                        ApiUrlConstants.ADD_UPDATE_RISK_IDENTITY_INFO, requestBody, String.class);

                if (response.getStatusCode().is2xxSuccessful()) {
                    alarm.setPushStatus(AlarmPushStatusEnum.PUSH_SUCCESS.getCode());
                    alarm.setSyncStatus(1);
                    aiAlarmInfoService.updateById(alarm);

                    pushLog.setPushStatus(2);
                    pushLog.setPushTime(new Date());
                    pushLog.setResponseBody(response.getBody());
                    alarmPushLogService.updateById(pushLog);

                    // 推送图片固证
                    pushRiskFilePic(alarm, riskDTO);
                    log.info("AI预警推送成功, alarmId={}", alarmId);
                    return;
                } else {
                    log.warn("AI预警推送失败, alarmId={}, status={}", alarmId, response.getStatusCode());
                    pushLog.setResponseBody(response.getBody());
                }
            } catch (Exception e) {
                log.error("AI预警推送异常, alarmId={}, retry={}", alarmId, i, e);
                pushLog.setErrorMessage(e.getMessage());
            }

            if (i < MAX_RETRY - 1) {
                try {
                    Thread.sleep(RETRY_DELAYS[i]);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    break;
                }
                pushLog.setRetryCount(i + 1);
            }
        }

        // 最终失败
        alarm.setPushStatus(AlarmPushStatusEnum.PUSH_FAILED.getCode());
        aiAlarmInfoService.updateById(alarm);
        pushLog.setPushStatus(3);
        pushLog.setRetryCount(MAX_RETRY);
        pushLog.setPushTime(new Date());
        alarmPushLogService.updateById(pushLog);
        log.error("AI预警推送最终失败, alarmId={}", alarmId);
    }

    @Async
    public void deleteSyncToSupervisor(Long alarmId) {
        log.info("开始异步删除同步AI预警到市监局, alarmId={}", alarmId);
        AiAlarmInfoEntity alarm = aiAlarmInfoService.getById(alarmId);
        if (alarm == null) {
            log.warn("预警不存在, alarmId={}", alarmId);
            return;
        }

        AlarmPushLogEntity pushLog = createLog(alarmId, AlarmPushLogTypeEnum.DELETE_SYNC.getCode());
        alarmPushLogService.save(pushLog);

        EquipmentCameraEntity camera = equipmentCameraMapper.selectById(alarm.getEquipmentId());
        if (camera == null) {
            alarm.setDeleteSyncStatus(3);
            aiAlarmInfoService.updateById(alarm);
            pushLog.setPushStatus(3);
            pushLog.setErrorMessage("设备不存在");
            pushLog.setPushTime(new Date());
            alarmPushLogService.updateById(pushLog);
            return;
        }

        DevicePushMapping mapping = devicePushMappingService.getByInternalDeviceId(camera.getId());
        if (mapping == null) {
            alarm.setDeleteSyncStatus(3);
            aiAlarmInfoService.updateById(alarm);
            pushLog.setPushStatus(3);
            pushLog.setErrorMessage("设备市监局映射不存在");
            pushLog.setPushTime(new Date());
            alarmPushLogService.updateById(pushLog);
            return;
        }

        for (int i = 0; i < MAX_RETRY; i++) {
            try {
                RiskIdentityInfoDeleteDTO deleteDTO = new RiskIdentityInfoDeleteDTO();
                deleteDTO.setRiskID(String.valueOf(alarmId));
                deleteDTO.setDevID(mapping.getPlatformDeviceId());
                deleteDTO.setChannelID(mapping.getPlatformChannelId());

                Map<String, Object> requestBody = new HashMap<>();
                requestBody.put("data", Collections.singletonList(deleteDTO));

                ResponseEntity<String> response = apiAuthServiceImpl.postApi(
                        ApiUrlConstants.DELETE_RISK_IDENTITY_INFO, requestBody, String.class);

                if (response.getStatusCode().is2xxSuccessful()) {
                    alarm.setDeleteSyncStatus(2);
                    aiAlarmInfoService.updateById(alarm);

                    pushLog.setPushStatus(2);
                    pushLog.setPushTime(new Date());
                    pushLog.setResponseBody(response.getBody());
                    alarmPushLogService.updateById(pushLog);
                    log.info("AI预警删除同步成功, alarmId={}", alarmId);
                    return;
                } else {
                    pushLog.setResponseBody(response.getBody());
                }
            } catch (Exception e) {
                log.error("AI预警删除同步异常, alarmId={}, retry={}", alarmId, i, e);
                pushLog.setErrorMessage(e.getMessage());
            }

            if (i < MAX_RETRY - 1) {
                try {
                    Thread.sleep(RETRY_DELAYS[i]);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    break;
                }
                pushLog.setRetryCount(i + 1);
            }
        }

        alarm.setDeleteSyncStatus(3);
        aiAlarmInfoService.updateById(alarm);
        pushLog.setPushStatus(3);
        pushLog.setRetryCount(MAX_RETRY);
        pushLog.setPushTime(new Date());
        alarmPushLogService.updateById(pushLog);
        log.error("AI预警删除同步最终失败, alarmId={}", alarmId);
    }

    private RiskIdentityInfoDTO buildRiskIdentityInfo(AiAlarmInfoEntity alarm) {
        EquipmentCameraEntity camera = equipmentCameraMapper.selectById(alarm.getEquipmentId());
        AiAlgorithmEntity algorithm = aiAlgorithmService.getById(alarm.getAlgorithmId());

        DevicePushMapping mapping = devicePushMappingService.getByInternalDeviceId(camera.getId());

        RiskIdentityInfoDTO dto = new RiskIdentityInfoDTO();
        dto.setRiskID(String.valueOf(alarm.getId()));
        dto.setDevID(mapping != null ? mapping.getPlatformDeviceId() : "");
        dto.setChannelID(mapping != null ? mapping.getPlatformChannelId() : "");
        dto.setUnisCID(camera.getCreditCode() != null ? camera.getCreditCode() : "");
        dto.setLicNo(mapping != null && mapping.getLicNo() != null ? mapping.getLicNo() : "");
//        dto.setRiskTypeCode(algorithm != null && algorithm.getAlgorithmCode() != null ? algorithm.getAlgorithmCode() : "");
        dto.setRiskTypeCode("0001001");
        String memo = "";
        if (alarm.getAlarmContent() != null && !alarm.getAlarmContent().isEmpty()) {
            memo = alarm.getAlarmContent();
        } else if (algorithm != null && algorithm.getAlgorithmName() != null) {
            memo = algorithm.getAlgorithmName() + "告警";
        }
        dto.setRiskTypeMemo(memo.isEmpty() ? (algorithm != null ? algorithm.getAlgorithmName() : "告警") : memo);
        dto.setIdentifyTime(alarm.getAlarmTime() != null ? alarm.getAlarmTime().format(FORMATTER) : "");
        dto.setTimestamp(LocalDateTime.now().format(FORMATTER));
        return dto;
    }

    private void pushRiskFilePic(AiAlarmInfoEntity alarm, RiskIdentityInfoDTO riskDTO) {
        try {
            EquipmentCameraEntity camera = equipmentCameraMapper.selectById(alarm.getEquipmentId());
            String picUrl = OssUtil.getObjectUrl(alarm.getImageName(), alarm.getBucketName());

            RiskFilePicDTO picDTO = new RiskFilePicDTO();
            picDTO.setGzID("GZ" + alarm.getId());
            picDTO.setRiskID(riskDTO.getRiskID());
            picDTO.setDevID(riskDTO.getDevID());
            picDTO.setChannelID(riskDTO.getChannelID());
            picDTO.setUnisCID(riskDTO.getUnisCID());
            picDTO.setLicNo(riskDTO.getLicNo());
            picDTO.setFileName(alarm.getImageName());
            picDTO.setFileFormat("1"); // jpg
            picDTO.setPicFilePath("https://obs-hncs.cucloud.cn/video-standard/%E5%AE%89%E5%85%A8%E5%B8%BD_43010100492007018201_43011101581314000031_1784009034159.jpg");

            // ESIG为违法违规图片概要值，取告警内容描述
            String esig = alarm.getAlarmContent();
            if (esig == null || esig.isEmpty()) {
                AiAlgorithmEntity algorithm = aiAlgorithmService.getById(alarm.getAlgorithmId());
                esig = algorithm != null ? algorithm.getAlgorithmName() : "";
            }
            picDTO.setESIG(esig);

            picDTO.setTimestamp(LocalDateTime.now().format(FORMATTER));

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("data", Collections.singletonList(picDTO));

            apiAuthServiceImpl.postApi(ApiUrlConstants.ADD_UPDATE_RISK_FILE_PIC, requestBody, String.class);
            log.info("图片固证推送完成, alarmId={}", alarm.getId());
        } catch (Exception e) {
            log.error("图片固证推送失败, alarmId={}", alarm.getId(), e);
        }
    }

    private AlarmPushLogEntity createLog(Long alarmId, Integer logType) {
        AlarmPushLogEntity log = new AlarmPushLogEntity();
        log.setAlarmId(alarmId);
        log.setLogType(logType);
        log.setPushStatus(1);
        log.setRetryCount(0);
        log.setCreateTime(new Date());
        return log;
    }
}
