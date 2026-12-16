package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * AI预警推送方式配置表（设备 × 算法维度）
 *
 * @TableName alarm_push_config
 */
@TableName(value = "alarm_push_config")
@Data
public class AlarmPushConfigEntity implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 设备ID（关联equipment_camera.id）
     */
    @TableField(value = "equipment_id")
    private Long equipmentId;

    /**
     * 算法ID（关联ai_algorithm.id）
     */
    @TableField(value = "algorithm_id")
    private Integer algorithmId;

    /**
     * 推送方式: 1-立刻推送, 2-人工多选
     */
    @TableField(value = "push_method")
    private Integer pushMethod;

    /**
     * 创建人
     */
    @TableField(value = "create_user")
    private Long createUser;

    /**
     * 创建时间
     */
    @TableField(value = "create_time")
    private Date createTime;

    /**
     * 更新人
     */
    @TableField(value = "update_user")
    private Long updateUser;

    /**
     * 更新时间
     */
    @TableField(value = "update_time")
    private Date updateTime;

    /**
     * 逻辑删除: 0-未删除, 1-已删除
     */
    @TableField(value = "is_deleted")
    @TableLogic
    private Integer isDeleted;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
