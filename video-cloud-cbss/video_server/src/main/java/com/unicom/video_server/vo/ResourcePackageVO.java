package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Data
public class ResourcePackageVO {

    @Schema(description = "资源包id")
    private String id;

    @Schema(description = "订单id")
    private String orderId;

    @Schema(description = "用户id")
    private Long userId;

    @Schema(description = "云存天数")
    private Integer cloudRecordDays;

    @Schema(description = "算法场景名称")
    private String algorithmSceneName;

    @Schema(description = "开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @Schema(description = "结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @Schema(description = "使用状态")
    private String usingStatus;
}
