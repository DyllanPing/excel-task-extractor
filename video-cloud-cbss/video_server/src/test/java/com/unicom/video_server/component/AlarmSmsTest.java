package com.unicom.video_server.component;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.MessageUtils;
import com.unicom.utils.RedisComponent;
import com.unicom.video_server.dto.AiAlgorithmDTO;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.service.AiAlarmInfoService;
import com.unicom.video_server.service.AlarmSmsService;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 发送组件、存储与Redis均Mock，不连接Kafka、数据库或真实短信通道。 */
class AlarmSmsTest {
    @Test void sendsOwnerPhoneAndExactVariablesWithMaskedLog() throws Exception {
        UserMapper users = mock(UserMapper.class);
        MessageUtils messages = mock(MessageUtils.class);
        AlarmSmsService service = service(users, messages);
        when(users.getById(7L)).thenReturn(owner());
        when(messages.sendAlarmMessage(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        Logger logger = (Logger) LoggerFactory.getLogger(AlarmSmsService.class);
        ListAppender<ILoggingEvent> logs = new ListAppender<>(); logs.start(); logger.addAppender(logs);
        try {
            AiAlarmInfoEntity alarm = alarm();
            service.send(alarm, camera(), algorithm());
            verify(users).getById(7L);
            verify(messages).sendAlarmMessage("13800000001", "测试设备", "2026-10-15 10:20:30", "测试算法");
            String log = logs.list.get(0).getFormattedMessage();
            assertTrue(log.contains("receiver=138****0001")); assertTrue(log.contains("accepted=true"));
            assertFalse(log.contains("13800000001"));
            alarm.setAlarmTime(LocalDateTime.of(2027, 1, 1, 0, 2, 3));
            service.send(alarm, camera(), algorithm());
            verify(messages).sendAlarmMessage("13800000001", "测试设备", "2027-01-01 00:02:03", "测试算法");
        } finally { logger.detachAppender(logs); logs.stop(); }
    }

    @Test void invalidAlarmOwnerOrVariablesNeverSend() throws Exception {
        UserMapper users = mock(UserMapper.class);
        MessageUtils messages = mock(MessageUtils.class);
        AlarmSmsService service = service(users, messages);
        inject(service, "enabled", false); service.send(alarm(), camera(), algorithm());
        inject(service, "enabled", true);
        AiAlarmInfoEntity alarm = alarm(); alarm.setDeleteStatus(true); service.send(alarm, camera(), algorithm());
        alarm = alarm(); alarm.setMisreport(true); service.send(alarm, camera(), algorithm());
        alarm = alarm(); alarm.setConfirmMisreport(true); service.send(alarm, camera(), algorithm());
        EquipmentCameraEntity camera = camera(); camera.setUserId(null); service.send(alarm(), camera, algorithm());
        camera = camera(); camera.setName(" "); service.send(alarm(), camera, algorithm());
        AiAlgorithmDTO algorithm = algorithm(); algorithm.setAlgorithmName(null); service.send(alarm(), camera(), algorithm);
        alarm = alarm(); alarm.setAlarmTime(null); service.send(alarm, camera(), algorithm());
        verifyNoInteractions(users, messages);
        service.send(alarm(), camera(), algorithm()); // 账号不存在
        UserEntity owner = new UserEntity(); when(users.getById(7L)).thenReturn(owner);
        service.send(alarm(), camera(), algorithm()); // username为空
        owner.setUsername(AesEncryptUtil.aesEncrypt("account-without-phone"));
        service.send(alarm(), camera(), algorithm());
        owner.setUsername(owner().getUsername()); owner.setDeleteStatus(true);
        service.send(alarm(), camera(), algorithm());
        verifyNoInteractions(messages);
    }

    @Test void gatewayRejectionAndExceptionsDoNotEscapeOrLeakPhone() throws Exception {
        UserMapper users = mock(UserMapper.class);
        MessageUtils messages = mock(MessageUtils.class);
        AlarmSmsService service = service(users, messages);
        when(users.getById(7L)).thenReturn(owner());
        when(messages.sendAlarmMessage(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(false).thenThrow(new IllegalStateException("13800000001 secret response"));
        Logger logger = (Logger) LoggerFactory.getLogger(AlarmSmsService.class);
        ListAppender<ILoggingEvent> logs = new ListAppender<>(); logs.start(); logger.addAppender(logs);
        try {
            assertDoesNotThrow(() -> service.send(alarm(), camera(), algorithm()));
            assertDoesNotThrow(() -> service.send(alarm(), camera(), algorithm()));
            assertTrue(logs.list.get(0).getFormattedMessage().contains("accepted=false"));
            assertTrue(logs.list.get(1).getFormattedMessage().contains("errorType=IllegalStateException"));
            logs.list.forEach(log -> {
                assertFalse(log.getFormattedMessage().contains("13800000001"));
                assertNull(log.getThrowableProxy());
            });
            when(users.getById(7L)).thenThrow(new IllegalStateException("database unavailable"));
            assertDoesNotThrow(() -> service.send(alarm(), camera(), algorithm()));
            verify(messages, times(2)).sendAlarmMessage(anyString(), anyString(), anyString(), anyString());
        } finally { logger.detachAppender(logs); logs.stop(); }
    }

    @Test void onlySavedEffectiveAlarmsSendAndTaskSubmissionFailureDoesNotEscape() throws Exception {
        KafkaClient client = new KafkaClient();
        AiAlarmInfoService alarms = mock(AiAlarmInfoService.class);
        AlarmSmsService sms = mock(AlarmSmsService.class);
        RedisComponent redis = mock(RedisComponent.class);
        inject(client, "aiAlarmInfoService", alarms); inject(client, "alarmSmsService", sms); inject(client, "redisComponent", redis);
        when(alarms.save(any())).thenReturn(true);
        Method create = KafkaClient.class.getDeclaredMethod("createAlarm", Map.class, EquipmentCameraEntity.class, AiAlgorithmDTO.class);
        create.setAccessible(true);
        Map<String, Object> data = new HashMap<>(); data.put("filename", "test.jpg"); data.put("bucketName", "test");
        EquipmentCameraEntity camera = camera(); AiAlgorithmDTO algorithm = algorithm();
        doThrow(new IllegalStateException("executor rejected")).when(sms).send(any(), any(), any());
        assertDoesNotThrow(() -> create.invoke(client, data, camera, algorithm));
        org.mockito.InOrder order = inOrder(alarms, sms);
        order.verify(alarms).save(any()); order.verify(sms).send(any(), eq(camera), eq(algorithm));
        clearInvocations(sms);
        when(alarms.save(any())).thenReturn(false); create.invoke(client, data, camera, algorithm); verifyNoInteractions(sms);
        when(alarms.save(any())).thenReturn(true);
        algorithm.setIsNeedIntervalTime(true); algorithm.setFrequency(1);
        when(redis.hasKey(anyString())).thenReturn(false);
        create.invoke(client, data, camera, algorithm); verifyNoInteractions(sms);
        algorithm.setIsNeedIntervalTime(false);
        when(alarms.save(any())).thenThrow(new IllegalStateException("save failed"));
        assertThrows(InvocationTargetException.class, () -> create.invoke(client, data, camera, algorithm));
        verifyNoInteractions(sms);
    }

    @Configuration @EnableAsync(proxyTargetClass = true)
    static class AsyncConfig { }

    @Test void springProxyDefersSendingToExistingNamedExecutor() {
        UserMapper users = mock(UserMapper.class);
        MessageUtils messages = mock(MessageUtils.class);
        when(users.getById(7L)).thenReturn(owner());
        AtomicReference<Runnable> task = new AtomicReference<>();
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(AsyncConfig.class, AlarmSmsService.class);
            context.getBeanFactory().registerSingleton("userMapper", users);
            context.getBeanFactory().registerSingleton("messageUtils", messages);
            context.getBeanFactory().registerSingleton("taskSecondExecutor", (Executor) task::set);
            context.refresh();
            context.getBean(AlarmSmsService.class).send(alarm(), camera(), algorithm());
            verifyNoInteractions(users, messages);
            assertNotNull(task.get()); task.get().run();
            verify(messages).sendAlarmMessage("13800000001", "测试设备", "2026-10-15 10:20:30", "测试算法");
        }
    }

    private AlarmSmsService service(UserMapper users, MessageUtils messages) throws Exception {
        AlarmSmsService service = new AlarmSmsService();
        inject(service, "userMapper", users); inject(service, "messageUtils", messages); inject(service, "enabled", true);
        return service;
    }
    private AiAlarmInfoEntity alarm() {
        AiAlarmInfoEntity alarm = new AiAlarmInfoEntity(); alarm.setId(101L);
        alarm.setAlarmTime(LocalDateTime.of(2026, 10, 15, 10, 20, 30)); return alarm;
    }
    private UserEntity owner() {
        UserEntity owner = new UserEntity(); owner.setUsername(AesEncryptUtil.aesEncrypt("13800000001")); return owner;
    }
    private EquipmentCameraEntity camera() {
        EquipmentCameraEntity camera = new EquipmentCameraEntity(); camera.setId(30L); camera.setUserId(7L); camera.setName("测试设备"); return camera;
    }
    private AiAlgorithmDTO algorithm() {
        AiAlgorithmDTO algorithm = new AiAlgorithmDTO(); algorithm.setId(1); algorithm.setAlgorithmName("测试算法");
        algorithm.setAlgorithmCode("test"); algorithm.setIsNeedIntervalTime(false); return algorithm;
    }
    private void inject(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name); field.setAccessible(true); field.set(target, value);
    }
}
