package com.unicom.video_server.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.unicom.enums.CbssUserStatus;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.annotation.OperationLog;
import com.unicom.role_right_shiro.service.LoginService;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.vo.MeiTuanSecretVO;
import com.unicom.role_right_shiro.vo.SecretVO;
import com.unicom.utils.*;
import com.unicom.video_server.component.ActivationDeviceCacheComponent;
import com.unicom.video_server.component.Gb28181InfoCacheComponent;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.EquipmentCameraAvConfigEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.enums.RegisterEnum;
import com.unicom.video_server.service.AiDeviceConfigService;
import com.unicom.video_server.service.CbssOrderInfoService;
import com.unicom.video_server.service.EquipmentCameraAvConfigService;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.task.AlarmDailyStatTask;
import com.unicom.video_server.utils.HmacUtil;
import com.unicom.video_server.vo.ActivationStatusVO;
import com.unicom.video_server.vo.CbssUserVerificationVO;
import com.unicom.video_server.vo.DeviceStatusVO;
import com.unicom.video_server.vo.GB28181VO;
import com.unicom.video_server.vo.RegisterCheckVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.codec.digest.HmacAlgorithms;
import org.apache.commons.codec.digest.HmacUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/**
 * @auth yangmao
 * @date 2024/8/19 8:35
 * @description cbss对接接口
 */

@RestController
@RequestMapping("/openApi")
@Api(tags = "openApi", value = "无需登录鉴权")
@Slf4j
public class OpenApiController {

    /**
     * 中台SIP配置缓存key前缀
     */
    private static final String SIP_CONFIG_CACHE_KEY_PREFIX = "gb28181_sip_config:";

    /**
     * 中台SIP配置缓存过期时间(秒)
     */
    private static final long SIP_CONFIG_CACHE_EXPIRE_SECONDS = 3600L;

    /**
     * SIP账号密码加密密钥
     */
    private static final String AES_SECRET_KEY = "e80e3bb91fa0aa158a0320ff5dcf6f93";

    @Resource
    private UserService userService;
    @Resource
    private AlarmDailyStatTask alarmDailyStatTask;

    @Resource
    private ResourcePackageService resourcePackageService;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private EquipmentCameraAvConfigService equipmentCameraAvConfigService;

    @Resource
    private AiDeviceConfigService aiDeviceConfigService;

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Resource
    private LoginService loginService;

    @Resource
    private RedisComponent redisComponent;

    @Resource
    private Gb28181InfoCacheComponent gb28181InfoCacheComponent;

    @Resource
    private ActivationDeviceCacheComponent activationDeviceCacheComponent;

    @Resource
    private CbssOrderInfoService cbssOrderInfoService;

    @Value("${cbss.verification-disable:#{false}}")
    private boolean cbssVerificationDisable;

    @Resource
    private Executor asyncServiceExecutor; // 注入已有的线程池Bean

    @Resource
    private UserMapper userMapper;


