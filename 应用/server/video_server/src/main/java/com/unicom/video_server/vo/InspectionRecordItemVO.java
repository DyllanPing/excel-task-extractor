package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class InspectionRecordItemVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "结果ID")
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "巡店记录ID")
    private Long recordId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "点检项ID")
    private Long itemId;

    @Schema(description = "点检项名称(快照)")
    private String itemName;

    @Schema(description = "检查标准(快照)")
    private String itemStandard;

    @Schema(description = "点检项分值(快照)")
    private Integer itemScore;

    @Schema(description = "状态: qualified/unqualified/deducted/not_applicable")
    private String status;

    @Schema(description = "实际得分")
    private Integer actualScore;

    @Schema(description = "问题描述")
    private String remark;

    @Schema(description = "照片URL列表")
    private List<String> photoUrls;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "关联工单ID")
    private Long workOrderId;

    @Schema(description = "工单状态")
    private String workOrderStatus;

    @Schema(description = "工单编号")
    private String workOrderNo;

    @Schema(description = "分类名称")
    private String categoryName;
}
