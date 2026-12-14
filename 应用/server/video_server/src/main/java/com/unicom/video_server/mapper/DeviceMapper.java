package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.dto.DevicePointsDTO;
import com.unicom.video_server.entity.DeviceEntity;
import com.unicom.video_server.po.CbssUserInfoPO;
import org.apache.ibatis.annotations.Select;

import java.util.List;


public interface DeviceMapper extends BaseMapper<DeviceEntity> {

    @Select("SELECT d.device_id ,ac.points FROM devices d\n" +
            "LEFT JOIN equipment_camera ec on d.device_id = ec.channel_id \n" +
            "LEFT JOIN ai_device_config ac ON ec.id = ac.equipment_id\n" +
            "LEFT JOIN ai_algorithm aa on aa.id = ac.algorithm_id \n" +
            "WHERE ec.delete_status = 0 and aa.algorithm_code = 'people_counting' and aa.delete_status = 0;")
    List<DevicePointsDTO> getPoints();


}
