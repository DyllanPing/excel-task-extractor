package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.AnnouncementEntity;
import org.apache.ibatis.annotations.*;

@Mapper
public interface AnnouncementMapper extends BaseMapper<AnnouncementEntity> {
    @Select("SELECT id, version, release_date, summary, content, publish_status, public_preview_enabled, preview_start_time, create_user, create_time, update_user, update_time FROM announcement WHERE id=#{id} FOR UPDATE")
    AnnouncementEntity lockById(@Param("id") Long id);

    @Select("SELECT COUNT(1) FROM announcement_confirmation WHERE user_id=#{userId} AND version=#{version}")
    int countConfirmation(@Param("userId") Long userId, @Param("version") String version);

    // Unique user/version key handles competing confirmations without swallowing other insert failures.
    @Insert("INSERT INTO announcement_confirmation(user_id, version, confirm_time) VALUES(#{userId}, #{version}, CURRENT_TIMESTAMP) ON DUPLICATE KEY UPDATE user_id=user_id")
    int confirm(@Param("userId") Long userId, @Param("version") String version);

    @Select("SELECT enabled FROM announcement_carousel_setting WHERE id=1")
    Boolean getCarousel();

    @Update("UPDATE announcement_carousel_setting SET enabled=#{enabled}, update_user=#{userId}, update_time=CURRENT_TIMESTAMP WHERE id=1")
    int setCarousel(@Param("enabled") Boolean enabled, @Param("userId") Long userId);
}
