package com.unicom.video_server.service;

import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.MessageUtils;
import com.unicom.video_server.dto.AiAlgorithmDTO;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.format.DateTimeFormatter;

/** 已保存有效告警的短信通知，发送异常不影响告警主流程。 */
@Slf4j
@Service
public class AlarmSmsService {
    @Resource private UserMapper userMapper;
    @Resource private MessageUtils messageUtils;
    @Value("${alarm.sms.enabled:true}")
    private boolean enabled;

    @Async("taskSecondExecutor")
    public void send(AiAlarmInfoEntity alarm, EquipmentCameraEntity camera, AiAlgorithmDTO algorithm) {
        if (!enabled || alarm.isDeleteStatus() || alarm.isMisreport() || alarm.isConfirmMisreport()) return;
        try {
            if (camera.getUserId() == null || StringUtils.isBlank(camera.getName())
                    || alarm.getAlarmTime() == null || StringUtils.isBlank(algorithm.getAlgorithmName())) return;
            UserEntity owner = userMapper.getById(camera.getUserId());
            if (owner == null || owner.isDeleteStatus() || StringUtils.isBlank(owner.getUsername())) return;
            // 手机号位于设备所属账号的加密username，不接受告警请求指定收件人。
            String phone = AesEncryptUtil.aesDecrypt(owner.getUsername());
            if (phone == null || !phone.matches("1[0-9]{10}")) return;
            // ponytail: 复用现有线程池；不自动重试，避免网关已受理但超时后重复发送。
            boolean accepted = messageUtils.sendAlarmMessage(phone, camera.getName(),
                    alarm.getAlarmTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    algorithm.getAlgorithmName());
            log.info("告警短信网关结果 alarmId={}, receiver={}, accepted={}", alarm.getId(),
                    MessageUtils.maskPhoneMiddleFour(phone), accepted);
        } catch (Exception exception) {
            // 网关异常可能包含手机号，只记录错误类型，不记录原始响应或异常消息。
            log.warn("告警短信失败，不影响告警 alarmId={}, errorType={}",
                    alarm.getId(), exception.getClass().getSimpleName());
        }
    }
}
