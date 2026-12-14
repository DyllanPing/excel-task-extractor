package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.vo.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResourceControllerTest {

    MockedStatic<SessionUserUtils> sessionUserUtils = mockStatic(SessionUserUtils.class);
    private UserInfo mockUser;
    @InjectMocks
    private ResourceController resourceController;

    @Mock
    private ResourcePackageService resourcePackageService;
    @Mock
    private EquipmentCameraService equipmentCameraService;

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
    void testListEquipmentAlgorithm(){
        Long equipmentId = 1L;
        List<AiAlgorithmVO> list = new ArrayList<>();
        when(equipmentCameraService.checkCameraPermission(equipmentId)).thenReturn(new EquipmentCameraEntity());
        when(resourcePackageService.listEquipmentAlgorithm(equipmentId)).thenReturn(list);

        assertEquals(list, resourceController.listEquipmentAlgorithm(equipmentId).getData());
    }


    @Test
    void testListUserAlgorithm(){
        // Arrange
        List<AiAlgorithmVO> aiAlgorithmVOListlist = new ArrayList<>();
        AiAlgorithmVO aiAlgorithmVO = new AiAlgorithmVO();
        aiAlgorithmVO.setId(1L);
        aiAlgorithmVOListlist.add(aiAlgorithmVO);

        List<AiAlgorithmEntity> aiAlgorithmEntityList = new ArrayList<>();
        AiAlgorithmEntity aiAlgorithmEntity = new AiAlgorithmEntity();
        BeanUtils.copyProperties(aiAlgorithmVO, aiAlgorithmEntity);
        aiAlgorithmEntity.setId(1);
        aiAlgorithmEntityList.add(aiAlgorithmEntity);

        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(resourcePackageService.listUserAlgorithm(mockUser.getId())).thenReturn(aiAlgorithmVOListlist);
        assertEquals(aiAlgorithmEntityList,resourceController.listUserAlgorithm().getData());
    }

    @Test
    void testQueryUserDeviceService(){

        List<UserDeviceServiceListVO> userDeviceServiceList = new ArrayList<>();
        UserDeviceServiceListVO userDeviceServiceListVO = new UserDeviceServiceListVO();
        userDeviceServiceList.add(userDeviceServiceListVO);

        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(resourcePackageService.listUserDeviceService(mockUser.getId())).thenReturn(userDeviceServiceList);
        when(resourcePackageService.countUserFreeResource(mockUser.getId())).thenReturn(1);

        ResponseResult<UserDeviceServiceVO> response = resourceController.queryUserDeviceService();

        verify(resourcePackageService, times(1)).listUserDeviceService(mockUser.getId());
        verify(resourcePackageService, times(1)).countUserFreeResource(mockUser.getId());

        assertEquals(ResponseResult.success(new UserDeviceServiceVO()).getCode(), response.getCode());
        assertEquals(1, response.getData().getFreeResourceCount());
        assertEquals(userDeviceServiceList, response.getData().getUserDeviceServiceList());
    }

    @Test
    void testGetEquipmentConfiguredResource(){
        Long equipmentId = 1L;
        EquipmentResourceVO equipmentResourceVO = new EquipmentResourceVO();
        equipmentResourceVO.setEquipmentId("1");
        equipmentResourceVO.setResourceId("1");

        when(equipmentCameraService.checkCameraPermission(equipmentId)).thenReturn(new EquipmentCameraEntity());
        when(resourcePackageService.getEquipmentConfiguredResource(equipmentId)).thenReturn(equipmentResourceVO);

        ResponseResult<EquipmentResourceVO> response = resourceController.getEquipmentConfiguredResource(equipmentId);

        verify(equipmentCameraService, times(1)).checkCameraPermission(equipmentId);
        verify(resourcePackageService, times(1)).getEquipmentConfiguredResource(equipmentId);

        assertEquals(ResponseResult.success(equipmentResourceVO).getCode(), response.getCode());
        assertEquals(equipmentResourceVO, response.getData());
    }

    @Test
    void testListEquipmentAlgorithmConfiguration(){
        Long equipmentId = 1L;
        List<AlgorithmConfigurationVO> list = new ArrayList<>();
        when(equipmentCameraService.checkCameraPermission(equipmentId)).thenReturn(new EquipmentCameraEntity());
        when(resourcePackageService.listEquipmentAlgorithmConfiguration(equipmentId)).thenReturn(list);

        assertEquals(list, resourceController.listEquipmentAlgorithmConfiguration(equipmentId).getData());
    }

    @Test
    void testPageUserResource() {
        Integer pageNum = 1;
        Integer pageSize = 10;
        String resourceInfo = "test";
        LocalDate startTime = LocalDate.now();
        LocalDate endTime = LocalDate.now();

        IPage<PageUserResourceVO> page = mock(IPage.class);
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(resourcePackageService.pageUserResource(mockUser.getId(), pageNum, pageSize, resourceInfo, startTime, endTime, null, null, null)).thenReturn(page);

        ResponseResult<IPage<PageUserResourceVO>> response = resourceController.pageUserResource(pageNum, pageSize, resourceInfo, startTime, endTime, null, null, null);

        verify(resourcePackageService, times(1)).pageUserResource(mockUser.getId(), pageNum, pageSize, resourceInfo, startTime, endTime, null, null, null);
        assertEquals(page, response.getData());
    }

    @Test
    void testListResourceAlgorithm() {
        Long resourceId = 1L;
        List<AiAlgorithmEntity> list = new ArrayList<>();
        ResourcePackageEntity resourcePackageEntity = new ResourcePackageEntity();
        resourcePackageEntity.setUserId(1L);
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(resourcePackageService.getById(resourceId)).thenReturn(resourcePackageEntity);
        when(resourcePackageService.listResourceAlgorithm(resourceId)).thenReturn(list);

        ResponseResult<List<AiAlgorithmEntity>> response = resourceController.listResourceAlgorithm(resourceId);

        verify(resourcePackageService, times(1)).getById(resourceId);
        verify(resourcePackageService, times(1)).listResourceAlgorithm(resourceId);
        assertEquals(list, response.getData());
    }

    @Test
    void testListResourceAlgorithm_NoPermission() {
        Long resourceId = 1L;
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(resourcePackageService.getById(resourceId)).thenReturn(null);

        ResponseResult<List<AiAlgorithmEntity>> response = resourceController.listResourceAlgorithm(resourceId);

        verify(resourcePackageService, times(1)).getById(resourceId);
        assertEquals(IConstants.NO_PERMISSION, response.getMessage());
    }

    @Test
    void testGetFreeResource() {
        List<ResourcePackageVO> list = new ArrayList<>();
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(mockUser);
        when(resourcePackageService.listUserFreeResource(mockUser.getId())).thenReturn(list);

        ResponseResult<List<ResourcePackageVO>> response = resourceController.getFreeResource(1l);

        verify(resourcePackageService, times(1)).listUserFreeResource(mockUser.getId());
        assertEquals(list, response.getData());
    }
}
