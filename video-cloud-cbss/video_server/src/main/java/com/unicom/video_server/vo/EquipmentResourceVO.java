package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Data
public class EquipmentResourceVO {
    @Schema(description = "资源包id")
    private String resourceId;

    @Schema(description = "订单id")
    private String orderId;

    @Schema(description = "用户id")
    private Long userId;

    @Schema(description = "云存天数")
    private Integer cloudRecordDays;

    @Schema(description = "算法场景名称")
    private String algorithmSceneName;

    @Schema(description = "开始时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd")
    private Date startDate;

    @Schema(description = "结束时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd")
    private Date endDate;

    @Schema(description = "使用状态")
    private String usingStatus;

    @Schema(description = "设备名称")
    private String equipmentName;

    @Schema(description = "设备id")
    private String equipmentId;

    @Schema(description = "宽带接入号")
    private String serialNumber;

    @Schema(description = "下单来源：1普通CBSS，2云网小微")
    private String orderSource;
}
