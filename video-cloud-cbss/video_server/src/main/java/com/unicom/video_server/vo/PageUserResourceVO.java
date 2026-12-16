package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class PageUserResourceVO {
    @Schema(description = "资源包id")
    private String id;

    @Schema(description = "云存天数")
    private Integer cloudRecordDays;

    @Schema(description = "场景信息")
    private String scene;

    @Schema(description = "使用量")
    private String usingStatus;

    @Schema(description = "使用量（数字）")
    private Integer usedCount;

    @Schema(description = "总数（数字）")
    private Integer totalCount;

    @Schema(description = "cbssId")
    private String cbssId;

    @Schema(description = "生效时间")
    private String startDate;

    @Schema(description = "失效时间")
    private String endDate;

    @Schema(description = "剩余有效期")
    private Integer remainPeriod;

    @Schema(description = "设备id")
    private String equipmentId;

    @Schema(description = "绑定设备名称")
    private String equipmentName;

    @Schema(description = "资源包类型")
    private Integer resourceType;

    @Schema(description = "美团")
    private Integer meiTuan;

    @Schema(description = "宽带号")
    private String serialNumber;

    @Schema(description = "下单来源：1普通CBSS，2云网小微")
    private String orderSource;

}
