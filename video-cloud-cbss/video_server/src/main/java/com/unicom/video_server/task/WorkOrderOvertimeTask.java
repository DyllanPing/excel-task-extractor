package com.unicom.video_server.task;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.unicom.video_server.entity.WorkOrderEntity;
import com.unicom.video_server.mapper.WorkOrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Component
@Slf4j
public class WorkOrderOvertimeTask {

    @Resource
    private WorkOrderMapper workOrderMapper;

    /**
     * 未完成工单的状态列表
     */
    private static final List<String> UNFINISHED_STATUS = Arrays.asList("pending_assign", "assigned", "processing", "audit");

    /**
     * 每5分钟执行一次，将超过截止时间且未完成的工单标记为超时
     */
    @Scheduled(cron = "0 */5 * * * ?")
    public void markOvertime() {
        log.info("开始扫描超时工单...");
        LocalDateTime now = LocalDateTime.now();
        int count = workOrderMapper.update(null,
                new LambdaUpdateWrapper<WorkOrderEntity>()
                        .set(WorkOrderEntity::getIsOvertime, 1)
                        .eq(WorkOrderEntity::getIsOvertime, 0)
                        .eq(WorkOrderEntity::getDeleteStatus, 0)
                        .lt(WorkOrderEntity::getDeadline, now)
                        .in(WorkOrderEntity::getStatus, UNFINISHED_STATUS));
        log.info("超时工单扫描完成，本次标记 {} 条", count);
    }
}