package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName inspection_photo
 */
@TableName(value = "inspection_photo")
@Data
public class InspectionPhotoEntity implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @TableField(value = "record_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long recordId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long equipmentId;

    private String equipmentName;

    @TableField(value = "record_item_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long recordItemId;

    @TableField(value = "work_order_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long workOrderId;

    @TableField(value = "photo_url")
    private String photoUrl;

    @TableField(value = "photo_type")
    private String photoType;

    @TableField(value = "delete_status")
    @TableLogic
    private Integer deleteStatus;

    @TableField(value = "create_time")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
