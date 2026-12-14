package com.unicom.video_server.controller;

import com.alibaba.fastjson.JSONObject;
import com.unicom.video_server.dto.ElemePushDetailResp;
import com.unicom.video_server.dto.SetVideoStatusDTO;
import com.unicom.video_server.dto.SyncElemeDeviceDTO;
import com.unicom.video_server.dto.SyncShopVideoDTO;
import com.unicom.video_server.service.ElemeService;
import com.unicom.utils.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@Slf4j
@RestController
@RequestMapping("/api/eleme")
public class ElemeController {

    @Resource
    private ElemeService elemeService;

    @GetMapping("/validateShopVideoStatus")
    public ResponseResult<Boolean> validateShopVideoStatus(@RequestParam String licenseNo) {
        try {
            boolean result = elemeService.validateShopVideoStatus(licenseNo);
            return ResponseResult.success(result);
        } catch (Exception e) {
            log.error("查询门店是否入驻失败, licenseNo: {}, error: {}", licenseNo, e.getMessage(), e);
            return ResponseResult.error("查询门店是否入驻失败: " + e.getMessage());
        }
    }

    @PostMapping("/syncShopVideoDevices")
    public ResponseResult<JSONObject> syncShopVideoDevices(@RequestBody SyncElemeDeviceDTO dto) {
        try {
            dto.setIsExpired(false);
            if(dto.getSubType()==null || dto.getSubType().equals("")){
                dto.setSubType("0");
            }
            JSONObject result = elemeService.syncShopVideoDevices(dto);
            return ResponseResult.success(result);
        } catch (Exception e) {
            log.error("同步设备信息失败, error: {}", e.getMessage(), e);
            return ResponseResult.error("同步设备信息失败: " + e.getMessage());
        }
    }

    @PostMapping("/setVideoStatus")
    public ResponseResult<JSONObject> setVideoStatus(@RequestBody SetVideoStatusDTO setVideoStatusDTO) {
        try {
            JSONObject result = elemeService.setVideoStatus(setVideoStatusDTO);
            return ResponseResult.success(result);
        } catch (Exception e) {
            log.error("变更设备状态失败, error: {}", e.getMessage(), e);
            return ResponseResult.error("变更设备状态失败: " + e.getMessage());
        }
    }

    @GetMapping("/elemePushDetail")
    public ResponseResult<ElemePushDetailResp> getElemePushDetail(@RequestParam Long equipmentId) {
        try {
            ElemePushDetailResp detail = elemeService.getElemePushDetail(equipmentId);
            if (detail == null) {
                return ResponseResult.error("设备不存在或无推送记录");
            }
            return ResponseResult.success(detail);
        } catch (Exception e) {
            log.error("查询淘宝推送详情失败, equipmentId: {}, error: {}", equipmentId, e.getMessage(), e);
            return ResponseResult.error("查询淘宝推送详情失败: " + e.getMessage());
        }
    }
}
