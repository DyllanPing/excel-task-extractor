package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.entity.AiAlarmDailyStatEntity;
import com.unicom.video_server.vo.AlarmDailyStatVO;
import com.unicom.video_server.vo.AlgorithmCountVO;
import com.unicom.video_server.vo.EquipmentRankingVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AiAlarmDailyStatMapper extends BaseMapper<AiAlarmDailyStatEntity> {

    IPage<AlarmDailyStatVO> selectDailyStatPage(@Param("page") Page<AlarmDailyStatVO> page,
                                                @Param("regionIds") List<String> regionIds,
                                                @Param("startDate") String startDate,
                                                @Param("endDate") String endDate,
                                                @Param("dateFormat") String dateFormat,
                                                @Param("algorithmId") Integer algorithmId,
                                                @Param("currentUserId") Long currentUserId);

    List<AlgorithmCountVO> selectAlgorithmCounts(@Param("statDate") String statDate,
                                                 @Param("regionIds") List<String> regionIds,
                                                 @Param("dateFormat") String dateFormat);

    List<EquipmentRankingVO> selectEquipmentRanking(@Param("regionIds") List<String> regionIds,
                                                    @Param("startDate") String startDate,
                                                    @Param("endDate") String endDate,
                                                    @Param("limit") int limit,
                                                    @Param("currentUserId") Long currentUserId);

    List<AlarmDailyStatVO> selectDailyStatList(@Param("regionIds") List<String> regionIds,
                                               @Param("startDate") String startDate,
                                               @Param("endDate") String endDate,
                                               @Param("dateFormat") String dateFormat);

    List<AlgorithmCountVO> selectAlgorithmDistribution(@Param("regionIds") List<String> regionIds,
                                                       @Param("startDate") String startDate,
                                                       @Param("endDate") String endDate,
                                                       @Param("currentUserId") Long currentUserId);

    List<Map<String, Object>> selectTrendByDimension(@Param("regionIds") List<String> regionIds,
                                                      @Param("startDate") String startDate,
                                                      @Param("endDate") String endDate,
                                                      @Param("dateFormat") String dateFormat,
                                                      @Param("currentUserId") Long currentUserId);

    Map<String, Object> getPeriodStatistics(@Param("regionIds") List<String> regionIds,
                                            @Param("currentUserId") Long currentUserId);

    /** 批量查询算法分布：一次查出范围内的算法分布，返回每行 {statLabel, algorithmName, alarmCount} */
    List<Map<String, Object>> batchSelectAlgorithmCounts(@Param("regionIds") List<String> regionIds,
                                                          @Param("startDate") String startDate,
                                                          @Param("endDate") String endDate,
                                                          @Param("dateFormat") String dateFormat,
                                                          @Param("algorithmId") Integer algorithmId,
                                                          @Param("currentUserId") Long currentUserId);

    /** 批量查询期间汇总：一次查出范围内所有分组汇总 */
    List<AlarmDailyStatVO> batchSelectDailyStatList(@Param("regionIds") List<String> regionIds,
                                                    @Param("startDate") String startDate,
                                                    @Param("endDate") String endDate,
                                                    @Param("dateFormat") String dateFormat,
                                                    @Param("algorithmId") Integer algorithmId,
                                                    @Param("currentUserId") Long currentUserId);

    void insertDailyStat();

    /**
     * 历史数据回填：处理所有 alarm_time < CURDATE() 的数据，按日聚合写入 ai_alarm_daily_stat
     * 属于一次性全表扫描，不要用于定时任务
     */
    void insertDailyStatHistory();
}
