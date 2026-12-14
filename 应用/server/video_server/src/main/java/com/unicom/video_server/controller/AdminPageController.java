package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.RegionVO;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.EscapeUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.PageDeviceDTO;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.HomePageService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.vo.*;
import com.unicom.video_server.utils.ExcelUtil;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;


/**
 * PC端 首页
 */
@RestController
@RequestMapping("/admin")
@Api(tags = "admin页面接口")
@Slf4j
public class AdminPageController {
    @Resource
    private HomePageService homePageService;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private ResourcePackageService resourcePackageService;

    @Resource
    private RegionService regionService;

    @Resource
    private UserService userService;

    /**
     * PC端首页点击进来 查询数据
     *
     * @return all  on  off  rate
     */
    @GetMapping(value = "/getDeviceCount")
    @Operation(summary = "查询设备在线、离线、离线率")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<DeviceCountVO> getDeviceCount() {
        DeviceCountVO deviceVO = homePageService.queryVideoEquipmentCount();
        return ResponseResult.success(deviceVO);
    }

    /**
     * 今日告警数据统计
     *
     * @return 按照算法类型统计告警数据
     */
    @GetMapping(value = "/getAlarmCount")
    @Operation(summary = "今日告警数据统计")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<List<AlarmCountVO>> getAlarmCount() {
        List<AlarmCountVO> alarmCount = homePageService.getAlarmCount();
        return ResponseResult.success(alarmCount);
    }

    /**
     * 用户资源包信息统计
     *
     * @return 用户资源包信息统计
     */
    @GetMapping(value = "/getUserResourceCount")
    @Operation(summary = "用户资源包信息统计")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<UserResourceVO> getUserResourceCount() {
        UserResourceVO userResourceCount = homePageService.getUserResourceCount();
        return ResponseResult.success(userResourceCount);

    }

    /**
     * 市级各区域用户资源包信息统计
     *
     * @return 各区域用户资源包信息统计
     */
    @GetMapping(value = "/getRegionResourceCount")
    @Operation(summary = "市级各区域用户资源包信息统计")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<List<RegionUserResourceVO>> getRegionUserResourceCount() {
        List<RegionUserResourceVO> regionUserResourceCount = homePageService.getCityCount();
        return ResponseResult.success(regionUserResourceCount);

    }

    /**
     * 每周用户资源包信息统计展示
     *
     * @return 每周用户资源包信息统计展示
     */
    @GetMapping(value = "/showWeekResourceCount")
    @Operation(summary = "每周用户资源包信息统计展示")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<List<WeekUserResourceVO>> showWeekResourceCount() {
        List<WeekUserResourceVO> re = homePageService.showWeekResourceCount();
        return ResponseResult.success(re);

    }

    /**
     * 区县级各区域用户资源包信息统计
     *
     * @return 各区域用户资源包信息统计
     */
    @GetMapping(value = "/getCountryRegionResourceCount")
    @Operation(summary = "区县级各区域用户资源包信息统计")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<List<RegionUserResourceVO>> getCountryRegionUserResourceCount(
            @Parameter(description = "区域ID", required = true) @RequestParam String regionCode) {
        List<RegionUserResourceVO> regionUserResourceCount = homePageService.getRegionCount(regionCode);
        return ResponseResult.success(regionUserResourceCount);
    }

    /**
     * 视频设备分页查询
     */
    @PostMapping(value = "/pageDevice")
    @Operation(summary = "视频设备列表查询")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<IPage<PageDeviceVO>> pageDevice(@javax.validation.Valid @RequestBody PageDeviceDTO pageDeviceDTO) {
        IPage<PageDeviceVO> pageDevice = equipmentCameraService.pageDevice(pageDeviceDTO);
        return ResponseResult.success(pageDevice);
    }

    @PostMapping(value = "/exportDevice")
    @Operation(summary = "视频设备列表导出")
    @ApiResponse(responseCode = "200", description = "success")
    public void exportDevice(@javax.validation.Valid @RequestBody PageDeviceDTO pageDeviceDTO, HttpServletResponse response) throws IOException {
        List<PageDeviceVO> deviceList = equipmentCameraService.listDeviceForExport(pageDeviceDTO);
        List<PageDeviceExportVO> exportList = new ArrayList<>();
        if (deviceList != null && !deviceList.isEmpty()) {
            for (PageDeviceVO vo : deviceList) {
                String onlineStatus = getOnlineStatusDesc(vo.getOnline());
                String pushMclzStatus = vo.getPushMclz() != null && vo.getPushMclz() ? "是" : "否";
                String pushStatusDesc = vo.getMclzPushStatus() != null && vo.getMclzPushStatus() == 1 ? "已推送" : "未推送";
                String taoBaoStatus = vo.getTaobaoPushStatus() != null && vo.getTaobaoPushStatus() == 1 ? "已推送" : "未推送";
                String meiTuanStatus = vo.getMeituanPushStatus() != null && vo.getMeituanPushStatus() == 1 ? "已推送" : "未推送";
                String regionName = vo.getDeviceDept();
                exportList.add(PageDeviceExportVO.convertToExportVO(vo, onlineStatus, regionName, pushMclzStatus, pushStatusDesc, taoBaoStatus, meiTuanStatus));
            }
        }
        ExcelUtil.exportSimpleExcel(response, exportList, PageDeviceExportVO.class, "视频设备列表", "设备列表");
    }

