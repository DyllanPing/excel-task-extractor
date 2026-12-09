package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.CloudRecordDTO;
import com.unicom.video_server.dto.EquipmentChannelDTO;
import com.unicom.video_server.dto.OssRecordInfo;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.service.AiDeviceConfigService;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.utils.DateUtil;
import com.unicom.video_server.utils.FfmpegUtil;
import com.unicom.video_server.utils.MD5Util;
import com.unicom.video_server.vo.AlgorithmSceneConfigurationVO;
import com.unicom.video_server.vo.EquipmentCameraInfoVO;
import com.unicom.video_server.vo.EquipmentCameraVO;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.apache.commons.io.FileUtils;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/28
 */

@ExtendWith(MockitoExtension.class)
public class EquipmentCameraControllerTest {
    @Mock
    private EquipmentCameraService equipmentCameraService;

    @Mock
    private UserService userService;

    @Mock
    private VideoPlatformComponent videoPlatformComponent;

    @Mock
    private ResourcePackageService resourcePackageService;

    @Mock
    private AiDeviceConfigService aiDeviceConfigService;

    @Mock
    private Response response;

    @Mock
    private FfmpegUtil ffmpegUtil;

    @Mock
    private AesEncryptUtil aesEncryptUtil;

    @Mock
    private DateUtil dateUtil;

    @InjectMocks
    private EquipmentCameraController equipmentCameraController;

    private MockedStatic<SessionUserUtils> sessionUserUtils = mockStatic(SessionUserUtils.class);;

    private UserInfo user = new UserInfo();

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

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

    @Test
    public void testList() {
        EquipmentCameraVO equipmentCameraVO1 = new EquipmentCameraVO();
        equipmentCameraVO1.setId("1L");
        equipmentCameraVO1.setDeviceId("123456");
        equipmentCameraVO1.setName("test");
        equipmentCameraVO1.setOnline("2");
        List<EquipmentCameraVO> equipmentCameraVOList = new ArrayList<>();
        equipmentCameraVOList.add(equipmentCameraVO1);

        when(equipmentCameraService.videoList(any())).thenReturn(equipmentCameraVOList);

        ResponseResult<List<EquipmentCameraVO>> result = equipmentCameraController.list();

        assertEquals(200, result.getCode());
        assertEquals(equipmentCameraVOList, result.getData());
    }

    @Test
    void testStart() throws IOException {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPlayPermission(1L)).thenReturn(videoEquipment);



        // 模拟视频中台服务的成功响应
        String jsonSuccessResponse = "{\"data\": {\"playbackInfo\": \"some_playback_info\"}}";
        Response mockResponse = Mockito.mock(Response.class);
        when(mockResponse.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert mockResponse.body() != null;
        when(mockResponse.body().string()).thenReturn(jsonSuccessResponse);

        when(videoPlatformComponent.play(videoEquipment.getDeviceId(), videoEquipment.getChannelId()))
                .thenReturn(mockResponse);

        ResponseResult<Map<String, Object>> result = equipmentCameraController.start(1L);
        assertEquals(200, result.getCode());

        // 模拟IO异常
        when(videoPlatformComponent.play(videoEquipment.getDeviceId(), videoEquipment.getChannelId()))
                .thenThrow(new IOException());
        result = equipmentCameraController.start(1L);
        assertEquals(505, result.getCode());
        assertEquals("点播失败", result.getMessage());
    }

    @Test
    void testStop() throws IOException {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPlayPermission(1L)).thenReturn(videoEquipment);

        // 模拟视频中台服务的成功响应
        String jsonSuccessResponse = "{\"data\": {\"playbackInfo\": \"some_playback_info\"}}";
        Response mockResponse = Mockito.mock(Response.class);
        when(mockResponse.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert mockResponse.body() != null;
        when(mockResponse.body().string()).thenReturn(jsonSuccessResponse);

        when(videoPlatformComponent.stopPlay(videoEquipment.getDeviceId(), videoEquipment.getChannelId()))
                .thenReturn(mockResponse);

        ResponseResult<Map<String, Object>> result = equipmentCameraController.stop(1L);
        assertEquals(200, result.getCode());

        // 模拟IO异常
        when(videoPlatformComponent.stopPlay(videoEquipment.getDeviceId(), videoEquipment.getChannelId()))
                .thenThrow(new IOException());
        result = equipmentCameraController.stop(1L);
        assertEquals(505, result.getCode());
        assertEquals("点播失败", result.getMessage());
    }

