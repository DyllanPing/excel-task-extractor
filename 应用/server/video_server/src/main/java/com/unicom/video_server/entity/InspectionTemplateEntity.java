package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName inspection_template
 */
@TableName(value = "inspection_template")
@Data
public class InspectionTemplateEntity implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @TableField(value = "name")
    private String name;

    @TableField(value = "industry")
    private String industry;

    @TableField(value = "is_current")
    private Integer isCurrent;

    private Integer isDefault;

    // 旧模板首次编辑时整体转换，之后按编辑范围重算。
    private Integer scoreVersion;

    @TableField(value = "enterprise_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long enterpriseId;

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
