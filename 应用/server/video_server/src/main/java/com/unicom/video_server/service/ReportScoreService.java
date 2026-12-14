package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.entity.ReportStoreScoreDailyEntity;
import com.unicom.video_server.vo.ReportStoreScoreDailyVO;

import java.time.LocalDate;
import java.util.List;

public interface ReportScoreService extends IService<ReportStoreScoreDailyEntity> {

    /**
     * 计算并写入指定日期的门店评分快照（仅处理上线日之后、今天之前）。
     *
     * 参考值、评分、分级与月度目标统一复用 {@link ReportScoreCalculator}；
     * 依赖为空时写 null，不写 0；失败整体回滚，不落半成品。
     *
     * @return 写入的门店数
     */
    int aggregateByDate(LocalDate statDate);

    /**
     * 查询门店评分日快照，供报表层历史回看读取。
     *
     * 调用方需自行完成门店数据权限校验。
     */
    List<ReportStoreScoreDailyVO> listStoreScoreDaily(Long storeId, LocalDate startDate, LocalDate endDate);
}
