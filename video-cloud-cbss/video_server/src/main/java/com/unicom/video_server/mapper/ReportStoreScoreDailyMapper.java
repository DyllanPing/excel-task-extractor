package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.ReportStoreScoreDailyEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ReportStoreScoreDailyMapper extends BaseMapper<ReportStoreScoreDailyEntity> {

    /**
     * 按 (store_id, stat_date) 幂等写入评分快照。
     */
    int upsertBatch(@Param("list") List<ReportStoreScoreDailyEntity> list);
}
