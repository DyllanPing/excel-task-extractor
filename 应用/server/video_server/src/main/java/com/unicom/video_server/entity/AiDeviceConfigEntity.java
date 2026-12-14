package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 
 * @TableName ai_device_config
 */
@TableName(value ="ai_device_config")
@Data
public class AiDeviceConfigEntity implements Serializable {
    /**
     * 主键，自增
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 设备id
     */
    @TableField(value = "equipment_id")
    private Long equipmentId;

    /**
     * 算法id
     */
    @TableField(value = "algorithm_id")
    private Long algorithmId;

    /**
     * 算法区域点坐标
     */
    @TableField(value = "points")
    private String points;

    /**
     * 频率
     */
    @TableField(value = "frequency")
    private Integer frequency;

    /**
     * 删除状态 0：未删除 1：已删除
     */
    @TableField(value = "delete_status")
    @TableLogic
    private Integer deleteStatus;

    /**
     * 创建时间
     */
    @TableField(value = "create_time")
    private LocalDateTime createTime;

    /**
     * 修改时间
     */
    @TableField(value = "update_time")
    private LocalDateTime updateTime;

    /**
     * 是否开启
     */
    @TableField(value = "is_started")
    private Boolean isStarted;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}