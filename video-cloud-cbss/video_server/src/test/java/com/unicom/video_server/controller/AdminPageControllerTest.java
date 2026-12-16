package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.vo.RegionVO;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.PageDeviceDTO;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.HomePageService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.vo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminPageControllerTest {

    @Mock
    private EquipmentCameraService equipmentCameraService;

    @InjectMocks
    private AdminPageController adminPageController;

    @Mock
    private HomePageService homePageService;
    @Mock
    private RegionService regionService;

    @Mock
    private ResourcePackageService resourcePackageService;

    // 预留：如需mock静态 SessionUserUtils 再启用
    // private MockedStatic<SessionUserUtils> sessionUserUtils;


    @BeforeEach
    public void setUp() {
        // Setup can be done here if needed
    }

    @Test
    void testGetDeviceCount_ValidRequest_ReturnsSuccessResponse() {
        // Arrange
        DeviceCountVO deviceCountVO = new DeviceCountVO();
        deviceCountVO.setCount(10);
        deviceCountVO.setOfflineCount(3);
        deviceCountVO.setOnRate(new BigDecimal("0.7"));
        deviceCountVO.setOnlineCount(7);

        when(homePageService.queryVideoEquipmentCount()).thenReturn(deviceCountVO);

        // Act
        ResponseResult<DeviceCountVO> response = adminPageController.getDeviceCount();

        // Assert
        assertEquals(200, response.getCode());
        assertEquals(deviceCountVO, response.getData());
    }

    @Test
    public void testGetAlarmCount_ValidRequest_ReturnsSuccessResponse() {
        // Arrange
        List<AlarmCountVO> alarmCountList = new ArrayList<>();
        AlarmCountVO alarmCountVO = new AlarmCountVO();
        alarmCountVO.setAlarmCount(10);
        alarmCountVO.setAlarmName("Test Alarm");
        alarmCountVO.setAlarmRate(new java.math.BigDecimal("0.5"));
        alarmCountList.add(alarmCountVO);

        when(homePageService.getAlarmCount()).thenReturn(alarmCountList);

        // Act
        ResponseResult<List<AlarmCountVO>> response = adminPageController.getAlarmCount();

        // Assert
        assertEquals(200, response.getCode());
        assertEquals(alarmCountList, response.getData());
    }

    @Test
    void testGetUserResourceCount_ValidRequest_ReturnsSuccessResponse() {
        // Arrange
        UserResourceVO userResourceVO = new UserResourceVO();

        userResourceVO.setResourceCount(35);
        userResourceVO.setUserCount(100);

        when(homePageService.getUserResourceCount()).thenReturn(userResourceVO);

        // Act
        ResponseResult<UserResourceVO> response = adminPageController.getUserResourceCount();

        // Assert
        assertEquals(200, response.getCode());
        assertEquals(userResourceVO, response.getData());
    }

    @Test
    void testGetRegionUserResourceCount_ValidRequest_ReturnsSuccessResponse() {
        // Arrange
        List<RegionUserResourceVO> regionUserResourceCount = new ArrayList<>();
        RegionUserResourceVO regionVO = new RegionUserResourceVO();
        regionVO.setRegion("Test Region");
        regionVO.setRegionCode("R1");
        regionVO.setResourceCount(100);
        regionVO.setResourceRate(BigDecimal.valueOf(0.5));
        regionVO.setUserCount(50);
        regionVO.setUserRate(BigDecimal.valueOf(0.25));
        regionUserResourceCount.add(regionVO);

        when(homePageService.getCityCount()).thenReturn(regionUserResourceCount);

        // Act
        ResponseResult<List<RegionUserResourceVO>> response = adminPageController.getRegionUserResourceCount();

        // Assert
        assertEquals(200, response.getCode());
        assertEquals(regionUserResourceCount, response.getData());
    }

    @Test
    void testShowWeekResourceCount_ValidRequest_ReturnsSuccessResponse() {
        // Arrange
        List<WeekUserResourceVO> weekUserResourceVOList = new ArrayList<>();
        WeekUserResourceVO weekUserResourceVO = new WeekUserResourceVO();
        weekUserResourceVO.setResourceCount(50);
        weekUserResourceVO.setStatisticalDate(new Date());
        weekUserResourceVO.setUserCount(100);
        weekUserResourceVOList.add(weekUserResourceVO);

        when(homePageService.showWeekResourceCount()).thenReturn(weekUserResourceVOList);

        // Act
        ResponseResult<List<WeekUserResourceVO>> response = adminPageController.showWeekResourceCount();

        // Assert
        assertEquals(200, response.getCode());
        assertEquals(weekUserResourceVOList, response.getData());
    }

    @Test
    void testGetCountryRegionUserResourceCount_ValidRequest_ReturnsSuccessResponse() {
        // Arrange
        String regionCode = "R1";
        List<RegionUserResourceVO> regionUserResourceCount = new ArrayList<>();
        RegionUserResourceVO regionVO = new RegionUserResourceVO();
        regionVO.setRegion("Test Region");
        regionVO.setRegionCode("R1");
        regionVO.setResourceCount(100);
        regionVO.setResourceRate(BigDecimal.valueOf(0.5));
        regionVO.setUserCount(50);
        regionVO.setUserRate(BigDecimal.valueOf(0.25));
        regionUserResourceCount.add(regionVO);

        when(homePageService.getRegionCount(regionCode)).thenReturn(regionUserResourceCount);

        // Act
        ResponseResult<List<RegionUserResourceVO>> response = adminPageController.getCountryRegionUserResourceCount(regionCode);

        // Assert
        assertEquals(200, response.getCode());
    }

    @Test
    void testPageDevice_UserIsAdmin_ReturnsSuccess() {
        // Arrange
        PageDeviceDTO pageDeviceDTO = new PageDeviceDTO();
        @SuppressWarnings("unchecked")
        IPage<PageDeviceVO> mockIPage = (IPage<PageDeviceVO>) mock(IPage.class);
        when(equipmentCameraService.pageDevice(pageDeviceDTO)).thenReturn(mockIPage);

        // Act
        ResponseResult<IPage<PageDeviceVO>> result = adminPageController.pageDevice(pageDeviceDTO);

        // Assert
        verify(equipmentCameraService, times(1)).pageDevice(pageDeviceDTO);
        verifyNoMoreInteractions(equipmentCameraService);
        assertEquals(ResponseResult.class, result.getClass());
        assertEquals(mockIPage, result.getData());

    }


    @Test
    void pageAlgorithm_UserIsAdmin_ReturnsSuccess() {
        Integer pageNum = 1;
        Integer pageSize = 10;
        String resourceName = null;
        String orderStart = null;
        String orderEnd = null;
        String username = "1";
        String serialNumber = null;
        String resourceId = null;
        Integer resourceType = 1;
        String orderSource = null;

        @SuppressWarnings("unchecked")
        IPage<PageResourceVO> mockPage = (IPage<PageResourceVO>) mock(IPage.class);
        when(resourcePackageService.pageAlgorithm(eq(pageNum), eq(pageSize), eq(resourceName), eq(orderStart), eq(orderEnd),
                eq(username), eq(serialNumber), eq(resourceId), eq(resourceType), eq(orderSource))).thenReturn(mockPage);

        ResponseResult<IPage<PageResourceVO>> response = adminPageController.pageAlgorithm(pageNum, pageSize, resourceName, orderStart,
                orderEnd, username, serialNumber, resourceId, resourceType, orderSource);

        assertEquals(IConstants.RESULT_INT_SUCCESS, response.getCode());
        assertEquals(mockPage, response.getData());
        verify(resourcePackageService).pageAlgorithm(1, 10, null, null, null, "1", null, null, 1, null);
    }


    @Test
    void getAlgorithmData_ValidRequest_ReturnsSuccessResponse() {
        // Arrange
        String resource = "testResource";
        String orderStart = "2023-01-01";
        String orderEnd = "2023-01-31";
        String serialNumber = "SN001";
        String resourceId = "123";
        ResourceDataVO mockData = new ResourceDataVO();
        mockData.setTotal(100);
        mockData.setUsingCount(50);
        mockData.setNotUsingCount(30);
        mockData.setOutPeriodCount(20);

        when(resourcePackageService.getAlgorithmData(resource, orderStart, orderEnd, null, serialNumber, resourceId)).thenReturn(mockData);

        // Act
        ResponseResult<ResourceDataVO> response = adminPageController.getAlgorithmData(resource, orderStart, orderEnd, null, serialNumber, resourceId);

        // Assert
        assertEquals(IConstants.RESULT_INT_SUCCESS, response.getCode());
        assertEquals(mockData, response.getData());
        verify(resourcePackageService).getAlgorithmData(resource, orderStart, orderEnd, null, serialNumber, resourceId);
    }

    @Test
    void getAlgorithmData_NoParameters_ReturnsSuccessResponse() {
        // Arrange
        ResourceDataVO mockData = new ResourceDataVO();
        mockData.setTotal(100);
        mockData.setUsingCount(50);
        mockData.setNotUsingCount(30);
        mockData.setOutPeriodCount(20);

        when(resourcePackageService.getAlgorithmData(null, null, null, null, null, null)).thenReturn(mockData);

        // Act
        ResponseResult<ResourceDataVO> response = adminPageController.getAlgorithmData(null, null, null, null, null, null);

        // Assert
        assertEquals(IConstants.RESULT_INT_SUCCESS, response.getCode());
        assertEquals(mockData, response.getData());
        verify(resourcePackageService).getAlgorithmData(null, null, null, null, null, null);
    }

    @Test
    void getUserByRegion_ValidRequest_ReturnsSuccessResponse() {
        // Arrange
        String regionId = "R1";
        List<RegionVO> mockUsers = new ArrayList<>();
        RegionVO user = new RegionVO();
        user.setId("U1");
        user.setName("John Doe");
        mockUsers.add(user);

        when(regionService.getUserByRegion(regionId)).thenReturn(mockUsers);

        // Act
        ResponseResult<List<RegionVO>> response = adminPageController.getUser(regionId);

        // Assert
        assertEquals(200, response.getCode());
        assertEquals(mockUsers, response.getData());
        verify(regionService).getUserByRegion(regionId);
    }

    @Test
    void getUserByRegion_NoUsers_ReturnsEmptyList() {
        // Arrange
        String regionId = "R1";
        List<RegionVO> mockUsers = new ArrayList<>();

        when(regionService.getUserByRegion(regionId)).thenReturn(mockUsers);

        // Act
        ResponseResult<List<RegionVO>> response = adminPageController.getUser(regionId);

        // Assert
        assertEquals(200, response.getCode());
        assertEquals(mockUsers, response.getData());
        verify(regionService).getUserByRegion(regionId);
    }

}
