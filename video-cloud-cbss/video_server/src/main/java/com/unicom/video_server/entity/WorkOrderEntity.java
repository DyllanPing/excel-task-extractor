package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName work_order
 */
@TableName(value = "work_order")
@Data
public class WorkOrderEntity implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @TableField(value = "order_no")
    private String orderNo;

    @TableField(value = "store_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    @TableField(value = "enterprise_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long enterpriseId;

    @TableField(value = "category")
    private String category;

    @TableField(value = "severity")
    private String severity;

    @TableField(value = "description")
    private String description;

    @TableField(value = "requirement")
    private String requirement;

    @TableField(value = "deadline")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime deadline;

    @TableField(value = "assignee_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long assigneeId;

    @TableField(value = "creator_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long creatorId;

    @TableField(value = "status")
    private String status;

    @TableField(value = "inspection_record_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long inspectionRecordId;

    @TableField(value = "inspection_record_item_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long inspectionRecordItemId;

    @TableField(value = "photo_urls")
    private String photoUrls;

    @TableField(value = "rectification_photo_urls")
    private String rectificationPhotoUrls;

    @TableField(value = "rectification_remark")
    private String rectificationRemark;

    @TableField(value = "reject_reason")
    private String rejectReason;

    @TableField(value = "is_overtime")
    private Integer isOvertime;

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
