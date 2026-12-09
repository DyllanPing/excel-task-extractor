package com.unicom.video_server.controller;

import com.unicom.handler.ServiceException;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.service.IdentityService;
import com.unicom.video_server.vo.UserInspectionRoleVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@Api(tags = "身份管理")
@RestController
@RequestMapping("/identity")
public class IdentityController {

    @Resource
    private IdentityService identityService;

    @GetMapping("/list")
    @Operation(summary = "获取当前用户所有身份列表")
    public ResponseResult<List<UserInspectionRoleVO>> list() {
        List<UserInspectionRoleVO> list = identityService.listIdentities();
        return ResponseResult.success(list);
    }

    @GetMapping("/ownerList")
    @Operation(summary = "获取当前用户巡店管理员身份列表")
    public ResponseResult<List<UserInspectionRoleVO>> ownerList() {
        List<UserInspectionRoleVO> list = identityService.listAdminIdentities();
        return ResponseResult.success(list);
    }

    @PostMapping("/switch")
    @Operation(summary = "切换当前身份")
    public ResponseResult<UserInspectionRoleVO> switchIdentity(@RequestBody Map<String, Long> body) {
        Long roleRecordId = body.get("roleRecordId");
        if (roleRecordId == null) {
            throw new ServiceException("roleRecordId不能为空");
        }
        UserInspectionRoleVO vo = identityService.switchIdentity(roleRecordId);
        return ResponseResult.success(vo);
    }

    @GetMapping("/checkStoreSwitch")
    @Operation(summary = "校验门店员工切换门店是否有未处理工单")
    public ResponseResult<Boolean> checkStoreSwitch(@RequestParam Long storeId,
                                                     @RequestParam(required = false) Long userId) {
        if (userId == null) {
            throw new ServiceException("用户ID不能为空");
        }
        boolean canSwitch = identityService.checkStoreSwitch(userId, storeId);
        return ResponseResult.success(canSwitch);
    }
}
