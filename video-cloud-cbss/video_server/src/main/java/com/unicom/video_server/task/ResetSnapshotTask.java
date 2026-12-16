package com.unicom.video_server.task;


import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.service.EquipmentCameraService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;

@Component
@Slf4j
public class ResetSnapshotTask {


    @Resource
    private EquipmentCameraService equipmentCameraService;


//
//    //每天00点08分执行一次
//    @Scheduled(cron = "0 8 0 * * ?")
//    public void removeResourcePackage() {
//        log.info("开始重置设备快照");
//        LambdaUpdateWrapper<EquipmentCameraEntity> wrapper = new LambdaUpdateWrapper<>();
//        wrapper.set(EquipmentCameraEntity::getSnapshot,null)
//                .eq(EquipmentCameraEntity::getOnline,1)
//                .eq(EquipmentCameraEntity::getDeleteStatus,0);
//        equipmentCameraService.update(wrapper);
//        log.info("开始重置设备快照");
//    }
}
