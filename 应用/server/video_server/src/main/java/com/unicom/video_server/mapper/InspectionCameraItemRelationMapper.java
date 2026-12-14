package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.entity.InspectionCameraItemRelationEntity;
import com.unicom.video_server.vo.InspectionCameraVO;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface InspectionCameraItemRelationMapper extends BaseMapper<InspectionCameraItemRelationEntity> {
    @Select("SELECT id FROM equipment_camera WHERE id = #{id} AND delete_status = 0 FOR UPDATE")
    Long lockCamera(@Param("id") Long id);

    @Delete("DELETE FROM inspection_camera_item_relation WHERE equipment_id = #{id} LIMIT 500")
    int deleteCameraBatch(@Param("id") Long id);

    IPage<InspectionCameraVO> pageCameras(Page<InspectionCameraVO> page,
            @Param("enterpriseId") Long enterpriseId, @Param("storeId") Long storeId,
            @Param("userId") Long userId, @Param("sharedIds") List<String> sharedIds);
}
