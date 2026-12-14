package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.mapper.RegionMapper;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.video_server.mapper.AiAlarmInfoMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.HomePageMapper;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.vo.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomePageServiceImplTest {

    @Mock
    private EquipmentCameraMapper equipmentCameraMapper;
    @Mock
    private UserService userService;
    @InjectMocks
    private HomePageServiceImpl homePageService;
    @Mock
    private AiAlarmInfoMapper aiAlarmInfoMapper;
    @Mock
    private RegionMapper regionMapper;
    @Mock
    private HomePageMapper homePageMapper;
    @Mock
    private ResourcePackageService resourcePackageService;
    @Mock
    private RegionService regionService;
    @BeforeEach
    public void setUp() {
        // No additional setup required as dependencies are injected by Mockito
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), RegionEntity.class);
    }

    @Test
    void queryVideoEquipmentCount_ShouldReturnExpectedValues() {
        // Arrange
        DeviceCountVO deviceCountVO = new DeviceCountVO();
        deviceCountVO.setCount(100);
        deviceCountVO.setOnlineCount(80);

        when(equipmentCameraMapper.queryVideoEquipmentCount()).thenReturn(deviceCountVO);

        // Act
        DeviceCountVO actual = homePageService.queryVideoEquipmentCount();

        // Assert
        assertEquals(100, actual.getCount());
        assertEquals(80, actual.getOnlineCount());
        assertEquals(20, actual.getOfflineCount());
        assertEquals(new BigDecimal("0.80"), actual.getOnRate());
    }

    @Test
    void queryVideoEquipmentCount_WithZeroOnlineCount_ShouldReturnExpectedValues() {
        // Arrange
        DeviceCountVO deviceCountVO = new DeviceCountVO();
        deviceCountVO.setCount(100);
        deviceCountVO.setOnlineCount(0);

        when(equipmentCameraMapper.queryVideoEquipmentCount()).thenReturn(deviceCountVO);

        // Act
        DeviceCountVO actual = homePageService.queryVideoEquipmentCount();

        // Assert
        assertEquals(100, actual.getCount());
        assertEquals(0, actual.getOnlineCount());
        assertEquals(100, actual.getOfflineCount());
        assertEquals(new BigDecimal("0.00"), actual.getOnRate());
    }

    @Test
    void queryVideoEquipmentCount_WithFullOnlineCount_ShouldReturnExpectedValues() {
        // Arrange
        DeviceCountVO deviceCountVO = new DeviceCountVO();
        deviceCountVO.setCount(100);
        deviceCountVO.setOnlineCount(100);

        when(equipmentCameraMapper.queryVideoEquipmentCount()).thenReturn(deviceCountVO);

        // Act
        DeviceCountVO actual = homePageService.queryVideoEquipmentCount();

        // Assert
        assertEquals(100, actual.getCount());
        assertEquals(100, actual.getOnlineCount());
        assertEquals(0, actual.getOfflineCount());
        assertEquals(new BigDecimal("1.00"), actual.getOnRate());
    }

    @Test
    void getAlarmCount_ShouldReturnExpectedValues() {
        // Arrange
        Integer totalCount = 100;
        List<AlarmCountVO> alarmCountVOList = new ArrayList<>();
        AlarmCountVO vo1 = new AlarmCountVO();
        vo1.setAlarmCount(30);
        vo1.setAlarmName("AlarmType1");
        AlarmCountVO vo2 = new AlarmCountVO();
        vo2.setAlarmCount(70);
        vo2.setAlarmName("AlarmType2");
        alarmCountVOList.add(vo1);
        alarmCountVOList.add(vo2);

        when(aiAlarmInfoMapper.getTotalCount(null)).thenReturn(totalCount);
        when(aiAlarmInfoMapper.getAlarmCount(null)).thenReturn(alarmCountVOList);

        // Act
        List<AlarmCountVO> actual = homePageService.getAlarmCount();

        // Assert
        assertEquals(2, actual.size());
        assertEquals("AlarmType1", actual.get(0).getAlarmName());
        assertEquals(new BigDecimal("0.30"), actual.get(0).getAlarmRate());
        assertEquals("AlarmType2", actual.get(1).getAlarmName());
        assertEquals(new BigDecimal("0.70"), actual.get(1).getAlarmRate());
    }

    @Test
    void getUserResourceCount_ShouldReturnExpectedValues() {
        // Arrange
        UserResourceVO vo = new UserResourceVO();
        vo.setResourceCount(1);
        vo.setUserCount(1);
        when(homePageMapper.getUserResourceCount()).thenReturn(vo);
        // Act
        UserResourceVO actual = homePageService.getUserResourceCount();
        assertEquals(1, actual.getUserCount());
        assertEquals(1, actual.getResourceCount());
    }

    @Test
    void getCityCount_ShouldReturnExpectedValues() {
        // Arrange
        List<String> regionIds = new ArrayList<>();
        regionIds.add("regionId1");
        regionIds.add("regionId2");

        List<RegionEntity> regions = new ArrayList<>();
        RegionEntity region1 = new RegionEntity();
        region1.setId("regionId1");
        RegionEntity region2 = new RegionEntity();
        region2.setId("regionId2");
        regions.add(region1);
        regions.add(region2);

        UserResourceVO userResourceVO = new UserResourceVO();
        userResourceVO.setUserCount(300);
        userResourceVO.setResourceCount(150);

        List<RegionUserResourceVO> expected = new ArrayList<>();
        RegionUserResourceVO vo1 = new RegionUserResourceVO();
        vo1.setRegionCode("regionId1");
        vo1.setRegion("Region1");
        vo1.setUserCount(100);
        vo1.setResourceCount(50);
        expected.add(vo1);
        RegionUserResourceVO vo2 = new RegionUserResourceVO();
        vo2.setRegionCode("regionId2");
        vo2.setRegion("Region2");
        vo2.setUserCount(200);
        vo2.setResourceCount(100);
        expected.add(vo2);

        when(regionService.list(any())).thenReturn(regions);
        when(homePageMapper.getUserResourceCount()).thenReturn(userResourceVO);
        when(homePageMapper.getRegionUserResourceCount(regionIds)).thenReturn(expected);

        // Act
        List<RegionUserResourceVO> actual = homePageService.getCityCount();

        // Assert
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getRegionCode(), actual.get(i).getRegionCode());
            assertEquals(expected.get(i).getRegion(), actual.get(i).getRegion());
            assertEquals(expected.get(i).getUserCount(), actual.get(i).getUserCount());
            assertEquals(expected.get(i).getResourceCount(), actual.get(i).getResourceCount());
            assertEquals(BigDecimal.valueOf((float) expected.get(i).getUserCount() / 300).setScale(2, RoundingMode.HALF_UP), actual.get(i).getUserRate());
            assertEquals(BigDecimal.valueOf((float) expected.get(i).getResourceCount() / 150).setScale(2, RoundingMode.HALF_UP), actual.get(i).getResourceRate());
        }
    }
    @Test
    void showWeekResourceCount_ShouldReturnExpectedValues() {
        // Arrange
        List<WeekUserResourceVO> expected = new ArrayList<>();
        WeekUserResourceVO vo1 = new WeekUserResourceVO();
        vo1.setResourceCount(10);
        vo1.setUserCount(100);
        vo1.setStatisticalDate(new Date());
        expected.add(vo1);
        WeekUserResourceVO vo2 = new WeekUserResourceVO();
        vo2.setResourceCount(20);
        vo2.setUserCount(200);
        vo2.setStatisticalDate(new Date());
        expected.add(vo2);

        when(homePageMapper.showWeekUserResourceCount()).thenReturn(expected);

        // Act
        List<WeekUserResourceVO> actual = homePageService.showWeekResourceCount();

        // Assert
        assertEquals(expected, actual);
    }

    @Test
    void getRegionCount_ShouldReturnExpectedValues() {
        // Arrange
        String regionCode = "testRegionCode";
        String regionId = "testRegionId";

        UserResourceVO userResourceVO = new UserResourceVO();
        userResourceVO.setUserCount(300);
        userResourceVO.setResourceCount(150);

        List<RegionUserResourceVO> expected = new ArrayList<>();
        RegionUserResourceVO vo = new RegionUserResourceVO();
        vo.setRegionCode(regionId);
        vo.setRegion("testRegion");
        vo.setUserCount(100);
        vo.setResourceCount(50);
        expected.add(vo);

        when(regionMapper.getIdByCode(regionCode)).thenReturn(regionId);
        when(homePageMapper.getCountryUserResourceCount(regionId)).thenReturn(userResourceVO);
        when(homePageMapper.getCountryRegionUserResourceCount(regionId)).thenReturn(expected);

        // Act
        List<RegionUserResourceVO> actual = homePageService.getRegionCount(regionCode);

        // Assert
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getRegionCode(), actual.get(i).getRegionCode());
            assertEquals(expected.get(i).getRegion(), actual.get(i).getRegion());
            assertEquals(expected.get(i).getUserCount(), actual.get(i).getUserCount());
            assertEquals(expected.get(i).getResourceCount(), actual.get(i).getResourceCount());
            assertEquals(BigDecimal.valueOf((float) expected.get(i).getUserCount() / 300).setScale(2, RoundingMode.HALF_UP), actual.get(i).getUserRate());
            assertEquals(BigDecimal.valueOf((float) expected.get(i).getResourceCount() / 150).setScale(2, RoundingMode.HALF_UP), actual.get(i).getResourceRate());
        }
    }
}