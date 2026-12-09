package com.unicom.video_server.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.google.common.base.Strings;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.config.OssConfig;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.MeiTuanSecretVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.*;
import com.unicom.video_server.component.ActivationDeviceCacheComponent;
import com.unicom.video_server.component.Gb28181InfoCacheComponent;
import com.unicom.video_server.component.MeiTuanComponent;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.entity.UserScreenConfigEntity;
import com.unicom.video_server.enums.PushTypeEnum;
import com.unicom.video_server.service.*;
import com.unicom.video_server.task.VideoPlatformAsyncTask;
import com.unicom.video_server.service.DeviceResourceService;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import com.unicom.video_server.utils.*;
import com.unicom.video_server.utils.DateUtil;
import com.unicom.video_server.utils.EscapeUtil;
import com.unicom.video_server.utils.meituan.BodyStr;
import com.unicom.video_server.utils.meituan.EncryptedDataRequest;
import com.unicom.video_server.utils.meituan.MeiTuanApiResponse;
import com.unicom.video_server.utils.meituan.MeiTuanRSAUtil;
import com.unicom.video_server.vo.AlgorithmSceneConfigurationVO;
import com.unicom.video_server.vo.AlarmTimelineVO;
import com.unicom.video_server.vo.CameraAvConfigDictVO;
import com.unicom.video_server.vo.CameraAvConfigVO;
import com.unicom.video_server.vo.EquipmentCameraInfoVO;
import com.unicom.video_server.vo.EquipmentCameraVO;
import com.unicom.video_server.vo.ScreenConfigVO;
import com.unicom.video_server.vo.DeviceShareVO;
import com.unicom.video_server.vo.DeviceSharePreviewVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import okhttp3.Response;
import org.apache.commons.compress.utils.IOUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;
import javax.validation.Valid;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
//import okhttp3.RequestBody;

/**
 * 功能描述: 设备管理
 *
 * @author Lil_Seven
 * @version [视频云标准版v1.0]
 */


@RestController
@RequestMapping("/video")
@Api(tags = "设备摄像头管理控制类")
@Slf4j
public class EquipmentCameraController {
    private final Integer ID_LENGTH = 20;

    @Resource
    private UserMapper userMapper;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private DeviceShareService deviceShareService;

    @Resource
    private EquipmentCameraAvConfigService equipmentCameraAvConfigService;

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Resource
    private Gb28181InfoCacheComponent gb28181InfoCacheComponent;

    @Resource
    private ActivationDeviceCacheComponent activationDeviceCacheComponent;

    @Resource
    private ResourcePackageService resourcePackageService;

    @Resource
    private AiDeviceConfigService aiDeviceConfigService;

    @Resource
    private FfmpegUtil ffmpegUtil;

    @Resource
    private GroupCameraRelationService groupCameraRelationService;

    @Resource
    private VideoPlatformAsyncTask videoPlatformAsyncTask;

    @Resource
    private IRegulatoryPlatformDataService regulatoryPlatformDataService;

    @Resource
    private RedisComponent redisUtil;

    @Resource
    private OssConfig ossConfig;

    @Resource
    private DeviceResourceService deviceResourceService;

    @Resource
    private ResourcePackageMapper resourcePackageMapper;

    @Resource
    private CbssOrderInfoService cbssOrderInfoService;

    @Resource
    private UserScreenConfigService userScreenConfigService;

    @Resource
    private UserService userService;

    @Resource
    private AiAlarmInfoService aiAlarmInfoService;

    /**
     * 首页列表查询自己；列表
     * 查询参数：在线状态、设备名称
     */
    @GetMapping(value = "/page")
    @Operation(summary = "列出设备摄像头列表", description = "根据提供的查询条件分页获取设备摄像头列表")
    @ApiResponse(responseCode = "200", description = "成功获取设备摄像头列表", content = @Content(schema = @Schema(implementation = ResponseResult.class)))
    public ResponseResult<IPage<EquipmentCameraVO>> list(@RequestParam(defaultValue = "1", required = false) Integer pageNum,
                                                        @RequestParam(defaultValue = "10", required = false) Integer pageSize,
                                                        @RequestParam(required = false) String name) {
        //只能拿到自己的设备
        UserInfo user = SessionUserUtils.getUser();
        IPage<EquipmentCameraVO> videoVOIPage = equipmentCameraService.videoPage(pageNum,pageSize,user.getId(),name);
        return ResponseResult.success(videoVOIPage);
    }

    /**
     * 首页列表查询
     * 查询参数：在线状态、设备名称
     */
    @PostMapping(value = "/list")
    @Operation(summary = "列出设备摄像头列表", description = "根据提供的查询条件分页获取设备摄像头列表")
    @ApiResponse(responseCode = "200", description = "成功获取设备摄像头列表", content = @Content(schema = @Schema(implementation = ResponseResult.class)))
    public ResponseResult<List<EquipmentCameraVO>> list() {
        //只能拿到自己的设备
        UserInfo user = SessionUserUtils.getUser();
        List<EquipmentCameraVO> videoVOIPage = equipmentCameraService.videoList(user.getId());
        equipmentCameraService.getSnap(videoVOIPage);
        return ResponseResult.success(videoVOIPage);
    }

    /**
     * 获取当前登录用户下的NVR设备信息列表
     */
    @GetMapping(value = "/nvrDeviceIds")
    @Operation(summary = "获取NVR设备信息列表", description = "获取当前登录用户账号下面的NVR设备信息列表（包含设备编号、区域编码、行业编码，去重）")
    @ApiResponse(responseCode = "200", description = "成功获取NVR设备信息列表", content = @Content(schema = @Schema(implementation = ResponseResult.class)))
    public ResponseResult<List<NvrDeviceInfoDTO>> getNvrDeviceIds() {
        UserInfo user = SessionUserUtils.getUser();
        List<NvrDeviceInfoDTO> nvrDeviceInfos = equipmentCameraService.getNvrDeviceIdsByUserId(user.getId());
        return ResponseResult.success(nvrDeviceInfos);
    }

    /**
     * 同步设备状态
     */
    @GetMapping(value = "/syncStatus")
    @Operation(summary = "同步设备状态", description = "手动同步单个设备状态", parameters = {@Parameter(name = "id", description = "设备主键ID", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "同步成功", content = @Content(schema = @Schema(implementation = GroupCameraDTO.class))), @ApiResponse(responseCode = "500", description = "同步失败")})
    public ResponseResult<GroupCameraDTO> syncStatus(@Parameter(name = "id", description = "设备主键ID", required = true) @RequestParam("id") Long id) {
        //越权判断 判断是否为当前用户的设备
        equipmentCameraService.checkCameraPermission(id);

        GroupCameraDTO groupCameraDTO = equipmentCameraService.syncDeviceStatus(id);
        if (groupCameraDTO != null) {
            return ResponseResult.success(groupCameraDTO);
        } else {
            return ResponseResult.error("同步失败");
        }
    }


    /**
     * 视频播放接口
     * 入参为 deviceId channelId 掉中台的视频播放接口
     * logical = logical.OR 满足任一条件整个表达式为true
     */
    @Operation(summary = "视频播放", description = "根据设备ID播放视频", parameters = {@Parameter(name = "id", description = "设备主键ID")}, responses = @ApiResponse(responseCode = "200", description = "成功播放视频", content = @Content(schema = @Schema(title = "视频流", description = "视频流"))))
    @GetMapping(value = "/play/start")
    public ResponseResult<Map<String, Object>> start(@Parameter(name = "id", description = "设备主键ID") @RequestParam("id") Long id) {
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPlayPermission(id);
        //播放
        try {
            //通过视频中台播放
            Response response = videoPlatformComponent.play(equipmentCamera.getDeviceId(), equipmentCamera.getChannelId());
            if (response.body() != null) {
                ResponseResult<Map<String, Object>> map = JSON.parseObject(response.body().string(), ResponseResult.class);
                response.close();
                if (map.getData() != null) {
                    return ResponseResult.success(map.getData());
                }
            }
        } catch (IOException e) {
            log.info("点播失败IOException" + e.getMessage());
        }
        return ResponseResult.errorNoAlert("点播失败");
    }

    /**
     * 视频播放接口
     * 入参为 deviceId channelId 掉中台的视频播放接口
     * logical = logical.OR 满足任一条件整个表达式为true
     */
    @Operation(summary = "视频断流", description = "根据ID将正在播放的视频断流", parameters = {@Parameter(name = "id", description = "设备主键ID")}, responses = @ApiResponse(responseCode = "200", description = "断流成功"))
    @GetMapping(value = "/play/stop")
    public ResponseResult<Map<String, Object>> stop(@Parameter(name = "id", description = "设备主键ID") @RequestParam("id") Long id) {
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPlayPermission(id);
        //播放
        try {
            //通过视频中台播放
            Response response = videoPlatformComponent.stopPlay(equipmentCamera.getDeviceId(), equipmentCamera.getChannelId());
            if (response.body() != null) {
                ResponseResult<Map<String, Object>> map = JSON.parseObject(response.body().string(), ResponseResult.class);
                response.close();
                if (map.getData() != null) {
                    return ResponseResult.success(map.getData());
                }
            }
        } catch (IOException e) {
            log.info("点播失败IOException" + e.getMessage());
        }
        return ResponseResult.errorNoAlert("点播失败");
    }


