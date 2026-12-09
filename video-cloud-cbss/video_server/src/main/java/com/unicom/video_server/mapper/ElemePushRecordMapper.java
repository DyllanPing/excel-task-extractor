package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.ElemePushRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ElemePushRecordMapper extends BaseMapper<ElemePushRecord> {

    @Update("UPDATE mclz_eleme_push_record SET delete_status = 1, delete_method = #{deleteMethod}, update_time = NOW() WHERE equipment_id = #{equipmentId} AND delete_status = 0")
    int logicDeleteByEquipmentId(@Param("equipmentId") Long equipmentId, @Param("deleteMethod") Integer deleteMethod);

    @Update("UPDATE mclz_eleme_push_record SET delete_status = 0, delete_method = 0, push_status = 1, update_time = NOW() WHERE equipment_id = #{equipmentId} AND delete_status = 1 AND delete_method = 1")
    int restoreByEquipmentId(@Param("equipmentId") Long equipmentId);

    @Select("SELECT * from mclz_eleme_push_record WHERE equipment_id = #{equipmentId} and delete_status = 0 and operate_type = 1 ORDER BY id DESC\n" +
            "LIMIT 1")
    ElemePushRecord getPushLic(@Param("equipmentId") Long equipmentId);

    @Select("SELECT * from mclz_eleme_push_record WHERE equipment_id = #{equipmentId} and operate_type = 1 ORDER BY id DESC\n" +
            "LIMIT 1")
    ElemePushRecord getPushLicIncludeDeleted(@Param("equipmentId") Long equipmentId);

}
