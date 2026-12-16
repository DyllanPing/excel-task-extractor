package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.FalseAlarmDTO;
import com.unicom.video_server.entity.AiAlarmInfoEntity;
import com.unicom.video_server.vo.AiAlarmInfoVO;
import com.unicom.video_server.vo.AlarmTimelineVO;
import com.unicom.video_server.vo.PageFalseAlarmVO;

import java.time.LocalDateTime;
import java.util.List;

/**
* @author marhoosh
* @description 针对表【ai_alarm_info(智能预警信息表)】的数据库操作Service
* @createDate 2024-08-09 14:23:50
*/
public interface AiAlarmInfoService extends IService<AiAlarmInfoEntity> {

    /**
     * 分页查询某设备的AI预警信息
     * @param equipmentId
     * @param pageNum
     * @param pageSize
     * @param algorithmId 传0查所有算法
     * @param startTime
     * @param endTime
     * @return
     */
    IPage<AiAlarmInfoVO> pageEquipmentAiAlarm(String equipmentId, Integer pageNum, Integer pageSize, Integer algorithmId, String startTime, String endTime);
    /**
     * 误报信息分页查询
     *
     * @param falseAlarmDTO
     */
    IPage<PageFalseAlarmVO> pageFalseAlarm(FalseAlarmDTO falseAlarmDTO);

    /**
     * 分页查询某用户的预警信息
     * @param userId
     * @param pageNum
     * @param pageSize
     * @param algorithmId 传0查所有
     * @param startTime
     * @param endTime
     * @param equipmentName
     * @return
     */
    IPage<AiAlarmInfoVO> pageUserAlarm(Long userId, Integer pageNum, Integer pageSize, Integer algorithmId, LocalDateTime startTime, LocalDateTime endTime, String equipmentName);

    /**
     * 移除多少天之前的告警信息
     * @param day
     */
    void removeDay(Integer day);

    List<AlarmTimelineVO> getAlarmTimeline(Long equipmentId, LocalDateTime startTime, LocalDateTime endTime, Integer algorithmId);
}
