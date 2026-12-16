package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.service.AiAlarmInfoService;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.vo.AiAlarmInfoVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AlarmControllerTest {
    MockedStatic<SessionUserUtils> sessionUserUtils = mockStatic(SessionUserUtils.class);
    private UserInfo mockUser;
    @Mock
    private AiAlarmInfoService aiAlarmInfoService;

    @Mock
    private EquipmentCameraService equipmentCameraService;

    @InjectMocks
    private AlarmController alarmController;

    @BeforeEach
    void init(){
        mockUser = new UserInfo();
        mockUser.setId(1L);
        mockUser.setUsername("test");
        mockUser.setRegionId("1");
    }

    @AfterEach
    void close(){
        sessionUserUtils.close();
    }

    @Test
    public void testPageEquipmentAi(){
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(new EquipmentCameraEntity());
        when(aiAlarmInfoService.pageEquipmentAiAlarm(anyString(), anyInt(), anyInt(), anyInt(), any(), any())).thenReturn(null);

        assertEquals(null, alarmController.pageEquipmentAiAlarm(1L, 1, 10, 0, null, null).getData());
    }

    @Test
    public void testMisreport_Success() {
        AiAlarmInfoEntity entity = new AiAlarmInfoEntity();
        entity.setId(1L);
        entity.setUserId(1L);
        entity.setMisreport(false);

        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(aiAlarmInfoService.getById(anyInt())).thenReturn(entity);
        LambdaUpdateChainWrapper<AiAlarmInfoEntity> lambdaUpdateChainWrapper = mock(LambdaUpdateChainWrapper.class);

        when(aiAlarmInfoService.lambdaUpdate()).thenReturn(lambdaUpdateChainWrapper);
        when(lambdaUpdateChainWrapper.eq(any(), any())).thenReturn(lambdaUpdateChainWrapper);
        when(lambdaUpdateChainWrapper.set(any(), any())).thenReturn(lambdaUpdateChainWrapper);
        when(lambdaUpdateChainWrapper.update()).thenReturn(true);

        ResponseResult<String> result = alarmController.misreport(1);

        assertEquals("操作成功", result.getData());
    }

    @Test
    public void testMisreport_Error() {
        AiAlarmInfoEntity entity = new AiAlarmInfoEntity();
        entity.setId(1L);
        entity.setUserId(1L);
        entity.setMisreport(false);

        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(aiAlarmInfoService.getById(anyInt())).thenReturn(entity);
        LambdaUpdateChainWrapper<AiAlarmInfoEntity> lambdaUpdateChainWrapper = mock(LambdaUpdateChainWrapper.class);

        when(aiAlarmInfoService.lambdaUpdate()).thenReturn(lambdaUpdateChainWrapper);
        when(lambdaUpdateChainWrapper.eq(any(), any())).thenReturn(lambdaUpdateChainWrapper);
        when(lambdaUpdateChainWrapper.set(any(), any())).thenReturn(lambdaUpdateChainWrapper);
        when(lambdaUpdateChainWrapper.update()).thenReturn(false);

        ResponseResult<String> result = alarmController.misreport(1);

        assertEquals("操作失败", result.getMessage());
    }

    @Test
    public void testMisreport_NoPermission() {
        AiAlarmInfoEntity entity = new AiAlarmInfoEntity();
        entity.setId(1L);
        entity.setUserId(2L); // Different user ID to trigger no permission scenario
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(aiAlarmInfoService.getById(anyInt())).thenReturn(entity);

        ResponseResult<String> result = alarmController.misreport(1);

        assertEquals(IConstants.NO_PERMISSION, result.getMessage());
    }

    @Test
    public void testPageUserAlarm() {
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(aiAlarmInfoService.pageUserAlarm(anyLong(), anyInt(), anyInt(), anyInt(), any(), any(), anyString()))
                .thenReturn(null);

        ResponseResult<IPage<AiAlarmInfoVO>> result = alarmController.pageUserAlarm(1, 10, 0, null, null, "test");

        assertEquals(null, result.getData());
        verify(aiAlarmInfoService, times(1)).pageUserAlarm(anyLong(), anyInt(), anyInt(), anyInt(), any(), any(), anyString());
    }
}
