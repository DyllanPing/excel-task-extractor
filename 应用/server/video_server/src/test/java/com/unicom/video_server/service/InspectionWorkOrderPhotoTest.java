package com.unicom.video_server.service;

import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.WorkOrderSubmitDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.service.impl.WorkOrderServiceImpl;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static com.unicom.video_server.service.InspectionTestSupport.inject;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InspectionWorkOrderPhotoTest {
    @ParameterizedTest @ValueSource(strings = {"remote", "onsite", "independent"})
    void rectificationPhotoUsesRecordSnapshotOrNullForIndependentOrder(String type) {
        boolean linked = !"independent".equals(type);
        WorkOrderServiceImpl service = new WorkOrderServiceImpl();
        WorkOrderMapper orders = mock(WorkOrderMapper.class);
        InspectionRecordMapper records = mock(InspectionRecordMapper.class);
        InspectionPhotoMapper photos = mock(InspectionPhotoMapper.class);
        WorkOrderOperationLogMapper logs = mock(WorkOrderOperationLogMapper.class);
        inject(service, "workOrderMapper", orders); inject(service, "inspectionRecordMapper", records);
        inject(service, "inspectionPhotoMapper", photos); inject(service, "operationLogMapper", logs);
        StoreMapper stores = mock(StoreMapper.class);
        com.unicom.role_right_shiro.mapper.UserMapper users = mock(com.unicom.role_right_shiro.mapper.UserMapper.class);
        UserInspectionRoleMapper roles = mock(UserInspectionRoleMapper.class);
        inject(service, "storeMapper", stores); inject(service, "userMapper", users); inject(service, "userInspectionRoleMapper", roles);
        WorkOrderEntity order = new WorkOrderEntity(); order.setId(50L); order.setStatus("processing");
        order.setStoreId(20L); order.setEnterpriseId(10L); order.setInspectionRecordId(linked ? 60L : null);
        order.setAssigneeId(7L);
        when(orders.selectForUpdate(50L)).thenReturn(order);
        StoreEntity store = new StoreEntity(); store.setId(20L); store.setEnterpriseId(10L);
        when(stores.selectById(20L)).thenReturn(store);
        com.unicom.role_right_shiro.entity.UserEntity employee = new com.unicom.role_right_shiro.entity.UserEntity(); employee.setId(7L);
        when(users.selectById(7L)).thenReturn(employee); when(roles.selectCount(any())).thenReturn(1);
        InspectionRecordEntity record = new InspectionRecordEntity(); record.setId(60L); record.setStoreId(20L); record.setEnterpriseId(10L);
        record.setEquipmentId("remote".equals(type) ? 30L : null); record.setEquipmentName("remote".equals(type) ? "提交时的设备名称" : null); when(records.selectById(60L)).thenReturn(record);
        WorkOrderSubmitDTO dto = new WorkOrderSubmitDTO(); dto.setId(50L); dto.setRectificationPhotoUrls("https://example.test/rectification");
        UserInfo user = new UserInfo(); user.setId(7L);
        try (org.mockito.MockedStatic<com.unicom.video_server.utils.SessionRoleUtils> context = mockStatic(com.unicom.video_server.utils.SessionRoleUtils.class)) {
            context.when(com.unicom.video_server.utils.SessionRoleUtils::getCurrentRole).thenReturn("store_manager");
            context.when(com.unicom.video_server.utils.SessionRoleUtils::getCurrentEnterpriseId).thenReturn(10L);
            context.when(com.unicom.video_server.utils.SessionRoleUtils::getCurrentStoreId).thenReturn(20L);
            service.submit(dto, user);
        }
        org.mockito.ArgumentCaptor<InspectionPhotoEntity> captured = org.mockito.ArgumentCaptor.forClass(InspectionPhotoEntity.class);
        verify(photos).insert(captured.capture());
        assertEquals("rectification", captured.getValue().getPhotoType());
        assertEquals("remote".equals(type) ? 30L : null, captured.getValue().getEquipmentId());
        assertEquals("remote".equals(type) ? "提交时的设备名称" : null, captured.getValue().getEquipmentName());
        assertEquals(linked ? 60L : null, captured.getValue().getRecordId());
    }
}
