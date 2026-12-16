package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.AlarmPushLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI预警推送日志Mapper
 */
@Mapper
public interface AlarmPushLogMapper extends BaseMapper<AlarmPushLogEntity> {
}
