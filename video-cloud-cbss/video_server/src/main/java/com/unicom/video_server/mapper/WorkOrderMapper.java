package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.WorkOrderEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface WorkOrderMapper extends BaseMapper<WorkOrderEntity> {
    @Select("SELECT * FROM work_order WHERE id=#{id} AND delete_status=0 FOR UPDATE")
    WorkOrderEntity selectForUpdate(@Param("id") Long id);
}
