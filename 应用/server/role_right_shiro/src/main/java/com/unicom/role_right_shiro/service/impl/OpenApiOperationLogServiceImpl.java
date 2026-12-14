package com.unicom.role_right_shiro.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.role_right_shiro.entity.OpenApiOperationLogEntity;
import com.unicom.role_right_shiro.mapper.OpenApiOperationLogMapper;
import com.unicom.role_right_shiro.service.OpenApiOperationLogService;
import org.springframework.stereotype.Service;

@Service
public class OpenApiOperationLogServiceImpl extends ServiceImpl<OpenApiOperationLogMapper, OpenApiOperationLogEntity> implements OpenApiOperationLogService {
}