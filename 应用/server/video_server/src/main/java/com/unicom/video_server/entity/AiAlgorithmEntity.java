package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 
 * @TableName ai_algorithm
 */
@TableName(value ="ai_algorithm")
@Data
public class AiAlgorithmEntity implements Serializable {
    /**
     * 主键，自增
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 算法名称
     */
    @TableField(value = "algorithm_name")
    private String algorithmName;

    /**
     * 算法编码
     */
    @TableField(value = "algorithm_code")
    private String algorithmCode;

    /**
     * 创建时间
     */
    @TableField(value = "create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(value = "update_time")
    private LocalDateTime updateTime;

    /**
     * 是否删除
     */
    @TableField(value = "delete_status")
    @TableLogic
    private Integer deleteStatus;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;

    private Boolean isNeedIntervalTime;
}