package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.dto.ResourcePackageTypeDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import com.unicom.video_server.vo.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResourcePackageServiceImplTest {

    @Mock
    private ResourcePackageMapper mockResourcePackageMapper;

    @Mock
    private com.unicom.role_right_shiro.mapper.UserMapper mockUserMapper;

    @InjectMocks
    private ResourcePackageServiceImpl resourcePackageServiceImplUnderTest;

    @Test
    void testGetResourcePackageType() {
        // Setup
        // Configure ResourcePackageMapper.getResourcePackageType(...).
        final ResourcePackageTypeDTO resourcePackageTypeDTO = new ResourcePackageTypeDTO();
        resourcePackageTypeDTO.setId(0);
        resourcePackageTypeDTO.setCloudRecordDays(0);
        resourcePackageTypeDTO.setSceneId(0);
        resourcePackageTypeDTO.setCreateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        resourcePackageTypeDTO.setUpdateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        when(mockResourcePackageMapper.getResourcePackageType(0)).thenReturn(resourcePackageTypeDTO);

        // Run the test
        final ResourcePackageTypeDTO result = resourcePackageServiceImplUnderTest.getResourcePackageType(0);

        // Verify the results
        assertThat(result).isEqualTo(resourcePackageTypeDTO);
    }

    @Test
    void testCountUserFreeResource() {
        // Setup
        when(mockResourcePackageMapper.countUserFreeResource(0L)).thenReturn(0);

        // Run the test
        final Integer result = resourcePackageServiceImplUnderTest.countUserFreeResource(0L);

        // Verify the results
        assertThat(result).isEqualTo(0);
    }

    @Test
    void testListUserFreeResource() {
        // Setup
        final ResourcePackageVO resourcePackageVO = new ResourcePackageVO();
        resourcePackageVO.setId("id");
        resourcePackageVO.setOrderId("orderId");
        resourcePackageVO.setUserId(0L);
        resourcePackageVO.setCloudRecordDays(0);
        resourcePackageVO.setAlgorithmSceneName("algorithmSceneName");
        final List<ResourcePackageVO> expectedResult = Arrays.asList(resourcePackageVO);

        // Configure ResourcePackageMapper.listUserFreeResource(...).
        final ResourcePackageVO resourcePackageVO1 = new ResourcePackageVO();
        resourcePackageVO1.setId("id");
        resourcePackageVO1.setOrderId("orderId");
        resourcePackageVO1.setUserId(0L);
        resourcePackageVO1.setCloudRecordDays(0);
        resourcePackageVO1.setAlgorithmSceneName("algorithmSceneName");
        final List<ResourcePackageVO> resourcePackageVOS = Arrays.asList(resourcePackageVO1);
        when(mockResourcePackageMapper.listUserFreeResource(0L)).thenReturn(resourcePackageVOS);

        // Run the test
        final List<ResourcePackageVO> result = resourcePackageServiceImplUnderTest.listUserFreeResource(0L);

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testListUserFreeResource_ResourcePackageMapperReturnsNoItems() {
        // Setup
        when(mockResourcePackageMapper.listUserFreeResource(0L)).thenReturn(Collections.emptyList());

        // Run the test
        final List<ResourcePackageVO> result = resourcePackageServiceImplUnderTest.listUserFreeResource(0L);

        // Verify the results
        assertThat(result).isEqualTo(Collections.emptyList());
    }

    @Test
    void testListUserDeviceService() {
        // Setup
        final UserDeviceServiceListVO userDeviceServiceListVO = new UserDeviceServiceListVO();
        userDeviceServiceListVO.setEquipmentId("equipmentId");
        userDeviceServiceListVO.setEquipmentName("equipmentName");
        userDeviceServiceListVO.setResourceId("resourceId");
        userDeviceServiceListVO.setStartDate(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        userDeviceServiceListVO.setEndDate(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        final List<UserDeviceServiceListVO> expectedResult = Arrays.asList(userDeviceServiceListVO);

        // Configure ResourcePackageMapper.listUserDeviceService(...).
        final UserDeviceServiceListVO userDeviceServiceListVO1 = new UserDeviceServiceListVO();
        userDeviceServiceListVO1.setEquipmentId("equipmentId");
        userDeviceServiceListVO1.setEquipmentName("equipmentName");
        userDeviceServiceListVO1.setResourceId("resourceId");
        userDeviceServiceListVO1.setStartDate(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        userDeviceServiceListVO1.setEndDate(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        final List<UserDeviceServiceListVO> userDeviceServiceListVOList = Arrays.asList(userDeviceServiceListVO1);
        when(mockResourcePackageMapper.listUserDeviceService(0L)).thenReturn(userDeviceServiceListVOList);

        // Run the test
        final List<UserDeviceServiceListVO> result = resourcePackageServiceImplUnderTest.listUserDeviceService(0L);

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testListUserDeviceService_ResourcePackageMapperReturnsNoItems() {
        // Setup
        when(mockResourcePackageMapper.listUserDeviceService(0L)).thenReturn(Collections.emptyList());

        // Run the test
        final List<UserDeviceServiceListVO> result = resourcePackageServiceImplUnderTest.listUserDeviceService(0L);

        // Verify the results
        assertThat(result).isEqualTo(Collections.emptyList());
    }

    @Test
    void testListUserAlgorithm() {
        // Setup
        final AiAlgorithmVO aiAlgorithmVO = new AiAlgorithmVO();
        aiAlgorithmVO.setId(0L);
        aiAlgorithmVO.setAlgorithmName("algorithmName");
        aiAlgorithmVO.setAlgorithmCode("algorithmCode");
        aiAlgorithmVO.setResourceAlgorithmSceneName("resourceAlgorithmSceneName");
        final List<AiAlgorithmVO> expectedResult = Arrays.asList(aiAlgorithmVO);

        // Configure ResourcePackageMapper.listUserAlgorithm(...).
        final AiAlgorithmVO aiAlgorithmVO1 = new AiAlgorithmVO();
        aiAlgorithmVO1.setId(0L);
        aiAlgorithmVO1.setAlgorithmName("algorithmName");
        aiAlgorithmVO1.setAlgorithmCode("algorithmCode");
        aiAlgorithmVO1.setResourceAlgorithmSceneName("resourceAlgorithmSceneName");
        final List<AiAlgorithmVO> aiAlgorithmVOList = Arrays.asList(aiAlgorithmVO1);
        when(mockResourcePackageMapper.listUserAlgorithm(0L)).thenReturn(aiAlgorithmVOList);

        // Run the test
        final List<AiAlgorithmVO> result = resourcePackageServiceImplUnderTest.listUserAlgorithm(0L);

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testListUserAlgorithm_ResourcePackageMapperReturnsNoItems() {
        // Setup
        when(mockResourcePackageMapper.listUserAlgorithm(0L)).thenReturn(Collections.emptyList());

        // Run the test
        final List<AiAlgorithmVO> result = resourcePackageServiceImplUnderTest.listUserAlgorithm(0L);

        // Verify the results
        assertThat(result).isEqualTo(Collections.emptyList());
    }

    @Test
    void testListEquipmentAlgorithm() {
        // Setup
        final AiAlgorithmVO aiAlgorithmVO = new AiAlgorithmVO();
        aiAlgorithmVO.setId(0L);
        aiAlgorithmVO.setAlgorithmName("algorithmName");
        aiAlgorithmVO.setAlgorithmCode("algorithmCode");
        aiAlgorithmVO.setResourceAlgorithmSceneName("resourceAlgorithmSceneName");
        final List<AiAlgorithmVO> expectedResult = Arrays.asList(aiAlgorithmVO);

        // Configure ResourcePackageMapper.listEquipmentAlgorithm(...).
        final AiAlgorithmVO aiAlgorithmVO1 = new AiAlgorithmVO();
        aiAlgorithmVO1.setId(0L);
        aiAlgorithmVO1.setAlgorithmName("algorithmName");
        aiAlgorithmVO1.setAlgorithmCode("algorithmCode");
        aiAlgorithmVO1.setResourceAlgorithmSceneName("resourceAlgorithmSceneName");
        final List<AiAlgorithmVO> aiAlgorithmVOList = Arrays.asList(aiAlgorithmVO1);
        when(mockResourcePackageMapper.listEquipmentAlgorithm()).thenReturn(aiAlgorithmVOList);

        // Run the test
        final List<AiAlgorithmVO> result = resourcePackageServiceImplUnderTest.listEquipmentAlgorithm(0L);

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testListEquipmentAlgorithm_ResourcePackageMapperReturnsNoItems() {
        // Setup
        when(mockResourcePackageMapper.listEquipmentAlgorithm()).thenReturn(Collections.emptyList());

        // Run the test
        final List<AiAlgorithmVO> result = resourcePackageServiceImplUnderTest.listEquipmentAlgorithm(0L);

        // Verify the results
        assertThat(result).isEqualTo(Collections.emptyList());
    }

    @Test
    void testListEquipmentAlgorithmSceneConfiguration() {
        // Setup
        final AlgorithmSceneConfigurationVO algorithmSceneConfigurationVO = new AlgorithmSceneConfigurationVO();
        algorithmSceneConfigurationVO.setConfigured(false);
        algorithmSceneConfigurationVO.setAlgorithmId(0);
        algorithmSceneConfigurationVO.setAlgorithmName("algorithmName");
        algorithmSceneConfigurationVO.setAlgorithmCode("algorithmCode");
        algorithmSceneConfigurationVO.setEquipmentId("equipmentId");
        final List<AlgorithmSceneConfigurationVO> expectedResult = Arrays.asList(algorithmSceneConfigurationVO);

        // Configure ResourcePackageMapper.listEquipmentAlgorithmSceneConfiguration(...).
        final AlgorithmSceneConfigurationVO algorithmSceneConfigurationVO1 = new AlgorithmSceneConfigurationVO();
        algorithmSceneConfigurationVO1.setConfigured(false);
        algorithmSceneConfigurationVO1.setAlgorithmId(0);
        algorithmSceneConfigurationVO1.setAlgorithmName("algorithmName");
        algorithmSceneConfigurationVO1.setAlgorithmCode("algorithmCode");
        algorithmSceneConfigurationVO1.setEquipmentId("equipmentId");
        final List<AlgorithmSceneConfigurationVO> algorithmSceneConfigurationVOS = Arrays.asList(
                algorithmSceneConfigurationVO1);
        when(mockResourcePackageMapper.listEquipmentAlgorithmSceneConfiguration(0L))
                .thenReturn(algorithmSceneConfigurationVOS);

        // Run the test
        final List<AlgorithmSceneConfigurationVO> result = resourcePackageServiceImplUnderTest.listEquipmentAlgorithmSceneConfiguration(
                0L);

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testListEquipmentAlgorithmSceneConfiguration_ResourcePackageMapperReturnsNoItems() {
        // Setup
        when(mockResourcePackageMapper.listEquipmentAlgorithmSceneConfiguration(0L))
                .thenReturn(Collections.emptyList());

        // Run the test
        final List<AlgorithmSceneConfigurationVO> result = resourcePackageServiceImplUnderTest.listEquipmentAlgorithmSceneConfiguration(
                0L);

        // Verify the results
        assertThat(result).isEqualTo(Collections.emptyList());
    }

    @Test
    void testListResourceAlgorithm() {
        // Setup
        final AiAlgorithmEntity aiAlgorithmEntity = new AiAlgorithmEntity();
        aiAlgorithmEntity.setId(0);
        aiAlgorithmEntity.setAlgorithmName("algorithmName");
        aiAlgorithmEntity.setAlgorithmCode("algorithmCode");
        aiAlgorithmEntity.setCreateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        aiAlgorithmEntity.setUpdateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        final List<AiAlgorithmEntity> expectedResult = Arrays.asList(aiAlgorithmEntity);

        // Configure ResourcePackageMapper.listResourceAlgorithm(...).
        final AiAlgorithmEntity aiAlgorithmEntity1 = new AiAlgorithmEntity();
        aiAlgorithmEntity1.setId(0);
        aiAlgorithmEntity1.setAlgorithmName("algorithmName");
        aiAlgorithmEntity1.setAlgorithmCode("algorithmCode");
        aiAlgorithmEntity1.setCreateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        aiAlgorithmEntity1.setUpdateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        final List<AiAlgorithmEntity> aiAlgorithmEntityList = Arrays.asList(aiAlgorithmEntity1);
        when(mockResourcePackageMapper.listResourceAlgorithm(0L)).thenReturn(aiAlgorithmEntityList);

        // Run the test
        final List<AiAlgorithmEntity> result = resourcePackageServiceImplUnderTest.listResourceAlgorithm(0L);

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testListResourceAlgorithm_ResourcePackageMapperReturnsNoItems() {
        // Setup
        when(mockResourcePackageMapper.listResourceAlgorithm(0L)).thenReturn(Collections.emptyList());

        // Run the test
        final List<AiAlgorithmEntity> result = resourcePackageServiceImplUnderTest.listResourceAlgorithm(0L);

        // Verify the results
        assertThat(result).isEqualTo(Collections.emptyList());
    }

    @Test
    void testGetEquipmentConfiguredResource() {
        // Setup
        final EquipmentResourceVO expectedResult = new EquipmentResourceVO();
        expectedResult.setResourceId("resourceId");
        expectedResult.setOrderId("orderId");
        expectedResult.setUserId(0L);
        expectedResult.setCloudRecordDays(0);
        expectedResult.setAlgorithmSceneName("algorithmSceneName");

        // Configure ResourcePackageMapper.getEquipmentConfiguredResource(...).
        final EquipmentResourceVO equipmentResourceVO = new EquipmentResourceVO();
        equipmentResourceVO.setResourceId("resourceId");
        equipmentResourceVO.setOrderId("orderId");
        equipmentResourceVO.setUserId(0L);
        equipmentResourceVO.setCloudRecordDays(0);
        equipmentResourceVO.setAlgorithmSceneName("algorithmSceneName");
        when(mockResourcePackageMapper.getEquipmentConfiguredResource(0L)).thenReturn(equipmentResourceVO);

        // Run the test
        final EquipmentResourceVO result = resourcePackageServiceImplUnderTest.getEquipmentConfiguredResource(0L);

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testListEquipmentAlgorithmConfiguration() {
        // Setup
        final AlgorithmConfigurationVO algorithmConfigurationVO = new AlgorithmConfigurationVO();
        algorithmConfigurationVO.setConfigured(false);
        algorithmConfigurationVO.setAlgorithmId("algorithmId");
        algorithmConfigurationVO.setAlgorithmName("algorithmName");
        algorithmConfigurationVO.setAlgorithmCode("algorithmCode");
        algorithmConfigurationVO.setEquipmentId("equipmentId");
        final List<AlgorithmConfigurationVO> expectedResult = Arrays.asList(algorithmConfigurationVO);

        // Configure ResourcePackageMapper.listEquipmentAlgorithmConfiguration(...).
        final AlgorithmConfigurationVO algorithmConfigurationVO1 = new AlgorithmConfigurationVO();
        algorithmConfigurationVO1.setConfigured(false);
        algorithmConfigurationVO1.setAlgorithmId("algorithmId");
        algorithmConfigurationVO1.setAlgorithmName("algorithmName");
        algorithmConfigurationVO1.setAlgorithmCode("algorithmCode");
        algorithmConfigurationVO1.setEquipmentId("equipmentId");
        final List<AlgorithmConfigurationVO> algorithmConfigurationVOS = Arrays.asList(algorithmConfigurationVO1);
        when(mockResourcePackageMapper.listEquipmentAlgorithmConfiguration(0L)).thenReturn(algorithmConfigurationVOS);

        // Run the test
        final List<AlgorithmConfigurationVO> result = resourcePackageServiceImplUnderTest.listEquipmentAlgorithmConfiguration(
                0L);

        // Verify the results
        assertThat(result).isEqualTo(expectedResult);
    }

    @Test
    void testListEquipmentAlgorithmConfiguration_ResourcePackageMapperReturnsNoItems() {
        // Setup
        when(mockResourcePackageMapper.listEquipmentAlgorithmConfiguration(0L)).thenReturn(Collections.emptyList());

        // Run the test
        final List<AlgorithmConfigurationVO> result = resourcePackageServiceImplUnderTest.listEquipmentAlgorithmConfiguration(
                0L);

        // Verify the results
        assertThat(result).isEqualTo(Collections.emptyList());
    }

    @Test
    void testPageUserResource() {
        // Setup
        when(mockResourcePackageMapper.pageUserResource(any(Page.class), eq(0L), eq("resourceInfo"),
                eq(LocalDate.of(2020, 1, 1)), eq(LocalDate.of(2020, 1, 1)), eq(0), eq("serialNumber"), eq("orderSource"))).thenReturn(null);

        // Run the test
        final IPage<PageUserResourceVO> result = resourcePackageServiceImplUnderTest.pageUserResource(0L, 0, 0,
                "resourceInfo", LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 1), 0, "serialNumber", "orderSource");

        // Verify the results
        assertThat(result).isNull();
    }
    @Test
    void listAlgorithm_ValidInput_ReturnsListOfMaps() {
        // Arrange


        List<AiAlgorithmVO> expectedData =new ArrayList<>();

        when(resourcePackageServiceImplUnderTest.listAlgorithm()).thenReturn(expectedData);

        // Act
        List<AiAlgorithmVO> result = resourcePackageServiceImplUnderTest.listAlgorithm();

        // Assert
        assertNotNull(result);
        assertEquals(expectedData.size(), result.size());
        verify(mockResourcePackageMapper, times(1)).listAlgorithm();
    }

//    @Test
//    void pageAlgorithm_ValidInput_ReturnsIPage() {
//        // Arrange
//        Integer pageNum = 1;
//        Integer pageSize = 10;
//        String resourceType = "1";
//        String orderStart = null;
//        String orderEnd = null;
//
//        Page<PageResourceVO> expectedPage = new Page<>(pageNum, pageSize);
//        expectedPage.setRecords(Arrays.asList(new PageResourceVO()));
//        when(mockResourcePackageMapper.pageAlgorithm(any(Page.class), eq(resourceType), eq(orderStart), eq(orderEnd),null,null)).thenReturn(expectedPage);
//
//        // Act
//        IPage<PageResourceVO> result = resourcePackageServiceImplUnderTest.pageAlgorithm(pageNum, pageSize, resourceType, orderStart, orderEnd,"1");
//
//        // Assert
//        assertNotNull(result.getRecords());
//
//        verify(mockResourcePackageMapper, times(1)).pageAlgorithm(any(Page.class), eq(resourceType), eq(orderStart), eq(orderEnd),
//                null,null);
//    }

    @Test
    void getAlgorithmData_ValidInput_ReturnsResourceDataVO() {
        // Arrange
        String resource = "testResource";
        String orderStart = "testOrderStart";
        String orderEnd = "testOrderEnd";
        String serialNumber = "SN001";
        String resourceId = "123";
        ResourceDataVO expectedData = new ResourceDataVO();
        expectedData.setNotUsingCount(1);
        expectedData.setOutPeriodCount(1);
        expectedData.setTotal(1);
        expectedData.setUsingCount(1);
        when(mockResourcePackageMapper.getAlgorithmData(eq(resource), eq(orderStart), eq(orderEnd), isNull(), eq(serialNumber), eq(resourceId), eq(AesEncryptUtil.KEY), isNull()))
                .thenReturn(expectedData);

        // Act
        ResourceDataVO result;
        com.unicom.role_right_shiro.vo.UserInfo user = new com.unicom.role_right_shiro.vo.UserInfo();
        user.setId(7L);
        com.unicom.role_right_shiro.entity.UserEntity account = new com.unicom.role_right_shiro.entity.UserEntity();
        account.setUsername(AesEncryptUtil.aesEncrypt("admin"));
        when(mockUserMapper.getById(7L)).thenReturn(account);
        try (org.mockito.MockedStatic<com.unicom.role_right_shiro.utils.SessionUserUtils> session = mockStatic(com.unicom.role_right_shiro.utils.SessionUserUtils.class)) {
            session.when(com.unicom.role_right_shiro.utils.SessionUserUtils::getUser).thenReturn(user);
            result = resourcePackageServiceImplUnderTest.getAlgorithmData(resource, orderStart, orderEnd, null, serialNumber, resourceId);
        }

        // Assert
        assertNotNull(result);
        assertEquals(expectedData.getNotUsingCount(), result.getNotUsingCount());
        assertEquals(expectedData.getOutPeriodCount(), result.getOutPeriodCount());
        assertEquals(expectedData.getTotal(), result.getTotal());
        assertEquals(expectedData.getUsingCount(), result.getUsingCount());
        verify(mockResourcePackageMapper, times(1)).getAlgorithmData(eq(resource), eq(orderStart), eq(orderEnd), isNull(), eq(serialNumber), eq(resourceId), eq(AesEncryptUtil.KEY), isNull());
    }
}
