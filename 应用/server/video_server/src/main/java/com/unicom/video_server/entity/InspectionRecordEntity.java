package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName inspection_record
 */
@TableName(value = "inspection_record")
@Data
public class InspectionRecordEntity implements Serializable {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long sessionId;

    @TableId(type = IdType.ASSIGN_ID)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @TableField(value = "store_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long equipmentId;

    private String equipmentName;

    @TableField(value = "inspector_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long inspectorId;

    @TableField(value = "enterprise_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long enterpriseId;

    @TableField(value = "type")
    private String type;

    @TableField(value = "score")
    private Integer score;

    @TableField(value = "total_score")
    private Integer totalScore;

    @TableField(value = "qualified_count")
    private Integer qualifiedCount;

    @TableField(value = "unqualified_count")
    private Integer unqualifiedCount;

    @TableField(value = "deducted_count")
    private Integer deductedCount;

    @TableField(value = "not_applicable_count")
    private Integer notApplicableCount;

    @TableField(value = "checked_count")
    private Integer checkedCount;

    @TableField(value = "total_count")
    private Integer totalCount;

    @TableField(value = "duration")
    private Integer duration;

    @TableField(value = "summary")
    private String summary;

    @TableField(value = "sign_in_photo_url")
    private String signInPhotoUrl;

    @TableField(value = "sign_out_photo_url")
    private String signOutPhotoUrl;

    @TableField(value = "store_manager_sign_url")
    private String storeManagerSignUrl;

    @TableField(value = "inspector_sign_url")
    private String inspectorSignUrl;

    @TableField(value = "status")
    private String status;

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