    @Test
    void testControl() throws IOException {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        // 模拟成功的控制操作
        when(videoPlatformComponent.control(
                "1",
                "2",
                "command",
                10, // horizonSpeed
                20, // verticalSpeed
                30  // zoomSpeed
        )).thenReturn(Mockito.mock(Response.class)); // 返回一个模拟的Response对象

        ResponseResult<String> result = equipmentCameraController.control(
                1L,
                "command",
                10,
                20,
                30
        );

        // 验证返回的结果
        assertEquals(200, result.getCode());
        assertEquals("success", result.getMessage());

        // 模拟IO异常
        when(videoPlatformComponent.control(
                "1",
                "2",
                "command",
                10,
                20,
                30
        )).thenThrow(new IOException("控制出错IOException"));

        ResponseResult<String> result2 = equipmentCameraController.control(
                1L,
                "command",
                10,
                20,
                30
        );

        // 在当前实现下，即使发生IOException，该方法依然会返回成功状态，这里假设你期望这种情况下也返回成功
        assertEquals(505, result2.getCode());
        // 验证错误消息
        assertEquals("操作失败", result2.getMessage());

    }

    /**
     * 情况3：用户权限验证失败
     */
    @Test
    void testGetSnap() throws IOException {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        String SNAPSHOT_DATA = "snapshotData";

        // 情况1：获取成功
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);
        when(videoPlatformComponent.getQuickSnap(any(), any())).thenReturn(response);
        when(response.isSuccessful()).thenReturn(true);

        // Create a mock ResponseBody that returns a non-null InputStream
        ResponseBody responseBody = mock(ResponseBody.class);
        when(responseBody.byteStream()).thenReturn(new ByteArrayInputStream(SNAPSHOT_DATA.getBytes(StandardCharsets.UTF_8)));

        // Set the mock ResponseBody on the response
        when(response.body()).thenReturn(responseBody);

        // Act
        ResponseResult<String> result = equipmentCameraController.getSnap(1L);

        // Assert
        assertEquals(Base64.getEncoder().encodeToString(SNAPSHOT_DATA.getBytes(StandardCharsets.UTF_8)), result.getData());
        verify(equipmentCameraService).checkCameraPermission(1L);
        verify(videoPlatformComponent).getQuickSnap("1", "2");
        verify(response).isSuccessful();
        verify(response.body()).byteStream();

        // 情况2：IO异常
        when(videoPlatformComponent.getQuickSnap(any(), any())).thenThrow(new IOException());

        // Act
        ResponseResult<String> result2 = equipmentCameraController.getSnap(1L);

