package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.role_right_shiro.entity.OperationEntity;
import com.unicom.role_right_shiro.service.OperationService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.LogVO;
import com.unicom.utils.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping("/operationLog")
@Slf4j
public class OperationLogController {

    @Resource
    private OperationService operationService;

    @PostMapping("/page")
    public ResponseResult<IPage<OperationEntity>> operationLogPage(@RequestBody LogVO logVO){
        if(!SessionUserUtils.isAdmin()){
            return ResponseResult.error("无权限");
        }
        return ResponseResult.success(operationService.operationLogPage(logVO));

    }
}
