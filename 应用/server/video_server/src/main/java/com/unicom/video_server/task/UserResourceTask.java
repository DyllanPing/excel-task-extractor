package com.unicom.video_server.task;

import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.mapper.HomePageMapper;
import com.unicom.video_server.service.ResourcePackageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;


/**
 * 首页每周日用户资源包信息统计
 *
 */
@Component
@Slf4j
public class UserResourceTask {

    @Resource
    private HomePageMapper homePageMapper;

    @Resource
    private ResourcePackageService resourcePackageService;

    // 每周日晚上23：59：59统计的总用户量和总资源包量
    @Scheduled(cron = "0 58 23 ? * SUN")
    public void createUserResource() {
        String date = ZonedDateTime.now(ZoneId.of("Asia/Shanghai")).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:59:59"));
        log.info(date + ": 开始统计用户资源包信息");
        homePageMapper.insertWeekUserResource(date);
    }

//    //每天00点02分执行一次,移除180天前的过期资源包
//    @Scheduled(cron = "0 2 0 * * ?")
//    public void removeResourcePackage() {
//        log.info("开始移除180天前的过期资源包");
//        resourcePackageService
//                .lambdaUpdate()
//                .le(ResourcePackageEntity::getEndDate, LocalDateTime.now().minusDays(180))
//                .set(ResourcePackageEntity::getDeleteStatus, 1)
//                .update();
//        log.info("完成移除180天前的过期资源包");
//    }
}