        // Assert
        assertEquals("快照失败", result2.getData());

    }

    @Test
    public void testGetTimeRealSnap() throws IOException {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        Long id = 1L;
        String playUrl = "hasdbyeabfgasjfvasjy";

        String jsonSuccessResponse = "{\"data\":{\"data\" : \"2024-07-25\"}}";
        Response mockResponse = Mockito.mock(Response.class);
        when(mockResponse.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert mockResponse.body() != null;
        when(mockResponse.body().string()).thenReturn(jsonSuccessResponse);

        when(videoPlatformComponent.getTimeRealSnap(any())).thenReturn(mockResponse);

        ResponseResult<String> result = equipmentCameraController.getTimeRealSnap(id, playUrl);

        assertEquals("2024-07-25", result.getData());

        // 情况2：截图失败，没有返回Base64
        String jsonSuccessResponse2 = "{\"data\":{\"code\" : \"500\"}}";
        when(mockResponse.body().string()).thenReturn(jsonSuccessResponse2);
        when(videoPlatformComponent.getTimeRealSnap(any())).thenReturn(mockResponse);

        ResponseResult<String> result2 = equipmentCameraController.getTimeRealSnap(id, playUrl);

        assertEquals(505, result2.getCode());

        // 情况3：IO异常
        when(videoPlatformComponent.getTimeRealSnap(any())).thenThrow(new IOException("截图失败IOException"));

        ResponseResult<String> result3 = equipmentCameraController.getTimeRealSnap(id, playUrl);

        assertEquals(505, result3.getCode());

    }

    @Test
    public void testGetOssSnap() throws Exception {

        Long id = 1L;
        String videoUrl = "hasdbyeabfgasjfvasjy";

        String jsonSuccessResponse = "{\"data\":{\"data\" : \"2024-07-25\"}}";
        Response mockResponse = Mockito.mock(Response.class);
        when(mockResponse.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert mockResponse.body() != null;
        when(mockResponse.body().string()).thenReturn(jsonSuccessResponse);

        when(videoPlatformComponent.getOssSnapBySnapServer(any(), anyInt())).thenReturn(mockResponse);

        ResponseResult<String> result = equipmentCameraController.getOssSnap(videoUrl, 60);

        assertEquals("2024-07-25", result.getData());

        // 情况2：截图失败，没有返回Base64
        String jsonSuccessResponse2 = "{\"data\":{\"code\" : \"500\"}}";
        when(mockResponse.body().string()).thenReturn(jsonSuccessResponse2);
        when(videoPlatformComponent.getOssSnapBySnapServer(any(), anyInt())).thenReturn(mockResponse);

        ResponseResult<String> result2 = equipmentCameraController.getOssSnap(videoUrl, 60);

        assertEquals(505, result2.getCode());

        // 情况3：IO异常
        when(videoPlatformComponent.getOssSnapBySnapServer(any(),anyInt())).thenThrow(new IOException("截图失败IOException"));

        ResponseResult<String> result3 = equipmentCameraController.getOssSnap(videoUrl, 60);

        assertEquals(505, result3.getCode());

    }


    @Test
    public void testGetOssSnapNew() throws Exception {
        // Mock behavior
        String encryptedVideoUrl = "encrypted-url";
        Integer timeSec = 123;
        String decryptedVideoUrl = "http://example.com/video.mp4";
        Path tempFilePath = Files.createTempFile("temp", ".jpg");
        String expectedBase64String = Base64.getEncoder().encodeToString("dummy content".getBytes());


        doNothing().when(ffmpegUtil).cloudMp4Snap(any(), any(), any());

        File file = tempFilePath.toFile();
        FileUtils.writeByteArrayToFile(file, "dummy content".getBytes());

        // Perform method call
        ResponseResult<String> result = equipmentCameraController.getOssSnapNew(encryptedVideoUrl, timeSec);

        // Verify results
        assertEquals(505, result.getCode());
    }


    @Test
    public void testGetAudioStream() throws Exception {
        // 模拟入参
        Long id = 1L;
        Integer timeout = 60;
        Boolean broadcastMode = true;

        // 情况1：参数不全
        ResponseResult<Map<String, Object>> result = equipmentCameraController.getAudioStream(id, null, broadcastMode);
        assertEquals(500, result.getCode());

        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        videoEquipment.setOnline(1);
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        // 情况2：查询成功
        String jsonSuccessResponse = "{\"data\":{\"streamInfo\" : {\"rtc\":\"rtcUrl\", \"rtcs\":\"rtcsUrl\"}}}";
        Response mockResponse = Mockito.mock(Response.class);
        when(mockResponse.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert mockResponse.body() != null;
        when(mockResponse.body().string()).thenReturn(jsonSuccessResponse);

        String jsonSuccessResponse2 = "{\"data\":{\"pushKey\" : \"123456\" }}";
        Response mockResponse2 = Mockito.mock(Response.class);
        when(mockResponse2.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert mockResponse2.body() != null;
        when(mockResponse2.body().string()).thenReturn(jsonSuccessResponse2);

        when(videoPlatformComponent.getAudioStreamUrls(any(), any(), anyInt(), anyBoolean())).thenReturn(mockResponse);
        when(videoPlatformComponent.getUserInfoURLsUri()).thenReturn(mockResponse2);

        ResponseResult<Map<String, Object>> result2 = equipmentCameraController.getAudioStream(id, timeout, broadcastMode);
        assertEquals(200, result2.getCode());
        assertEquals("rtcUrl", result2.getData().get("rtc"));

        // 情况3：body为空
        when(mockResponse.body()).thenReturn(null);
        ResponseResult<Map<String, Object>> result3 = equipmentCameraController.getAudioStream(id, timeout, broadcastMode);
        assertEquals(500, result3.getCode());

        // 情况4：IO异常
        when(videoPlatformComponent.getAudioStreamUrls(any(), any(), anyInt(), anyBoolean())).thenThrow(new IOException("查询失败IOException"));
        ResponseResult<Map<String, Object>> result4 = equipmentCameraController.getAudioStream(id, timeout, broadcastMode);
        assertEquals(500, result4.getCode());

        // 情况5：设备不在线
        videoEquipment.setOnline(0);
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);
        ResponseResult<Map<String, Object>> result5 = equipmentCameraController.getAudioStream(id, timeout, broadcastMode);
        assertEquals(500, result5.getCode());

        // 情况5：设备未注册
        videoEquipment.setOnline(2);
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);
        ResponseResult<Map<String, Object>> result6 = equipmentCameraController.getAudioStream(id, timeout, broadcastMode);
        assertEquals(500, result6.getCode());
    }

    @Test
    public void testStopAudioStream() throws Exception {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        String stringResponse = "{\"code\" : 0}";
        Response httpResponse = Mockito.mock(Response.class);
        when(httpResponse.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert httpResponse.body() != null;
        when(httpResponse.body().string()).thenReturn(stringResponse);

        when(videoPlatformComponent.stopAudioStreamURLs(any(), any())).thenReturn(httpResponse);

        ResponseResult<String> result = equipmentCameraController.stopAudioStream(1L);

        assertEquals( "音频流已关闭",result.getData());
        assertEquals(200, result.getCode());

        // IO异常
        when(videoPlatformComponent.stopAudioStreamURLs(any(), any())).thenThrow(new IOException("IO异常"));
        ResponseResult<String> result2 = equipmentCameraController.stopAudioStream(1L);

        assertEquals(500, result2.getCode());
        assertEquals("音频流关闭失败", result2.getMessage());
    }

    @Test
    public void testGetUserInfo() throws IOException {

        String jsonString = "{\"data\" : {\"pushKey\" : \"1234567\"}}";
        Response response = Mockito.mock(Response.class);
        when(response.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert response.body() != null;
        when(response.body().string()).thenReturn(jsonString);

        when(videoPlatformComponent.getUserInfoURLsUri()).thenReturn(response);

        ResponseResult<Map<String, Object>> result = equipmentCameraController.getUserInfo();

        assertEquals(MD5Util.encode("1234567"), result.getData().get("pushKey"));

        // pushKey为空
        String jsonString2 = "{\"data\" : {\"pushKey\" : \"\"}}";
        Response response2 = Mockito.mock(Response.class);
        when(response2.body()).thenReturn(Mockito.mock(ResponseBody.class));
        assert response2.body() != null;
        when(response2.body().string()).thenReturn(jsonString2);

        when(videoPlatformComponent.getUserInfoURLsUri()).thenReturn(response2);

        ResponseResult<Map<String, Object>> result2 = equipmentCameraController.getUserInfo();

        assertEquals("获取pushKey失败", result2.getMessage());

        // IO异常
        when(videoPlatformComponent.getUserInfoURLsUri()).thenThrow(new IOException());

        ResponseResult<Map<String, Object>> result3 = equipmentCameraController.getUserInfo();

        assertEquals("获取用户信息失败", result3.getMessage());
    }

    @Test
    public void testGetOssList() throws IOException {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        // 模拟传入参数
        CloudRecordDTO cloudRecordDTO = new CloudRecordDTO();
        cloudRecordDTO.setDateDay("2024-02-28");
        cloudRecordDTO.setPageNum(1);
        cloudRecordDTO.setPageSize(20);
        cloudRecordDTO.setId(1L);

        // 模拟中台返回结果
        String jsonString = "{\"data\" : [{\"id\" : 1, \"name\" : \"test\", \"url\" : \"test.com\"}]}";
        Response response = Mockito.mock(Response.class);
        when(response.body()).thenReturn(Mockito.mock(ResponseBody.class));
        when(response.isSuccessful()).thenReturn(true);
        assert response.body() != null;
        when(response.body().string()).thenReturn(jsonString);
        when(videoPlatformComponent.getOssList(any(OssRecordInfo.class))).thenReturn(response);

        ResponseResult<Map<String, Object>> result = equipmentCameraController.getOssList(cloudRecordDTO);
        assertEquals(200, result.getCode());

        // IO异常
        when(videoPlatformComponent.getOssList(any(OssRecordInfo.class))).thenThrow(new IOException());
        ResponseResult<Map<String, Object>> result2 = equipmentCameraController.getOssList(cloudRecordDTO);
        assertEquals(200, result2.getCode());
    }


    @Test
    public void testAddDevice() {
        // 模拟传入参数
        user.setId(1L);

        EquipmentChannelDTO equipmentChannelDTO = new EquipmentChannelDTO();
        equipmentChannelDTO.setAreaCode("110000");
        equipmentChannelDTO.setChannelId("1");
        equipmentChannelDTO.setDeviceId("1");
        equipmentChannelDTO.setName("test");
        equipmentChannelDTO.setResourcePackageId(1L);

        ResourcePackageEntity resourcePackageEntity = new ResourcePackageEntity();
        resourcePackageEntity.setId(1L);
        resourcePackageEntity.setUserId(1L);
        resourcePackageEntity.setResourceTypeId(1);
        resourcePackageEntity.setStartDate(new Date());

        when(resourcePackageService.getById(any())).thenReturn(resourcePackageEntity);

        EquipmentCameraEntity equipmentCameraEntity = new EquipmentCameraEntity();
        equipmentCameraEntity.setId(1L);
        equipmentCameraEntity.setName("test");

        // 情况1：MAC地址已经被绑定
        when(equipmentCameraService.getByMacAddress(any())).thenReturn(equipmentCameraEntity);

        ResponseResult<String> result = equipmentCameraController.addDevice(equipmentChannelDTO);
        assertEquals(200, result.getCode());

        // 情况2：MAC地址未被绑定
        when(equipmentCameraService.getByMacAddress(any())).thenReturn(null);
        when(equipmentCameraService.isDeviceNameExisted(equipmentChannelDTO.getName(), user.getId(), null)).thenReturn(false);

        when(equipmentCameraService.generateGbDeviceId(any(EquipmentChannelDTO.class))).thenReturn("1");

        when(equipmentCameraService.save(any(EquipmentCameraEntity.class))).thenReturn(true);

        ResponseResult<String> result2 = equipmentCameraController.addDevice(equipmentChannelDTO);
        assertEquals(200, result2.getCode());

        // 情况3：参数校验
        // 设备名称
        equipmentChannelDTO.setName(null);
        ResponseResult<String> result3 = equipmentCameraController.addDevice(equipmentChannelDTO);
        assertEquals(500, result3.getCode());
        assertEquals("设备名称不能为空", result3.getMessage());

        // 行政区域
        equipmentChannelDTO.setName("test");
        equipmentChannelDTO.setAreaCode(null);
        ResponseResult<String> result4 = equipmentCameraController.addDevice(equipmentChannelDTO);
        assertEquals(500, result4.getCode());
        assertEquals("当前区域编码有误", result4.getMessage());

        // 未绑定资源包
        equipmentChannelDTO.setAreaCode("110000");
        equipmentChannelDTO.setResourcePackageId(null);
        ResponseResult<String> result5 = equipmentCameraController.addDevice(equipmentChannelDTO);
        assertEquals(500, result5.getCode());
        assertEquals("请选择需要绑定的资源包", result5.getMessage());
    }

    @Test
    public void scanUsesPreviousActivationPasswordOrGeneratesWhenMissing() {
        EquipmentChannelDTO dto = new EquipmentChannelDTO();
        dto.setMacAddress("TEST-SCAN"); dto.setName("test"); dto.setAreaCode("110000"); dto.setResourcePackageId(1L);
        ResourcePackageEntity resource = new ResourcePackageEntity();
        resource.setUserId(1L); resource.setResourceTypeId(1); resource.setMeiTuan(0);
        com.unicom.video_server.dto.ResourcePackageTypeDTO type = new com.unicom.video_server.dto.ResourcePackageTypeDTO();
        type.setCloudRecordDays(0);
        when(resourcePackageService.getById(1L)).thenReturn(resource);
        when(resourcePackageService.getResourcePackageType(1)).thenReturn(type);
        List<EquipmentCameraEntity> saved = new ArrayList<>();
        doAnswer(call -> { saved.add(call.getArgument(0)); return true; })
                .when(equipmentCameraService).save(any(EquipmentCameraEntity.class));
        for (String previous : Arrays.asList("test-previous", null, "")) {
            when(equipmentCameraService.getPreviousActivationPassword("TEST-SCAN")).thenReturn(previous);
            assertEquals(200, equipmentCameraController.addDevice(dto).getCode().intValue());
        }
        assertEquals("test-previous", saved.get(0).getActivationPssword());
        assertEquals(10, saved.get(1).getActivationPssword().length());
        assertEquals(10, saved.get(2).getActivationPssword().length());
    }

    @Test
    public void testDeleteDevice() {
        // 准备测试数据
        Long videoId = 1L;
        EquipmentCameraEntity equipmentCamera = new EquipmentCameraEntity();
        equipmentCamera.setId(videoId);

        // 模拟依赖行为
        when(equipmentCameraService.checkCameraPermission(videoId)).thenReturn(equipmentCamera);
        when(aiDeviceConfigService.delete(equipmentCamera)).thenReturn(true);
        doNothing().when(equipmentCameraService).deleteCloudRecord(Collections.singletonList(equipmentCamera));
        doNothing().when(equipmentCameraService).removeLogic(Collections.singletonList(videoId));

        // 使用ArgumentCaptor捕获LambdaUpdateWrapper
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), EquipmentCameraEntity.class);
        ArgumentCaptor<LambdaUpdateWrapper<EquipmentCameraEntity>> updateWrapperCaptor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        when(equipmentCameraService.update(updateWrapperCaptor.capture())).thenReturn(true);

        // 执行待测方法
        ResponseResult<String> result = equipmentCameraController.deleteDevice(videoId);

        // 验证结果
        assertNotNull(result);
        assertEquals("删除成功", result.getData());
    }


    @Test
    public void testMacAddressCheck() {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setUserId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("1");
        videoEquipment.setDeleteStatus(false);
        when(equipmentCameraService.getByMacAddress(any())).thenReturn(videoEquipment);

        // 设置用户ID
        user.setId(1L);

        // 情况1：如果是当前用户，再次扫码未删除的设备，直接提示该设备已经绑定 执行待测方法
        ResponseResult<EquipmentCameraInfoVO> result = equipmentCameraController.macAddressCheck("macAddress");

        // 验证结果
        assertNotNull(result);
        assertEquals(500, result.getCode());
        assertEquals("该设备已注册", result.getMessage());

        // 情况2：当前用户，再次扫码已删除的设备，回显，重新上线
        videoEquipment.setDeleteStatus(true);
        when(equipmentCameraService.getByMacAddress(any())).thenReturn(videoEquipment);

        EquipmentCameraInfoVO equipmentCameraInfoVO = new EquipmentCameraInfoVO();
        equipmentCameraInfoVO.setDeviceId("431123199954654");
        when(equipmentCameraService.getDeviceInfoByMacAddress(any())).thenReturn(equipmentCameraInfoVO);
        when(equipmentCameraService.getAreaByCode(any())).thenReturn("湖南长沙");

        ResponseResult<EquipmentCameraInfoVO> result2 = equipmentCameraController.macAddressCheck("macAddress");

        // 验证结果
        assertNotNull(result2);
        assertEquals(200, result2.getCode());

        // 情况3：不同用户，扫码已经绑定过的设备，无论是否被删除，都提示该设备已经绑定
        user.setId(2L);
        ResponseResult<EquipmentCameraInfoVO> result3 = equipmentCameraController.macAddressCheck("macAddress");
        // 验证结果
        assertNotNull(result3);
        assertEquals(500, result3.getCode());

        // 情况4：mac地址不存在，即首次注册
        when(equipmentCameraService.getByMacAddress(any())).thenReturn(null);
        ResponseResult<EquipmentCameraInfoVO> result4 = equipmentCameraController.macAddressCheck("macAddress");
        // 验证结果
        assertNotNull(result4);
        assertEquals(200, result4.getCode());
    }

    @Test
    public void testSetDeviceName() {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        // 模拟传入参数
        Long videoId = 1L;
        String name = "test";

        ResponseResult<String> result = equipmentCameraController.setDeviceName(videoId, null);
        assertEquals(500, result.getCode());
        assertEquals("设备名称不能为空", result.getMessage());

        when(equipmentCameraService.isDeviceNameExisted(any(), any(), any())).thenReturn(true);
        ResponseResult<String> result2 = equipmentCameraController.setDeviceName(videoId, name);
        assertEquals(500, result2.getCode());
        assertEquals("设备名称已存在", result2.getMessage());

        when(equipmentCameraService.isDeviceNameExisted(any(), any(), any())).thenReturn(false);
        when(equipmentCameraService.saveOrUpdate(any(EquipmentCameraEntity.class))).thenReturn(true);
        ResponseResult<String> result3 = equipmentCameraController.setDeviceName(videoId, name);
        assertEquals(200, result3.getCode());
        assertEquals("success", result3.getMessage());

        when(equipmentCameraService.saveOrUpdate(any(EquipmentCameraEntity.class))).thenReturn(false);
        ResponseResult<String> result4 = equipmentCameraController.setDeviceName(videoId, name);
        assertEquals(500, result4.getCode());
        assertEquals("修改失败", result4.getMessage());
    }

    @Test
    public void testGetDeviceInfo() {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        EquipmentCameraInfoVO equipmentCameraInfoVO = new EquipmentCameraInfoVO();
        equipmentCameraInfoVO.setDeviceId("431123199954654");
        when(equipmentCameraService.getDeviceInfo(any())).thenReturn(equipmentCameraInfoVO);

        ResponseResult<EquipmentCameraInfoVO> result = equipmentCameraController.getDeviceInfo(1L);
        assertEquals(200, result.getCode());
        assertEquals("431123199954654", result.getData().getDeviceId());
    }

    @Test
    public void testGetAlgorithmList() {
        // 模拟查询设备成功
        EquipmentCameraEntity videoEquipment = new EquipmentCameraEntity();
        videoEquipment.setId(1L);
        videoEquipment.setDeviceId("1");
        videoEquipment.setChannelId("2");
        when(equipmentCameraService.checkCameraPermission(1L)).thenReturn(videoEquipment);

        List<AlgorithmSceneConfigurationVO> algorithmSceneConfigurationVOS = new ArrayList<>();
        AlgorithmSceneConfigurationVO algorithmSceneConfigurationVO = new AlgorithmSceneConfigurationVO();
        algorithmSceneConfigurationVO.setAlgorithmId(1);
        algorithmSceneConfigurationVO.setAlgorithmName("test");
        algorithmSceneConfigurationVO.setAlgorithmCode("test");
        algorithmSceneConfigurationVO.setEquipmentId("1");
        algorithmSceneConfigurationVO.setEquipmentName("test");
        algorithmSceneConfigurationVOS.add(algorithmSceneConfigurationVO);

        when(resourcePackageService.listEquipmentAlgorithmSceneConfiguration(any())).thenReturn(algorithmSceneConfigurationVOS);

        ResponseResult<List<AlgorithmSceneConfigurationVO>> result = equipmentCameraController.getAlgorithmList(1L);
        assertEquals(200, result.getCode());
        assertEquals(1, result.getData().size());

    }

    @Test
    public void testGenerateSign() {
        // 模拟入参
        String appKey = "testApp";
        String appSecret = "testSecret";
        String appId = "testId";

        Map<String, String> result = equipmentCameraController.generateSign(appKey, appSecret, appId);
        assertNotNull(result);
        assertEquals(2, result.size());
    }

}
