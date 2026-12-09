package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class InspectionRecordDetailVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long sessionId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "巡店记录ID")
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "门店ID")
    private Long storeId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long equipmentId;

    private String equipmentName;

    @Schema(description = "门店名称")
    private String storeName;

    @Schema(description = "门店完整地址")
    private String storeFullAddress;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "巡检员用户ID")
    private Long inspectorId;

    @Schema(description = "巡检员姓名")
    private String inspectorName;

    @Schema(description = "巡店类型")
    private String type;

    @Schema(description = "得分；新远程及现场巡店为明细实际得分合计除以适用满分合计换算的百分制整数分")
    private Integer score;

    @Schema(description = "总分；新远程及现场巡店适用满分大于0为100，否则为0")
    private Integer totalScore;

    @Schema(description = "合格数")
    private Integer qualifiedCount;

    @Schema(description = "不合格数")
    private Integer unqualifiedCount;

    @Schema(description = "不适用数")
    private Integer notApplicableCount;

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

    @Schema(description = "状态")
    private String status;

    @Schema(description = "创建时间")
    private String createTime;

    @Schema(description = "分类得分汇总")
    private List<InspectionCategoryScoreVO> categoryScores;

    @Schema(description = "点检项结果列表（按分类分组）")
    private List<InspectionRecordItemVO> items;
}
