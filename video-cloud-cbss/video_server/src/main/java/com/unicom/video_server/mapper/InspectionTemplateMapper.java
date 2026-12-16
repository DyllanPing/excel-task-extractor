package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.InspectionTemplateEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InspectionTemplateMapper extends BaseMapper<InspectionTemplateEntity> {
    @Select("SELECT id, name, industry, is_current, is_default, score_version, enterprise_id, delete_status, create_time, update_time FROM inspection_template WHERE id = #{id} AND delete_status = 0 FOR UPDATE")
    InspectionTemplateEntity lockById(@Param("id") Long id);
}
