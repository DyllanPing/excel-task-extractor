package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.EnterpriseEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface EnterpriseMapper extends BaseMapper<EnterpriseEntity> {
    @Select("SELECT id FROM sys_user WHERE id = #{id} AND delete_status = 0 FOR UPDATE")
    Long lockUser(@Param("id") Long id);

    @Select("SELECT id FROM enterprise WHERE id = #{id} AND delete_status = 0 AND status = 1 FOR UPDATE")
    Long lockEnterprise(@Param("id") Long id);
}
