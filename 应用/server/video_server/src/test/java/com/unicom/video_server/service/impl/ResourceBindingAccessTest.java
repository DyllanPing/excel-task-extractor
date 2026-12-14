package com.unicom.video_server.service.impl;

import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.controller.ResourceController;
import com.unicom.video_server.dto.BindDeviceDTO;
import com.unicom.video_server.dto.UnbindDeviceDTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.ResourcePackageTypeDTO;
import com.unicom.video_server.service.*;
import com.unicom.video_server.vo.BindableDeviceVO;
import org.junit.jupiter.api.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.mockito.MockedStatic;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.lang.reflect.Field;
import java.io.InputStream;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ResourceBindingAccessTest {
    private ResourcePackageService service;
    private final ResourcePackageMapper resources = mock(ResourcePackageMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final RegionService regions = mock(RegionService.class);
    private final EquipmentCameraService cameras = mock(EquipmentCameraService.class);
    private final DeviceResourceService relations = mock(DeviceResourceService.class);
    private final AiDeviceConfigService configs = mock(AiDeviceConfigService.class);
    private final IRegulatoryPlatformDataService push = mock(IRegulatoryPlatformDataService.class);
    private final CbssOrderInfoService orders = mock(CbssOrderInfoService.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final EquipmentCameraMapper cameraMapper = mock(EquipmentCameraMapper.class);
    private final VideoPlatformComponent video = mock(VideoPlatformComponent.class);
    private MockedStatic<SessionUserUtils> session;
    private UserEntity actor;
    private ResourcePackageEntity resource;
    private EquipmentCameraEntity camera;

    @BeforeEach void setup() throws Exception {
        ResourcePackageServiceImpl target = new ResourcePackageServiceImpl();
        inject(target, "baseMapper", resources);
        inject(target, "resourcePackageMapper", resources);
        inject(target, "userMapper", users);
        inject(target, "regionService", regions);
        inject(target, "equipmentCameraService", cameras);
        inject(target, "deviceResourceService", relations);
        inject(target, "aiDeviceConfigService", configs);
        inject(target, "regulatoryPlatformDataService", push);
        inject(target, "cbssOrderInfoService", orders);
        inject(target, "transactionManager", transactions);
        inject(target, "equipmentCameraMapper", cameraMapper);
        inject(target, "videoPlatformComponent", video);
        when(transactions.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        ProxyFactory factory = new ProxyFactory(target);
        factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
        service = (ResourcePackageService) factory.getProxy();
        session = mockStatic(SessionUserUtils.class);
        UserInfo info = new UserInfo();
        info.setId(7L);
        info.setIsCityAccount(2);
        session.when(SessionUserUtils::getUser).thenReturn(info);
        actor = user(7L, "4301", 1);
        when(users.getById(7L)).thenReturn(actor);
        when(users.getById(10L)).thenReturn(user(10L, "430101", 0));
        when(regions.normalizeRegionIdForTreeLookup(anyString())).thenAnswer(call -> {
            String id = call.getArgument(0);
            return id.length() == 6 && id.endsWith("00") ? id.substring(0, 4) : id;
        });
        when(regions.getById(anyString())).thenReturn(new RegionEntity());
        resource = new ResourcePackageEntity();
        resource.setId(20L);
        resource.setUserId(10L);
        resource.setDeleteStatus(0);
        resource.setResourceType(2);
        resource.setResourceTypeId(3);
        resource.setTotalCount(2);
        resource.setUsedCount(0);
        when(resources.selectById(20L)).thenReturn(resource);
        when(resources.lockForBinding(20L)).thenReturn(resource);
        when(resources.updateUsedCountById(anyLong(), anyInt())).thenReturn(1);
        camera = camera(30L, "430101");
        when(cameras.listByIds(anyCollection())).thenReturn(Collections.singletonList(camera));
        when(cameras.getById("30")).thenReturn(camera);
        when(cameras.getById(30L)).thenReturn(camera);
    }

    @AfterEach void close() { session.close(); }

    @Test void meituanUnbindPermissionUsesExistingResourceAndDeviceScope() {
        service.checkDeviceBindingPermission(20L, 30L, 7L);
        camera.setAreaCode("430201");
        assertThrows(ServiceException.class, () -> service.checkDeviceBindingPermission(20L, 30L, 7L));
        camera.setAreaCode("430101");
        actor.setIsCityAccount(0);
        assertThrows(ServiceException.class, () -> service.checkDeviceBindingPermission(20L, 30L, 7L));
        verifyNoInteractions(relations, configs, push, orders);
    }

    @Test void cityCountySuperAndOwnerCanBindAllTypesWithoutChangingOwnership() {
        for (int role = 0; role < 4; role++) {
            actor.setIsCityAccount(role == 3 ? 0 : 1);
            actor.setUsername(role == 2 ? AesEncryptUtil.aesEncrypt("admin") : "test");
            actor.setRegionId(role == 1 ? "430101" : "430100");
            resource.setUserId(role == 3 ? 7L : 10L);
            camera.setUserId(resource.getUserId());
            for (int type : new int[]{1, 2, 3}) {
                resource.setResourceType(type);
                service.bindDevicesToResource(bind(30L));
            }
        }
        verify(relations, times(4)).bindAi(20L, 3, Collections.singletonList(30L));
        verify(relations, times(4)).bindPush(eq(20L), eq(Collections.singletonList(30L)), anyInt());
        verify(resources, times(12)).updateUsedCountById(20L, 1);
    }

    @Test void countyOptionsAndMixedWritesUseTheSameDeviceScope() {
        actor.setRegionId("430101");
        EquipmentCameraEntity outside = camera(31L, "430102");
        BindableDeviceVO first = option("30");
        when(cameras.getById("31")).thenReturn(outside);
        when(resources.listBindableDevicesForAiPush(10L, 20L, 3, "430101")).thenReturn(Collections.singletonList(first));
        assertEquals(Collections.singletonList(first), service.listBindableDevices(999L, 20L));
        verify(resources).listBindableDevicesForAiPush(10L, 20L, 3, "430101");
        when(cameras.listByIds(anyCollection())).thenReturn(Arrays.asList(camera, outside));
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(30L, 31L)));
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L, 31L)));
        verifyNoInteractions(relations, configs, push, orders);
        verify(resources, never()).updateUsedCountById(anyLong(), anyInt());
    }

    @Test void foreignResourceAndFakeSessionFlagCannotGrantAccess() {
        actor.setRegionId("4302");
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(30L)));
        actor.setIsCityAccount(0);
        assertThrows(ServiceException.class, () -> service.listBindableDevices(10L, 20L));
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L)));
        verifyNoInteractions(relations, configs, push, orders);
    }

    @Test void rejectsDeletedMissingForeignAndEmptyDevicesBeforeSideEffects() {
        camera.setDeleteStatus(true);
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(30L)));
        camera.setDeleteStatus(false);
        camera.setUserId(99L);
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L)));
        when(cameras.listByIds(anyCollection())).thenReturn(Collections.emptyList());
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(999L)));
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind()));
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind((Long) null)));
        resource.setDeleteStatus(1);
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(30L)));
        verifyNoInteractions(relations, configs, push, orders);
    }

    @Test void rejectsInvalidAccountsAndRegions() {
        for (String region : new String[]{null, "", "43", "abc100", "430000"}) {
            actor.setRegionId(region);
            assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(30L)));
        }
        actor.setRegionId("430101");
        when(regions.getById("430101")).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(30L)));
        actor.setDeleteStatus(true);
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L)));
        verifyNoInteractions(relations, configs, push, orders);
    }

    @Test void duplicatesDoNotConsumeQuotaAndInsufficientQuotaRejects() {
        resource.setResourceType(1);
        camera.setResourceId(20L);
        service.bindDevicesToResource(bind(30L, 30L));
        verify(resources, never()).updateUsedCountById(anyLong(), anyInt());
        resource.setResourceType(2);
        when(relations.existsByEquipmentIdAndResourceIdAi(30L, 20L, 3)).thenReturn(true);
        service.bindDevicesToResource(bind(30L));
        verify(relations, never()).bindAi(anyLong(), anyInt(), anyList());
        when(relations.existsByEquipmentIdAndResourceIdAi(30L, 20L, 3)).thenReturn(false);
        resource.setUsedCount(2);
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(30L)));
    }

    @Test void quotaUpdateFailureRollsBackBindingTransaction() {
        when(resources.updateUsedCountById(20L, 1)).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.bindDevicesToResource(bind(30L)));
        verify(transactions).rollback(any());
        verify(transactions, never()).commit(any());
    }

    @Test void unbindAiConfigRelationsAndQuotaShareTransaction() {
        when(relations.existsByEquipmentIdAndResourceIdAi(30L, 20L, 3)).thenReturn(true);
        when(configs.delete(camera)).thenReturn(true);
        when(resources.updateUsedCountById(20L, -1)).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L)));
        verify(configs).delete(camera);
        verify(relations).unbindAi(20L, 3, Collections.singletonList(30L));
        verify(transactions).rollback(any());
    }

    @Test void wrongCloudBindingAndFailedPushDoNotWriteLocalData() {
        resource.setResourceType(1);
        camera.setResourceId(21L);
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L)));
        verifyNoInteractions(orders);
        resource.setResourceType(3);
        when(relations.existsByEquipmentIdAndResourceIdPush(eq(30L), eq(20L), anyInt())).thenReturn(true);
        when(push.deleteDeviceInfoBatch(any(), isNull(), any())).thenReturn(ResponseResult.error("mock failure"));
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L)));
        verify(relations, never()).unbindPush(anyLong(), anyList(), anyInt());
        verify(resources, never()).updateUsedCountById(anyLong(), anyInt());
    }

    @Test void pushQuotaFailureRollsBackTransactionIncludingMappingDeletion() {
        resource.setResourceType(3);
        when(relations.existsByEquipmentIdAndResourceIdPush(eq(30L), eq(20L), anyInt())).thenReturn(true);
        Runnable deleteMapping = mock(Runnable.class);
        when(push.deleteDeviceInfoBatch(any(), isNull(), any())).thenAnswer(call -> {
            java.util.function.Consumer<Runnable> transaction = call.getArgument(2);
            transaction.accept(deleteMapping);
            return ResponseResult.success("mock success");
        });
        when(resources.updateUsedCountById(20L, -1)).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L)));
        org.mockito.InOrder order = inOrder(transactions, deleteMapping, relations, resources);
        order.verify(transactions).getTransaction(any());
        order.verify(resources).lockForBinding(20L);
        order.verify(relations).existsByEquipmentIdAndResourceIdPush(eq(30L), eq(20L), anyInt());
        order.verify(deleteMapping).run();
        order.verify(relations).unbindPush(eq(20L), eq(Collections.singletonList(30L)), anyInt());
        order.verify(resources).updateUsedCountById(20L, -1);
        order.verify(transactions).rollback(any());
        verify(transactions, never()).commit(any());
    }

    @Test void internalAiCallerUsesCapturedIdentityAndControllerOverwritesClientIdentity() throws Exception {
        BindDeviceDTO request = bind(30L);
        request.setOperatorUserId(7L);
        session.when(SessionUserUtils::getUser).thenThrow(new IllegalStateException("expired mock session"));
        service.bindDevicesToResource(request);
        UserInfo info = new UserInfo();
        info.setId(7L);
        session.when(SessionUserUtils::getUser).thenReturn(info);
        ResourceController controller = new ResourceController();
        ResourcePackageService mockService = mock(ResourcePackageService.class);
        inject(controller, "resourcePackageService", mockService);
        request.setOperatorUserId(10L);
        controller.bindDevicesToResource(request);
        assertEquals(Long.valueOf(7L), request.getOperatorUserId());
        verify(mockService).bindDevicesToResource(request);
    }

    @Test void allUnbindBranchesReleaseQuotaAndCommit() {
        resource.setUsedCount(1);
        when(relations.existsByEquipmentIdAndResourceIdAi(30L, 20L, 3)).thenReturn(true);
        when(configs.delete(camera)).thenReturn(true);
        service.unbindDevicesFromResource(unbind(30L, 30L));
        verify(relations).unbindAi(20L, 3, Collections.singletonList(30L));
        resource.setResourceType(3);
        when(relations.existsByEquipmentIdAndResourceIdPush(eq(30L), eq(20L), anyInt())).thenReturn(true);
        when(push.deleteDeviceInfoBatch(any(), isNull(), any())).thenAnswer(call -> {
            java.util.function.Consumer<Runnable> transaction = call.getArgument(2);
            transaction.accept(() -> {});
            return ResponseResult.success("mock success");
        });
        service.unbindDevicesFromResource(unbind(30L));
        verify(relations).unbindPush(eq(20L), eq(Collections.singletonList(30L)), anyInt());
        resource.setResourceType(1);
        camera.setResourceId(20L);
        ResourcePackageEntity after = new ResourcePackageEntity();
        after.setUsedCount(0);
        when(resources.selectById(20L)).thenReturn(resource, after);
        service.unbindDevicesFromResource(unbind(30L));
        verify(orders).unbindEquipment(Collections.singletonList(camera), false);
        verify(transactions, times(3)).commit(any());
        verify(transactions, never()).rollback(any());
        verify(resources, times(2)).updateUsedCountById(20L, -1);
    }

    @Test void cloudQuotaFailureRollsBackCbssLocalWrites() {
        resource.setResourceType(1);
        resource.setUsedCount(1);
        camera.setResourceId(20L);
        assertThrows(ServiceException.class, () -> service.unbindDevicesFromResource(unbind(30L)));
        verify(orders).unbindEquipment(Collections.singletonList(camera), false);
        verify(transactions).rollback(any());
    }

    @Test void cloudRebindingReleasesOldQuotaAndExternalFailureUsesExistingCompensation() throws Exception {
        resource.setResourceType(1);
        camera.setResourceId(21L);
        ResourcePackageTypeDTO type = new ResourcePackageTypeDTO();
        type.setCloudRecordDays(7);
        when(resources.getResourcePackageType(3)).thenReturn(type);
        when(video.updateCloudRecordDays(any(), any(), eq(7))).thenThrow(new java.io.IOException("mock failure"));
        service.bindDevicesToResource(bind(30L));
        verify(resources).updateUsedCountById(20L, 1);
        verify(resources).updateUsedCountById(21L, -1);
        verify(video).updateCloudRecordDays(any(), any(), eq(7));
        verify(cameraMapper).update(isNull(), any());
        verify(transactions).commit(any());
    }

    @Test void bothOptionSqlQueriesKeepOwnerDeletionAndRegionFilters() throws Exception {
        Configuration config = new Configuration();
        String file = "mapper/ResourcePackageMapper.xml";
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(file)) {
            assertNotNull(input);
            new XMLMapperBuilder(input, config, file, config.getSqlFragments()).parse();
        }
        for (String method : new String[]{"listBindableDevices", "listBindableDevicesForAiPush",
                "pageUserResourceDevice", "pageUserAllDevice", "pageUserResourceDeviceByResourceIdPushAll"}) {
            for (String region : new String[]{null, "4301", "430101"}) {
                Map<String, Object> params = new HashMap<>();
                params.put("userId", 10L);
                params.put("excludeResourceId", 20L);
                params.put("resourceId", 20L);
                params.put("resourceTypeId", 3);
                params.put("authorizedRegionId", region);
                String sql = config.getMappedStatement(ResourcePackageMapper.class.getName() + "." + method)
                        .getBoundSql(params).getSql().replaceAll("\\s+", " ");
                assertTrue(sql.contains("ec.delete_status = 0"));
                if (!method.equals("pageUserResourceDevice") && !method.equals("pageUserResourceDeviceByResourceIdPushAll")) {
                    assertTrue(sql.contains("ec.user_id = ?"));
                }
                assertEquals("4301".equals(region), sql.contains("ec.area_code LIKE concat"));
                assertEquals("430101".equals(region), sql.contains("ec.area_code = ?"));
                assertEquals(region != null, sql.contains("ec.area_code REGEXP"));
            }
        }
    }

    @Test void resourceDetailsUseOwnerAndAuthorizedDeviceRegionForAllTypes() {
        for (String region : new String[]{"4301", "430101"}) {
            actor.setRegionId(region);
            when(resources.pageUserResourceDevice(any(), eq("20"), isNull(), isNull(), eq(region)))
                    .thenReturn(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>());
            when(resources.pageUserAllDevice(any(), eq(10L), isNull(), isNull(), eq(region)))
                    .thenReturn(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>());
            when(resources.pageUserResourceDeviceByResourceIdPushAll(any(), eq(20L), isNull(), isNull(), eq(region)))
                    .thenReturn(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>());
            for (int type : new int[]{1, 2, 3}) {
                resource.setResourceType(type);
                assertNotNull(service.pageUserResourceDevice(1, 10, "20", null, null));
            }
            verify(resources).pageUserResourceDevice(any(), eq("20"), isNull(), isNull(), eq(region));
            verify(resources).pageUserAllDevice(any(), eq(10L), isNull(), isNull(), eq(region));
            verify(resources).pageUserResourceDeviceByResourceIdPushAll(any(), eq(20L), isNull(), isNull(), eq(region));
        }
    }

    @Test void resourceDetailsRejectForeignOrdinaryDeletedAndInvalidResourcesBeforeQuery() {
        actor.setRegionId("4302");
        assertThrows(ServiceException.class, () -> service.pageUserResourceDevice(1, 10, "20", null, null));
        actor.setIsCityAccount(0);
        assertThrows(ServiceException.class, () -> service.pageUserResourceDevice(1, 10, "20", null, null));
        resource.setDeleteStatus(1);
        assertThrows(ServiceException.class, () -> service.pageUserResourceDevice(1, 10, "20", null, null));
        assertThrows(ServiceException.class, () -> service.pageUserResourceDevice(1, 10, "invalid", null, null));
        verify(resources, never()).pageUserResourceDevice(any(), any(), any(), any(), any());
        verify(resources, never()).pageUserAllDevice(any(), any(), any(), any(), any());
        verify(resources, never()).pageUserResourceDeviceByResourceIdPushAll(any(), any(), any(), any(), any());
    }

    private BindDeviceDTO bind(Long... ids) {
        BindDeviceDTO dto = new BindDeviceDTO();
        dto.setResourceId(20L);
        dto.setEquipmentIds(Arrays.asList(ids));
        return dto;
    }
    private UnbindDeviceDTO unbind(Long... ids) {
        UnbindDeviceDTO dto = new UnbindDeviceDTO();
        dto.setResourceId(20L);
        dto.setEquipmentIds(Arrays.asList(ids));
        return dto;
    }
    private UserEntity user(Long id, String region, int city) {
        UserEntity value = new UserEntity();
        value.setId(id);
        value.setUsername("test");
        value.setRegionId(region);
        value.setIsCityAccount(city);
        return value;
    }
    private EquipmentCameraEntity camera(Long id, String region) {
        EquipmentCameraEntity value = new EquipmentCameraEntity();
        value.setId(id);
        value.setUserId(10L);
        value.setAreaCode(region);
        value.setDeleteStatus(false);
        return value;
    }
    private BindableDeviceVO option(String id) {
        BindableDeviceVO value = new BindableDeviceVO();
        value.setEquipmentId(id);
        return value;
    }
    private void inject(Object target, String name, Object value) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
