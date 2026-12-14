package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.service.AiAlarmInfoService;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.vo.AiAlarmInfoVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/alarm")
@Api(tags = "预警")
@Slf4j
public class AlarmController {
    @Resource
    private AiAlarmInfoService aiAlarmInfoService;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @GetMapping("/pageEquipmentAi")
    @Operation(summary = "AI预警分页查询", description = "移动端-ai检测-ai预警-分页查询")
    public ResponseResult<IPage<AiAlarmInfoVO>> pageEquipmentAiAlarm(
            @Parameter(description = "设备id") @RequestParam("equipmentId") Long equipmentId,
            @Parameter(description = "分页页数") @RequestParam("pageNum") Integer pageNum,
            @Parameter(description = "分页大小") @RequestParam("pageSize") Integer pageSize,
            @Parameter(description = "算法id,传0查所有预警类型") @RequestParam(value = "algorithmId") Integer algorithmId,
            @Parameter(description = "查询开始时间") @RequestParam(value = "startTime", required = false) String startTime,
            @Parameter(description = "查询结束时间") @RequestParam(value = "endTime", required = false) String endTime
    ) {
        //权限校验
        equipmentCameraService.checkCameraPermission(equipmentId);
        return ResponseResult.success(aiAlarmInfoService.pageEquipmentAiAlarm(equipmentId.toString(), pageNum, pageSize, algorithmId, startTime, endTime));
    }

    @PostMapping("/misreport")
    @Operation(summary = "误报")
    public ResponseResult<String> misreport(@Parameter(description = "告警信息id") @RequestParam Integer aiAlarmInfoId) {
        //权限校验
        UserInfo user = SessionUserUtils.getUser();
        AiAlarmInfoEntity aiAlarmInfoEntity = aiAlarmInfoService.getById(aiAlarmInfoId);
        if (aiAlarmInfoEntity == null || (!user.getId().equals(aiAlarmInfoEntity.getUserId()))) {
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }

        boolean update = aiAlarmInfoService.lambdaUpdate()
                .eq(AiAlarmInfoEntity::getId, aiAlarmInfoId)
                .set(AiAlarmInfoEntity::isMisreport, true)
                .update();
        return update ? ResponseResult.success("操作成功") : ResponseResult.error("操作失败");
    }

    @GetMapping("/page")
    @Operation(summary = "某用户的智能预警分页查询", description = "pc端-智能预警-分页查询")
    public ResponseResult<IPage<AiAlarmInfoVO>> pageUserAlarm(
            @Parameter(description = "分页页数") @RequestParam("pageNum") Integer pageNum,
            @Parameter(description = "分页大小") @RequestParam("pageSize") Integer pageSize,
            @Parameter(description = "算法id，传0查所有预警类型") @RequestParam(value = "algorithmId") Integer algorithmId,
            @Parameter(description = "查询开始时间") @RequestParam(value = "startTime", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @Parameter(description = "查询结束时间") @RequestParam(value = "endTime", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @Parameter(description = "模糊查询设备名称") @RequestParam(value = "equipmentName", required = false) String equipmentName
    ) {
        //权限校验
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(aiAlarmInfoService.pageUserAlarm(user.getId(), pageNum, pageSize, algorithmId, startTime, endTime, equipmentName));
    }
}
