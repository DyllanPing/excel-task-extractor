package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.unicom.handler.ServiceException;
import com.unicom.video_server.component.PlatformServer;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.AiConfigureDeviceDTO;
import com.unicom.video_server.dto.SyncElemeDeviceDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.AiDeviceConfigMapper;
import com.unicom.video_server.mapper.ElemePushRecordMapper;
import com.unicom.video_server.mapper.ResourceExpiryMapper;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import com.unicom.video_server.utils.meituan.BodyStr;
import okhttp3.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ResourceExpiryServiceTest {
    private final ResourceExpiryService service = new ResourceExpiryService();
    private final ResourceExpiryMapper expiry = mock(ResourceExpiryMapper.class);
    private final ResourcePackageMapper resources = mock(ResourcePackageMapper.class);
    private final ResourceExpiryLocalTxService local = mock(ResourceExpiryLocalTxService.class);
    private final ResourceExpiryLockService locks = mock(ResourceExpiryLockService.class);
    private final EquipmentCameraService cameras = mock(EquipmentCameraService.class);
    private final ResourcePackageService packages = mock(ResourcePackageService.class);
    private final ElemeService eleme = mock(ElemeService.class);
    private final AiDeviceConfigMapper configurations = mock(AiDeviceConfigMapper.class);
    private final VideoPlatformComponent video = mock(VideoPlatformComponent.class);
    private final PlatformServer hardware = mock(PlatformServer.class);
    private final ElemePushRecordMapper records = mock(ElemePushRecordMapper.class);
    private ResourceExpiryBindingEntity binding;
    private EquipmentCameraEntity camera;
    private ResourcePackageEntity resource;

    @BeforeEach void setup() throws Exception {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "p05-test"), EquipmentCameraEntity.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "p05-config-test"), AiDeviceConfigEntity.class);
        inject(service, "resourceExpiryMapper", expiry); inject(service, "resourcePackageMapper", resources);
        inject(service, "resourceExpiryLocalTxService", local); inject(service, "resourceExpiryLockService", locks);
        inject(service, "equipmentCameraService", cameras); inject(service, "resourcePackageService", packages);
        inject(service, "elemeService", eleme); inject(service, "aiDeviceConfigMapper", configurations);
        inject(service, "videoPlatformComponent", video); inject(service, "platformServer", hardware);
        inject(service, "elemePushRecordMapper", records);
        binding = new ResourceExpiryBindingEntity(); binding.setId(1L); binding.setResourceId(101L);
        binding.setEquipmentId(201L); binding.setResourceTypeId(10); binding.setDeleteStatus(1);
        binding.setDeleteMethod(1); binding.setExpireSyncStatus(0);
        camera = new EquipmentCameraEntity(); camera.setId(201L); camera.setDeviceId("P05-D201");
        camera.setChannelId("P05-C201"); camera.setUserId(401L); camera.setResourceId(106L);
        camera.setCreditCode("P05-CREDIT"); camera.setDeviceDesc("P05-DESC");
        resource = new ResourcePackageEntity(); resource.setId(101L); resource.setResourceType(2);
        when(expiry.listCandidates(eq(0L), any(), any(), anyBoolean())).thenReturn(Collections.singletonList(binding));
        when(expiry.listCandidates(eq(1L), any(), any(), anyBoolean())).thenReturn(Collections.emptyList());
        when(local.release(eq(binding), any())).thenReturn(binding);
        when(resources.selectById(101L)).thenReturn(resource);
        when(cameras.getById(201L)).thenReturn(camera);
        when(configurations.selectCount(any())).thenReturn(1);
        doAnswer(call -> { ((Runnable) call.getArgument(1)).run(); return null; }).when(locks).withDeviceLock(anyLong(), any());
        doAnswer(call -> { ((Runnable) call.getArgument(1)).run(); return null; }).when(local).complete(anyLong(), any());
    }

    @Test void disablesOnlyUnsupportedAlgorithmsAndPreservesCloudBinding() throws Exception {
        when(expiry.listExpiredAlgorithms(10)).thenReturn(Arrays.asList(algorithm(301), algorithm(302)));
        when(expiry.hasAlgorithmSupport(eq(201L), eq(302L), any(), any())).thenReturn(true);
        when(video.removeAiConfigByCodes(any())).thenReturn(response(200, "{\"code\":0}"));
        service.sweep(false);
        verify(configurations).updateIsStarted(201L, 301L, 0);
        verify(configurations, never()).updateIsStarted(eq(201L), eq(302L), anyInt());
        verify(configurations, never()).disableAllByEquipmentId(anyLong());
        assertEquals(Long.valueOf(106L), camera.getResourceId());
        verify(cameras, never()).updateById(any());
        verifyNoInteractions(packages, eleme);
    }

    @Test void otherValidPackagePreservesSharedAlgorithmWithoutExternalCall() {
        when(expiry.listExpiredAlgorithms(10)).thenReturn(Collections.singletonList(algorithm(301)));
        when(expiry.hasAlgorithmSupport(eq(201L), eq(301L), any(), any())).thenReturn(true);
        service.sweep(false);
        verifyNoInteractions(video, hardware, configurations, packages, eleme);
        verify(local).complete(eq(1L), any());
    }

    @Test void onlyConfiguredMaskIsClosedWithoutCallingUnconfiguredHumanCounting() throws Exception {
        AiAlgorithmEntity humanCounting = algorithm(18);
        humanCounting.setAlgorithmCode("people_counting");
        AiAlgorithmEntity mask = algorithm(35);
        mask.setAlgorithmCode("131");
        when(expiry.listExpiredAlgorithms(10)).thenReturn(Arrays.asList(algorithm(5), humanCounting, mask));
        when(configurations.selectCount(any())).thenAnswer(call -> {
            LambdaQueryWrapper<AiDeviceConfigEntity> query = call.getArgument(0);
            String sql = query.getSqlSegment();
            assertTrue(sql.contains("equipment_id ="));
            assertTrue(sql.contains("algorithm_id ="));
            assertTrue(sql.contains("delete_status ="));
            assertTrue(query.getParamNameValuePairs().containsValue(201L));
            assertTrue(query.getParamNameValuePairs().containsValue(0));
            return query.getParamNameValuePairs().containsValue(35L) ? 1 : 0;
        });
        when(video.removeAiConfigByCodes(any())).thenReturn(response(200, "{\"code\":0}"));

        service.sweep(false);

        ArgumentCaptor<AiConfigureDeviceDTO> request = ArgumentCaptor.forClass(AiConfigureDeviceDTO.class);
        verify(video).removeAiConfigByCodes(request.capture());
        assertEquals(Collections.singletonList("131"), request.getValue().getAlgorithmCodes());
        verifyNoInteractions(hardware);
        verify(configurations).updateIsStarted(201L, 35L, 0);
        verify(local).complete(eq(1L), any());
        verify(local, never()).fail(anyLong(), anyString());
    }

    @Test void missingOrDeletedConfigurationsFinishWithoutExternalCalls() {
        when(expiry.listExpiredAlgorithms(10)).thenReturn(Collections.singletonList(algorithm(301)));
        when(configurations.selectCount(any())).thenReturn(0);

        service.sweep(false);

        verifyNoInteractions(video, hardware);
        verify(configurations, never()).updateIsStarted(anyLong(), anyLong(), anyInt());
        verify(local).complete(eq(1L), any());
        verify(local, never()).fail(anyLong(), anyString());
    }

    @Test void http200BusinessFailurePersistsRetryWithoutMarkingDisabled() throws Exception {
        when(expiry.listExpiredAlgorithms(10)).thenReturn(Collections.singletonList(algorithm(301)));
        when(video.removeAiConfigByCodes(any())).thenReturn(response(200, "{\"code\":500,\"token\":\"secret\"}"));
        service.sweep(false);
        verify(local).fail(eq(1L), argThat(s -> s.contains("ServiceException") && !s.contains("secret")));
        verify(local, never()).complete(any(), any());
        verify(configurations, never()).updateIsStarted(anyLong(), anyLong(), anyInt());
    }

    @Test void httpFailureCannotBeTreatedAsBusinessSuccess() throws Exception {
        when(expiry.listExpiredAlgorithms(10)).thenReturn(Collections.singletonList(algorithm(301)));
        when(video.removeAiConfigByCodes(any())).thenReturn(response(503, "{\"code\":0}"));
        service.sweep(false);
        verify(local).fail(eq(1L), anyString());
        verify(local, never()).complete(any(), any());
    }

    @Test void unknownPlatformDoesNotReleaseOrCallCancelApis() throws Exception {
        push(4);
        service.sweep(false);
        verify(local, never()).release(any(), any());
        verify(local, never()).fail(anyLong(), anyString());
        verifyNoInteractions(packages, eleme);
        verify(cameras, never()).unbindMeituanDevice(any(), any(), any());
    }

    @Test void cityCancelReusesExistingApiEvenWhenAnotherPackageIsValid() {
        push(1);
        service.sweep(false);
        verify(packages).cancelDevicePushAndRelease("101", 201L, 401L, true, true);
        verify(local, never()).release(any(), any());
        verify(expiry, never()).hasPushSupport(any(), any(), any(), any());
    }

    @Test void alreadyReleasedPushBindingIsNotCancelledAgain() throws Exception {
        push(1);
        binding.setDeleteStatus(1);
        service.sweep(false);
        verifyNoInteractions(packages, eleme);
        verify(cameras, never()).unbindMeituanDevice(any(), any(), any());
        verify(local).complete(eq(1L), any());
        verify(local, never()).release(any(), any());
    }

    @Test void cityCancelFailureStaysInsideExistingApi() {
        push(1);
        doThrow(new ServiceException("safe")).when(packages).cancelDevicePushAndRelease(any(), any(), any(), anyBoolean(), anyBoolean());
        service.sweep(false);
        verify(local, never()).fail(anyLong(), anyString());
        verify(local, never()).release(any(), any());
    }

    @Test void meituanCancelReusesUnbindApiAndDoesNotReleaseQuotaInTask() throws Exception {
        push(2);
        service.sweep(false);
        ArgumentCaptor<BodyStr> body = ArgumentCaptor.forClass(BodyStr.class);
        verify(cameras).unbindMeituanDevice(body.capture(), eq("101"), eq(true));
        assertEquals(Integer.valueOf(2), body.getValue().getSyncMode());
        assertEquals("P05-D201", body.getValue().getDeviceCode());
        assertEquals("P05-C201", body.getValue().getChannelNo());
        assertEquals("P05-CREDIT", body.getValue().getSociallyUniformNum());
        assertEquals("P05-DESC", body.getValue().getDeviceDesc());
        verify(local, never()).release(any(), any());
        verify(resources, never()).updateUsedCountById(any(), anyInt());
    }

    @Test void taobaoCancelReusesExistingSyncApi() throws Exception {
        push(3);
        ElemePushRecord record = new ElemePushRecord(); record.setResourceId(999L);
        record.setLicenseNo("P05-LICENSE"); record.setSubType(0);
        when(records.getPushLic(201L)).thenReturn(record);
        service.sweep(false);
        ArgumentCaptor<SyncElemeDeviceDTO> dto = ArgumentCaptor.forClass(SyncElemeDeviceDTO.class);
        verify(eleme).syncShopVideoDevices(dto.capture());
        assertEquals("3", dto.getValue().getOperateType());
        assertEquals(Boolean.TRUE, dto.getValue().getIsExpired());
        assertEquals(Long.valueOf(101L), dto.getValue().getResourceId());
        assertEquals(Long.valueOf(201L), dto.getValue().getEquipmentCameraId());
        assertEquals("P05-LICENSE", dto.getValue().getLicenseNo());
        assertEquals("0", dto.getValue().getSubType());
        verify(local, never()).release(any(), any());
        verify(resources, never()).updateUsedCountById(any(), anyInt());
    }

    @Test void taobaoWithoutLicenseUsesCameraCreditCode() throws Exception {
        push(3);
        camera.setTaobaoCreditCode("P05-TAOBAO");
        when(records.getPushLic(201L)).thenReturn(null);
        service.sweep(false);
        ArgumentCaptor<SyncElemeDeviceDTO> dto = ArgumentCaptor.forClass(SyncElemeDeviceDTO.class);
        verify(eleme).syncShopVideoDevices(dto.capture());
        assertEquals("P05-TAOBAO", dto.getValue().getLicenseNo());
        assertNull(dto.getValue().getSubType());
    }

    @Test void completedOrChangedCandidateDoesNotCallExternal() throws Exception {
        when(local.release(eq(binding), any())).thenReturn(null);
        service.sweep(true);
        verifyNoInteractions(video, hardware, packages, eleme, configurations);
        verify(cameras, never()).unbindMeituanDevice(any(), any(), any());
    }

    @Test void busyTaskLockSkipsReleaseAndExternalWork() {
        doNothing().when(locks).withDeviceLock(eq(201L), any());
        service.sweep(false);
        verifyNoInteractions(local, video, hardware, packages, eleme);
    }

    @Test void sweeperUsesShanghaiDayRegardlessOfJvmDefault() {
        TimeZone previous = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Honolulu"));
            when(local.release(eq(binding), any())).thenReturn(null);
            service.sweep(false);
            ArgumentCaptor<LocalDateTime> start = ArgumentCaptor.forClass(LocalDateTime.class);
            ArgumentCaptor<LocalDateTime> now = ArgumentCaptor.forClass(LocalDateTime.class);
            verify(expiry).listCandidates(eq(0L), start.capture(), now.capture(), eq(false));
            assertEquals(now.getValue().toLocalDate().atStartOfDay(), start.getValue());
            assertTrue(java.time.Duration.between(now.getValue(), LocalDateTime.now(ResourceExpiryService.BUSINESS_ZONE)).abs().getSeconds() < 10);
        } finally { TimeZone.setDefault(previous); }
    }

    private void push(int type) {
        resource.setResourceType(3);
        binding.setResourceTypeId(null);
        binding.setPushType(type);
        binding.setDeleteStatus(0);
    }
    private AiAlgorithmEntity algorithm(int id) { AiAlgorithmEntity a = new AiAlgorithmEntity(); a.setId(id); a.setAlgorithmCode("P05-A" + id); return a; }
    private Response response(int status, String body) { return new Response.Builder().request(new Request.Builder().url("http://example.test/").build())
            .protocol(Protocol.HTTP_1_1).code(status).message("P05-mock").body(ResponseBody.create(MediaType.parse("application/json"), body)).build(); }
    static void inject(Object target, String name, Object value) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            try { Field field = type.getDeclaredField(name); field.setAccessible(true); field.set(target, value); return; }
            catch (NoSuchFieldException e) { type = type.getSuperclass(); }
        }
        throw new NoSuchFieldException(name);
    }
}
