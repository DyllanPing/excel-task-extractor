package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.unicom.handler.ServiceException;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.MeiTuanComponent;
import com.unicom.video_server.controller.EquipmentCameraController;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.mapper.DeviceResourceMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.utils.meituan.BodyStr;
import okhttp3.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.io.IOException;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MeituanUnbindTest {
    private final EquipmentCameraServiceImpl service = new EquipmentCameraServiceImpl();
    private final EquipmentCameraMapper cameras = mock(EquipmentCameraMapper.class);
    private final DeviceResourceMapper bindings = mock(DeviceResourceMapper.class);
    private final ResourcePackageMapper resources = mock(ResourcePackageMapper.class);
    private final ResourcePackageServiceImpl packages = mock(ResourcePackageServiceImpl.class);
    private final MeiTuanComponent meituan = mock(MeiTuanComponent.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final AtomicBoolean activeTransaction = new AtomicBoolean();
    private final EquipmentCameraEntity camera = new EquipmentCameraEntity();
    private final ResourcePackageEntity resource = new ResourcePackageEntity();
    private ResponseBody responseBody;

    @BeforeEach
    void setup() throws Exception {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), EquipmentCameraEntity.class);
        ReflectionTestUtils.setField(service, "equipmentCameraMapper", cameras);
        ReflectionTestUtils.setField(service, "deviceResourceMapper", bindings);
        ReflectionTestUtils.setField(service, "resourcePackageMapper", resources);
        ReflectionTestUtils.setField(service, "resourcePackageService", packages);
        ReflectionTestUtils.setField(service, "meiTuanComponent", meituan);
        ReflectionTestUtils.setField(service, "transactionManager", transactions);
        camera.setId(30L);
        camera.setUserId(7L);
        camera.setDeviceId("device");
        camera.setChannelId("channel");
        camera.setDeleteStatus(false);
        camera.setIsMeituan(true);
        resource.setId(20L);
        resource.setUserId(7L);
        resource.setResourceType(3);
        resource.setDeleteStatus(0);
        when(cameras.getEquipmentByDeviceIdChannlId("device", "channel")).thenReturn(camera);
        when(packages.getById(20L)).thenReturn(resource);
        when(resources.lockForBinding(20L)).thenReturn(resource);
        when(cameras.lockMeituanDevice(30L)).thenReturn(camera);
        when(bindings.getResourceIdByEquipmentIdForPush(30L, 2)).thenReturn(20L);
        when(bindings.deleteByEquipmentIdsAndResourceIdPushWithMethod(anyList(), eq(20L), anyInt(), eq(2)))
                .thenAnswer(call -> { assertTrue(activeTransaction.get()); return 1; });
        when(resources.updateUsedCountById(20L, -1))
                .thenAnswer(call -> { assertTrue(activeTransaction.get()); return 1; });
        when(cameras.update(isNull(), any()))
                .thenAnswer(call -> { assertTrue(activeTransaction.get()); return 1; });
        when(transactions.getTransaction(any())).thenAnswer(call -> {
            activeTransaction.set(true);
            return new SimpleTransactionStatus();
        });
        doAnswer(call -> { activeTransaction.set(false); return null; }).when(transactions).commit(any());
        doAnswer(call -> { activeTransaction.set(false); return null; }).when(transactions).rollback(any());
        respond(200, "{\"code\":0,\"data\":\"解绑成功\"}");
    }

    @Test
    void normalSuccessCommitsBindingQuotaAndFlagTogether() throws Exception {
        ResponseResult<String> result = service.unbindMeituanDevice(body(), "20", false);
        assertTrue(result.isSuccess());
        assertEquals("解绑成功", result.getData());
        verify(bindings).deleteByEquipmentIdsAndResourceIdPushWithMethod(Collections.singletonList(30L), 20L, 0, 2);
        verify(resources).updateUsedCountById(20L, -1);
        verify(cameras).update(isNull(), any());
        verify(transactions).commit(any());
        verify(responseBody).close();
    }

    @Test
    void absentRecordInMsgDataOrMessageAlsoCompletesLocalUnbind() throws Exception {
        for (String field : new String[]{"msg", "data", "message"}) {
            for (int httpStatus : new int[]{200, 500}) {
                respond(httpStatus, "{\"code\":500,\"" + field + "\":\"找不到相关同步记录\"}");
                assertTrue(service.unbindMeituanDevice(body(), "20", true).isSuccess());
                verify(responseBody).close();
            }
        }
        verify(bindings, times(6)).deleteByEquipmentIdsAndResourceIdPushWithMethod(Collections.singletonList(30L), 20L, 1, 2);
        verify(transactions, times(6)).commit(any());
    }

    @Test
    void retryDoesNotReleaseQuotaTwice() throws Exception {
        when(bindings.deleteByEquipmentIdsAndResourceIdPushWithMethod(anyList(), eq(20L), eq(0), eq(2))).thenReturn(1, 0);
        assertTrue(service.unbindMeituanDevice(body(), "20", false).isSuccess());
        when(bindings.getResourceIdByEquipmentIdForPush(30L, 2)).thenReturn(null);
        camera.setIsMeituan(false);
        respond(200, "{\"code\":500,\"msg\":\"找不到相关同步记录\"}");
        assertTrue(service.unbindMeituanDevice(body(), "20", false).isSuccess());
        verify(resources, times(1)).updateUsedCountById(20L, -1);
        verify(cameras, times(1)).update(isNull(), any());
    }

    @Test
    void otherBusinessAndHttpErrorsNeverChangeLocalState() throws Exception {
        for (String message : new String[]{"签名错误", "暂时找不到相关同步记录，请稍后重试"}) {
            respond(200, "{\"code\":500,\"msg\":\"" + message + "\"}");
            assertFalse(service.unbindMeituanDevice(body(), "20", false).isSuccess());
            verify(responseBody).close();
        }
        respond(500, "{\"code\":0}");
        assertFalse(service.unbindMeituanDevice(body(), "20", false).isSuccess());
        verifyNoInteractions(transactions);
        verify(bindings, never()).deleteByEquipmentIdsAndResourceIdPushWithMethod(anyList(), anyLong(), anyInt(), anyInt());
        verify(cameras, never()).update(isNull(), any());
    }

    @Test
    void malformedResponseMissingCodeAndTimeoutCannotBecomeSuccess() throws Exception {
        respond(200, "{\"message\":\"找不到相关同步记录\"}");
        assertFalse(service.unbindMeituanDevice(body(), "20", false).isSuccess());
        respond(200, "not-json");
        assertThrows(IOException.class, () -> service.unbindMeituanDevice(body(), "20", false));
        verify(responseBody).close();
        when(meituan.syncUnbind(any())).thenThrow(new IOException("timeout"));
        assertThrows(IOException.class, () -> service.unbindMeituanDevice(body(), "20", false));
        verifyNoInteractions(transactions);
    }

    @Test
    void invalidResourceOrMismatchedBindingFailsBeforeExternalRequest() {
        when(bindings.getResourceIdByEquipmentIdForPush(30L, 2)).thenReturn(21L);
        assertThrows(ServiceException.class, () -> service.unbindMeituanDevice(body(), "20", false));
        when(bindings.getResourceIdByEquipmentIdForPush(30L, 2)).thenReturn(20L);
        resource.setResourceType(1);
        assertThrows(ServiceException.class, () -> service.unbindMeituanDevice(body(), "20", false));
        resource.setResourceType(3);
        resource.setUserId(8L);
        assertThrows(ServiceException.class, () -> service.unbindMeituanDevice(body(), "20", false));
        assertThrows(ServiceException.class, () -> service.unbindMeituanDevice(body(), "", false));
        assertThrows(ServiceException.class, () -> service.unbindMeituanDevice(null, "20", false));
        verifyNoInteractions(meituan, transactions);
    }

    @Test
    void localQuotaOrFlagFailureRollsBackAndCanBeRetried() throws Exception {
        doReturn(0).when(resources).updateUsedCountById(20L, -1);
        assertThrows(ServiceException.class, () -> service.unbindMeituanDevice(body(), "20", false));
        verify(transactions).rollback(any());
        verify(cameras, never()).update(isNull(), any());
        doReturn(1).when(resources).updateUsedCountById(20L, -1);
        doReturn(0).when(cameras).update(isNull(), any());
        respond(200, "{\"code\":500,\"msg\":\"找不到相关同步记录\"}");
        assertThrows(ServiceException.class, () -> service.unbindMeituanDevice(body(), "20", false));
        verify(transactions, times(2)).rollback(any());
        verify(transactions, never()).commit(any());
        doReturn(1).when(cameras).update(isNull(), any());
        respond(200, "{\"code\":500,\"msg\":\"找不到相关同步记录\"}");
        assertTrue(service.unbindMeituanDevice(body(), "20", false).isSuccess());
        verify(transactions).commit(any());
    }

    @Test
    void bindingMovedDuringExternalRequestIsNotRemoved() {
        when(bindings.getResourceIdByEquipmentIdForPush(30L, 2)).thenReturn(20L, 21L);
        assertThrows(ServiceException.class, () -> service.unbindMeituanDevice(body(), "20", false));
        verify(bindings, never()).deleteByEquipmentIdsAndResourceIdPushWithMethod(anyList(), anyLong(), anyInt(), anyInt());
        verify(transactions).rollback(any());
    }

    @Test
    void httpEntryChecksDeviceAndDelegatesWithPermissionCheckDisabled() throws Exception {
        EquipmentCameraController controller = new EquipmentCameraController();
        EquipmentCameraService cameraService = mock(EquipmentCameraService.class);
        ResourcePackageService resourceService = mock(ResourcePackageService.class);
        ReflectionTestUtils.setField(controller, "equipmentCameraService", cameraService);
        ReflectionTestUtils.setField(controller, "resourcePackageService", resourceService);
        when(cameraService.findByDeviceIdChannlId("device", "channel")).thenReturn(camera);
        BodyStr request = body();
        when(cameraService.unbindMeituanDevice(request, "20", true)).thenReturn(ResponseResult.success("done"));
        assertTrue(controller.syncUnbind(request, "20", true).isSuccess());
        verifyNoInteractions(resourceService);
        when(cameraService.findByDeviceIdChannlId("device", "channel")).thenReturn(null);
        assertThrows(ServiceException.class, () -> controller.syncUnbind(request, "20", true));
        verify(cameraService, times(1)).unbindMeituanDevice(request, "20", true);
    }

    private BodyStr body() {
        BodyStr body = new BodyStr();
        body.setSyncMode(2);
        body.setDeviceCode("device");
        body.setChannelNo("channel");
        return body;
    }

    private void respond(int httpStatus, String json) throws Exception {
        responseBody = spy(ResponseBody.create(MediaType.parse("application/json"), json));
        Response response = new Response.Builder().request(new Request.Builder().url("https://example.com/unbind").build())
                .protocol(Protocol.HTTP_1_1).code(httpStatus).message("test").body(responseBody).build();
        doAnswer(call -> { assertFalse(activeTransaction.get()); return response; }).when(meituan).syncUnbind(any());
    }
}
