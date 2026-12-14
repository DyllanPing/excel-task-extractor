package com.unicom.role_right_shiro.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.role_right_shiro.entity.OperationEntity;
import com.unicom.role_right_shiro.vo.LogVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OperationMapper extends BaseMapper<OperationEntity> {

    IPage<OperationEntity> operationLogPage(@Param("page")IPage<LogVO> page,
                                            @Param("logVO") LogVO logVO);
}
