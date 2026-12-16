package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 前端分页实体类
 */

@Getter
@Setter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class PageResourceVO {
    @Schema(description = "id")
    private String id;

    @Schema(description = "云存天数")
    private Integer cloudRecordDays;

    @Schema(description = "算法场景名称")
    private String algorithmSceneName;

    @Schema(description = "资源包信息")
    private String resource;

    @Schema(description = "资源包类型：1-云存储，2-AI算法，3-平台推送")
    private Integer resourceType;

    @Schema(description = "使用状态")
    private String usingStatus;

    @Schema(description = "下单时间")
    private String createTime;

    @Schema(description = "生效时间")
    private String startDate;

    @Schema(description = "失效时间")
    private String endDate;

    @Schema(description = "剩余有效期")
    private Integer remainPeriod;


    @Schema(description = "设备编号")
    private String deviceId;

    @Schema(description = "设备组织")
    private String deviceDept;

    @Schema(description = "用户账号")
    private String username;

    @Schema(description = "总数")
    private Integer totalCount ;

    @Schema(description = "使用量")
    private Integer usedCount;

    @Schema(description = "宽带号")
    private String serialNumber;

    @Schema(description = "下单来源：1普通CBSS，2云网小微")
    private String orderSource;
}
