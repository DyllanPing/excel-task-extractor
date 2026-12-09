package com.unicom.video_server.task;

import com.unicom.video_server.mapper.AiAlarmDailyStatMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * AI报警日统计定时任务
 * 每日凌晨1:00执行，统计前一天 ai_alarm_info 数据写入 ai_alarm_daily_stat
 */
@Slf4j
@Component
public class AlarmDailyStatTask {

    @Resource
    private AiAlarmDailyStatMapper aiAlarmDailyStatMapper;

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    /**
     * 每日凌晨1:00执行
     */
    @Scheduled(cron = "0 0 1 * * ?")
//    @Scheduled(cron = "0 * * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void executeDailyStat() {
        log.info("AI报警日统计任务开始");
        try {
            aiAlarmDailyStatMapper.insertDailyStat();
            log.info("AI报警日统计任务完成");
        } catch (Exception e) {
            log.error("AI报警日统计任务异常", e);
        }
    }

    /**
     * 历史数据回填（手动触发）
     * 处理所有 alarm_time < CURDATE() 的历史数据，按日聚合写入 ai_alarm_daily_stat
     * 注意：全表扫描 + GROUP BY DATE(alarm_time)，属于一次性历史回填，不要放进 cron
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeHistoryBackfill() {
        log.info("AI报警日统计历史回填任务开始");
        try {
            aiAlarmDailyStatMapper.insertDailyStatHistory();
            log.info("AI报警日统计历史回填任务完成");
        } catch (Exception e) {
            log.error("AI报警日统计历史回填任务异常", e);
            throw e;
        }
    }
}
