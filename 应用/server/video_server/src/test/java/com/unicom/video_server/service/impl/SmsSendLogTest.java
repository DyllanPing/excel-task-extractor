package com.unicom.video_server.service.impl;

import com.unicom.handler.ServiceException;
import com.unicom.utils.MessageUtils;
import com.unicom.utils.RedisComponent;
import com.unicom.video_server.entity.SmsSendLogEntity;
import com.unicom.video_server.mapper.SmsSendLogMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.Arrays;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 使用真实 Spring 事件与事务代理，网关、Redis、Mapper 均替身，无真实短信或数据库连接。 */
class SmsSendLogTest {
    private final SmsSendLogMapper mapper = mock(SmsSendLogMapper.class);
    private final RedisComponent redis = mock(RedisComponent.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private AnnotationConfigApplicationContext context;
    private MessageUtils messages;

    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    static class TransactionConfig {
    }

    @BeforeEach
    void setup() {
        when(mapper.insert(any())).thenReturn(1);
        when(transactions.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        context = new AnnotationConfigApplicationContext();
        context.register(TransactionConfig.class, SmsSendLogServiceImpl.class, MessageUtils.class);
        context.getBeanFactory().registerSingleton("smsSendLogMapper", mapper);
        context.getBeanFactory().registerSingleton("redisUtil", redis);
        context.getBeanFactory().registerSingleton("transactionManager", transactions);
        context.refresh();
        messages = context.getBean(MessageUtils.class);
    }

    @AfterEach
    void close() {
        context.close();
    }

    @Test
    void allRealEntrypointsRecordOneMaskedResultAndCommitIndependently() {
        try (MockedStatic<MessageUtils> gateway = mockStatic(MessageUtils.class, CALLS_REAL_METHODS)) {
            gateway.when(() -> MessageUtils.sendPostKeyVal(anyString(), anyString(), anyInt()))
                    .thenReturn("发送成功");
            assertTrue(messages.sendPhoneMessage("13800000001", "login:", "code:"));
            assertTrue(messages.sendUpdatePasswordMessage("13800000001", "password:", "code:"));
            assertTrue(messages.sendUpdatePhoneMessage("13800000001", "phone:", "code:"));
            assertTrue(messages.sendOpenAccountMessage("13800000001", "2026-10-28 10:00:00"));
            assertTrue(messages.sendAlarmMessage("13800000001", "测试设备", "2026-10-28 10:00:00", "测试算法"));
            Map<String, Object> variables = new HashMap<>();
            variables.put("arg1", "测试设备"); variables.put("arg2", "2026-10-28 10:00:00"); variables.put("arg3", "测试算法");
            gateway.verify(() -> MessageUtils.getSendBodyByTemplate("13800000001", variables, MessageUtils.TEMPLATE_ID_ALARM));
            gateway.verify(() -> MessageUtils.sendPostKeyVal(anyString(), anyString(), anyInt()), times(5));
        }
        ArgumentCaptor<SmsSendLogEntity> records = ArgumentCaptor.forClass(SmsSendLogEntity.class);
        verify(mapper, times(5)).insert(records.capture());
        List<String> templates = Arrays.asList(MessageUtils.TEMPLATE_ID_LOGIN,
                MessageUtils.TEMPLATE_ID_UPDATE_PASSWORD, MessageUtils.TEMPLATE_ID_UPDATE_PHONE,
                MessageUtils.TEMPLATE_ID_OPEN_ACCOUNT, MessageUtils.TEMPLATE_ID_ALARM);
        for (int i = 0; i < templates.size(); i++) {
            SmsSendLogEntity record = records.getAllValues().get(i);
            assertEquals(templates.get(i), record.getTemplateId());
            assertEquals("138****0001", record.getReceiver());
            assertEquals("ACCEPTED", record.getSendStatus());
            assertEquals("GATEWAY_ACCEPTED", record.getResultCode());
            assertNotNull(record.getSendTime());
        }
        verify(redis, times(3)).set(eq("code:13800000001"), anyString(), eq(180L));
        ArgumentCaptor<TransactionDefinition> definitions = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactions, times(5)).getTransaction(definitions.capture());
        definitions.getAllValues().forEach(definition ->
                assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW, definition.getPropagationBehavior()));
        verify(transactions, times(5)).commit(any());
    }

