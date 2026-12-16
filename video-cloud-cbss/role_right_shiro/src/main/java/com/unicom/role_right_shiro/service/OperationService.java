package com.unicom.role_right_shiro.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.role_right_shiro.entity.OperationEntity;
import com.unicom.role_right_shiro.vo.LogVO;


public interface OperationService extends IService<OperationEntity> {

    IPage<OperationEntity> operationLogPage(LogVO logVO);
}