    @PostMapping("/getGB28181")
    @Operation(summary = "设备获取国标信息")
    @OperationLog(value = "获取国标信息", save = true)
    public ResponseResult<GB28181VO> getGB28181(HttpServletRequest httpServletRequest, @RequestBody GB28181DTO gb28181DTO) {
        before(httpServletRequest.getHeader("appKey"), httpServletRequest.getHeader("timestamp"), httpServletRequest.getHeader("signature"));
        String mac = gb28181DTO.getMac();
        String deviceSN = gb28181DTO.getDeviceSN();
        // 命中缓存直接返回，避免高频请求打到数据库
        GB28181VO cached = gb28181InfoCacheComponent.read(mac);
        if (cached == null) {
            cached = gb28181InfoCacheComponent.read(deviceSN);
        }
        if (cached != null) {
            return ResponseResult.success(cached);
        }
        EquipmentCameraEntity camera = StringUtils.isNotBlank(mac) ? equipmentCameraService.getGB28181Device(mac) : null;
        if (camera == null && StringUtils.isNotBlank(deviceSN)) {
            camera = equipmentCameraService.getGB28181Device(deviceSN);
        }
        if (camera == null) {
            return ResponseResult.error("设备未注册");
        }
        //先同步设备表的状态
        if (camera.getRegStatus() == null || camera.getRegStatus().equals(0)) {
            equipmentCameraService.updateRegStatus(camera, RegisterEnum.OBTAINED.getStatusCode());
        }
        GB28181VO gb = new GB28181VO();
        GB28181VO.AVConfig avConfig = new GB28181VO.AVConfig();
        EquipmentCameraAvConfigEntity avConfigEntity = equipmentCameraAvConfigService.getById(camera.getId());
        avConfig.setVideoFormat(StringUtils.isNotBlank(camera.getVideoFormat()) ? camera.getVideoFormat() : "1");
        avConfig.setVideoControl(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getVideoControl()) ? avConfigEntity.getVideoControl() : "0");
        avConfig.setVideoBitRateOpt(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getVideoBitRateOpt()) ? avConfigEntity.getVideoBitRateOpt() : "2048");
        avConfig.setVideoResolution(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getVideoResolution()) ? avConfigEntity.getVideoResolution() : "2560x1440");
        avConfig.setVideoFPS(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getVideoFPS()) ? avConfigEntity.getVideoFPS() : "25");
        avConfig.setVideoIFG(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getVideoIFG()) ? avConfigEntity.getVideoIFG() : "50");
        avConfig.setAudioFormat(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getAudioFormat()) ? avConfigEntity.getAudioFormat() : "1");
        avConfig.setAudioSamplingRat(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getAudioSamplingRat()) ? avConfigEntity.getAudioSamplingRat() : "1");
        avConfig.setDarkMode(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getDarkMode()) ? avConfigEntity.getDarkMode() : "2");
        avConfig.setLightMode(avConfigEntity != null && StringUtils.isNotBlank(avConfigEntity.getLightMode()) ? avConfigEntity.getLightMode() : "2");
        avConfig.setVideoAngle(camera.getVideoAngle() != null ? camera.getVideoAngle().toString() : "0");
        gb.setAvConfig(avConfig);

        GB28181VO.GBConfig gbconfig = new GB28181VO.GBConfig();
        gbconfig.setDeviceId(camera.getDeviceId());
        gbconfig.setChannelId(camera.getChannelId());
        gbconfig.setLocalPort(StringUtils.isNotBlank(camera.getLocalPort()) ? camera.getLocalPort() : "5080");
        gbconfig.setRegisterTime("3600");
        gbconfig.setKeepAliveReply("3");

        try {
            Map<String, Object> sipMap = getSipConfigFromCache(camera.getPlatformId());
            if (sipMap != null) {
                gbconfig.setSipId(sipMap.get("id").toString());
                gbconfig.setSipIp(sipMap.get("showIp").toString());
                gbconfig.setSipPort(sipMap.get("port").toString());
                gbconfig.setSipDomain(sipMap.get("domain").toString());
                // 优先使用随SIP配置缓存的密文，避免每次请求重复AES加密
                String accountPwd = sipMap.get("accountPwdEnc") == null ? null : sipMap.get("accountPwdEnc").toString();
                if (accountPwd == null && sipMap.get("password") != null) {
                    accountPwd = AesEncryptUtil.aesEncrypt(sipMap.get("password").toString(), AES_SECRET_KEY);
                }
                gbconfig.setAccountPwd(accountPwd);
                gbconfig.setKeepAliveTime(sipMap.get("registerTimeInterval").toString());
                gb.setGbConfig(gbconfig);
            }
        } catch (IOException e) {
            log.info("调用中台失败" + e.getMessage());
        }
        gb28181InfoCacheComponent.write(mac, gb);
        gb28181InfoCacheComponent.write(deviceSN, gb);
        return ResponseResult.success(gb);
    }

    /**
     * 获取中台SIP配置信息，优先读取Redis缓存，缓存不存在时调用中台并写入缓存
     *
     * @param platformId 设备所属平台ID（非索引）
     * @return sip配置，获取失败返回null
     */
    private Map<String, Object> getSipConfigFromCache(Integer platformId) throws IOException {
        String cacheKey = SIP_CONFIG_CACHE_KEY_PREFIX + platformId;
        Object cached = redisComponent.get(cacheKey);
        if (cached != null) {
            return JSON.parseObject(cached.toString());
        }
        try (Response response = videoPlatformComponent.getSipConfigInfo(platformId - 1)) {
            if (response == null || response.body() == null) {
                return null;
            }
            Map<String, Object> data = JSON.parseObject(response.body().string());
            if (!"0".equals(String.valueOf(data.get("code")))) {
                return null;
            }
            Object sipObject = JSON.parseObject(data.get("data").toString()).get("sip");
            if (sipObject == null) {
                return null;
            }
            Map<String, Object> sipMap = JSON.parseObject(sipObject.toString());
            Object password = sipMap.get("password");
            if (password != null) {
                // 密文随SIP配置一起缓存，避免每次请求重复加密
                sipMap.put("accountPwdEnc", AesEncryptUtil.aesEncrypt(password.toString(), AES_SECRET_KEY));
            }
            redisComponent.set(cacheKey, JSON.toJSONString(sipMap), SIP_CONFIG_CACHE_EXPIRE_SECONDS);
            return sipMap;
        }
    }

    @PostMapping("/getPassword")
    @Operation(summary = "设备获取激活密码")
    @OperationLog(value = "设备获取激活密码", save = true)
    public ResponseResult<String> getPassword(HttpServletRequest httpServletRequest, @RequestBody GB28181DTO gb28181DTO) {
        before(httpServletRequest.getHeader("appKey"), httpServletRequest.getHeader("timestamp"), httpServletRequest.getHeader("signature"));
        String mac = gb28181DTO.getMac();
        String deviceSN = gb28181DTO.getDeviceSN();
        // 命中短缓存直接走激活判断，避免高频请求打到数据库
        EquipmentCameraEntity camera = activationDeviceCacheComponent.read(mac);
        if (camera == null) {
            camera = activationDeviceCacheComponent.read(deviceSN);
        }
        boolean fromCache = camera != null;
        if (!fromCache) {
            camera = StringUtils.isNotBlank(mac) ? equipmentCameraService.getActivationDevice(mac) : null;
            if (camera == null && StringUtils.isNotBlank(deviceSN)) {
                camera = equipmentCameraService.getActivationDevice(deviceSN);
            }
        }
        if (camera == null) {
            return ResponseResult.error("设备未注册");
        }
        String activationPssword = camera.getActivationPssword();
        if (activationPssword == null) {
            return ResponseResult.error("设备激活密码未设置");
        }
        // 置激活状态；首次激活时由 Service 异步通知明厨亮灶平台，通知失败不影响取密码
        equipmentCameraService.activateDevice(camera);
        // 激活后 isActivation 已变为"1"，此时再写缓存，避免缓存期间重复触发更新
        if (!fromCache) {
            activationDeviceCacheComponent.write(mac, camera);
            activationDeviceCacheComponent.write(deviceSN, camera);
        }
        return ResponseResult.success(AesEncryptUtil.aesEncrypt(activationPssword, AES_SECRET_KEY));
    }


    public void before(String appKey, String timestamp, String signature) {
//        if (redisComponent.hasKey(appKey + timestamp)) {
//            throw new ServiceException("不可重复请求");
//        }
        SecretVO secret = loginService.getHmacSecret(appKey);
        if (secret == null) {
            throw new ServiceException("appKey错误");
        }
        if (!HmacUtil.verifySign(signature, appKey, secret.getAppId() + timestamp + secret.getAppSecret())) {
            throw new ServiceException("signature错误");
        }
//        redisComponent.set(appKey + timestamp, 1, 300);

    }

    @Operation(summary = "覆盖新增设备", description = "按照设备编码通道编码覆盖更新设备状态")
    @PostMapping("/addDevice")
    public ResponseResult<String> addDevice(@RequestBody AddDeviceDTO addDeviceDTO) {
        String param = JSONObject.toJSONString(addDeviceDTO);
        log.info("[OpenApiController]开始新增设备, 入参: {}", param);
        ResponseResult<String> result = equipmentCameraService.saveDevice(addDeviceDTO);
        gb28181InfoCacheComponent.evict(addDeviceDTO.getMacAddress());
        activationDeviceCacheComponent.evict(addDeviceDTO.getMacAddress());
        return result;
    }
    @Operation(summary = "覆盖新增设备", description = "按照设备编码通道编码覆盖更新设备状态")
    @PostMapping("/updateDevice")
    public ResponseResult<String> updateDevice(@RequestBody AddDeviceDTO addDeviceDTO) {
        String param = JSONObject.toJSONString(addDeviceDTO);
        log.info("[OpenApiController]开始新增设备, 入参: {}", param);
        ResponseResult<String> result = equipmentCameraService.updateDevice(addDeviceDTO);
        gb28181InfoCacheComponent.evict(addDeviceDTO.getMacAddress());
        activationDeviceCacheComponent.evict(addDeviceDTO.getMacAddress());
        return result;
    }

    @Operation(summary = "删除设备", description = "按照MAC地址逻辑删除")
    @PostMapping("/deleteDevice")
    public ResponseResult<String> addDevice(@RequestBody DeleteDeviceDTO deleteDeviceDTO) {
        String param = JSONObject.toJSONString(deleteDeviceDTO);
        log.info("[OpenApiController]开始删除设备, 入参: {}", param);
        ResponseResult<String> result = equipmentCameraService.deleteByMac(deleteDeviceDTO);
        gb28181InfoCacheComponent.evict(deleteDeviceDTO.getMacAddress());
        activationDeviceCacheComponent.evict(deleteDeviceDTO.getMacAddress());
        return result;
    }

    @PostMapping("/customerProductOrder")
    @OperationLog(value = "cbss下单", save = true)
    @Operation(summary = "客户订单", description = "处理客户订单，用户不存在新增用户")
    public ResponseResult<String> customerProductOrder(@RequestBody @Valid CbssOrderInfoDTO cbssOrderInfoDTO) {
//         if(!cbssVerificationDisable){
//             before(cbssOrderInfoDTO.getHeader().getAppKey(), cbssOrderInfoDTO.getHeader().getTimestamp(), cbssOrderInfoDTO.getHeader().getSignature());
//         }
        if (StringUtils.isBlank(cbssOrderInfoDTO.getBody().getOrderSource())) {
            cbssOrderInfoDTO.getBody().setOrderSource("1");
        }
        // 异步执行业务逻辑
        asyncServiceExecutor.execute( () -> {
           try {
               // 防止5秒内相同请求体重复处理
               String requestHash = generateRequestHash(cbssOrderInfoDTO);
               String lockKey = "cbss_order_lock:" + requestHash;
               
               if (redisComponent.hasKey(lockKey)) {
                   log.info("请求重复，5秒内已处理过相同请求: orderId={}", cbssOrderInfoDTO.getBody().getOrderId());
                   return;
               }
               
               redisComponent.set(lockKey, "1", 5);
               
               //判断用户存不存在，不存在，则新增，已删除则更新，手机号不相等，则更新
               if (StringUtils.equals(CbssUserStatus.ADD.getCode(), cbssOrderInfoDTO.getBody().getUserStatus())) {
                   cbssOrderInfoService.orderInfoAdd(cbssOrderInfoDTO.getBody());
               }else if (StringUtils.equals(CbssUserStatus.CHANGE.getCode(), cbssOrderInfoDTO.getBody().getUserStatus())) {
                   // 变更时，有可能是新增/变更/取消
                   cbssOrderInfoService.orderInfoChange(cbssOrderInfoDTO.getBody());
               }else if (StringUtils.equals(CbssUserStatus.STOP.getCode(), cbssOrderInfoDTO.getBody().getUserStatus())) {
                   cbssOrderInfoService.orderInfoStop(cbssOrderInfoDTO.getBody());
               }else if (StringUtils.equals(CbssUserStatus.RESTART.getCode(), cbssOrderInfoDTO.getBody().getUserStatus())) {
                   cbssOrderInfoService.orderInfoRestart(cbssOrderInfoDTO.getBody());
               }else if (StringUtils.equals(CbssUserStatus.CANNCEL.getCode(), cbssOrderInfoDTO.getBody().getUserStatus())) {
                   cbssOrderInfoService.orderInfoStop(cbssOrderInfoDTO.getBody());
               }else if(StringUtils.equals(CbssUserStatus.REVOKE.getCode(), cbssOrderInfoDTO.getBody().getUserStatus())){
                   cbssOrderInfoService.orderInfoRevoke(cbssOrderInfoDTO.getBody());
               }else if(StringUtils.equals(CbssUserStatus.RENT.getCode(), cbssOrderInfoDTO.getBody().getUserStatus())){
                   cbssOrderInfoService.orderInfoRent(cbssOrderInfoDTO.getBody());
               } else {
                   log.warn("不支持的订单状态: orderId={}, orderSource={}, userStatus={}",
                           cbssOrderInfoDTO.getBody().getOrderId(), cbssOrderInfoDTO.getBody().getOrderSource(),
                           cbssOrderInfoDTO.getBody().getUserStatus());
               }
           } catch (Exception e) {
               log.error("异步处理失败", e);
           }
        });

        // 立即返回成功
        return ResponseResult.success("操作成功");
    }

    @PostMapping("/userMobileVerify")
    @OperationLog(value = "cbss手机号和用户ID绑定校验", save = true)
    @Operation(summary = "手机号和用户ID绑定校验", description = "填写手机号是否被其他用户占用")
    public ResponseResult<CbssUserVerificationVO> userMobileVerify(@RequestBody @Valid CbssUserVerifyDTO cbssUserVerifyDTO){
        if(!cbssVerificationDisable){
            before(cbssUserVerifyDTO.getHeader().getAppKey(), cbssUserVerifyDTO.getHeader().getTimestamp(), cbssUserVerifyDTO.getHeader().getSignature());
        }
        CbssUserVerificationVO cbssUserVerificationVO =
                cbssOrderInfoService.userMobileVerify(cbssUserVerifyDTO.getBody().getUserId(), cbssUserVerifyDTO.getBody().getMobileNumber());
        return ResponseResult.success(cbssUserVerificationVO);
    }

    @PostMapping("/getRegisterCheck")
    @OperationLog(value = "公客系统回单", save = true)
    @Operation(summary = "公客系统回单", description = "公客系统调用确实设备是否注册，完成回单操作")
    public ResponseResult<RegisterCheckVO> getRegisterCheck(@RequestBody @Valid RegisterCheckDTO registerCheckDTO){
        if(!cbssVerificationDisable){
            before(registerCheckDTO.getHeader().getAppKey(), registerCheckDTO.getHeader().getTimestamp(), registerCheckDTO.getHeader().getSignature());
        }
        EquipmentCameraEntity equipmentCamera = equipmentCameraService.getByMac(registerCheckDTO.getBody().getMacAddress());
        RegisterCheckVO registerCheckVO = new RegisterCheckVO();
        registerCheckVO.setMacAddress(registerCheckDTO.getBody().getMacAddress());
        if(equipmentCamera== null || equipmentCamera.getOnline() == 2){
            registerCheckVO.setState(false);
        }else {
            registerCheckVO.setState(true);
        }
        return ResponseResult.success(registerCheckVO);
    }

    /**
     * 查询设备激活状态
     * <p>
     * 用于 ai视界 项目同步设备的激活状态，支持通过设备ID、通道ID或MAC地址查询
     * </p>
     * <p>
     * 查询优先级（同时提供多个参数时，按以下顺序依次尝试，直到找到设备）：
     * <ol>
     *   <li>deviceId + channelId（最精确匹配）</li>
     *   <li>deviceId</li>
     *   <li>channelId</li>
     *   <li>macAddress</li>
     * </ol>
     * </p>
     */
    @PostMapping("/queryActivationStatus")
    @OperationLog(value = "查询设备激活状态", save = true)
    @Operation(summary = "查询设备激活状态", description = "根据设备ID、通道ID或MAC地址查询设备的激活状态，供 ai视界 项目同步使用")
    public ResponseResult<ActivationStatusVO> queryActivationStatus(@RequestBody QueryActivationStatusDTO queryDTO) {
        
        log.info("查询设备激活状态，参数：deviceId={}, channelId={}, macAddress={}", 
                queryDTO.getDeviceId(), queryDTO.getChannelId(), queryDTO.getMacAddress());
        
        // 参数校验：至少需要提供一个查询条件
        if (StringUtils.isBlank(queryDTO.getDeviceId()) 
                && StringUtils.isBlank(queryDTO.getChannelId()) 
                && StringUtils.isBlank(queryDTO.getMacAddress())) {
            log.warn("查询参数全部为空，无法查询设备激活状态");
            return ResponseResult.error("至少需要提供一个查询参数（deviceId、channelId 或 macAddress）");
        }
        
        EquipmentCameraEntity equipment = null;
        String queryMethod = "未找到";
        
        // 按优先级依次尝试查询，如果前一个查询失败则尝试下一个
        // 1. 优先通过 deviceId + channelId 组合查询（最精确）
        if (StringUtils.isNotBlank(queryDTO.getDeviceId()) && StringUtils.isNotBlank(queryDTO.getChannelId())) {
            equipment = equipmentCameraService.findByDeviceIdChannlId(queryDTO.getDeviceId(), queryDTO.getChannelId());
            if (equipment != null) {
                queryMethod = "deviceId + channelId";
                log.debug("通过 deviceId + channelId 查询到设备");
            }
        }
        
        // 2. 如果未找到，尝试通过 deviceId 查询
        if (equipment == null && StringUtils.isNotBlank(queryDTO.getDeviceId())) {
            equipment = equipmentCameraService.findByDeviceId(queryDTO.getDeviceId());
            if (equipment != null) {
                queryMethod = "deviceId";
                log.debug("通过 deviceId 查询到设备");
            }
        }
        
        // 3. 如果未找到，尝试通过 channelId 查询
        if (equipment == null && StringUtils.isNotBlank(queryDTO.getChannelId())) {
            equipment = equipmentCameraService.findByChannlId(queryDTO.getChannelId());
            if (equipment != null) {
                queryMethod = "channelId";
                log.debug("通过 channelId 查询到设备");
            }
        }
        
        // 4. 如果未找到，最后尝试通过 macAddress 查询
        if (equipment == null && StringUtils.isNotBlank(queryDTO.getMacAddress())) {
            equipment = equipmentCameraService.getByMac(queryDTO.getMacAddress());
            if (equipment != null) {
                queryMethod = "macAddress";
                log.debug("通过 macAddress 查询到设备");
            }
        }
        
        ActivationStatusVO result = new ActivationStatusVO();
        
        if (equipment != null) {
            result.setExists(true);
            result.setDeviceId(equipment.getDeviceId());
            result.setChannelId(equipment.getChannelId());
            result.setMacAddress(equipment.getMacAddress());
            // isActivation 字段为 String 类型，可能为 "0"、"1" 或 null，null 时默认为 "0"（未激活）
            result.setIsActivation(StringUtils.isNotBlank(equipment.getIsActivation()) ? equipment.getIsActivation() : "0");
            log.info("查询到设备激活状态（查询方式：{}）：deviceId={}, channelId={}, macAddress={}, isActivation={}", 
                    queryMethod, equipment.getDeviceId(), equipment.getChannelId(), equipment.getMacAddress(), result.getIsActivation());
        } else {
            result.setExists(false);
            result.setIsActivation("0");
            // 回填请求参数，便于调用方了解查询条件
            result.setDeviceId(queryDTO.getDeviceId());
            result.setChannelId(queryDTO.getChannelId());
            result.setMacAddress(queryDTO.getMacAddress());
            log.warn("未找到对应设备，已尝试所有查询方式，参数：deviceId={}, channelId={}, macAddress={}", 
                    queryDTO.getDeviceId(), queryDTO.getChannelId(), queryDTO.getMacAddress());
        }
        
        return ResponseResult.success(result);
    }

    @GetMapping("/deviceStatus/query")
    @OperationLog(value = "查询设备状态", save = true)
    @Operation(summary = "查询设备状态", description = "供外部系统查询设备在线/离线状态、AI开启状态、推送信息等")
    public ResponseResult<List<DeviceStatusVO>> queryDeviceStatus(
            HttpServletRequest request,
            DeviceStatusQueryDTO queryDTO) {
        if (!cbssVerificationDisable) {
            before(request.getHeader("appKey"),
                    request.getHeader("timestamp"),
                    request.getHeader("signature"));
        }
        if (StringUtils.isNotBlank(queryDTO.getPushTimeStart()) && StringUtils.isNotBlank(queryDTO.getPushTimeEnd())) {
            if (queryDTO.getPushTimeStart().compareTo(queryDTO.getPushTimeEnd()) > 0) {
                return ResponseResult.error("pushTimeStart不能大于pushTimeEnd");
            }
        }
        List<DeviceStatusVO> list = equipmentCameraService.queryDeviceStatus(queryDTO);
        return ResponseResult.success(list);
    }

