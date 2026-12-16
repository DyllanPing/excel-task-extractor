package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.EnterpriseDeviceShareEntity;
import org.apache.ibatis.annotations.*;

@Mapper
public interface EnterpriseDeviceShareMapper extends BaseMapper<EnterpriseDeviceShareEntity> {
    @Select("SELECT id,name,status,delete_status FROM enterprise WHERE id=#{ownerId}")
    com.unicom.video_server.entity.EnterpriseEntity findOwnerEnterprise(@Param("ownerId") Long ownerId);

    @Select("SELECT COUNT(1) FROM store s JOIN store_device_relation r ON r.store_id=s.id "
            + "WHERE s.enterprise_id=#{enterpriseId} AND s.delete_status=0 AND r.delete_status=0 "
            + "AND r.equipment_id=#{equipmentId}")
    int countEnterpriseDevice(@Param("enterpriseId") Long enterpriseId, @Param("equipmentId") Long equipmentId);
    // 显式恢复软删除行，唯一键保证一设备一行；所有写操作先锁设备，次数不被覆盖。
    @Insert("INSERT INTO enterprise_device_shares(equipment_id,creator,view_number,delete_status,create_time,update_time) "
            + "VALUES(#{equipmentId},#{creator},0,0,NOW(),NOW()) ON DUPLICATE KEY UPDATE "
            + "creator=VALUES(creator),delete_status=0,update_time=NOW()")
    int openShare(@Param("equipmentId") Long equipmentId, @Param("creator") Long creator);

    @Update("UPDATE enterprise_device_shares SET delete_status=1,update_time=NOW() "
            + "WHERE equipment_id=#{equipmentId} AND delete_status=0")
    int closeShare(@Param("equipmentId") Long equipmentId);

    @Select("SELECT id,equipment_id,creator,view_number,delete_status,create_time,update_time "
            + "FROM enterprise_device_shares WHERE equipment_id=#{equipmentId} AND delete_status=0")
    EnterpriseDeviceShareEntity findActive(@Param("equipmentId") Long equipmentId);

    @Update("UPDATE enterprise_device_shares s JOIN equipment_camera e ON e.id=s.equipment_id "
            + "SET s.view_number=s.view_number+1,s.update_time=NOW() "
            + "WHERE s.equipment_id=#{equipmentId} AND s.delete_status=0 AND e.delete_status=0 "
            + "AND e.share_status=1 AND BINARY e.share_token=BINARY #{token}")
    int incrementViews(@Param("equipmentId") Long equipmentId, @Param("token") String token);
}
