package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "ElemePushDetailResp", description = "淘宝推送详情响应DTO")
public class ElemePushDetailResp {

    @ApiModelProperty("设备ID")
    private String equipmentId;

    @ApiModelProperty("设备名称")
    private String deviceName;

    @ApiModelProperty("设备SN")
    private String deviceSn;

    @ApiModelProperty("设备子类型")
    private Integer subType;

    @ApiModelProperty("推送资源包ID")
    private String resourceId;

    @ApiModelProperty("许可证号")
    private String licenseNo;

    @ApiModelProperty("门店ID")
    private String shopId;

    @ApiModelProperty("供应商ID")
    private String supplyId;

    @ApiModelProperty("淘宝信用代码")
    private String taobaoCreditCode;

    @ApiModelProperty("推送状态: 0-未推送, 1-已推送, 2-推送失败")
    private Integer pushStatus;

    @ApiModelProperty("推送时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date pushTime;

    @ApiModelProperty("删除状态: 0-未删除, 1-已删除")
    private Integer deleteStatus;

    @ApiModelProperty("删除方式: 0-正常删除, 1-过期删除")
    private Integer deleteMethod;
}