//    //恢复解绑数据
//    @GetMapping("/fix-unbind")
//    public ResponseResult<String> fixUnbind() {
//        resourcePackageService.fixUnbind();
//        return null;
//    }

    //处理历史资源包数据
//    @GetMapping("/fix-history")
//    public ResponseResult<String> fixHistory() {
//        resourcePackageService.fixHistory();
//        return null;
//    }
//        @GetMapping("/fix-other")
//    public ResponseResult<String> fixOther() {
//        resourcePackageService.fixOther();
//        return null;
//    }
    // @GetMapping("/executeDailyStat")
    // public ResponseResult<String> executeDailyStat() {
    //     alarmDailyStatTask.executeHistoryBackfill();
    //     return null;
    // }

    // @GetMapping("/fix-history-push")
    // public ResponseResult<String> fixHistoryPush() {
    //     resourcePackageService.fixHistoryPushData();
    //     return ResponseResult.success("处理完成");
    // }

    @PostMapping("/play")
    public Map<String, Object> play(@RequestBody String body, HttpServletRequest request) {
        log.info("[/play] 收到请求");
        String uri = "/APIGateway/api/play";
        String clientIp = request.getRemoteAddr();
        log.info("[/play] 收到请求, clientIp={}, body={}", clientIp, body);
        JSONObject jsonObject = JSON.parseObject(body);
        JSONObject dataObj = jsonObject.getJSONObject("data");
        Map<String, Object> bodyMap = new HashMap<>();
        bodyMap.put("data", dataObj);
        String signBody = JSON.toJSONString(bodyMap);
        if (!verifySign(signBody, request, uri)) {
            log.warn("[/play] 签名验证失败, clientIp={}", clientIp);
            Map<String, Object> errRes = new java.util.LinkedHashMap<>();
            errRes.put("code", 500);
            errRes.put("message", "签名验证失败");
            errRes.put("data", null);
            return errRes;
        }
        if (dataObj == null) {
            Map<String, Object> errRes = new java.util.LinkedHashMap<>();
            errRes.put("code", 500);
            errRes.put("message", "data不能为空");
            errRes.put("data", null);
            return errRes;
        }
        String deviceSn = dataObj.getString("deviceSn");
        if (StringUtils.isBlank(deviceSn)) {
            Map<String, Object> errRes = new java.util.LinkedHashMap<>();
            errRes.put("code", 500);
            errRes.put("message", "deviceSn不能为空");
            errRes.put("data", null);
            return errRes;
        }
        EquipmentCameraEntity camera = equipmentCameraService.getByMac(deviceSn);
        if (camera == null) {
            try {
                camera = equipmentCameraService.getById(Long.parseLong(deviceSn));
            } catch (NumberFormatException ignored) {
            }
        }
        if (camera == null) {
            Map<String, Object> errRes = new java.util.LinkedHashMap<>();
            errRes.put("code", 500);
            errRes.put("message", "设备不存在");
            errRes.put("data", null);
            return errRes;
        }
        if (camera.getPlatformId().equals(3)) {
            return forwardPlay(body, request);
        }
        String deviceId = camera.getDeviceId();
        String channelId = camera.getChannelId();
        try {
            Response response = videoPlatformComponent.play(deviceId, channelId);
            if (response.body() != null) {
                ResponseResult<Map<String, Object>> playResult = JSON.parseObject(response.body().string(), ResponseResult.class);
                response.close();
                if (playResult.getData() != null) {
                    String hlsUrl = (String) playResult.getData().get("https_hls");
                    Map<String, Object> playData = new java.util.LinkedHashMap<>();
                    playData.put("url", hlsUrl);
                    playData.put("expireTime", System.currentTimeMillis() * 1000);
                    Map<String, Object> result = new java.util.LinkedHashMap<>();
                    result.put("code", 200);
                    result.put("message", "success");
                    result.put("data", playData);
                    return result;
                }
            }
        } catch (IOException e) {
            log.error("点播失败: {}", e.getMessage());
        }
        Map<String, Object> errRes = new java.util.LinkedHashMap<>();
        errRes.put("code", 500);
        errRes.put("message", "点播失败");
        errRes.put("data", null);
        return errRes;
    }

    /**
     * 本库查不到设备时，将点播请求转发到另一个项目
     * 原样透传请求体与签名头，并原样返回目标响应
     */
    private Map<String, Object> forwardPlay(String body, HttpServletRequest request) {
        log.info("淘宝播放请求转发到明厨");
        String targetUrl = "https://mclz.5gweilaixilie.cn/APIGateway/api/play";
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build();
        MediaType mediaType = MediaType.parse("application/json; charset=utf-8");
        okhttp3.RequestBody requestBody = okhttp3.RequestBody.create(mediaType, body);
        Request.Builder builder = new Request.Builder()
                .url(targetUrl)
                .post(requestBody);
        // 原样透传签名头
        for (String name : new String[]{"Accept-AccessKey", "Accept-Time",
                "Accept-Nonce", "Accept-Sign", "Request-Version"}) {
            String value = request.getHeader(name);
            if (value != null) {
                builder.addHeader(name, value);
            }
        }
        try (okhttp3.Response resp = client.newCall(builder.build()).execute()) {
            if (resp.body() != null) {
                String bodyString= resp.body().string();
                log.info("淘宝播放请求转发到明厨返回响应{}",bodyString);
                return JSON.parseObject(bodyString);
            }
        } catch (IOException e) {
            log.error("[/play] 转发点播请求失败: {}", e.getMessage());
        }
        Map<String, Object> errRes = new java.util.LinkedHashMap<>();
        errRes.put("code", 500);
        errRes.put("message", "点播失败");
        errRes.put("data", null);
        return errRes;
    }

    @PostMapping("/playByDevice")
    public Map<String, Object> playByDevice(@RequestBody @Valid PlayByDeviceDTO dto) {
        log.info("[/playByDevice] 收到请求, deviceId={}, channelId={}", dto.getDeviceId(), dto.getChannelId());
        before(dto.getHeader().getAppKey(), dto.getHeader().getTimestamp(), dto.getHeader().getSignature());
        try {
            Response response = videoPlatformComponent.play(dto.getDeviceId(), dto.getChannelId());
            if (response.body() != null) {
                ResponseResult<Map<String, Object>> playResult = JSON.parseObject(response.body().string(), ResponseResult.class);
                response.close();
                if (playResult.getData() != null) {
                    String hlsUrl = (String) playResult.getData().get("https_hls");
                    Map<String, Object> playData = new java.util.LinkedHashMap<>();
                    playData.put("url", hlsUrl);
                    playData.put("expireTime", System.currentTimeMillis() * 1000);
                    Map<String, Object> result = new java.util.LinkedHashMap<>();
                    result.put("code", 200);
                    result.put("message", "success");
                    result.put("data", playData);
                    return result;
                }
            }
        } catch (IOException e) {
            log.error("点播失败: {}", e.getMessage());
        } catch (ServiceException e) {
            log.warn("[/playByDevice] 鉴权失败: {}", e.getMessage());
            Map<String, Object> errRes = new java.util.LinkedHashMap<>();
            errRes.put("code", 500);
            errRes.put("message", e.getMessage());
            errRes.put("data", null);
            return errRes;
        }
        Map<String, Object> errRes = new java.util.LinkedHashMap<>();
        errRes.put("code", 500);
        errRes.put("message", "点播失败");
        errRes.put("data", null);
        return errRes;
    }

    @PostMapping("/shop/sync")
    public ResponseResult<String> shopSync(@RequestBody String body, HttpServletRequest request) {
        String uri = "/shop/sync";
        if (!verifySign(body, request, uri)) {
            return ResponseResult.error("签名验证失败");
        }
        JSONObject jsonObject = JSON.parseObject(body);
        String licenseNo = jsonObject.getString("licenseNo");
        if (StringUtils.isBlank(licenseNo)) {
            return ResponseResult.error("licenseNo不能为空");
        }
        log.info("shop sync licenseNo: {}", licenseNo);
        return ResponseResult.success("同步成功");
    }

    @PostMapping("/saveAvConfig")
    @Operation(summary = "保存摄像头音视频配置",
            description = "开放接口：按设备定位后落库，配置不存在时自动插入；不触发设备重启，重启由调用方负责")
    public ResponseResult<String> saveAvConfig(@RequestBody CameraAvConfigSaveDTO dto) {
        EquipmentCameraEntity equipmentCamera;
        if (dto.getId() != null) {
            equipmentCamera = equipmentCameraService.getById(dto.getId());
        } else if (StringUtils.isNotBlank(dto.getDeviceId()) && StringUtils.isNotBlank(dto.getChannelId())) {
            equipmentCamera = equipmentCameraService.findByDeviceIdChannlId(dto.getDeviceId(), dto.getChannelId());
        } else if (StringUtils.isNotBlank(dto.getMacAddress())) {
            equipmentCamera = equipmentCameraService.getByMacAddress(dto.getMacAddress());
        } else {
            return ResponseResult.errorNoAlert("参数错误：请传入id或deviceId+channelId或MAC地址");
        }
        if (equipmentCamera == null) {
            return ResponseResult.error("设备不存在");
        }
        boolean changed = equipmentCameraAvConfigService.saveAvConfig(equipmentCamera, dto);
        gb28181InfoCacheComponent.evict(equipmentCamera.getMacAddress());
        return ResponseResult.success(changed ? "保存成功" : "配置未变化");
    }

    @GetMapping("/flip")
    @Operation(summary = "镜头翻转", description = "不传 videoAngle 时按当前值取反；传 videoAngle 时按绝对值设置，便于调用方幂等重试")
    public ResponseResult<String> flip(
            @Parameter(description = "设备主键ID") @RequestParam(required = false) Long id,
            @Parameter(description = "设备编码") @RequestParam(required = false) String deviceId,
            @Parameter(description = "通道编码") @RequestParam(required = false) String channelId,
            @Parameter(description = "MAC地址") @RequestParam(required = false) String macAddress,
            @Parameter(description = "目标翻转状态：0关闭/1开启；不传则取反") @RequestParam(required = false) Integer videoAngle) {
        EquipmentCameraEntity equipmentCamera = null;
        if (id != null) {
            equipmentCamera = equipmentCameraService.checkCameraPermission(id);
        } else if (deviceId != null && channelId != null) {
            equipmentCamera = equipmentCameraService.findByDeviceIdChannlId(deviceId, channelId);
        } else if (com.unicom.video_server.utils.StringUtils.isNotEmpty(macAddress)) { // MAC地址兜底查找设备信息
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
        // 指定目标值时按绝对值设置（幂等，便于调用方重试）；未指定时按当前值取反
        Integer newAngle;
        if (videoAngle != null) {
            if (videoAngle != 0 && videoAngle != 1) {
                return ResponseResult.errorNoAlert("videoAngle 仅支持 0（关闭）或 1（开启）");
            }
            newAngle = videoAngle;
        } else {
            newAngle = (equipmentCamera.getVideoAngle() == null || equipmentCamera.getVideoAngle() == 0) ? 1 : 0;
        }
        equipmentCamera.setVideoAngle(newAngle);
        boolean updated = equipmentCameraService.updateById(equipmentCamera);
        if (updated) {
            gb28181InfoCacheComponent.evict(equipmentCamera.getMacAddress());
        }
        return updated ? ResponseResult.success("翻转成功") : ResponseResult.error("翻转失败");
    }

    private boolean verifySign(String body, HttpServletRequest request, String uri) {
        String acceptAccessKey = request.getHeader("Accept-AccessKey");
        String acceptTime = request.getHeader("Accept-Time");
        String acceptNonce = request.getHeader("Accept-Nonce");
        String acceptSign = request.getHeader("Accept-Sign");
        String requestVersion = request.getHeader("Request-Version");
        if (StringUtils.isBlank(acceptAccessKey) || StringUtils.isBlank(acceptTime)
                || StringUtils.isBlank(acceptNonce) || StringUtils.isBlank(acceptSign)) {
            log.warn("签名参数不完整");
            return false;
        }
        if (!"1".equals(requestVersion)) {
            log.warn("Request-Version不正确");
            return false;
        }
        MeiTuanSecretVO secretVO = userMapper.getMeituanSecret("12");
        if (secretVO == null || StringUtils.isBlank(secretVO.getAppSecret())) {
            log.warn("获取密钥失败");
            return false;
        }
        String sk = secretVO.getAppSecret();
        String ak = secretVO.getAppId();
        String requestTime = acceptTime;
        String nonce = acceptNonce;
        String params = body;
        StringBuilder sb = new StringBuilder(1024);
        sb.append(ak).append("|").append(requestTime).append("|").append(uri);
        if (StringUtils.isNotBlank(nonce)) {
            sb.append("|").append(nonce);
        }
        HmacUtils hmac = new HmacUtils(HmacAlgorithms.HMAC_SHA_256, sb.toString());
        byte[] kDate = hmac.hmac(sk);
        byte[] messageType = DigestUtils.sha256(params);
        hmac = new HmacUtils(HmacAlgorithms.HMAC_SHA_256, kDate);
        String calculatedSign = hmac.hmacHex(messageType);
        if (calculatedSign.equals(acceptSign)) {
            return true;
        }
        log.warn("签名不匹配: calculated={}, received={}", calculatedSign, acceptSign);
        return false;
    }
    
    /**
     * 生成请求体的哈希值，用于防止重复请求
     */
    private String generateRequestHash(CbssOrderInfoDTO cbssOrderInfoDTO) {
        try {
            String requestBody = JSON.toJSONString(cbssOrderInfoDTO.getBody());
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] hashBytes = digest.digest(requestBody.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            log.error("生成请求哈希失败", e);
            return String.valueOf(System.currentTimeMillis());
        }
    }
}

