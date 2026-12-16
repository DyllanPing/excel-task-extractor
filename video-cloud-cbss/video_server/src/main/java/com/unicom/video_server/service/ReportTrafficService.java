package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.ReportTrafficDailyQueryDTO;
import com.unicom.video_server.entity.ReportStoreTrafficDailyEntity;
import com.unicom.video_server.vo.ReportTrafficDailyVO;

import java.time.LocalDate;
import java.util.List;

public interface ReportTrafficService extends IService<ReportStoreTrafficDailyEntity> {

    /**
     * 门店客流日汇总查询：今日实时查 traffic_device_hourly，昨日及以前读汇总表。
     */
    ReportTrafficDailyVO getStoreTrafficDaily(ReportTrafficDailyQueryDTO dto);

    /**
     * 按日返回门店客流序列，供经营报表聚合使用。
     *
     * 返回区间内每一天：今日实时查 traffic_device_hourly，历史读日汇总表；
     * 上线日之前、无数据日期返回 hasData=false 且数值为 null。
     */
    List<ReportTrafficDailyVO> listStoreTrafficDaily(Long storeId, LocalDate startDate, LocalDate endDate);

    /**
     * 聚合指定日期的门店客流汇总（仅处理上线日之后、今天之前）。
     *
     * @return 写入的门店数
     */
    int aggregateByDate(LocalDate statDate);
}
