package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import javax.validation.constraints.NotNull;

@Data
public class WorkOrderReassignDTO {
    @NotNull(message = "工单ID不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @NotNull(message = "责任人不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long assigneeId;
}
