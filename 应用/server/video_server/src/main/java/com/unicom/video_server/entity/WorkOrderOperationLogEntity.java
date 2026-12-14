package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName work_order_operation_log
 */
@TableName(value = "work_order_operation_log")
@Data
public class WorkOrderOperationLogEntity implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField(value = "work_order_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long workOrderId;

    @TableField(value = "action")
    private String action;

    @TableField(value = "operator_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long operatorId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long oldAssigneeId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long newAssigneeId;

    @TableField(value = "remark")
    private String remark;

    @TableField(value = "delete_status")
    @TableLogic
    private Integer deleteStatus;

    @TableField(value = "create_time")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
