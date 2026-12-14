package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class InspectionRecordSubmitDTO {

    @NotNull(message = "sessionId不能为空")
    @javax.validation.constraints.Positive(message = "sessionId必须为正整数")
    @Schema(description = "客户端生成的巡店分组ID，同一次远程巡店的摄像头共用此ID", required = true)
    private Long sessionId;

    @NotNull(message = "门店ID不能为空")
    @Schema(description = "门店ID", required = true)
    private Long storeId;

    private Long equipmentId;

    @NotNull(message = "巡店类型不能为空")
    @Schema(description = "巡店类型: remote/onsite", required = true)
    private String type;

    @Schema(description = "得分")
    private Integer score;

    @Schema(description = "总分")
    private Integer totalScore;

    @Schema(description = "合格数")
    private Integer qualifiedCount;

    @Schema(description = "不合格数")
    private Integer unqualifiedCount;

    @Schema(description = "不适用数")
    private Integer notApplicableCount;

    @Schema(description = "已检查数")
    private Integer checkedCount;

    @Schema(description = "总点检项数")
    private Integer totalCount;

    @Schema(description = "巡店时长(秒)")
    private Integer duration;

    @Schema(description = "巡店总结")
    private String summary;

    @Schema(description = "签到照片URL")
    private String signInPhotoUrl;

    @Schema(description = "签退照片URL")
    private String signOutPhotoUrl;

    @Schema(description = "店长签名URL")
    private String storeManagerSignUrl;

    @Schema(description = "巡店人签名URL")
    private String inspectorSignUrl;

    @NotNull(message = "点检项结果不能为空")
    @Schema(description = "点检项结果列表", required = true)
    private List<InspectionRecordItemDTO> items;
}
