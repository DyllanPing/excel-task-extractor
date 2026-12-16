package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WorkOrderOperationLogVO {

    @Schema(description = "操作类型")
    private String action;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "操作人ID")
    private Long operatorId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long oldAssigneeId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long newAssigneeId;

    @Schema(description = "操作人姓名")
    private String operatorName;

    @Schema(description = "操作备注")
    private String remark;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "操作时间")
    private LocalDateTime createTime;
}
