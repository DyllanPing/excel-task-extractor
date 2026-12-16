package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName inspection_record_item
 */
@TableName(value = "inspection_record_item")
@Data
public class InspectionRecordItemEntity implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @TableField(value = "record_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long recordId;

    @TableField(value = "item_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long itemId;

    @TableField(value = "item_name")
    private String itemName;

    @TableField(value = "item_standard")
    private String itemStandard;

    @TableField(value = "item_score")
    private Integer itemScore;

    @TableField(value = "status")
    private String status;

    @TableField(value = "actual_score")
    private Integer actualScore;

    @TableField(value = "photo_urls")
    private String photoUrls;

    @TableField(value = "remark")
    private String remark;

    @TableField(value = "work_order_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long workOrderId;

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
