package com.unicom.video_server.controller;

import com.alibaba.fastjson.JSON;
import com.unicom.role_right_shiro.service.LoginService;
import com.unicom.role_right_shiro.vo.SecretVO;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.RedisComponent;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.AddDeviceDTO;
import com.unicom.video_server.dto.GB28181DTO;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.enums.RegisterEnum;
import com.unicom.video_server.service.EquipmentCameraAvConfigService;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.utils.HmacUtil;
import com.unicom.video_server.vo.GB28181VO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * /openApi 高频接口缓存改造的回归测试
 */
@ExtendWith(MockitoExtension.class)
class OpenApiControllerTest {

    private static final String APP_KEY = "ak";
    private static final String APP_ID = "id";
    private static final String APP_SECRET = "sk";
    private static final String TIMESTAMP = "123";
    private static final String AES_KEY = "e80e3bb91fa0aa158a0320ff5dcf6f93";

    @Mock
    private LoginService loginService;
    @Mock
    private RedisComponent redisComponent;
    @Mock
    private EquipmentCameraService equipmentCameraService;
    @Mock
    private EquipmentCameraAvConfigService equipmentCameraAvConfigService;
    @Mock
    private VideoPlatformComponent videoPlatformComponent;

    @InjectMocks
    private OpenApiController openApiController;

    @BeforeEach
    void setUp() {
        SecretVO secret = new SecretVO();
        secret.setAppId(APP_ID);
        secret.setAppKey(APP_KEY);
        secret.setAppSecret(APP_SECRET);
        lenient().when(loginService.getHmacSecret(APP_KEY)).thenReturn(secret);
    }

