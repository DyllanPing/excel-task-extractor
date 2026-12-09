package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.vo.AiAlarmInfoVO;
import com.unicom.video_server.vo.AlarmCountVO;
import com.unicom.video_server.vo.AlarmDailyStatVO;
import com.unicom.video_server.vo.AlarmDetailVO;
import com.unicom.video_server.vo.AlarmTimelineVO;
import com.unicom.video_server.vo.AlarmTrendVO;
import com.unicom.video_server.vo.AlgorithmCountVO;
import com.unicom.video_server.vo.PageDeviceVO;
import com.unicom.video_server.vo.PageFalseAlarmVO;
import com.unicom.video_server.vo.SupervisorAlarmVO;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author marhoosh
 * @description 针对表【ai_alarm_info(智能预警信息表)】的数据库操作Mapper
 * @createDate 2024-08-09 14:23:50
 * @Entity com.unicom.video_server.entity.AiAlarmInfoEntity
 */
public interface AiAlarmInfoMapper extends BaseMapper<AiAlarmInfoEntity> {

    /**
     * 分页查询某设备的AI预警信息
     * @param page
     * @param equipmentId
     * @param algorithmId 传0查所有
     * @param startTime
     * @param endTime
     * @return
     */
    IPage<AiAlarmInfoVO> pageEquipmentAiAlarm(@Param("page") IPage<AiAlarmInfoVO> page,
                                              @Param("equipmentId") String equipmentId,
                                              @Param("algorithmId") Integer algorithmId,
                                              @Param("startTime") String startTime,
                                              @Param("endTime") String endTime);

    /**
     * 误报信息分页查询   筛选
     * //* @param page 页数
     * //* @param name 名称
     *
     * @return list
     */
    IPage<PageFalseAlarmVO> pageFalseAlarm(@Param("page") Page<PageDeviceVO> page,
                                           @Param("algorithmId") Integer algorithmId,
                                           @Param("regionIds") List<String> regionIds,
                                           @Param("confirmMisreport") Integer confirmMisreport,
                                           @Param("startTime") String startTime,
                                           @Param("endTime") String endTime);

    /**
     * 分页查询某用户的预警信息
     * @param page
     * @param userId 当前用户ID（匹配 ai_alarm_info.user_id 分支）
     * @param equipmentIds 用户组关联设备ID列表（匹配 equipment_id IN (...) 分支），可为空
     * @param algorithmId 传0查所有
     * @param startTime
     * @param endTime
     * @param equipmentName
     * @return
     */
    IPage<AiAlarmInfoVO> pageUserAlarm(@Param("page") IPage<AiAlarmInfoVO> page,
                                       @Param("userId") Long userId,
                                       @Param("equipmentIds") List<Long> equipmentIds,
                                       @Param("algorithmId") Integer algorithmId,
                                       @Param("startTime") LocalDateTime startTime,
                                       @Param("endTime") LocalDateTime endTime,
                                       @Param("equipmentName") String equipmentName);

    //获取进入告警总数（全量或按用户）
    Integer getTotalCount(Long userId);

    /**
     * 获取统计数据（全量或按用户）
     *
     * @return List<AlarmCountVO>
     */
    List<AlarmCountVO> getAlarmCount(Long userId);

    /**
     * 获取进入告警总数（按地市）
     */
    Integer getTotalCountByRegion(@Param("regionId") String regionId);

    /**
     * 获取统计数据（按地市）
     *
     * @return List<AlarmCountVO>
     */
    List<AlarmCountVO> getAlarmCountByRegion(@Param("regionId") String regionId);

    Integer getTotalCountV2(@Param("regionIds") List<String> regionIds);

    List<AlarmCountVO> getAlarmCountV2(@Param("regionIds") List<String> regionIds);

    void removeDay(@Param("day") Integer day);

    List<AlarmTimelineVO> getAlarmTimeline(@Param("equipmentId") Long equipmentId,
                                           @Param("startTime") LocalDateTime startTime,
                                           @Param("endTime") LocalDateTime endTime,
                                           @Param("algorithmId") Integer algorithmId);

    Map<String, Object> getTodayStatistics(@Param("regionIds") List<String> regionIds,
                                            @Param("currentUserId") Long currentUserId);

    List<AlarmTrendVO> getAlarmTrend(@Param("regionIds") List<String> regionIds,
                                     @Param("algorithmId") Integer algorithmId,
                                     @Param("dateFormat") String dateFormat,
                                     @Param("startTime") String startTime,
                                     @Param("endTime") String endTime);

    @Deprecated
    IPage<AlarmDetailVO> pageAlarmDetail(@Param("page") Page<AlarmDetailVO> page,
                                         @Param("regionIds") List<String> regionIds,
                                         @Param("algorithmId") Integer algorithmId,
                                         @Param("startTime") String startTime,
                                         @Param("endTime") String endTime);

    List<Map<String, Object>> getHourlyTrend(@Param("regionIds") List<String> regionIds,
                                             @Param("currentUserId") Long currentUserId);

    List<Map<String, Object>> getTodayTrendByAlgorithm(@Param("regionIds") List<String> regionIds,
                                                        @Param("dateFormat") String dateFormat,
                                                        @Param("currentUserId") Long currentUserId);

    List<Map<String, Object>> getTodayAlgorithmCount(@Param("regionIds") List<String> regionIds,
                                                     @Param("algorithmId") Integer algorithmId,
                                                     @Param("currentUserId") Long currentUserId);

    List<Map<String, Object>> getTodayEquipmentRanking(@Param("regionIds") List<String> regionIds,
                                                        @Param("currentUserId") Long currentUserId);

    Map<String, Object> getTodaySummary(@Param("regionIds") List<String> regionIds,
                                        @Param("algorithmId") Integer algorithmId,
                                        @Param("currentUserId") Long currentUserId);

    List<AlarmDailyStatVO> selectHourlyStatList(@Param("regionIds") List<String> regionIds,
                                                @Param("algorithmId") Integer algorithmId,
                                                @Param("currentUserId") Long currentUserId);

    List<Map<String, Object>> batchSelectHourlyAlgorithmCounts(@Param("regionIds") List<String> regionIds,
                                                               @Param("algorithmId") Integer algorithmId,
                                                               @Param("currentUserId") Long currentUserId);

    /**
     * 查询今日有告警且在历史统计表 [startDate, endDate] 范围内也出现过的 distinct 设备数
     * 用于 month/year 维度合并今日数据时去重
     */
    Integer getTodayOverlapDeviceCount(@Param("regionIds") List<String> regionIds,
                                       @Param("startDate") String startDate,
                                       @Param("endDate") String endDate,
                                       @Param("currentUserId") Long currentUserId);

    /**
     * 管理员/地市视角分页查询AI预警列表
     */
    IPage<SupervisorAlarmVO> pageSupervisorAlarm(
            @Param("page") Page<SupervisorAlarmVO> page,
            @Param("regionIds") List<String> regionIds,
            @Param("equipmentName") String equipmentName,
            @Param("algorithmId") Integer algorithmId,
            @Param("pushStatus") Integer pushStatus,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("alarmStatus") List<Integer> alarmStatus);
}




