package com.unicom.video_server.service;

import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.SessionRoleUtils;
import org.junit.jupiter.api.*;
import org.mockito.MockedStatic;
import static com.unicom.video_server.service.InspectionTestSupport.inject;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InspectionAccessTest {
    private final InspectionAccessService service = new InspectionAccessService();
    private final EnterpriseMapper enterprises = mock(EnterpriseMapper.class);
    private final UserInspectionRoleMapper roles = mock(UserInspectionRoleMapper.class);
    private final StoreMapper stores = mock(StoreMapper.class);
    private final StoreDeviceRelationMapper relations = mock(StoreDeviceRelationMapper.class);
    private final EquipmentCameraMapper cameras = mock(EquipmentCameraMapper.class);
    private final EquipmentCameraService cameraPermissions = mock(EquipmentCameraService.class);
    private MockedStatic<SessionRoleUtils> context;
    private MockedStatic<SessionUserUtils> session;

    @BeforeEach void setup() {
        inject(service, "enterpriseMapper", enterprises); inject(service, "roleMapper", roles);
        inject(service, "storeMapper", stores); inject(service, "relationMapper", relations);
        inject(service, "cameraMapper", cameras); inject(service, "cameraService", cameraPermissions);
        context = mockStatic(SessionRoleUtils.class); session = mockStatic(SessionUserUtils.class);
        UserInfo user = new UserInfo(); user.setId(7L); session.when(SessionUserUtils::getUser).thenReturn(user);
        context.when(SessionRoleUtils::getCurrentEnterpriseId).thenReturn(10L);
        context.when(SessionRoleUtils::getCurrentRole).thenReturn("admin");
        EnterpriseEntity enterprise = new EnterpriseEntity(); enterprise.setStatus(1); when(enterprises.selectById(10L)).thenReturn(enterprise);
        when(roles.selectCount(any())).thenReturn(1);
        StoreEntity store = new StoreEntity(); store.setId(20L); store.setEnterpriseId(10L); when(stores.selectById(20L)).thenReturn(store);
        EquipmentCameraEntity camera = new EquipmentCameraEntity(); camera.setId(30L); camera.setDeleteStatus(false); camera.setOnline(1);
        when(cameras.selectById(30L)).thenReturn(camera); when(cameraPermissions.checkCameraPermission(30L)).thenReturn(camera);
        when(relations.selectCount(any())).thenReturn(1);
    }

    @AfterEach void close() { context.close(); session.close(); }

    @Test void requiresActiveDatabaseRoleRatherThanSessionSnapshot() {
        assertEquals(10L, service.requireRole(true, true));
        when(roles.selectCount(any())).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.requireRole(false, false));
        context.when(SessionRoleUtils::getCurrentRole).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.requireRole(false, false));
    }

    @Test void employeeCanAccessOwnStoreAndCameraButCannotSubmitOrEditTemplate() {
        context.when(SessionRoleUtils::getCurrentRole).thenReturn("store_manager");
        context.when(SessionRoleUtils::getCurrentStoreId).thenReturn(20L);
        assertEquals(30L, service.requireCamera(20L, 30L).getId());
        assertThrows(ServiceException.class, () -> service.requireRole(true, false));
        assertThrows(ServiceException.class, () -> service.requireRole(false, true));
        context.when(SessionRoleUtils::getCurrentStoreId).thenReturn(21L);
        assertThrows(ServiceException.class, () -> service.requireStore(20L));
        when(cameraPermissions.checkCameraPermission(30L)).thenThrow(new ServiceException("无设备访问权"));
        context.when(SessionRoleUtils::getCurrentStoreId).thenReturn(20L);
        assertThrows(ServiceException.class, () -> service.requireCamera(20L, 30L));
    }

    @Test void rejectsForeignStoreDeletedCameraAndMissingBindingButAllowsSameEnterpriseRebinding() {
        StoreEntity foreign = new StoreEntity(); foreign.setId(99L); foreign.setEnterpriseId(999L);
        when(stores.selectById(99L)).thenReturn(foreign);
        assertThrows(ServiceException.class, () -> service.requireCamera(99L, 30L));
        when(relations.selectCount(any())).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.requireCamera(20L, 30L));
        when(relations.selectCount(any())).thenReturn(1);
        cameras.selectById(30L).setDeleteStatus(true);
        assertThrows(ServiceException.class, () -> service.requireCamera(20L, 30L));
        cameras.selectById(30L).setDeleteStatus(false);
        StoreEntity rebound = new StoreEntity(); rebound.setId(21L); rebound.setEnterpriseId(10L); when(stores.selectById(21L)).thenReturn(rebound);
        assertEquals(30L, service.requireCamera(21L, 30L).getId());
    }
}
