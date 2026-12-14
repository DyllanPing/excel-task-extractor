package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.service.SupervisorAlarmService;
import com.unicom.video_server.vo.SupervisorAlarmVO;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;

/**
 * 管理员/地市AI预警管理Controller
 */
@RestController
@RequestMapping("/supervisor/warning")
public class SupervisorWarningController {

    @Resource
    private SupervisorAlarmService supervisorAlarmService;

    @GetMapping("/page")
    @Operation(summary = "AI预警分页列表")
    public ResponseResult<IPage<SupervisorAlarmVO>> page(SupervisorAlarmQueryDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        return ResponseResult.success(supervisorAlarmService.pageSupervisorAlarm(dto, currentUser));
    }

    @PostMapping("/push")
    @Operation(summary = "手动推送预警")
    public ResponseResult<String> push(@Valid @RequestBody SupervisorAlarmPushDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        supervisorAlarmService.pushAlarm(dto, currentUser);
        return ResponseResult.success("推送成功");
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除预警并同步市监局")
    public ResponseResult<String> delete(@Valid @RequestBody SupervisorAlarmDeleteDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        supervisorAlarmService.deleteAlarm(dto, currentUser);
        return ResponseResult.success("删除成功");
    }

    @PostMapping("/retryPush")
    @Operation(summary = "重新推送预警")
    public ResponseResult<String> retryPush(@Valid @RequestBody SupervisorAlarmRetryDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        supervisorAlarmService.retryPush(dto, currentUser);
        return ResponseResult.success("重新推送已触发");
    }

    @PostMapping("/retryDeleteSync")
    @Operation(summary = "重新同步删除")
    public ResponseResult<String> retryDeleteSync(@Valid @RequestBody SupervisorAlarmRetryDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        supervisorAlarmService.retryDeleteSync(dto, currentUser);
        return ResponseResult.success("重新删除同步已触发");
    }

    @GetMapping("/export")
    @Operation(summary = "导出AI预警Excel")
    public void export(SupervisorAlarmQueryDTO dto, HttpServletResponse response) {
        UserInfo currentUser = SessionUserUtils.getUser();
        supervisorAlarmService.exportAlarm(dto, response, currentUser);
    }
}
