package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.PushConfigQueryDTO;
import com.unicom.video_server.dto.PushConfigUpdateDTO;
import com.unicom.video_server.service.SupervisorAlarmService;
import com.unicom.video_server.vo.PushConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 推送方式配置Controller
 */
@RestController
@RequestMapping("/admin/push-config")
public class AlarmPushConfigController {

    @Resource
    private SupervisorAlarmService supervisorAlarmService;

    @GetMapping("/page")
    @Operation(summary = "推送方式配置分页列表")
    public ResponseResult<IPage<PushConfigVO>> page(PushConfigQueryDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        return ResponseResult.success(supervisorAlarmService.pagePushConfig(dto, currentUser));
    }

    @PostMapping("/updatePushMethod")
    @Operation(summary = "变更推送方式")
    public ResponseResult<String> updatePushMethod(@Valid @RequestBody PushConfigUpdateDTO dto) {
        UserInfo currentUser = SessionUserUtils.getUser();
        supervisorAlarmService.updatePushMethod(dto, currentUser);
        return ResponseResult.success("推送方式变更成功");
    }
}
