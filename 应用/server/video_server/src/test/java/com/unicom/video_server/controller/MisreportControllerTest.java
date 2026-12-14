package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.dto.FalseAlarmDTO;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.service.AiAlarmInfoService;
import com.unicom.video_server.vo.PageFalseAlarmVO;
import com.unicom.utils.ResponseResult;
import com.unicom.common.IConstants;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.role_right_shiro.service.LoginService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class MisreportControllerTest {

    @Mock
    private AiAlarmInfoService aiAlarmInfoService;

    @Mock
    private LoginService loginService;

    @InjectMocks
    private MisreportController misreportController;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    void pageFalseAlarm_ValidSecretKey_ShouldReturnErrorNoPermission() {
        // Arrange
        String validSecretKey = "validKey";
        FalseAlarmDTO falseAlarmDTO = new FalseAlarmDTO();
        when(loginService.getKeys()).thenReturn(Arrays.asList());

        // Act
        ResponseResult<IPage<PageFalseAlarmVO>> result = misreportController.pageFalseAlarm(validSecretKey, falseAlarmDTO);

        // Assert
        assertEquals(IConstants.RESULT_INT_ERROR, result.getCode());
        assertEquals(IConstants.NO_PERMISSION, result.getMessage());
    }

    @Test
    void pageFalseAlarm_InvalidSecretKey_ShouldReturnSuccess() {
        // Arrange
        String invalidSecretKey = "invalidKey";
        FalseAlarmDTO falseAlarmDTO = new FalseAlarmDTO();
        IPage<PageFalseAlarmVO> pageFalseAlarmVO = new Page<>();
        when(aiAlarmInfoService.pageFalseAlarm(any(FalseAlarmDTO.class))).thenReturn(pageFalseAlarmVO);
        when(loginService.getKeys()).thenReturn(Arrays.asList("invalidKey"));

        // Act
        ResponseResult<IPage<PageFalseAlarmVO>> result = misreportController.pageFalseAlarm(invalidSecretKey, falseAlarmDTO);

        // Assert
        assertEquals(IConstants.RESULT_INT_SUCCESS, result.getCode());
        assertEquals(pageFalseAlarmVO, result.getData());
    }

    @Test
    void updateIsMisreport_ValidSecretKey_ShouldReturnErrorNoPermission() {
        // Arrange
        String validSecretKey = "validKey";
        Long id = 1L;
        boolean setConfirmMisreport = true;
        AiAlarmInfoEntity aiAlarmInfoEntity = new AiAlarmInfoEntity();
        aiAlarmInfoEntity.setId(id);
        aiAlarmInfoEntity.setConfirmMisreport(setConfirmMisreport);
        when(loginService.getKeys()).thenReturn(Arrays.asList("as"));

        // Act
        ResponseResult<String> result = misreportController.updateIsMisreport(validSecretKey, id, setConfirmMisreport);

        // Assert
        assertEquals(IConstants.RESULT_INT_ERROR, result.getCode());
        assertEquals(IConstants.NO_PERMISSION, result.getMessage());
    }

    @Test
    void updateIsMisreport_InvalidKey_ShouldReturnSuccess() {
        // Arrange
        String validSecretKey = "invalidKey";
        Long id = 1L;
        boolean setConfirmMisreport = true;
        AiAlarmInfoEntity aiAlarmInfoEntity = new AiAlarmInfoEntity();
        aiAlarmInfoEntity.setId(id);
        aiAlarmInfoEntity.setConfirmMisreport(setConfirmMisreport);

        when(aiAlarmInfoService.getById(any())).thenReturn(aiAlarmInfoEntity);
        when(aiAlarmInfoService.updateById(aiAlarmInfoEntity)).thenReturn(true);
        when(loginService.getKeys()).thenReturn(Arrays.asList(validSecretKey));

        // Act
        ResponseResult<String> result = misreportController.updateIsMisreport(validSecretKey, id, setConfirmMisreport);

        // Assert
        assertEquals(IConstants.RESULT_INT_SUCCESS, result.getCode());
        assertEquals("修改成功", result.getData());
    }

    @Test
    void updateIsMisreport_InvalidKey_ShouldReturnError() {
        // Arrange
        String invalidSecretKey = "invalidKey";
        Long id = 1L;
        boolean setConfirmMisreport = true;
        AiAlarmInfoEntity aiAlarmInfoEntity = new AiAlarmInfoEntity();
        aiAlarmInfoEntity.setId(id);
        aiAlarmInfoEntity.setConfirmMisreport(setConfirmMisreport);

        when(aiAlarmInfoService.getById(any())).thenReturn(aiAlarmInfoEntity);
        when(aiAlarmInfoService.updateById(aiAlarmInfoEntity)).thenReturn(false);
        when(loginService.getKeys()).thenReturn(Arrays.asList(invalidSecretKey));

        // Act
        ResponseResult<String> result = misreportController.updateIsMisreport(invalidSecretKey, id, setConfirmMisreport);

        // Assert
        assertEquals(IConstants.RESULT_INT_ERROR, result.getCode());
        assertEquals("修改失败", result.getMessage());
    }
}
