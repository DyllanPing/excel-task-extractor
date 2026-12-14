package com.unicom.video_server.service.impl;

import com.unicom.common.IConstants;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.controller.EquipmentCameraController;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.mapper.GroupInfoMapper;
import com.unicom.video_server.utils.SessionRoleUtils;
import org.apache.shiro.authz.UnauthenticatedException;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CameraPlayPermissionTest {
    private final EquipmentCameraServiceImpl service = spy(new EquipmentCameraServiceImpl());
    private final GroupInfoMapper groups = mock(GroupInfoMapper.class);

    @Test
    void systemAdminCanPlayAnotherUsersCamera() {
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setUserId(99L);
        doReturn(camera).when(service).getById(1L);
        try (MockedStatic<SessionUserUtils> session = mockStatic(SessionUserUtils.class)) {
            session.when(SessionUserUtils::isAdmin).thenReturn(true);
            assertSame(camera, service.checkCameraPlayPermission(1L));
            verify(service, never()).checkCameraPermission(anyLong());
        }
    }

    @Test
    void systemAdminCannotPlayMissingCamera() {
        doReturn(null).when(service).getById(1L);
        try (MockedStatic<SessionUserUtils> session = mockStatic(SessionUserUtils.class)) {
            session.when(SessionUserUtils::isAdmin).thenReturn(true);
            assertEquals(IConstants.NO_PERMISSION,
                    assertThrows(ServiceException.class, () -> service.checkCameraPlayPermission(1L)).getMessage());
        }
    }

    @Test
    void ordinaryUserCanPlayOwnCameraButCannotPlayUnrelatedCamera() {
        ReflectionTestUtils.setField(service, "groupInfoMapper", groups);
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setUserId(7L);
        doReturn(camera).when(service).getById(1L);
        UserInfo user = new UserInfo();
        user.setId(7L);
        when(groups.findGroupDetailsByUserId(7L)).thenReturn(Collections.emptyList());
        try (MockedStatic<SessionUserUtils> session = mockStatic(SessionUserUtils.class);
             MockedStatic<SessionRoleUtils> role = mockStatic(SessionRoleUtils.class)) {
            session.when(SessionUserUtils::getUser).thenReturn(user);
            assertSame(camera, service.checkCameraPlayPermission(1L));
            camera.setUserId(99L);
            assertThrows(ServiceException.class, () -> service.checkCameraPlayPermission(1L));
        }
    }

    @Test
    void unauthenticatedUserCannotPlay() {
        try (MockedStatic<SessionUserUtils> session = mockStatic(SessionUserUtils.class)) {
            session.when(SessionUserUtils::isAdmin).thenThrow(new UnauthenticatedException());
            assertThrows(UnauthenticatedException.class, () -> service.checkCameraPlayPermission(1L));
            verify(service, never()).getById(anyLong());
        }
    }

    @Test
    void systemAdminDoesNotGainGeneralCameraManagementPermission() {
        ReflectionTestUtils.setField(service, "groupInfoMapper", groups);
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setUserId(99L);
        doReturn(camera).when(service).getById(1L);
        UserInfo user = new UserInfo();
        user.setId(7L);
        when(groups.findGroupDetailsByUserId(7L)).thenReturn(Collections.emptyList());
        try (MockedStatic<SessionUserUtils> session = mockStatic(SessionUserUtils.class);
             MockedStatic<SessionRoleUtils> role = mockStatic(SessionRoleUtils.class)) {
            session.when(SessionUserUtils::isAdmin).thenReturn(true);
            session.when(SessionUserUtils::getUser).thenReturn(user);
            assertThrows(ServiceException.class, () -> service.checkCameraPermission(1L));
        }
    }

    @Test
    void deniedPlaybackNeverCallsVideoPlatform() {
        EquipmentCameraController controller = new EquipmentCameraController();
        ReflectionTestUtils.setField(controller, "equipmentCameraService", service);
        VideoPlatformComponent video = mock(VideoPlatformComponent.class);
        ReflectionTestUtils.setField(controller, "videoPlatformComponent", video);
        doThrow(new ServiceException(IConstants.NO_PERMISSION)).when(service).checkCameraPlayPermission(1L);
        assertThrows(ServiceException.class, () -> controller.start(1L));
        assertThrows(ServiceException.class, () -> controller.stop(1L));
        verifyNoInteractions(video);
    }
}
