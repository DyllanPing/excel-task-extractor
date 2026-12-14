package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class WorkOrderSaveDTO {

    @NotNull(message = "门店ID不能为空")
    @Schema(description = "门店ID", required = true)
    private Long storeId;

    @Schema(description = "问题分类")
    private String category;

    @Schema(description = "严重程度")
    private String severity;

    @Schema(description = "问题描述")
    private String description;

    @Schema(description = "整改要求")
    private String requirement;

    @Schema(description = "整改时限")
    private String deadline;

    @Schema(description = "责任人ID(门店员工)")
    private Long assigneeId;

    @Schema(description = "关联巡店记录ID")
    private Long inspectionRecordId;

    @Schema(description = "关联点检项结果ID")
    private Long inspectionRecordItemId;

    @Schema(description = "照片URL列表(JSON数组)")
    private List<String> photoUrls;
}
