package com.unicom.video_server.service.impl;

import com.unicom.handler.ServiceException;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.converter.DeviceRequestConverter;
import com.unicom.video_server.dto.DeviceDeleteReq;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.mapper.DevicePushMappingMapper;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.IDevicePushMappingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PushCancellationTransactionTest {
    private RegulatoryPlatformDataServiceImpl service;
    private final EquipmentCameraService cameras = mock(EquipmentCameraService.class);
    private final DevicePushMappingMapper mappings = mock(DevicePushMappingMapper.class);
    private final IDevicePushMappingService mappingService = mock(IDevicePushMappingService.class);
    private final DeviceRequestConverter converter = mock(DeviceRequestConverter.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final AtomicBoolean activeTransaction = new AtomicBoolean();
    private final DevicePushMapping mapping = new DevicePushMapping();

    @BeforeEach void setup() throws Exception {
        service = spy(new RegulatoryPlatformDataServiceImpl());
        inject("equipmentCameraService", cameras);
        inject("devicePushMappingMapper", mappings);
        inject("devicePushMappingService", mappingService);
        inject("deviceRequestConverter", converter);
        // 全部外部调用使用替身；编码删除的空响应走原日志补偿分支。
        inject("apiAuthServiceImpl", mock(ApiAuthServiceImpl.class));
        inject("restTemplate", mock(RestTemplate.class));
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(30L);
        when(cameras.list(any())).thenReturn(Collections.singletonList(camera));
        mapping.setId(40L);
        mapping.setInternalDeviceId(30L);
        when(mappings.selectByInternalBatch(anyList())).thenReturn(Collections.singletonList(mapping));
        when(converter.convertDeleteDTOs(anyList())).thenReturn(Collections.emptyList());
        doAnswer(call -> {
            assertFalse(activeTransaction.get(), "外部请求不应处于本地事务中");
            return ResponseResult.success("mock external success");
        }).when(service).deleteMonitorDeviceInfo(anyList());
        doAnswer(call -> {
            assertFalse(activeTransaction.get(), "国标取消不应处于本地事务中");
            return ResponseResult.success("mock cascade success");
        }).when(service).removeGbCascade(anyList(), any(), any(), anyString());
        when(transactions.getTransaction(any())).thenAnswer(call -> {
            activeTransaction.set(true);
            return new SimpleTransactionStatus();
        });
        doAnswer(call -> { activeTransaction.set(false); return null; }).when(transactions).commit(any());
        doAnswer(call -> { activeTransaction.set(false); return null; }).when(transactions).rollback(any());
    }

    @Test void originalEntryStillDeletesMappingsAndReturnsSuccess() {
        ResponseResult<String> result = service.deleteDeviceInfoBatch(request(), null);
        assertTrue(result.isSuccess());
        verify(mappings).deleteBatchIds(Collections.singletonList(40L));
        verify(cameras).updatePushStatusByIds(eq(Collections.singletonList(30L)), anyInt());
        verifyNoInteractions(transactions);
    }

    @Test void mappingAndResourceWritesRunAfterExternalCallsInOneTransaction() {
        when(mappings.deleteBatchIds(anyCollection())).thenAnswer(call -> {
            assertTrue(activeTransaction.get());
            return 1;
        });
        AtomicBoolean resourceWritten = new AtomicBoolean();
        ResponseResult<String> result = service.deleteDeviceInfoBatch(request(), null,
                localDeletion -> new TransactionTemplate(transactions).execute(status -> {
                    localDeletion.run();
                    assertTrue(activeTransaction.get());
                    resourceWritten.set(true);
                    return null;
                }));
        assertTrue(result.isSuccess());
        assertTrue(resourceWritten.get());
        verify(transactions).commit(any());
        verify(transactions, never()).rollback(any());
    }

    @Test void quotaFailureRollsBackTheTransactionContainingMappingDeletion() {
        when(mappings.deleteBatchIds(anyCollection())).thenAnswer(call -> {
            assertTrue(activeTransaction.get());
            return 1;
        });
        assertThrows(ServiceException.class, () -> service.deleteDeviceInfoBatch(request(), null,
                localDeletion -> new TransactionTemplate(transactions).execute(status -> {
                    localDeletion.run();
                    throw new ServiceException("mock quota update failed");
                })));
        verify(mappings).deleteBatchIds(Collections.singletonList(40L));
        verify(transactions).rollback(any());
        verify(transactions, never()).commit(any());
    }

    @Test void externalFailurePreservesFailureAuditAndSkipsSuccessTransaction() {
        doReturn(ResponseResult.error("mock external failure")).when(service).deleteMonitorDeviceInfo(anyList());
        AtomicBoolean called = new AtomicBoolean();
        ResponseResult<String> result = service.deleteDeviceInfoBatch(request(), null, local -> called.set(true));
        assertFalse(result.isSuccess());
        assertFalse(called.get());
        verify(mappingService).updateBatchById(Collections.singletonList(mapping));
        verify(mappings, never()).deleteBatchIds(anyCollection());
        verify(cameras, never()).updatePushStatusByIds(anyList(), anyInt());
    }

    @Test void noPushedDeviceOrMappingStillRunsResourceTransactionOnce() {
        for (boolean hasDevice : new boolean[]{false, true}) {
            when(cameras.list(any())).thenReturn(hasDevice
                    ? Collections.singletonList(new EquipmentCameraEntity()) : Collections.emptyList());
            when(mappings.selectByInternalBatch(anyList())).thenReturn(Collections.emptyList());
            AtomicInteger calls = new AtomicInteger();
            assertTrue(service.deleteDeviceInfoBatch(request(), null, local -> {
                calls.incrementAndGet();
                local.run();
            }).isSuccess());
            assertEquals(1, calls.get());
        }
        verify(mappings, never()).deleteBatchIds(anyCollection());
    }

    private DeviceDeleteReq request() {
        DeviceDeleteReq value = new DeviceDeleteReq();
        value.setIds(Collections.singletonList(30L));
        value.setDelLogic(false);
        return value;
    }

    private void inject(String name, Object value) throws Exception {
        Field field = RegulatoryPlatformDataServiceImpl.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(service, value);
    }
}
