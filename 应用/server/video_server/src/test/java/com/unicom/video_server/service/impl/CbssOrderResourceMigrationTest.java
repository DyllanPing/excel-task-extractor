package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.unicom.handler.ServiceException;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.CbssOrderInfoBodyDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.po.CbssAttrInfoPO;
import com.unicom.video_server.po.CbssOrderInfoPO;
import com.unicom.video_server.service.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CbssOrderResourceMigrationTest {
    private final ResourcePackageMapper packages = mock(ResourcePackageMapper.class);
    private final EquipmentCameraMapper cameras = mock(EquipmentCameraMapper.class);
    private final DeviceResourceMapper bindings = mock(DeviceResourceMapper.class);
    private final ElemePushRecordMapper eleme = mock(ElemePushRecordMapper.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final VideoPlatformComponent video = mock(VideoPlatformComponent.class);
    private final AiDeviceConfigService ai = mock(AiDeviceConfigService.class);
    private ResourcePackageService service;
    private ResourcePackageEntity source;
    private ResourcePackageEntity target;
    private EquipmentCameraEntity camera;

    @BeforeEach void setup() throws Exception {
        for (Class<?> type : Arrays.asList(ResourcePackageEntity.class, EquipmentCameraEntity.class,
                DeviceResourceEntity.class, ElemePushRecord.class, CbssOrderInfoPO.class, CbssAttrInfoPO.class)) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "migration-test"), type);
        }
        ResourcePackageServiceImpl implementation = new ResourcePackageServiceImpl();
        inject(implementation, "baseMapper", packages);
        inject(implementation, "resourcePackageMapper", packages);
        inject(implementation, "equipmentCameraMapper", cameras);
        inject(implementation, "deviceResourceMapper", bindings);
        inject(implementation, "elemePushRecordMapper", eleme);
        inject(implementation, "transactionManager", transactions);
        inject(implementation, "videoPlatformComponent", video);
        inject(implementation, "aiDeviceConfigService", ai);
        ProxyFactory factory = new ProxyFactory(implementation);
        factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
        service = (ResourcePackageService) factory.getProxy();
        when(transactions.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        source = resource(20L, "A", 1, 1);
        target = resource(30L, "B", 1, 2);
        registerPair(source, target);
        when(packages.updateUsedCountById(anyLong(), anyInt())).thenReturn(1);
        when(packages.update(isNull(), any())).thenReturn(1);
        when(cameras.update(isNull(), any())).thenReturn(1);
        when(bindings.updateResourceIdById(anyLong(), anyLong(), any())).thenReturn(1);
        camera = new EquipmentCameraEntity();
        camera.setId(40L);
        camera.setUserId(7L);
        camera.setDeleteStatus(false);
        camera.setResourceId(20L);
        when(cameras.selectById(40L)).thenReturn(camera);
        when(cameras.selectList(any())).thenReturn(Collections.singletonList(camera), Collections.emptyList());
    }

    @Test void cloudMigrationPreservesExistingTargetUsageAndCommitsSourceRecovery() {
        assertTrue(service.migrateRevokedOrderResources(Collections.singletonList(20L)));
        verify(packages).updateUsedCountById(30L, 1);
        ArgumentCaptor<LambdaUpdateWrapper<EquipmentCameraEntity>> cameraUpdate = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(cameras).update(isNull(), cameraUpdate.capture());
        assertTrue(cameraUpdate.getValue().getSqlSet().contains("is_sync_cloud="));
        assertTrue(cameraUpdate.getValue().getParamNameValuePairs().containsValue(30L));
        ArgumentCaptor<LambdaUpdateWrapper<ResourcePackageEntity>> recovery = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(packages).update(isNull(), recovery.capture());
        assertTrue(recovery.getValue().getSqlSet().contains("used_count="));
        assertTrue(recovery.getValue().getSqlSet().contains("delete_status="));
        verify(transactions).getTransaction(argThat(def -> def.getPropagationBehavior()
                == TransactionDefinition.PROPAGATION_REQUIRES_NEW));
        verify(transactions).commit(any());
        verify(transactions, never()).rollback(any());
        verifyNoInteractions(video, ai, bindings, eleme);
    }

    @Test void aiAndPushBindingsMoveTogetherToOneOrderWithoutRemovingConfigurations() {
        ResourcePackageEntity sourceAi = resource(21L, "A", 2, 1);
        ResourcePackageEntity targetAi = resource(31L, "B", 2, 2);
        ResourcePackageEntity sourcePush = resource(22L, "A", 3, 1);
        ResourcePackageEntity targetPush = resource(32L, "B", 3, 2);
        registerPair(sourceAi, targetAi);
        registerPair(sourcePush, targetPush);
        DeviceResourceEntity aiBinding = binding(51L, 101, 0);
        DeviceResourceEntity pushBinding = binding(52L, null, 3);
        when(bindings.selectList(any())).thenReturn(Collections.singletonList(aiBinding), Collections.emptyList(),
                Collections.singletonList(pushBinding), Collections.emptyList());
        when(packages.countAiUsedByAlgorithms(21L)).thenReturn(2);
        when(packages.countAiUsedByAlgorithms(31L)).thenReturn(3);
        assertTrue(service.migrateRevokedOrderResources(Arrays.asList(22L, 21L)));
        verify(packages).findRevokeReplacement(sourcePush, "B");
        verify(bindings).updateResourceIdById(51L, 31L, 101);
        verify(bindings).updateResourceIdById(52L, 32L, null);
        verify(eleme).update(isNull(), any());
        verify(packages).updateUsedCountById(31L, 1);
        verify(packages).updateUsedCountById(32L, 1);
        verify(transactions).commit(any());
        verifyNoInteractions(video, ai);
    }

    @Test void missingReplacementDoesNotWriteAnything() {
        when(packages.findRevokeReplacement(source, null)).thenReturn(null);
        assertFalse(service.migrateRevokedOrderResources(Collections.singletonList(20L)));
        verify(packages, never()).lockForBinding(anyLong());
        verify(packages, never()).updateUsedCountById(anyLong(), anyInt());
        verifyNoInteractions(cameras, bindings, video);
    }

    @Test void missingSecondPackageDoesNotCommitAPartialMigration() {
        ResourcePackageEntity sourceAi = resource(21L, "A", 2, 1);
        when(packages.selectById(21L)).thenReturn(sourceAi);
        assertFalse(service.migrateRevokedOrderResources(Arrays.asList(20L, 21L)));
        verify(packages, never()).updateUsedCountById(anyLong(), anyInt());
        verifyNoInteractions(cameras, bindings, video);
    }

    @Test void insufficientCapacityOrDifferentOwnershipRollsBackWithoutChangingBindings() {
        target.setTotalCount(2);
        assertThrows(ServiceException.class, () -> service.migrateRevokedOrderResources(Collections.singletonList(20L)));
        target.setTotalCount(10);
        target.setUserId(8L);
        assertThrows(ServiceException.class, () -> service.migrateRevokedOrderResources(Collections.singletonList(20L)));
        verify(transactions, times(2)).rollback(any());
        verify(transactions, never()).commit(any());
        verify(packages, never()).updateUsedCountById(anyLong(), anyInt());
        verifyNoInteractions(cameras, bindings, video);
    }

    @Test void partialMigrationFailureRollsBackBeforeOriginalUnbindAndRecovery() throws Exception {
        when(packages.update(isNull(), any())).thenThrow(new IllegalStateException("mock database failure after binding update"));
        ResourcePackageService orderResources = orderResources();
        EquipmentCameraService originalCameras = mock(EquipmentCameraService.class);
        when(originalCameras.list(any())).thenReturn(Collections.singletonList(camera));
        CbssOrderInfoServiceImpl order = orderService(orderResources, originalCameras);
        assertDoesNotThrow(() -> order.orderInfoRevoke(revoke()));
        org.mockito.InOrder sequence = inOrder(cameras, transactions, order, orderResources);
        sequence.verify(cameras).update(isNull(), any());
        sequence.verify(transactions).rollback(any());
        sequence.verify(order).unbindEquipment(Collections.singletonList(camera), false);
        sequence.verify(orderResources).updateBatchById(Collections.singletonList(source));
        assertEquals(Integer.valueOf(1), source.getDeleteStatus());
        verify(transactions, never()).commit(any());
    }

    @Test void successfulMigrationSkipsOriginalUnbindAndStalePackageUpdate() throws Exception {
        ResourcePackageService orderResources = orderResources();
        EquipmentCameraService originalCameras = mock(EquipmentCameraService.class);
        CbssOrderInfoServiceImpl order = orderService(orderResources, originalCameras);
        order.orderInfoRevoke(revoke());
        verify(transactions).commit(any());
        verify(order, never()).unbindEquipment(anyList(), anyBoolean());
        verify(orderResources, never()).updateBatchById(anyCollection());
        verifyNoInteractions(originalCameras);
    }

    @Test void lookupAndTransactionStartFailuresStillFollowOriginalRecovery() throws Exception {
        ResourcePackageService orderResources = orderResources();
        EquipmentCameraService originalCameras = mock(EquipmentCameraService.class);
        when(originalCameras.list(any())).thenReturn(Collections.singletonList(camera));
        CbssOrderInfoServiceImpl order = orderService(orderResources, originalCameras);
        when(packages.findRevokeReplacement(source, null)).thenThrow(new IllegalStateException("mock lookup failure"));
        assertDoesNotThrow(() -> order.orderInfoRevoke(revoke()));
        source.setDeleteStatus(0);
        when(transactions.getTransaction(any())).thenThrow(new IllegalStateException("mock transaction unavailable"));
        assertDoesNotThrow(() -> order.orderInfoRevoke(revoke()));
        verify(order, times(2)).unbindEquipment(anyList(), eq(false));
        verify(orderResources, times(2)).updateBatchById(anyCollection());
    }

    @Test void commitFailureDoesNotEscapeToTheOriginalRevokeFlow() throws Exception {
        ResourcePackageService orderResources = orderResources();
        EquipmentCameraService originalCameras = mock(EquipmentCameraService.class);
        when(originalCameras.list(any())).thenReturn(Collections.singletonList(camera));
        CbssOrderInfoServiceImpl order = orderService(orderResources, originalCameras);
        doThrow(new IllegalStateException("mock commit failure")).when(transactions).commit(any());
        assertDoesNotThrow(() -> order.orderInfoRevoke(revoke()));
        verify(order).unbindEquipment(Collections.singletonList(camera), false);
        verify(orderResources).updateBatchById(Collections.singletonList(source));
    }

    @Test void missingReplacementUsesOriginalUnbindAndRepeatedRevokeLeavesBAlone() throws Exception {
        ResourcePackageService orderResources = orderResources();
        EquipmentCameraService originalCameras = mock(EquipmentCameraService.class);
        when(originalCameras.list(any())).thenReturn(Collections.singletonList(camera));
        CbssOrderInfoServiceImpl order = orderService(orderResources, originalCameras);
        when(packages.findRevokeReplacement(source, null)).thenReturn(null);
        order.orderInfoRevoke(revoke());
        assertEquals(Integer.valueOf(1), source.getDeleteStatus());
        clearInvocations(orderResources, order);
        doReturn(Collections.singletonList(target), Collections.singletonList(source)).when(orderResources).list(any());
        order.orderInfoRevoke(revoke());
        verify(orderResources, never()).migrateRevokedOrderResources(anyList());
        verify(orderResources, never()).updateBatchById(anyCollection());
        verify(order, never()).unbindEquipment(anyList(), anyBoolean());
        assertEquals(Integer.valueOf(0), target.getDeleteStatus());
    }

    @Test void replacementSqlRestrictsAccountServicePackageValidityAndRevocation() throws Exception {
        Configuration configuration = new Configuration();
        try (InputStream input = getClass().getResourceAsStream("/mapper/ResourcePackageMapper.xml")) {
            assertNotNull(input);
            new XMLMapperBuilder(input, configuration, "mapper/ResourcePackageMapper.xml", configuration.getSqlFragments()).parse();
        }
        Map<String, Object> params = new HashMap<>();
        params.put("source", source);
        params.put("targetOrderId", "B");
        String sql = configuration.getMappedStatement(ResourcePackageMapper.class.getName() + ".findRevokeReplacement")
                .getBoundSql(params).getSql().replaceAll("\\s+", " ");
        for (String condition : Arrays.asList("rp.user_id_cbss = ?", "rp.service_id = ?", "rp.user_id = ?",
                "rp.resource_type = ?", "rp.resource_type_id <=> ?", "rp.delete_status = 0", "rp.order_id <> ?",
                "rp.start_date <= NOW()", "rp.end_date >= CURDATE()", "coi.is_revoke = '1'", "rp.order_id = ?", "LIMIT 1")) {
            assertTrue(sql.contains(condition), condition);
        }
    }

    private ResourcePackageService orderResources() {
        ResourcePackageService value = mock(ResourcePackageService.class, delegatesTo(service));
        doReturn(Collections.singletonList(source)).when(value).list(any());
        doReturn(true).when(value).updateBatchById(anyCollection());
        return value;
    }

    private CbssOrderInfoServiceImpl orderService(ResourcePackageService resources, EquipmentCameraService devices) throws Exception {
        CbssOrderInfoServiceImpl order = spy(new CbssOrderInfoServiceImpl());
        CbssOrderInfoMapper orders = mock(CbssOrderInfoMapper.class);
        CbssOrderInfoPO storedOrder = new CbssOrderInfoPO();
        storedOrder.setUserIdCbss("cbss-user");
        when(orders.selectList(any())).thenReturn(Collections.singletonList(storedOrder));
        CbssAttrInfoService attrs = mock(CbssAttrInfoService.class);
        CbssAttrInfoPO attr = new CbssAttrInfoPO();
        attr.setServiceId("service");
        when(attrs.list(any())).thenReturn(Collections.singletonList(attr));
        inject(order, "baseMapper", orders);
        inject(order, "cbssOrderInfoMapper", orders);
        inject(order, "cbssAttrInfoService", attrs);
        inject(order, "cbssServiceInfoService", mock(CbssServiceInfoService.class));
        inject(order, "resourcePackageService", resources);
        inject(order, "equipmentCameraService", devices);
        doNothing().when(order).unbindEquipment(anyList(), anyBoolean());
        return order;
    }

    private CbssOrderInfoBodyDTO revoke() {
        CbssOrderInfoBodyDTO value = new CbssOrderInfoBodyDTO();
        value.setOrderId("A");
        value.setOrderSource("1");
        return value;
    }

    private void registerPair(ResourcePackageEntity from, ResourcePackageEntity to) {
        when(packages.selectById(from.getId())).thenReturn(from);
        when(packages.findRevokeReplacement(eq(from), any())).thenReturn(to);
        when(packages.lockForBinding(from.getId())).thenReturn(from);
        when(packages.lockForBinding(to.getId())).thenReturn(to);
    }

    private ResourcePackageEntity resource(Long id, String order, int type, int used) {
        ResourcePackageEntity value = new ResourcePackageEntity();
        value.setId(id);
        value.setOrderId(order);
        value.setUserId(7L);
        value.setUserIdCbss("cbss-user");
        value.setServiceId("service");
        value.setResourceType(type);
        value.setResourceTypeId(type == 3 ? null : 101);
        value.setUsedCount(used);
        value.setTotalCount(10);
        value.setDeleteStatus(0);
        value.setStartDate(new Date(System.currentTimeMillis() - 86400000L));
        value.setEndDate(new Date(System.currentTimeMillis() + 86400000L));
        return value;
    }

    private DeviceResourceEntity binding(Long id, Integer type, Integer push) {
        DeviceResourceEntity value = new DeviceResourceEntity();
        value.setId(id);
        value.setEquipmentId(40L);
        value.setResourceTypeId(type);
        value.setPushType(push);
        return value;
    }

    private void inject(Object targetObject, String name, Object value) throws Exception {
        Class<?> type = targetObject.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(targetObject, value);
                return;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
