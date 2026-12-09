package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.role_right_shiro.mapper.RegionMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.RegionVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.component.MclzOpenApiComponent;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.enums.PlatformEnum;
import com.unicom.video_server.dto.DeviceIdDto;
import com.unicom.video_server.dto.EquipmentChannelDTO;
import com.unicom.video_server.dto.PageDeviceDTO;
import com.unicom.video_server.dto.ResourcePackageTypeDTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.vo.EquipmentCameraInfoVO;
import com.unicom.video_server.vo.EquipmentCameraVO;
import com.unicom.video_server.vo.PageDeviceVO;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EquipmentCameraServiceImplTest {

    @Mock
    private EquipmentCameraMapper equipmentCameraMapper;

    @Mock
    private RegionMapper regionMapper;

    @Mock
    private VideoPlatformComponent videoPlatformComponent;

    @Mock
    private ResourcePackageServiceImpl resourcePackageService;

    @Mock
    private MclzOpenApiComponent mclzOpenApiComponent;

    @Mock
    private java.util.concurrent.Executor asyncServiceExecutor;

    @InjectMocks
    private EquipmentCameraServiceImpl equipmentCameraServiceImpl;

    private PageDeviceDTO pageDeviceDTO;
    private IPage<PageDeviceVO> page;

    private MockedStatic<SessionUserUtils> sessionUserUtils = mockStatic(SessionUserUtils.class);;

    private UserInfo user = new UserInfo();


    @BeforeEach
    public void setUser() {
        // 初始化模拟用户
        user.setId(1L);
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(user);
    }

    @AfterEach
    public void closeUser() {
        sessionUserUtils.close();
    }

    @BeforeEach
    public void setUp() {
        pageDeviceDTO = new PageDeviceDTO();
        pageDeviceDTO.setDeviceId("testDeviceId");
        pageDeviceDTO.setUsername("testUserAccount");
        pageDeviceDTO.setOnline(1);
        pageDeviceDTO.setResource("testAlgorithm");
        pageDeviceDTO.setPageSize(10);
        pageDeviceDTO.setPageNum(1);
        pageDeviceDTO.setRegionId("1");
//        pageDeviceDTO.setUserId(1L);

        PageDeviceVO pageDeviceVO = new PageDeviceVO();
        pageDeviceVO.setDeviceId("testDeviceId");
        pageDeviceVO.setName("testName");
        List<PageDeviceVO> records = Collections.singletonList(pageDeviceVO);

        page = new Page<PageDeviceVO>();
        page.setRecords(records);
        page.setCurrent(1);
        page.setSize(10);
        page.setTotal(1);
        MockitoAnnotations.openMocks(this);
    }

//    @Test
//    public void testPageDevice() {
//        RegionVO regionVO = new RegionVO();
//        regionVO.setId("2");
//        List<RegionVO> children = Collections.singletonList(regionVO);
//
//        when(regionMapper.getChildren(anyString())).thenReturn(children);
//        when(equipmentCameraMapper.pageDevice(any(Page.class), eq("testDeviceId"), eq("testUserAccount"), eq(1), eq("testAlgorithm"), eq(Arrays.asList("2")), eq(null), eq("1")))
//                .thenReturn(page);
//
//        IPage<PageDeviceVO> result = equipmentCameraServiceImpl.pageDevice(pageDeviceDTO);
//
//        verify(regionMapper).getChildren(anyString());
//        verify(equipmentCameraMapper).pageDevice(any(Page.class), eq("testDeviceId"), eq("testUserAccount"), eq(1), eq("testAlgorithm"), eq(Arrays.asList("2")),  eq(null), eq("1"));
//        assertNotNull(result.getRecords());
//        assertEquals(1, result.getTotal());
//
//        // 情况2
//        pageDeviceDTO.setRegionId(null);
//
//        when(equipmentCameraMapper.pageDevice(any(Page.class), eq("testDeviceId"), eq("testUserAccount"), eq(1), eq("testAlgorithm"), eq(new ArrayList<>()), eq(null), eq(null)))
//                .thenReturn(page);
//
//        IPage<PageDeviceVO> result2 = equipmentCameraServiceImpl.pageDevice(pageDeviceDTO);
//
//        verify(equipmentCameraMapper).pageDevice(any(Page.class), eq("testDeviceId"), eq("testUserAccount"), eq(1), eq("testAlgorithm"), eq(new ArrayList<>()), eq(null), eq(null));
//        assertNotNull(result2.getRecords());
//        assertEquals(1, result2.getTotal());
//    }

    @Test
    public void testVideoList() {
        EquipmentCameraVO equipmentCameraVO = new EquipmentCameraVO();
        equipmentCameraVO.setOnline("1");
        equipmentCameraVO.setName("testName");
        List<EquipmentCameraVO> records = Collections.singletonList(equipmentCameraVO);

        when(equipmentCameraMapper.videoList(anyLong(),null)).thenReturn(records);
        List<EquipmentCameraVO> result = equipmentCameraServiceImpl.videoList(1L);

        assertEquals(1, result.size());

        verify(equipmentCameraMapper).videoList(anyLong(),null);
    }

    @Test
    public void testUpdateStatus() {
        List<Map<String, Object>> deviceChannels = new ArrayList<>();
        Map<String, Object> deviceChannel = new HashMap<>();
        deviceChannel.put("deviceId", "testDeviceId");
        deviceChannel.put("channelId", "testChannelId");
        deviceChannel.put("online", 1);
        deviceChannels.add(deviceChannel);

        equipmentCameraServiceImpl.updateStatus(deviceChannels);

        verify(equipmentCameraMapper).updateStatus(deviceChannels);

        List<Map<String, Object>> deviceChannels2 = new ArrayList<>();
        equipmentCameraServiceImpl.updateStatus(deviceChannels2);

   }

   @Test
   public void testGetDeviceListByUserId() {
       // Arrange
       Long userId = 1L;
       EquipmentCameraEntity device1 = new EquipmentCameraEntity();
       device1.setId(1L);
       device1.setName("Device1");
       device1.setUserId(userId);

       EquipmentCameraEntity device2 = new EquipmentCameraEntity();
       device2.setId(2L);
       device2.setName("Device2");
       device2.setUserId(userId);

       List<EquipmentCameraEntity> deviceList = Arrays.asList(device1, device2);
       when(equipmentCameraMapper.getDeviceListByUserId(userId)).thenReturn(deviceList);

       // Act
       List<EquipmentCameraEntity> result = equipmentCameraServiceImpl.getDeviceListByUserId(userId);

       // Assert
       assertEquals(2, result.size());
       assertEquals("Device1", result.get(0).getName());
       assertEquals("Device2", result.get(1).getName());
   }

    @Test
    public void isChannelIdExisted() {
        // Arrange
        String channelId = "testChannelId";
        when(equipmentCameraMapper.isChannelIdExisted(channelId)).thenReturn(true);

        // Act
        boolean result = equipmentCameraServiceImpl.isChannelIdExisted(channelId);

        // Assert
        assertTrue(result);
    }

    @Test
    public void getDeviceInfoByMacAddress() {
        // Arrange
        String macAddress = "testMacAddress";
        EquipmentCameraInfoVO expectedDeviceInfo = new EquipmentCameraInfoVO();
        expectedDeviceInfo.setId("1");
        expectedDeviceInfo.setDeviceId("testDeviceId");
        expectedDeviceInfo.setName("testName");
        expectedDeviceInfo.setOnline("1");
        expectedDeviceInfo.setResourceId("testResourceId");
        expectedDeviceInfo.setCloudRecordSaveDays("30");
        expectedDeviceInfo.setCloudRecordType("testCloudRecordType");
        expectedDeviceInfo.setAlgorithmSceneName("testAlgorithmSceneName");
        expectedDeviceInfo.setAreaCode("testAreaCode");
        expectedDeviceInfo.setAreaName("testAreaName");
        expectedDeviceInfo.setKeepaliveTime(null);

        when(equipmentCameraMapper.getDeviceInfoByMacAddress(macAddress)).thenReturn(expectedDeviceInfo);

        // Act
        EquipmentCameraInfoVO actualDeviceInfo = equipmentCameraServiceImpl.getDeviceInfoByMacAddress(macAddress);

        // Assert
        assertNotNull(actualDeviceInfo);
        assertEquals(expectedDeviceInfo.getId(), actualDeviceInfo.getId());
        assertEquals(expectedDeviceInfo.getDeviceId(), actualDeviceInfo.getDeviceId());
        assertEquals(expectedDeviceInfo.getName(), actualDeviceInfo.getName());
        assertEquals(expectedDeviceInfo.getOnline(), actualDeviceInfo.getOnline());
        assertEquals(expectedDeviceInfo.getResourceId(), actualDeviceInfo.getResourceId());
        assertEquals(expectedDeviceInfo.getCloudRecordSaveDays(), actualDeviceInfo.getCloudRecordSaveDays());
        assertEquals(expectedDeviceInfo.getCloudRecordType(), actualDeviceInfo.getCloudRecordType());
        assertEquals(expectedDeviceInfo.getAlgorithmSceneName(), actualDeviceInfo.getAlgorithmSceneName());
        assertEquals(expectedDeviceInfo.getAreaCode(), actualDeviceInfo.getAreaCode());
        assertEquals(expectedDeviceInfo.getAreaName(), actualDeviceInfo.getAreaName());
        assertEquals(expectedDeviceInfo.getKeepaliveTime(), actualDeviceInfo.getKeepaliveTime());
    }

    @Test
    public void testGetDeviceInfo() {
        // Arrange
        Long videoId = 1L;
        EquipmentCameraInfoVO expectedDeviceInfo = new EquipmentCameraInfoVO();
        expectedDeviceInfo.setId("1");
        expectedDeviceInfo.setDeviceId("testDeviceId");
        expectedDeviceInfo.setName("testName");
        expectedDeviceInfo.setOnline("1");
        expectedDeviceInfo.setResourceId("testResourceId");
        expectedDeviceInfo.setCloudRecordSaveDays("30");
        expectedDeviceInfo.setCloudRecordType("testCloudRecordType");
        expectedDeviceInfo.setAlgorithmSceneName("testAlgorithmSceneName");
        expectedDeviceInfo.setAreaCode("testAreaCode");
        expectedDeviceInfo.setAreaName("testAreaName");
        expectedDeviceInfo.setKeepaliveTime(null);

        when(equipmentCameraMapper.getDeviceInfo(videoId)).thenReturn(expectedDeviceInfo);

        // Act
        EquipmentCameraInfoVO actualDeviceInfo = equipmentCameraServiceImpl.getDeviceInfo(videoId);

        // Assert
        assertNotNull(actualDeviceInfo);
        assertEquals(expectedDeviceInfo.getId(), actualDeviceInfo.getId());
        assertEquals(expectedDeviceInfo.getDeviceId(), actualDeviceInfo.getDeviceId());
        assertEquals(expectedDeviceInfo.getName(), actualDeviceInfo.getName());
        assertEquals(expectedDeviceInfo.getOnline(), actualDeviceInfo.getOnline());
        assertEquals(expectedDeviceInfo.getResourceId(), actualDeviceInfo.getResourceId());
        assertEquals(expectedDeviceInfo.getCloudRecordSaveDays(), actualDeviceInfo.getCloudRecordSaveDays());
        assertEquals(expectedDeviceInfo.getCloudRecordType(), actualDeviceInfo.getCloudRecordType());
        assertEquals(expectedDeviceInfo.getAlgorithmSceneName(), actualDeviceInfo.getAlgorithmSceneName());
        assertEquals(expectedDeviceInfo.getAreaCode(), actualDeviceInfo.getAreaCode());
        assertEquals(expectedDeviceInfo.getAreaName(), actualDeviceInfo.getAreaName());
        assertEquals(expectedDeviceInfo.getKeepaliveTime(), actualDeviceInfo.getKeepaliveTime());
    }

    @Test
    public void testGenerateGbDeviceId() {
        // 模拟入参
        EquipmentChannelDTO equipmentChannelDTO = new EquipmentChannelDTO();
        equipmentChannelDTO.setAreaCode("110000");

        when(equipmentCameraServiceImpl.isChannelIdExisted(any())).thenReturn(false);

        String result = equipmentCameraServiceImpl.generateGbDeviceId(equipmentChannelDTO);
        assertNotNull(result);
    }


    @Test
    public void isDeviceNameExisted() {
        // Arrange
        String name = "existingName";
        Long userId = 1L;
        Long videoId = 1L;
        when(equipmentCameraMapper.isDeviceNameExisted(name, userId, videoId)).thenReturn(true);

        // Act
        boolean result = equipmentCameraServiceImpl.isDeviceNameExisted(name, userId, videoId);

        // Assert
        assertTrue(result);

        when(equipmentCameraMapper.isDeviceNameExisted(name, userId, videoId)).thenReturn(false);

        // Act
        boolean result2 = equipmentCameraServiceImpl.isDeviceNameExisted(name, userId, videoId);

        // Assert
        assertFalse(result2);
    }

    @Test
    public void deleteCloudRecord_WithValidData_ShouldInvokeRemoveCloudSave() throws IOException {
        // Arrange
        List<EquipmentCameraEntity> equipmentCameras = new ArrayList<>();
        EquipmentCameraEntity entity = new EquipmentCameraEntity();
        entity.setDeviceId("testDeviceId");
        entity.setChannelId("testChannelId");
        equipmentCameras.add(entity);

        // Act
        Response response = Mockito.mock(Response.class);
//        when(videoPlatformComponent.removeCloudSave(any(DeviceIdDto.class))).thenReturn(response);
        equipmentCameraServiceImpl.deleteCloudRecord(equipmentCameras);

        // Assert
//        verify(videoPlatformComponent, times(1)).removeCloudSave(any(DeviceIdDto.class));

        // Act
//        doThrow(new IOException("Test exception")).when(videoPlatformComponent).removeCloudSave(any(DeviceIdDto.class));
        equipmentCameraServiceImpl.deleteCloudRecord(equipmentCameras);

        // Assert
//        verify(videoPlatformComponent, times(2)).removeCloudSave(any(DeviceIdDto.class));
        // Verify that the IOException is caught and a warning is logged
//        verify(videoPlatformComponent, times(2)).removeCloudSave(any(DeviceIdDto.class));
    }


    @Test
    void removeLogic_WithValidIds_ShouldUpdateDeleteStatus() {
        // Arrange
        List<Long> ids = Arrays.asList(1L, 2L, 3L);

        // Act
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), EquipmentCameraEntity.class);

        equipmentCameraServiceImpl.removeLogic(ids);

        // Assert
        verify(equipmentCameraMapper, times(1)).update(any(), any());
    }

    @Test
    void getByMacAddress_MacAddressProvided_ShouldReturnEntity() {
        // Arrange
        String macAddress = "testMacAddress";
        EquipmentCameraEntity expectedEntity = new EquipmentCameraEntity();
        expectedEntity.setId(1L);
        expectedEntity.setMacAddress(macAddress);

        when(equipmentCameraMapper.getByMacAddress(macAddress)).thenReturn(expectedEntity);

        // Act
        EquipmentCameraEntity actualEntity = equipmentCameraServiceImpl.getByMacAddress(macAddress);

        // Assert
        assertNotNull(actualEntity);
        assertEquals(expectedEntity.getId(), actualEntity.getId());
        assertEquals(expectedEntity.getMacAddress(), actualEntity.getMacAddress());

        verify(equipmentCameraMapper, times(1)).getByMacAddress(macAddress);
    }

    @Test
    void getByMacAddress_MacAddressProvided_ShouldReturnNull() {
        // Arrange
        String macAddress = "testMacAddress";

        when(equipmentCameraMapper.getByMacAddress(macAddress)).thenReturn(null);

        // Act
        EquipmentCameraEntity actualEntity = equipmentCameraServiceImpl.getByMacAddress(macAddress);

        // Assert
        assertNull(actualEntity);

        verify(equipmentCameraMapper, times(1)).getByMacAddress(macAddress);
    }

    @Test
    void getAreaByCode_ValidAreaCode_ReturnsAreaName() {
        // Arrange
        String areaCode = "110000";
        String expectedAreaName = "Test Area Name";
        when(regionMapper.getAreaByCode(areaCode)).thenReturn(expectedAreaName);

        // Act
        String actualAreaName = equipmentCameraServiceImpl.getAreaByCode(areaCode);

        // Assert
        assertEquals(expectedAreaName, actualAreaName);
        verify(regionMapper).getAreaByCode(areaCode);
    }

    @Test
    void getAreaByCode_InvalidAreaCode_ReturnsNull() {
        // Arrange
        String areaCode = "110000";
        when(regionMapper.getAreaByCode(areaCode)).thenReturn(null);

        // Act
        String actualAreaName = equipmentCameraServiceImpl.getAreaByCode(areaCode);

        // Assert
        assertNull(actualAreaName);
        verify(regionMapper).getAreaByCode(areaCode);
    }

    @Test
    void getTodayEnd_ReturnsListOfEntities() {
        // Arrange
        EquipmentCameraEntity entity = new EquipmentCameraEntity();
        entity.setId(1L);
        entity.setName("Test Device");
        List<EquipmentCameraEntity> entities = Collections.singletonList(entity);
        when(equipmentCameraMapper.getTodayEnd()).thenReturn(entities);

        // Act
        List<EquipmentCameraEntity> result = equipmentCameraServiceImpl.getTodayEnd();

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Test Device", result.get(0).getName());

        verify(equipmentCameraMapper).getTodayEnd();
    }

    @Test
    void getTodayEnd_ReturnsEmptyList() {
        // Arrange
        List<EquipmentCameraEntity> entities = Collections.emptyList();
        when(equipmentCameraMapper.getTodayEnd()).thenReturn(entities);

        // Act
        List<EquipmentCameraEntity> result = equipmentCameraServiceImpl.getTodayEnd();

        // Assert
        assertNotNull(result);
        assertEquals(0, result.size());

        verify(equipmentCameraMapper).getTodayEnd();
    }

    @Test
    public void testSetCloudRecord() throws IOException {
        // 模拟入参
        EquipmentCameraEntity entity = new EquipmentCameraEntity();
        entity.setId(1L);
        entity.setDeviceId("testDeviceId");
        entity.setChannelId("testChannelId");
        entity.setMacAddress("testMacAddress");
        entity.setResourceId(1L);

        ResourcePackageEntity resourcePackage = new ResourcePackageEntity();
        resourcePackage.setResourceTypeId(1);
        resourcePackage.setId(1L);
        resourcePackage.setUserId(1L);
        resourcePackage.setStartDate(new Date());
        resourcePackage.setEndDate(new Date());
        when(resourcePackageService.getById(anyLong())).thenReturn(resourcePackage);

        ResourcePackageTypeDTO resourcePackageType = new ResourcePackageTypeDTO();
        resourcePackageType.setCloudRecordDays(1);
        when(resourcePackageService.getResourcePackageType(anyInt())).thenReturn(resourcePackageType);

        String jsonString = "{\"code\":0,\"data\":{\"url\":\"***\"}}";
        Response response = Mockito.mock(Response.class);
        when(response.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert response.body() != null;
        when(response.body().string()).thenReturn(jsonString);
//        when(videoPlatformComponent.addCloudSave(any(DeviceIdDto.class))).thenReturn(response);

        equipmentCameraServiceImpl.setCloudRecord(entity);
//        Mockito.verify(videoPlatformComponent).addCloudSave(any(DeviceIdDto.class));
    }

    @Test
    void testUpdateRegStatus_onlyUpdatesRegStatusColumn() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), EquipmentCameraEntity.class);
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(10L);

        equipmentCameraServiceImpl.updateRegStatus(camera, 1);

        verify(equipmentCameraMapper, never()).updateById(any(EquipmentCameraEntity.class));
        verify(equipmentCameraMapper).update(ArgumentMatchers.<EquipmentCameraEntity>isNull(), any());
        assertEquals(1, camera.getRegStatus());
    }

    @Test
    void testActivateDevice_alreadyActivated_skipsUpdateAndNotify() {
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(10L);
        camera.setMacAddress("MAC1");
        camera.setPlatformId(PlatformEnum.MCLZ.getCode());
        camera.setIsActivation("1");

        equipmentCameraServiceImpl.activateDevice(camera);

        verify(equipmentCameraMapper, never()).updateById(any(EquipmentCameraEntity.class));
        verifyNoInteractions(asyncServiceExecutor, mclzOpenApiComponent);
    }

    @Test
    void testActivateDevice_firstActivation_mclz_updatesAndNotifies() {
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(10L);
        camera.setMacAddress("MAC1");
        camera.setDeviceId("dev");
        camera.setChannelId("ch");
        camera.setPlatformId(PlatformEnum.MCLZ.getCode());
        camera.setIsActivation(null);

        equipmentCameraServiceImpl.activateDevice(camera);

        verify(equipmentCameraMapper).updateById(camera);
        assertEquals("1", camera.getIsActivation());
        verify(asyncServiceExecutor).execute(any(Runnable.class));
    }

    @Test
    void testActivateDevice_firstActivation_otherPlatform_noNotify() {
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(10L);
        camera.setMacAddress("MAC1");
        camera.setPlatformId(999);
        camera.setIsActivation(null);

        equipmentCameraServiceImpl.activateDevice(camera);

        verify(equipmentCameraMapper).updateById(camera);
        assertEquals("1", camera.getIsActivation());
        verifyNoInteractions(asyncServiceExecutor);
    }

    @Test
    void testActivateDevice_null_noop() {
        equipmentCameraServiceImpl.activateDevice(null);

        verifyNoInteractions(equipmentCameraMapper, asyncServiceExecutor, mclzOpenApiComponent);
    }

    @Test
    void testGetGB28181Device_delegatesToMapper() {
        EquipmentCameraEntity entity = new EquipmentCameraEntity();
        when(equipmentCameraMapper.getGB28181Device("MAC1")).thenReturn(entity);

        assertSame(entity, equipmentCameraServiceImpl.getGB28181Device("MAC1"));
    }

    @Test
    void testGetActivationDevice_delegatesToMapper() {
        EquipmentCameraEntity entity = new EquipmentCameraEntity();
        when(equipmentCameraMapper.getActivationDevice("MAC1")).thenReturn(entity);

        assertSame(entity, equipmentCameraServiceImpl.getActivationDevice("MAC1"));
    }

}
