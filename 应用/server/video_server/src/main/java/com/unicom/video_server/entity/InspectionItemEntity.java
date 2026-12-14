package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * @TableName inspection_item
 */
@TableName(value = "inspection_item")
@Data
public class InspectionItemEntity implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @TableField(value = "category_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long categoryId;

    @TableField(value = "name")
    private String name;

    @TableField(value = "standard")
    private String standard;

    @TableField(value = "score")
    private Integer score;

    @TableField(value = "fine_amount")
    private BigDecimal fineAmount;

    @TableField(value = "sort_order")
    private Integer sortOrder;

    @TableField(value = "delete_status")
    @TableLogic
    private Integer deleteStatus;

    @TableField(value = "create_time")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @TableField(value = "update_time")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
