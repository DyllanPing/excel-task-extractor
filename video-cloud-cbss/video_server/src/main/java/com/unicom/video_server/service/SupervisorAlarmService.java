package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.vo.PushConfigVO;
import com.unicom.video_server.vo.SupervisorAlarmVO;
import com.unicom.role_right_shiro.vo.UserInfo;

import javax.servlet.http.HttpServletResponse;

/**
 * 管理员/地市AI预警管理Service
 */
public interface SupervisorAlarmService {

    /**
     * 分页查询预警列表
     */
    IPage<SupervisorAlarmVO> pageSupervisorAlarm(SupervisorAlarmQueryDTO dto, UserInfo currentUser);

    /**
     * 手动推送预警
     */
    void pushAlarm(SupervisorAlarmPushDTO dto, UserInfo currentUser);

    /**
     * 删除预警并触发删除同步
     */
    void deleteAlarm(SupervisorAlarmDeleteDTO dto, UserInfo currentUser);

    /**
     * 重新推送
     */
    void retryPush(SupervisorAlarmRetryDTO dto, UserInfo currentUser);

    /**
     * 重新同步删除
     */
    void retryDeleteSync(SupervisorAlarmRetryDTO dto, UserInfo currentUser);

    /**
     * 导出Excel
     */
    void exportAlarm(SupervisorAlarmQueryDTO dto, HttpServletResponse response, UserInfo currentUser);

    /**
     * 分页查询推送方式配置
     */
    IPage<PushConfigVO> pagePushConfig(PushConfigQueryDTO dto, UserInfo currentUser);

    /**
     * 变更推送方式
     */
    void updatePushMethod(PushConfigUpdateDTO dto, UserInfo currentUser);
}
