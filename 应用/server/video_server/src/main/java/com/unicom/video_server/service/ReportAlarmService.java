package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.entity.ReportStoreAlarmDailyEntity;
import com.unicom.video_server.vo.ReportStoreAlarmDailyVO;

import java.time.LocalDate;
import java.util.List;

public interface ReportAlarmService extends IService<ReportStoreAlarmDailyEntity> {

    /**
     * 聚合指定日期的门店告警汇总（仅处理上线日之后、今天之前）。
     *
     * @return 写入的门店数
     */
    int aggregateByDate(LocalDate statDate);

    /**
     * 查询门店逐日告警数据：上线日及以后读新汇总表，上线日之前按当前设备绑定从
     * ai_alarm_daily_stat 聚合（上限 180 天）。
     *
     * 调用方需自行完成门店数据权限校验。
     */
    List<ReportStoreAlarmDailyVO> listStoreAlarmDaily(Long storeId, LocalDate startDate, LocalDate endDate);

    /**
     * 单日门店告警：今日实时查 ai_alarm_info，历史日期复用 listStoreAlarmDaily。
     *
     * 调用方需自行完成门店数据权限校验。
     */
    ReportStoreAlarmDailyVO getStoreAlarmDaily(Long storeId, LocalDate statDate);
}