    private HttpServletRequest request() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("appKey")).thenReturn(APP_KEY);
        when(request.getHeader("timestamp")).thenReturn(TIMESTAMP);
        when(request.getHeader("signature"))
                .thenReturn(HmacUtil.encrypt(APP_ID + TIMESTAMP + APP_SECRET, APP_KEY));
        return request;
    }

    @Test
    void testGetGB28181_cacheHit_returnsCachedWithoutDb() {
        GB28181VO cached = new GB28181VO();
        GB28181VO.GBConfig gbConfig = new GB28181VO.GBConfig();
        gbConfig.setSipId("cached-sip");
        cached.setGbConfig(gbConfig);
        when(redisComponent.get("gb28181_info:MAC1")).thenReturn(JSON.toJSONString(cached));

        GB28181DTO dto = new GB28181DTO();
        dto.setMac("MAC1");

        ResponseResult<GB28181VO> result = openApiController.getGB28181(request(), dto);

        assertEquals("cached-sip", result.getData().getGbConfig().getSipId());
        verify(equipmentCameraService, never()).getGB28181Device(anyString());
        verifyNoInteractions(equipmentCameraAvConfigService);
    }

    @Test
    void testGetGB28181_cacheMiss_buildsAndWritesCache() {
        when(redisComponent.get("gb28181_info:MAC1")).thenReturn(null);
        when(redisComponent.get("gb28181_info:SN1")).thenReturn(null);
        Map<String, Object> sipMap = new HashMap<>();
        sipMap.put("id", "sipid");
        sipMap.put("showIp", "1.1.1.1");
        sipMap.put("port", "5060");
        sipMap.put("domain", "3402000000");
        sipMap.put("password", "pwd");
        sipMap.put("registerTimeInterval", "3600");
        when(redisComponent.get("gb28181_sip_config:1")).thenReturn(JSON.toJSONString(sipMap));

        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(10L);
        camera.setMacAddress("MAC1");
        camera.setDeviceId("dev");
        camera.setChannelId("ch");
        camera.setLocalPort("5080");
        camera.setPlatformId(1);
        camera.setRegStatus(0);
        camera.setVideoFormat("1");
        camera.setVideoAngle(0);
        when(equipmentCameraService.getGB28181Device("MAC1")).thenReturn(camera);

        GB28181DTO dto = new GB28181DTO();
        dto.setMac("MAC1");
        dto.setDeviceSN("SN1");

        ResponseResult<GB28181VO> result = openApiController.getGB28181(request(), dto);

        assertEquals("sipid", result.getData().getGbConfig().getSipId());
        assertEquals(AesEncryptUtil.aesEncrypt("pwd", AES_KEY), result.getData().getGbConfig().getAccountPwd());
        verify(equipmentCameraService).updateRegStatus(camera, RegisterEnum.OBTAINED.getStatusCode());
        verify(redisComponent).set(eq("gb28181_info:MAC1"), anyString(), eq(300L));
        verify(redisComponent).set(eq("gb28181_info:SN1"), anyString(), eq(300L));
    }

    @Test
    void testGetPassword_cacheHit_skipsDbAndWriteBack() {
        EquipmentCameraEntity cached = new EquipmentCameraEntity();
        cached.setMacAddress("MAC1");
        cached.setIsActivation("1");
        cached.setActivationPssword("pwd123");
        when(redisComponent.get("activation_device:MAC1")).thenReturn(JSON.toJSONString(cached));

        GB28181DTO dto = new GB28181DTO();
        dto.setMac("MAC1");

        ResponseResult<String> result = openApiController.getPassword(request(), dto);

        assertEquals(AesEncryptUtil.aesEncrypt("pwd123", AES_KEY), result.getData());
        verify(equipmentCameraService, never()).getActivationDevice(anyString());
        verify(equipmentCameraService).activateDevice(any(EquipmentCameraEntity.class));
        verify(redisComponent, never()).set(startsWith("activation_device:"), anyString(), anyLong());
    }

    @Test
    void testGetPassword_cacheMiss_queriesAndCaches() {
        when(redisComponent.get("activation_device:MAC1")).thenReturn(null);
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setId(10L);
        camera.setMacAddress("MAC1");
        camera.setPlatformId(1);
        camera.setActivationPssword("pwd123");
        when(equipmentCameraService.getActivationDevice("MAC1")).thenReturn(camera);

        GB28181DTO dto = new GB28181DTO();
        dto.setMac("MAC1");

        ResponseResult<String> result = openApiController.getPassword(request(), dto);

        assertEquals(AesEncryptUtil.aesEncrypt("pwd123", AES_KEY), result.getData());
        verify(equipmentCameraService).activateDevice(camera);
        verify(redisComponent).set(eq("activation_device:MAC1"), anyString(), eq(60L));
    }

    @Test
    void testGetPassword_deviceNotFound_returnsError() {
        when(redisComponent.get("activation_device:MAC1")).thenReturn(null);
        when(equipmentCameraService.getActivationDevice("MAC1")).thenReturn(null);

        GB28181DTO dto = new GB28181DTO();
        dto.setMac("MAC1");

        ResponseResult<String> result = openApiController.getPassword(request(), dto);

        assertEquals("设备未注册", result.getMessage());
        verify(equipmentCameraService, never()).activateDevice(any());
    }

    @Test
    void testGetPassword_passwordNotSet_returnsError() {
        when(redisComponent.get("activation_device:MAC1")).thenReturn(null);
        EquipmentCameraEntity camera = new EquipmentCameraEntity();
        camera.setMacAddress("MAC1");
        camera.setActivationPssword(null);
        when(equipmentCameraService.getActivationDevice("MAC1")).thenReturn(camera);

        GB28181DTO dto = new GB28181DTO();
        dto.setMac("MAC1");

        ResponseResult<String> result = openApiController.getPassword(request(), dto);

        assertEquals("设备激活密码未设置", result.getMessage());
        verify(equipmentCameraService, never()).activateDevice(any());
    }

    @Test
    void testAddDevice_evictsBothCaches() {
        AddDeviceDTO dto = new AddDeviceDTO();
        dto.setMacAddress("MAC1");
        when(equipmentCameraService.saveDevice(dto)).thenReturn(ResponseResult.success("ok"));

        openApiController.addDevice(dto);

        verify(redisComponent).del("gb28181_info:MAC1");
        verify(redisComponent).del("activation_device:MAC1");
    }
}
