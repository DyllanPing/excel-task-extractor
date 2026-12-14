package com.unicom.video_server.controller;

import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.AiConfigSetDTO;
import com.unicom.video_server.dto.AiConfigureDeviceDTO;
import com.unicom.video_server.dto.AiDeviceConfigDTO;
import com.unicom.video_server.dto.AiPlanDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.service.*;
import com.unicom.video_server.vo.AiConfigureDeviceVO;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AiConfigureControllerTest {
    MockedStatic<SessionUserUtils> sessionUserUtils = mockStatic(SessionUserUtils.class);
    private UserInfo mockUser;



    @Mock
    private VideoPlatformComponent videoPlatformComponent;

    @Mock
    private AiDeviceConfigService aiDeviceConfigService;

    @Mock
    private AiPlanService aiPlanService;

    @Mock
    private EquipmentCameraService equipmentCameraService;

    @Mock
    private ResourcePackageService resourcePackageService;

    @Mock
    private AiAlgorithmService aiAlgorithmService;

    @InjectMocks
    private AiConfigureController aiConfigureController;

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
    public void testGetDetail(){
        Long equipmentId = 1L;
        when(equipmentCameraService.checkCameraPermission(equipmentId)).thenReturn(new EquipmentCameraEntity());
        AiConfigureDeviceVO aiConfigureDeviceVO = new AiConfigureDeviceVO();
        when(aiDeviceConfigService.getDetail(equipmentId,1L)).thenReturn(aiConfigureDeviceVO);
        ResponseResult<AiConfigureDeviceVO> result = aiConfigureController.getDetail(equipmentId, 1L);
        assertEquals(aiConfigureDeviceVO,result.getData());

    }

    @Test
    public void configureDeviceAi_BlankPointsOrCron_ReturnsError() {
        AiConfigSetDTO dto = new AiConfigSetDTO();
        dto.setPoints("");
        dto.setCron("");
        dto.setEquipmentId(1L);
        dto.setAlgorithmId(1);

        ResponseResult<String> result = aiConfigureController.configureDeviceAi(dto);

        assertEquals("请确定检测区域或布防时段", result.getMessage());
    }

    @Test
    public void configureDeviceAi_FewerThanThreePoints_ReturnsError() {
        AiConfigSetDTO dto = new AiConfigSetDTO();
        dto.setPoints("[[1,1],[2,2]]");
        dto.setCron("0 0 0 * * ?");
        dto.setEquipmentId(1L);
        dto.setAlgorithmId(1);

        ResponseResult<String> result = aiConfigureController.configureDeviceAi(dto);

        assertEquals("请至少绘制3个锚点", result.getMessage());
    }

    @Test
    public void configureDeviceAi_AlgorithmNotInResourcePackage_ReturnsError() {
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(1L);
        camera.setDeviceId("device1");
        camera.setChannelId("channel1");
        camera.setResourceId(1L);

        AiAlgorithmEntity algorithm = new AiAlgorithmEntity();
        algorithm.setId(2);
        algorithm.setAlgorithmCode("ALGO1");

        AiConfigSetDTO dto = new AiConfigSetDTO();
        dto.setPoints("[[1,1],[2,2],[3,3]]");
        dto.setCron("0 0 0 * * ?");
        dto.setEquipmentId(1L);
        dto.setAlgorithmId(1);

        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(camera);
        when(resourcePackageService.listResourceAlgorithm(1L)).thenReturn(Collections.singletonList(algorithm));
        ResponseResult<String> result = aiConfigureController.configureDeviceAi(dto);

        assertEquals("当前资源包没有该算法", result.getMessage());
    }

    @Test
    public void configureDeviceAi_SuccessfulConfiguration_ReturnsSuccess() throws IOException {
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(1L);
        camera.setDeviceId("device1");
        camera.setChannelId("channel1");
        camera.setResourceId(1L);

        AiAlgorithmEntity algorithm = new AiAlgorithmEntity();
        algorithm.setId(1);
        algorithm.setAlgorithmCode("ALGO1");

        AiConfigSetDTO dto = new AiConfigSetDTO();
        dto.setPoints("[[1,1],[2,2],[3,3]]");
        dto.setCron("0 0 0 * * ?");
        dto.setEquipmentId(1L);
        dto.setAlgorithmId(1);

        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(camera);
        when(resourcePackageService.listResourceAlgorithm(1L)).thenReturn(Collections.singletonList(algorithm));
        when(aiAlgorithmService.getById(1)).thenReturn(algorithm);

        AiConfigureDeviceDTO configureDeviceDTO = new AiConfigureDeviceDTO();
        configureDeviceDTO.setDeviceId("device1");
        configureDeviceDTO.setChannelId("channel1");
        configureDeviceDTO.setAlgorithmCodes(Collections.singletonList("ALGO1"));
        configureDeviceDTO.setAiDeviceConfigDTO(new AiDeviceConfigDTO());
        configureDeviceDTO.setAiPlanList(Collections.singletonList(new AiPlanDTO()));

        Response mockResponse = mock(Response.class);
        ResponseBody mockResponseBody = mock(ResponseBody.class);
        String mockJson = "{\"code\": \"0\"}";
        when(mockResponseBody.string()).thenReturn(mockJson);
        when(mockResponse.body()).thenReturn(mockResponseBody);
        when(videoPlatformComponent.setAiConfigByCode(any(AiConfigureDeviceDTO.class))).thenReturn(mockResponse);

        ResponseResult<String> result = aiConfigureController.configureDeviceAi(dto);

        assertEquals("配置成功", result.getData());
    }

    @Test
    public void configureDeviceAi_IOExceptionDuringConfiguration_ReturnsError() throws IOException {
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(1L);
        camera.setDeviceId("device1");
        camera.setChannelId("channel1");
        camera.setResourceId(1L);

        AiAlgorithmEntity algorithm = new AiAlgorithmEntity();
        algorithm.setId(1);
        algorithm.setAlgorithmCode("ALGO1");

        AiConfigSetDTO dto = new AiConfigSetDTO();
        dto.setPoints("[[1,1],[2,2],[3,3]]");
        dto.setCron("0 0 0 * * ?");
        dto.setEquipmentId(1L);
        dto.setAlgorithmId(1);

        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(camera);
        when(resourcePackageService.listResourceAlgorithm(1L)).thenReturn(Collections.singletonList(algorithm));
        when(aiAlgorithmService.getById(1)).thenReturn(algorithm);

        AiConfigureDeviceDTO configureDeviceDTO = new AiConfigureDeviceDTO();
        configureDeviceDTO.setDeviceId("device1");
        configureDeviceDTO.setChannelId("channel1");
        configureDeviceDTO.setAlgorithmCodes(Collections.singletonList("ALGO1"));
        configureDeviceDTO.setAiDeviceConfigDTO(new AiDeviceConfigDTO());
        configureDeviceDTO.setAiPlanList(Collections.singletonList(new AiPlanDTO()));

        when(videoPlatformComponent.setAiConfigByCode(any(AiConfigureDeviceDTO.class))).thenThrow(new IOException());

        ResponseResult<String> result = aiConfigureController.configureDeviceAi(dto);

        assertEquals("配置失败", result.getMessage());
    }
}
