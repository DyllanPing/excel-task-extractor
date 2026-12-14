package com.unicom.video_server.controller;

import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.service.ResourcePackageService;
import org.apache.shiro.authz.UnauthenticatedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResourceCancelDevicePushPermissionTest {
    private final ResourcePackageService resources = mock(ResourcePackageService.class);
    private final ResourceController controller = new ResourceController();
    private final UserInfo user = new UserInfo();
    private MockedStatic<SessionUserUtils> session;

    @BeforeEach void setup() throws Exception {
        user.setId(7L);
        session = mockStatic(SessionUserUtils.class);
        session.when(SessionUserUtils::getUser).thenReturn(user);
        Field field = ResourceController.class.getDeclaredField("resourcePackageService");
        field.setAccessible(true);
        field.set(controller, resources);
    }

    @AfterEach void close() { session.close(); }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 2})
    void nonAdminWithoutCityFlagIsRejectedBeforeCallingService(Integer cityFlag) {
        user.setIsCityAccount(cityFlag);
        com.unicom.utils.ResponseResult<String> result = controller.cancelDevicePush("20", 30L);
        assertFalse(result.isSuccess());
        assertEquals("仅管理员或地市账号可取消市监局推送", result.getMessage());
        verifyNoInteractions(resources);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0})
    void adminCanCancelWithoutCityFlag(Integer cityFlag) {
        session.when(SessionUserUtils::isAdmin).thenReturn(true);
        user.setIsCityAccount(cityFlag);
        assertTrue(controller.cancelDevicePush("20", 30L).isSuccess());
        verify(resources).cancelDevicePushAndRelease("20", 30L, 7L, false, true);
    }

    @Test void cityAccountCanCancelWithoutAdminIdentity() {
        user.setIsCityAccount(1);
        assertTrue(controller.cancelDevicePush("20", 30L).isSuccess());
        verify(resources).cancelDevicePushAndRelease("20", 30L, 7L, false, true);
    }

    @Test void unauthenticatedUserCannotReachService() {
        session.when(SessionUserUtils::getUser).thenThrow(new UnauthenticatedException());
        assertThrows(UnauthenticatedException.class, () -> controller.cancelDevicePush("20", 30L));
        verifyNoInteractions(resources);
    }

    @Test void authorizedServiceFailureIsNotReportedAsSuccess() {
        user.setIsCityAccount(1);
        com.unicom.handler.ServiceException failure = new com.unicom.handler.ServiceException("mock failure");
        doThrow(failure).when(resources).cancelDevicePushAndRelease("20", 30L, 7L, false, true);
        assertSame(failure, assertThrows(com.unicom.handler.ServiceException.class,
                () -> controller.cancelDevicePush("20", 30L)));
    }
}
