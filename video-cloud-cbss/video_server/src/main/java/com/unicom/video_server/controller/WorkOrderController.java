package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.WorkOrderAuditDTO;
import com.unicom.video_server.dto.WorkOrderSaveDTO;
import com.unicom.video_server.dto.WorkOrderSubmitDTO;
import com.unicom.video_server.entity.UserInspectionRoleEntity;
import com.unicom.video_server.enums.InspectionRoleEnum;
import com.unicom.video_server.mapper.UserInspectionRoleMapper;
import com.unicom.video_server.service.WorkOrderService;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.WorkOrderDetailVO;
import com.unicom.video_server.vo.WorkOrderVO;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Api(tags = "工单管理")
@RestController
@RequestMapping("/workOrder")
public class WorkOrderController {

    @Resource
    private WorkOrderService workOrderService;

    @Resource
    private UserInspectionRoleMapper userInspectionRoleMapper;

    @Resource
    private com.unicom.role_right_shiro.mapper.UserMapper userMapper;

    @GetMapping("/page")
    @Operation(summary = "工单列表")
    public ResponseResult<Page<WorkOrderVO>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                                   @RequestParam(defaultValue = "10") Integer pageSize,
                                                   @RequestParam(required = false) String status) {
        String role = SessionRoleUtils.getCurrentRole();
        Long enterpriseId = SessionRoleUtils.getCurrentEnterpriseId();
        Long assigneeId = null;
        Long creatorId = null;
        if ("store_manager".equals(role)) {
            // 门店员工只看指派给自己的工单
            assigneeId = SessionUserUtils.getUser().getId();
        } else if ("inspector".equals(role)) {
            // 巡检员只看自己创建的工单
            creatorId = SessionUserUtils.getUser().getId();
        }
        // 按企业隔离数据
        Page<WorkOrderVO> page = workOrderService.page(pageNum, pageSize, status, enterpriseId, assigneeId, creatorId);
        return ResponseResult.success(page);
    }

    @GetMapping("/detail")
    @Operation(summary = "工单详情")
    public ResponseResult<WorkOrderDetailVO> detail(@RequestParam Long id) {
        return ResponseResult.success(workOrderService.detail(id));
    }

    @GetMapping("/pendingCount")
    @Operation(summary = "当前身份待流转工单数量，用于列表横幅")
    public ResponseResult<Integer> pendingCount() {
        return ResponseResult.success(workOrderService.pendingCount());
    }

    @PostMapping("/save")
    @Operation(summary = "新建工单")
    public ResponseResult<WorkOrderVO> save(@Validated @RequestBody WorkOrderSaveDTO dto) {
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(workOrderService.save(dto, user));
    }

    @PostMapping("/batchSave")
    @Operation(summary = "批量新建工单")
    public ResponseResult<List<WorkOrderVO>> batchSave(@Validated @RequestBody List<WorkOrderSaveDTO> dtos) {
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(workOrderService.batchSave(dtos, user));
    }

    @PostMapping("/assign")
    @Operation(summary = "指派责任人")
    public ResponseResult<String> assign(@RequestBody Map<String, Long> body) {
        Long id = body.get("id");
        Long assigneeId = body.get("assigneeId");
        if (id == null || assigneeId == null) {
            throw new com.unicom.handler.ServiceException("id和assigneeId不能为空");
        }
        UserInfo user = SessionUserUtils.getUser();
        workOrderService.assign(id, assigneeId, user);
        return ResponseResult.success("指派成功");
    }

    @PostMapping("/reassign")
    @Operation(summary = "改派责任人")
    public ResponseResult<String> reassign(@javax.validation.Valid @RequestBody com.unicom.video_server.dto.WorkOrderReassignDTO dto) {
        workOrderService.reassign(dto.getId(), dto.getAssigneeId(), SessionUserUtils.getUser());
        return ResponseResult.success("改派成功");
    }

    @PostMapping("/start")
    @Operation(summary = "开始处理")
    public ResponseResult<String> start(@RequestBody Map<String, Long> body) {
        Long id = body.get("id");
        UserInfo user = SessionUserUtils.getUser();
        workOrderService.start(id, user);
        return ResponseResult.success("开始处理成功");
    }

    @PostMapping("/submit")
    @Operation(summary = "提交整改")
    public ResponseResult<String> submit(@Validated @RequestBody WorkOrderSubmitDTO dto) {
        UserInfo user = SessionUserUtils.getUser();
        workOrderService.submit(dto, user);
        return ResponseResult.success("提交整改成功");
    }

    @PostMapping("/approve")
    @Operation(summary = "验收通过")
    public ResponseResult<String> approve(@RequestBody WorkOrderAuditDTO dto) {
        UserInfo user = SessionUserUtils.getUser();
        workOrderService.approve(dto.getId(), user);
        return ResponseResult.success("验收通过");
    }

    @PostMapping("/reject")
    @Operation(summary = "验收退回")
    public ResponseResult<String> reject(@Validated @RequestBody WorkOrderAuditDTO dto) {
        UserInfo user = SessionUserUtils.getUser();
        workOrderService.reject(dto, user);
        return ResponseResult.success("已退回");
    }

    @GetMapping("/assignableUsers")
    @Operation(summary = "某门店可选责任人(门店员工)")
    public ResponseResult<List<java.util.Map<String, Object>>> assignableUsers(@RequestParam Long storeId) {
        List<UserInspectionRoleEntity> roles = userInspectionRoleMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserInspectionRoleEntity>()
                        .eq(UserInspectionRoleEntity::getStoreId, storeId)
                        .eq(UserInspectionRoleEntity::getInspectionRole, InspectionRoleEnum.STORE_MANAGER.getCode()));
        List<Long> userIds = roles.stream().map(UserInspectionRoleEntity::getUserId).collect(Collectors.toList());
        if (userIds.isEmpty()) {
            return ResponseResult.success(new ArrayList<>());
        }
        List<UserEntity> users = userMapper.selectBatchIds(userIds);
        List<java.util.Map<String, Object>> infos = users.stream().map(u -> {
            java.util.Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", String.valueOf(u.getId()));
            try {
                map.put("username", AesEncryptUtil.aesDecrypt(u.getUsername()));
            } catch (Exception ignored) {
                map.put("username", u.getUsername());
            }
            map.put("realName", u.getRealName());
            return map;
        }).collect(Collectors.toList());
        return ResponseResult.success(infos);
    }
}
