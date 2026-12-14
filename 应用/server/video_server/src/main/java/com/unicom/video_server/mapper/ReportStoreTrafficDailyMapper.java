package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.ReportStoreTrafficDailyEntity;
import com.unicom.video_server.vo.StoreHourlyTrafficVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ReportStoreTrafficDailyMapper extends BaseMapper<ReportStoreTrafficDailyEntity> {

    /**
     * 按门店 × 小时聚合客流。
     *
     * @param storeId   门店ID；为 null 时聚合全部有绑定设备的门店（T+1 任务使用）
     * @param startTime 区间开始（含）
     * @param endTime   区间结束（不含）
     */
    List<StoreHourlyTrafficVO> selectStoreHourlyTraffic(@Param("storeId") Long storeId,
                                                        @Param("startTime") LocalDateTime startTime,
                                                        @Param("endTime") LocalDateTime endTime);

    /**
     * 按 (store_id, stat_date) 幂等写入。
     */
    int upsertBatch(@Param("list") List<ReportStoreTrafficDailyEntity> list);
}
