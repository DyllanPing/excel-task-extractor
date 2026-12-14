package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class WorkOrderDetailVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "工单ID")
    private Long id;

    @Schema(description = "工单编号")
    private String orderNo;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "门店ID")
    private Long storeId;

    @Schema(description = "门店名称")
    private String storeName;

    @Schema(description = "问题分类")
    private String category;

    @Schema(description = "严重程度")
    private String severity;

    @Schema(description = "问题描述")
    private String description;

    @Schema(description = "整改要求")
    private String requirement;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "整改时限")
    private LocalDateTime deadline;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "责任人ID")
    private Long assigneeId;

    @Schema(description = "责任人姓名")
    private String assigneeName;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "创建人ID")
    private Long creatorId;

    @Schema(description = "创建人姓名")
    private String creatorName;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "当前身份与工单状态对应的详情横幅文案，无提示为null")
    private String bannerMessage;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "关联巡店记录ID")
    private Long inspectionRecordId;

    @Schema(description = "照片URL列表")
    private List<String> photoUrls;

    @Schema(description = "整改照片URL列表")
    private List<String> rectificationPhotoUrls;

    @Schema(description = "整改说明")
    private String rectificationRemark;

    @Schema(description = "退回原因")
    private String rejectReason;

    @Schema(description = "是否超时")
    private Integer isOvertime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "操作日志列表")
    private List<WorkOrderOperationLogVO> operationLogs;
}
