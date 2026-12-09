package com.unicom.video_server.task;

import com.unicom.video_server.service.AiAlarmInfoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@Slf4j
public class AlarmInfoRemoveTask {

    @Resource
    private AiAlarmInfoService aiAlarmInfoService;

    //每天00点02分执行一次,移除180天前的告警信息
    @Scheduled(cron = "0 2 0 * * ?")
    public void removeAlarmInfo() {
        log.info("开始移除180天前的告警信息");
        aiAlarmInfoService.removeDay(180);
        log.info("成功移除180天前的告警信息");
    }

}