    @Test
    void rejectionEmptyResponseAndExceptionAreRecordedWithoutSavingVerificationCode() {
        IllegalStateException failure = new IllegalStateException("gateway unavailable");
        try (MockedStatic<MessageUtils> gateway = mockStatic(MessageUtils.class, CALLS_REAL_METHODS)) {
            gateway.when(() -> MessageUtils.sendPostKeyVal(anyString(), anyString(), anyInt()))
                    .thenReturn("网关拒绝", "").thenThrow(failure);
            assertFalse(messages.sendPhoneMessage("13800000001", "login:", "code:"));
            assertFalse(messages.sendPhoneMessage("13800000001", "login:", "code:"));
            assertSame(failure, assertThrows(IllegalStateException.class,
                    () -> messages.sendPhoneMessage("13800000001", "login:", "code:")));
        }
        ArgumentCaptor<SmsSendLogEntity> records = ArgumentCaptor.forClass(SmsSendLogEntity.class);
        verify(mapper, times(3)).insert(records.capture());
        assertEquals("FAILED", records.getAllValues().get(0).getSendStatus());
        assertEquals("GATEWAY_REJECTED", records.getAllValues().get(0).getResultCode());
        assertEquals("UNKNOWN", records.getAllValues().get(1).getSendStatus());
        assertEquals("EMPTY_RESPONSE", records.getAllValues().get(1).getResultCode());
        assertEquals("UNKNOWN", records.getAllValues().get(2).getSendStatus());
        assertEquals("SEND_EXCEPTION", records.getAllValues().get(2).getResultCode());
        verify(redis, never()).set(startsWith("code:"), any(), anyLong());
    }

    @Test
    void alarmRejectionEmptyResponseAndExceptionRecordOneAttemptEach() {
        try (MockedStatic<MessageUtils> gateway = mockStatic(MessageUtils.class, CALLS_REAL_METHODS)) {
            gateway.when(() -> MessageUtils.sendPostKeyVal(anyString(), anyString(), anyInt()))
                    .thenReturn("网关拒绝", "").thenThrow(new IllegalStateException("gateway unavailable"));
            assertFalse(messages.sendAlarmMessage("13800000001", "测试设备", "2026-10-28 10:00:00", "测试算法"));
            assertFalse(messages.sendAlarmMessage("13800000001", "测试设备", "2026-10-28 10:00:00", "测试算法"));
            assertThrows(IllegalStateException.class, () -> messages.sendAlarmMessage(
                    "13800000001", "测试设备", "2026-10-28 10:00:00", "测试算法"));
            gateway.verify(() -> MessageUtils.sendPostKeyVal(anyString(), anyString(), anyInt()), times(3));
        }
        ArgumentCaptor<SmsSendLogEntity> records = ArgumentCaptor.forClass(SmsSendLogEntity.class);
        verify(mapper, times(3)).insert(records.capture());
        assertEquals("GATEWAY_REJECTED", records.getAllValues().get(0).getResultCode());
        assertEquals("EMPTY_RESPONSE", records.getAllValues().get(1).getResultCode());
        assertEquals("SEND_EXCEPTION", records.getAllValues().get(2).getResultCode());
        records.getAllValues().forEach(record -> {
            assertEquals("138****0001", record.getReceiver());
            assertEquals(MessageUtils.TEMPLATE_ID_ALARM, record.getTemplateId());
        });
    }

    @Test
    void storageAndCommitFailureDoNotChangeGatewaySuccessOrVerificationCode() {
        when(mapper.insert(any())).thenThrow(new IllegalStateException("database unavailable"));
        try (MockedStatic<MessageUtils> gateway = mockStatic(MessageUtils.class, CALLS_REAL_METHODS)) {
            gateway.when(() -> MessageUtils.sendPostKeyVal(anyString(), anyString(), anyInt()))
                    .thenReturn("发送成功");
            assertTrue(messages.sendPhoneMessage("13800000001", "login:", "code:"));
            verify(transactions).rollback(any());
            doReturn(1).when(mapper).insert(any());
            doThrow(new IllegalStateException("commit failed")).when(transactions).commit(any());
            assertTrue(messages.sendOpenAccountMessage("13800000001", "2026-10-28 10:00:00"));
            assertTrue(messages.sendAlarmMessage("13800000001", "测试设备", "2026-10-28 10:00:00", "测试算法"));
        }
        verify(redis).set(eq("code:13800000001"), anyString(), eq(180L));
    }

    @Test
    void rateLimitDoesNotCreateAnAttempt() {
        when(redis.hasKey(anyString())).thenReturn(true);
        try (MockedStatic<MessageUtils> gateway = mockStatic(MessageUtils.class, CALLS_REAL_METHODS)) {
            assertThrows(ServiceException.class,
                    () -> messages.sendPhoneMessage("13800000001", "login:", "code:"));
            gateway.verify(() -> MessageUtils.sendPostKeyVal(anyString(), anyString(), anyInt()), never());
        }
        verifyNoInteractions(mapper, transactions);
    }
}
