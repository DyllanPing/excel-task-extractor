package com.unicom.video_server.service.impl;

import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.AiConfigureDeviceDTO;
import com.unicom.video_server.dto.AiDeviceConfigDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.mapper.AiAlgorithmMapper;
import com.unicom.video_server.mapper.AiDeviceConfigMapper;
import com.unicom.video_server.mapper.AiPlanMapper;
import com.unicom.video_server.vo.AiConfigureDeviceVO;
import okhttp3.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiDeviceConfigServiceImplTest {

    @Mock
    private AiDeviceConfigMapper mockAiDeviceConfigMapper;
    @Mock
    private AiAlgorithmMapper mockAiAlgorithmMapper;
    @Mock
    private VideoPlatformComponent mockVideoPlatformComponent;
    @Mock
    private AiPlanMapper mockAiPlanMapper;

    @InjectMocks
    private AiDeviceConfigServiceImpl aiDeviceConfigServiceImplUnderTest;

    @Test
    void testInsertOrUpdate() {
        // Setup
        final AiDeviceConfigDTO aiDeviceConfigDTO = new AiDeviceConfigDTO(0L, 0, "points",0,1);

        // Run the test
        aiDeviceConfigServiceImplUnderTest.insertOrUpdate(aiDeviceConfigDTO);

        // Verify the results
        verify(mockAiDeviceConfigMapper).insertOrUpdate(any(AiDeviceConfigDTO.class));
    }

    @Test
    void testDelete() throws Exception {
        // Setup
        final EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(0L);
        camera.setName("name");
        camera.setResourceId(0L);
        camera.setDeviceId("deviceId");
        camera.setChannelId("channelId");

        // Configure AiAlgorithmMapper.getByEquipmentId(...).
        final AiAlgorithmEntity aiAlgorithmEntity = new AiAlgorithmEntity();
        aiAlgorithmEntity.setId(0);
        aiAlgorithmEntity.setAlgorithmName("algorithmName");
        aiAlgorithmEntity.setAlgorithmCode("algorithmCode");
        aiAlgorithmEntity.setCreateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        aiAlgorithmEntity.setUpdateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        final List<AiAlgorithmEntity> aiAlgorithmEntityList = Arrays.asList(aiAlgorithmEntity);
        when(mockAiAlgorithmMapper.getByEquipmentId(0L)).thenReturn(aiAlgorithmEntityList);

        // Configure VideoPlatformComponent.removeAiConfigByCodes(...).
        final Response mockResponse = mock(Response.class);
        when(mockVideoPlatformComponent.removeAiConfigByCodes(any(AiConfigureDeviceDTO.class)))
                .thenReturn(mockResponse);

        // Run the test
        final boolean result = aiDeviceConfigServiceImplUnderTest.delete(camera);

        // Verify the results
        assertThat(result).isTrue();
        verify(mockAiPlanMapper).deleteByEquipmentId(0L);
        verify(mockAiDeviceConfigMapper).deleteByEquipmentId(0L);
    }

    @Test
    void testDelete_AiAlgorithmMapperReturnsNoItems() throws Exception {
        // Setup
        final EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(0L);
        camera.setName("name");
        camera.setResourceId(0L);
        camera.setDeviceId("deviceId");
        camera.setChannelId("channelId");

        when(mockAiAlgorithmMapper.getByEquipmentId(0L)).thenReturn(Collections.emptyList());

        // Configure VideoPlatformComponent.removeAiConfigByCodes(...).
        final Response mockResponse = mock(Response.class);
        when(mockVideoPlatformComponent.removeAiConfigByCodes(any(AiConfigureDeviceDTO.class)))
                .thenReturn(mockResponse);

        // Run the test
        final boolean result = aiDeviceConfigServiceImplUnderTest.delete(camera);

        // Verify the results
        assertThat(result).isTrue();
        verify(mockAiPlanMapper).deleteByEquipmentId(0L);
        verify(mockAiDeviceConfigMapper).deleteByEquipmentId(0L);
    }

    @Test
    void testDelete_VideoPlatformComponentThrowsIOException() throws Exception {
        // Setup
        final EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(0L);
        camera.setName("name");
        camera.setResourceId(0L);
        camera.setDeviceId("deviceId");
        camera.setChannelId("channelId");

        // Configure AiAlgorithmMapper.getByEquipmentId(...).
        final AiAlgorithmEntity aiAlgorithmEntity = new AiAlgorithmEntity();
        aiAlgorithmEntity.setId(0);
        aiAlgorithmEntity.setAlgorithmName("algorithmName");
        aiAlgorithmEntity.setAlgorithmCode("algorithmCode");
        aiAlgorithmEntity.setCreateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        aiAlgorithmEntity.setUpdateTime(LocalDateTime.of(2020, 1, 1, 0, 0, 0));
        final List<AiAlgorithmEntity> aiAlgorithmEntityList = Arrays.asList(aiAlgorithmEntity);
        when(mockAiAlgorithmMapper.getByEquipmentId(0L)).thenReturn(aiAlgorithmEntityList);

        when(mockVideoPlatformComponent.removeAiConfigByCodes(any(AiConfigureDeviceDTO.class)))
                .thenThrow(IOException.class);

        // Run the test
        final boolean result = aiDeviceConfigServiceImplUnderTest.delete(camera);

        // Verify the results
        assertThat(result).isFalse();
    }

    @Test
    void testGetDetail() {
        // Setup
        // Configure AiDeviceConfigMapper.getDetail(...).
        final AiConfigureDeviceVO aiConfigureDeviceVO = new AiConfigureDeviceVO(0L,0L,"points",null,new ArrayList<>());
        when(mockAiDeviceConfigMapper.getDetail(0L, 0L)).thenReturn(aiConfigureDeviceVO);

        // Run the test
        final AiConfigureDeviceVO result = aiDeviceConfigServiceImplUnderTest.getDetail(0L, 0L);

        // Verify the results
        assertThat(result).isEqualTo(aiConfigureDeviceVO);
    }
}
