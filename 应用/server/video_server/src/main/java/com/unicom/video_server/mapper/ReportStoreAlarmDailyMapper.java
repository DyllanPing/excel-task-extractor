package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.ReportStoreAlarmDailyEntity;
import com.unicom.video_server.vo.StoreAlarmCountVO;
import com.unicom.video_server.vo.StoreAlarmHistoryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ReportStoreAlarmDailyMapper extends BaseMapper<ReportStoreAlarmDailyEntity> {

    /**
     * 按门店聚合指定时间区间的可见告警（排队预警 + 重点区域防护）。
     */
    List<StoreAlarmCountVO> selectStoreAlarmDaily(@Param("startTime") LocalDateTime startTime,
                                                  @Param("endTime") LocalDateTime endTime);

    /**
     * 单门店当日可见告警（今日实时口径）。
     */
    StoreAlarmCountVO selectStoreAlarmDailyByStore(@Param("storeId") Long storeId,
                                                   @Param("startTime") LocalDateTime startTime,
                                                   @Param("endTime") LocalDateTime endTime);

    /**
     * 上线日之前的历史告警：从 ai_alarm_daily_stat 按设备聚合到门店（设备→门店按当前绑定）。
     */
    List<StoreAlarmHistoryVO> selectHistoryStoreAlarmDaily(@Param("storeId") Long storeId,
                                                           @Param("startDate") LocalDate startDate,
                                                           @Param("endDate") LocalDate endDate);

    /**
     * 按 (store_id, stat_date) 幂等写入。
     */
    int upsertBatch(@Param("list") List<ReportStoreAlarmDailyEntity> list);
}
