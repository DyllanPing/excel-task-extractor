package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.AlarmDetailQueryDTO;
import com.unicom.video_server.vo.AlarmDetailVO;
import com.unicom.video_server.vo.AlarmStatisticsVO;
import com.unicom.video_server.vo.AlarmTrendVO;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

public interface AiAlarmReportService {

    AlarmStatisticsVO getStatistics(UserInfo currentUser);

    @Deprecated
    List<AlarmTrendVO> getTrend(String dimension, Integer algorithmId, UserInfo currentUser);

    @Deprecated
    IPage<AlarmDetailVO> getDetailPage(AlarmDetailQueryDTO dto, UserInfo currentUser);

    @Deprecated
    void exportReport(AlarmDetailQueryDTO dto, HttpServletResponse response, UserInfo currentUser);
}
