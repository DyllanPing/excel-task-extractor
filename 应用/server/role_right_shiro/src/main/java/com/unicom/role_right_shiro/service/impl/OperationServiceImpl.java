package com.unicom.role_right_shiro.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.role_right_shiro.entity.OperationEntity;
import com.unicom.role_right_shiro.mapper.OperationMapper;
import com.unicom.role_right_shiro.service.OperationService;
import com.unicom.role_right_shiro.vo.LogVO;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;


@Service
public class OperationServiceImpl extends ServiceImpl<OperationMapper, OperationEntity> implements OperationService {

    @Resource
    private OperationMapper operationMapper;

    @Override
    public IPage<OperationEntity> operationLogPage(LogVO logVO) {
        IPage<LogVO> logVOIPage = new Page<>(logVO.getPageNum(),logVO.getPageSize());
        return operationMapper.operationLogPage(logVOIPage,logVO);
    }
}
