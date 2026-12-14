package com.unicom.video_server.task;

import com.unicom.handler.ServiceException;
import com.unicom.video_server.service.ReportTrafficService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * 门店客流日汇总 T+1 任务。
 *
 * 每天 01:30 聚合前一天数据，避开 01:00 的 AI 告警日汇总任务。
 * 不做历史回补：仅处理 report.data.start-date（上线日）之后、今天之前的日期。
 */
@Slf4j
@Component
public class ReportStoreTrafficDailyTask {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Resource
    private ReportTrafficService reportTrafficService;

    @Scheduled(cron = "0 30 1 * * ?")
    public void executeDaily() {
        LocalDate statDate = LocalDate.now(ZONE).minusDays(1);
        try {
            int count = reportTrafficService.aggregateByDate(statDate);
            log.info("门店客流日汇总任务完成，statDate={}，门店数={}", statDate, count);
        } catch (Exception e) {
            log.error("门店客流日汇总任务异常，statDate={}", statDate, e);
        }
    }

    /**
     * 手动按日期区间重跑，供运维在部署或补数后调用；单日失败不影响其他日期，失败日期记录在日志中。
     */
    public void executeRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new ServiceException("重跑日期不能为空");
        }
        if (startDate.isAfter(endDate)) {
            throw new ServiceException("开始日期不能晚于结束日期");
        }
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            try {
                reportTrafficService.aggregateByDate(date);
            } catch (Exception e) {
                log.error("门店客流日汇总重跑失败，statDate={}", date, e);
            }
        }
    }
}
