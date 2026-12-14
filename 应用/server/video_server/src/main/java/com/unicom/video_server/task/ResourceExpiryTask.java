package com.unicom.video_server.task;

import com.unicom.video_server.service.ResourceExpiryService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
public class ResourceExpiryTask {
    @Resource
    private ResourceExpiryService resourceExpiryService;

    @Scheduled(cron = "0 30 2 * * ?", zone = "Asia/Shanghai")
//    @Scheduled(cron = "0 0/2 * * * ?", zone = "Asia/Shanghai")
    public void expireResources() {
        resourceExpiryService.sweep(false);
    }

//    @Scheduled(fixedDelay = 60000, initialDelay = 60000)
//    public void retryExpiredResources() {
//        resourceExpiryService.sweep(true);
//    }
}
