package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/23
 */

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResourcePackageDTO {
    @Schema(description = "资源包主键ID")
    private String id;

    @Schema(description = "订单ID")
    private String orderId;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "资源包类型ID")
    private Integer resourceTypeId;

    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd")
    @Schema(description = "资源包开始时间")
    private Date startDate;

    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd")
    @Schema(description = "资源包结束时间")
    private Date endDate;

    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private Date createTime;

    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private Date updateTime;

    @Schema(description = "云存天数")
    private String cloudRecordSaveDays;

    @Schema(description = "云存类型")
    private String cloudRecordType;

    @Schema(description = "算法场景名称")
    private String algorithmSceneName;

    @Schema(description = "资源包状态")
    private Integer status;

    @Schema(description = "宽带接入号")
    private String serialNumber;

    @Schema(description = "下单来源：1普通CBSS，2云网小微")
    private String orderSource;
}