    private String getOnlineStatusDesc(Integer online) {
        if (online == null) {
            return "未知";
        }
        switch (online) {
            case 0: return "离线";
            case 1: return "在线";
            case 2: return "未注册";
            case 4: return "未注册(已获取配置)";
            default: return "未知";
        }
    }


    /**
     * 算法资源分页查询
     */
    @GetMapping(value = "/pageAlgorithm")
    @Operation(summary = "资源包分页查询")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<IPage<PageResourceVO>> pageAlgorithm(@Parameter(description = "页数", required = true) @RequestParam Integer pageNum,
                                                               @Parameter(description = "尺寸", required = true) @RequestParam Integer pageSize,
                                                               @Parameter(description = "资源包信息") @RequestParam(required = false) String resourceName,
                                                               @Parameter(description = "下单开始时间") @RequestParam(required = false) String orderStart,
                                                               @Parameter(description = "下单结束时间") @RequestParam(required = false) String orderEnd,
                                                               @Parameter(description = "用户账号") @RequestParam(required = false) String username,
                                                               @Parameter(description = "宽带账号") @RequestParam(required = false) String serialNumber,
                                                               @Parameter(description = "资源包ID(模糊查询)") @RequestParam(required = false) String resourceId,
                                                               @Parameter(description = "资源包类型：1-云存储，2-AI算法，3-平台推送") @RequestParam(required = false) Integer resourceType,
                                                               @Parameter(description = "下单来源：1普通CBSS，2云网小微") @RequestParam(required = false) String orderSource) {

        IPage<PageResourceVO> pageCloud = resourcePackageService.pageAlgorithm(pageNum, pageSize,
                resourceName!=null?EscapeUtil.escapeChar(resourceName):null,
                orderStart, orderEnd,
                username!=null?EscapeUtil.escapeChar(username):null,
                serialNumber,
                resourceId!=null?EscapeUtil.escapeChar(resourceId):null,
                resourceType, orderSource);
        return ResponseResult.success(pageCloud);
    }

    /**
     * 算法资源统计信息
     */
    @GetMapping(value = "/getAlgorithmData")
    @Operation(summary = "资源包统计信息")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<ResourceDataVO> getAlgorithmData(@Parameter(description = "资源包信息") @RequestParam(required = false) String resourceName,
                                                           @Parameter(description = "下单开始时间") @RequestParam(required = false) String orderStart,
                                                           @Parameter(description = "下单结束时间") @RequestParam(required = false) String orderEnd,
                                                           @Parameter(description = "用户账号") @RequestParam(required = false) String username,
                                                           @Parameter(description = "宽带账号") @RequestParam(required = false) String serialNumber,
                                                           @Parameter(description = "资源包ID(模糊查询)") @RequestParam(required = false) String resourceId) {
        ResourceDataVO cloudDataVO = resourcePackageService.getAlgorithmData(resourceName!=null?EscapeUtil.escapeChar(resourceName):null,
                orderStart, orderEnd,
                username!=null?EscapeUtil.escapeChar(username):null,
                serialNumber,
                resourceId!=null?EscapeUtil.escapeChar(resourceId):null);
        if(cloudDataVO == null){
            cloudDataVO = new ResourceDataVO(0,0,0,0);
        }
        return ResponseResult.success(cloudDataVO);
    }

    @GetMapping(value = "/getUserByRegion")
    @Operation(summary = "根据区域组织获得用户叶子节点")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<List<RegionVO>> getUser(String regionId) {
        return ResponseResult.success(regionService.getUserByRegion(regionId));
    }

    @PostMapping(value = "/addResourcePackage")
    @Operation(summary = "admin手动下发资源包")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<String> addResourcePackage(@RequestBody AddResourceVO addResourceVO){
        if(!SessionUserUtils.isAdmin()){
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }
        try {
            //这个功能暂时只给admin开放，不考虑是否越权的问题
            resourcePackageService.adminAddResourcePackage(addResourceVO);
            return ResponseResult.success("下发成功");
        }catch (RuntimeException e){
            log.error(e.getMessage(),e);
            return ResponseResult.error(e.getMessage());
        }


    }


    @GetMapping(value = "/resourceInfoDict")
    @Operation(summary = "admin手动下发资源包字典值")
    public ResponseResult<Map<String,Object>> resourceInfoDict(){
        Map<String,Object> resultMap = new HashMap<>();
        resultMap.put("cloudDays", resourcePackageService.getCloudDays());
        resultMap.put("scenes",resourcePackageService.getResourceScenes());
        resultMap.put("productTypes", resourcePackageService.getProductTypeOptions());
        return ResponseResult.success(resultMap);
    }

    @GetMapping(value = "/judgeUserExist")
    @Operation(summary = "判断用户是否存在")
    public ResponseResult<Boolean> judgeUserExist(@RequestParam("username") String username){
        if(!SessionUserUtils.isAdmin()){
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }
        UserEntity user = userService.getByUsername(AesEncryptUtil.aesEncrypt(username));
        if(user == null){
            return ResponseResult.success(false);
        }else {
            return ResponseResult.success(true);
        }
    }

}