    /**
     * 云台控制
     *
     * @param command       命令 实现四个角度移动，上下左右：up,down,left,right，stop, zoomin放大, zoomout缩小
     * @param horizonSpeed  横向速度  默认255
     * @param verticalSpeed 纵向速度  默认255
     * @param zoomSpeed     缩放速度  默认255
     * @return code: msg:
     */
    @GetMapping("/control")
    @Operation(summary = "控制云台动作", description = "根据设备ID和通道ID发送控制命令", parameters = {@Parameter(name = "id", description = "设备主键ID", required = true), @Parameter(name = "command", description = "控制命令", required = true), @Parameter(name = "horizonSpeed", description = "水平速度", required = true), @Parameter(name = "verticalSpeed", description = "垂直速度", required = true), @Parameter(name = "zoomSpeed", description = "缩放速度", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "操作成功", content = @Content(schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "服务器内部错误", content = @Content(schema = @Schema(implementation = String.class)))})
    public ResponseResult<String> control(@Parameter(name = "id", description = "设备主键ID") @RequestParam("id") Long id, @Parameter(name = "command", description = "控制命令", required = true) @RequestParam String command, @Parameter(name = "horizonSpeed", description = "水平速度") @RequestParam(defaultValue = "255", required = false) int horizonSpeed, @Parameter(name = "verticalSpeed", description = "垂直速度") @RequestParam(defaultValue = "255", required = false) int verticalSpeed, @Parameter(name = "zoomSpeed", description = "缩放速度") @RequestParam(defaultValue = "255", required = false) int zoomSpeed) {
        //越权判断 判断是否为当前用户的设备
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(id);
        try {
            Response response = videoPlatformComponent.control(equipmentCamera.getDeviceId(), equipmentCamera.getChannelId(), command, horizonSpeed, verticalSpeed, zoomSpeed);
            response.close();
            return ResponseResult.success("操作成功");
        } catch (IOException e) {
            log.info("控制出错IOException：" + e.getMessage());
        }
        return ResponseResult.errorNoAlert("操作失败");
    }

    @GetMapping("/getSnap")
    @Operation(summary = "获取视频快照", description = "根据设备ID获取视频快照", parameters = {@Parameter(name = "id", description = "设备主键ID", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "获取快照失败", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class)))})

    public ResponseResult<String> getSnap(@Parameter(name = "id", description = "设备主键ID", required = true) @RequestParam Long id) {
        // 鉴权
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(id);

        try {
            Response response = videoPlatformComponent.getQuickSnap(equipmentCamera.getDeviceId(), equipmentCamera.getChannelId());
            if (response.isSuccessful()) {
                InputStream inputStream = response.body().byteStream();
                byte[] bytes = IOUtils.toByteArray(inputStream);
                String quickSnapBase64 = Base64.getEncoder().encodeToString(bytes);
                return ResponseResult.success(quickSnapBase64);
            }
        } catch (IOException e) {
            log.error("快照失败 IOException" + e.getMessage());
        }
        // 修改状态码：防止前台一直 报 错误提示，
        return ResponseResult.success("快照失败");

    }


    @GetMapping("/getSnapOss")
    @Operation(summary = "获取视频快照", description = "根据设备ID获取视频快照", parameters = {@Parameter(name = "id", description = "设备主键ID", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "获取快照失败", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class)))})

    public ResponseResult<String> getSnapOss(@Parameter(name = "id", description = "设备主键ID", required = true) @RequestParam Long id) {
        // 鉴权
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(id);

        try {
            Response response = videoPlatformComponent.getQuickSnap(equipmentCamera.getDeviceId(), equipmentCamera.getChannelId());
            if (response.isSuccessful()) {
                InputStream inputStream = response.body().byteStream();
                byte[] imageBytes = IOUtils.toByteArray(inputStream);
                // 替换原有Base64转换逻辑
                InputStream inputStream1 = new ByteArrayInputStream(imageBytes);
                ByteArrayOutputStream compressedStream = new ByteArrayOutputStream();
// 压缩参数（封面图推荐值）
                Thumbnails.of(inputStream1)
                        .width(640)                      // 限制宽度（高度按比例缩放）[2](@ref)
                        .outputQuality(0.7f)             // 质量压缩70% [2,5](@ref)
                        .outputFormat("jpg")             // JPG格式压缩率更高[2](@ref)
                        .toOutputStream(compressedStream);
                byte[] compressedBytes = compressedStream.toByteArray(); // 直接获得压缩后字节
                MultipartFile file = new BytesToMultipartFile(compressedBytes, "snapshot.jpg");
                // 1. 直接生成 JPG 扩展名，跳过原始文件依赖
                String fileExtension = "jpg";
                String fileName = org.apache.commons.lang3.StringUtils.join("snapshot-", equipmentCamera.getId(), "-", System.currentTimeMillis(), ".", fileExtension);
                OssUtil.uploadPicture(fileName, file, ossConfig.getBucketName());
                String picUrl = ossConfig.getEndPoint().replace("-internal", "") + "/" + ossConfig.getBucketName() + "/" + fileName;
                return ResponseResult.success(picUrl);
            }
        } catch (IOException e) {
            log.error("快照失败 IOException" + e.getMessage());
        }
        // 修改状态码：防止前台一直 报 错误提示，
        return ResponseResult.success("快照失败");

    }


    @GetMapping("/getTimeRealSnap")
    @Operation(summary = "获取视频截图", description = "根据设备ID、通道ID和flv实时流获取视频实时截图", parameters = {@Parameter(name = "id", description = "设备主键ID", required = true), @Parameter(name = "playUrl", description = "视频流", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "获取截图失败", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class)))})

    public ResponseResult<String> getTimeRealSnap(@Parameter(name = "id", description = "设备主键ID", required = true) @RequestParam Long id, @Parameter(name = "playUrl", description = "视频流", required = true) @RequestParam String playUrl) {

        //越权判断 判断是否为当前用户的设备
        equipmentCameraService.checkCameraPermission(id);

        try {
            Response response = videoPlatformComponent.getTimeRealSnap(playUrl);
            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                Map<String, Object> map1 = JSON.parseObject(map.get("data").toString(), Map.class);
                if (map1.containsKey("data")) {
                    String snapBase64 = (String) map1.get("data");
                    return ResponseResult.success(snapBase64);
                }
                return ResponseResult.errorNoAlert("截图失败");
            }
        } catch (IOException e) {
            log.error("截图失败 IOException" + e.getMessage());
        }
        // 修改状态码：防止前台一直 报 错误提示，
        return ResponseResult.errorNoAlert("截图失败");
    }

    @GetMapping("/getOssSnapBySnapServer")
    @Operation(summary = "获取Oss录像截图", description = "根据设备云存录像URL和时间获取截图", parameters = {@Parameter(name = "videoUrl", description = "设备云存录像URL", required = true), @Parameter(name = "timeSec", description = "截图时间", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "获取截图失败", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class)))})
    public ResponseResult<String> getOssSnap(@Parameter(name = "videoUrl", description = "加密后的设备云存录像URL", required = true) @RequestParam String videoUrl, @Parameter(name = "timeSec", description = "截图时间", required = true) @RequestParam Integer timeSec) throws Exception {

        try {
            Response response = videoPlatformComponent.getOssSnapBySnapServer(AesEncryptUtil.aesDecrypt(videoUrl), timeSec);
            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                Map<String, Object> map1 = JSON.parseObject(map.get("data").toString(), Map.class);
                if (map1.containsKey("data")) {
                    String snapBase64 = (String) map1.get("data");
                    return ResponseResult.success(snapBase64);
                }
                return ResponseResult.errorNoAlert("截图失败");
            }
        } catch (IOException e) {
            log.error("截图失败 IOException" + e.getMessage());
        }
        // 修改状态码：防止前台一直 报 错误提示，
        return ResponseResult.errorNoAlert("截图失败");
    }


    @GetMapping("/getOssSnap")
    @Operation(summary = "应用侧直接获取Oss录像截图", description = "根据设备云存录像URL和时间获取截图", parameters = {@Parameter(name = "videoUrl", description = "设备云存录像URL", required = true), @Parameter(name = "timeSec", description = "截图时间", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "获取截图失败", content = @Content(mediaType = "application/json", schema = @Schema(implementation = String.class)))})
    public ResponseResult<String> getOssSnapNew(@Parameter(name = "videoUrl", description = "加密后的设备云存录像URL", required = true) @RequestParam String videoUrl, @Parameter(name = "timeSec", description = "截图时间", required = true) @RequestParam Integer timeSec) throws Exception {
        //截图
        log.info("开始云存截图");
        String outputFile = ffmpegUtil.getSnapFilePath() + System.currentTimeMillis() + ".jpg";
        ffmpegUtil.cloudMp4Snap(AesEncryptUtil.aesDecrypt(videoUrl), DateUtil.timeToDate(timeSec), outputFile);

        //读取文件
        File file = new File(outputFile);
        byte[] fileContent = new byte[(int) file.length()];
        String base64 = "";
        try (FileInputStream fileInputStream = new FileInputStream(file)) {
            // 读取文件内容到字节数组
            fileInputStream.read(fileContent);
            // 将字节数组转换为Base64编码
            base64 = Base64.getEncoder().encodeToString(fileContent);
            file.delete();
            return ResponseResult.success(base64);
        } catch (IOException e) {
            log.info("截图失败");
        }
        return ResponseResult.errorNoAlert("截图失败");
    }




    @GetMapping("/getAudioStream")
    @Operation(summary = "获取音频流", description = "开始广播，获取音频流", parameters = {@Parameter(name = "id", description = "设备主键ID", required = true), @Parameter(name = "timeout", description = "超时时间", required = true), @Parameter(name = "broadcastMode", description = "广播模式", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Map.class))), @ApiResponse(responseCode = "500", description = "参数错误")})
    public ResponseResult<Map<String, Object>> getAudioStream(@Parameter(name = "id", description = "设备主键ID", required = true) @RequestParam(value = "id", required = true) Long id, @Parameter(name = "timeout", description = "超时时间", required = true) @RequestParam(value = "timeout", required = true) Integer timeout, @Parameter(name = "broadcastMode", description = "广播模式", required = true) @RequestParam(value = "broadcastMode", required = true) Boolean broadcastMode) throws Exception {
        if (id == null || timeout == null || broadcastMode == null) {
            return ResponseResult.error("参数不能为空");
        }

        // 纵向鉴权 只能获取到当前用户下设备的音频流
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(id);

        // 判断该设备是否在线
        if (equipmentCamera.getOnline() != 1) {
            if (equipmentCamera.getOnline() == 0) {
                return ResponseResult.error("该设备已离线，无法进行喊话");
            }
            if (equipmentCamera.getOnline() == 2){
                return ResponseResult.error("该设备未注册，无法进行喊话");
            }
        }

        try {
            // 获取音频流
            Response response = videoPlatformComponent.getAudioStreamUrls(equipmentCamera.getDeviceId(), equipmentCamera.getChannelId(), timeout, broadcastMode);
            // 拿到push-key
            Response response2 = videoPlatformComponent.getUserInfoURLsUri();

            if (response.body() != null && response2.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                Map<String, Object> stream = JSON.parseObject(map.get("data").toString(), Map.class);
                Map<String, Object> streamInfo = JSON.parseObject(stream.get("streamInfo").toString(), Map.class);

                Map<String, Object> map2 = JSON.parseObject(response2.body().string(), Map.class);
                String pushKey = null;
                if (map2.containsKey("data")) {
                    Map<String, Object> data = JSON.parseObject(map2.get("data").toString(), Map.class);
                    pushKey = (String) data.get("pushKey");
                    if (StringUtils.isNullOrEmpty(pushKey)) {
                        return ResponseResult.error("获取pushKey失败");
                    }
                    pushKey = MD5Util.encode(pushKey);

                }

                String rtc = streamInfo.get("rtc").toString();
                String rtcs = streamInfo.get("rtcs").toString();

                Map<String, Object> resultMap = new HashMap<>();
                resultMap.put("rtc", rtc);
                resultMap.put("rtcs", rtcs);
                resultMap.put("pushKey", pushKey);

                response.close();
                response2.close();

                return ResponseResult.success(resultMap);
            } else {
                response.close();
                response2.close();

                return ResponseResult.error("responseBody为空");
            }

        } catch (IOException e) {
            log.info("获取音频流失败IOException：" + e.getMessage());
        }
        return ResponseResult.error("获取音频流失败");
    }


    @GetMapping("/stopAudioStream")
    @Operation(summary = "结束广播", description = "结束广播，停止获取音频流", parameters = {@Parameter(name = "id", description = "设备主键ID", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "参数错误")})
    public ResponseResult<String> stopAudioStream(@Parameter(name = "id", description = "设备主键ID", required = true) @RequestParam(value = "id", required = true) Long id) throws Exception {

        // 纵向鉴权 只能关闭到当前用户下设备的音频流
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(id);

        try {
            Response response = videoPlatformComponent.stopAudioStreamURLs(equipmentCamera.getDeviceId(), equipmentCamera.getChannelId());
            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                response.close();
                if (map.get("code").equals(0)) {
                    return ResponseResult.success("音频流已关闭");
                }
            }
        } catch (IOException e) {
            log.info("音频流关闭失败IOException：" + e.getMessage());
        }
        return ResponseResult.error("音频流关闭失败");
    }

    @GetMapping(value = "/updateAudio")
    @Operation(summary = "修改设备音频开关")
    public ResponseResult<String> updateAudio(@RequestParam("deviceId") List<String> deviceId,
                                              @RequestParam("channelId") List<String> channelId,
                                              @RequestParam("isOpen") Boolean isOpen) {
        if (deviceId == null || deviceId.isEmpty()) {
            return ResponseResult.error("请输入设备编号");
        }
        if (channelId == null || channelId.size() != deviceId.size()) {
            return ResponseResult.error("设备编号与通道编号数量不一致");
        }
        if (isOpen == null) {
            return ResponseResult.error("音频开关不能为空");
        }

        boolean hasUnregisteredDevice = false;
        for (int i = 0; i < deviceId.size(); i++) {
            EquipmentCameraEntity equipmentCamera = equipmentCameraService
                    .findByDeviceIdChannlId(deviceId.get(i), channelId.get(i));
            if (equipmentCamera != null && Integer.valueOf(2).equals(equipmentCamera.getOnline())) {
                hasUnregisteredDevice = true;
            }
        }

        List<EquipmentCameraEntity> updateList = new ArrayList<>();
        try {
            for (int i = 0; i < deviceId.size(); i++) {
                Response response = videoPlatformComponent.updateAudio(deviceId.get(i), channelId.get(i), isOpen);
                if (response != null) {
                    response.close();
                }
                EquipmentCameraEntity entity = new EquipmentCameraEntity();
                entity.setDeviceId(deviceId.get(i));
                entity.setChannelId(channelId.get(i));
                entity.setAudioEnabled(isOpen);
                updateList.add(entity);
            }
        } catch (IOException e) {
            log.error("设置设备音频开关失败, deviceId={}, channelId={}, isOpen={}", deviceId, channelId, isOpen, e);
            return ResponseResult.error("设置音频开关失败");
        }

        equipmentCameraService.batchUpdateAudioEnabled(updateList);

        return ResponseResult.success(hasUnregisteredDevice
                ? "设置成功,未注册设备需上线后再次设置"
                : "设置成功");
    }

    @PostMapping("/getUserInfo")
    @Operation(summary = "获取pushKey", description = "获取pushKey", responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "参数错误")})
    public ResponseResult<Map<String, Object>> getUserInfo() {
        try {
            Response response = videoPlatformComponent.getUserInfoURLsUri();
            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                response.close();
                if (map.containsKey("data")) {
                    Map<String, Object> data = JSON.parseObject(map.get("data").toString(), Map.class);
                    String pushKey = (String) data.get("pushKey");
                    if (StringUtils.isNullOrEmpty(pushKey)) {
                        return ResponseResult.error("获取pushKey失败");
                    }
                    data.put("pushKey", MD5Util.encode(pushKey));
                    return ResponseResult.success(data);
                }
            }

        } catch (IOException e) {
            log.info("获取用户信息失败IOException：" + e.getMessage());
        }
        return ResponseResult.error("获取用户信息失败");
    }

    /**
     * 获取云端录像
     */
    @PostMapping(value = "/getOssList")
    @Operation(summary = "获取云端录像", description = "获取指定日期的云端录像", parameters = {@Parameter(name = "id", description = "设备主键ID", required = true), @Parameter(name = "dateDay", description = "指定日期", required = true), @Parameter(name = "pageNum", description = "页数，固定1", required = true), @Parameter(name = "pageSize", description = "每页数据条数，固定500", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = Map.class))), @ApiResponse(responseCode = "500", description = "参数错误")})
    public ResponseResult<Map<String, Object>> getOssList(@Parameter(name = "ossRecordInfo", description = "云存信息查询类", required = true) @RequestBody CloudRecordDTO cloudRecordDTO) {
        //越权判断 只能获取当前用户的云存列表
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(cloudRecordDTO.getId());

        OssRecordInfo ossRecordInfo = new OssRecordInfo();
        ossRecordInfo.setDeviceId(equipmentCamera.getDeviceId());
        ossRecordInfo.setChannelId(equipmentCamera.getChannelId());
        ossRecordInfo.setPage(cloudRecordDTO.getPageNum());
        ossRecordInfo.setRow(cloudRecordDTO.getPageSize());
        ossRecordInfo.setDateDay(cloudRecordDTO.getDateDay());
        //调用中台能力
        try {
            Response response = videoPlatformComponent.getOssList(ossRecordInfo);
            if (response.isSuccessful()) {
                assert response.body() != null;
                ResponseResult<Map<String, Object>> map = JSON.parseObject(response.body().string(), ResponseResult.class);
                response.close();
                return ResponseResult.success(map.getData());
            }

        } catch (IOException e) {
            log.error("获取云端录像失败 IOException" + e.getMessage());
        }
        return ResponseResult.success(new HashMap<>());
    }


    /**
     * 获取云端录像
     */
    @GetMapping(value = "/restartRecord")
    @Operation(summary = "重启对应设备录像", description = "重启对应设备录像")
    public ResponseResult<String> restartRecord(@RequestParam String deviceId,@RequestParam String channelId) {
        String redisLock= deviceId + "restartRecord:" + channelId;
        if (redisUtil.hasKey(redisLock)) {
            return ResponseResult.success("生成录像间隔为5分钟");
        } else {
            redisUtil.set(redisLock, "restartRecord", 300L);
        }
        //调用中台能力
        try {
            // 获取当前时间并格式化
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String currentTime = sdf.format(new Date());
            // 输出日志
            log.info("开始生成录像，时间：[{}]，设备ID：[{}]", currentTime, deviceId);
            Response response = videoPlatformComponent.restartRecord(deviceId,channelId);
            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                response.close();
                if (map.get("code").equals(0)) {
                    return ResponseResult.success("云存保存成功");
                }else {
                    return ResponseResult.success("重启失败");
                }
            }
        } catch (IOException e) {
            log.error("重启对应设备录像失败:" + e.getMessage());
        }
        return ResponseResult.success("云存保存成功");
    }


    /**
     * 前端调用该接口直接生成国标编号并存储到数据库
     * 设备新增接口，直接存在应用测，直接绑定资源包
     * 定时任务去中台查询，看设备是否上线，若已经上线则更新设备状态
     */
    @PostMapping(value = "/addDevice")
    @Operation(summary = "扫码添加设备", description = "用户扫码之后填写相关信息实现设备自动添加", parameters = {@Parameter(name = "areaCode", description = "区域编码", required = true), @Parameter(name = "name", description = "设备名称", required = true), @Parameter(name = "resourcePackageId", description = "资源包ID", required = true), @Parameter(name = "macAddress", description = "MAC地址", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "参数错误")})
    public ResponseResult<String> addDevice(@Parameter(content = @Content(schema = @Schema(implementation = EquipmentChannelDTO.class))) @RequestBody EquipmentChannelDTO equipmentChannelDTO) {
        UserInfo user = SessionUserUtils.getUser();
        if (Strings.isNullOrEmpty(equipmentChannelDTO.getAreaCode())) {
            return ResponseResult.error("当前区域编码有误");
        }
        if (Strings.isNullOrEmpty(equipmentChannelDTO.getName())) {
            return ResponseResult.error("设备名称不能为空");
        }
        if (equipmentChannelDTO.getResourcePackageId() == null) {
            return ResponseResult.error("请选择需要绑定的资源包");
        }
        if(equipmentChannelDTO.getName().length()>50|| DataUtil.containSpecialCharacters(equipmentChannelDTO.getName())){
            return ResponseResult.error("设备名称错误");
        }

        // 绑定资源包前先判断该资源包是否属于用户
        ResourcePackageEntity resourcePackage = resourcePackageService.getById(equipmentChannelDTO.getResourcePackageId());
        if (resourcePackage == null || !Objects.equals(resourcePackage.getUserId(), user.getId())) {
            return ResponseResult.error("资源包不属于当前用户");
        }
        // 资源包若已逻辑删除（如订单撤单回收），禁止绑定/修改，避免设备绑到已失效资源包
        if (Integer.valueOf(1).equals(resourcePackage.getDeleteStatus())) {
            return ResponseResult.error("该资源包已失效，请重新选择");
        }

        // SSID长度校验：1到32个字节（支持emoji等多字节字符）
        String ssid = equipmentChannelDTO.getSsid();
        if (ssid != null && !ssid.isEmpty()) {
            byte[] ssidBytes = ssid.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (ssidBytes.length < 1 || ssidBytes.length > 32) {
                return ResponseResult.error("SSID长度必须在1到32个字节之间，当前长度：" + ssidBytes.length + "字节");
            }
        }

        // Password长度校验：8到64个字符
        String psword = equipmentChannelDTO.getPsword();
        if (psword != null && !psword.isEmpty()) {
            int passwordLength = psword.length();
            if (passwordLength < 8 || passwordLength > 64) {
                return ResponseResult.error("Password长度必须在8到64个字符之间，当前长度：" + passwordLength + "字符");
            }
        }

        // 获取NVR设备操作类型，默认为0（新的NVR设备）
        Integer nvrDeviceType = equipmentChannelDTO.getNvrDeviceType();
        if (nvrDeviceType == null) {
            nvrDeviceType = 0;
        }

        // 如果是NVR设备，需要根据nvrDeviceType进行校验
        String cameraType = equipmentChannelDTO.getCameraType();
        if (cameraType != null && ("nrv".equalsIgnoreCase(cameraType) || "NVR".equalsIgnoreCase(cameraType))) {
            if (nvrDeviceType == 1) {
                // nvrDeviceType = 1: 现有的NVR设备，需要校验设备是否存在
                if (Strings.isNullOrEmpty(equipmentChannelDTO.getDeviceId())) {
                    return ResponseResult.error("现有NVR设备需要提供设备ID");
                }
                EquipmentCameraEntity existingDevice = equipmentCameraService.findByDeviceId(equipmentChannelDTO.getDeviceId());
                if (existingDevice == null) {
                    return ResponseResult.error("设备不存在，无法为现有NVR设备新增通道");
                }
            } else if (nvrDeviceType == 0) {
                // nvrDeviceType = 0: 新的NVR设备，需要校验设备是否不存在
                if (!Strings.isNullOrEmpty(equipmentChannelDTO.getDeviceId())) {
                    EquipmentCameraEntity existingDevice = equipmentCameraService.findByDeviceId(equipmentChannelDTO.getDeviceId());
                    if (existingDevice != null) {
                        return ResponseResult.error("设备已存在，请使用现有NVR设备模式");
                    }
                }
            }
        }

        EquipmentCameraEntity entity = equipmentCameraService.getByMacAddress(equipmentChannelDTO.getMacAddress());
        // 首先判断当前MAC地址是否已经被绑定 若已经绑定则修改逻辑删除
        if (entity != null) {
            // 如果是现有NVR设备模式，需要校验传入的deviceId和通过MAC地址找到的设备ID是否一致
            if (nvrDeviceType == 1 && cameraType != null && ("nrv".equalsIgnoreCase(cameraType) || "NVR".equalsIgnoreCase(cameraType))) {
                if (!Strings.isNullOrEmpty(equipmentChannelDTO.getDeviceId()) &&
                    !equipmentChannelDTO.getDeviceId().equals(entity.getDeviceId())) {
                    return ResponseResult.error("传入的设备ID与MAC地址对应的设备ID不一致");
                }
            }

            entity.setDeleteStatus(false);
            entity.setUserId(user.getId());
            entity.setName(equipmentChannelDTO.getName());
            entity.setResourceId(equipmentChannelDTO.getResourcePackageId());
            equipmentCameraService.updateById(entity);

            //nrv设备多通道处理（仅当nvrDeviceType=1时执行）
            String deviceType = entity.getType();
            String checkType = (cameraType != null && !cameraType.trim().isEmpty()) ? cameraType : deviceType;
            boolean channelAdded = false;
            if (nvrDeviceType == 1 && checkType != null && ("nrv".equalsIgnoreCase(checkType) || "NVR".equalsIgnoreCase(checkType))) {
                String channelIds = equipmentChannelDTO.getChannelId();
                if (channelIds == null || channelIds.trim().isEmpty()) {
                    return ResponseResult.error("现有NVR设备需要提供通道ID");
                }
                int addedCount = equipmentCameraService.addChannelsToNrvDevice(
                        entity.getDeviceId(),
                        channelIds,
                        user.getId(),
                        equipmentChannelDTO.getResourcePackageId(),
                        equipmentChannelDTO.getName(),
                        equipmentChannelDTO.getAreaCode(),
                        equipmentChannelDTO.getAreaName(),
                        checkType,
                        entity.getIndustryCode(),
                        equipmentChannelDTO.getCreditCode(),
                        resourcePackage
                );
                if (addedCount > 0) {
                    channelAdded = true;
                    return ResponseResult.success("成功为设备新增 " + addedCount + " 个通道");
                } else {
                    return ResponseResult.error("未能成功添加通道，请检查通道ID是否正确或资源包是否充足");
                }
            }
            if (!channelAdded) {
                //修改资源包使用数量
                resourcePackageService.updateUsedCount(equipmentChannelDTO.getResourcePackageId(),1);
                return ResponseResult.success("新增成功");
            }
        } else {
            // 如果是现有NVR设备模式，但通过MAC地址找不到设备，返回错误
            // 因为扫码添加设备时，现有设备应该能通过MAC地址找到
            if (nvrDeviceType == 1 && cameraType != null && ("nrv".equalsIgnoreCase(cameraType) || "NVR".equalsIgnoreCase(cameraType))) {
                return ResponseResult.error("通过MAC地址找不到设备，无法为现有NVR设备新增通道");
            }

            if (Boolean.TRUE.equals(equipmentCameraService.isDeviceNameExisted(equipmentChannelDTO.getName(), user.getId(), null))) {
                return ResponseResult.error("设备名称已存在");
            }

            // 首先，根据填写信息生成国标编码
            String deviceId = equipmentCameraService.generateGbDeviceId(equipmentChannelDTO);

            // 然后，绑定资源包，算法资源包直接绑定等待布防即可，云存资源包需调用中台能力开启
            entity = new EquipmentCameraEntity();
            BeanUtils.copyProperties(equipmentChannelDTO, entity);
            entity.setResourceId(equipmentChannelDTO.getResourcePackageId());
            entity.setUserId(user.getId());
            entity.setLocalPort(equipmentCameraService.getNextLocalPort(user.getId()));
            entity.setDeviceId(deviceId);
            entity.setChannelId(deviceId);
            entity.setAccessMethod("scan");
            entity.setAreaName(equipmentChannelDTO.getAreaName());
            entity.setAreaCode(equipmentChannelDTO.getAreaCode());
            entity.setCreateTime(LocalDateTime.now());
            entity.setOnline(2);
            String previousPassword = equipmentCameraService.getPreviousActivationPassword(equipmentChannelDTO.getMacAddress());
            entity.setActivationPssword(Strings.isNullOrEmpty(previousPassword)
                    ? EnhancedPasswordGenerator.generatePassword(10) : previousPassword);
            entity.setSsid(equipmentChannelDTO.getSsid());
            entity.setPsword(equipmentChannelDTO.getPsword());
            entity.setNetworkType(equipmentChannelDTO.getNetworkType());
            //如果为美团资源包则添加绑定时间
            if(resourcePackage.getMeiTuan().equals(1)){
                entity.setBindTime(LocalDateTime.now());
                if(equipmentChannelDTO.getCreditCode()!=null){
                    entity.setCreditCode(equipmentChannelDTO.getCreditCode());
                }else {
                    return ResponseResult.error("绑定美团资源包需要填写统一社会信用代码");
                }
            }

            ResourcePackageTypeDTO resourcePackageType = resourcePackageService.getResourcePackageType(resourcePackage.getResourceTypeId());
            //云存是0天默认已开启，不需要调中台开云存了
            entity.setIsSyncCloud(resourcePackageType.getCloudRecordDays()==0?true:false);

            if (!equipmentCameraService.save(entity)) {
                return ResponseResult.error("新增失败");
            }
        }
        //修改资源包使用数量
        resourcePackageService.updateUsedCount(equipmentChannelDTO.getResourcePackageId(),1);
        //开启云存
        //这里开云存不会生效，因为中台还没上线
//        equipmentCameraService.setCloudRecord(entity);

        return ResponseResult.success("新增成功");
    }
    /**
     * 前端调用该接口直接生成国标编号并存储到数据库
     * 设备新增接口，直接存在应用测，直接绑定资源包
     * 定时任务去中台查询，看设备是否上线，若已经上线则更新设备状态
     */
    @PostMapping(value = "/addDeviceManual")
    @Operation(summary = "手动添加设备", description = "填写相关信息实现设备手动添加", parameters = {@Parameter(name = "areaCode", description = "区域编码", required = true), @Parameter(name = "name", description = "设备名称", required = true), @Parameter(name = "resourcePackageId", description = "资源包ID", required = true), @Parameter(name = "macAddress", description = "MAC地址", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "参数错误")})
    public ResponseResult<String> addDeviceManual(@RequestBody EquipmentChannelManualDTO equipmentChannelDTO) {
        if("NVR".equals(equipmentChannelDTO.getCameraType())&& Strings.isNullOrEmpty(equipmentChannelDTO.getChannelId())){
            return ResponseResult.error("设备通道编号不能为空");
        }
        UserInfo user = SessionUserUtils.getUser();
        if (Strings.isNullOrEmpty(equipmentChannelDTO.getAreaCode())) {
            return ResponseResult.error("当前区域编码有误");
        }
        if (Strings.isNullOrEmpty(equipmentChannelDTO.getName())) {
            return ResponseResult.error("设备名称不能为空");
        }
        if (equipmentChannelDTO.getResourcePackageId() == null) {
            return ResponseResult.error("请选择需要绑定的资源包");
        }
        if(equipmentChannelDTO.getName().length()>50|| DataUtil.containSpecialCharacters(equipmentChannelDTO.getName())){
            return ResponseResult.error("设备名称错误");
        }

        // 绑定资源包前先判断该资源包是否属于用户
        ResourcePackageEntity resourcePackage = resourcePackageService.getById(equipmentChannelDTO.getResourcePackageId());
        if (resourcePackage == null || !Objects.equals(resourcePackage.getUserId(), user.getId())) {
            return ResponseResult.error("资源包不属于当前用户");
        }
        // 资源包若已逻辑删除（如订单撤单回收），禁止绑定/修改，避免设备绑到已失效资源包
        if (Integer.valueOf(1).equals(resourcePackage.getDeleteStatus())) {
            return ResponseResult.error("该资源包已失效，请重新选择");
        }

        // 获取NVR设备操作类型，默认为0（新的NVR设备）
        Integer nvrDeviceType = equipmentChannelDTO.getNvrDeviceType();
        if (nvrDeviceType == null) {
            nvrDeviceType = 0;
        }

        // 如果是NVR设备，需要根据nvrDeviceType进行校验
        String cameraType = equipmentChannelDTO.getCameraType();
        if (cameraType != null && ("nrv".equalsIgnoreCase(cameraType) || "NVR".equalsIgnoreCase(cameraType))) {
            if (nvrDeviceType == 1) {
                // nvrDeviceType = 1: 现有的NVR设备，需要校验设备是否存在
                if (Strings.isNullOrEmpty(equipmentChannelDTO.getDeviceId())) {
                    return ResponseResult.error("现有NVR设备需要提供设备ID");
                }
                EquipmentCameraEntity existingDevice = equipmentCameraService.findByDeviceId(equipmentChannelDTO.getDeviceId());
                if (existingDevice == null) {
                    return ResponseResult.error("设备不存在，无法为现有NVR设备新增通道");
                }
            } else if (nvrDeviceType == 0) {
                // nvrDeviceType = 0: 新的NVR设备，需要校验设备是否不存在
                if (!Strings.isNullOrEmpty(equipmentChannelDTO.getDeviceId())) {
                    EquipmentCameraEntity existingDevice = equipmentCameraService.findByDeviceId(equipmentChannelDTO.getDeviceId());
                    if (existingDevice != null) {
                        return ResponseResult.error("设备已存在，请使用现有NVR设备模式（nvrDeviceType=1）");
                    }
                }
            }
        }

        //nrv多通道
        List<String> channelId = new ArrayList<>();
        String channelIds = equipmentChannelDTO.getChannelId();
        if (channelIds != null && !channelIds.trim().isEmpty()) {
            // 使用 Java 8 Stream API 处理并过滤空字符串
            channelId = Arrays.stream(channelIds.split(","))
                    .map(String::trim)
                    .filter(id -> !id.isEmpty())
                    .collect(Collectors.toList());
        }


        //
        EquipmentCameraEntity entity = equipmentCameraService.findByDeviceId(equipmentChannelDTO.getDeviceId());
        if (entity != null) {
            entity.setDeleteStatus(false);
            entity.setResourceId(equipmentChannelDTO.getResourcePackageId());
            equipmentCameraService.updateById(entity);

            //nrv设备多通道处理（仅当nvrDeviceType=1时执行）
            String deviceType = entity.getType();
            String checkType = (cameraType != null && !cameraType.trim().isEmpty()) ? cameraType : deviceType;
            if (nvrDeviceType == 1 && checkType != null && ("nrv".equalsIgnoreCase(checkType) || "NVR".equalsIgnoreCase(checkType))) {
                if (channelId == null || channelId.isEmpty()) {
                    return ResponseResult.error("现有NVR设备需要提供通道ID");
                }
                String channelIdsStr = String.join(",", channelId);
                int addedCount = equipmentCameraService.addChannelsToNrvDevice(
                        equipmentChannelDTO.getDeviceId(),
                        channelIdsStr,
                        user.getId(),
                        equipmentChannelDTO.getResourcePackageId(),
                        equipmentChannelDTO.getName(),
                        equipmentChannelDTO.getAreaCode(),
                        equipmentChannelDTO.getAreaName(),
                        checkType,
                        equipmentChannelDTO.getHyCode(),
                        equipmentChannelDTO.getCreditCode(),
                        resourcePackage
                );
                if (addedCount > 0) {
                    return ResponseResult.success("成功为设备新增 " + addedCount + " 个通道");
                } else {
                    return ResponseResult.error("未能成功添加通道，请检查通道ID是否正确或资源包是否充足");
                }
            }
        } else {
            // 如果是现有NVR设备模式，但设备不存在，返回错误
            if (nvrDeviceType == 1 && cameraType != null && ("nrv".equalsIgnoreCase(cameraType) || "NVR".equalsIgnoreCase(cameraType))) {
                return ResponseResult.error("设备不存在，无法为现有NVR设备新增通道");
            }
            if(channelId!=null && channelId.size()>0){
                //判断是否足够资源包
                ResourcePackageEntity resourcePackageEntity = resourcePackageService.getById(equipmentChannelDTO.getResourcePackageId());
                if(resourcePackageEntity.getTotalCount() - resourcePackageEntity.getUsedCount() < channelId.size()){
                    return ResponseResult.error("资源包剩余数量不够");
                }
                String name = equipmentChannelDTO.getName();
                for (int i = 0; i < channelId.size(); i++){
                    if(i>0){
                        equipmentChannelDTO.setName(name + i);
                    }
                    if (Boolean.TRUE.equals(equipmentCameraService.isDeviceNameExisted(equipmentChannelDTO.getName(), user.getId(), null))) {
                        return ResponseResult.error("设备名称已存在");
                    }
                    EquipmentChannelDTO channelDTO = new EquipmentChannelDTO();
                    channelDTO.setAreaCode(equipmentChannelDTO.getAreaCode());
                    String deviceId = equipmentChannelDTO.getDeviceId();
                    //nvr设备要多个
                    // 然后，绑定资源包，算法资源包直接绑定等待布防即可，云存资源包需调用中台能力开启
                    entity = new EquipmentCameraEntity();
                    BeanUtils.copyProperties(equipmentChannelDTO, entity);
                    entity.setResourceId(equipmentChannelDTO.getResourcePackageId());
                    entity.setUserId(user.getId());
                    entity.setDeviceId(deviceId);
                    entity.setChannelId(channelId.get(i));
                    entity.setChannelSort(i);
                    entity.setCreateTime(LocalDateTime.now());
                    entity.setOnline(2);
                    entity.setLocalPort(equipmentCameraService.getNextLocalPort(user.getId()));
                    entity.setAccessMethod("hand");
                    entity.setAreaCode(equipmentChannelDTO.getAreaCode());
                    entity.setAreaName(equipmentChannelDTO.getAreaName());
                    entity.setType(equipmentChannelDTO.getCameraType());
                    entity.setIndustryCode(equipmentChannelDTO.getHyCode());
                    ResourcePackageTypeDTO resourcePackageType = resourcePackageService.getResourcePackageType(resourcePackage.getResourceTypeId());
                    //云存是0天默认已开启，不需要调中台开云存了
                    entity.setIsSyncCloud(resourcePackageType.getCloudRecordDays()==0?true:false);
                    //如果为美团资源包则添加绑定时间
                    if(resourcePackage.getMeiTuan().equals(1)){
                        entity.setBindTime(LocalDateTime.now());
                        if(equipmentChannelDTO.getCreditCode()!=null){
                            entity.setCreditCode(equipmentChannelDTO.getCreditCode());
                        }else {
                            return ResponseResult.error("绑定美团资源包需要填写统一社会信用代码");
                        }
                    }
                    if (!equipmentCameraService.save(entity)) {
                        return ResponseResult.error("新增失败");
                    }
                    //修改资源包使用数量
                    resourcePackageService.updateUsedCount(equipmentChannelDTO.getResourcePackageId(),1);
                    //开启云存
//                    equipmentCameraService.setCloudRecord(entity);
                }
            }else {
            if (Boolean.TRUE.equals(equipmentCameraService.isDeviceNameExisted(equipmentChannelDTO.getName(), user.getId(), null))) {
                return ResponseResult.error("设备名称已存在");
            }
            EquipmentChannelDTO channelDTO = new EquipmentChannelDTO();
            channelDTO.setAreaCode(equipmentChannelDTO.getAreaCode());
            String deviceId = equipmentChannelDTO.getDeviceId();
            //nvr设备要多个
            // 然后，绑定资源包，算法资源包直接绑定等待布防即可，云存资源包需调用中台能力开启
            entity = new EquipmentCameraEntity();
            BeanUtils.copyProperties(equipmentChannelDTO, entity);
            entity.setResourceId(equipmentChannelDTO.getResourcePackageId());
            entity.setUserId(user.getId());
            entity.setDeviceId(deviceId);
            entity.setChannelId(deviceId);
            entity.setCreateTime(LocalDateTime.now());
            entity.setOnline(2);
            entity.setAccessMethod("hand");
            entity.setLocalPort(equipmentCameraService.getNextLocalPort(user.getId()));
            entity.setAreaCode(equipmentChannelDTO.getAreaCode());
            entity.setAreaName(equipmentChannelDTO.getAreaName());
            entity.setType(equipmentChannelDTO.getCameraType());
            entity.setIndustryCode(equipmentChannelDTO.getHyCode());
            ResourcePackageTypeDTO resourcePackageType = resourcePackageService.getResourcePackageType(resourcePackage.getResourceTypeId());
            //云存是0天默认已开启，不需要调中台开云存了
            entity.setIsSyncCloud(resourcePackageType.getCloudRecordDays()==0?true:false);
            if (!equipmentCameraService.save(entity)) {
                return ResponseResult.error("新增失败");
            }
            //修改资源包使用数量
            resourcePackageService.updateUsedCount(equipmentChannelDTO.getResourcePackageId(),1);
            //开启云存
//            equipmentCameraService.setCloudRecord(entity);
            }
        }


        return ResponseResult.success("新增成功");
    }

    @PostMapping(value = "/updateDevice")
    public ResponseResult<String> updateDevice(@RequestBody EquipmentChannelManualDTO equipmentChannelDTO) {
        if("NVR".equals(equipmentChannelDTO.getCameraType())&& Strings.isNullOrEmpty(equipmentChannelDTO.getChannelId())){
            return ResponseResult.error("设备通道编号不能为空");
        }
        UserInfo user = SessionUserUtils.getUser();
        if (Strings.isNullOrEmpty(equipmentChannelDTO.getAreaCode())) {
            return ResponseResult.error("当前区域编码有误");
        }
        if (Strings.isNullOrEmpty(equipmentChannelDTO.getName())) {
            return ResponseResult.error("设备名称不能为空");
        }
        if (equipmentChannelDTO.getResourcePackageId() == null) {
            return ResponseResult.error("请选择需要绑定的资源包");
        }
        if(equipmentChannelDTO.getName().length()>50|| DataUtil.containSpecialCharacters(equipmentChannelDTO.getName())){
            return ResponseResult.error("设备名称错误");
        }

        // 绑定资源包前先判断该资源包是否属于用户
        ResourcePackageEntity resourcePackage = resourcePackageService.getById(equipmentChannelDTO.getResourcePackageId());
        if (resourcePackage == null || !Objects.equals(resourcePackage.getUserId(), user.getId())) {
            return ResponseResult.error("资源包不属于当前用户");
        }
        // 资源包若已逻辑删除（如订单撤单回收），禁止绑定/修改，避免设备绑到已失效资源包
        if (Integer.valueOf(1).equals(resourcePackage.getDeleteStatus())) {
            return ResponseResult.error("该资源包已失效，请重新选择");
        }
        //以原来的
        EquipmentCameraEntity entity = equipmentCameraService.findByChannlId(equipmentChannelDTO.getChannelId());
        EquipmentCameraEntity newEntity =  new EquipmentCameraEntity();
        BeanUtils.copyProperties(equipmentChannelDTO, newEntity);
        newEntity.setResourceId(equipmentChannelDTO.getResourcePackageId());
        //如果为美团资源包则添加绑定时间
        if(resourcePackage.getMeiTuan().equals(1)){
            newEntity.setBindTime(LocalDateTime.now());
            if(equipmentChannelDTO.getCreditCode()!=null){
                newEntity.setCreditCode(equipmentChannelDTO.getCreditCode());
            }else {
                return ResponseResult.error("绑定美团资源包需要填写统一社会信用代码");
            }
        }
//        if (Boolean.TRUE.equals(equipmentCameraService.isDeviceNameExisted(equipmentChannelDTO.getName(), user.getId(), Long.valueOf(equipmentChannelDTO.getId())))) {
//            return ResponseResult.error("设备名称已存在");
//        }
        ResourcePackageEntity oldResourcePackage = resourcePackageService.getById(entity.getResourceId());
        if(oldResourcePackage.getMeiTuan().equals(1)
                && entity.getBindTime()!=null
                && Duration.between(entity.getBindTime(), LocalDateTime.now()).toHours()>= 120
                && entity.getResourceId().equals(newEntity.getResourceId())
        ){
            return ResponseResult.error("绑定美团资源包5天后，禁止修改资源包");
        }
        if(!entity.getResourceId().equals(equipmentChannelDTO.getResourcePackageId())){
            if(resourcePackage.getTotalCount() > resourcePackage.getUsedCount() ){
                resourcePackageService.updateUsedCount(equipmentChannelDTO.getResourcePackageId(),1);
            }else {
                return ResponseResult.error("更改后资源包用户量不足");
            }
            if(oldResourcePackage.getUsedCount()>0){
                resourcePackageService.updateUsedCount(entity.getResourceId(),-1);
            }
            //todo 修改云存
            List<EquipmentCameraEntity> entities =new ArrayList<>();
            entities.add(newEntity);
            try {
                videoPlatformComponent.removeCloudSave(entities);
                equipmentCameraService.setCloudRecord(newEntity);
            } catch (IOException e) {
                log.info(e.getMessage());
            }
            //todo 修改算法
            resourcePackageService.removeAi(entities);
            equipmentCameraService.updateById(newEntity);
            return ResponseResult.success("更新成功,变更资源包后ai算法已清空");
        }
        equipmentCameraService.updateById(newEntity);

        return ResponseResult.success("更新成功");
        //参数校验
    }
    @GetMapping(value = "/detail")
    public ResponseResult<EquipmentCameraEntity> updateDevice(@Parameter(name = "resourceId", description = "资源包id",required = true) Long resourceId,
                                               @Parameter(name = "equipmentId", description = "设备主键ID", required = true) Long equipmentId) {

        EquipmentCameraEntity equipmentCameraEntity = equipmentCameraService.findByResourceIdEquipmentId(resourceId,equipmentId);
        return ResponseResult.success(equipmentCameraEntity);
    }

    @PostMapping("/generateDeviceId")
    @Operation(summary = "生成国标ID")
    public ResponseResult<String> createCode(@RequestBody GenerateCodeDTO generateCodeDTO) {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(generateCodeDTO.getAreaCode());
        stringBuilder.append(generateCodeDTO.getSourceCode());
        stringBuilder.append(generateCodeDTO.getHyCode());
        stringBuilder.append(generateCodeDTO.getTypeCode());
        //获取当前区域下的对应类型的设备数量
        int count = equipmentCameraService.getDeviceCountByAreaCode(stringBuilder.toString());
        stringBuilder.append(generateCodeDTO.getInterCode());
        int repeatOffset = 1;
        String deviceId;
        do {
            //后六位
            String end = EscapeUtil.padNumberWithZeros(count + repeatOffset, 6);
            deviceId = stringBuilder + end;
            repeatOffset++;
        } while (equipmentCameraService.findByDeviceId(deviceId) != null);
        return ResponseResult.success(deviceId);
    }
    /**
     * 批量自动生成国标ID接口
     */

    @GetMapping("/generateChannelId")
    @Operation(summary = "生成道ID")
    public ResponseResult<List<String>> createCodeBatch(@RequestParam("deviceId") String deviceId,
                                               @RequestParam("channelCount") Integer channelCount) {
        if (deviceId == null || deviceId.length() != ID_LENGTH) {
            return ResponseResult.error("设备id不规范");
        }

        String channelId = deviceId.substring(0, 14).replaceFirst("118", "132") + deviceId.substring(17, 20);

        // 生成的通道id集合
        List<String> channelList = new ArrayList<>();

        //获取最新的通道的编号
        int channelNum = equipmentCameraService.getLastChannelNum(deviceId);
        // 当有重复通道时产生的偏移量
        int repeatOffset = 1;
        for (int i = 0; i < channelCount; i++) {
            String channelCountCode;
            do {
                // 生成后三位
                channelCountCode = EscapeUtil.padNumberWithZeros(channelNum + repeatOffset, 3);
                repeatOffset++;
            } while (equipmentCameraService.isChannelIdExisted(channelId + channelCountCode));
            channelList.add(channelId + channelCountCode);
        }
        return ResponseResult.success(channelList);
    }



    /**
     * 设备删除
     *
     * @param videoId 需要删除的通道主键ID
     */

    @GetMapping(value = "/deleteDevice")
    @Operation(summary = "设备删除", description = "用户点击删除设备并解绑相关资源包", parameters = {@Parameter(name = "videoId", description = "设备主键ID", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "删除失败")})
    public ResponseResult<String> deleteDevice(@Parameter(name = "videoId", description = "设备主键ID", required = true) Long videoId) {
        //越权判断 判断是否为当前用户的设备
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(videoId);

        //删除定时任务
        aiDeviceConfigService.delete(equipmentCamera);

        // 解绑资源包
        try {
            cbssOrderInfoService.unbindEquipment(Collections.singletonList(equipmentCamera),false);
        } catch (Exception e) {
        log.error("解绑资源包失败equipmentCameraId={}", equipmentCamera.getId(), e);
    }

        //云存是0天默认已开启，不需要调中台开云存了
        LambdaUpdateWrapper<EquipmentCameraEntity> unbindResWrapper = new LambdaUpdateWrapper<>();
        //统一关闭云存防止，重复绑定导致云存不一致
//        if(resourcePackageType.getCloudRecordDays()>0){
            unbindResWrapper.set(EquipmentCameraEntity::getIsSyncCloud,false);
//        }


        //删除设备
        unbindResWrapper.set(EquipmentCameraEntity::getResourceId, null)
                .set(EquipmentCameraEntity::getDeleteStatus,true)
                .set(EquipmentCameraEntity::getUserId,null)
                .eq(EquipmentCameraEntity::getId, videoId);
        equipmentCameraService.update(unbindResWrapper);
        // 删除后设备不应再取到国标信息或激活密码，清除缓存
        gb28181InfoCacheComponent.evict(equipmentCamera.getMacAddress());
        activationDeviceCacheComponent.evict(equipmentCamera.getMacAddress());
        return ResponseResult.success("删除成功");
    }


    /**
     * 同一设备重复扫码校验
     *
     * @param macAddress MAC地址
     */
    @GetMapping(value = "/macAddressCheck")
    @Operation(summary = "重复扫码校验", description = "用户扫码之后根据mac地址校验该设备是否已经被绑定", parameters = {@Parameter(name = "macAddress", description = "设备MAC地址", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = EquipmentCameraInfoVO.class))), @ApiResponse(responseCode = "500", description = "该设备已注册")})
    public ResponseResult<EquipmentCameraInfoVO> macAddressCheck(@Parameter(name = "macAddress", description = "设备MAC地址", required = true) String macAddress) {
        UserInfo user = SessionUserUtils.getUser();
        EquipmentCameraEntity equipmentCameraEntity = equipmentCameraService.getByMacAddress(macAddress);
        if (equipmentCameraEntity != null) {
            if (user.getId().equals(equipmentCameraEntity.getUserId())) {
                // 情况1：如果是当前用户，再次扫码未删除的设备，直接提示该设备已经绑定
                if (Boolean.FALSE.equals(equipmentCameraEntity.getDeleteStatus())) {
                    return ResponseResult.error("该设备已注册");
                }
                // 情况2：当前用户，再次扫码已删除的设备，回显，重新上线
                EquipmentCameraInfoVO equipmentCameraInfoVO = equipmentCameraService.getDeviceInfoByMacAddress(macAddress);
                equipmentCameraInfoVO.setAreaCode(equipmentCameraInfoVO.getDeviceId().substring(0, 6));
                String area = equipmentCameraService.getAreaByCode(equipmentCameraInfoVO.getAreaCode());
                equipmentCameraInfoVO.setAreaName(area);
                return ResponseResult.success(equipmentCameraInfoVO);
            }else {
                // 情况3：不同用户，扫码已经绑定过的设备，无论是否被删除，都提示该设备已经绑定(改为再次绑定)
                if(equipmentCameraEntity.getDeleteStatus()){
                    ResponseResult.successWithoutData();
                }else {
                    return ResponseResult.error("该设备已注册");
                }
            }
        }
        // 情况4：mac地址不存在，即首次注册
        return ResponseResult.successWithoutData();
    }
    /**
     * 描述：用户在设备页可以修改设备的名称
     */
    @GetMapping(value = "/updateReminder")
    @Operation(summary = "修改设备推送提醒", description = "修改设备推送提醒", parameters = {@Parameter(name = "videoId", description = "设备主键ID", required = true), @Parameter(name = "name", description = "设备名称", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "修改失败")})
    public ResponseResult<String> updateReminder(@Parameter(name = "videoId", description = "设备主键ID", required = true) Long videoId, @Parameter(name = "reminder", description = "推送提醒状态", required = true) Boolean reminder) {
// 越权检测 判断该设备是否是该用户的
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(videoId);
        equipmentCamera.setReminder(reminder);
        if (equipmentCameraService.saveOrUpdate(equipmentCamera)) {
            return ResponseResult.success("修改成功");
        }
        return ResponseResult.error("修改失败");
    }

    /**
     * 描述：用户在设备页可以修改设备的名称
     */
    @GetMapping(value = "/updateDeviceName")
    @Operation(summary = "修改设备名称", description = "修改设备名称", parameters = {@Parameter(name = "videoId", description = "设备主键ID", required = true), @Parameter(name = "name", description = "设备名称", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = String.class))), @ApiResponse(responseCode = "500", description = "修改失败")})
    public ResponseResult<String> setDeviceName(@Parameter(name = "videoId", description = "设备主键ID", required = true) Long videoId, @Parameter(name = "name", description = "设备名称", required = true) String name) {
        // 越权检测 判断该设备是否是该用户的
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.checkCameraPermission(videoId);

        if (Strings.isNullOrEmpty(name)) {
            return ResponseResult.error("设备名称不能为空");
        }

        if(name.length()>50|| DataUtil.containSpecialCharacters(name)){
            return ResponseResult.error("设备名称错误");
        }


        // 确保名称唯一
        UserInfo user = SessionUserUtils.getUser();
        if (Boolean.TRUE.equals(equipmentCameraService.isDeviceNameExisted(name, user.getId(), videoId))) {
            return ResponseResult.error("设备名称已存在");
        }

        equipmentCamera.setName(name);
        if (equipmentCameraService.saveOrUpdate(equipmentCamera)) {
            return ResponseResult.success("修改成功");
        }
        return ResponseResult.error("修改失败");
    }
    /**
     * 描述：用户在设备页可以修改设备的名称
     */
    @GetMapping(value = "/updateWifi")
    @Operation(summary = "修改设备wifi密码", description = "修改设备wifi密码，支持emoji表情")
    public ResponseResult<String> updateWifi(@Parameter(name = "videoId", description = "设备主键ID", required = true) Long videoId,
                                             @Parameter(name = "ssid", description = "WiFi名称(SSID)，支持emoji表情，长度1-32字节", required = true) String ssid,
                                             @Parameter(name = "psword", description = "WiFi密码，长度8-64字符", required = false) String psword) {
        // SSID长度校验：1到32个字节（支持emoji等多字节字符）
        if (ssid == null || ssid.isEmpty()) {
            return ResponseResult.error("SSID不能为空");
        }
        byte[] ssidBytes = ssid.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (ssidBytes.length < 1 || ssidBytes.length > 32) {
            return ResponseResult.error("SSID长度必须在1到32个字节之间，当前长度：" + ssidBytes.length + "字节");
        }

        // Password长度校验：8到64个字符
        if (psword != null && !psword.isEmpty()) {
            int passwordLength = psword.length();
            if (passwordLength < 8 || passwordLength > 64) {
                return ResponseResult.error("Password长度必须在8到64个字符之间，当前长度：" + passwordLength + "字符");
            }
        }

        EquipmentCameraEntity entity = new EquipmentCameraEntity();
        entity.setId(videoId);
        entity.setSsid(ssid);
        entity.setPsword(psword);
        equipmentCameraService.updateById(entity);
        return ResponseResult.success("修改成功");
    }

    /**
     * 描述：根据主键ID获取设备详情信息
     *
     * @param videoId 设备主键ID
     * @return 设备详情信息
     */
    @GetMapping(value = "/getDeviceInfo")
    @Operation(summary = "获取设备信息", description = "获取设备详情信息", parameters = {@Parameter(name = "videoId", description = "设备主键ID", required = true)}, responses = {@ApiResponse(responseCode = "200", description = "success", content = @Content(schema = @Schema(implementation = EquipmentCameraInfoVO.class))), @ApiResponse(responseCode = "500", description = "获取失败")})
    public ResponseResult<EquipmentCameraInfoVO> getDeviceInfo(@Parameter(name = "videoId", description = "设备主键ID", required = true) Long videoId) {
        UserInfo user = SessionUserUtils.getUser();
        boolean isAdminOrCityAccount = SessionUserUtils.isAdmin()
                || (user.getIsCityAccount() != null && user.getIsCityAccount() == 1);
        if (!isAdminOrCityAccount) {
            equipmentCameraService.checkCameraPermission(videoId);
        }
        EquipmentCameraInfoVO equipmentCameraInfoVO = equipmentCameraService.getDeviceInfo(videoId);
        //取消美团过期不能取消推送的逻辑
        equipmentCameraInfoVO.setIsOverTime(false);
        return ResponseResult.success(equipmentCameraInfoVO);
    }

    @GetMapping("/getAlgorithmList")
    @Operation(summary = "获取某设备下的所有算法")
    public ResponseResult<List<AlgorithmSceneConfigurationVO>> getAlgorithmList(@Parameter(description = "设备id") @RequestParam("equipmentId") Long equipmentId) {
        //权限校验：管理员与地市管理员放行，企业用户校验设备归属
        UserInfo user = SessionUserUtils.getUser();
        boolean isAdminOrCityAccount = SessionUserUtils.isAdmin()
                || (user != null && user.getIsCityAccount() != null && user.getIsCityAccount() == 1);
        if (!isAdminOrCityAccount) {
            equipmentCameraService.checkCameraPermission(equipmentId);
        }
        return ResponseResult.success(resourcePackageService.listEquipmentAlgorithmSceneConfiguration(equipmentId));
    }

    @GetMapping("/getSelectableAlgorithmList")
    /**
     * 获取某设备当前“可选择”的算法列表。
     * 可选算法集合由当前账号下仍有剩余额度的算法场景共同决定，返回结构与 /getAlgorithmList 一致，
     * 便于前端在新增/编辑算法配置时直接复用展示逻辑。
     */
    @Operation(summary = "获取某设备可选择的算法列表",
            description = "返回结构与 /getAlgorithmList 一致，可选算法由当前账号下存在剩余额度的场景共同决定")
    public ResponseResult<List<AlgorithmSceneConfigurationVO>> getSelectableAlgorithmList(
            @Parameter(description = "设备id") @RequestParam("equipmentId") Long equipmentId) {
        // 权限校验：设备必须属于当前用户
        equipmentCameraService.checkCameraPermission(equipmentId);
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(resourcePackageService.listSelectableAlgorithms(equipmentId, user.getId()));
    }

    @GetMapping("/getResourceAlgorithmList")
    @Operation(summary = "获取某资源包在某设备下可用的算法列表",
            description = "在资源包详情页使用：返回当前AI资源包允许的算法，并标记该设备是否已配置")
    public ResponseResult<List<AlgorithmSceneConfigurationVO>> getResourceAlgorithmList(
            @Parameter(description = "设备id") @RequestParam("equipmentId") Long equipmentId,
            @Parameter(description = "资源包id") @RequestParam("resourceId") Long resourceId) {
        // 权限校验：设备必须属于当前用户
        equipmentCameraService.checkCameraPermission(equipmentId);
        return ResponseResult.success(resourcePackageService.listResourceEquipmentAlgorithm(resourceId, equipmentId));
    }

    @GetMapping("/generateSign")
    public Map<String, String> generateSign(@RequestParam("appKey") String appKey,
                                            @RequestParam("appSecret") String appSecret,
                                            @RequestParam("appId") String appId) {
        Map<String, String> re = new HashMap<>();
        String time = String.valueOf(System.currentTimeMillis());
        re.put("sign", HmacUtil.encrypt(appId + time + appSecret, appKey));
        re.put("timestamp", time);
        return re;
    }

    /**
     * 描述：根据主键ID获取设备详情信息
     *
     * @return 设备详情信息
     */
    @GetMapping(value = "/resourceSync")
        public ResponseResult<String> resourceSync() {
//        //越权判断 判断是否为当前用户的设备
//        equipmentCameraService.checkCameraPermission(videoId);
        videoPlatformAsyncTask.resourceSync();
        return ResponseResult.success("成功");
    }

    /**
     * 美团绑定设备
     *
     * @return 绑定结果
     */
    @PostMapping(value = "/sync/bind")
    public ResponseResult<String> syncBind(@RequestBody BodyStr bodyStr,
                                           @RequestParam String resourceId) throws Exception {

        EquipmentCameraEntity equipmentCamera = equipmentCameraService.findByDeviceIdChannlId(bodyStr.deviceCode,bodyStr.channelNo);
        if(equipmentCamera == null || equipmentCamera.getResourceId()==null){
            return ResponseResult.error("此设备无有效资源包，不支持该功能");
        }
        Response response = equipmentCameraService.syncBind(bodyStr);
        if (response.code() == 200) {
            String jsonBody = response.body().string(); // 读取响应体
            ObjectMapper mapper = new ObjectMapper();
            // 解析为强类型对象
            MeiTuanApiResponse result = mapper.readValue(jsonBody, MeiTuanApiResponse.class);
            // 业务逻辑处理
            if (result.getCode() == 0) { // 成功
                LambdaUpdateWrapper<EquipmentCameraEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.set(EquipmentCameraEntity::getIsMeituan,true)
                        .set(EquipmentCameraEntity::getCreditCode,bodyStr.sociallyUniformNum)
                        .set(EquipmentCameraEntity::getDeviceDesc,bodyStr.deviceDesc)
                        .eq(EquipmentCameraEntity::getDeviceId,bodyStr.deviceCode)
                        .eq(EquipmentCameraEntity::getChannelId,bodyStr.channelNo)
                        .eq(EquipmentCameraEntity::getDeleteStatus,0);
                equipmentCameraService.update(lambdaUpdateWrapper);
                response.close();

                if (StringUtils.isNotBlank(resourceId)) {
                    Long resourceIdLong = Long.valueOf(resourceId);
                    ResourcePackageEntity resourcePackage = resourcePackageService.getById(resourceIdLong);
                    if (resourcePackage != null && resourcePackage.getResourceType() != null && resourcePackage.getResourceType() == 3) {
                        Integer totalCount = resourcePackage.getTotalCount();
                        Integer usedCount = resourcePackage.getUsedCount() == null ? 0 : resourcePackage.getUsedCount();
                        if (totalCount != null && usedCount + 1 > totalCount) {
                            return ResponseResult.error("平台推送资源包剩余额度不足");
                        }
                        deviceResourceService.bindPush(resourceIdLong, Collections.singletonList(equipmentCamera.getId()), PushTypeEnum.MEITUAN.getCode());
                        resourcePackageMapper.updateUsedCountById(resourceIdLong, 1);
                    }
                }

                return ResponseResult.success(result.getData());
            } else { // 业务失败
                response.close();
                if(result.getData()!=null){
                    return ResponseResult.error(result.getData());
                }else {
                    return ResponseResult.error(result.getMsg());
                }
            }
        } else {
            return ResponseResult.success("绑定失败");
        }
    }

    /**
     * 美团解除绑定设备
     *
     * @return 解除绑定结果
     */
    @PostMapping(value = "/sync/unbind")
    public ResponseResult<String> syncUnbind(@RequestBody BodyStr bodyStr,
                                            @RequestParam String resourceId,
                                            @RequestParam(required = false) Boolean isExpired) throws Exception {
        EquipmentCameraEntity camera = equipmentCameraService.findByDeviceIdChannlId(bodyStr.deviceCode, bodyStr.channelNo);
        if (camera == null) {
            throw new ServiceException("设备不存在或已删除");
        }
//        resourcePackageService.checkDeviceBindingPermission(Long.valueOf(resourceId), camera.getId(), SessionUserUtils.getUser().getId());
        return equipmentCameraService.unbindMeituanDevice(bodyStr, resourceId, isExpired);
    }


    /**
     * 视频播放接口
     * 入参为 deviceId channelId 掉中台的视频播放接口
     * logical = logical.OR 满足任一条件整个表达式为true
     */
    @Operation(summary = "视频播放", description = "根据设备ID播放视频", parameters = {@Parameter(name = "id", description = "设备主键ID")}, responses = @ApiResponse(responseCode = "200", description = "成功播放视频", content = @Content(schema = @Schema(title = "视频流", description = "视频流"))))
    @PostMapping(value = "/api/play")
    public ResponseResult<Map<String, Object>> apiStart(@RequestBody EncryptedDataRequest request) {
//        Map<String, Object> result1= new HashMap<>();
//        result1.put("sPlayAddress","https://spy_node7.5gweilaixilie.cn:1444/rtp/43312205991187000055_43312205991327055001/hls.m3u8");
//        return ResponseResult.successMeiTuan(result1);
        String deviceCode;
        String protocol;
        String channelNo;
        try {
            MeiTuanSecretVO meiTuanSecretVO = userMapper.getMeituanSecret("8");
            // 1. RSA公钥解密
            String decryptedJson = MeiTuanRSAUtil.RSADecByPublicKey(request.getData(), meiTuanSecretVO.getAppKey());
            // 2. 解析JSON到Map
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> dataMap = mapper.readValue(decryptedJson, Map.class);
            deviceCode = (String) dataMap.get("deviceCode");
            protocol = (String) dataMap.get("protocol");
            channelNo = (String) dataMap.get("channelNo");
            if (deviceCode == null || deviceCode.isEmpty() ||
                    channelNo == null || channelNo.isEmpty() ||
                    protocol == null || protocol.isEmpty()) {
                return ResponseResult.errorNoAlert("点播失败");
            }
        } catch (Exception e) {
            return ResponseResult.errorNoAlert("点播失败");
        }
//                        return JSON.parseObject(forwardResponse.body().string(), ResponseResult.class);
        EquipmentCameraEntity existDevice = equipmentCameraService.findByDeviceIdChannlId(deviceCode, channelNo);
        if (existDevice == null || existDevice.getPlatformId().equals(3)) {
            try {
                OkHttpClient client = new OkHttpClient.Builder()
                        .connectTimeout(20, TimeUnit.SECONDS)
                        .readTimeout(20, TimeUnit.SECONDS)
                        .writeTimeout(20, TimeUnit.SECONDS)
                        .build();
                ObjectMapper forwardMapper = new ObjectMapper();
                String jsonBody = forwardMapper.writeValueAsString(request);
                MediaType mediaType = MediaType.parse("application/json; charset=utf-8");
                okhttp3.RequestBody requestBody = okhttp3.RequestBody.create(mediaType, jsonBody);
                Request forwardRequest = new Request.Builder()
                        .url("https://mclz.5gweilaixilie.cn/prod-api/openApi/api/play")
                        .post(requestBody)
                        .build();
                try (okhttp3.Response forwardResponse = client.newCall(forwardRequest).execute()) {
                    if (forwardResponse.body() != null) {
                        ResponseResult responseResult= JSON.parseObject(forwardResponse.body().string(), ResponseResult.class);
                        responseResult.setCode(0);
                        responseResult.setMessage("success");
                        responseResult.setTimestamp(System.currentTimeMillis());
                        return responseResult;
                    }
                }
            } catch (Exception e) {
                log.info("转发点播请求失败: {}", e.getMessage());
            }
            return ResponseResult.errorNoAlert("点播失败");
        }
        try {
            //通过视频中台播放
            Response response = videoPlatformComponent.play(deviceCode, channelNo);
            if (response.body() != null) {
                ResponseResult<Map<String, Object>> map = JSON.parseObject(response.body().string(), ResponseResult.class);
                response.close();
                if (map.getData() != null) {
                    Map<String, Object> result = new HashMap<>();
                    if(protocol.equals("flv")){
                        result.put("sPlayAddress",map.getData().get("https_flv"));
                    }else if (protocol.equals("hls")){
                        result.put("sPlayAddress",map.getData().get("https_hls"));
                    }
                    return ResponseResult.successMeiTuan(result);
                }
            }
        } catch (Exception  e) {
            log.info("点播失败IOException" + e.getMessage());
        }
        return ResponseResult.errorNoAlert("点播失败");
    }

    @GetMapping("/getRecord/{deviceId}/{channelId}")
    @Operation(summary = "获取本地录像")
    public ResponseResult<Object> getRecord(@PathVariable String deviceId,
                                            @PathVariable String channelId,
                                            @RequestParam("startTime") String startTime,
                                            @RequestParam("endTime") String endTime) {
        //获取本地录像
        try {
            Response response = videoPlatformComponent.getRecords(deviceId, channelId, startTime, endTime);
            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string());
                response.close();
                if (map.containsKey("data")) {
                    return ResponseResult.success(map.get("data"));
                }
            } else {
                log.info("response.body为空--获取录像");
            }

        } catch (IOException e) {
            log.info("本地回放出错IOException：" + e.getMessage());
        }
        return ResponseResult.success("暂无回放文件");
    }

    /**
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return
     */
    @ApiOperation("播放录像回放视频")
    @GetMapping(value = "/playback/{deviceId}/{channelId}")
    public ResponseResult<Object> playback(@PathVariable String deviceId, @PathVariable String channelId, @RequestParam String startTime, @RequestParam String endTime) {
        try {
            //从视频中台拿到回放文件的视频流
            Response response = videoPlatformComponent.playback(deviceId, channelId, startTime, endTime);

            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                response.close();
                if (map.containsKey("data")) {
                    return ResponseResult.success(map.get("data"));
                }
            } else {
                log.info("response.body为空--回放");
            }

        } catch (IOException e) {
            log.info("回放失败IOException：" + e.getMessage());
        }
        return ResponseResult.error("回放失败");
    }
    @Operation(summary = "回放拖动播放")
    @Parameter(name = "streamId", description = "回放流ID", required = true)
    @Parameter(name = "seekTime", description = "拖动偏移量，单位s", required = true)
    @GetMapping("/seek/{streamId}/{seekTime}")
    public ResponseResult<Object> playSeek(@PathVariable String streamId, @PathVariable long seekTime) {
        try {
            Response response = videoPlatformComponent.playSeek(streamId, seekTime);
            if (response.isSuccessful()) {
                return ResponseResult.success(null);
            }
        } catch (IOException e) {
            log.info("拖动失败IOException:" + e.getMessage());
            return ResponseResult.error("网络错误IOException");
        }
        return ResponseResult.success(null);
    }

    @GetMapping("/generateQR")
    public ResponseResult<String> generateQRCode(@RequestParam("data") String data) {
        try {
            // 调用工具类生成Base64二维码图片
            // 这里设置二维码图片大小为300x300像素，您可以根据需要调整
            String qrCodeBase64 = QrCodeGenerator.generateQRCodeBase64(data, 200, 200);
            return ResponseResult.success(qrCodeBase64);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseResult.error("生成失败");
        }
    }

    @GetMapping("/alarmTimeline")
    @Operation(summary = "查询告警时间轴标记")
    public ResponseResult<List<AlarmTimelineVO>> alarmTimeline(
            @Parameter(description = "设备主键ID") @RequestParam Long equipmentId,
            @Parameter(description = "开始时间") @RequestParam String startTime,
            @Parameter(description = "结束时间") @RequestParam String endTime,
            @Parameter(description = "算法ID（可选）") @RequestParam(required = false) Integer algorithmId) {
        LocalDateTime start = LocalDateTime.parse(startTime, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        LocalDateTime end = LocalDateTime.parse(endTime, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        List<AlarmTimelineVO> list = aiAlarmInfoService.getAlarmTimeline(equipmentId, start, end, algorithmId);
        return ResponseResult.success(list);
    }

    @GetMapping("/deviceQRCode")
    @Operation(summary = "读取已开启设备分享的凭证")
    public ResponseResult<DeviceShareVO> deviceQRCode(
            @Parameter(description = "设备主键ID") @RequestParam Long equipmentId, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return ResponseResult.success(deviceShareService.deviceQRCode(equipmentId));
    }

    @PostMapping("/generateQRCode")
    @Operation(summary = "开启指定设备分享并返回凭证")
    public ResponseResult<DeviceShareVO> generateDeviceQRCode(
            @Valid @RequestBody DeviceShareDTO dto, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return ResponseResult.success(deviceShareService.generateQRCode(dto.getEquipmentId()));
    }

    @GetMapping("/previewQRCode")
    @Operation(summary = "凭设备分享凭证预览")
    public ResponseResult<DeviceSharePreviewVO> previewQRCode(
            @RequestParam Long equipmentId, @RequestParam String token,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        return ResponseResult.success(deviceShareService.previewQRCode(equipmentId, token));
    }

    @GetMapping("/cancelQRCode/{equipmentId}")
    @Operation(summary = "撤销指定设备分享")
    public ResponseResult<Void> cancelQRCode(@PathVariable Long equipmentId,
                                            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        deviceShareService.cancelQRCode(equipmentId);
        return ResponseResult.successWithoutData();
    }

    @GetMapping("/screenConfig")
    @Operation(summary = "获取屏幕布局配置")
    public ResponseResult<ScreenConfigVO> screenConfig() {
        UserInfo user = SessionUserUtils.getUser();
        ScreenConfigVO vo = new ScreenConfigVO();
        vo.setVideoGridCount(4);
        vo.setPollingEnabled(0);
        vo.setPollingTime(0L);
        UserScreenConfigEntity config = userScreenConfigService.getByUserId(user.getId());
        if (config != null) {
            vo.setVideoGridCount(config.getVideoGridCount());
            vo.setPollingEnabled(config.getPollingEnabled());
        }
        com.unicom.role_right_shiro.entity.UserEntity userEntity = userService.getById(user.getId());
        if (userEntity != null && userEntity.getPollingTime() != null) {
            vo.setPollingTime(userEntity.getPollingTime());
        }
        return ResponseResult.success(vo);
    }

    @PostMapping("/saveScreenConfig")
    @Operation(summary = "保存屏幕布局配置")
    public ResponseResult<String> saveScreenConfig(@RequestBody ScreenConfigDTO dto) {
        UserInfo user = SessionUserUtils.getUser();
        userScreenConfigService.saveOrUpdate(user.getId(), dto.getVideoGridCount(), dto.getPollingEnabled());
        return ResponseResult.success("保存成功");
    }

    @GetMapping("/flip")
    @Operation(summary = "镜头翻转")
    public ResponseResult<String> flip(
            @Parameter(description = "设备主键ID") @RequestParam(required = false) Long id,
            @Parameter(description = "设备编码") @RequestParam(required = false) String deviceId,
            @Parameter(description = "通道编码") @RequestParam(required = false) String channelId,
            @Parameter(description = "MAC地址") @RequestParam(required = false) String macAddress) {
        EquipmentCameraEntity equipmentCamera = null;
        if (id != null) {
            equipmentCamera = equipmentCameraService.checkCameraPermission(id);
        } else if (deviceId != null && channelId != null) {
            equipmentCamera = equipmentCameraService.findByDeviceIdChannlId(deviceId, channelId);
        } else if (StringUtils.isNotEmpty(macAddress)) { // MAC地址兜底查找设备信息
          equipmentCamera = equipmentCameraService.getByMacAddress(macAddress);
        } else {
            return ResponseResult.errorNoAlert("参数错误：请传入id或deviceId+channelId或MAC地址");
        }
        if (equipmentCamera == null) {
            return ResponseResult.error("设备不存在");
        }
        if(equipmentCamera.getMacAddress()==null){
            return ResponseResult.error("该摄像头不支持镜头翻转");
        }
        // 翻转videoAngle字段：0→1，1→0
        Integer newAngle = (equipmentCamera.getVideoAngle() == null || equipmentCamera.getVideoAngle() == 0) ? 1 : 0;
        equipmentCamera.setVideoAngle(newAngle);
        equipmentCameraService.updateById(equipmentCamera);
        // videoAngle 参与 /openApi/getGB28181 返回，翻转后清除国标信息缓存
        gb28181InfoCacheComponent.evict(equipmentCamera.getMacAddress());
        try {
            Response response = videoPlatformComponent.getTeleboot(equipmentCamera.getDeviceId());
            if ("200".equals(String.valueOf(response.code()))) {
                response.close();
                return ResponseResult.success("操作成功，设备正在重启");
            }
            response.close();
        } catch (Exception e) {
            log.info("镜头翻转出错：" + e.getMessage());
        }
        return ResponseResult.success("操作成功，设备正在重启");
    }

    @GetMapping("/avConfigDict")
    @Operation(summary = "获取摄像头音视频配置字典")
    public ResponseResult<CameraAvConfigDictVO> avConfigDict() {
        return ResponseResult.success(equipmentCameraAvConfigService.getAvConfigDict());
    }

    @GetMapping("/avConfig")
    @Operation(summary = "查询摄像头音视频配置")
    public ResponseResult<CameraAvConfigVO> avConfig(
            @Parameter(description = "设备主键ID") @RequestParam(required = false) Long id,
            @Parameter(description = "设备编码") @RequestParam(required = false) String deviceId,
            @Parameter(description = "通道编码") @RequestParam(required = false) String channelId,
            @Parameter(description = "MAC地址") @RequestParam(required = false) String macAddress) {
        EquipmentCameraEntity equipmentCamera = null;
        if (id != null) {
            equipmentCamera = equipmentCameraService.checkCameraPermission(id);
        } else if (deviceId != null && channelId != null) {
            equipmentCamera = equipmentCameraService.findByDeviceIdChannlId(deviceId, channelId);
        } else if (StringUtils.isNotEmpty(macAddress)) { // MAC地址兜底查找设备信息
            equipmentCamera = equipmentCameraService.getByMacAddress(macAddress);
        } else {
            return ResponseResult.errorNoAlert("参数错误：请传入id或deviceId+channelId或MAC地址");
        }
        if (equipmentCamera == null) {
            return ResponseResult.error("设备不存在");
        }
        return ResponseResult.success(equipmentCameraAvConfigService.getAvConfigVO(equipmentCamera));
    }

    @PostMapping("/saveAvConfig")
    @Operation(summary = "保存摄像头音视频配置")
    public ResponseResult<String> saveAvConfig(@RequestBody CameraAvConfigSaveDTO dto) {
        EquipmentCameraEntity equipmentCamera = null;
        if (dto.getId() != null) {
            equipmentCamera = equipmentCameraService.checkCameraPermission(dto.getId());
        } else if (dto.getDeviceId() != null && dto.getChannelId() != null) {
            equipmentCamera = equipmentCameraService.findByDeviceIdChannlId(dto.getDeviceId(), dto.getChannelId());
        } else if (StringUtils.isNotEmpty(dto.getMacAddress())) { // MAC地址兜底查找设备信息
            equipmentCamera = equipmentCameraService.getByMacAddress(dto.getMacAddress());
        } else {
            return ResponseResult.errorNoAlert("参数错误：请传入id或deviceId+channelId或MAC地址");
        }
        if (equipmentCamera == null) {
            return ResponseResult.error("设备不存在");
        }
        boolean changed = equipmentCameraAvConfigService.saveAvConfig(equipmentCamera, dto);
        // 音视频配置参与 /openApi/getGB28181 返回，变更后清除国标信息缓存
        gb28181InfoCacheComponent.evict(equipmentCamera.getMacAddress());
        if (!changed) {
            return ResponseResult.success("配置未变化，无需重启");
        }
        try {
            Response response = videoPlatformComponent.getTeleboot(equipmentCamera.getDeviceId());
            if ("200".equals(String.valueOf(response.code()))) {
                response.close();
                return ResponseResult.success("操作成功，设备正在重启");
            }
            response.close();
        } catch (Exception e) {
            log.info("保存音视频配置后重启设备出错：" + e.getMessage());
        }
        return ResponseResult.success("操作成功，设备正在重启");
    }

}
