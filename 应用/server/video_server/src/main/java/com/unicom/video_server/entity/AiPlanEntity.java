package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 
 * @TableName ai_plan
 */
@TableName(value ="ai_plan")
@Data
public class AiPlanEntity implements Serializable {
    /**
     * 主键，自增
     */
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "ai检测任务主键")
    private Long id;

    /**
     * 设备id
     */
    @TableField(value = "equipment_id")
    @Schema(description = "设备id")
    private Long equipmentId;

    /**
     * 算法id
     */
    @TableField(value = "algorithm_id")
    @Schema(description = "算法id")
    private Long algorithmId;

    /**
     * 定时任务表达式
     */
    @TableField(value = "cron")
    @Schema(description = "定时任务表达式")
    private String cron;

    /**
     * 星期几
     */
    @TableField(value = "week_day")
    @Schema(description = "星期几")
    private Integer weekDay;

    /**
     * 逻辑删除
     */
    @TableField(value = "delete_status")
    @TableLogic
    @Schema(description = "逻辑删除")
    private Integer deleteStatus;

    /**
     * 创建时间
     */
    @TableField(value = "create_time")
    @Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 修改时间
     */
    @TableField(value = "update_time")
    @Schema(description = "修改时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}