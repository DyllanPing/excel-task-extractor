package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * AI预警推送日志表
 *
 * @TableName alarm_push_log
 */
@TableName(value = "alarm_push_log")
@Data
public class AlarmPushLogEntity implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 告警ID
     */
    @TableField(value = "alarm_id")
    private Long alarmId;

    /**
     * 日志类型: 1-推送, 2-删除同步
     */
    @TableField(value = "log_type")
    private Integer logType;

    /**
     * 状态: 0-待处理, 1-处理中, 2-成功, 3-失败
     */
    @TableField(value = "push_status")
    private Integer pushStatus;

    /**
     * 处理时间
     */
    @TableField(value = "push_time")
    private Date pushTime;

    /**
     * 重试次数
     */
    @TableField(value = "retry_count")
    private Integer retryCount;

    /**
     * 错误信息
     */
    @TableField(value = "error_message")
    private String errorMessage;

    /**
     * 请求体
     */
    @TableField(value = "request_body")
    private String requestBody;

    /**
     * 响应体
     */
    @TableField(value = "response_body")
    private String responseBody;

    /**
     * 创建时间
     */
    @TableField(value = "create_time")
    private Date createTime;

    /**
     * 更新时间
     */
    @TableField(value = "update_time")
    private Date updateTime;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
