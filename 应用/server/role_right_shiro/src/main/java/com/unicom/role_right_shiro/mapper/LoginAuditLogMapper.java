package com.unicom.role_right_shiro.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.role_right_shiro.entity.LoginAuditLogEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LoginAuditLogMapper extends BaseMapper<LoginAuditLogEntity> {
}
