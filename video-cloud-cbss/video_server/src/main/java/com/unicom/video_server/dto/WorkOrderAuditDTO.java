package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class WorkOrderAuditDTO {

    @Schema(description = "工单ID", required = true)
    private Long id;

    @Schema(description = "退回原因(仅验收退回时填写)")
    private String rejectReason;
}
