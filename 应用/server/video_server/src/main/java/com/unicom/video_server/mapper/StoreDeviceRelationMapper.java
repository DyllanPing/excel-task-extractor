package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.StoreDeviceRelationEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StoreDeviceRelationMapper extends BaseMapper<StoreDeviceRelationEntity> {

    /**
     * 当前有有效绑定设备的门店ID，供报表汇总生成 has_data=0 行使用。
     */
    @Select("SELECT DISTINCT sdr.store_id FROM store_device_relation sdr "
            + "INNER JOIN equipment_camera ec ON ec.id = sdr.equipment_id AND ec.delete_status = 0 "
            + "WHERE sdr.delete_status = 0")
    List<Long> selectStoreIdsWithDevices();
}
