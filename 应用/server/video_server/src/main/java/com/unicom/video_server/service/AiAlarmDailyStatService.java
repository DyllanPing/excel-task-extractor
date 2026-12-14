package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.video_server.dto.AlarmDailyStatQueryDTO;
import com.unicom.video_server.vo.*;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface AiAlarmDailyStatService {

    AlarmTrendVO2 getTrend(String dimension, List<String> regionIds, Integer algorithmId, Long currentUserId);

    List<AlgorithmCountVO> getAlgorithmDistribution(String dimension, List<String> regionIds, Long currentUserId);

    List<EquipmentRankingVO> getEquipmentRanking(String dimension, List<String> regionIds, Long currentUserId);

    IPage<AlarmDailyStatVO> getDailyStatPage(AlarmDailyStatQueryDTO dto, List<String> regionIds, Long currentUserId);

    void exportDailyStat(AlarmDailyStatQueryDTO dto, HttpServletResponse response, List<String> regionIds, Long currentUserId);
}
