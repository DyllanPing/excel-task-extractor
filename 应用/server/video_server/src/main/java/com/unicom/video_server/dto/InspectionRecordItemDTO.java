package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class InspectionRecordItemDTO {

    @Schema(description = "点检项ID", required = true)
    private Long itemId;

    @Schema(description = "点检项名称(快照)")
    private String itemName;

    @Schema(description = "检查标准(快照)")
    private String itemStandard;

    @Schema(description = "点检项分值(快照)")
    private Integer itemScore;

    @Schema(description = "状态: qualified/unqualified/deducted/not_applicable", required = true)
    private String status;

    @Schema(description = "实际得分")
    private Integer actualScore;

    @Schema(description = "照片URL列表")
    private List<String> photoUrls;

    @Schema(description = "问题描述")
    private String remark;
}
