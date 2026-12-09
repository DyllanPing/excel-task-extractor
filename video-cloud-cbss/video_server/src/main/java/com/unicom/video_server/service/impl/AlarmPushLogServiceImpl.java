package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.entity.AlarmPushLogEntity;
import com.unicom.video_server.mapper.AlarmPushLogMapper;
import com.unicom.video_server.service.AlarmPushLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI预警推送日志Service实现
 */
@Slf4j
@Service
public class AlarmPushLogServiceImpl extends ServiceImpl<AlarmPushLogMapper, AlarmPushLogEntity>
        implements AlarmPushLogService {
}
